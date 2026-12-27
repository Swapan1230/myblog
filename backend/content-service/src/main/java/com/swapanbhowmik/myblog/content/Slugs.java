package com.swapanbhowmik.myblog.content;

import java.text.Normalizer;
import java.util.Locale;

final class Slugs {
    private static final int MAX_LENGTH = 100;

    private Slugs() {}

    /** Turns a title into the last part of an address. A title with no Latin letters becomes "post". */
    static String from(String title) {
        var ascii = Normalizer.normalize(title, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        var slug = ascii.toLowerCase(Locale.ROOT)
                .replaceAll("['\u2019]", "")
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        if (slug.length() > MAX_LENGTH) {
            slug = slug.substring(0, MAX_LENGTH).replaceAll("-[^-]*$", "");
        }
        return slug.isEmpty() ? "post" : slug;
    }
}
