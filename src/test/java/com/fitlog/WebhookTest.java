package com.fitlog;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.util.HexFormat;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

@SpringBootTest(properties = {"WHATSAPP_VERIFY_TOKEN=test-only", "WHATSAPP_APP_SECRET=demo-secret"})
@AutoConfigureMockMvc
class WebhookTest {
    @Autowired MockMvc mvc;

    @Test void echoesChallenge() throws Exception {
        mvc.perform(get("/webhook?hub.mode=subscribe&hub.verify_token=test-only&hub.challenge=00123"))
            .andExpect(status().isOk()).andExpect(content().string("00123"));
    }

    @Test void rejectsWrongToken() throws Exception {
        mvc.perform(get("/webhook?hub.mode=subscribe&hub.verify_token=wrong&hub.challenge=12"))
            .andExpect(status().isForbidden());
    }

    @Test void rejectsMissingParameters() throws Exception {
        mvc.perform(get("/webhook")).andExpect(status().isBadRequest());
    }

    @Autowired MessageInbox inbox;

    private static final String EVENT = """
        {"object":"whatsapp_business_account","entry":[{"changes":[
          {"field":"messages","value":{"messages":[
            {"id":"m1","from":"123","type":"text","text":{"body":"Feijão"}},
            {"id":"m2","from":"123","type":"audio","audio":{"id":"voice-42"}}
          ]}},
          {"field":"messages","value":{"statuses":[{"id":"s1"}]}}
        ]}]}
        """;

    private String sign(String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec("demo-secret".getBytes(UTF_8), "HmacSHA256"));
        return "sha256=" + HexFormat.of().formatHex(mac.doFinal(payload.getBytes(UTF_8)));
    }

    private void send(String body, String signature, int expected) throws Exception {
        mvc.perform(post("/webhook").contentType("application/json")
                .header("X-Hub-Signature-256", signature).content(body.getBytes(UTF_8)))
            .andExpect(status().is(expected));
    }

    @Test void acceptsTextAndAudioAndKeepsFirstDelivery() throws Exception {
        send(EVENT, sign(EVENT), 200);
        var original = inbox.find("m1").orElseThrow();
        assertEquals(new MessageInbox.Message("m1", "123", "text", "Feijão"), original);
        assertEquals(new MessageInbox.Message("m2", "123", "audio", "voice-42"),
                inbox.find("m2").orElseThrow());
        assertTrue(inbox.find("s1").isEmpty());
        send(EVENT, sign(EVENT), 200);
        assertSame(original, inbox.find("m1").orElseThrow());
    }

    @Test void rejectsMissingSignature() throws Exception {
        mvc.perform(post("/webhook").contentType("application/json").content(EVENT))
            .andExpect(status().isForbidden());
    }

    @Test void rejectsChangedBytesAndMalformedSignature() throws Exception {
        send(EVENT + " ", sign(EVENT), 403);
        send(EVENT, "sha256=wrong", 403);
    }

    @Test void rejectsInvalidJson() throws Exception {
        send("{", sign("{"), 400);
    }

    @Test void rejectsIncompleteBatchWithoutPartialWrites() throws Exception {
        String broken = EVENT.replace("m1", "partial").replace("voice-42", "");
        send(broken, sign(broken), 400);
        assertTrue(inbox.find("partial").isEmpty());
    }
}
