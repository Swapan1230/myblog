package com.swapanbhowmik.myblog.engagement;

import com.swapanbhowmik.myblog.platform.ApiException;
import com.swapanbhowmik.myblog.platform.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The forms include a "website" field that people never see. Only bots fill it in, so those
 * submissions are dropped while the bot is told that all went well.
 */
@RestController
@RequestMapping("/api/engagement")
class PublicEngagementController {

    record CommentRequest(
            @NotBlank @Size(max = 120) String postSlug,
            @NotBlank(message = "Add your name") @Size(max = 80, message = "Keep your name under 80 characters")
            String author,
            @NotBlank(message = "Write a comment first")
            @Size(max = 3000, message = "Keep comments under 3,000 characters")
            String body,
            String website) {}

    record MessageRequest(
            @NotBlank(message = "Add your name") @Size(max = 80, message = "Keep your name under 80 characters")
            String name,
            @NotBlank(message = "Add your email so I can reply")
            @Email(message = "That email address looks incomplete")
            @Size(max = 254, message = "That email address is too long")
            String email,
            @NotBlank(message = "Write a message first")
            @Size(max = 5000, message = "Keep messages under 5,000 characters")
            String body,
            String website) {}

    private final CommentRepository comments;
    private final MessageRepository messages;
    private final ContentClient content;
    private final RateLimiter limiter;
    private final Clock clock;

    PublicEngagementController(
            CommentRepository comments,
            MessageRepository messages,
            ContentClient content,
            RateLimiter limiter,
            Clock clock) {
        this.comments = comments;
        this.messages = messages;
        this.content = content;
        this.limiter = limiter;
        this.clock = clock;
    }

    @GetMapping("/comments")
    List<Comment.Visible> approved(@RequestParam String postSlug) {
        return comments.findApproved(postSlug);
    }

    @PostMapping("/comments")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void comment(@Valid @RequestBody CommentRequest request, HttpServletRequest http) {
        if (isBot(request.website())) {
            return;
        }
        checkLimit(http);
        var post = content.requirePublished(request.postSlug());
        comments.insert(new Comment(
                UUID.randomUUID(),
                post.slug(),
                post.title(),
                request.author().strip(),
                request.body().strip(),
                Comment.Status.PENDING,
                clock.instant()));
    }

    @PostMapping("/messages")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void message(@Valid @RequestBody MessageRequest request, HttpServletRequest http) {
        if (isBot(request.website())) {
            return;
        }
        checkLimit(http);
        messages.insert(new Message(
                UUID.randomUUID(),
                request.name().strip(),
                request.email().strip(),
                request.body().strip(),
                false,
                clock.instant()));
    }

    private void checkLimit(HttpServletRequest http) {
        if (!limiter.tryAcquire(http.getRemoteAddr())) {
            throw new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS, "That's a lot in a short time. Wait 10 minutes and try again.");
        }
    }

    private static boolean isBot(String website) {
        return website != null && !website.isBlank();
    }
}
