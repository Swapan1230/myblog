package com.swapanbhowmik.myblog.engagement;

import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class CommentRepository {
    private static final int MODERATION_LIMIT = 200;

    private final JdbcClient db;

    CommentRepository(JdbcClient db) {
        this.db = db;
    }

    List<Comment.Visible> findApproved(String postSlug) {
        return db.sql("""
                select id, author, body, created_at from comments
                where post_slug = :slug and status = 'APPROVED' order by created_at
                """)
                .param("slug", postSlug)
                .query((row, n) -> new Comment.Visible(
                        row.getObject("id", UUID.class),
                        row.getString("author"),
                        row.getString("body"),
                        row.getTimestamp("created_at").toInstant()))
                .list();
    }

    List<Comment> findByStatus(Comment.Status status) {
        return db.sql("select * from comments where status = :status order by created_at desc limit :limit")
                .param("status", status.name())
                .param("limit", MODERATION_LIMIT)
                .query((row, n) -> new Comment(
                        row.getObject("id", UUID.class),
                        row.getString("post_slug"),
                        row.getString("post_title"),
                        row.getString("author"),
                        row.getString("body"),
                        Comment.Status.valueOf(row.getString("status")),
                        row.getTimestamp("created_at").toInstant()))
                .list();
    }

    void insert(Comment comment) {
        db.sql("""
                insert into comments (id, post_slug, post_title, author, body, status, created_at)
                values (:id, :slug, :title, :author, :body, :status, :createdAt)
                """)
                .param("id", comment.id())
                .param("slug", comment.postSlug())
                .param("title", comment.postTitle())
                .param("author", comment.author())
                .param("body", comment.body())
                .param("status", comment.status().name())
                .param("createdAt", Timestamp.from(comment.createdAt()))
                .update();
    }

    boolean setStatus(UUID id, Comment.Status status) {
        return db.sql("update comments set status = :status where id = :id")
                        .param("id", id)
                        .param("status", status.name())
                        .update()
                > 0;
    }
}
