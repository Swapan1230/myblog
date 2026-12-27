package com.swapanbhowmik.myblog.content;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Locale;

record PostRequest(
        @NotBlank(message = "Give the post a title") @Size(max = 160, message = "Keep the title under 160 characters")
        String title,
        @NotBlank(message = "Add a one-sentence summary") @Size(max = 300, message = "Keep the summary under 300 characters")
        String summary,
        @NotBlank(message = "The post is empty") @Size(max = 200_000, message = "The post is too long")
        String body,
        @Size(max = 8, message = "Use at most 8 tags")
        List<
                        @Size(max = 40, message = "Keep each tag under 40 characters")
                        @Pattern(regexp = "[a-z0-9]+(-[a-z0-9]+)*", message = "Use letters, numbers and single hyphens in tags")
                        String>
                tags) {

    PostRequest {
        tags = tags == null
                ? List.of()
                : tags.stream()
                        .map(t -> t.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", "-"))
                        .filter(t -> !t.isEmpty())
                        .distinct()
                        .toList();
    }
}
