package ru.yandex.practicum.filmorate.storage.director;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Director;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class DirectorDbStorage implements DirectorStorage {
    private final JdbcTemplate jdbcTemplate;
    private final DirectorRowMapper directorRowMapper;

    @Override
    public Director addDirector(Director director) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    "INSERT INTO directors (director_name) VALUES (?)",
                    Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, director.getName());
            return ps;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("База данных не вернула id созданного режиссера");
        }
        director.setId(key.intValue());
        return director;
    }

    @Override
    public Optional<Director> getDirectorById(int id) {
        List<Director> directors = jdbcTemplate.query(
                "SELECT * FROM directors WHERE director_id = ?", directorRowMapper, id);
        return directors.stream().findFirst();
    }

    @Override
    public List<Director> getAllDirectors() {
        return jdbcTemplate.query("SELECT * FROM directors ORDER BY director_id", directorRowMapper);
    }

    @Override
    public Director updateDirector(Director director) {
        int updated = jdbcTemplate.update(
                "UPDATE directors SET director_name = ? WHERE director_id = ?",
                director.getName(), director.getId());
        if (updated == 0) {
            throw new NotFoundException("Режиссер с id=" + director.getId() + " не найден");
        }
        return director;
    }

    @Override
    public void deleteDirector(int id) {
        int deleted = jdbcTemplate.update("DELETE FROM directors WHERE director_id = ?", id);
        if (deleted == 0) {
            throw new NotFoundException("Режиссер с id=" + id + " не найден");
        }
    }
}