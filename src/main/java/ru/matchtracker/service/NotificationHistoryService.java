package ru.matchtracker.service;

import ru.matchtracker.model.SentNotification;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class NotificationHistoryService {

    private static final String URL = "jdbc:sqlite:matchtracker.db";

    public boolean wasNotificationSent(SentNotification notification) {

        String sql = """
                SELECT COUNT(*) 
                FROM sent_notifications
                WHERE chat_id = ?
                  AND league_code = ?
                  AND home_team = ?
                  AND away_team = ?
                  AND match_time = ?
                  AND notification_type = ?
                """;

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, notification.getChatId());
            pstmt.setString(2, notification.getLeagueCode());
            pstmt.setString(3, notification.getHomeTeam());
            pstmt.setString(4, notification.getAwayTeam());
            pstmt.setString(5, notification.getMatchTime());
            pstmt.setString(6, notification.getNotificationType());

            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return rs.getInt(1) > 0;
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return false;
    }

    public void saveSentNotification(SentNotification notification) {

        String sql = """
                INSERT INTO sent_notifications
                (chat_id, league_code, home_team, away_team, match_time, notification_type)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = DriverManager.getConnection(URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setLong(1, notification.getChatId());
            pstmt.setString(2, notification.getLeagueCode());
            pstmt.setString(3, notification.getHomeTeam());
            pstmt.setString(4, notification.getAwayTeam());
            pstmt.setString(5, notification.getMatchTime());
            pstmt.setString(6, notification.getNotificationType());

            pstmt.executeUpdate();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}