package com.fitlog;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "WHATSAPP_VERIFY_TOKEN=test-only")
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
}
