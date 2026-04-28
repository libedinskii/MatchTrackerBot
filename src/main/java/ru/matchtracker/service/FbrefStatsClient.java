package ru.matchtracker.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import ru.matchtracker.model.PlayerStat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class FbrefStatsClient {

    private static final Map<String, String> LEAGUE_URL_MAP = Map.of(
            "en1", "https://fbref.com/en/comps/9/stats/Premier-League-Stats",
            "es1", "https://fbref.com/en/comps/12/stats/La-Liga-Stats",
            "de1", "https://fbref.com/en/comps/20/stats/Bundesliga-Stats",
            "it1", "https://fbref.com/en/comps/11/stats/Serie-A-Stats",
            "fr1", "https://fbref.com/en/comps/13/stats/Ligue-1-Stats"
    );

    public List<PlayerStat> fetchTopScorers(String leagueCode) throws Exception {
        return fetchStats(leagueCode, "goals");
    }

    public List<PlayerStat> fetchTopAssists(String leagueCode) throws Exception {
        return fetchStats(leagueCode, "assists");
    }

    private List<PlayerStat> fetchStats(String leagueCode, String statType) throws Exception {
        String url = LEAGUE_URL_MAP.get(leagueCode);

        if (url == null) {
            throw new IllegalArgumentException("Неизвестный код лиги: " + leagueCode);
        }

        Document doc = Jsoup.connect(url)
                .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                .header("Accept-Language", "ru-RU,ru;q=0.9,en-US;q=0.8,en;q=0.7")
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,*/*;q=0.8")
                .header("Connection", "keep-alive")
                .timeout(60000)
                .maxBodySize(0)
                .get();

        Element statsTable = findMainStatsTable(doc);
        if (statsTable == null) {
            throw new RuntimeException("Не удалось найти таблицу статистики FBref для " + leagueCode);
        }

        List<PlayerStat> result = new ArrayList<>();
        Elements rows = statsTable.select("tbody tr");

        for (Element row : rows) {
            if (row.hasClass("thead")) {
                continue;
            }

            String playerName = textByDataStat(row, "player");
            String teamName = textByDataStat(row, "team");
            String goalsText = textByDataStat(row, "goals");
            String assistsText = textByDataStat(row, "assists");

            if (playerName.isBlank() || teamName.isBlank()) {
                continue;
            }

            int goals = parseIntSafe(goalsText);
            int assists = parseIntSafe(assistsText);

            if ("goals".equals(statType) && goals > 0) {
                result.add(new PlayerStat(playerName, teamName, goals, assists));
            }

            if ("assists".equals(statType) && assists > 0) {
                result.add(new PlayerStat(playerName, teamName, goals, assists));
            }
        }

        if ("goals".equals(statType)) {
            result.sort((a, b) -> Integer.compare(b.getGoals(), a.getGoals()));
        } else {
            result.sort((a, b) -> Integer.compare(b.getAssists(), a.getAssists()));
        }

        return result;
    }

    private Element findMainStatsTable(Document doc) {
        Element table = doc.selectFirst("table.stats_table");
        if (table != null) {
            return table;
        }

        Elements allTables = doc.select("table");
        for (Element tableElement : allTables) {
            if (tableElement.selectFirst("th[data-stat=player]") != null
                    && tableElement.selectFirst("th[data-stat=team]") != null) {
                return tableElement;
            }
        }

        return null;
    }

    private String textByDataStat(Element row, String dataStat) {
        Element cell = row.selectFirst("[data-stat=" + dataStat + "]");
        return cell != null ? cell.text().trim() : "";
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