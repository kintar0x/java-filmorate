package ru.yandex.practicum.filmorate.model;

import lombok.Data;

@Data
public class FeedEvent {
    private int eventId;
    private int userId;
    private int entityId;
    private EventType eventType;
    private OperationType operation;
    private long timestamp;
}
