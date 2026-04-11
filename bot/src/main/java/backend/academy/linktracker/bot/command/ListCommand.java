package backend.academy.linktracker.bot.command;

import backend.academy.linktracker.bot.client.ScrapperClient;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class ListCommand implements CommandHandler {
    private final ScrapperClient scrapperClient;

    @Override
    public String command() {
        return "list";
    }

    @Override
    public String description() {
        return "Показать список отслеживаемых ссылок";
    }

    @Override
    public SendMessage handle(Update update) {
        Long chatId = update.message().chat().id();
        String text = update.message().text();

        // выделяем заданные теги
        String[] parts = text.split("\\s+", 2);
        String tagFilter = parts.length > 1 ? parts[1] : null;

        ScrapperClient.LinkDto[] links = scrapperClient.getLinks(chatId);

        if (links == null || links.length == 0) {
            return new SendMessage(chatId, "У вас нет активных подписок!");
        }

        StringBuilder sb = new StringBuilder("Ваши подписки:\n\n");
        Arrays.stream(links)
                .filter(link -> tagFilter == null
                        || link.tags() != null && Arrays.asList(link.tags()).contains(tagFilter))
                .forEach(link -> {
                    sb.append("-").append(link.url()).append("\n");
                    if (link.tags() != null && link.tags().length > 0) {
                        sb.append("   Теги: ")
                                .append(String.join(", ", link.tags()))
                                .append("\n");
                    }
                    sb.append("\n");
                });

        return new SendMessage(chatId, sb.toString());
    }
}
