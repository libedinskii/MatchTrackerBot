package ru.matchtracker;

import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;
import ru.matchtracker.bot.MatchTrackerBot;
import ru.matchtracker.config.DatabaseInitializer;
import ru.matchtracker.service.DataSyncService;
import ru.matchtracker.service.LocalAssistSeedService;
import ru.matchtracker.service.NotificationScheduler;

public class Main {

    private static final int CURRENT_SEASON = 2025;
    private static final int WORLD_CUP_SEASON = 2026;

    private static final boolean ENABLE_API_SYNC = false;
    private static final long SYNC_DELAY_MS = 65000;

    public static void main(String[] args) {
        try {
            DatabaseInitializer.init();

            LocalAssistSeedService localAssistSeedService = new LocalAssistSeedService();
            localAssistSeedService.seedAllAssists(CURRENT_SEASON);

            if (ENABLE_API_SYNC) {
                syncLeagueSafely("de1", CURRENT_SEASON);
                syncLeagueSafely("en1", CURRENT_SEASON);
                syncLeagueSafely("es1", CURRENT_SEASON);
                syncLeagueSafely("it1", CURRENT_SEASON);
                syncLeagueSafely("fr1", CURRENT_SEASON);
                syncLeagueSafely("cl", CURRENT_SEASON);
                syncLeagueSafely("wc", WORLD_CUP_SEASON);
            }

            TelegramBotsApi botsApi = new TelegramBotsApi(DefaultBotSession.class);

            MatchTrackerBot bot = new MatchTrackerBot();
            botsApi.registerBot(bot);

            NotificationScheduler scheduler = new NotificationScheduler();
            scheduler.start(bot);

            System.out.println("Match Tracker Bot успешно запущен");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void syncLeagueSafely(String leagueCode, int season) {
        try {
            System.out.println("Синхронизация лиги: " + leagueCode + " сезон " + season);

            DataSyncService dataSyncService = new DataSyncService();
            dataSyncService.syncAllForLeague(leagueCode, season);

            System.out.println("Лига успешно синхронизирована: " + leagueCode);

            Thread.sleep(SYNC_DELAY_MS);
        } catch (Exception e) {
            System.out.println("Ошибка синхронизации лиги " + leagueCode + ": " + e.getMessage());
            e.printStackTrace();
        }
    }
}