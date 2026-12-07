package ru.yandex.practicum.filmorate.model;

import lombok.Data;

@Data
public class FeedEvent {
    private int eventId;
    private int userId;
    private EventType eventType;
    private OperationType operation;
    private int entityId;
    private long timestamp;
}
