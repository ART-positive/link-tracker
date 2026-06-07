package backend.academy.linktracker.bot.service;

import backend.academy.linktracker.bot.dto.LinkUpdateDto;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

@Service
@RequiredArgsConstructor
@Slf4j
@Validated
public class UpdateNotificationService {
    private final TelegramBot telegramBot;

    public void notifyUser(LinkUpdateDto update) {
        log.atInfo()
                .setMessage("Received update from Scrapper")
                .addKeyValue("event", "scrapper_update")
                .addKeyValue("chatId", update.chatId())
                .addKeyValue("url", update.url())
                .log();

        String text = update.description() == null || update.description().isBlank()
                ? "Обновление по ссылке:\n" + update.url()
                : "Обновление по ссылке:\n" + update.url() + "\n\n" + update.description();
        telegramBot.execute(new SendMessage(update.chatId(), text));
    }
}
