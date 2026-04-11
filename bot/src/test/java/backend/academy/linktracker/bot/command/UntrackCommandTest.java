package backend.academy.linktracker.bot.command;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import backend.academy.linktracker.bot.client.ScrapperClient;
import com.pengrad.telegrambot.model.Chat;
import com.pengrad.telegrambot.model.Message;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UntrackCommandTest {

    @Mock
    private ScrapperClient scrapperClient;

    @InjectMocks
    private UntrackCommand untrackCommand;

    @Test
    void shouldReturnSuccessWhenLinkRemoved() {
        Update update = mockUpdate(123L, "/untrack https://github.com/user/repo");
        when(scrapperClient.removeLink(123L, "https://github.com/user/repo")).thenReturn(true);

        SendMessage response = untrackCommand.handle(update);

        assertThat((String) response.getParameters().get("text")).contains("успешно удалена");
    }

    @Test
    void shouldReturnErrorWhenLinkNotFound() {
        Update update = mockUpdate(123L, "/untrack https://github.com/user/repo");
        when(scrapperClient.removeLink(123L, "https://github.com/user/repo")).thenReturn(false);

        SendMessage response = untrackCommand.handle(update);

        assertThat((String) response.getParameters().get("text")).contains("не найдена");
    }

    @Test
    void shouldShowUsageWhenMissingLink() {
        Update update = mockUpdate(123L, "/untrack");

        SendMessage response = untrackCommand.handle(update);

        assertThat((String) response.getParameters().get("text")).contains("Используйте: /untrack <ссылка>");
    }

    private Update mockUpdate(Long chatId, String text) {
        Update update = org.mockito.Mockito.mock(Update.class);
        Message message = org.mockito.Mockito.mock(Message.class);
        Chat chat = org.mockito.Mockito.mock(Chat.class);

        when(update.message()).thenReturn(message);
        when(message.chat()).thenReturn(chat);
        when(chat.id()).thenReturn(chatId);
        when(message.text()).thenReturn(text);

        return update;
    }
}
