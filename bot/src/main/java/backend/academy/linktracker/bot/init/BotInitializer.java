package backend.academy.linktracker.bot.init;

import backend.academy.linktracker.bot.command.CommandHandler;
import backend.academy.linktracker.bot.command.FallbackCommand;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.model.BotCommand;
import com.pengrad.telegrambot.request.SetMyCommands;
import jakarta.annotation.PostConstruct;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@Profile("!test")
@RequiredArgsConstructor
@ConditionalOnProperty(name = "bot.commands.auto-register", havingValue = "true", matchIfMissing = false)
// локально не использую
public class BotInitializer {
    private final TelegramBot telegramBot;
    private final List<CommandHandler> allHandlers;

    @PostConstruct
    public void init() {
        List<BotCommand> commands = allHandlers.stream()
                .filter(h -> !(h instanceof FallbackCommand))
                .filter(h -> h.command() != null && !h.command().isBlank())
                .map(h -> new BotCommand(h.command(), h.description()))
                .toList();

        telegramBot.execute(new SetMyCommands(commands.toArray(new BotCommand[0])));

        log.atInfo()
                .setMessage("Telegram commands registered")
                .addKeyValue("commandsCount", commands.size())
                .log();
    }
}
