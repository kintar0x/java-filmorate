package ru.yandex.practicum.filmorate.validation.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.model.User;

import java.time.LocalDate;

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
}
