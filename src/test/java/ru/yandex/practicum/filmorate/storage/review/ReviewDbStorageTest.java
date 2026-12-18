package ru.yandex.practicum.filmorate.storage.review;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.yandex.practicum.filmorate.model.Review;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import({ReviewDbStorage.class, ReviewRowMapper.class})
class ReviewDbStorageTest {

    @Autowired
    private ReviewDbStorage reviewStorage;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private int firstUserId;
    private int secondUserId;
    private int thirdUserId;
    private int firstFilmId;
    private int secondFilmId;

    @BeforeEach
    void setUp() {
        firstFilmId = createFilm("First film");
        secondFilmId = createFilm("Second film");
        firstUserId = createUser("first");
        secondUserId = createUser("second");
        thirdUserId = createUser("third");
    }

    @Test
    void shouldAddReviewWithZeroUsefulRatingAndGetItById() {
        Review created = reviewStorage.addReview(newReview(firstUserId, firstFilmId, "Good film"));

        Review loaded = reviewStorage.getReviewById(created.getReviewId()).orElseThrow();

        assertThat(loaded.getReviewId()).isPositive();
        assertThat(loaded.getContent()).isEqualTo("Good film");
        assertThat(loaded.isPositive()).isTrue();
        assertThat(loaded.getUserId()).isEqualTo(firstUserId);
        assertThat(loaded.getFilmId()).isEqualTo(firstFilmId);
        assertThat(loaded.getUseful()).isZero();
    }

    @Test
    void shouldUpdateAndDeleteReview() {
        Review review = reviewStorage.addReview(newReview(firstUserId, firstFilmId, "Old text"));
        review.setContent("Updated text");
        review.setPositive(false);

        Review updated = reviewStorage.updateReview(review);

        assertThat(updated.getContent()).isEqualTo("Updated text");
        assertThat(updated.isPositive()).isFalse();

        reviewStorage.deleteReview(review.getReviewId());

        assertThat(reviewStorage.getReviewById(review.getReviewId())).isEmpty();
    }

    @Test
    void shouldCalculateRatingAndReplacePreviousVote() {
        Review review = reviewStorage.addReview(newReview(firstUserId, firstFilmId, "Review"));

        reviewStorage.addVote(review.getReviewId(), secondUserId, true);
        assertThat(reviewStorage.getReviewById(review.getReviewId()).orElseThrow().getUseful()).isEqualTo(1);

        // Повторная оценка того же пользователя заменяет предыдущую.
        reviewStorage.addVote(review.getReviewId(), secondUserId, false);
        assertThat(reviewStorage.getReviewById(review.getReviewId()).orElseThrow().getUseful()).isEqualTo(-1);

        reviewStorage.addVote(review.getReviewId(), thirdUserId, true);
        assertThat(reviewStorage.getReviewById(review.getReviewId()).orElseThrow().getUseful()).isZero();

        reviewStorage.removeVote(review.getReviewId(), secondUserId, false);
        assertThat(reviewStorage.getReviewById(review.getReviewId()).orElseThrow().getUseful()).isEqualTo(1);
    }

    @Test
    void shouldReturnReviewsSortedByUsefulAndRespectFilmAndCount() {
        Review first = reviewStorage.addReview(newReview(firstUserId, firstFilmId, "First"));
        Review second = reviewStorage.addReview(newReview(secondUserId, firstFilmId, "Second"));
        reviewStorage.addReview(newReview(thirdUserId, secondFilmId, "Other film"));

        reviewStorage.addVote(first.getReviewId(), secondUserId, true);
        reviewStorage.addVote(first.getReviewId(), thirdUserId, true);
        reviewStorage.addVote(second.getReviewId(), thirdUserId, false);

        List<Review> reviews = reviewStorage.getReviews(firstFilmId, 1);

        assertThat(reviews).hasSize(1);
        assertThat(reviews.getFirst().getReviewId()).isEqualTo(first.getReviewId());
        assertThat(reviews.getFirst().getUseful()).isEqualTo(2);

        assertThat(reviewStorage.getReviews(null, 10)).hasSize(3);
    }

    private Review newReview(int userId, int filmId, String content) {
        Review review = new Review();
        review.setContent(content);
        review.setPositive(true);
        review.setUserId(userId);
        review.setFilmId(filmId);
        return review;
    }

    private int createUser(String login) {
        jdbcTemplate.update(
                "INSERT INTO users (email, login, name, birthday) VALUES (?, ?, ?, ?)",
                login + "@mail.com", login, login, LocalDate.of(2000, 1, 1)
        );
        return jdbcTemplate.queryForObject("SELECT user_id FROM users WHERE login = ?", Integer.class, login);
    }

    private int createFilm(String name) {
        jdbcTemplate.update(
                "INSERT INTO films (name, description, release_date, duration, mpa_id) VALUES (?, ?, ?, ?, ?)",
                name, "Description", LocalDate.of(2000, 1, 1), 100, 1
        );
        return jdbcTemplate.queryForObject("SELECT film_id FROM films WHERE name = ?", Integer.class, name);
    }
}
