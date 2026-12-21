package com.fitlog;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/webhook")
class WhatsAppWebhookController {
    private final String token;

    WhatsAppWebhookController(@Value("${WHATSAPP_VERIFY_TOKEN}") String token) {
        if (token.isBlank()) throw new IllegalArgumentException("Missing verification token");
        this.token = token;
    }

    @GetMapping(produces = "text/plain")
    ResponseEntity<String> verify(@RequestParam("hub.mode") String mode,
                                  @RequestParam("hub.verify_token") String received,
                                  @RequestParam("hub.challenge") String challenge) {
        if (!"subscribe".equals(mode) || !token.equals(received)) {
            return ResponseEntity.status(403).build();
        }
        return ResponseEntity.ok(challenge);
    }
}
