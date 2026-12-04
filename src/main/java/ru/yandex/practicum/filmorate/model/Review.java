package ru.yandex.practicum.filmorate.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class Review {

    private int reviewId;

    @NotBlank(message = "Текст отзыва не может быть пустым")
    @Size(max = 1000, message = "Текст отзыва не может быть длиннее 1000 символов")
    private String content;

    private boolean positive;

    @Positive(message = "Идентификатор пользователя должен быть положительным")
    private int userId;

    @Positive(message = "Идентификатор фильма должен быть положительным")
    private int filmId;

    private int useful;

    @JsonProperty("isPositive")
    public boolean isPositive() {
        return positive;
    }

    @JsonProperty("isPositive")
    public void setPositive(boolean positive) {
        this.positive = positive;
    }
}
