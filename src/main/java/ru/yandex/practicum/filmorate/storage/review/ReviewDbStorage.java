package ru.yandex.practicum.filmorate.storage.review;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Review;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository("reviewDbStorage")
@RequiredArgsConstructor
public class ReviewDbStorage implements ReviewStorage {

    private static final String REVIEW_SELECT = """
            SELECT r.review_id, r.content, r.is_positive, r.user_id, r.film_id,
                   COALESCE(SUM(CASE WHEN rv.is_useful = TRUE THEN 1 WHEN rv.is_useful = FALSE THEN -1 ELSE 0 END), 0) AS useful
            FROM reviews r
            LEFT JOIN review_votes rv ON rv.review_id = r.review_id
            """;

    private final JdbcTemplate jdbcTemplate;
    private final ReviewRowMapper reviewRowMapper;

    @Override
    @Transactional
    public Review addReview(Review review) {
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO reviews (content, is_positive, user_id, film_id)
                    VALUES (?, ?, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, review.getContent());
            statement.setBoolean(2, review.isPositive());
            statement.setInt(3, review.getUserId());
            statement.setInt(4, review.getFilmId());
            return statement;
        }, keyHolder);

        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("База данных не вернула id созданного отзыва");
        }
        review.setReviewId(key.intValue());
        review.setUseful(0);
        return review;
    }


    @Override
    @Transactional
    public Review updateReview(Review review) {
        int updated = jdbcTemplate.update("""
                        UPDATE reviews
                        SET content = ?, is_positive = ?
                        WHERE review_id = ?
                        """,
                review.getContent(),
                review.isPositive(),
                review.getReviewId()
        );

        if (updated == 0) {
            throw new NotFoundException(
                    "Отзыв с id=" + review.getReviewId() + " не найден"
            );
        }

        return getReviewById(review.getReviewId()).orElseThrow();
    }

    @Override
    @Transactional
    public void deleteReview(int reviewId) {
        int deleted = jdbcTemplate.update("DELETE FROM reviews WHERE review_id = ?", reviewId);
        if (deleted == 0) {
            throw new NotFoundException("Отзыв с id=" + reviewId + " не найден");
        }
    }

    @Override
    public Optional<Review> getReviewById(int reviewId) {
        List<Review> reviews = jdbcTemplate.query(REVIEW_SELECT + """
                WHERE r.review_id = ?
                GROUP BY r.review_id, r.content, r.is_positive, r.user_id, r.film_id
                """, reviewRowMapper, reviewId);
        return reviews.stream().findFirst();
    }

    @Override
    public List<Review> getReviews(Integer filmId, int count) {
        String sql = REVIEW_SELECT
                + (filmId == null ? "" : "WHERE r.film_id = ?\n")
                + """
                GROUP BY r.review_id, r.content, r.is_positive, r.user_id, r.film_id
                ORDER BY useful DESC, r.review_id
                LIMIT ?
                """;

        if (filmId == null) {
            return jdbcTemplate.query(sql, reviewRowMapper, count);
        }
        return jdbcTemplate.query(sql, reviewRowMapper, filmId, count);
    }

    @Override
    @Transactional
    public void addVote(int reviewId, int userId, boolean useful) {
        jdbcTemplate.update("""
                MERGE INTO review_votes (review_id, user_id, is_useful)
                KEY (review_id, user_id)
                VALUES (?, ?, ?)
                """, reviewId, userId, useful);
    }

    @Override
    @Transactional
    public void removeVote(int reviewId, int userId, boolean useful) {
        jdbcTemplate.update("""
                DELETE FROM review_votes
                WHERE review_id = ? AND user_id = ? AND is_useful = ?
                """, reviewId, userId, useful);
    }
}
