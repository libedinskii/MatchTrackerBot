package ru.matchtracker.model;

public class Subscription {

    private Long chatId;
    private String leagueCode;
    private int notifyBeforeMinutes;

    public Subscription(Long chatId,
                        String leagueCode,
                        int notifyBeforeMinutes) {
        this.chatId = chatId;
        this.leagueCode = leagueCode;
        this.notifyBeforeMinutes = notifyBeforeMinutes;
    }

    public Long getChatId() {
        return chatId;
    }

    public String getLeagueCode() {
        return leagueCode;
    }

    public int getNotifyBeforeMinutes() {
        return notifyBeforeMinutes;
    }
}