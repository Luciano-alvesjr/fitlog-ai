package com.fitlog;

import java.util.*;
import org.springframework.stereotype.Service;

@Service
class MessageInbox {
    record Message(String id, String sender, String type, String content) {}

    // Pilot only. Replace with durable storage and a unique message ID before production.
    private final LinkedHashMap<String, Message> recent = new LinkedHashMap<>();

    synchronized void accept(List<Message> batch) {
        for (Message message : batch) {
            recent.putIfAbsent(message.id(), message);
            if (recent.size() > 100) recent.pollFirstEntry();
        }
    }

    synchronized Optional<Message> find(String id) {
        return Optional.ofNullable(recent.get(id));
    }
}
