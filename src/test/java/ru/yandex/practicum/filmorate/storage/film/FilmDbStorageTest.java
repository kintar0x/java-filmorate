
package ru.yandex.practicum.filmorate.storage.film;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.yandex.practicum.filmorate.model.Director;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.Mpa;
import ru.yandex.practicum.filmorate.storage.director.DirectorRowMapper;
import ru.yandex.practicum.filmorate.storage.genre.GenreRowMapper;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import({FilmDbStorage.class, FilmRowMapper.class, GenreRowMapper.class,  DirectorRowMapper.class})
class FilmDbStorageTest {

    @Autowired
    private FilmDbStorage filmStorage;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Film newFilm() {
        Film film = new Film();
        film.setName("Film");
        film.setDescription("Description");
        film.setReleaseDate(LocalDate.of(2000, 1, 1));
        film.setDuration(100);
        film.setMpa(new Mpa(1, "G"));
        film.setGenres(List.of(
                new Genre(1, "Комедия"),
                new Genre(2, "Драма")
        ));
        return film;
    }

    private int createUser(String login) {
        jdbcTemplate.update(
                "INSERT INTO users (email, login, name, birthday) VALUES (?, ?, ?, ?)",
                login + "@mail.com",
                login,
                login,
                LocalDate.of(2000, 1, 1)
        );

        return jdbcTemplate.queryForObject(
                "SELECT user_id FROM users WHERE login = ?",
                Integer.class,
                login
        );
    }

    @Test
    void shouldAddAndGetFilmWithGenresAndMpa() {
        Film created = filmStorage.addFilm(newFilm());

        Film loaded = filmStorage.getFilmById(created.getId()).orElseThrow();

        assertThat(loaded.getName()).isEqualTo("Film");
        assertThat(loaded.getMpa().getName()).isEqualTo("G");
        assertThat(loaded.getGenres())
                .extracting(Genre::getId)
                .containsExactly(1, 2);
    }

    @Test
    void shouldUpdateFilmAndRelations() {
        Film film = filmStorage.addFilm(newFilm());

        film.setName("Updated");
        film.setGenres(List.of(new Genre(3, "Мультфильм")));
        film.setMpa(new Mpa(2, "PG"));

        filmStorage.updateFilm(film);

        Film loaded = filmStorage.getFilmById(film.getId()).orElseThrow();

        assertThat(loaded.getName()).isEqualTo("Updated");
        assertThat(loaded.getGenres())
                .extracting(Genre::getId)
                .containsExactly(3);
        assertThat(loaded.getMpa().getName()).isEqualTo("PG");
    }

    @Test
    void shouldGetAllAndDeleteFilm() {
        Film film = filmStorage.addFilm(newFilm());

        assertThat(filmStorage.getAllFilms()).hasSize(1);

        filmStorage.deleteFilm(film.getId());

        assertThat(filmStorage.getFilmById(film.getId())).isEmpty();
    }

    @Test
    void shouldAddAndRemoveLike() {
        Film film = filmStorage.addFilm(newFilm());
        int userId = createUser("likeUser");

        filmStorage.addLike(film.getId(), userId);

        Integer likesCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM likes WHERE film_id = ? AND user_id = ?",
                Integer.class,
                film.getId(),
                userId
        );

        assertThat(likesCount).isEqualTo(1);

        filmStorage.addLike(film.getId(), userId);

        likesCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM likes WHERE film_id = ? AND user_id = ?",
                Integer.class,
                film.getId(),
                userId
        );

        assertThat(likesCount).isEqualTo(1);

        filmStorage.removeLike(film.getId(), userId);

        likesCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM likes WHERE film_id = ? AND user_id = ?",
                Integer.class,
                film.getId(),
                userId
        );

        assertThat(likesCount).isZero();
    }

    @Test
    void shouldGetPopularFilms() {
        filmStorage.addFilm(newFilm());

        Film secondFilm = newFilm();
        secondFilm.setName("Second Film");
        secondFilm.setGenres(List.of(new Genre(1, "Комедия")));
        secondFilm = filmStorage.addFilm(secondFilm);

        Film thirdFilm = newFilm();
        thirdFilm.setName("Third Film");
        thirdFilm.setGenres(List.of(new Genre(2, "Драма")));
        thirdFilm = filmStorage.addFilm(thirdFilm);

        int firstUser = createUser("firstUser");
        int secondUser = createUser("secondUser");
        int thirdUser = createUser("thirdUser");

        filmStorage.addLike(secondFilm.getId(), firstUser);
        filmStorage.addLike(secondFilm.getId(), secondUser);
        filmStorage.addLike(thirdFilm.getId(), thirdUser);

        filmStorage.getPopularFilms(2, null, null);

        List<Film> popularFilms = filmStorage.getPopularFilms(2, null, null);

        assertThat(popularFilms)
                .extracting(Film::getId)
                .containsExactly(secondFilm.getId(), thirdFilm.getId());

        assertThat(popularFilms)
                .extracting(Film::getName)
                .containsExactly("Second Film", "Third Film");
    }

    @Test
    void shouldAddAndUpdateDirectorsForFilm() {
        jdbcTemplate.update("INSERT INTO directors (director_name) VALUES ('Михаил Пушкин')");
        int directorId = jdbcTemplate.queryForObject("SELECT director_id FROM directors WHERE director_name = 'Михаил Пушкин'", Integer.class);

        Film film = newFilm();
        Director director = new Director(directorId, "Михаил Пушкин");
        film.setDirectors(new java.util.LinkedHashSet<>(List.of(director)));

        Film created = filmStorage.addFilm(film);

        Film loaded = filmStorage.getFilmById(created.getId()).orElseThrow();
        assertThat(loaded.getDirectors())
                .extracting(Director::getName)
                .containsExactly("Михаил Пушкин");

        jdbcTemplate.update("INSERT INTO directors (director_name) VALUES ('Квентин Тренбли')");
        int newDirectorId = jdbcTemplate.queryForObject("SELECT director_id FROM directors WHERE director_name = 'Квентин Тренбли'", Integer.class);

        loaded.setDirectors(new java.util.LinkedHashSet<>(List.of(new Director(newDirectorId, "Квентин Тренбли"))));
        filmStorage.updateFilm(loaded);

        Film updated = filmStorage.getFilmById(created.getId()).orElseThrow();
        assertThat(updated.getDirectors())
                .extracting(Director::getName)
                .containsExactly("Квентин Тренбли");
    }

    @Test
    void shouldGetFilmsByDirectorSortedByLikesAndYear() {
        jdbcTemplate.update("INSERT INTO directors (director_name) VALUES ('Пушкин')");
        int directorId = jdbcTemplate.queryForObject("SELECT director_id FROM directors WHERE director_name = 'Пушкин'", Integer.class);
        Director director = new Director(directorId, "Пушкин");

        Film film1 = newFilm();
        film1.setName("Старый фильм");
        film1.setReleaseDate(LocalDate.of(2000, 1, 1));
        film1.setDirectors(new java.util.LinkedHashSet<>(List.of(director)));
        film1 = filmStorage.addFilm(film1);

        Film film2 = newFilm();
        film2.setName("Новый фильм");
        film2.setReleaseDate(LocalDate.of(2020, 1, 1));
        film2.setDirectors(new java.util.LinkedHashSet<>(List.of(director)));
        film2 = filmStorage.addFilm(film2);

        List<Film> byYear = filmStorage.getFilmsByDirector(directorId, "year");
        assertThat(byYear)
                .extracting(Film::getName)
                .containsExactly("Старый фильм", "Новый фильм");

        int userId = createUser("fan");
        filmStorage.addLike(film2.getId(), userId);

        List<Film> byLikes = filmStorage.getFilmsByDirector(directorId, "likes");
        assertThat(byLikes)
                .extracting(Film::getName)
                .containsExactly("Новый фильм", "Старый фильм");
    }

    @Test
    void shouldKeepFilmAfterDirectorDeletion() {
        jdbcTemplate.update("INSERT INTO directors (director_name) VALUES ('Пушкин')");
        int directorId = jdbcTemplate.queryForObject("SELECT director_id FROM directors WHERE director_name = 'Пушкин'", Integer.class);
        Director director = new Director(directorId, "Пушкин");

        Film film = newFilm();
        film.setDirectors(new java.util.LinkedHashSet<>(List.of(director)));
        Film created = filmStorage.addFilm(film);

        jdbcTemplate.update("DELETE FROM directors WHERE director_id = ?", directorId);

        Film loaded = filmStorage.getFilmById(created.getId()).orElseThrow();
        assertThat(loaded.getDirectors()).isEmpty();
    }

    @Test
    void shouldSearchFilmsByTitleAndDirector() {
        jdbcTemplate.update("INSERT INTO directors (director_name) VALUES ('Нолан')");
        int directorId = jdbcTemplate.queryForObject("SELECT director_id FROM directors WHERE director_name = 'Нолан'", Integer.class);
        Director director = new Director(directorId, "Нолан");

        Film filmByDirector = newFilm();
        filmByDirector.setName("Начало");
        filmByDirector.setDirectors(new java.util.LinkedHashSet<>(List.of(director)));
        filmStorage.addFilm(filmByDirector);

        Film filmByTitle = newFilm();
        filmByTitle.setName("Крадущийся тигр");
        filmStorage.addFilm(filmByTitle);

        List<Film> byTitle = filmStorage.searchFilms("крад", "title");
        assertThat(byTitle)
                .extracting(Film::getName)
                .containsExactly("Крадущийся тигр");

        List<Film> byDirector = filmStorage.searchFilms("нолан", "director");
        assertThat(byDirector)
                .extracting(Film::getName)
                .containsExactly("Начало");
    }

    @Test
    void shouldReturnFilmLikedByBothUsers() {
        int firstUserId = createUser("first");
        int secondUserId = createUser("second");

        Film film = filmStorage.addFilm(newFilm());

        filmStorage.addLike(film.getId(), firstUserId);
        filmStorage.addLike(film.getId(), secondUserId);

        List<Film> commonFilms = filmStorage.getCommonFilms(firstUserId, secondUserId);

        assertThat(commonFilms)
                .extracting(Film::getId)
                .containsExactly(film.getId());
    }

    @Test
    void shouldNotReturnFilmLikedByOnlyOneUser() {
        int firstUserId = createUser("first");
        int secondUserId = createUser("second");

        Film film = filmStorage.addFilm(newFilm());

        filmStorage.addLike(film.getId(), firstUserId);

        List<Film> commonFilms = filmStorage.getCommonFilms(firstUserId, secondUserId);

        assertThat(commonFilms).isEmpty();
    }

    @Test
    void shouldSortCommonFilmsByPopularity() {
        int firstUserId = createUser("first");
        int secondUserId = createUser("second");
        int thirdUserId = createUser("third");
        int fourthUserId = createUser("fourth");

        Film lessPopularFilm = filmStorage.addFilm(newFilm());
        Film morePopularFilm = filmStorage.addFilm(newFilm());
        Film leastPopularFilm = filmStorage.addFilm(newFilm());

        // Первый и второй пользователи лайкают все три фильма
        filmStorage.addLike(lessPopularFilm.getId(), firstUserId);
        filmStorage.addLike(lessPopularFilm.getId(), secondUserId);

        filmStorage.addLike(morePopularFilm.getId(), firstUserId);
        filmStorage.addLike(morePopularFilm.getId(), secondUserId);

        filmStorage.addLike(leastPopularFilm.getId(), firstUserId);
        filmStorage.addLike(leastPopularFilm.getId(), secondUserId);

        // Дополнительные лайки повышают популярность отдельных фильмов
        filmStorage.addLike(lessPopularFilm.getId(), thirdUserId);

        filmStorage.addLike(morePopularFilm.getId(), thirdUserId);
        filmStorage.addLike(morePopularFilm.getId(), fourthUserId);

        List<Film> commonFilms = filmStorage.getCommonFilms(firstUserId, secondUserId);

        assertThat(commonFilms)
                .extracting(Film::getId)
                .containsExactly(
                        morePopularFilm.getId(),
                        lessPopularFilm.getId(),
                        leastPopularFilm.getId()
                );
    }

    @Test
    void shouldReturnEmptyListWhenUsersHaveNoCommonFilms() {
        int firstUserId = createUser("first");
        int secondUserId = createUser("second");

        Film firstFilm = filmStorage.addFilm(newFilm());
        Film secondFilm = filmStorage.addFilm(newFilm());

        filmStorage.addLike(firstFilm.getId(), firstUserId);
        filmStorage.addLike(secondFilm.getId(), secondUserId);

        List<Film> commonFilms = filmStorage.getCommonFilms(firstUserId, secondUserId);

        assertThat(commonFilms).isEmpty();
    }

    @Test
    void shouldReturnEmptyIfNoLikes() {
        int userId = createUser("emptyUser");

        List<Film> recommendations = filmStorage.getRecommendedFilms(userId, 10);

        assertThat(recommendations).isEmpty();
    }

    @Test
    void shouldReturnEmptyIfNoOverlap() {
        Film film1 = filmStorage.addFilm(newFilm());
        Film film2 = filmStorage.addFilm(newFilm());
        film2.setName("Other Film");
        int user1 = createUser("user1");
        int user2 = createUser("user2");
        filmStorage.addLike(film1.getId(), user1);
        filmStorage.addLike(film2.getId(), user2);

        List<Film> recommendations = filmStorage.getRecommendedFilms(user1, 10);

        assertThat(recommendations).isEmpty();
    }

    @Test
    void shouldReturnRecommendationsIfOverlap() {
        Film targetFilm = filmStorage.addFilm(newFilm());
        Film recommendedFilm = newFilm();
        recommendedFilm.setName("Супер фильм");
        recommendedFilm = filmStorage.addFilm(recommendedFilm);
        int targetUser = createUser("Вася");
        int similarUser = createUser("Петя");
        filmStorage.addLike(targetFilm.getId(), targetUser);
        filmStorage.addLike(targetFilm.getId(), similarUser);
        filmStorage.addLike(recommendedFilm.getId(), similarUser);

        List<Film> recommendations = filmStorage.getRecommendedFilms(targetUser, 10);

        assertThat(recommendations).extracting(Film::getId).containsExactly(recommendedFilm.getId());
        assertThat(recommendations).extracting(Film::getName).containsExactly("Супер фильм");
    }


    @Test
    void shouldGetPopularFilmsByGenre() {
        Film comedyFilm = filmStorage.addFilm(newFilm());

        Film dramaFilm = newFilm();
        dramaFilm.setName("Drama Film");
        dramaFilm.setGenres(List.of(new Genre(2, "Драма")));
        dramaFilm = filmStorage.addFilm(dramaFilm);

        int userId = createUser("genreFan");

        filmStorage.addLike(comedyFilm.getId(), userId);
        filmStorage.addLike(dramaFilm.getId(), userId);

        List<Film> films = filmStorage.getPopularFilms(10, 1, null);

        assertThat(films)
                .extracting(Film::getId)
                .containsExactly(comedyFilm.getId());
    }


    @Test
    void shouldGetPopularFilmsByYear() {
        Film oldFilm = filmStorage.addFilm(newFilm());

        Film newFilm = newFilm();
        newFilm.setName("New Film");
        newFilm.setReleaseDate(LocalDate.of(2020, 1, 1));
        newFilm = filmStorage.addFilm(newFilm);

        int userId = createUser("yearFan");

        filmStorage.addLike(oldFilm.getId(), userId);
        filmStorage.addLike(newFilm.getId(), userId);

        List<Film> films = filmStorage.getPopularFilms(10, null, 2020);

        assertThat(films)
                .extracting(Film::getId)
                .containsExactly(newFilm.getId());
    }


    @Test
    void shouldGetPopularFilmsByGenreAndYear() {
        Film matchingFilm = newFilm();
        matchingFilm.setReleaseDate(LocalDate.of(2020, 1, 1));
        matchingFilm = filmStorage.addFilm(matchingFilm);

        Film wrongGenreFilm = newFilm();
        wrongGenreFilm.setName("Drama Film");
        wrongGenreFilm.setReleaseDate(LocalDate.of(2020, 1, 1));
        wrongGenreFilm.setGenres(List.of(new Genre(2, "Драма")));
        wrongGenreFilm = filmStorage.addFilm(wrongGenreFilm);

        Film wrongYearFilm = newFilm();
        wrongYearFilm.setName("Old Comedy");
        wrongYearFilm.setReleaseDate(LocalDate.of(2000, 1, 1));
        wrongYearFilm = filmStorage.addFilm(wrongYearFilm);

        int userId = createUser("combinedFan");

        filmStorage.addLike(matchingFilm.getId(), userId);
        filmStorage.addLike(wrongGenreFilm.getId(), userId);
        filmStorage.addLike(wrongYearFilm.getId(), userId);

        List<Film> films = filmStorage.getPopularFilms(10, 1, 2020);

        assertThat(films)
                .extracting(Film::getId)
                .containsExactly(matchingFilm.getId());
    }
}
