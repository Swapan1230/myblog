package com.swapanbhowmik.myblog.engagement;

import com.swapanbhowmik.myblog.platform.ApiException;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/engagement/admin")
class AdminEngagementController {
    private final CommentRepository comments;
    private final MessageRepository messages;

    AdminEngagementController(CommentRepository comments, MessageRepository messages) {
        this.comments = comments;
        this.messages = messages;
    }

    @GetMapping("/comments")
    List<Comment> comments(@RequestParam(defaultValue = "PENDING") Comment.Status status) {
        return comments.findByStatus(status);
    }

    @PostMapping("/comments/{id}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void approve(@PathVariable UUID id) {
        requireFound(comments.setStatus(id, Comment.Status.APPROVED), "comment");
    }

    @PostMapping("/comments/{id}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void reject(@PathVariable UUID id) {
        requireFound(comments.setStatus(id, Comment.Status.REJECTED), "comment");
    }

    @GetMapping("/messages")
    List<Message> messages() {
        return messages.findLatest();
    }

    @PostMapping("/messages/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markRead(@PathVariable UUID id) {
        requireFound(messages.markRead(id), "message");
    }

    @DeleteMapping("/messages/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteMessage(@PathVariable UUID id) {
        requireFound(messages.delete(id), "message");
    }

    private static void requireFound(boolean found, String what) {
        if (!found) {
            throw ApiException.notFound("That " + what + " no longer exists.");
        }
    }
}
