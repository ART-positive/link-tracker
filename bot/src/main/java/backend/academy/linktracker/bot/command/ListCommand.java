package backend.academy.linktracker.bot.command;

import backend.academy.linktracker.bot.client.ScrapperClient;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import java.util.Arrays;
import java.util.List;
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

        List<ScrapperClient.LinkDto> filteredLinks = Arrays.stream(links)
                .filter(link -> tagFilter == null
                        || link.tags() != null && Arrays.asList(link.tags()).contains(tagFilter))
                .toList();

        if (filteredLinks.isEmpty()) {
            return new SendMessage(chatId, tagFilter == null
                    ? "У вас нет активных подписок!"
                    : "Подписок с указанным тегом не найдено.");
        }

        StringBuilder sb = new StringBuilder("Ваши подписки:\n\n");
        for (int i = 0; i < filteredLinks.size(); i++) {
            ScrapperClient.LinkDto link = filteredLinks.get(i);
            sb.append(i + 1).append(". ").append(link.url()).append("\n");
            sb.append("   Теги: ");
            if (link.tags() == null || link.tags().length == 0) {
                sb.append("—");
            } else {
                sb.append(String.join(", ", link.tags()))   ;
            }
            if (i + 1 < filteredLinks.size()) {
                sb.append("\n\n");
            }
        }

        return new SendMessage(chatId, sb.toString());
    }
}
