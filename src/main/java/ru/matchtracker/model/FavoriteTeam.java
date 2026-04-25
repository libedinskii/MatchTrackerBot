package ru.matchtracker.model;

public class FavoriteTeam {

    private final long chatId;
    private final String leagueCode;
    private final String teamName;

    public FavoriteTeam(long chatId, String leagueCode, String teamName) {
        this.chatId = chatId;
        this.leagueCode = leagueCode;
        this.teamName = teamName;
    }

    public long getChatId() {
        return chatId;
    }

    public String getLeagueCode() {
        return leagueCode;
    }

    public String getTeamName() {
        return teamName;
    }
}