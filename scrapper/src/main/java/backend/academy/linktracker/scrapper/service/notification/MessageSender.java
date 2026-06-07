package backend.academy.linktracker.scrapper.service.notification;

import backend.academy.linktracker.scrapper.dto.LinkUpdateDto;

public interface MessageSender {
    void send(LinkUpdateDto update);
}
