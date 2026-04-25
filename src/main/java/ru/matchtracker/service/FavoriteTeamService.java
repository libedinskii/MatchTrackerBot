package ru.matchtracker.service;

import ru.matchtracker.model.FavoriteTeam;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class FavoriteTeamService {

    private static final String URL = "jdbc:sqlite:matchtracker.db";

    public void saveFavoriteTeam(FavoriteTeam favoriteTeam) {
        String deleteSql = "DELETE FROM favorite_teams WHERE chat_id = ?";
        String insertSql = "INSERT INTO favorite_teams(chat_id, league_code, team_name) VALUES(?,?,?)";

        try (Connection conn = DriverManager.getConnection(URL)) {

            try (PreparedStatement deleteStmt = conn.prepareStatement(deleteSql)) {
                deleteStmt.setLong(1, favoriteTeam.getChatId());
                deleteStmt.executeUpdate();
            }

            try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                insertStmt.setLong(1, favoriteTeam.getChatId());
                insertStmt.setString(2, favoriteTeam.getLeagueCode());
                insertStmt.setString(3, favoriteTeam.getTeamName());
                insertStmt.executeUpdate();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public FavoriteTeam getFavoriteTeam(long chatId) {
        String sql = "SELECT chat_id, league_code, team_name FROM favorite_teams WHERE chat_id = ?";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, chatId);

            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new FavoriteTeam(
                            rs.getLong("chat_id"),
                            rs.getString("league_code"),
                            rs.getString("team_name")
                    );
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return null;
    }

    public boolean removeFavoriteTeam(long chatId) {
        String sql = "DELETE FROM favorite_teams WHERE chat_id = ?";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, chatId);
            int rows = pstmt.executeUpdate();
            return rows > 0;

        } catch (Exception e) {
            e.printStackTrace();
        }

        return false;
    }

    public List<FavoriteTeam> getAllFavoriteTeams() {
        List<FavoriteTeam> list = new ArrayList<>();

        String sql = "SELECT chat_id, league_code, team_name FROM favorite_teams";

        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                list.add(new FavoriteTeam(
                        rs.getLong("chat_id"),
                        rs.getString("league_code"),
                        rs.getString("team_name")
                ));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }
}