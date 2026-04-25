package ru.matchtracker.service;

import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.bots.AbsSender;
import ru.matchtracker.model.FavoriteTeam;
import ru.matchtracker.model.ScheduleMatch;
import ru.matchtracker.model.SentNotification;
import ru.matchtracker.model.Subscription;

import java.time.Duration;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class NotificationScheduler {

    private static final String LEAGUE_BEFORE_MATCH = "LEAGUE_BEFORE_MATCH";
    private static final String LEAGUE_STARTED = "LEAGUE_STARTED";
    private static final String FAVORITE_TEAM_BEFORE_MATCH = "FAVORITE_TEAM_BEFORE_MATCH";
    private static final String FAVORITE_TEAM_STARTED = "FAVORITE_TEAM_STARTED";

    private static final ZoneId USER_ZONE = ZoneId.of("+09:00");

    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor();

    public void start(AbsSender bot) {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                SubscriptionService subscriptionService = new SubscriptionService();
                FavoriteTeamService favoriteTeamService = new FavoriteTeamService();
                NotificationHistoryService historyService = new NotificationHistoryService();
                ScheduleService scheduleService = new ScheduleService();

                ZonedDateTime now = ZonedDateTime.now(USER_ZONE);

                processLeagueSubscriptions(bot, subscriptionService, historyService, scheduleService, now);
                processFavoriteTeams(bot, favoriteTeamService, historyService, scheduleService, now);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }, 0, 1, TimeUnit.MINUTES);
    }

    private void processLeagueSubscriptions(AbsSender bot,
                                            SubscriptionService subscriptionService,
                                            NotificationHistoryService historyService,
                                            ScheduleService scheduleService,
                                            ZonedDateTime now) {

        List<Subscription> subscriptions = subscriptionService.getAllSubscriptions();

        for (Subscription subscription : subscriptions) {
            List<ScheduleMatch> matches =
                    scheduleService.getLeagueSchedule(subscription.getLeagueCode());

            for (ScheduleMatch match : matches) {
                ZonedDateTime kickoffDateTime = scheduleService.parseKickoff(match.getKickoffUtc());

                if (kickoffDateTime == null) {
                    continue;
                }

                long minutesBeforeMatch = Duration.between(now, kickoffDateTime).toMinutes();

                if (minutesBeforeMatch > 0 &&
                        minutesBeforeMatch <= subscription.getNotifyBeforeMinutes()) {

                    SentNotification beforeNotification = new SentNotification(
                            subscription.getChatId(),
                            subscription.getLeagueCode(),
                            match.getHomeTeam(),
                            match.getAwayTeam(),
                            match.getKickoffUtc(),
                            LEAGUE_BEFORE_MATCH
                    );

                    if (!historyService.wasNotificationSent(beforeNotification)) {
                        sendLeagueNotification(
                                bot,
                                subscription.getChatId(),
                                subscription.getLeagueCode(),
                                match,
                                minutesBeforeMatch
                        );

                        historyService.saveSentNotification(beforeNotification);
                    }
                }

                if (minutesBeforeMatch <= 0 && minutesBeforeMatch >= -1) {
                    SentNotification startedNotification = new SentNotification(
                            subscription.getChatId(),
                            subscription.getLeagueCode(),
                            match.getHomeTeam(),
                            match.getAwayTeam(),
                            match.getKickoffUtc(),
                            LEAGUE_STARTED
                    );

                    if (!historyService.wasNotificationSent(startedNotification)) {
                        sendLeagueStartedNotification(
                                bot,
                                subscription.getChatId(),
                                subscription.getLeagueCode(),
                                match
                        );

                        historyService.saveSentNotification(startedNotification);
                    }
                }
            }
        }
    }

    private void processFavoriteTeams(AbsSender bot,
                                      FavoriteTeamService favoriteTeamService,
                                      NotificationHistoryService historyService,
                                      ScheduleService scheduleService,
                                      ZonedDateTime now) {

        List<FavoriteTeam> favoriteTeams = favoriteTeamService.getAllFavoriteTeams();

        for (FavoriteTeam favoriteTeam : favoriteTeams) {
            List<ScheduleMatch> matches = scheduleService.getTeamSchedule(
                    favoriteTeam.getLeagueCode(),
                    favoriteTeam.getTeamName()
            );

            for (ScheduleMatch match : matches) {
                ZonedDateTime kickoffDateTime = scheduleService.parseKickoff(match.getKickoffUtc());

                if (kickoffDateTime == null) {
                    continue;
                }

                long minutesBeforeMatch = Duration.between(now, kickoffDateTime).toMinutes();

                if (minutesBeforeMatch > 0 && minutesBeforeMatch <= 60) {
                    SentNotification beforeNotification = new SentNotification(
                            favoriteTeam.getChatId(),
                            favoriteTeam.getLeagueCode(),
                            match.getHomeTeam(),
                            match.getAwayTeam(),
                            match.getKickoffUtc(),
                            FAVORITE_TEAM_BEFORE_MATCH
                    );

                    if (!historyService.wasNotificationSent(beforeNotification)) {
                        sendFavoriteTeamNotification(
                                bot,
                                favoriteTeam.getChatId(),
                                favoriteTeam.getTeamName(),
                                match,
                                minutesBeforeMatch
                        );

                        historyService.saveSentNotification(beforeNotification);
                    }
                }

                if (minutesBeforeMatch <= 0 && minutesBeforeMatch >= -1) {
                    SentNotification startedNotification = new SentNotification(
                            favoriteTeam.getChatId(),
                            favoriteTeam.getLeagueCode(),
                            match.getHomeTeam(),
                            match.getAwayTeam(),
                            match.getKickoffUtc(),
                            FAVORITE_TEAM_STARTED
                    );

                    if (!historyService.wasNotificationSent(startedNotification)) {
                        sendFavoriteTeamStartedNotification(
                                bot,
                                favoriteTeam.getChatId(),
                                favoriteTeam.getTeamName(),
                                match
                        );

                        historyService.saveSentNotification(startedNotification);
                    }
                }
            }
        }
    }

    private void sendLeagueNotification(AbsSender bot,
                                        long chatId,
                                        String leagueCode,
                                        ScheduleMatch match,
                                        long minutes) {
        try {
            String text = "🔔 Скоро начнётся матч " + leagueCode + "!\n"
                    + match.getHomeTeam() + " vs " + match.getAwayTeam()
                    + "\n📅 " + match.getKickoff()
                    + "\n⏳ Начало через " + minutes + " минут.";

            bot.execute(new SendMessage(String.valueOf(chatId), text));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendLeagueStartedNotification(AbsSender bot,
                                               long chatId,
                                               String leagueCode,
                                               ScheduleMatch match) {
        try {
            String text = "🚨 Матч лиги " + leagueCode + " начался!\n"
                    + match.getHomeTeam() + " vs " + match.getAwayTeam()
                    + "\n📅 " + match.getKickoff();

            bot.execute(new SendMessage(String.valueOf(chatId), text));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendFavoriteTeamNotification(AbsSender bot,
                                              long chatId,
                                              String favoriteTeamName,
                                              ScheduleMatch match,
                                              long minutes) {
        try {
            String text = "⭐ Скоро матч любимой команды!\n"
                    + "Команда: " + favoriteTeamName + "\n"
                    + match.getHomeTeam() + " vs " + match.getAwayTeam()
                    + "\n📅 " + match.getKickoff()
                    + "\n⏳ Начало через " + minutes + " минут.";

            bot.execute(new SendMessage(String.valueOf(chatId), text));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void sendFavoriteTeamStartedNotification(AbsSender bot,
                                                     long chatId,
                                                     String favoriteTeamName,
                                                     ScheduleMatch match) {
        try {
            String text = "🚨 Матч любимой команды начался!\n"
                    + "Команда: " + favoriteTeamName + "\n"
                    + match.getHomeTeam() + " vs " + match.getAwayTeam()
                    + "\n📅 " + match.getKickoff();

            bot.execute(new SendMessage(String.valueOf(chatId), text));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}