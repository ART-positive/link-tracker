package backend.academy.linktracker.bot.telegram;

import backend.academy.linktracker.bot.command.CommandHandler;
import backend.academy.linktracker.bot.command.FallbackCommand;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import jakarta.annotation.PostConstruct;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class CommandDispatcher {
    private final Map<String, CommandHandler> handlers = new ConcurrentHashMap<>();
    private final Optional<FallbackCommand> fallback;
    private final List<CommandHandler> allHandlers;

    @PostConstruct
    public void init() {
        for (CommandHandler h : allHandlers) {
            if (h == null) continue;
            if (h instanceof FallbackCommand) continue;

            String name = h.command();
            if (name == null || name.isBlank()) continue;

            handlers.put(name.toLowerCase(), h);
            log.atDebug()
                    .setMessage("Registered command handler")
                    .addKeyValue("command", name.toLowerCase())
                    .addKeyValue("handler", h.getClass().getSimpleName())
                    .log();
        }
        log.atInfo()
                .setMessage("command dispatcher initialized")
                .addKeyValue("handlersCount", handlers.size())
                .log();
    }

    public Optional<SendMessage> dispatch(Update update) {
        if (update == null || update.message() == null || update.message().text() == null) {
            return Optional.empty();
        }

        String text = update.message().text().trim();
        if (!text.startsWith("/")) {
            return Optional.empty();
        }

        String commandName = text.substring(1).split("\\s+")[0].split("@")[0].toLowerCase();

        CommandHandler handler = handlers.get(commandName);
        if (handler != null) {
            return Optional.ofNullable(handler.handle(update));
        }

        return fallback.map(f -> f.handle(update));
    }
}
