package ru.matchtracker.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import ru.matchtracker.model.PlayerStat;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class WorldFootballStatsClient {

    private static final Map<String, String> GOALS_URL_MAP = Map.of(
            "de1", "https://www.worldfootball.net/competition/co12/germany-bundesliga/statistics-goals/",
            "en1", "https://www.worldfootball.net/competition/co91/england-premier-league/statistics-goals/",
            "es1", "https://www.worldfootball.net/competition/co97/spain-primera-division/statistics-goals/",
            "it1", "https://www.worldfootball.net/competition/co111/italy-serie-a/statistics-goals/",
            "fr1", "https://www.worldfootball.net/competition/co71/france-ligue-1/statistics-goals/"
    );

    private static final Map<String, String> ASSISTS_URL_MAP = Map.of(
            "de1", "https://www.worldfootball.net/competition/co12/germany-bundesliga/statistics-assists/",
            "en1", "https://www.worldfootball.net/competition/co91/england-premier-league/statistics-assists/",
            "es1", "https://www.worldfootball.net/competition/co97/spain-primera-division/statistics-assists/",
            "it1", "https://www.worldfootball.net/competition/co111/italy-serie-a/statistics-assists/",
            "fr1", "https://www.worldfootball.net/competition/co71/france-ligue-1/statistics-assists/"
    );

    public List<PlayerStat> fetchTopScorers(String leagueCode) throws Exception {
        String url = GOALS_URL_MAP.get(leagueCode);
        if (url == null) {
            throw new IllegalArgumentException("Неизвестный код лиги: " + leagueCode);
        }

        List<PlayerStat> result = parseStatsTable(url, true);
        result.sort(Comparator.comparingInt(PlayerStat::getGoals).reversed());
        return result;
    }

    public List<PlayerStat> fetchTopAssists(String leagueCode) throws Exception {
        String url = ASSISTS_URL_MAP.get(leagueCode);
        if (url == null) {
            throw new IllegalArgumentException("Неизвестный код лиги: " + leagueCode);
        }

        List<PlayerStat> result = parseStatsTable(url, false);
        result.sort(Comparator.comparingInt(PlayerStat::getAssists).reversed());
        return result;
    }

    private List<PlayerStat> parseStatsTable(String url, boolean goalsMode) throws Exception {
        Document doc = Jsoup.connect(url)
                .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                .header("Accept-Language", "ru-RU,ru;q=0.9,en-US;q=0.8,en;q=0.7")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                .timeout(60000)
                .maxBodySize(0)
                .get();

        Element table = findStatisticsTable(doc);
        if (table == null) {
            throw new RuntimeException("Не удалось найти статистическую таблицу на странице: " + url);
        }

        List<PlayerStat> result = new ArrayList<>();
        Elements rows = table.select("tr");

        for (Element row : rows) {
            Elements cells = row.select("td");
            if (cells.size() < 4) {
                continue;
            }

            // Обычно структура такая:
            // 0: позиция
            // 1: игрок
            // 2: команда
            // 3: матчи
            // 4: голы/ассисты
            String playerName = cells.get(1).text().trim();
            String teamName = cells.get(2).text().trim();
            int statValue = 0;

            if (cells.size() >= 5) {
                statValue = parseIntSafe(cells.get(4).text());
            } else if (cells.size() >= 4) {
                statValue = parseIntSafe(cells.get(3).text());
            }

            if (playerName.isBlank() || teamName.isBlank() || statValue <= 0) {
                continue;
            }

            if (goalsMode) {
                result.add(new PlayerStat(playerName, teamName, statValue, 0));
            } else {
                result.add(new PlayerStat(playerName, teamName, 0, statValue));
            }
        }

        return result;
    }

    private Element findStatisticsTable(Document doc) {
        for (Element table : doc.select("table")) {
            String text = table.text().toLowerCase();
            if (text.contains("player") && text.contains("matches")) {
                return table;
            }
        }
        return null;
    }

    private int parseIntSafe(String value) {
        if (value == null || value.isBlank()) {
            return 0;
        }

        try {
            return Integer.parseInt(value.replaceAll("[^0-9]", ""));
        } catch (Exception e) {
            return 0;
        }
    }
}