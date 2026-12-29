package com.swapanbhowmik.myblog.engagement;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.MailParseException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Emails new contact messages to the owner. A message is saved first and emailed afterwards, so a
 * mail problem never loses one, and it is emailed once mail works again.
 */
@Component
class MessageMailer {
    private static final Logger LOG = LoggerFactory.getLogger(MessageMailer.class);
    private static final Duration PAUSE_AFTER_FAILURE = Duration.ofMinutes(10);

    private final MessageRepository messages;
    private final JavaMailSender mail;
    private final Clock clock;
    private final String from;
    private final String to;
    private Instant pausedUntil = Instant.MIN;

    MessageMailer(
            MessageRepository messages,
            JavaMailSender mail,
            Clock clock,
            @Value("${spring.mail.username}") String from,
            @Value("${myblog.mail.to}") String to) {
        this.messages = messages;
        this.mail = mail;
        this.clock = clock;
        this.from = from;
        this.to = to.isBlank() ? from : to;
    }

    @Scheduled(fixedDelayString = "${myblog.mail.interval}")
    void emailNewMessages() {
        if (from.isBlank() || clock.instant().isBefore(pausedUntil)) {
            return;
        }
        for (var message : messages.findNotEmailed()) {
            try {
                send(message);
            } catch (MailException e) {
                pausedUntil = clock.instant().plus(PAUSE_AFTER_FAILURE);
                LOG.warn("Could not email a contact message. Trying again in 10 minutes. {}", e.getMessage());
                return;
            }
            messages.markEmailed(message.id(), clock.instant());
        }
    }

    private void send(Message message) {
        var email = new SimpleMailMessage();
        email.setFrom(from);
        email.setTo(to);
        email.setReplyTo(message.email());
        email.setSubject("Blog message from " + message.name().replaceAll("\\p{Cntrl}+", " "));
        email.setText("%s\n\nFrom: %s <%s>".formatted(message.body(), message.name(), message.email()));
        try {
            mail.send(email);
        } catch (MailParseException e) {
            // The form accepts a few unusual addresses that cannot go in a header.
            email.setReplyTo(null);
            mail.send(email);
        }
    }
}
