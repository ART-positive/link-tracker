package backend.academy.linktracker.bot.command;

import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class UnknownCommand implements FallbackCommand {
    private static final String MESSAGE =
            "Неизвестная команда. Воспользуйтесь /help, чтобы посмотреть список доступных команд.";

    @Override
    public String command() {
        return null;
    }

    @Override
    public String description() {
        return null;
    }

    @Override
    public SendMessage handle(Update update) {
        if (update == null || update.message() == null || update.message().chat() == null) {
            return null;
        }

        long userId = update.message().from().id();
        long chatId = update.message().chat().id();
        String command = update.message().text();

        log.atWarn()
                .setMessage("Unknown command received")
                .addKeyValue("event", "unknown_command")
                .addKeyValue("command", command)
                .addKeyValue("userId", userId)
                .addKeyValue("chatId", chatId)
                .log();

        return new SendMessage(chatId, MESSAGE);
    }
}
