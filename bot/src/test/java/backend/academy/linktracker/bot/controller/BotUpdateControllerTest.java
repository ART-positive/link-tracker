package backend.academy.linktracker.bot.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.bot.service.UpdateNotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BotUpdateController.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@ContextConfiguration(classes = BotUpdateControllerTest.TestConfig.class)
class BotUpdateControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @TestConfiguration
    static class TestConfig {
        @Bean
        public BotUpdateController botUpdateController(UpdateNotificationService notificationService) {
            return new BotUpdateController(notificationService);
        }

        @Bean
        public UpdateNotificationService notificationService() {
            return mock(UpdateNotificationService.class);
        }
    }

    @Test
    void shouldAcceptValidUpdate() throws Exception {
        String requestBody = """
            {
                "chatId": 123456,
                "url": "https://github.com/user/repo",
                "lastUpdate": 1704067200000
            }
            """;

        mockMvc.perform(post("/updates").contentType(MediaType.APPLICATION_JSON).content(requestBody))
                .andExpect(status().isOk());
    }

    @Test
    void shouldRejectInvalidUpdate() throws Exception {
        String requestBody = """
            {
                "chatId": 123456
            }
            """;

        mockMvc.perform(post("/updates").contentType(MediaType.APPLICATION_JSON).content(requestBody))
                .andExpect(status().is4xxClientError());
    }
}
