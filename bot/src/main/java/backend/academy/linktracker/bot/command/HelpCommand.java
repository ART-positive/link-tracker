package backend.academy.linktracker.bot.command;

import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class HelpCommand implements CommandHandler {
    private final ApplicationContext context;

    @Override
    public String command() {
        return "help";
    }

    @Override
    public String description() {
        return "Показать этот список команд";
    }

    @Override
    public SendMessage handle(Update update) {
        long userId = update.message().from().id();
        long chatId = update.message().chat().id();

        Map<String, CommandHandler> allCommands = context.getBeansOfType(CommandHandler.class);

        StringBuilder sb = new StringBuilder("Доступные команды:\n\n");
        allCommands.values().stream()
                .filter(h -> !(h instanceof FallbackCommand))
                .filter(h -> h.command() != null && !h.command().isBlank())
                .forEach(h -> sb.append("/")
                        .append(h.command())
                        .append(" - ")
                        .append(h.description())
                        .append("\n"));
        sb.append("\nБот находится в разработке. Следите за обновлениями!");

        log.atInfo()
                .setMessage("Help requested")
                .addKeyValue("event", "help_requested")
                .addKeyValue("command", command())
                .addKeyValue("userId", userId)
                .addKeyValue("chatId", chatId)
                .addKeyValue("222", sb)
                .log();

        return new SendMessage(chatId, sb.toString());
    }
}
