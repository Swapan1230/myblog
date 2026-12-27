package com.swapanbhowmik.myblog.engagement;

import com.swapanbhowmik.myblog.platform.ApiException;
import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Asks the content service whether a post is published. */
@Component
class ContentClient {

    record PublishedPost(String slug, String title) {}

    private final RestClient http;

    ContentClient(RestClient.Builder builder, @Value("${myblog.content-url}") String contentUrl) {
        var requests = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        requests.setReadTimeout(Duration.ofSeconds(3));
        this.http = builder.baseUrl(contentUrl).requestFactory(requests).build();
    }

    PublishedPost requirePublished(String slug) {
        try {
            return http.get().uri("/api/content/posts/{slug}", slug).retrieve().body(PublishedPost.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw ApiException.notFound("There is no post here.");
        } catch (RestClientException e) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE, "Comments are paused for a moment. Try again in a minute.");
        }
    }
}
