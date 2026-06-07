package backend.academy.linktracker.scrapper.controller;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import backend.academy.linktracker.scrapper.dto.LinkDto;
import backend.academy.linktracker.scrapper.service.LinkService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class LinkControllerTest {

    private MockMvc mockMvc;

    @Mock
    private LinkService linkService;

    @InjectMocks
    private LinkController linkController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(linkController).build();
    }

    @Test
    void addLinkShouldReturnOkWhenSuccess() throws Exception {
        when(linkService.addLink(anyString(), anyLong(), any())).thenReturn(true);

        String requestBody = """
                {"url":"https://github.com/user/repo", "chatId":1, "tags":["work"]}
                """;

        mockMvc.perform(post("/links").contentType(MediaType.APPLICATION_JSON).content(requestBody))
                .andExpect(status().isOk());
    }

    @Test
    void addLinkShouldReturnConflictWhenAlreadyExists() throws Exception {
        when(linkService.addLink(anyString(), anyLong(), any())).thenReturn(false);

        mockMvc.perform(post("/links")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://github.com/user/repo\", \"chatId\":1, \"tags\":[]}"))
                .andExpect(status().isConflict());
    }

    @Test
    void getLinksShouldReturnList() throws Exception {
        LinkDto link = new LinkDto("https://github.com/a/b", new String[] {"tag"}, 123L);
        when(linkService.getLinks(1L)).thenReturn(List.of(link));

        mockMvc.perform(get("/links").header("Tg-Chat-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].url").value("https://github.com/a/b"));
    }

    @Test
    void getListAliasShouldReturnList() throws Exception {
        LinkDto link = new LinkDto("https://github.com/a/b", new String[] {"tag"}, 123L);
        when(linkService.getLinks(1L)).thenReturn(List.of(link));

        mockMvc.perform(get("/list").header("Tg-Chat-Id", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].url").value("https://github.com/a/b"));
    }

    @Test
    void getLinksShouldReturnBadRequestWithoutChatId() throws Exception {
        mockMvc.perform(get("/links")).andExpect(status().isBadRequest());
    }

    @Test
    void removeLinkShouldReturnOkWhenRemoved() throws Exception {
        when(linkService.removeLink("https://github.com/user/repo", 1L)).thenReturn(true);

        mockMvc.perform(delete("/links")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://github.com/user/repo\", \"chatId\":1}"))
                .andExpect(status().isOk());
    }

    @Test
    void removeLinkShouldReturnNotFoundWhenMissing() throws Exception {
        when(linkService.removeLink(anyString(), anyLong())).thenReturn(false);

        mockMvc.perform(delete("/links")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://github.com/user/repo\", \"chatId\":1}"))
                .andExpect(status().isNotFound());
    }
}
