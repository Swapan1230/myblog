package com.swapanbhowmik.myblog.engagement;

import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class MessageRepository {
    private static final int INBOX_LIMIT = 200;

    private final JdbcClient db;

    MessageRepository(JdbcClient db) {
        this.db = db;
    }

    List<Message> findLatest() {
        return db.sql("select * from messages order by created_at desc limit :limit")
                .param("limit", INBOX_LIMIT)
                .query((row, n) -> new Message(
                        row.getObject("id", UUID.class),
                        row.getString("name"),
                        row.getString("email"),
                        row.getString("body"),
                        row.getBoolean("is_read"),
                        row.getTimestamp("created_at").toInstant()))
                .list();
    }

    void insert(Message message) {
        db.sql("""
                insert into messages (id, name, email, body, created_at) values (:id, :name, :email, :body, :createdAt)
                """)
                .param("id", message.id())
                .param("name", message.name())
                .param("email", message.email())
                .param("body", message.body())
                .param("createdAt", Timestamp.from(message.createdAt()))
                .update();
    }

    boolean markRead(UUID id) {
        return db.sql("update messages set is_read = true where id = :id").param("id", id).update() > 0;
    }

    boolean delete(UUID id) {
        return db.sql("delete from messages where id = :id").param("id", id).update() > 0;
    }
}
