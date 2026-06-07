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
class ListCommandTest {

    @Mock
    private ScrapperClient scrapperClient;

    @InjectMocks
    private ListCommand listCommand;

    @Test
    void shouldReturnEmptyMessageWhenNoLinks() {
        Update update = mockUpdate(123L, "/list");
        when(scrapperClient.getLinks(123L)).thenReturn(new ScrapperClient.LinkDto[0]);

        SendMessage response = listCommand.handle(update);

        assertThat(response.getParameters().get("chat_id")).isEqualTo(123L);
        assertThat((String) response.getParameters().get("text")).contains("нет активных подписок");
    }

    @Test
    void shouldReturnListOfLinks() {
        Update update = mockUpdate(123L, "/list");
        ScrapperClient.LinkDto[] links = {
            new ScrapperClient.LinkDto("https://github.com/a/b", new String[] {"work"}, 123456L),
            new ScrapperClient.LinkDto("https://stackoverflow.com/q/1", new String[] {"bug"}, 654321L)
        };
        when(scrapperClient.getLinks(123L)).thenReturn(links);

        SendMessage response = listCommand.handle(update);

        String text = (String) response.getParameters().get("text");
        assertThat(text).isEqualTo("""
                Ваши подписки:

                1. https://github.com/a/b
                   Теги: work

                2. https://stackoverflow.com/q/1
                   Теги: bug""");
    }

    @Test
    void shouldFilterByTag() {
        Update update = mockUpdate(123L, "/list work");
        ScrapperClient.LinkDto[] links = {
            new ScrapperClient.LinkDto("https://github.com/a/b", new String[] {"work"}, 123L),
            new ScrapperClient.LinkDto("https://github.com/c/d", new String[] {"personal"}, 456L)
        };
        when(scrapperClient.getLinks(123L)).thenReturn(links);

        SendMessage response = listCommand.handle(update);

        String text = (String) response.getParameters().get("text");
        assertThat(text).contains("1. https://github.com/a/b");
        assertThat(text).doesNotContain("https://github.com/c/d");
        assertThat(text).doesNotContain("personal");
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
