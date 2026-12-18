package ru.yandex.practicum.filmorate.storage.review;

import ru.yandex.practicum.filmorate.model.Review;

import java.util.List;
import java.util.Optional;

public interface ReviewStorage {

    Review addReview(Review review);

    Review updateReview(Review review);

    void deleteReview(int reviewId);

    Optional<Review> getReviewById(int reviewId);

    List<Review> getReviews(Integer filmId, int count);

    void addVote(int reviewId, int userId, boolean useful);

    void removeVote(int reviewId, int userId, boolean useful);
}
