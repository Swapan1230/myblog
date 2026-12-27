package com.swapanbhowmik.myblog.content;

import java.io.StringWriter;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class Feeds {
    private static final int FEED_SIZE = 20;
    private static final int SITEMAP_LIMIT = 50_000;

    private final PostRepository posts;
    private final String siteUrl;

    Feeds(PostRepository posts, @Value("${myblog.site-url}") String siteUrl) {
        this.posts = posts;
        this.siteUrl = siteUrl.replaceAll("/$", "");
    }

    String rss() {
        return write(xml -> {
            xml.writeStartElement("rss");
            xml.writeAttribute("version", "2.0");
            xml.writeStartElement("channel");
            element(xml, "title", "Swapan Bhowmik");
            element(xml, "link", siteUrl);
            element(xml, "description", "Posts by Swapan Bhowmik");
            for (var post : posts.findAllPublished(FEED_SIZE)) {
                xml.writeStartElement("item");
                element(xml, "title", post.title());
                element(xml, "link", address(post));
                element(xml, "guid", address(post));
                element(xml, "description", post.summary());
                element(
                        xml,
                        "pubDate",
                        DateTimeFormatter.RFC_1123_DATE_TIME.format(post.publishedAt().atOffset(ZoneOffset.UTC)));
                xml.writeEndElement();
            }
            xml.writeEndElement();
            xml.writeEndElement();
        });
    }

    String sitemap() {
        return write(xml -> {
            xml.writeStartElement("urlset");
            xml.writeDefaultNamespace("http://www.sitemaps.org/schemas/sitemap/0.9");
            for (var path : List.of("/", "/posts", "/about", "/contact")) {
                xml.writeStartElement("url");
                element(xml, "loc", siteUrl + path);
                xml.writeEndElement();
            }
            for (var post : posts.findAllPublished(SITEMAP_LIMIT)) {
                xml.writeStartElement("url");
                element(xml, "loc", address(post));
                element(xml, "lastmod", post.updatedAt().toString());
                xml.writeEndElement();
            }
            xml.writeEndElement();
        });
    }

    private String address(Post.Summary post) {
        return siteUrl + "/posts/" + post.slug();
    }

    private static void element(XMLStreamWriter xml, String name, String text) throws XMLStreamException {
        xml.writeStartElement(name);
        xml.writeCharacters(text);
        xml.writeEndElement();
    }

    private interface Body {
        void writeTo(XMLStreamWriter xml) throws XMLStreamException;
    }

    private static String write(Body body) {
        try {
            var out = new StringWriter();
            var xml = XMLOutputFactory.newFactory().createXMLStreamWriter(out);
            xml.writeStartDocument("UTF-8", "1.0");
            body.writeTo(xml);
            xml.writeEndDocument();
            xml.close();
            return out.toString();
        } catch (XMLStreamException e) {
            throw new IllegalStateException(e);
        }
    }
}
