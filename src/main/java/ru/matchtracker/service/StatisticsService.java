package ru.matchtracker.service;

import ru.matchtracker.model.PlayerStat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class StatisticsService {

    private static final String URL = "jdbc:sqlite:matchtracker.db";

    public List<PlayerStat> getTopScorers(String leagueCode, int season) {
        return getStatsByType(leagueCode, season, "SCORERS");
    }

    public List<PlayerStat> getTopAssists(String leagueCode, int season) {
        return getStatsByType(leagueCode, season, "ASSISTS");
    }

    public List<PlayerStat> getTopRatedPlayers(String leagueCode, int season) {
        List<PlayerStat> scorers = getTopScorers(leagueCode, season);
        List<PlayerStat> assists = getTopAssists(leagueCode, season);

        Map<String, PlayerStat> merged = new LinkedHashMap<>();

        for (int i = 0; i < scorers.size(); i++) {
            PlayerStat scorer = scorers.get(i);
            String key = buildKey(scorer.getPlayerName(), scorer.getTeamName());

            PlayerStat player = new PlayerStat(
                    scorer.getPlayerName(),
                    scorer.getTeamName(),
                    scorer.getGoals(),
                    0
            );

            double bonus = 0.0;
            if (i < 3) {
                bonus += 2.0;
            }

            double impactScore = scorer.getGoals() * 4.0 + bonus;
            player.setImpactScore(impactScore);

            merged.put(key, player);
        }

        for (int i = 0; i < assists.size(); i++) {
            PlayerStat assistPlayer = assists.get(i);
            String key = buildKey(assistPlayer.getPlayerName(), assistPlayer.getTeamName());

            if (merged.containsKey(key)) {
                PlayerStat existing = merged.get(key);
                existing.setAssists(assistPlayer.getAssists());

                double bonus = 0.0;
                bonus += 2.0; // игрок есть и в голах, и в ассистах

                if (getPosition(scorers, existing.getPlayerName(), existing.getTeamName()) <= 3) {
                    bonus += 2.0;
                }

                if (i < 3) {
                    bonus += 2.0;
                }

                double impactScore = existing.getGoals() * 4.0
                        + existing.getAssists() * 3.0
                        + bonus;

                existing.setImpactScore(impactScore);
            } else {
                PlayerStat player = new PlayerStat(
                        assistPlayer.getPlayerName(),
                        assistPlayer.getTeamName(),
                        0,
                        assistPlayer.getAssists()
                );

                double bonus = 0.0;
                if (i < 3) {
                    bonus += 2.0;
                }

                double impactScore = assistPlayer.getAssists() * 3.0 + bonus;
                player.setImpactScore(impactScore);

                merged.put(key, player);
            }
        }

        List<PlayerStat> result = new ArrayList<>(merged.values());
        result.sort((a, b) -> Double.compare(b.getImpactScore(), a.getImpactScore()));

        return result;
    }

    public List<PlayerStat> getTopGoalPlusPass(String leagueCode, int season) {
        List<PlayerStat> ratedPlayers = getTopRatedPlayers(leagueCode, season);

        ratedPlayers.sort((a, b) -> Integer.compare(
                (b.getGoals() + b.getAssists()),
                (a.getGoals() + a.getAssists())
        ));

        return ratedPlayers;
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

                    double impactScore = rs.getInt("goals") * 4.0 + rs.getInt("assists") * 3.0;
                    stat.setImpactScore(impactScore);

                    stats.add(stat);
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return stats;
    }

    private String buildKey(String playerName, String teamName) {
        return playerName.trim().toLowerCase() + "|" + teamName.trim().toLowerCase();
    }

    private int getPosition(List<PlayerStat> players, String playerName, String teamName) {
        for (int i = 0; i < players.size(); i++) {
            PlayerStat stat = players.get(i);
            if (stat.getPlayerName().equalsIgnoreCase(playerName)
                    && stat.getTeamName().equalsIgnoreCase(teamName)) {
                return i + 1;
            }
        }
        return Integer.MAX_VALUE;
    }
}