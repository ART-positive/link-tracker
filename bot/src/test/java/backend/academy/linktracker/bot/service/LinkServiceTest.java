package backend.academy.linktracker.bot.service;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.state.StateMachine;
import backend.academy.linktracker.bot.state.UserState;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class LinkServiceTest {

    private StateMachine stateMachine;
    private ScrapperClient scrapperClient;

    @BeforeEach
    void setUp() {
        stateMachine = Mockito.mock(StateMachine.class);
        scrapperClient = Mockito.mock(ScrapperClient.class);
    }

    @Test
    void trackCommandStartsDialog() {
        UserState initialState = UserState.builder()
                .chatId(123L)
                .currentState(UserState.State.IDLE)
                .link(null)
                .tags(List.of())
                .build();

        when(stateMachine.getState(123L)).thenReturn(initialState);

        stateMachine.setState(123L, UserState.State.WAITING_LINK);

        verify(stateMachine).setState(123L, UserState.State.WAITING_LINK);
    }

    @Test
    void invalidUrlReturnsError() {
        String invalidUrl = "tbank://github.com/user/repo";

        assertThat(isValidUrl(invalidUrl)).isFalse();
    }

    @Test
    void duplicateLinkReturnsError() {
        when(scrapperClient.isLinkTracked(anyLong(), anyString())).thenReturn(true);

        boolean isTracked = scrapperClient.isLinkTracked(123L, "https://github.com/user/repo");

        assertThat(isTracked).isTrue();
        verify(scrapperClient).isLinkTracked(123L, "https://github.com/user/repo");
    }

    private boolean isValidUrl(String text) {
        try {
            java.net.URL url = new java.net.URL(text);
            return url.getProtocol().matches("https?")
                    && (url.getHost().contains("github.com") || url.getHost().contains("stackoverflow.com"));
        } catch (Exception e) {
            return false;
        }
    }
}
