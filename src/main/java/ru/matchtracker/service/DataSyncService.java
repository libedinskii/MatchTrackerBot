package ru.matchtracker.service;

import com.fasterxml.jackson.databind.JsonNode;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;

public class DataSyncService {

    private static final String URL = "jdbc:sqlite:matchtracker.db";

    private final FootballDataApiClient apiClient = new FootballDataApiClient();

    public void syncAllForLeague(String leagueCode, int season) throws Exception {
        syncMatches(leagueCode, season);
        syncStandings(leagueCode, season);
        syncScorers(leagueCode, season);
    }

    public void syncMatches(String leagueCode, int season) throws Exception {
        JsonNode root = apiClient.fetchMatches(leagueCode, season);
        JsonNode matches = root.path("matches");

        try (Connection conn = DriverManager.getConnection(URL)) {
            conn.setAutoCommit(false);

            try (PreparedStatement deleteStmt = conn.prepareStatement("""
                    DELETE FROM league_matches
                    WHERE league_code = ? AND season = ?
                    """)) {
                deleteStmt.setString(1, leagueCode);
                deleteStmt.setInt(2, season);
                deleteStmt.executeUpdate();
            }

            try (PreparedStatement insertStmt = conn.prepareStatement("""
                    INSERT INTO league_matches (
                        league_code, season, matchday, home_team, away_team,
                        kickoff_utc, status, stage, group_name,
                        home_score, away_score, api_match_id, updated_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """)) {

                for (JsonNode match : matches) {
                    JsonNode fullTime = match.path("score").path("fullTime");

                    insertStmt.setString(1, leagueCode);
                    insertStmt.setInt(2, season);
                    insertStmt.setInt(3, match.path("matchday").asInt(0));
                    insertStmt.setString(4, match.path("homeTeam").path("name").asText(""));
                    insertStmt.setString(5, match.path("awayTeam").path("name").asText(""));
                    insertStmt.setString(6, match.path("utcDate").asText(""));
                    insertStmt.setString(7, match.path("status").asText(""));
                    insertStmt.setString(8, match.path("stage").asText(""));
                    insertStmt.setString(9, match.path("group").asText(""));
                    insertStmt.setInt(10, fullTime.path("home").asInt(0));
                    insertStmt.setInt(11, fullTime.path("away").asInt(0));
                    insertStmt.setInt(12, match.path("id").asInt(0));
                    insertStmt.setString(13, LocalDateTime.now().toString());

                    insertStmt.addBatch();
                }

                insertStmt.executeBatch();
            }

            updateSyncState(conn, leagueCode, season, "MATCHES", "OK");
            conn.commit();
        }
    }

    public void syncStandings(String leagueCode, int season) throws Exception {
        JsonNode root = apiClient.fetchStandings(leagueCode, season);
        JsonNode standings = root.path("standings");

        try (Connection conn = DriverManager.getConnection(URL)) {
            conn.setAutoCommit(false);

            try (PreparedStatement deleteStmt = conn.prepareStatement("""
                    DELETE FROM league_table
                    WHERE league_code = ? AND season = ?
                    """)) {
                deleteStmt.setString(1, leagueCode);
                deleteStmt.setInt(2, season);
                deleteStmt.executeUpdate();
            }

            JsonNode tableRows = standings.isArray() && standings.size() > 0
                    ? standings.get(0).path("table")
                    : null;

            if (tableRows != null && tableRows.isArray()) {
                try (PreparedStatement insertStmt = conn.prepareStatement("""
                        INSERT INTO league_table (
                            league_code, season, position, team_name,
                            played, wins, draws, losses,
                            goals_for, goals_against, points,
                            api_team_id, updated_at
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """)) {

                    for (JsonNode row : tableRows) {
                        insertStmt.setString(1, leagueCode);
                        insertStmt.setInt(2, season);
                        insertStmt.setInt(3, row.path("position").asInt(0));
                        insertStmt.setString(4, row.path("team").path("name").asText(""));

                        insertStmt.setInt(5, row.path("playedGames").asInt(0));
                        insertStmt.setInt(6, row.path("won").asInt(0));
                        insertStmt.setInt(7, row.path("draw").asInt(0));
                        insertStmt.setInt(8, row.path("lost").asInt(0));

                        insertStmt.setInt(9, row.path("goalsFor").asInt(0));
                        insertStmt.setInt(10, row.path("goalsAgainst").asInt(0));
                        insertStmt.setInt(11, row.path("points").asInt(0));

                        insertStmt.setInt(12, row.path("team").path("id").asInt(0));
                        insertStmt.setString(13, LocalDateTime.now().toString());

                        insertStmt.addBatch();
                    }

                    insertStmt.executeBatch();
                }
            }

            updateSyncState(conn, leagueCode, season, "STANDINGS", "OK");
            conn.commit();
        }
    }

    public void syncScorers(String leagueCode, int season) throws Exception {
        JsonNode root = apiClient.fetchScorers(leagueCode, season);
        JsonNode scorers = root.path("scorers");

        try (Connection conn = DriverManager.getConnection(URL)) {
            conn.setAutoCommit(false);

            try (PreparedStatement deleteStmt = conn.prepareStatement("""
                    DELETE FROM player_stats
                    WHERE league_code = ? AND season = ? AND stat_type = 'SCORERS'
                    """)) {
                deleteStmt.setString(1, leagueCode);
                deleteStmt.setInt(2, season);
                deleteStmt.executeUpdate();
            }

            try (PreparedStatement insertStmt = conn.prepareStatement("""
                    INSERT INTO player_stats (
                        league_code, season, stat_type, player_name, team_name,
                        goals, assists, rank_position, updated_at
                    ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """)) {

                int rank = 1;
                for (JsonNode scorer : scorers) {
                    insertStmt.setString(1, leagueCode);
                    insertStmt.setInt(2, season);
                    insertStmt.setString(3, "SCORERS");
                    insertStmt.setString(4, scorer.path("player").path("name").asText(""));
                    insertStmt.setString(5, scorer.path("team").path("name").asText(""));
                    insertStmt.setInt(6, scorer.path("goals").asInt(0));
                    insertStmt.setInt(7, 0);
                    insertStmt.setInt(8, rank++);
                    insertStmt.setString(9, LocalDateTime.now().toString());

                    insertStmt.addBatch();
                }

                insertStmt.executeBatch();
            }

            updateSyncState(conn, leagueCode, season, "SCORERS", "OK");
            conn.commit();
        }
    }

    private void updateSyncState(Connection conn,
                                 String leagueCode,
                                 int season,
                                 String dataType,
                                 String status) throws Exception {

        try (PreparedStatement deleteStmt = conn.prepareStatement("""
                DELETE FROM data_sync_state
                WHERE league_code = ? AND season = ? AND data_type = ?
                """)) {
            deleteStmt.setString(1, leagueCode);
            deleteStmt.setInt(2, season);
            deleteStmt.setString(3, dataType);
            deleteStmt.executeUpdate();
        }

        try (PreparedStatement insertStmt = conn.prepareStatement("""
                INSERT INTO data_sync_state (
                    league_code, season, data_type, last_sync_at, status
                ) VALUES (?, ?, ?, ?, ?)
                """)) {
            insertStmt.setString(1, leagueCode);
            insertStmt.setInt(2, season);
            insertStmt.setString(3, dataType);
            insertStmt.setString(4, LocalDateTime.now().toString());
            insertStmt.setString(5, status);
            insertStmt.executeUpdate();
        }
    }
}