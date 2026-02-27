package backend.academy.linktracker.bot.command;

import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class StartCommand implements CommandHandler {
    private static final String WELCOME_MESSAGE =
            "Добро пожаловать! Используйте /help, чтобы посмотреть доступные команды.";

    @Override
    public String command() {
        return "start";
    }

    @Override
    public String description() {
        return "Начать работу с ботом";
    }

    @Override
    public SendMessage handle(Update update) {
        long userId = update.message().from().id();
        long chatId = update.message().chat().id();

        log.atInfo()
                .setMessage("Command processed")
                .addKeyValue("event", "command_processed")
                .addKeyValue("command", command())
                .addKeyValue("userId", userId)
                .addKeyValue("chatId", chatId)
                .log();
        return new SendMessage(chatId, WELCOME_MESSAGE);
    }
}
