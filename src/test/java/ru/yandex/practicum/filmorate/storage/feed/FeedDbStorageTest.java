package ru.yandex.practicum.filmorate.storage.feed;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.model.EventType;
import ru.yandex.practicum.filmorate.model.FeedEvent;
import ru.yandex.practicum.filmorate.model.OperationType;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.user.UserDbStorage;
import ru.yandex.practicum.filmorate.storage.user.UserRowMapper;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import({FeedDbStorage.class, FeedEventRowMapper.class, UserDbStorage.class, UserRowMapper.class})
class FeedDbStorageTest {

    @Autowired
    private FeedDbStorage feedStorage;

    @Autowired
    private UserDbStorage userStorage;

    @Test
    void shouldAddEvent() {
        User user = userStorage.createUser(newUser("user1"));

        FeedEvent event = new FeedEvent();
        event.setEventType(EventType.LIKE);
        event.setOperation(OperationType.ADD);
        event.setUserId(user.getId());
        event.setEntityId(42);
        event.setTimestamp(1000L);
        FeedEvent savedEvent = feedStorage.addEvent(event);

        assertThat(savedEvent.getEventId()).isPositive();

        List<FeedEvent> feed = feedStorage.getEvents(user.getId());
        assertThat(feed).hasSize(1);
        FeedEvent recordedEvent = feed.getFirst();
        assertThat(recordedEvent.getUserId()).isEqualTo(user.getId());
        assertThat(recordedEvent.getEventType()).isEqualTo(EventType.LIKE);
        assertThat(recordedEvent.getOperation()).isEqualTo(OperationType.ADD);
        assertThat(recordedEvent.getEntityId()).isEqualTo(42);
        assertThat(recordedEvent.getTimestamp()).isEqualTo(1000L);
    }

    @Test
    void shouldReturnEmptyFeed() {
        User user = userStorage.createUser(newUser("user2"));

        List<FeedEvent> feed = feedStorage.getEvents(user.getId());

        assertThat(feed).isEmpty();
    }

    @Test
    void shouldSortEventsByTimestamp() {
        User user = userStorage.createUser(newUser("user3"));

        FeedEvent likeEvent = new FeedEvent();
        likeEvent.setEventType(EventType.LIKE);
        likeEvent.setOperation(OperationType.ADD);
        likeEvent.setUserId(user.getId());
        likeEvent.setEntityId(1);
        likeEvent.setTimestamp(3000L);
        feedStorage.addEvent(likeEvent);

        FeedEvent friendEvent = new FeedEvent();
        friendEvent.setEventType(EventType.FRIEND);
        friendEvent.setOperation(OperationType.ADD);
        friendEvent.setUserId(user.getId());
        friendEvent.setEntityId(2);
        friendEvent.setTimestamp(1000L);
        feedStorage.addEvent(friendEvent);

        FeedEvent reviewEvent = new FeedEvent();
        reviewEvent.setEventType(EventType.REVIEW);
        reviewEvent.setOperation(OperationType.ADD);
        reviewEvent.setUserId(user.getId());
        reviewEvent.setEntityId(3);
        reviewEvent.setTimestamp(2000L);
        feedStorage.addEvent(reviewEvent);

        List<FeedEvent> feed = feedStorage.getEvents(user.getId());

        assertThat(feed).hasSize(3);
        assertThat(feed.get(0).getTimestamp()).isEqualTo(1000L);
        assertThat(feed.get(1).getTimestamp()).isEqualTo(2000L);
        assertThat(feed.get(2).getTimestamp()).isEqualTo(3000L);
    }

    private User newUser(String login) {
        User user = new User();
        user.setEmail(login + "@test.test");
        user.setLogin(login);
        user.setName(login);
        user.setBirthday(LocalDate.of(2000, 1, 1));
        return user;
    }
}
