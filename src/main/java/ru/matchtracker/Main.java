package ru.matchtracker;

import com.fasterxml.jackson.databind.JsonNode;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;
import ru.matchtracker.bot.MatchTrackerBot;
import ru.matchtracker.config.DatabaseInitializer;
import ru.matchtracker.service.ApiFootballClient;
import ru.matchtracker.service.DataSyncService;
import ru.matchtracker.service.NotificationScheduler;


public class Main {

    public static void main(String[] args) {
        try {
            DatabaseInitializer.init();

            ApiFootballClient apiFootballClient = new ApiFootballClient();
            System.out.println(apiFootballClient.fetchLeagues().toPrettyString());

            // ВРЕМЕННО: синхронизация только одной лиги
//            DataSyncService dataSyncService = new DataSyncService();
//            dataSyncService.syncAllForLeague("fr1", 2025);

            TelegramBotsApi botsApi =
                    new TelegramBotsApi(DefaultBotSession.class);

            MatchTrackerBot bot = new MatchTrackerBot();
            botsApi.registerBot(bot);

            NotificationScheduler scheduler = new NotificationScheduler();
            scheduler.start(bot);

            System.out.println("Match Tracker Bot успешно запущен");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}