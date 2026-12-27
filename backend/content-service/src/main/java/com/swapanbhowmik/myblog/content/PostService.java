package com.swapanbhowmik.myblog.content;

import com.swapanbhowmik.myblog.platform.ApiException;
import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
class PostService {
    private final PostRepository posts;
    private final TransactionTemplate transaction;
    private final Clock clock;

    PostService(PostRepository posts, TransactionTemplate transaction, Clock clock) {
        this.posts = posts;
        this.transaction = transaction;
        this.clock = clock;
    }

    /** The address is fixed at creation, so links keep working when the title changes. */
    Post create(PostRequest request) {
        var slug = Slugs.from(request.title());
        try {
            return insert(request, slug);
        } catch (DuplicateKeyException taken) {
            return insert(request, slug + "-" + UUID.randomUUID().toString().substring(0, 6));
        }
    }

    @Transactional
    public Post update(UUID id, PostRequest request) {
        requireFound(posts.update(id, request, clock.instant()));
        return get(id);
    }

    Post publish(UUID id) {
        requireFound(posts.publish(id, clock.instant()));
        return get(id);
    }

    Post unpublish(UUID id) {
        requireFound(posts.unpublish(id));
        return get(id);
    }

    void delete(UUID id) {
        requireFound(posts.delete(id));
    }

    Post get(UUID id) {
        return posts.find(id).orElseThrow(PostService::missing);
    }

    private Post insert(PostRequest request, String slug) {
        var now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        var post = new Post(
                UUID.randomUUID(), slug, request.title(), request.summary(), request.body(), request.tags(), null, now);
        transaction.executeWithoutResult(status -> posts.insert(post));
        return post;
    }

    private static void requireFound(boolean found) {
        if (!found) {
            throw missing();
        }
    }

    static ApiException missing() {
        return ApiException.notFound("There is no post here.");
    }
}
