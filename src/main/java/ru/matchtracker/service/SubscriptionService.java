package ru.matchtracker.service;

import ru.matchtracker.model.Subscription;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class SubscriptionService {

    private static final String URL = "jdbc:sqlite:matchtracker.db";

    public void addSubscription(Subscription subscription) {
        String deleteSql = "DELETE FROM subscriptions WHERE chat_id = ? AND league_code = ?";
        String insertSql = "INSERT INTO subscriptions(chat_id, league_code, notify_before_minutes) VALUES(?,?,?)";

        try (Connection conn = DriverManager.getConnection(URL)) {

            try (PreparedStatement deleteStmt = conn.prepareStatement(deleteSql)) {
                deleteStmt.setLong(1, subscription.getChatId());
                deleteStmt.setString(2, subscription.getLeagueCode());
                deleteStmt.executeUpdate();
            }

            try (PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                insertStmt.setLong(1, subscription.getChatId());
                insertStmt.setString(2, subscription.getLeagueCode());
                insertStmt.setInt(3, subscription.getNotifyBeforeMinutes());
                insertStmt.executeUpdate();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public boolean removeSubscription(long chatId, String leagueCode) {
        String sql = "DELETE FROM subscriptions WHERE chat_id = ? AND league_code = ?";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, chatId);
            pstmt.setString(2, leagueCode);

            int rowsDeleted = pstmt.executeUpdate();
            return rowsDeleted > 0;

        } catch (Exception e) {
            e.printStackTrace();
        }

        return false;
    }

    public List<Subscription> getAllSubscriptions() {
        List<Subscription> list = new ArrayList<>();

        String sql = "SELECT chat_id, league_code, notify_before_minutes FROM subscriptions";

        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                list.add(new Subscription(
                        rs.getLong("chat_id"),
                        rs.getString("league_code"),
                        rs.getInt("notify_before_minutes")
                ));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }

    public List<Subscription> getSubscriptionsByChatId(long chatId) {
        List<Subscription> list = new ArrayList<>();

        String sql = "SELECT chat_id, league_code, notify_before_minutes FROM subscriptions WHERE chat_id = ?";

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, chatId);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new Subscription(
                            rs.getLong("chat_id"),
                            rs.getString("league_code"),
                            rs.getInt("notify_before_minutes")
                    ));
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return list;
    }
}