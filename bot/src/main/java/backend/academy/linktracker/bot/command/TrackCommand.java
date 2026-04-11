package backend.academy.linktracker.bot.command;

import backend.academy.linktracker.bot.state.StateMachine;
import backend.academy.linktracker.bot.state.UserState;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class TrackCommand implements CommandHandler {
    private final StateMachine stateMachine;
    private static final String MESSAGE = """
                Отправьте ссылку для отслеживания, поддерживаются:
                - GitHub репозитории
                - StackOverflow вопросы

                Или /cancel для отмены""";

    @Override
    public String command() {
        return "track";
    }

    @Override
    public String description() {
        return "Начать отслеживание ссылки";
    }

    @Override
    public SendMessage handle(Update update) {
        long userId = update.message().from().id();
        long chatId = update.message().chat().id();

        stateMachine.setState(chatId, UserState.State.WAITING_LINK);
        stateMachine.setLink(chatId, null);

        log.atInfo()
                .setMessage("Track dialog started")
                .addKeyValue("event", "track_started")
                .addKeyValue("chatId", chatId)
                .addKeyValue("userId", userId)
                .log();

        return new SendMessage(chatId, MESSAGE);
    }
}
