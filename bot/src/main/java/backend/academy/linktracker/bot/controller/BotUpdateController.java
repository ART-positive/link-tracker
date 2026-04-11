package backend.academy.linktracker.bot.controller;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jetbrains.annotations.NotNull;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/updates")
@RequiredArgsConstructor
@Slf4j
public class BotUpdateController {
    private final TelegramBot telegramBot;

    @PostMapping
    public void receiveUpdate(@Valid @RequestBody LinkUpdateDto update) {
        log.atInfo()
                .setMessage("Received update from Scrapper")
                .addKeyValue("event", "scrapper_update")
                .addKeyValue("chatId", update.chatId())
                .addKeyValue("url", update.url())
                .log();

        var message = new SendMessage(update.chatId(), "Обновление по ссылке:\n" + update.url());
        telegramBot.execute(message);
    }

    public record LinkUpdateDto(
            @NotNull Long chatId,
            @NotBlank String url,
            @NotNull Long lastUpdate) {}
}
