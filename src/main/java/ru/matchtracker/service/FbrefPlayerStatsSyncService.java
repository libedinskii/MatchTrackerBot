package ru.matchtracker.service;

import ru.matchtracker.model.PlayerStat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FbrefPlayerStatsSyncService {

    private static final String URL = "jdbc:sqlite:matchtracker.db";

    private final FbrefStatsClient fbrefStatsClient = new FbrefStatsClient();

    public void syncPlayerStatsForLeague(String leagueCode, int season) throws Exception {
        List<PlayerStat> scorers = fbrefStatsClient.fetchTopScorers(leagueCode);
        List<PlayerStat> assists = fbrefStatsClient.fetchTopAssists(leagueCode);

        scorers.sort(Comparator.comparingInt(PlayerStat::getGoals).reversed());
        assists.sort(Comparator.comparingInt(PlayerStat::getAssists).reversed());

        try (Connection conn = DriverManager.getConnection(URL)) {
            conn.setAutoCommit(false);

            deleteByType(conn, leagueCode, season, "SCORERS");
            deleteByType(conn, leagueCode, season, "ASSISTS");
            deleteByType(conn, leagueCode, season, "RATING");

            insertRows(conn, leagueCode, season, "SCORERS", scorers);
            insertRows(conn, leagueCode, season, "ASSISTS", assists);

            List<PlayerStat> ratingRows = buildCalculatedRatings(scorers, assists);
            insertRows(conn, leagueCode, season, "RATING", ratingRows);

            conn.commit();
        }
    }

    private void deleteByType(Connection conn, String leagueCode, int season, String statType) throws Exception {
        try (PreparedStatement stmt = conn.prepareStatement("""
                DELETE FROM player_stats
                WHERE league_code = ? AND season = ? AND stat_type = ?
                """)) {
            stmt.setString(1, leagueCode);
            stmt.setInt(2, season);
            stmt.setString(3, statType);
            stmt.executeUpdate();
        }
    }

    private void insertRows(Connection conn,
                            String leagueCode,
                            int season,
                            String statType,
                            List<PlayerStat> rows) throws Exception {

        try (PreparedStatement stmt = conn.prepareStatement("""
                INSERT INTO player_stats (
                    league_code, season, stat_type, player_name, team_name,
                    goals, assists, rank_position, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """)) {

            int rank = 1;
            for (PlayerStat row : rows) {
                stmt.setString(1, leagueCode);
                stmt.setInt(2, season);
                stmt.setString(3, statType);
                stmt.setString(4, row.getPlayerName());
                stmt.setString(5, row.getTeamName());
                stmt.setInt(6, row.getGoals());
                stmt.setInt(7, row.getAssists());
                stmt.setInt(8, rank++);
                stmt.setString(9, LocalDateTime.now().toString());
                stmt.addBatch();
            }

            stmt.executeBatch();
        }
    }

    private List<PlayerStat> buildCalculatedRatings(List<PlayerStat> scorers, List<PlayerStat> assists) {
        Map<String, PlayerStat> merged = new LinkedHashMap<>();

        for (PlayerStat scorer : scorers) {
            String key = buildKey(scorer.getPlayerName(), scorer.getTeamName());
            merged.put(key, new PlayerStat(
                    scorer.getPlayerName(),
                    scorer.getTeamName(),
                    scorer.getGoals(),
                    scorer.getAssists()
            ));
        }

        for (PlayerStat assistRow : assists) {
            String key = buildKey(assistRow.getPlayerName(), assistRow.getTeamName());

            if (merged.containsKey(key)) {
                PlayerStat existing = merged.get(key);
                merged.put(key, new PlayerStat(
                        existing.getPlayerName(),
                        existing.getTeamName(),
                        Math.max(existing.getGoals(), assistRow.getGoals()),
                        Math.max(existing.getAssists(), assistRow.getAssists())
                ));
            } else {
                merged.put(key, new PlayerStat(
                        assistRow.getPlayerName(),
                        assistRow.getTeamName(),
                        assistRow.getGoals(),
                        assistRow.getAssists()
                ));
            }
        }

        List<PlayerStat> ratingRows = new ArrayList<>(merged.values());

        ratingRows.sort((a, b) -> {
            double scoreA = a.getGoals() * 5.0 + a.getAssists() * 3.0;
            double scoreB = b.getGoals() * 5.0 + b.getAssists() * 3.0;
            return Double.compare(scoreB, scoreA);
        });

        return ratingRows;
    }

    private String buildKey(String playerName, String teamName) {
        return playerName.trim().toLowerCase() + "|" + teamName.trim().toLowerCase();
    }
}