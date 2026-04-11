package backend.academy.linktracker.bot.state;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Builder
@Getter
public class UserState {
    private final long chatId;
    private final String link;
    private final List<String> tags;
    private final State currentState;

    public enum State {
        IDLE,
        WAITING_LINK,
        WAITING_TAGS
    }

    public UserState withState(State newState) {
        return UserState.builder()
                .chatId(this.chatId)
                .link(this.link)
                .tags(this.tags)
                .currentState(newState)
                .build();
    }

    public UserState withLink(String newLink) {
        return UserState.builder()
                .chatId(this.chatId)
                .link(newLink)
                .tags(this.tags)
                .currentState(this.currentState)
                .build();
    }
}
