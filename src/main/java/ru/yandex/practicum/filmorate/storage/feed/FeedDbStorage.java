package ru.yandex.practicum.filmorate.storage.feed;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.model.FeedEvent;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

@Repository("feedDbStorage")
@RequiredArgsConstructor
public class FeedDbStorage implements FeedStorage {

    private final JdbcTemplate jdbcTemplate;
    private final FeedEventRowMapper feedEventRowMapper;

    @Override
    public FeedEvent addEvent(FeedEvent event) {
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO events (user_id, type, operation, entity_id, timestamp) VALUES (?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS
            );
            statement.setInt(1, event.getUserId());
            statement.setString(2, event.getEventType().name());
            statement.setString(3, event.getOperation().name());
            statement.setInt(4, event.getEntityId());
            statement.setLong(5, event.getTimestamp());
            return statement;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("База данных не вернула id созданного события");
        }

        event.setEventId(key.intValue());
        return event;
    }

    @Override
    public List<FeedEvent> getEvents(int userId) {
        return jdbcTemplate.query(
            """
                SELECT event_id, user_id, type AS event_type, operation, entity_id, timestamp
                FROM events
                WHERE user_id = ?
                ORDER BY timestamp DESC
                """,
            feedEventRowMapper,
            userId
        );
    }
}
