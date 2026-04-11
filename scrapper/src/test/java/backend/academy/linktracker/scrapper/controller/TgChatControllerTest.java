package backend.academy.linktracker.scrapper.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import backend.academy.linktracker.scrapper.service.LinkService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class TgChatControllerTest {

    private MockMvc mockMvc;

    @Mock
    private LinkService linkService;

    @InjectMocks
    private TgChatController tgChatController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(tgChatController).build();
    }

    @Test
    void registerChatShouldReturnOk() throws Exception {
        mockMvc.perform(post("/tg-chat/123")).andExpect(status().isOk());

        verify(linkService).registerChat(123L);
    }

    @Test
    void unregisterChatShouldReturnOkWhenExists() throws Exception {
        when(linkService.unregisterChat(123L)).thenReturn(true);

        mockMvc.perform(delete("/tg-chat/123")).andExpect(status().isOk());
    }

    @Test
    void unregisterChatShouldReturnNotFoundWhenMissing() throws Exception {
        when(linkService.unregisterChat(999L)).thenReturn(false);

        mockMvc.perform(delete("/tg-chat/999")).andExpect(status().isNotFound());
    }
}
