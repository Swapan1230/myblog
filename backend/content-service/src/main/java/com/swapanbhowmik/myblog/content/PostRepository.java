package com.swapanbhowmik.myblog.content;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class PostRepository {
    private static final String TAGS =
            "array(select t.tag from post_tags t where t.post_id = p.id order by t.tag) as tags";
    private static final String SUMMARY_COLUMNS =
            "p.id, p.slug, p.title, p.summary, p.published_at, p.updated_at, " + TAGS;

    private static final String VISIBLE_MATCHES = """
            from posts p
            where p.published_at is not null
              and (:tag = '' or exists (select 1 from post_tags t where t.post_id = p.id and t.tag = :tag))
              and (:pattern = '' or p.title ilike :pattern or p.summary ilike :pattern or p.body ilike :pattern)
            """;

    private final JdbcClient db;

    PostRepository(JdbcClient db) {
        this.db = db;
    }

    Post.Page searchPublished(String tag, String text, int page, int size) {
        var pattern = text.isBlank() ? "" : "%" + escapeLike(text.strip()) + "%";
        long total = db.sql("select count(*) " + VISIBLE_MATCHES)
                .param("tag", tag)
                .param("pattern", pattern)
                .query(Long.class)
                .single();
        var items = db.sql("select " + SUMMARY_COLUMNS + " " + VISIBLE_MATCHES
                        + " order by p.published_at desc, p.id limit :size offset :offset")
                .param("tag", tag)
                .param("pattern", pattern)
                .param("size", size)
                .param("offset", (long) page * size)
                .query(PostRepository::toSummary)
                .list();
        return new Post.Page(items, page, (int) Math.ceilDiv(total, size), total);
    }

    List<Post.Summary> findAllPublished(int limit) {
        return db.sql("select " + SUMMARY_COLUMNS
                        + " from posts p where p.published_at is not null order by p.published_at desc, p.id limit :limit")
                .param("limit", limit)
                .query(PostRepository::toSummary)
                .list();
    }

    /** Drafts first, then published posts, each with the latest change on top. */
    List<Post.Summary> findAll() {
        return db.sql("select " + SUMMARY_COLUMNS
                        + " from posts p order by (p.published_at is not null), p.updated_at desc")
                .query(PostRepository::toSummary)
                .list();
    }

    Optional<Post> findPublished(String slug) {
        return db.sql("select p.body, " + SUMMARY_COLUMNS
                        + " from posts p where p.slug = :slug and p.published_at is not null")
                .param("slug", slug)
                .query(PostRepository::toPost)
                .optional();
    }

    Optional<Post> find(UUID id) {
        return db.sql("select p.body, " + SUMMARY_COLUMNS + " from posts p where p.id = :id")
                .param("id", id)
                .query(PostRepository::toPost)
                .optional();
    }

    List<Post.TagCount> countTags() {
        return db.sql("""
                select t.tag, count(*) as posts from post_tags t join posts p on p.id = t.post_id
                where p.published_at is not null group by t.tag order by posts desc, t.tag
                """)
                .query((row, n) -> new Post.TagCount(row.getString("tag"), row.getLong("posts")))
                .list();
    }

    void insert(Post post) {
        db.sql("""
                insert into posts (id, slug, title, summary, body, published_at, created_at, updated_at)
                values (:id, :slug, :title, :summary, :body, null, :now, :now)
                """)
                .param("id", post.id())
                .param("slug", post.slug())
                .param("title", post.title())
                .param("summary", post.summary())
                .param("body", post.body())
                .param("now", Timestamp.from(post.updatedAt()))
                .update();
        replaceTags(post.id(), post.tags());
    }

    boolean update(UUID id, PostRequest request, Instant now) {
        var changed = db.sql("""
                update posts set title = :title, summary = :summary, body = :body, updated_at = :now where id = :id
                """)
                .param("id", id)
                .param("title", request.title())
                .param("summary", request.summary())
                .param("body", request.body())
                .param("now", Timestamp.from(now))
                .update();
        if (changed == 0) {
            return false;
        }
        replaceTags(id, request.tags());
        return true;
    }

    /** Publishing again keeps the first date, so an edited post does not jump to the top. */
    boolean publish(UUID id, Instant now) {
        return db.sql("update posts set published_at = coalesce(published_at, :now) where id = :id")
                        .param("id", id)
                        .param("now", Timestamp.from(now))
                        .update()
                > 0;
    }

    boolean unpublish(UUID id) {
        return db.sql("update posts set published_at = null where id = :id")
                        .param("id", id)
                        .update()
                > 0;
    }

    boolean delete(UUID id) {
        return db.sql("delete from posts where id = :id").param("id", id).update() > 0;
    }

    private void replaceTags(UUID id, List<String> tags) {
        db.sql("delete from post_tags where post_id = :id").param("id", id).update();
        for (var tag : tags) {
            db.sql("insert into post_tags (post_id, tag) values (:id, :tag)")
                    .param("id", id)
                    .param("tag", tag)
                    .update();
        }
    }

    private static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static Post.Summary toSummary(ResultSet row, int n) throws SQLException {
        return new Post.Summary(
                row.getObject("id", UUID.class),
                row.getString("slug"),
                row.getString("title"),
                row.getString("summary"),
                tags(row.getArray("tags")),
                instant(row.getTimestamp("published_at")),
                instant(row.getTimestamp("updated_at")));
    }

    private static Post toPost(ResultSet row, int n) throws SQLException {
        var s = toSummary(row, n);
        return new Post(
                s.id(), s.slug(), s.title(), s.summary(), row.getString("body"), s.tags(), s.publishedAt(), s.updatedAt());
    }

    private static List<String> tags(Array array) throws SQLException {
        return List.of((String[]) array.getArray());
    }

    private static Instant instant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }
}
