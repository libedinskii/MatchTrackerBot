package ru.matchtracker.model;

public class ScheduleMatch {

    private final int round;
    private final String homeTeam;
    private final String awayTeam;
    private final String kickoffUtc;
    private final String kickoffLocal;
    private final String stage;
    private final String groupName;

    public ScheduleMatch(int round,
                         String homeTeam,
                         String awayTeam,
                         String kickoffUtc,
                         String kickoffLocal,
                         String stage,
                         String groupName) {
        this.round = round;
        this.homeTeam = homeTeam;
        this.awayTeam = awayTeam;
        this.kickoffUtc = kickoffUtc;
        this.kickoffLocal = kickoffLocal;
        this.stage = stage;
        this.groupName = groupName;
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

    public String getStage() {
        return stage;
    }

    public String getGroupName() {
        return groupName;
    }
}