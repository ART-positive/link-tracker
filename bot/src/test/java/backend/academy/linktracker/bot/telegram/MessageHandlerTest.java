package backend.academy.linktracker.bot.telegram;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.state.StateMachine;
import backend.academy.linktracker.bot.state.UserState;
import com.pengrad.telegrambot.request.SendMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MessageHandlerTest {

    @Mock
    private StateMachine stateMachine;

    @Mock
    private ScrapperClient scrapperClient;

    private MessageHandler messageHandler;

    @BeforeEach
    void setUp() {
        messageHandler = new MessageHandler(stateMachine, scrapperClient);
    }

    @Test
    void shouldHandleCancelDuringDialog() {
        when(stateMachine.getState(123L))
                .thenReturn(UserState.builder()
                        .chatId(123L)
                        .currentState(UserState.State.WAITING_LINK)
                        .build());

        SendMessage response = messageHandler.handleTextMessage(123L, "/cancel");

        verify(stateMachine).resetState(123L);
        assertThat((String) response.getParameters().get("text")).contains("Отменено");
    }

    @Test
    void shouldRejectInvalidUrl() {
        when(stateMachine.getState(123L))
                .thenReturn(UserState.builder()
                        .chatId(123L)
                        .currentState(UserState.State.WAITING_LINK)
                        .build());

        SendMessage response = messageHandler.handleTextMessage(123L, "not-a-url");

        assertThat((String) response.getParameters().get("text")).contains("Некорректная ссылка");
        verify(scrapperClient, never()).addLink(anyLong(), anyString(), any());
    }

    @Test
    void shouldRejectDuplicateLink() {
        when(stateMachine.getState(123L))
                .thenReturn(UserState.builder()
                        .chatId(123L)
                        .currentState(UserState.State.WAITING_LINK)
                        .build());
        when(scrapperClient.isLinkTracked(123L, "https://github.com/user/repo")).thenReturn(true);

        SendMessage response = messageHandler.handleTextMessage(123L, "https://github.com/user/repo");

        assertThat((String) response.getParameters().get("text")).contains("уже отслеживается");
        verify(stateMachine).resetState(123L);
        verify(scrapperClient, never()).addLink(anyLong(), anyString(), any());
    }

    @Test
    void shouldAcceptValidLinkAndAskForTags() {
        UserState state = UserState.builder()
                .chatId(123L)
                .currentState(UserState.State.WAITING_LINK)
                .build();
        when(stateMachine.getState(123L)).thenReturn(state);
        when(scrapperClient.isLinkTracked(123L, "https://github.com/user/repo")).thenReturn(false);

        SendMessage response = messageHandler.handleTextMessage(123L, "https://github.com/user/repo");

        assertThat((String) response.getParameters().get("text")).contains("Ссылка принята");
        verify(stateMachine).setLink(123L, "https://github.com/user/repo");
        verify(stateMachine).setState(123L, UserState.State.WAITING_TAGS);
    }

    @Test
    void shouldFinalizeTrackingWithTags() {
        UserState state = UserState.builder()
                .chatId(123L)
                .link("https://github.com/user/repo")
                .currentState(UserState.State.WAITING_TAGS)
                .build();
        when(stateMachine.getState(123L)).thenReturn(state);
        when(scrapperClient.addLink(eq(123L), eq("https://github.com/user/repo"), any(String[].class)))
                .thenReturn(true);

        SendMessage response = messageHandler.handleTextMessage(123L, "work, bug");

        assertThat((String) response.getParameters().get("text")).contains("успешно добавлена");
        verify(stateMachine).resetState(123L);
        verify(scrapperClient).addLink(123L, "https://github.com/user/repo", new String[] {"work", "bug"});
    }

    @Test
    void shouldSkipTagsWithSlashSkip() {
        UserState state = UserState.builder()
                .chatId(123L)
                .link("https://github.com/user/repo")
                .currentState(UserState.State.WAITING_TAGS)
                .build();
        when(stateMachine.getState(123L)).thenReturn(state);
        when(scrapperClient.addLink(eq(123L), eq("https://github.com/user/repo"), isNull()))
                .thenReturn(true);

        SendMessage response = messageHandler.handleTextMessage(123L, "/skip");

        assertThat((String) response.getParameters().get("text")).contains("успешно добавлена");
        verify(scrapperClient).addLink(123L, "https://github.com/user/repo", null);
    }
}
