package ru.yandex.practicum.filmorate.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.EventType;
import ru.yandex.practicum.filmorate.model.FeedEvent;
import ru.yandex.practicum.filmorate.model.OperationType;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.film.FilmStorage;
import ru.yandex.practicum.filmorate.storage.feed.FeedStorage;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.time.Instant;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserStorage userStorage;
    private final FilmStorage filmStorage;
    private final FeedStorage feedStorage;

    public User createUser(User user) {
        return userStorage.createUser(user);
    }

    public User updateUser(User user) {
        return userStorage.updateUser(user);
    }

    public List<User> getAllUsers() {
        return userStorage.getAllUsers();
    }

    public User getUserById(int id) {
        return userStorage.getUserById(id)
                .orElseThrow(() -> new NotFoundException("Пользователь с id=" + id + " не найден"));
    }

    @Transactional
    public void deleteUser(int id) {
        getUserById(id);

        userStorage.deleteUser(id);
        log.info("Пользователь с id={} удалён", id);
    }

    @Transactional
    public void addFriend(int userId, int friendId) {
        if (userId == friendId) {
            throw new ValidationException("Нельзя добавить самого себя в друзья");
        }
        getUserById(userId);
        getUserById(friendId);
        userStorage.addFriend(userId, friendId);
        FeedEvent event = new FeedEvent();
        event.setEventType(EventType.FRIEND);
        event.setOperation(OperationType.ADD);
        event.setUserId(userId);
        event.setEntityId(friendId);
        event.setTimestamp(Instant.now().toEpochMilli());
        feedStorage.addEvent(event);
    }

    @Transactional
    public void removeFriend(int userId, int friendId) {
        getUserById(userId);
        getUserById(friendId);
        FeedEvent event = new FeedEvent();
        event.setEventType(EventType.FRIEND);
        event.setOperation(OperationType.REMOVE);
        event.setUserId(userId);
        event.setEntityId(friendId);
        event.setTimestamp(Instant.now().toEpochMilli());
        feedStorage.addEvent(event);
        userStorage.removeFriend(userId, friendId);
    }

    public List<FeedEvent> getFeed(int userId) {
        getUserById(userId);
        return feedStorage.getEvents(userId);
    }

    public List<User> getCommonFriends(int userId, int otherId) {
        getUserById(userId);
        getUserById(otherId);
        return userStorage.getCommonFriends(userId, otherId);
    }

    public List<User> getFriends(int userId) {
        getUserById(userId);
        return userStorage.getFriends(userId);
    }

    public List<Film> getRecommendedFilms(int userId, int count) {
        if (count <= 0) {
            throw new ValidationException("Параметр count должен быть положительным числом");
        }
        userStorage.getUserById(userId)
            .orElseThrow(() -> new NotFoundException("Пользователь с id=" + userId + " не найден"));
        return filmStorage.getRecommendedFilms(userId, count);
    }
}
