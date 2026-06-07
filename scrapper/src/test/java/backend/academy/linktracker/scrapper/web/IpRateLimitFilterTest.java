package backend.academy.linktracker.scrapper.web;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.scrapper.properties.RateLimitProperties;
import backend.academy.linktracker.scrapper.service.LinkService;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class IpRateLimitFilterTest {
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LinkService linkService = mock(LinkService.class);
        when(linkService.getLinks(1L)).thenReturn(List.of());

        RateLimitProperties properties = new RateLimitProperties();
        properties.setLimitForPeriod(1);
        properties.setLimitRefreshPeriod(Duration.ofMinutes(1));

        mockMvc = MockMvcBuilders.standaloneSetup(
                        new backend.academy.linktracker.scrapper.controller.LinkController(linkService))
                .addFilters(new IpRateLimitFilter(properties))
                .build();
    }

    @Test
    void shouldReturnTooManyRequestsWhenIpLimitExceeded() throws Exception {
        mockMvc.perform(get("/list").header("Tg-Chat-Id", "1")).andExpect(status().isOk());

        mockMvc.perform(get("/list").header("Tg-Chat-Id", "1")).andExpect(status().isTooManyRequests());
    }
}
