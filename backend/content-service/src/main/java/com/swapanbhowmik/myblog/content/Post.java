package com.swapanbhowmik.myblog.content;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** A post is a draft while {@code publishedAt} is null. */
record Post(
        UUID id,
        String slug,
        String title,
        String summary,
        String body,
        List<String> tags,
        Instant publishedAt,
        Instant updatedAt) {

    /** What lists show. It leaves out the body, which can be long. */
    record Summary(
            UUID id,
            String slug,
            String title,
            String summary,
            List<String> tags,
            Instant publishedAt,
            Instant updatedAt) {}

    record Page(List<Summary> items, int page, int pageCount, long total) {}

    record TagCount(String tag, long posts) {}
}
