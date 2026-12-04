
package ru.yandex.practicum.filmorate.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.Getter;
import lombok.AccessLevel;

@Data
public class Review {

    private int reviewId;

    @NotBlank(message = "Текст отзыва не может быть пустым")
    @Size(max = 1000, message = "Текст отзыва не может быть длиннее 1000 символов")
    private String content;

    @Getter(AccessLevel.NONE)
    @NotNull(message = "Поле isPositive не может быть null")
    private Boolean positive;

    @Positive(message = "Идентификатор пользователя должен быть положительным")
    private int userId;

    @Positive(message = "Идентификатор фильма должен быть положительным")
    private int filmId;

    private int useful;

    @JsonProperty("isPositive")
    public Boolean isPositive() {
        return positive;
    }

    @JsonProperty("isPositive")
    public void setPositive(Boolean positive) {
        this.positive = positive;
    }
}
