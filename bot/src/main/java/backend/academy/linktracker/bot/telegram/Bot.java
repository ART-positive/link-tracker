package backend.academy.linktracker.bot.telegram;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class Bot {
    private final TelegramBot telegramBot;
    private final CommandDispatcher dispatcher;

    @PostConstruct
    public void init() {
        telegramBot.setUpdatesListener(updates -> {
            updates.forEach(this::handleUpdate);
            return UpdatesListener.CONFIRMED_UPDATES_ALL;
        });

        log.atInfo().setMessage("bot updates listener initialized").log();
    }

    private void handleUpdate(Update update) {
        try {
            dispatcher.dispatch(update).ifPresent(telegramBot::execute);
        } catch (Exception e) {
            log.atError().addKeyValue("Failed to handle update", e).log();
        }
    }
}
