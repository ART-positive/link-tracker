package backend.academy.linktracker.bot.telegram;

import backend.academy.linktracker.bot.client.ScrapperClient;
import backend.academy.linktracker.bot.state.StateMachine;
import backend.academy.linktracker.bot.state.UserState;
import com.pengrad.telegrambot.request.SendMessage;
import java.net.URL;
import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
public class MessageHandler {
    private final StateMachine stateMachine;
    private final ScrapperClient scrapperClient;

    public SendMessage handleTextMessage(Long chatId, String text) {
        UserState state = stateMachine.getState(chatId);

        if ("/cancel".equals(text)) {
            stateMachine.resetState(chatId);
            return new SendMessage(chatId, "Отменено");
        }

        return switch (state.getCurrentState()) {
            case WAITING_LINK -> handleLinkInput(chatId, text);
            case WAITING_TAGS -> handleTagsInput(chatId, text);
            default -> null; // если не в диалоге, то игнорируем
        };
    }

    private SendMessage handleLinkInput(Long chatId, String text) {
        if (!isValidUrl(text)) {
            return new SendMessage(chatId, """
                    Некорректная ссылка!

                    Отправьте валидный URL:
                    https://github.com/... или https://stackoverflow.com/...""");
        }

        if (scrapperClient.isLinkTracked(chatId, text)) {
            stateMachine.resetState(chatId);
            return new SendMessage(chatId, """
                    Ссылка уже отслеживается!

                    Используйте /list для просмотра всех ссылок""");
        }

        stateMachine.setLink(chatId, text);
        stateMachine.setState(chatId, UserState.State.WAITING_TAGS);

        return new SendMessage(chatId, """
                Ссылка принята!

                Введите теги через запятую (необязательно):
                работа, баг, документация

                Или /skip для пропуска""");
    }

    private SendMessage handleTagsInput(Long chatId, String text) {
        if ("/skip".equals(text)) {
            return finalizeTracking(chatId, null);
        }

        String[] tags = Arrays.stream(text.split(","))
                .map(String::trim)
                .filter(t -> !t.isEmpty())
                .toArray(String[]::new);

        return finalizeTracking(chatId, tags);
    }

    private SendMessage finalizeTracking(Long chatId, String[] tags) {
        UserState state = stateMachine.getState(chatId);
        String link = state.getLink();

        boolean success = scrapperClient.addLink(chatId, link, tags);
        stateMachine.resetState(chatId);

        if (success) {
            return new SendMessage(chatId, """
                    Ссылка успешно добавлена в отслеживание!

                    Вы получите уведомление при изменениях.""");
        } else {
            return new SendMessage(chatId, "Ошибка: ссылка уже отслеживается");
        }
    }

    private boolean isValidUrl(String text) {
        try {
            URL url = new URL(text);
            return url.getProtocol().matches("https?")
                    && (url.getHost().contains("github.com") || url.getHost().contains("stackoverflow.com"));
        } catch (Exception e) {
            return false;
        }
    }
}
