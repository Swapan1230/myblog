package com.swapanbhowmik.myblog.engagement;

import static org.assertj.core.api.Assertions.assertThat;

import com.icegreen.greenmail.configuration.GreenMailConfiguration;
import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.GreenMailUtil;
import com.icegreen.greenmail.util.ServerSetupTest;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** AC-16 */
@SpringBootTest(
        properties = {
            "MAIL_HOST=localhost",
            "MAIL_USERNAME=blog@example.com",
            "MAIL_PASSWORD=app-password",
            "MAIL_TO=owner@example.com",
            // The test server makes its own certificate.
            "spring.mail.properties.mail.smtp.ssl.trust=localhost",
            "spring.mail.properties.mail.smtp.ssl.checkserveridentity=false",
            "myblog.mail.interval=1h"
        })
@Import(PostgresContainer.class)
class MessageMailerTest {
    @RegisterExtension
    static final GreenMailExtension MAIL_SERVER = new GreenMailExtension(ServerSetupTest.SMTP.dynamicPort())
            .withConfiguration(GreenMailConfiguration.aConfig().withUser("blog@example.com", "app-password"))
            .withPerMethodLifecycle(false);

    @Autowired
    MessageRepository messages;

    @Autowired
    JavaMailSender mail;

    @Autowired
    JdbcClient db;

    private MessageMailer mailer;

    @DynamicPropertySource
    static void mailPort(DynamicPropertyRegistry registry) {
        registry.add("MAIL_PORT", () -> MAIL_SERVER.getSmtp().getPort());
    }

    @BeforeEach
    void startClean() throws Exception {
        db.sql("delete from messages").update();
        MAIL_SERVER.purgeEmailFromAllMailboxes();
        mailer = mailer("blog@example.com", mail);
    }

    @Test
    void eachMessageIsEmailedOnceAndCanBeAnswered() throws Exception {
        messages.insert(message("Ada\r\nBcc: spam@example.com", "ada@example.com"));

        mailer.emailNewMessages();
        mailer.emailNewMessages();

        assertThat(MAIL_SERVER.getReceivedMessages()).hasSize(1);
        var email = MAIL_SERVER.getReceivedMessages()[0];
        assertThat(email.getAllRecipients()).extracting(Object::toString).containsExactly("owner@example.com");
        assertThat(email.getReplyTo()).extracting(Object::toString).containsExactly("ada@example.com");
        assertThat(email.getSubject()).startsWith("Blog message from Ada");
        assertThat(GreenMailUtil.getBody(email)).contains("Hello there");
    }

    @Test
    void aMailProblemKeepsTheMessageForLater() {
        messages.insert(message("Ada", "ada@example.com"));
        var broken = new JavaMailSenderImpl();
        broken.setHost("localhost");
        broken.setPort(1);

        mailer("blog@example.com", broken).emailNewMessages();
        assertThat(messages.findNotEmailed()).hasSize(1);

        mailer.emailNewMessages();
        assertThat(messages.findNotEmailed()).isEmpty();
        assertThat(MAIL_SERVER.getReceivedMessages()).hasSize(1);
    }

    @Test
    void withoutAMailAccountMessagesAreOnlySaved() {
        messages.insert(message("Ada", "ada@example.com"));
        mailer("", mail).emailNewMessages();
        assertThat(MAIL_SERVER.getReceivedMessages()).isEmpty();
        assertThat(messages.findLatest()).hasSize(1);
    }

    private MessageMailer mailer(String from, JavaMailSender sender) {
        return new MessageMailer(messages, sender, Clock.systemUTC(), from, "owner@example.com");
    }

    private static Message message(String name, String email) {
        return new Message(UUID.randomUUID(), name, email, "Hello there", false, Instant.now());
    }
}
