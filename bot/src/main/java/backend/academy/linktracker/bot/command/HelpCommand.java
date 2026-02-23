package backend.academy.linktracker.bot.command;

import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class HelpCommand implements CommandHandler {
    private static final String HELP_MESSAGE =
            """
        Доступные команды:

        /start - Начать работу с ботом
        /help - Показать этот список команд

        Бот находится в разработке. Следите за обновлениями!
        """; // Сделать нормально, чтобы команды и описания брались из их классов, а не тут блин

    @Override
    public String command() {
        return "help";
    }

    @Override
    public SendMessage handle(Update update) {
        Long userId = update.message().from().id();
        Long chatId = update.message().chat().id();

        log.atInfo()
                .setMessage("Help requested")
                .addKeyValue("event", "help_requested")
                .addKeyValue("command", command())
                .addKeyValue("userId", userId)
                .addKeyValue("chatId", chatId)
                .log();

        return new SendMessage(chatId.longValue(), HELP_MESSAGE);
    }
}
