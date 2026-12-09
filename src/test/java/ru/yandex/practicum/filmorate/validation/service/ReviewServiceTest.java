package ru.yandex.practicum.filmorate.validation.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Review;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.service.ReviewService;
import ru.yandex.practicum.filmorate.storage.feed.FeedStorage;
import ru.yandex.practicum.filmorate.storage.film.FilmStorage;
import ru.yandex.practicum.filmorate.storage.review.ReviewStorage;
import ru.yandex.practicum.filmorate.storage.user.UserStorage;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock
    private ReviewStorage reviewStorage;
    @Mock
    private FilmStorage filmStorage;
    @Mock
    private UserStorage userStorage;
    @Mock
    private FeedStorage feedStorage;
    @InjectMocks
    private ReviewService reviewService;

    @Test
    void addReview_shouldValidateReferencesAndSetInitialRating() {
        Review review = newReview(1, 1);
        when(userStorage.getUserById(1)).thenReturn(Optional.of(new User()));
        when(filmStorage.getFilmById(1)).thenReturn(Optional.of(new Film()));
        when(reviewStorage.addReview(review)).thenAnswer(invocation -> invocation.getArgument(0));

        Review added = reviewService.addReview(review);

        assertEquals(0, added.getReviewId());
        assertEquals(0, added.getUseful());
        verify(reviewStorage).addReview(review);
    }

    @Test
    void addReview_shouldFailWhenUserDoesNotExist() {
        Review review = newReview(99, 1);
        when(userStorage.getUserById(99)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> reviewService.addReview(review));
        verify(reviewStorage, never()).addReview(any());
    }

    @Test
    void addReview_shouldFailWhenContentIsBlank() {
        Review review = newReview(1, 1);
        review.setContent("   ");

        assertThrows(ValidationException.class, () -> reviewService.addReview(review));
        verifyNoInteractions(userStorage, filmStorage, reviewStorage);
    }

    @Test
    void getReviews_shouldRejectNonPositiveCount() {
        assertThrows(ValidationException.class, () -> reviewService.getReviews(null, 0));
        verifyNoInteractions(reviewStorage);
    }

    @Test
    void getReviews_shouldCheckFilmAndReturnStorageResult() {
        List<Review> expected = List.of(newReview(1, 1));
        when(filmStorage.getFilmById(1)).thenReturn(Optional.of(new Film()));
        when(reviewStorage.getReviews(1, 5)).thenReturn(expected);

        assertEquals(expected, reviewService.getReviews(1, 5));
        verify(reviewStorage).getReviews(1, 5);
    }

    @Test
    void addLike_shouldValidateReviewAndUserBeforeSavingVote() {
        Review review = newReview(1, 1);
        when(reviewStorage.getReviewById(10)).thenReturn(Optional.of(review));
        when(userStorage.getUserById(2)).thenReturn(Optional.of(new User()));

        reviewService.addLike(10, 2);

        verify(reviewStorage).addVote(10, 2, true);
    }

    @Test
    void addDislike_shouldSaveNegativeVote() {
        when(reviewStorage.getReviewById(10)).thenReturn(Optional.of(newReview(1, 1)));
        when(userStorage.getUserById(2)).thenReturn(Optional.of(new User()));

        reviewService.addDislike(10, 2);

        verify(reviewStorage).addVote(10, 2, false);
    }

    @Test
    void addLike_shouldFailWhenReviewDoesNotExist() {
        when(reviewStorage.getReviewById(10)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> reviewService.addLike(10, 2));
        verify(reviewStorage, never()).addVote(anyInt(), anyInt(), anyBoolean());
    }

    private Review newReview(int userId, int filmId) {
        Review review = new Review();
        review.setContent("Review text");
        review.setPositive(true);
        review.setUserId(userId);
        review.setFilmId(filmId);
        return review;
    }
}
