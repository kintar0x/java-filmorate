package ru.yandex.practicum.filmorate.validation.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldSupportReviewLifecycleAndVoting() throws Exception {
        int authorId = createUser("reviewAuthor");
        int voterId = createUser("reviewVoter");
        int filmId = createFilm("Review film");

        String reviewJson = String.format(
                "{\"content\":\"Interesting film\","
                        + "\"isPositive\":true,"
                        + "\"userId\":%d,"
                        + "\"filmId\":%d,"
                        + "\"useful\":100}",
                authorId,
                filmId
        );

        String response = mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Interesting film"))
                .andExpect(jsonPath("$.useful").value(0))
                .andReturn().getResponse().getContentAsString();

        JsonNode createdReview = objectMapper.readTree(response);
        int reviewId = createdReview.get("reviewId").asInt();

        mockMvc.perform(put("/reviews/{id}/like/{userId}", reviewId, voterId))
                .andExpect(status().isOk());
        mockMvc.perform(get("/reviews/{id}", reviewId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.useful").value(1));

        // Дизлайк того же пользователя заменяет его предыдущий лайк.
        mockMvc.perform(put("/reviews/{id}/dislike/{userId}", reviewId, voterId))
                .andExpect(status().isOk());
        mockMvc.perform(get("/reviews/{id}", reviewId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.useful").value(-1));

        mockMvc.perform(get("/reviews")
                        .param("filmId", String.valueOf(filmId))
                        .param("count", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reviewId").value(reviewId));

        String updatedReviewJson = String.format(
                "{\"reviewId\":%d,"
                        + "\"content\":\"Updated review\","
                        + "\"isPositive\":false,"
                        + "\"userId\":%d,"
                        + "\"filmId\":%d}",
                reviewId,
                authorId,
                filmId
        );

        mockMvc.perform(put("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatedReviewJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Updated review"))
                .andExpect(jsonPath("$.isPositive").value(false));

        mockMvc.perform(delete("/reviews/{id}/dislike/{userId}", reviewId, voterId))
                .andExpect(status().isOk());
        mockMvc.perform(get("/reviews/{id}", reviewId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.useful").value(0));

        mockMvc.perform(delete("/reviews/{id}", reviewId))
                .andExpect(status().isOk());
        mockMvc.perform(get("/reviews/{id}", reviewId))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldRejectReviewWithUnknownFilm() throws Exception {
        int userId = createUser("reviewUserUnknownFilm");
        String reviewJson = String.format(
                "{\"content\":\"Review\","
                        + "\"isPositive\":true,"
                        + "\"userId\":%d,"
                        + "\"filmId\":999999}",
                userId
        );

        mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewJson))
                .andExpect(status().isNotFound());
    }

    private int createUser(String login) {
        jdbcTemplate.update(
                "INSERT INTO users (email, login, name, birthday) VALUES (?, ?, ?, ?)",
                login + "@mail.com", login, login, LocalDate.of(2000, 1, 1)
        );
        return jdbcTemplate.queryForObject("SELECT user_id FROM users WHERE login = ?", Integer.class, login);
    }

    private int createFilm(String name) {
        jdbcTemplate.update(
                "INSERT INTO films (name, description, release_date, duration, mpa_id) VALUES (?, ?, ?, ?, ?)",
                name, "Description", LocalDate.of(2000, 1, 1), 100, 1
        );
        return jdbcTemplate.queryForObject("SELECT film_id FROM films WHERE name = ?", Integer.class, name);
    }
}
