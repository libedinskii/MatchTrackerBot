package ru.matchtracker.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;
import java.time.Duration;

public class ApiFootballClient {

    private static final String BASE_URL = "https://v3.football.api-sports.io";

    private final OkHttpClient client;
    private final ObjectMapper mapper;
    private final String apiKey;

    public ApiFootballClient() {
        this.client = new OkHttpClient.Builder()
                .callTimeout(Duration.ofSeconds(20))
                .connectTimeout(Duration.ofSeconds(10))
                .readTimeout(Duration.ofSeconds(20))
                .build();

        this.mapper = new ObjectMapper();

        String keyFromProperty = System.getProperty("api.football.key");
        String keyFromEnv = System.getenv("API_FOOTBALL_KEY");

        this.apiKey = keyFromProperty != null && !keyFromProperty.isBlank()
                ? keyFromProperty
                : keyFromEnv;
    }

    public JsonNode fetchLeagues() throws IOException {
        HttpUrl url = HttpUrl.parse(BASE_URL + "/leagues")
                .newBuilder()
                .build();

        return executeJsonRequest(url);
    }

    public JsonNode fetchLeagueById(int leagueId, int season) throws IOException {
        HttpUrl url = HttpUrl.parse(BASE_URL + "/leagues")
                .newBuilder()
                .addQueryParameter("id", String.valueOf(leagueId))
                .addQueryParameter("season", String.valueOf(season))
                .build();

        return executeJsonRequest(url);
    }

    public JsonNode fetchPlayersPage(int leagueId, int season, int page) throws IOException {
        HttpUrl url = HttpUrl.parse(BASE_URL + "/players")
                .newBuilder()
                .addQueryParameter("league", String.valueOf(leagueId))
                .addQueryParameter("season", String.valueOf(season))
                .addQueryParameter("page", String.valueOf(page))
                .build();

        return executeJsonRequest(url);
    }

    public JsonNode fetchTopScorers(int leagueId, int season) throws IOException {
        HttpUrl url = HttpUrl.parse(BASE_URL + "/players/topscorers")
                .newBuilder()
                .addQueryParameter("league", String.valueOf(leagueId))
                .addQueryParameter("season", String.valueOf(season))
                .build();

        return executeJsonRequest(url);
    }

    public JsonNode fetchTopAssists(int leagueId, int season) throws IOException {
        HttpUrl url = HttpUrl.parse(BASE_URL + "/players/topassists")
                .newBuilder()
                .addQueryParameter("league", String.valueOf(leagueId))
                .addQueryParameter("season", String.valueOf(season))
                .build();

        return executeJsonRequest(url);
    }

    public JsonNode fetchTopRedCards(int leagueId, int season) throws IOException {
        HttpUrl url = HttpUrl.parse(BASE_URL + "/players/topredcards")
                .newBuilder()
                .addQueryParameter("league", String.valueOf(leagueId))
                .addQueryParameter("season", String.valueOf(season))
                .build();

        return executeJsonRequest(url);
    }

    public JsonNode fetchTopYellowCards(int leagueId, int season) throws IOException {
        HttpUrl url = HttpUrl.parse(BASE_URL + "/players/topyellowcards")
                .newBuilder()
                .addQueryParameter("league", String.valueOf(leagueId))
                .addQueryParameter("season", String.valueOf(season))
                .build();

        return executeJsonRequest(url);
    }

    public JsonNode fetchTeams(int leagueId, int season) throws IOException {
        HttpUrl url = HttpUrl.parse(BASE_URL + "/teams")
                .newBuilder()
                .addQueryParameter("league", String.valueOf(leagueId))
                .addQueryParameter("season", String.valueOf(season))
                .build();

        return executeJsonRequest(url);
    }

    private JsonNode executeJsonRequest(HttpUrl url) throws IOException {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("""
                    Не найден API-Football key.
                    Укажи его как:
                    -Dapi.football.key=YOUR_KEY
                    или переменную окружения API_FOOTBALL_KEY
                    """);
        }

        Request request = new Request.Builder()
                .url(url)
                .get()
                .addHeader("x-apisports-key", apiKey)
                .addHeader("Accept", "application/json")
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (response.body() == null) {
                throw new IOException("Пустой ответ от API-Football");
            }

            String body = response.body().string();

            if (!response.isSuccessful()) {
                throw new IOException("Ошибка API-Football: HTTP " + response.code() + ", body=" + body);
            }

            return mapper.readTree(body);
        }
    }
}