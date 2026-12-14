package com.bluestaq.notes;

import com.bluestaq.notes.note.NoteRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "notes.team-api-keys=alpha:alpha-secret,beta:beta-secret",
        "spring.datasource.url=jdbc:h2:mem:notes-test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class NotesApiIntegrationTest {
    private static final String ALPHA_KEY = "alpha-secret";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NoteRepository noteRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void clearNotes() {
        noteRepository.deleteAll();
    }

    @Test
    void createsListsReadsReplacesAndDeletesNotes() throws Exception {
        String created = mockMvc.perform(post("/api/teams/alpha/notes")
                        .header("X-Team-API-Key", ALPHA_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Planning","content":"First draft"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.teamId", is("alpha")))
                .andExpect(jsonPath("$.title", is("Planning")))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long id = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(get("/api/teams/alpha/notes").header("X-Team-API-Key", ALPHA_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.totalElements", is(1)));
        mockMvc.perform(get("/api/teams/alpha/notes/{id}", id).header("X-Team-API-Key", ALPHA_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", is("First draft")));
        mockMvc.perform(put("/api/teams/alpha/notes/{id}", id)
                        .header("X-Team-API-Key", ALPHA_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Planning v2","content":"Updated"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Planning v2")))
                .andExpect(jsonPath("$.content", is("Updated")));
        mockMvc.perform(delete("/api/teams/alpha/notes/{id}", id).header("X-Team-API-Key", ALPHA_KEY))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/teams/alpha/notes/{id}", id).header("X-Team-API-Key", ALPHA_KEY))
                .andExpect(status().isNotFound());
    }

    @Test
    void notesAreIsolatedByTeam() throws Exception {
        String created = mockMvc.perform(post("/api/teams/alpha/notes")
                        .header("X-Team-API-Key", ALPHA_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Private to alpha","content":"Team data"}
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long id = objectMapper.readTree(created).get("id").asLong();

        mockMvc.perform(get("/api/teams/beta/notes/{id}", id).header("X-Team-API-Key", "beta-secret"))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/teams/beta/notes/{id}", id)
                        .header("X-Team-API-Key", "beta-secret")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Changed by beta","content":"No"}
                                """))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/teams/beta/notes/{id}", id).header("X-Team-API-Key", "beta-secret"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/teams/alpha/notes/{id}", id).header("X-Team-API-Key", ALPHA_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title", is("Private to alpha")));
        mockMvc.perform(get("/api/teams/beta/notes").header("X-Team-API-Key", "beta-secret"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void rejectsMissingOrWrongTeamKey() throws Exception {
        mockMvc.perform(get("/api/teams/alpha/notes"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mockMvc.perform(get("/api/teams/alpha/notes").header("X-Team-API-Key", "beta-secret"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsInvalidNoteBodies() throws Exception {
        mockMvc.perform(post("/api/teams/alpha/notes")
                        .header("X-Team-API-Key", ALPHA_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":" ","content":"Body"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists());
    }

    @Test
    void rejectsPageSizesAboveTheMaximum() throws Exception {
        mockMvc.perform(get("/api/teams/alpha/notes")
                        .header("X-Team-API-Key", ALPHA_KEY)
                        .param("size", "101"))
                .andExpect(status().isBadRequest());
    }
}
