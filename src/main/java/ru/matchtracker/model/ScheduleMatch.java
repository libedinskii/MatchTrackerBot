package ru.matchtracker.model;

public class ScheduleMatch {

    private final int round;
    private final String homeTeam;
    private final String awayTeam;
    private final String kickoffUtc;
    private final String kickoffLocal;

    public ScheduleMatch(int round,
                         String homeTeam,
                         String awayTeam,
                         String kickoffUtc,
                         String kickoffLocal) {
        this.round = round;
        this.homeTeam = homeTeam;
        this.awayTeam = awayTeam;
        this.kickoffUtc = kickoffUtc;
        this.kickoffLocal = kickoffLocal;
    }

    public int getRound() {
        return round;
    }

    public String getHomeTeam() {
        return homeTeam;
    }

    public String getAwayTeam() {
        return awayTeam;
    }

    public String getKickoffUtc() {
        return kickoffUtc;
    }

    public String getKickoff() {
        return kickoffLocal;
    }

    public String getKickoffLocal() {
        return kickoffLocal;
    }
}