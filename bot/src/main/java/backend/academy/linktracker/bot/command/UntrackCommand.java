package backend.academy.linktracker.bot.command;

import backend.academy.linktracker.bot.client.ScrapperClient;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class UntrackCommand implements CommandHandler {
    private final ScrapperClient scrapperClient;

    @Override
    public String command() {
        return "untrack";
    }

    @Override
    public String description() {
        return "Прекратить отслеживание ссылки";
    }

    @Override
    public SendMessage handle(Update update) {
        Long chatId = update.message().chat().id();
        String text = update.message().text();

        // извлекаем ссылку из команды /untrack http
        String[] parts = text.split("\\s+", 2);
        if (parts.length < 2) {
            return new SendMessage(
                    chatId, "Используйте: /untrack <ссылка>\n\n" + "Пример: /untrack https://github.com/user/repo");
        }

        String link = parts[1];
        boolean success = scrapperClient.removeLink(chatId, link);

        if (success) {
            return new SendMessage(chatId, "Ссылка успешно удалена из отслеживания!");
        } else {
            return new SendMessage(chatId, "Ошибка: ссылка не найдена!");
        }
    }
}
