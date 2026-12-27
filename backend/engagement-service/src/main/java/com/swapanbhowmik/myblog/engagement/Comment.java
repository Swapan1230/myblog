package com.swapanbhowmik.myblog.engagement;

import java.time.Instant;
import java.util.UUID;

record Comment(
        UUID id, String postSlug, String postTitle, String author, String body, Status status, Instant createdAt) {

    enum Status {
        PENDING,
        APPROVED,
        REJECTED
    }

    /** What visitors see. */
    record Visible(UUID id, String author, String body, Instant createdAt) {}
}
