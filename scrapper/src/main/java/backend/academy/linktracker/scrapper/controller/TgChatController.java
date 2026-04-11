package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.scrapper.service.LinkService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/tg-chat")
@RequiredArgsConstructor
public class TgChatController {
    private final LinkService linkService;

    @PostMapping("/{chatId}")
    public ResponseEntity<Void> registerChat(@PathVariable Long chatId) {
        linkService.registerChat(chatId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{chatId}")
    public ResponseEntity<Void> unregisterChat(@PathVariable Long chatId) {
        boolean success = linkService.unregisterChat(chatId);
        return success ? ResponseEntity.ok().build() : ResponseEntity.notFound().build();
    }
}
