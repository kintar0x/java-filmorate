package ru.yandex.practicum.filmorate.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.EventType;
import ru.yandex.practicum.filmorate.model.FeedEvent;
import ru.yandex.practicum.filmorate.model.OperationType;
import ru.yandex.practicum.filmorate.model.Review;
import ru.yandex.practicum.filmorate.storage.feed.FeedStorage;
import ru.yandex.practicum.filmorate.storage.film.FilmStorage;
import ru.yandex.practicum.filmorate.storage.review.ReviewStorage;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewStorage reviewStorage;
    private final FilmStorage filmStorage;
    private final UserStorage userStorage;
    private final FeedStorage feedStorage;

    @Transactional
    public Review addReview(Review review) {
        validateReviewReferences(review);
        review.setReviewId(0);
        review.setUseful(0);
        Review saved = reviewStorage.addReview(review);
        FeedEvent event = new FeedEvent();
        event.setEventType(EventType.REVIEW);
        event.setOperation(OperationType.ADD);
        event.setUserId(review.getUserId());
        event.setEntityId(saved.getReviewId());
        event.setTimestamp(Instant.now().toEpochMilli());
        feedStorage.addEvent(event);
        return saved;
    }


    @Transactional
    public Review updateReview(Review review) {
        if (review.getReviewId() == null || review.getReviewId() <= 0) {
            throw new ValidationException(
                    "Идентификатор отзыва должен быть положительным"
            );
        }

        Review existingReview = getReviewById(review.getReviewId());

        review.setUserId(existingReview.getUserId());
        review.setFilmId(existingReview.getFilmId());

        validateReviewReferences(review);

        Review updated = reviewStorage.updateReview(review);

        FeedEvent event = new FeedEvent();
        event.setEventType(EventType.REVIEW);
        event.setOperation(OperationType.UPDATE);
        event.setUserId(existingReview.getUserId());
        event.setEntityId(review.getReviewId());
        event.setTimestamp(Instant.now().toEpochMilli());

        feedStorage.addEvent(event);

        return updated;
    }


    @Transactional
    public void deleteReview(int reviewId) {
        Review review = getReviewById(reviewId);
        FeedEvent event = new FeedEvent();
        event.setEventType(EventType.REVIEW);
        event.setOperation(OperationType.REMOVE);
        event.setUserId(review.getUserId());
        event.setEntityId(reviewId);
        event.setTimestamp(Instant.now().toEpochMilli());
        feedStorage.addEvent(event);
        reviewStorage.deleteReview(reviewId);
    }

    public Review getReviewById(int reviewId) {
        return reviewStorage.getReviewById(reviewId)
                .orElseThrow(() -> new NotFoundException("Отзыв с id=" + reviewId + " не найден"));
    }

    public List<Review> getReviews(Integer filmId, int count) {
        if (count <= 0) {
            throw new ValidationException("Параметр count должен быть положительным числом");
        }
        if (filmId != null) {
            filmStorage.getFilmById(filmId)
                    .orElseThrow(() -> new NotFoundException("Фильм с id=" + filmId + " не найден"));
        }
        return reviewStorage.getReviews(filmId, count);
    }

    @Transactional
    public void addLike(int reviewId, int userId) {
        validateVoteReferences(reviewId, userId);
        reviewStorage.addVote(reviewId, userId, true);
    }

    @Transactional
    public void addDislike(int reviewId, int userId) {
        validateVoteReferences(reviewId, userId);
        reviewStorage.addVote(reviewId, userId, false);
    }

    @Transactional
    public void removeLike(int reviewId, int userId) {
        validateVoteReferences(reviewId, userId);
        reviewStorage.removeVote(reviewId, userId, true);
    }

    @Transactional
    public void removeDislike(int reviewId, int userId) {
        validateVoteReferences(reviewId, userId);
        reviewStorage.removeVote(reviewId, userId, false);
    }

    private void validateReviewReferences(Review review) {
        if (review.getContent() == null || review.getContent().isBlank()) {
            throw new ValidationException("Текст отзыва не может быть пустым");
        }
        if (review.getContent().length() > 1000) {
            throw new ValidationException("Текст отзыва не может быть длиннее 1000 символов");
        }

        if (review.getUserId() == null) {
            throw new ValidationException("Идентификатор пользователя не может быть пустым");
        }
        if (review.getFilmId() == null) {
            throw new ValidationException("Идентификатор фильма не может быть пустым");
        }

        userStorage.getUserById(review.getUserId())
                .orElseThrow(() -> new NotFoundException(
                        "Пользователь с id=" + review.getUserId() + " не найден"));
        filmStorage.getFilmById(review.getFilmId())
                .orElseThrow(() -> new NotFoundException(
                        "Фильм с id=" + review.getFilmId() + " не найден"));
    }

    private void validateVoteReferences(int reviewId, int userId) {
        getReviewById(reviewId);
        userStorage.getUserById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь с id=" + userId + " не найден"));
    }
}
