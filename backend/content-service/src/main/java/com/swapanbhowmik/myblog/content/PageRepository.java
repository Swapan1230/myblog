package com.swapanbhowmik.myblog.content;

import com.swapanbhowmik.myblog.platform.ApiException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** The home introduction and the About page. */
@Repository
class PageRepository {

    record Page(String name, String body) {}

    private final JdbcClient db;

    PageRepository(JdbcClient db) {
        this.db = db;
    }

    Page get(String name) {
        return db.sql("select name, body from pages where name = :name")
                .param("name", name)
                .query(Page.class)
                .optional()
                .orElseThrow(() -> ApiException.notFound("There is no page here."));
    }

    Page update(String name, String body) {
        db.sql("update pages set body = :body, updated_at = now() where name = :name")
                .param("name", name)
                .param("body", body)
                .update();
        return get(name);
    }
}
