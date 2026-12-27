package com.swapanbhowmik.myblog.engagement;

import java.time.Instant;
import java.util.UUID;

record Message(UUID id, String name, String email, String body, boolean read, Instant createdAt) {}
