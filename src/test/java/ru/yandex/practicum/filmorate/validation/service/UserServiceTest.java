package ru.yandex.practicum.filmorate.validation.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.service.UserService;
import ru.yandex.practicum.filmorate.storage.feed.FeedStorage;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserStorage userStorage;
    @Mock
    private FeedStorage feedStorage;
    @InjectMocks
    private UserService userService;

    @Test
    void addFriend_shouldCreateOneWayRequest() {
        when(userStorage.getUserById(1)).thenReturn(Optional.of(new User()));
        when(userStorage.getUserById(2)).thenReturn(Optional.of(new User()));

        userService.addFriend(1, 2);

        verify(userStorage).addFriend(1, 2);
    }

    @Test
    void removeFriend_shouldRemoveRelationship() {
        when(userStorage.getUserById(1)).thenReturn(Optional.of(new User()));
        when(userStorage.getUserById(2)).thenReturn(Optional.of(new User()));

        userService.removeFriend(1, 2);

        verify(userStorage).removeFriend(1, 2);
    }

    @Test
    void getRecommendedFilms_shouldThrowNotFoundExceptionForMissingUser() {
        when(userStorage.getUserById(999)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> userService.getRecommendedFilms(999, 5));
    }

    @Test
    void getRecommendedFilms_shouldThrowValidationExceptionForInvalidCount() {
        assertThrows(ValidationException.class, () -> userService.getRecommendedFilms(1, 0));
        assertThrows(ValidationException.class, () -> userService.getRecommendedFilms(1, -1));
    }
}
