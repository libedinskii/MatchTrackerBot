package ru.matchtracker.model;

public class SentNotification {

    private final long chatId;
    private final String leagueCode;
    private final String homeTeam;
    private final String awayTeam;
    private final String matchTime;
    private final String notificationType;

    public SentNotification(long chatId,
                            String leagueCode,
                            String homeTeam,
                            String awayTeam,
                            String matchTime,
                            String notificationType) {
        this.chatId = chatId;
        this.leagueCode = leagueCode;
        this.homeTeam = homeTeam;
        this.awayTeam = awayTeam;
        this.matchTime = matchTime;
        this.notificationType = notificationType;
    }

    public long getChatId() {
        return chatId;
    }

    public String getLeagueCode() {
        return leagueCode;
    }

    public String getHomeTeam() {
        return homeTeam;
    }

    public String getAwayTeam() {
        return awayTeam;
    }

    public String getMatchTime() {
        return matchTime;
    }

    public String getNotificationType() {
        return notificationType;
    }
}