package backend.academy.linktracker.bot.state;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

@Component
public class StateMachine {
    private final Map<Long, UserState> states = new ConcurrentHashMap<>();

    public UserState getState(long chatId) {
        return states.computeIfAbsent(chatId, id -> UserState.builder()
                .chatId(id)
                .tags(new ArrayList<>())
                .currentState(UserState.State.IDLE)
                .build());
    }

    public void setState(long chatId, UserState.State state) {
        UserState userState = getState(chatId);
        states.put(chatId, userState.withState(state));
    }

    public void resetState(long chatId) {
        states.remove(chatId);
    }

    public void setLink(long chatId, String link) {
        UserState userState = getState(chatId);
        states.put(chatId, userState.withLink(link));
    }
}
