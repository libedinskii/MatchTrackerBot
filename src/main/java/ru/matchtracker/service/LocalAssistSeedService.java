package ru.matchtracker.service;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class LocalAssistSeedService {

    private static final String URL = "jdbc:sqlite:matchtracker.db";

    public void seedAllAssists(int season) {
        try (Connection conn = DriverManager.getConnection(URL)) {
            conn.setAutoCommit(false);

            seedLeague(conn, "fr1", season, ligue1());
            seedLeague(conn, "en1", season, premierLeague());
            seedLeague(conn, "es1", season, laLiga());
            seedLeague(conn, "de1", season, bundesliga());
            seedLeague(conn, "it1", season, serieA());

            conn.commit();
            System.out.println("Локальные ассисты успешно загружены.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void seedLeague(Connection conn, String leagueCode, int season, List<AssistRow> rows) throws Exception {
        try (PreparedStatement deleteStmt = conn.prepareStatement("""
                DELETE FROM player_stats
                WHERE league_code = ? AND season = ? AND stat_type = 'ASSISTS'
                """)) {
            deleteStmt.setString(1, leagueCode);
            deleteStmt.setInt(2, season);
            deleteStmt.executeUpdate();
        }

        try (PreparedStatement insertStmt = conn.prepareStatement("""
                INSERT INTO player_stats (
                    league_code, season, stat_type, player_name, team_name,
                    goals, assists, rank_position, updated_at
                ) VALUES (?, ?, 'ASSISTS', ?, ?, ?, ?, ?, ?)
                """)) {

            int rank = 1;
            for (AssistRow row : rows) {
                insertStmt.setString(1, leagueCode);
                insertStmt.setInt(2, season);
                insertStmt.setString(3, row.playerName);
                insertStmt.setString(4, row.teamName);
                insertStmt.setInt(5, 0);
                insertStmt.setInt(6, row.assists);
                insertStmt.setInt(7, rank++);
                insertStmt.setString(8, LocalDateTime.now().toString());
                insertStmt.addBatch();
            }

            insertStmt.executeBatch();
        }
    }

    private List<AssistRow> ligue1() {
        List<AssistRow> list = new ArrayList<>();
        list.add(new AssistRow("Adrien Thomasson", "RC Lens", 9));
        list.add(new AssistRow("Ludovic Ajorque", "Stade Brestois 29", 8));
        list.add(new AssistRow("Ousmane Dembele", "Paris Saint-Germain FC", 7));
        list.add(new AssistRow("de Moneira", "Olympique Lyonnais", 7));
        list.add(new AssistRow("Afonso Moreira", "Olympique Lyonnais", 7));
        list.add(new AssistRow("Vitinha", "Paris Saint-Germain FC", 7));
        list.add(new AssistRow("Gauthier Hein", "FC Metz", 7));
        list.add(new AssistRow("Mason Greenwood", "Olympique de Marseille", 7));
        list.add(new AssistRow("Arsene Kouassi", "FC Lorient", 7));
        list.add(new AssistRow("Mathieu Udol", "RC Lens", 7));
        return list;
    }

    private List<AssistRow> premierLeague() {
        List<AssistRow> list = new ArrayList<>();
        list.add(new AssistRow("Bruno Fernandes", "Manchester United FC", 21));
        list.add(new AssistRow("Rayan Cherki", "Manchester City FC", 12));
        list.add(new AssistRow("Jarrod Bowen", "West Ham United FC", 11));
        list.add(new AssistRow("Erling Haaland", "Manchester City FC", 8));
        list.add(new AssistRow("Mohamed Salah", "Liverpool FC", 7));
        list.add(new AssistRow("Harry Wilson", "Fulham FC", 7));
        list.add(new AssistRow("Dominik Szoboszlai", "Liverpool FC", 7));
        list.add(new AssistRow("Jack Grealish", "Everton FC", 6));
        list.add(new AssistRow("Lucas Digne", "Aston Villa FC", 6));
        list.add(new AssistRow("Leandro Trossard", "Arsenal FC", 6));
        return list;
    }

    private List<AssistRow> laLiga() {
        List<AssistRow> list = new ArrayList<>();
        list.add(new AssistRow("Lamine Yamal", "FC Barcelona", 12));
        list.add(new AssistRow("Luis Milla", "Getafe CF", 10));
        list.add(new AssistRow("Fermin Lopez", "FC Barcelona", 9));
        list.add(new AssistRow("Arda Guler", "Real Madrid CF", 9));
        list.add(new AssistRow("Lopez Gonzalez", "FC Barcelona", 9));
        list.add(new AssistRow("Marcus Rashford", "FC Barcelona", 8));
        list.add(new AssistRow("Dani Olmo", "FC Barcelona", 8));
        list.add(new AssistRow("Abde Ezzalzouli", "Real Betis Balompie", 8));
        list.add(new AssistRow("Nicolas Pepe", "Villarreal CF", 8));
        list.add(new AssistRow("Federico Valverde", "Real Madrid CF", 8));
        return list;
    }

    private List<AssistRow> bundesliga() {
        List<AssistRow> list = new ArrayList<>();
        list.add(new AssistRow("Michael Olise", "FC Bayern Munchen", 19));
        list.add(new AssistRow("Julian Ryerson", "Borussia Dortmund", 16));
        list.add(new AssistRow("Marulanda Diaz", "FC Bayern Munchen", 14));
        list.add(new AssistRow("Andrej Ilic", "1. FC Union Berlin", 11));
        list.add(new AssistRow("Fares Chaibi", "Eintracht Frankfurt", 9));
        list.add(new AssistRow("Konrad Laimer", "FC Bayern Munchen", 9));
        list.add(new AssistRow("Bazoumana Toure", "TSG 1899 Hoffenheim", 9));
        list.add(new AssistRow("Jamie Leweling", "VfB Stuttgart", 9));
        list.add(new AssistRow("Christian Eriksen", "VfL Wolfsburg", 9));
        list.add(new AssistRow("Christoph Baumgartner", "RB Leipzig", 9));
        return list;
    }

    private List<AssistRow> serieA() {
        List<AssistRow> list = new ArrayList<>();
        list.add(new AssistRow("Federico Dimarco", "FC Internazionale Milano", 16));
        list.add(new AssistRow("Armand Lauriente", "US Sassuolo Calcio", 10));
        list.add(new AssistRow("Caraballo Rodriguez", "Como 1907", 9));
        list.add(new AssistRow("Nicolo Barella", "FC Internazionale Milano", 8));
        list.add(new AssistRow("Paulo Dybala", "AS Roma", 6));
        list.add(new AssistRow("Maxence Caqueret", "Como 1907", 6));
        list.add(new AssistRow("du Santana", "SSC Napoli", 6));
        list.add(new AssistRow("Marcus Thuram", "FC Internazionale Milano", 6));
        list.add(new AssistRow("Lautaro Martinez", "FC Internazionale Milano", 6));
        list.add(new AssistRow("Nicolo Zaniolo", "Udinese Calcio", 6));
        return list;
    }

    private static class AssistRow {
        private final String playerName;
        private final String teamName;
        private final int assists;

        private AssistRow(String playerName, String teamName, int assists) {
            this.playerName = playerName;
            this.teamName = teamName;
            this.assists = assists;
        }
    }
}