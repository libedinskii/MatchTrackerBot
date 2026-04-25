package ru.matchtracker.service;

import ru.matchtracker.model.PlayerStat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;

public class StatisticsService {

    private static final String URL = "jdbc:sqlite:matchtracker.db";

    public List<PlayerStat> getTopScorers(String leagueCode, int season) {
        return getStatsByType(leagueCode, season, "SCORERS");
    }

    public List<PlayerStat> getTopAssists(String leagueCode, int season) {
        return getStatsByType(leagueCode, season, "ASSISTS");
    }

    public List<PlayerStat> getTopRatedPlayers(String leagueCode, int season) {
        return getStatsByType(leagueCode, season, "RATING");
    }

    private List<PlayerStat> getStatsByType(String leagueCode, int season, String statType) {
        List<PlayerStat> stats = new ArrayList<>();

        String sql = """
                SELECT player_name, team_name, goals, assists, rank_position
                FROM player_stats
                WHERE league_code = ? AND season = ? AND stat_type = ?
                ORDER BY rank_position ASC
                """;

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, leagueCode);
            stmt.setInt(2, season);
            stmt.setString(3, statType);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    PlayerStat stat = new PlayerStat(
                            rs.getString("player_name"),
                            rs.getString("team_name"),
                            rs.getInt("goals"),
                            rs.getInt("assists")
                    );
                    stats.add(stat);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return stats;
    }
}