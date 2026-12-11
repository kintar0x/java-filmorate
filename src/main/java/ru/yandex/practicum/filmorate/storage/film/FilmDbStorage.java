package ru.yandex.practicum.filmorate.storage.film;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Director;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.Mpa;
import ru.yandex.practicum.filmorate.storage.director.DirectorRowMapper;
import ru.yandex.practicum.filmorate.storage.genre.GenreRowMapper;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.*;

@Repository("filmDbStorage")
@RequiredArgsConstructor
public class FilmDbStorage implements FilmStorage {
    private final JdbcTemplate jdbcTemplate;
    private final FilmRowMapper filmRowMapper;
    private final GenreRowMapper genreRowMapper;
    private final DirectorRowMapper directorRowMapper;

    @Override
    @Transactional
    public Film addFilm(Film film) {
        validateMpa(film);
        validateGenres(film);

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO films (name, description, release_date, duration, mpa_id)
                    VALUES (?, ?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);

            statement.setString(1, film.getName());
            statement.setString(2, film.getDescription());
            statement.setDate(3, Date.valueOf(film.getReleaseDate()));
            statement.setInt(4, film.getDuration());
            statement.setInt(5, film.getMpa().getId());

            return statement;
        }, keyHolder);

        Number key = keyHolder.getKey();

        if (key == null) {
            throw new IllegalStateException(
                    "База данных не вернула id созданного фильма"
            );
        }

        film.setId(key.intValue());
        saveGenres(film);
        loadMpa(film);
        saveDirectors(film);

        return getFilmById(film.getId())
                .orElseThrow(() -> new NotFoundException(
                        "Фильм с id=" + film.getId() + " не найден"
                ));
    }

    @Override
    @Transactional
    public Film updateFilm(Film film) {
        validateMpa(film);
        validateGenres(film);

        int updated = jdbcTemplate.update("""
                        UPDATE films
                        SET name = ?, description = ?, release_date = ?, duration = ?, mpa_id = ?
                        WHERE film_id = ?
                        """,
                film.getName(),
                film.getDescription(),
                Date.valueOf(film.getReleaseDate()),
                film.getDuration(),
                film.getMpa().getId(),
                film.getId()
        );

        if (updated == 0) {
            throw new NotFoundException(
                    "Фильм с id=" + film.getId() + " не найден"
            );
        }

        saveGenres(film);
        loadMpa(film);
        saveDirectors(film);

        return getFilmById(film.getId())
                .orElseThrow(() -> new NotFoundException(
                        "Фильм с id=" + film.getId() + " не найден"
                ));
    }

    @Override
    @Transactional
    public void deleteFilm(int id) {
        int deletedRows = jdbcTemplate.update(
                "DELETE FROM films WHERE film_id = ?",
                id
        );

        if (deletedRows == 0) {
            throw new NotFoundException("Фильм с id " + id + " не найден");
        }
    }

    @Override
    public Optional<Film> getFilmById(int id) {
        List<Film> films = jdbcTemplate.query(
                "SELECT * FROM films WHERE film_id = ?", filmRowMapper, id);
        if (films.isEmpty()) {
            return Optional.empty();
        }
        Film film = films.getFirst();
        loadRelatedData(film);
        return Optional.of(film);
    }

    @Override
    public List<Film> getAllFilms() {
        List<Film> films = jdbcTemplate.query(
                "SELECT * FROM films ORDER BY film_id", filmRowMapper);
        films.forEach(this::loadRelatedData);
        return films;
    }

    private void loadRelatedData(Film film) {
        loadGenres(film);
        loadMpa(film);
        loadDirectors(film);
    }

    private void validateMpa(Film film) {
        if (film.getMpa() == null) {
            throw new NotFoundException("Указанный рейтинг MPA не найден");
        }

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM mpa WHERE mpa_id = ?",
                Integer.class,
                film.getMpa().getId()
        );

        if (count == null || count == 0) {
            throw new NotFoundException("Указанный рейтинг MPA не найден");
        }
    }

    private void validateGenres(Film film) {
        if (film.getGenres() == null) {
            film.setGenres(List.of());
            return;
        }
        for (Genre genre : film.getGenres()) {
            if (genre == null) {
                throw new NotFoundException("Передан пустой жанр");
            }
            Integer count = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM genres WHERE genre_id = ?", Integer.class, genre.getId());
            if (count == null || count == 0) {
                throw new NotFoundException("Жанр с id=" + genre.getId() + " не найден");
            }
        }
    }

    private void loadMpa(Film film) {
        Mpa mpa = jdbcTemplate.queryForObject("""
                        SELECT mpa_id, name FROM mpa WHERE mpa_id = ?
                        """, (rs, rowNum) -> new Mpa(rs.getInt("mpa_id"), rs.getString("name")),
                film.getMpa().getId());
        film.setMpa(mpa);
    }

    private void loadGenres(Film film) {
        List<Genre> genres = jdbcTemplate.query("""
                SELECT g.genre_id, g.name
                FROM genres g
                JOIN film_genres fg ON fg.genre_id = g.genre_id
                WHERE fg.film_id = ?
                ORDER BY g.genre_id
                """, genreRowMapper, film.getId());
        film.setGenres(genres);
    }

    private void saveGenres(Film film) {
        jdbcTemplate.update("DELETE FROM film_genres WHERE film_id = ?", film.getId());
        if (film.getGenres() == null) {
            return;
        }
        Set<Integer> genreIds = new LinkedHashSet<>();
        for (Genre genre : film.getGenres()) {
            genreIds.add(genre.getId());
        }
        for (Integer genreId : genreIds) {
            jdbcTemplate.update("INSERT INTO film_genres (film_id, genre_id) VALUES (?, ?)",
                    film.getId(), genreId);
        }
    }

    private void loadDirectors(Film film) {
        List<Director> directors = jdbcTemplate.query("""
            SELECT d.director_id, d.director_name
            FROM directors d
            JOIN film_directors fd ON fd.director_id = d.director_id
            WHERE fd.film_id = ?
            ORDER BY d.director_id
            """, directorRowMapper, film.getId());

        film.setDirectors(new LinkedHashSet<>(directors));
    }

    private void saveDirectors(Film film) {

        if (film.getDirectors() == null) {
            return;
        }

        jdbcTemplate.update("DELETE FROM film_directors WHERE film_id = ?", film.getId());

        if (film.getDirectors().isEmpty()) {
            return;
        }

        for (Director director : film.getDirectors()) {
            jdbcTemplate.update("INSERT INTO film_directors (film_id, director_id) VALUES (?, ?)",
                    film.getId(), director.getId());
        }
    }


    @Override
    public void addLike(int filmId, int userId) {
        jdbcTemplate.update("MERGE INTO likes (film_id, user_id) KEY (film_id, user_id) VALUES (?, ?)",
                filmId, userId);
    }

    @Override
    public void removeLike(int filmId, int userId) {
        jdbcTemplate.update("DELETE FROM likes WHERE film_id = ? AND user_id = ?", filmId, userId);
    }


    @Override
    public List<Film> getPopularFilms(int count, Integer genreId, Integer year) {
        StringBuilder sql = new StringBuilder("""
            SELECT f.*
            FROM films f
            LEFT JOIN likes l ON l.film_id = f.film_id
            WHERE 1 = 1
            """);

        List<Object> params = new ArrayList<>();

        if (genreId != null) {
            sql.append("""
                AND EXISTS (
                    SELECT 1
                    FROM film_genres fg
                    WHERE fg.film_id = f.film_id
                      AND fg.genre_id = ?
                )
                """);
            params.add(genreId);
        }

        if (year != null) {
            sql.append(" AND EXTRACT(YEAR FROM f.release_date) = ? ");
            params.add(year);
        }

        sql.append("""
            GROUP BY f.film_id
            ORDER BY COUNT(l.user_id) DESC, f.film_id
            LIMIT ?
            """);

        params.add(count);

        List<Film> films = jdbcTemplate.query(
                sql.toString(),
                filmRowMapper,
                params.toArray()
        );

        films.forEach(this::loadRelatedData);
        return films;
    }

    @Override
    public List<Film> getFilmsByDirector(int directorId, String sortBy) {

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM directors WHERE director_id = ?",
                Integer.class,
                directorId
        );
        if (count == null || count == 0) {
            throw new NotFoundException("Режиссер с id=" + directorId + " не найден");
        }

        String orderBy;
        if ("year".equalsIgnoreCase(sortBy)) {
            orderBy = "ORDER BY f.release_date ASC";
        } else {
            orderBy = "ORDER BY COUNT(l.user_id) DESC, f.film_id";
        }

        String sql = String.format("""
                SELECT f.*
                FROM films f
                JOIN film_directors fd ON f.film_id = fd.film_id
                LEFT JOIN likes l ON l.film_id = f.film_id
                WHERE fd.director_id = ?
                GROUP BY f.film_id
                %s
                """, orderBy);

        List<Film> films = jdbcTemplate.query(sql, filmRowMapper, directorId);

        films.forEach(this::loadRelatedData);

        return films;
    }

    @Override
    public List<Film> searchFilms(String query, String by) {
        if (query == null || query.trim().isEmpty()) {
            return List.of();
        }

        String searchPattern = "%" + query.toLowerCase().trim() + "%";
        List<Object> params = new ArrayList<>();

        boolean searchByTitle = by != null && by.toLowerCase().contains("title");
        boolean searchByDirector = by != null && by.toLowerCase().contains("director");

        StringBuilder sql = new StringBuilder("""
               SELECT f.*
               FROM films AS f
               LEFT JOIN film_directors AS fd ON f.film_id=fd.film_id
               LEFT JOIN directors AS d ON fd.director_id=d.director_id
               LEFT JOIN likes AS l ON l.film_id=f.film_id
               WHERE 1=1
               """);

        if (searchByDirector && searchByTitle) {
            sql.append(" AND (LOWER(f.name) LIKE ? OR LOWER(d.director_name) LIKE ?) ");
            params.add(searchPattern);
            params.add(searchPattern);
        } else if (searchByTitle) {
            sql.append(" AND (LOWER(f.name) LIKE ?) ");
            params.add(searchPattern);
        } else if (searchByDirector) {
            sql.append(" AND (LOWER(d.director_name) LIKE ?) ");
            params.add(searchPattern);
        } else {
            return List.of();
        }

        sql.append("""
                GROUP BY f.film_id
                ORDER BY COUNT (l.user_id) DESC, f.film_id
                """);
        List<Film> films = jdbcTemplate.query(sql.toString(), filmRowMapper, params.toArray());
        films.forEach(this::loadRelatedData);
        return films;
    }

    @Override
    public List<Film> getCommonFilms(int userId, int friendId) {
        List<Film> films = jdbcTemplate.query("""
            SELECT f.*
            FROM films f
            JOIN likes l1 ON f.film_id = l1.film_id
            JOIN likes l2 ON f.film_id = l2.film_id
            LEFT JOIN likes l ON f.film_id = l.film_id
            WHERE l1.user_id = ?
              AND l2.user_id = ?
            GROUP BY f.film_id
            ORDER BY COUNT(l.user_id) DESC, f.film_id
            """, filmRowMapper, userId, friendId);

        films.forEach(this::loadRelatedData);

        return films;
    }

    @Override
    public List<Film> getRecommendedFilms(int userId, int count) {
        String sql = """
            WITH
                -- Лайки юзера
                target_likes AS (
                    SELECT film_id FROM likes WHERE user_id = ?
                ),
                -- юзеры с общими лайками
                similar_users AS (
                    SELECT DISTINCT l.user_id
                    FROM likes l
                    JOIN target_likes tl ON l.film_id = tl.film_id
                    WHERE l.user_id != ?
                ),
                -- количество пересечений лайков по юзерам
                film_scores AS (
                    SELECT l.film_id, COUNT(*) as score
                    FROM likes l
                    JOIN similar_users su ON l.user_id = su.user_id
                    WHERE l.film_id NOT IN (SELECT film_id FROM target_likes)
                    GROUP BY l.film_id
                )
            SELECT f.* FROM films f
            JOIN film_scores fs ON f.film_id = fs.film_id
            ORDER BY fs.score DESC, f.film_id
            LIMIT ?
            """;

        List<Film> films = jdbcTemplate.query(sql, filmRowMapper, userId, userId, count);
        films.forEach(this::loadRelatedData);
        return films;
    }
}
