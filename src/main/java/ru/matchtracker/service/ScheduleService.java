package ru.matchtracker.service;

import ru.matchtracker.model.ScheduleMatch;
import ru.matchtracker.util.TeamNameNormalizer;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class ScheduleService {

    private static final String URL = "jdbc:sqlite:matchtracker.db";
    private static final int DEFAULT_SEASON = 2025;

    private static final ZoneId USER_ZONE = ZoneId.of("+09:00");
    private static final DateTimeFormatter DISPLAY_FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public List<ScheduleMatch> getLeagueSchedule(String leagueCode) {
        List<ScheduleMatch> matches = new ArrayList<>();

        int season = "wc".equals(leagueCode) ? 2026 : DEFAULT_SEASON;

        String sql = """
                SELECT matchday, home_team, away_team, kickoff_utc, stage, group_name
                FROM league_matches
                WHERE league_code = ? AND season = ?
                ORDER BY kickoff_utc ASC
                """;

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, leagueCode);
            stmt.setInt(2, season);

            try (ResultSet rs = stmt.executeQuery()) {
                ZonedDateTime now = ZonedDateTime.now(USER_ZONE);

                while (rs.next()) {
                    String kickoffUtc = rs.getString("kickoff_utc");
                    ZonedDateTime kickoffLocal = parseKickoff(kickoffUtc);

                    if (kickoffLocal == null) {
                        continue;
                    }

                    if (kickoffLocal.isBefore(now)) {
                        continue;
                    }

                    matches.add(new ScheduleMatch(
                            rs.getInt("matchday"),
                            rs.getString("home_team"),
                            rs.getString("away_team"),
                            kickoffUtc,
                            formatKickoff(kickoffUtc),
                            rs.getString("stage"),
                            rs.getString("group_name")
                    ));
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return matches;
    }

    public List<ScheduleMatch> getTeamSchedule(String leagueCode, String teamName) {
        List<ScheduleMatch> matches = new ArrayList<>();

        int season = "wc".equals(leagueCode) ? 2026 : DEFAULT_SEASON;

        String sql = """
            SELECT matchday, home_team, away_team, kickoff_utc, stage, group_name
            FROM league_matches
            WHERE league_code = ? AND season = ?
            ORDER BY kickoff_utc ASC
            """;

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, leagueCode);
            stmt.setInt(2, season);

            try (ResultSet rs = stmt.executeQuery()) {
                ZonedDateTime now = ZonedDateTime.now(USER_ZONE);

                while (rs.next()) {
                    String homeTeam = rs.getString("home_team");
                    String awayTeam = rs.getString("away_team");

                    if (!TeamNameNormalizer.sameTeam(homeTeam, teamName)
                            && !TeamNameNormalizer.sameTeam(awayTeam, teamName)) {
                        continue;
                    }

                    String kickoffUtc = rs.getString("kickoff_utc");
                    ZonedDateTime kickoffLocal = parseKickoff(kickoffUtc);

                    if (kickoffLocal == null) {
                        continue;
                    }

                    if (kickoffLocal.isBefore(now)) {
                        continue;
                    }

                    matches.add(new ScheduleMatch(
                            rs.getInt("matchday"),
                            homeTeam,
                            awayTeam,
                            kickoffUtc,
                            formatKickoff(kickoffUtc),
                            rs.getString("stage"),
                            rs.getString("group_name")
                    ));
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return matches;
    }

    public ZonedDateTime parseKickoff(String kickoffUtc) {
        try {
            Instant instant = Instant.parse(kickoffUtc);
            return instant.atZone(USER_ZONE);
        } catch (Exception e) {
            return null;
        }
    }

    public String formatKickoff(String kickoffUtc) {
        ZonedDateTime localTime = parseKickoff(kickoffUtc);
        if (localTime == null) {
            return kickoffUtc;
        }
        return localTime.format(DISPLAY_FORMAT);
    }
}