package ru.yandex.practicum.filmorate.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class Review {

    private Integer reviewId;

    @NotBlank(message = "Текст отзыва не может быть пустым")
    @Size(max = 1000, message = "Текст отзыва не может быть длиннее 1000 символов")
    private String content;

    @NotNull(message = "Поле isPositive не может быть null")
    private Boolean positive;

    @NotNull(message = "Поле userId не может быть null")
    private Integer userId;

    @NotNull(message = "Поле filmId не может быть null")
    private Integer filmId;

    private Integer useful;

    @JsonProperty("isPositive")
    public Boolean isPositive() {
        return positive;
    }

    @JsonProperty("isPositive")
    public void setPositive(Boolean positive) {
        this.positive = positive;
    }
}