package com.swapanbhowmik.myblog.content;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/content/admin")
class AdminContentController {

    record PageRequest(@NotBlank(message = "The page is empty") @Size(max = 50_000) String body) {}

    private final PostService service;
    private final PostRepository posts;
    private final PageRepository pages;

    AdminContentController(PostService service, PostRepository posts, PageRepository pages) {
        this.service = service;
        this.posts = posts;
        this.pages = pages;
    }

    @GetMapping("/posts")
    List<Post.Summary> all() {
        return posts.findAll();
    }

    @GetMapping("/posts/{id}")
    Post get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping("/posts")
    @ResponseStatus(HttpStatus.CREATED)
    Post create(@Valid @RequestBody PostRequest request) {
        return service.create(request);
    }

    @PutMapping("/posts/{id}")
    Post update(@PathVariable UUID id, @Valid @RequestBody PostRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/posts/{id}/publish")
    Post publish(@PathVariable UUID id) {
        return service.publish(id);
    }

    @PostMapping("/posts/{id}/unpublish")
    Post unpublish(@PathVariable UUID id) {
        return service.unpublish(id);
    }

    @DeleteMapping("/posts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID id) {
        service.delete(id);
    }

    @PutMapping("/pages/{name}")
    PageRepository.Page updatePage(@PathVariable String name, @Valid @RequestBody PageRequest request) {
        return pages.update(name, request.body());
    }
}
