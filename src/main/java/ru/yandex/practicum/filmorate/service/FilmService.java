package ru.yandex.practicum.filmorate.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.EventType;
import ru.yandex.practicum.filmorate.model.FeedEvent;
import ru.yandex.practicum.filmorate.model.OperationType;
import ru.yandex.practicum.filmorate.storage.feed.FeedStorage;
import ru.yandex.practicum.filmorate.storage.film.FilmStorage;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;
import ru.yandex.practicum.filmorate.storage.genre.GenreStorage;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
public class FilmService {

    private final FilmStorage filmStorage;
    private final UserStorage userStorage;
    private final FeedStorage feedStorage;
    private final GenreStorage genreStorage;

    public FilmService(
            @Qualifier("filmDbStorage") FilmStorage filmStorage,
            @Qualifier("userDbStorage") UserStorage userStorage,
            @Qualifier("feedDbStorage") FeedStorage feedStorage,
            @Qualifier("genreDbStorage") GenreStorage genreStorage
    ) {
        this.filmStorage = filmStorage;
        this.userStorage = userStorage;
        this.feedStorage = feedStorage;
        this.genreStorage = genreStorage;
    }

    public Film addFilm(Film film) {
        return filmStorage.addFilm(film);
    }

    public void deleteFilm(int id) {
        getFilmById(id);
        filmStorage.deleteFilm(id);
    }

    public Film updateFilm(Film film) {
        return filmStorage.updateFilm(film);
    }

    public List<Film> getAllFilms() {
        return filmStorage.getAllFilms();
    }

    public Film getFilmById(int id) {
        return filmStorage.getFilmById(id)
                .orElseThrow(() -> new NotFoundException("Фильм с id=" + id + " не найден"));
    }

    @Transactional
    public void addLike(int filmId, int userId) {
        getFilmById(filmId);
        userStorage.getUserById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь с id=" + userId + " не найден"));
        filmStorage.addLike(filmId, userId);
        FeedEvent event = new FeedEvent();
        event.setEventType(EventType.LIKE);
        event.setOperation(OperationType.ADD);
        event.setUserId(userId);
        event.setEntityId(filmId);
        event.setTimestamp(Instant.now().toEpochMilli());
        feedStorage.addEvent(event);
    }

    @Transactional
    public void removeLike(int filmId, int userId) {
        getFilmById(filmId);
        userStorage.getUserById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь с id=" + userId + " не найден"));
        FeedEvent event = new FeedEvent();
        event.setEventType(EventType.LIKE);
        event.setOperation(OperationType.REMOVE);
        event.setUserId(userId);
        event.setEntityId(filmId);
        event.setTimestamp(Instant.now().toEpochMilli());
        feedStorage.addEvent(event);
        filmStorage.removeLike(filmId, userId);
    }

    public List<Film> getPopularFilms(int count, Integer genreId, Integer year) {
        if (count <= 0) {
            throw new ValidationException("Параметр count должен быть положительным числом");
        }

        if (genreId != null) {
            genreStorage.getGenreById(genreId)
                    .orElseThrow(() -> new NotFoundException(
                            "Жанр с id=" + genreId + " не найден"
                    ));
        }

        return filmStorage.getPopularFilms(count, genreId, year);
    }

    public List<Film> getFilmsByDirector(int directorId, String sortBy) {
        if (sortBy == null || (!sortBy.equals("year") && !sortBy.equals("likes"))) {
            throw new ValidationException("Параметр sortBy должен быть 'year' или 'likes'");
        }
        return filmStorage.getFilmsByDirector(directorId, sortBy);
    }

    public List<Film> searchFilms(String query, String by) {
        if (query == null || query.trim().isEmpty()) {
            return List.of();
        }

        if (by == null || by.trim().isEmpty()) {
            by = "title,director";
        }

        String lowerBy = by.toLowerCase();
        if (!lowerBy.equals("title") && !lowerBy.equals("director") &&
                !lowerBy.equals("title,director") && !lowerBy.equals("director,title")) {
            throw new ValidationException("Параметр by может содержать только 'title' и/или 'director'");
        }
        return filmStorage.searchFilms(query, by);
    }

    public List<Film> getCommonFilms(int userId, int friendId) {
        userStorage.getUserById(userId)
                .orElseThrow(() -> new NotFoundException(
                        "Пользователь с id=" + userId + " не найден"
                ));

        userStorage.getUserById(friendId)
                .orElseThrow(() -> new NotFoundException(
                        "Пользователь с id=" + friendId + " не найден"
                ));

        return filmStorage.getCommonFilms(userId, friendId);
    }
}
