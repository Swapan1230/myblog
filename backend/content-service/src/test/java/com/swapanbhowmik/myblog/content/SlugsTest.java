package com.swapanbhowmik.myblog.content;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SlugsTest {
    @ParameterizedTest
    @CsvSource({
        "Hello World, hello-world",
        "'  What''s new in Java 25?  ', whats-new-in-java-25",
        "Café déjà vu, cafe-deja-vu",
        "আমার ব্লগ, post",
        "---, post"
    })
    void turnsTitlesIntoAddresses(String title, String slug) {
        assertThat(Slugs.from(title)).isEqualTo(slug);
    }

    @Test
    void cutsLongTitlesAtAWord() {
        assertThat(Slugs.from("word ".repeat(40))).hasSizeLessThanOrEqualTo(100).endsWith("word");
    }
}
