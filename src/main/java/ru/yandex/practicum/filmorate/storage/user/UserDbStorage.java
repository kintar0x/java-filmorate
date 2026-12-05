package ru.yandex.practicum.filmorate.storage.user;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.User;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository("userDbStorage")
@RequiredArgsConstructor
public class UserDbStorage implements UserStorage {

    private static final int CONFIRMED = 2; // Оставляем один статус, так как дружба сразу взаимная

    private final JdbcTemplate jdbcTemplate;
    private final UserRowMapper userRowMapper;

    @Override
    @Transactional
    public User createUser(User user) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO users (email, login, name, birthday) VALUES (?, ?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            statement.setString(1, user.getEmail());
            statement.setString(2, user.getLogin());
            statement.setString(3, user.getName());
            statement.setDate(4, user.getBirthday() == null ? null : Date.valueOf(user.getBirthday()));
            return statement;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("База данных не вернула id созданного пользователя");
        }
        user.setId(key.intValue());
        return user;
    }

    @Override
    @Transactional
    public User updateUser(User user) {
        Date birthday = user.getBirthday() == null ? null : Date.valueOf(user.getBirthday());
        int updated = jdbcTemplate.update("""
                UPDATE users
                SET email = ?, login = ?, name = ?, birthday = ?
                WHERE user_id = ?
                """,
                user.getEmail(), user.getLogin(), user.getName(), birthday, user.getId()
        );

        if (updated == 0) {
            throw new NotFoundException("Пользователь с id=" + user.getId() + " не найден");
        }
        return user;
    }

    @Override
    @Transactional
    public void deleteUser(int id) {
        jdbcTemplate.update("DELETE FROM users WHERE user_id = ?", id);
    }

    @Override
    public Optional<User> getUserById(int id) {
        List<User> users = jdbcTemplate.query("SELECT * FROM users WHERE user_id = ?", userRowMapper, id);
        if (users.isEmpty()) {
            return Optional.empty();
        }
        User user = users.getFirst();
        loadFriends(user);
        return Optional.of(user);
    }

    @Override
    public List<User> getAllUsers() {
        List<User> users = jdbcTemplate.query("SELECT * FROM users ORDER BY user_id", userRowMapper);
        users.forEach(this::loadFriends);
        return users;
    }

    private void loadFriends(User user) {
        List<Integer> friendIds = jdbcTemplate.query("""
                SELECT friend_id
                FROM friendships
                WHERE user_id = ?
                ORDER BY friend_id
                """,
                (rs, rowNum) -> rs.getInt("friend_id"),
                user.getId()
        );
        user.getFriends().clear();
        user.getFriends().addAll(friendIds);
    }

    @Override
    @Transactional
    public void addFriend(int userId, int friendId) {
        if (userId == friendId) {
            throw new IllegalArgumentException("Нельзя добавить самого себя в друзья");
        }

        // Добавляем дружбу в обе стороны (взаимно)
        if (friendshipExists(userId, friendId)) {
            jdbcTemplate.update("""
                    INSERT INTO friendships (user_id, friend_id, status_id)
                    VALUES (?, ?, ?)
                    """, userId, friendId, CONFIRMED);
        }

        if (friendshipExists(friendId, userId)) {
            jdbcTemplate.update("""
                    INSERT INTO friendships (user_id, friend_id, status_id)
                    VALUES (?, ?, ?)
                    """, friendId, userId, CONFIRMED);
        }
    }

    private boolean friendshipExists(int userId, int friendId) {
        Integer count = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM friendships
                WHERE user_id = ? AND friend_id = ?
                """,
                Integer.class, userId, friendId
        );
        return count == null || count <= 0;
    }

    @Override
    @Transactional
    public void removeFriend(int userId, int friendId) {
        // Удаляем в обе стороны
        jdbcTemplate.execute("PRAGMA foreign_keys = ON"); // Для H2, на всякий случай
        jdbcTemplate.update("""
                DELETE FROM friendships
                WHERE (user_id = ? AND friend_id = ?)
                   OR (user_id = ? AND friend_id = ?)
                """,
                userId, friendId, friendId, userId
        );
    }

    @Override
    public List<User> getFriends(int userId) {
        return jdbcTemplate.query("""
                SELECT u.*
                FROM users u
                JOIN friendships f ON u.user_id = f.friend_id
                WHERE f.user_id = ?
                ORDER BY u.user_id
                """,
                userRowMapper, userId
        );
    }

    @Override
    public List<User> getCommonFriends(int userId, int otherId) {
        return jdbcTemplate.query("""
                SELECT u.*
                FROM users u
                JOIN friendships f1 ON f1.friend_id = u.user_id
                JOIN friendships f2 ON f2.friend_id = u.user_id
                WHERE f1.user_id = ? AND f2.user_id = ?
                ORDER BY u.user_id
                """,
                userRowMapper, userId, otherId
        );
    }
}