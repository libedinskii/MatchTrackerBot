package ru.matchtracker.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;

public class FootballDataApiClient {

    private static final String BASE_URL = "https://api.football-data.org/v4";
    private static final Map<String, String> LEAGUE_CODE_MAP = Map.of(
            "de1", "BL1",
            "en1", "PL",
            "es1", "PD",
            "it1", "SA",
            "fr1", "FL1",
            "cl", "CL",
            "wc", "WC"
    );

    private final OkHttpClient client;
    private final ObjectMapper mapper;
    private final String apiToken;

    public FootballDataApiClient() {
        this.client = new OkHttpClient.Builder()
                .callTimeout(Duration.ofSeconds(20))
                .connectTimeout(Duration.ofSeconds(10))
                .readTimeout(Duration.ofSeconds(20))
                .build();

        this.mapper = new ObjectMapper();

        // Сначала пробуем системное свойство, потом переменную окружения
        String tokenFromProperty = System.getProperty("football.data.token");
        String tokenFromEnv = System.getenv("FOOTBALL_DATA_API_TOKEN");

        this.apiToken = tokenFromProperty != null && !tokenFromProperty.isBlank()
                ? tokenFromProperty
                : tokenFromEnv;
    }

    public JsonNode fetchMatches(String internalLeagueCode, int season) throws IOException {
        String competitionCode = resolveCompetitionCode(internalLeagueCode);

        HttpUrl url = HttpUrl.parse(BASE_URL + "/competitions/" + competitionCode + "/matches")
                .newBuilder()
                .addQueryParameter("season", String.valueOf(season))
                .build();

        return executeJsonRequest(url);
    }

    public JsonNode fetchStandings(String internalLeagueCode, int season) throws IOException {
        String competitionCode = resolveCompetitionCode(internalLeagueCode);

        HttpUrl url = HttpUrl.parse(BASE_URL + "/competitions/" + competitionCode + "/standings")
                .newBuilder()
                .addQueryParameter("season", String.valueOf(season))
                .build();

        return executeJsonRequest(url);
    }

    public JsonNode fetchScorers(String internalLeagueCode, int season) throws IOException {
        String competitionCode = resolveCompetitionCode(internalLeagueCode);

        HttpUrl url = HttpUrl.parse(BASE_URL + "/competitions/" + competitionCode + "/scorers")
                .newBuilder()
                .addQueryParameter("season", String.valueOf(season))
                .build();

        return executeJsonRequest(url);
    }

    public JsonNode fetchCompetitionInfo(String internalLeagueCode) throws IOException {
        String competitionCode = resolveCompetitionCode(internalLeagueCode);

        HttpUrl url = HttpUrl.parse(BASE_URL + "/competitions/" + competitionCode)
                .newBuilder()
                .build();

        return executeJsonRequest(url);
    }

    private JsonNode executeJsonRequest(HttpUrl url) throws IOException {
        if (apiToken == null || apiToken.isBlank()) {
            throw new IllegalStateException("""
                    Не найден токен football-data.org.
                    Укажи его как:
                    -Dfootball.data.token=YOUR_TOKEN
                    или переменную окружения FOOTBALL_DATA_API_TOKEN
                    """);
        }

        Request request = new Request.Builder()
                .url(url)
                .get()
                .addHeader("X-Auth-Token", apiToken)
                .addHeader("Accept", "application/json")
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (response.body() == null) {
                throw new IOException("Пустой ответ от football-data.org");
            }

            String body = response.body().string();

            if (!response.isSuccessful()) {
                throw new IOException("Ошибка football-data.org: HTTP " + response.code() + ", body=" + body);
            }

            return mapper.readTree(body);
        }
    }

    private String resolveCompetitionCode(String internalLeagueCode) {
        String competitionCode = LEAGUE_CODE_MAP.get(internalLeagueCode);

        if (competitionCode == null) {
            throw new IllegalArgumentException("Неизвестный код лиги: " + internalLeagueCode);
        }

        return competitionCode;
    }
}