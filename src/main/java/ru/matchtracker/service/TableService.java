package ru.matchtracker.service;

import ru.matchtracker.model.TableEntry;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class TableService {

    private static final String URL = "jdbc:sqlite:matchtracker.db";
    private static final int DEFAULT_SEASON = 2025;

    public List<TableEntry> getLeagueTable(String leagueCode) {
        List<TableEntry> table = new ArrayList<>();

        String sql = """
                SELECT position, team_name, played, wins, draws, losses,
                       goals_for, goals_against, points
                FROM league_table
                WHERE league_code = ? AND season = ?
                ORDER BY position ASC
                """;

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, leagueCode);
            stmt.setInt(2, DEFAULT_SEASON);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    table.add(new TableEntry(
                            rs.getInt("position"),
                            rs.getString("team_name"),
                            rs.getInt("played"),
                            rs.getInt("wins"),
                            rs.getInt("draws"),
                            rs.getInt("losses"),
                            rs.getInt("goals_for"),
                            rs.getInt("goals_against"),
                            rs.getInt("points")
                    ));
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return table;
    }

    public TableEntry getTeamEntry(String leagueCode, String teamName) {
        String sql = """
                SELECT position, team_name, played, wins, draws, losses,
                       goals_for, goals_against, points
                FROM league_table
                WHERE league_code = ? AND season = ? AND team_name = ?
                LIMIT 1
                """;

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, leagueCode);
            stmt.setInt(2, DEFAULT_SEASON);
            stmt.setString(3, teamName);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new TableEntry(
                            rs.getInt("position"),
                            rs.getString("team_name"),
                            rs.getInt("played"),
                            rs.getInt("wins"),
                            rs.getInt("draws"),
                            rs.getInt("losses"),
                            rs.getInt("goals_for"),
                            rs.getInt("goals_against"),
                            rs.getInt("points")
                    );
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }

    public List<String> getLeagueTeams(String leagueCode) {
        List<String> teams = new ArrayList<>();

        String sql = """
                SELECT team_name
                FROM league_table
                WHERE league_code = ? AND season = ?
                ORDER BY position ASC
                """;

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, leagueCode);
            stmt.setInt(2, DEFAULT_SEASON);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    teams.add(rs.getString("team_name"));
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return teams;
    }
}