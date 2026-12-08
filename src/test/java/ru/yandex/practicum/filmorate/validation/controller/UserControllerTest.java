package ru.yandex.practicum.filmorate.validation.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.model.EventType;
import ru.yandex.practicum.filmorate.model.FeedEvent;
import ru.yandex.practicum.filmorate.model.OperationType;
import ru.yandex.practicum.filmorate.model.Review;
import ru.yandex.practicum.filmorate.model.User;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void createUser_shouldReturnOk() throws Exception {
        User user = new User();
        user.setEmail("belyash@mail.com");
        user.setLogin("belyash");
        user.setBirthday(LocalDate.of(1990, 1, 1));

        mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("belyash"));
    }

    @Test
    void getFriends_shouldReturnEmptyList() throws Exception {
        User user = new User();
        user.setEmail("belyash@mail.com");
        user.setLogin("belyash");
        user.setBirthday(LocalDate.of(1990, 1, 1));
        String response = mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        User createdUser = objectMapper.readValue(response, User.class);
        mockMvc.perform(get("/users/" + createdUser.getId() + "/friends"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void deleteUser_shouldReturnOk() throws Exception {
        User user = new User();
        user.setEmail("belyash@mail.com");
        user.setLogin("belyash");
        user.setBirthday(LocalDate.of(1990, 1, 1));
        String response = mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(user)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        User createdUser = objectMapper.readValue(response, User.class);
        mockMvc.perform(delete("/users/" + createdUser.getId())).andExpect(status().isOk());
    }

    @Test
    void deleteUser_shouldReturn404ForMissing() throws Exception {
        mockMvc.perform(delete("/users/999")).andExpect(status().isNotFound());
    }

    @Test
    void getRecommendedFilms_forMissingUser_returns404() throws Exception {
        mockMvc.perform(get("/users/999/recommendations"))
            .andExpect(status().isNotFound());
    }

    @Test
    void getRecommendedFilms_invalidCount_returns400() throws Exception {
        User user = new User();
        user.setEmail("belyash@mail.com");
        user.setLogin("belyash");
        user.setBirthday(LocalDate.of(1990, 1, 1));
        String response = mockMvc.perform(post("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(user)))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();

        User createdUser = objectMapper.readValue(response, User.class);
        mockMvc.perform(get("/users/" + createdUser.getId() + "/recommendations?count=0"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void getRecommendedFilms_noLikes_returnsEmpty() throws Exception {
        User user = new User();
        user.setEmail("belyash@mail.com");
        user.setLogin("belyash");
        user.setBirthday(LocalDate.of(1990, 1, 1));
        String response = mockMvc.perform(post("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(user)))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();

        User createdUser = objectMapper.readValue(response, User.class);
        mockMvc.perform(get("/users/" + createdUser.getId() + "/recommendations"))
            .andExpect(status().isOk())
            .andExpect(content().json("[]"));
    }

    @Test
    void getFeed_shouldReturn404ForMissingUser() throws Exception {
        mockMvc.perform(get("/users/999/feed"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getFeed_shouldReturnEmptyListWhenNoEvents() throws Exception {
        User user = createUser("belyash");

        mockMvc.perform(get("/users/" + user.getId() + "/feed"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void getFeed_shouldReturnEventWithAllFields() throws Exception {
        User user = createUser("belyash");
        int filmId = createFilm("Feed film");

        mockMvc.perform(put("/films/" + filmId + "/like/" + user.getId()));

        List<FeedEvent> events = getFeed(user.getId());

        assertThat(events).hasSize(1);
        FeedEvent event = events.getFirst();
        assertThat(event.getUserId()).isEqualTo(user.getId());
        assertThat(event.getEventType()).isEqualTo(EventType.LIKE);
        assertThat(event.getOperation()).isEqualTo(OperationType.ADD);
        assertThat(event.getEntityId()).isEqualTo(filmId);
        assertThat(event.getEventId()).isPositive();
        assertThat(event.getTimestamp()).isPositive();
    }

    @Test
    void getFeed_shouldContainLikeRemoval() throws Exception {
        User user = createUser("belyash");
        int filmId = createFilm("Feed remove film");

        mockMvc.perform(put("/films/" + filmId + "/like/" + user.getId()));
        mockMvc.perform(delete("/films/" + filmId + "/like/" + user.getId()));

        List<FeedEvent> events = getFeed(user.getId());
        assertThat(events).hasSize(2);
        assertThat(events.get(0).getOperation()).isEqualTo(OperationType.REMOVE);
        assertThat(events.get(1).getOperation()).isEqualTo(OperationType.ADD);
    }

    @Test
    void getFeed_shouldContainFriendAddition() throws Exception {
        User user = createUser("belyash");
        User friend = createUser("belyashFriend");

        mockMvc.perform(put("/users/" + user.getId() + "/friends/" + friend.getId()));

        List<FeedEvent> events = getFeed(user.getId());
        assertThat(events).hasSize(1);
        FeedEvent event = events.getFirst();
        assertThat(event.getEventType()).isEqualTo(EventType.FRIEND);
        assertThat(event.getOperation()).isEqualTo(OperationType.ADD);
        assertThat(event.getEntityId()).isEqualTo(friend.getId());
    }

    @Test
    void getFeed_shouldContainFriendRemoval() throws Exception {
        User user = createUser("belyash");
        User friend = createUser("belyashFriend");

        mockMvc.perform(put("/users/" + user.getId() + "/friends/" + friend.getId()));
        mockMvc.perform(delete("/users/" + user.getId() + "/friends/" + friend.getId()));

        List<FeedEvent> events = getFeed(user.getId());
        assertThat(events).hasSize(2);
        assertThat(events.get(0).getOperation()).isEqualTo(OperationType.REMOVE);
        assertThat(events.get(1).getOperation()).isEqualTo(OperationType.ADD);
    }

    @Test
    void getFeed_shouldContainReviewAddition() throws Exception {
        User user = createUser("belyash");
        int filmId = createFilm("Операция Ы");

        Review review = new Review();
        review.setContent("Lorem ip sum");
        review.setPositive(true);
        review.setUserId(user.getId());
        review.setFilmId(filmId);

        mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(review)));

        List<FeedEvent> events = getFeed(user.getId());
        assertThat(events).hasSize(1);
        assertThat(events.getFirst().getEventType()).isEqualTo(EventType.REVIEW);
        assertThat(events.getFirst().getOperation()).isEqualTo(OperationType.ADD);
    }

    @Test
    void getFeed_shouldContainReviewUpdate() throws Exception {
        User user = createUser("belyash");
        int filmId = createFilm("Операция Ы");

        Review review = new Review();
        review.setContent("Lorem ip sum");
        review.setPositive(true);
        review.setUserId(user.getId());
        review.setFilmId(filmId);
        String response = mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(review)))
                .andReturn().getResponse().getContentAsString();

        int reviewId = objectMapper.readValue(response, Review.class).getReviewId();

        Review updatedReview = new Review();
        updatedReview.setReviewId(reviewId);
        updatedReview.setContent("Lorem ip sum");
        updatedReview.setPositive(false);
        updatedReview.setUserId(user.getId());
        updatedReview.setFilmId(filmId);

        mockMvc.perform(put("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedReview)));

        List<FeedEvent> events = getFeed(user.getId());
        assertThat(events).hasSize(2);
        assertThat(events.get(0).getOperation()).isEqualTo(OperationType.UPDATE);
        assertThat(events.get(1).getOperation()).isEqualTo(OperationType.ADD);
    }

    @Test
    void getFeed_shouldContainReviewRemoval() throws Exception {
        User user = createUser("belyash");
        int filmId = createFilm("Операция Ы");

        Review review = new Review();
        review.setContent("Классика");
        review.setPositive(true);
        review.setUserId(user.getId());
        review.setFilmId(filmId);
        String response = mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(review)))
                .andReturn().getResponse().getContentAsString();

        int reviewId = objectMapper.readValue(response, Review.class).getReviewId();

        mockMvc.perform(delete("/reviews/" + reviewId));

        List<FeedEvent> events = getFeed(user.getId());
        assertThat(events).hasSize(2);
        assertThat(events.get(0).getOperation()).isEqualTo(OperationType.REMOVE);
        assertThat(events.get(1).getOperation()).isEqualTo(OperationType.ADD);
    }

    private List<FeedEvent> getFeed(int userId) throws Exception {
        String response = mockMvc.perform(get("/users/" + userId + "/feed"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readValue(response, new TypeReference<>() {
        });
    }

    private User createUser(String login) {
        jdbcTemplate.update(
                "INSERT INTO users (email, login, name, birthday) VALUES (?, ?, ?, ?)",
                login + "@mail.com", login, login, LocalDate.of(2000, 1, 1)
        );
        Integer userId = jdbcTemplate.queryForObject("SELECT user_id FROM users WHERE login = ?", Integer.class, login);
        User user = new User();
        user.setId(userId);
        user.setLogin(login);
        return user;
    }

    private int createFilm(String name) {
        jdbcTemplate.update(
                "INSERT INTO films (name, description, release_date, duration, mpa_id) VALUES (?, ?, ?, ?, ?)",
                name, "Description", LocalDate.of(2000, 1, 1), 100, 1
        );
        return jdbcTemplate.queryForObject("SELECT film_id FROM films WHERE name = ?", Integer.class, name);
    }
}
