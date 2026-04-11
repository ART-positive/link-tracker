package backend.academy.linktracker.bot.telegram;

import backend.academy.linktracker.bot.state.StateMachine;
import backend.academy.linktracker.bot.state.UserState;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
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
    private final MessageHandler messageHandler;
    private final StateMachine stateMachine;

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
            if (update.message() == null || update.message().text() == null) {
                return;
            }

            Long chatId = update.message().chat().id();
            String text = update.message().text().trim();

            UserState state = stateMachine.getState(chatId);
            boolean isInDialog = state.getCurrentState() != UserState.State.IDLE;

            SendMessage response;
            if (isInDialog) {
                response = messageHandler.handleTextMessage(chatId, text);
            } else if (text.startsWith("/")) {
                response = dispatcher.dispatch(update).orElse(null);
            } else {
                return;
            }

            if (response != null) {
                telegramBot.execute(response);
            }
        } catch (Exception e) {
            log.atError().setMessage("Failed to handle update").setCause(e).log();
        }
    }
}
