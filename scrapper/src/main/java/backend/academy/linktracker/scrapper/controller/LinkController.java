package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.scrapper.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.dto.LinkDto;
import backend.academy.linktracker.scrapper.dto.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.service.LinkService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class LinkController {
    private final LinkService linkService;

    @PostMapping("/links")
    public ResponseEntity<Void> addLink(@RequestBody AddLinkRequest request) {
        boolean success = linkService.addLink(request.url(), request.chatId(), request.tags());
        return success
                ? ResponseEntity.ok().build()
                : ResponseEntity.status(409).build();
    }

    @GetMapping({"/links", "/list"})
    public ResponseEntity<List<LinkDto>> getLinks(
            @RequestHeader(value = "Tg-Chat-Id", required = false) Long tgChatId,
            @RequestParam(value = "chatId", required = false) Long chatId) {
        Long effectiveChatId = tgChatId != null ? tgChatId : chatId;
        if (effectiveChatId == null) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(linkService.getLinks(effectiveChatId));
    }

    @DeleteMapping("/links")
    public ResponseEntity<Void> removeLink(@RequestBody RemoveLinkRequest request) {
        boolean success = linkService.removeLink(request.url(), request.chatId());
        return success
                ? ResponseEntity.ok().build()
                : ResponseEntity.status(404).build();
    }
}
