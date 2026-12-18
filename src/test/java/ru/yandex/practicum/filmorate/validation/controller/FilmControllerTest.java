package ru.yandex.practicum.filmorate.validation.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Mpa;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FilmControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void getFilmById_shouldReturn404ForMissing() throws Exception {
        mockMvc.perform(get("/films/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void addFilm_shouldReturnOk() throws Exception {
        Film film = new Film();
        film.setName("belyash");
        film.setDescription("belyash");
        film.setReleaseDate(LocalDate.of(2000, 1, 1));
        film.setDuration(120);
        film.setMpa(new Mpa(1, "G"));

        mockMvc.perform(post("/films")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(film)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("belyash"));
    }

    @Test
    void deleteFilm_shouldReturnOk() throws Exception {
        Film film = new Film();
        film.setName("belyash");
        film.setDescription("belyash");
        film.setReleaseDate(LocalDate.of(2000, 1, 1));
        film.setDuration(120);
        film.setMpa(new Mpa(1, "G"));
        String response = mockMvc.perform(post("/films")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(film)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        Film createdFilm = objectMapper.readValue(response, Film.class);
        mockMvc.perform(delete("/films/" + createdFilm.getId())).andExpect(status().isOk());
    }

    @Test
    void deleteFilm_shouldReturn404ForMissing() throws Exception {
        mockMvc.perform(delete("/films/999")).andExpect(status().isNotFound());
    }

    @Test
    void getPopularFilms_shouldReturnOkWithoutFilters() throws Exception {
        mockMvc.perform(get("/films/popular"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));
    }

    @Test
    void getPopularFilms_shouldAcceptCountParameter() throws Exception {
        mockMvc.perform(get("/films/popular")
                        .param("count", "5"))
                .andExpect(status().isOk());
    }

    @Test
    void getPopularFilms_shouldAcceptGenreIdParameter() throws Exception {
        mockMvc.perform(get("/films/popular")
                        .param("genreId", "1"))
                .andExpect(status().isOk());
    }

    @Test
    void getPopularFilms_shouldAcceptYearParameter() throws Exception {
        mockMvc.perform(get("/films/popular")
                        .param("year", "2026"))
                .andExpect(status().isOk());
    }

    @Test
    void getPopularFilms_shouldAcceptAllParameters() throws Exception {
        mockMvc.perform(get("/films/popular")
                        .param("count", "5")
                        .param("genreId", "1")
                        .param("year", "2026"))
                .andExpect(status().isOk());
    }
}
