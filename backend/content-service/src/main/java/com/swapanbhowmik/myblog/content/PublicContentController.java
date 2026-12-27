package com.swapanbhowmik.myblog.content;

import java.time.Duration;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/content")
class PublicContentController {
    private static final int MAX_PAGE_SIZE = 50;
    private static final int MAX_PAGE = 10_000;

    private final PostRepository posts;
    private final PageRepository pages;
    private final Feeds feeds;

    PublicContentController(PostRepository posts, PageRepository pages, Feeds feeds) {
        this.posts = posts;
        this.pages = pages;
        this.feeds = feeds;
    }

    @GetMapping("/posts")
    Post.Page search(
            @RequestParam(defaultValue = "") String tag,
            @RequestParam(name = "q", defaultValue = "") String text,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return posts.searchPublished(
                tag, text, Math.clamp(page, 0, MAX_PAGE), Math.clamp(size, 1, MAX_PAGE_SIZE));
    }

    @GetMapping("/posts/{slug}")
    Post read(@PathVariable String slug) {
        return posts.findPublished(slug).orElseThrow(PostService::missing);
    }

    @GetMapping("/tags")
    List<Post.TagCount> tags() {
        return posts.countTags();
    }

    @GetMapping("/pages/{name}")
    PageRepository.Page page(@PathVariable String name) {
        return pages.get(name);
    }

    @GetMapping(path = "/feed.xml", produces = "application/rss+xml;charset=UTF-8")
    ResponseEntity<String> feed() {
        return cached(feeds.rss());
    }

    @GetMapping(path = "/sitemap.xml", produces = "application/xml;charset=UTF-8")
    ResponseEntity<String> sitemap() {
        return cached(feeds.sitemap());
    }

    private static ResponseEntity<String> cached(String xml) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
                .body(xml);
    }
}
