package ru.matchtracker.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

public class DatabaseInitializer {

    private static final String URL = "jdbc:sqlite:matchtracker.db";

    public static void init() {
        try (Connection conn = DriverManager.getConnection(URL);
             Statement stmt = conn.createStatement()) {

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS subscriptions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        chat_id INTEGER NOT NULL,
                        league_code TEXT NOT NULL,
                        notify_before_minutes INTEGER NOT NULL DEFAULT 60,
                        UNIQUE(chat_id, league_code)
                    );
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS favorite_teams (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        chat_id INTEGER NOT NULL UNIQUE,
                        league_code TEXT NOT NULL,
                        team_name TEXT NOT NULL
                    );
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS sent_notifications (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        chat_id INTEGER NOT NULL,
                        league_code TEXT NOT NULL,
                        home_team TEXT NOT NULL,
                        away_team TEXT NOT NULL,
                        match_time TEXT NOT NULL,
                        notification_type TEXT NOT NULL
                    );
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS league_matches (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        league_code TEXT NOT NULL,
                        season INTEGER NOT NULL,
                        matchday INTEGER,
                        home_team TEXT NOT NULL,
                        away_team TEXT NOT NULL,
                        kickoff_utc TEXT NOT NULL,
                        status TEXT,
                        stage TEXT,
                        group_name TEXT,
                        home_score INTEGER,
                        away_score INTEGER,
                        api_match_id INTEGER,
                        updated_at TEXT NOT NULL,
                        UNIQUE(league_code, season, api_match_id)
                    );
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS league_table (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        league_code TEXT NOT NULL,
                        season INTEGER NOT NULL,
                        position INTEGER NOT NULL,
                        team_name TEXT NOT NULL,
                        played INTEGER NOT NULL,
                        wins INTEGER NOT NULL,
                        draws INTEGER NOT NULL,
                        losses INTEGER NOT NULL,
                        goals_for INTEGER NOT NULL,
                        goals_against INTEGER NOT NULL,
                        points INTEGER NOT NULL,
                        api_team_id INTEGER,
                        updated_at TEXT NOT NULL,
                        UNIQUE(league_code, season, team_name)
                    );
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS player_stats (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        league_code TEXT NOT NULL,
                        season INTEGER NOT NULL,
                        stat_type TEXT NOT NULL,
                        player_name TEXT NOT NULL,
                        team_name TEXT NOT NULL,
                        goals INTEGER NOT NULL DEFAULT 0,
                        assists INTEGER NOT NULL DEFAULT 0,
                        rank_position INTEGER,
                        updated_at TEXT NOT NULL
                    );
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS data_sync_state (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        league_code TEXT NOT NULL,
                        season INTEGER NOT NULL,
                        data_type TEXT NOT NULL,
                        last_sync_at TEXT NOT NULL,
                        status TEXT,
                        UNIQUE(league_code, season, data_type)
                    );
                    """);


            System.out.println("База данных matchtracker.db успешно инициализирована.");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}