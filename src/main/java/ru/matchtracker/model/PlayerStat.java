package ru.matchtracker.model;

public class PlayerStat {

    private final String playerName;
    private final String teamName;
    private final int goals;
    private final int assists;

    public PlayerStat(String playerName, String teamName, int goals, int assists) {
        this.playerName = playerName;
        this.teamName = teamName;
        this.goals = goals;
        this.assists = assists;
    }

    public String getPlayerName() {
        return playerName;
    }

    public String getTeamName() {
        return teamName;
    }

    public int getGoals() {
        return goals;
    }

    public int getAssists() {
        return assists;
    }

    public double getImpactScore() {
        return goals * 5.0 + assists * 3.0;
    }

    public double getAverageRating() {
        return 6.0 + (goals * 0.15) + (assists * 0.10);
    }
}