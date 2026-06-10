package ru.matchtracker.model;

public class PlayerStat {

    private String playerName;
    private String teamName;
    private int goals;
    private int assists;
    private double impactScore;

    public PlayerStat() {
    }

    public PlayerStat(String playerName, String teamName, int goals, int assists) {
        this.playerName = playerName;
        this.teamName = teamName;
        this.goals = goals;
        this.assists = assists;
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }

    public String getTeamName() {
        return teamName;
    }

    public void setTeamName(String teamName) {
        this.teamName = teamName;
    }

    public int getGoals() {
        return goals;
    }

    public void setGoals(int goals) {
        this.goals = goals;
    }

    public int getAssists() {
        return assists;
    }

    public void setAssists(int assists) {
        this.assists = assists;
    }

    public double getImpactScore() {
        return impactScore;
    }

    public void setImpactScore(double impactScore) {
        this.impactScore = impactScore;
    }
}