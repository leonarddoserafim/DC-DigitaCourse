package com.digitacourse.api.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.stereotype.Component;

@Component
public class InMemoryMailbox {

    private static final int MAX_MESSAGES = 100;

    private final List<MailMessage> messages = new CopyOnWriteArrayList<>();

    public void add(MailMessage message) {
        messages.add(message);
        while (messages.size() > MAX_MESSAGES) {
            messages.remove(0);
        }
    }

    public List<MailMessage> all() {
        return List.copyOf(messages);
    }

    public MailMessage latestTo(String email) {
        for (int index = messages.size() - 1; index >= 0; index--) {
            MailMessage message = messages.get(index);
            if (message.to().equalsIgnoreCase(email)) {
                return message;
            }
        }
        return null;
    }

    public void clear() {
        messages.clear();
    }

    public record MailMessage(
            UUID id,
            String to,
            String subject,
            String body,
            Instant createdAt) {
    }
}
