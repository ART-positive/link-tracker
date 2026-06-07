package backend.academy.linktracker.bot.controller;

import backend.academy.linktracker.bot.dto.LinkUpdateDto;
import backend.academy.linktracker.bot.service.UpdateNotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/updates")
@RequiredArgsConstructor
@Slf4j
public class BotUpdateController {
    private final UpdateNotificationService notificationService;

    @PostMapping
    public void receiveUpdate(@Valid @RequestBody LinkUpdateDto update) {
        notificationService.notifyUser(update);
    }
}
