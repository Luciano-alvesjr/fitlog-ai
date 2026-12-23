package com.fitlog;

import com.fasterxml.jackson.databind.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
class WhatsAppEventsController {
    private final ObjectMapper mapper;
    private final MessageInbox inbox;
    private final String secret;

    WhatsAppEventsController(ObjectMapper mapper, MessageInbox inbox,
                             @Value("${WHATSAPP_APP_SECRET:}") String secret) {
        this.mapper = mapper;
        this.inbox = inbox;
        this.secret = secret;
    }

    @PostMapping(value = "/webhook", consumes = "application/json")
    ResponseEntity<Void> receive(@RequestBody byte[] body,
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String signature)
            throws GeneralSecurityException {
        if (secret.isBlank()) return ResponseEntity.status(503).build();
        if (!validSignature(body, signature)) return ResponseEntity.status(403).build();

        // Validate the complete batch before inserting any message.
        List<MessageInbox.Message> batch;
        try {
            JsonNode root = mapper.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .readTree(body);
            batch = parse(root);
        } catch (IOException | IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
        inbox.accept(batch);
        return ResponseEntity.ok().build();
    }

    private boolean validSignature(byte[] body, String signature) throws GeneralSecurityException {
        if (signature == null || !signature.matches("sha256=[0-9a-fA-F]{64}")) return false;
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] supplied = HexFormat.of().parseHex(signature.substring(7));
        return MessageDigest.isEqual(mac.doFinal(body), supplied);
    }

    private List<MessageInbox.Message> parse(JsonNode root) {
        if (root == null || !"whatsapp_business_account".equals(root.path("object").asText()))
            throw new IllegalArgumentException();
        var result = new ArrayList<MessageInbox.Message>();
        for (var entry : array(root, "entry")) {
            for (var change : array(entry, "changes")) {
                if (!"messages".equals(change.path("field").asText())) continue;
                var value = change.path("value");
                if (!value.has("messages") && value.path("statuses").isArray()) continue;
                for (var message : array(value, "messages")) {
                    String type = required(message, "type");
                    String content = switch (type) {
                        case "text" -> required(message.path("text"), "body");
                        case "audio" -> required(message.path("audio"), "id");
                        default -> null;
                    };
                    if (content != null) result.add(new MessageInbox.Message(
                            required(message, "id"), required(message, "from"), type, content));
                }
            }
        }
        return result;
    }

    private JsonNode array(JsonNode parent, String field) {
        var items = parent.path(field);
        if (!items.isArray()) throw new IllegalArgumentException();
        return items;
    }

    private String required(JsonNode parent, String field) {
        String value = parent.path(field).textValue();
        if (value == null || value.isBlank()) throw new IllegalArgumentException();
        return value;
    }
}
