package ru.matchtracker.model;

import java.time.LocalDateTime;

public class Match {

    // Название домашней команды
    private final String homeTeam;

    // Название гостевой команды
    private final String awayTeam;

    // Дата и время начала матча
    private final LocalDateTime matchDateTime;

    // Флаг — отправляли ли уведомление
    private boolean notified;

    public Match(String homeTeam,
                 String awayTeam,
                 LocalDateTime matchDateTime) {
        this.homeTeam = homeTeam;
        this.awayTeam = awayTeam;
        this.matchDateTime = matchDateTime;
        this.notified = false;
    }

    public String getHomeTeam() {
        return homeTeam;
    }

    public String getAwayTeam() {
        return awayTeam;
    }

    // Основной метод
    public LocalDateTime getMatchDateTime() {
        return matchDateTime;
    }

    // 🔥 ДОБАВЛЕНО: алиас для читаемости
    public LocalDateTime getStartTime() {
        return matchDateTime;
    }

    public boolean isNotified() {
        return notified;
    }

    public void setNotified(boolean notified) {
        this.notified = notified;
    }
}
