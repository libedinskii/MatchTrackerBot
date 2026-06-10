package ru.matchtracker.bot;

import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.KeyboardRow;
import ru.matchtracker.config.BotConfig;
import ru.matchtracker.model.FavoriteTeam;
import ru.matchtracker.model.PlayerStat;
import ru.matchtracker.model.ScheduleMatch;
import ru.matchtracker.model.Subscription;
import ru.matchtracker.model.TableEntry;
import ru.matchtracker.service.FavoriteTeamService;
import ru.matchtracker.service.ScheduleService;
import ru.matchtracker.service.StatisticsService;
import ru.matchtracker.service.SubscriptionService;
import ru.matchtracker.service.TableService;
import ru.matchtracker.util.TeamNameNormalizer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MatchTrackerBot extends TelegramLongPollingBot {

    private static final int CURRENT_SEASON = 2025;
    private static final int MAX_MESSAGE_LENGTH = 4000;

    private final BotConfig botConfig = new BotConfig();

    private final Map<Long, String> compareLeagueByChat = new HashMap<>();
    private final Map<Long, String> compareFirstTeamByChat = new HashMap<>();

    private Integer currentCallbackMessageId;

    @Override
    public String getBotUsername() {
        return botConfig.getBotUsername();
    }

    @Override
    public String getBotToken() {
        return botConfig.getBotToken();
    }

    @Override
    public void onUpdateReceived(Update update) {
        try {
            if (update.hasCallbackQuery()) {
                handleCallback(update);
                return;
            }

            if (update.hasMessage() && update.getMessage().hasText()) {
                handleTextMessage(update);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void handleTextMessage(Update update) throws Exception {
        String text = update.getMessage().getText();
        long chatId = update.getMessage().getChatId();

        if (text.equals("/start") || text.equals("🏠 Главное меню")) {
            sendMainMenu(chatId);
        } else if (text.equals("⚽ Матчи") || text.equals("/matches") || text.equals("/leagues")) {
            showMatchesMenu(chatId);
        } else if (text.equals("🏆 Таблицы") || text.equals("/table")) {
            showTablesMenu(chatId);
        } else if (text.equals("🔔 Подписки")) {
            showSubscriptionsMenu(chatId);
        } else if (text.equals("📊 Статистика")) {
            showStatisticsMenu(chatId);
        } else if (text.equals("⚖️ Сравнение команд")) {
            showCompareTeamsMenu(chatId);
        } else if (text.equals("⭐ Любимая команда")) {
            showFavoriteTeamMenu(chatId);
        } else if (text.equals("/subscribe")) {
            sendLeagueSelectionMenu(chatId, "Выберите лигу для подписки:", "subscribe_");
        } else if (text.equals("/unsubscribe")) {
            sendLeagueSelectionMenu(chatId, "Выберите лигу, от которой хотите отписаться:", "unsubscribe_");
        } else if (text.equals("/mysubscriptions")) {
            showMySubscriptions(chatId);
        } else if (text.equals("ℹ️ Помощь")) {
            showHelp(chatId);
        }
    }

    private void handleCallback(Update update) throws Exception {
        String data = update.getCallbackQuery().getData();
        long chatId = update.getCallbackQuery().getMessage().getChatId();
        currentCallbackMessageId = update.getCallbackQuery().getMessage().getMessageId();

        if (data.equals("back_matches")) {
            showMatchesMenu(chatId);
            return;
        }

        if (data.equals("back_tables")) {
            showTablesMenu(chatId);
            return;
        }

        if (data.equals("back_subscriptions")) {
            showSubscriptionsMenu(chatId);
            return;
        }

        if (data.equals("back_compare")) {
            showCompareTeamsMenu(chatId);
            return;
        }

        if (data.equals("back_favorite")) {
            showFavoriteTeamMenu(chatId);
            return;
        }

        if (data.startsWith("league_")) {
            handleLeagueCallback(chatId, data);
        } else if (data.startsWith("table_full_") || data.startsWith("table_")) {
            handleTableCallback(chatId, data);
        } else if (data.startsWith("subscribe_")
                || data.startsWith("unsubscribe_")
                || data.equals("menu_subscribe")
                || data.equals("menu_unsubscribe")
                || data.equals("menu_mysubscriptions")) {
            handleSubscriptionCallback(chatId, data);
        } else if (data.startsWith("stats_")) {
            handleStatisticsCallback(chatId, data);
        } else if (data.startsWith("compare_")) {
            handleCompareTeamsCallback(chatId, data);
        } else if (data.startsWith("favorite_") || data.equals("favorite_card")) {
            handleFavoriteTeamCallback(chatId, data);
        }
    }

    private void handleLeagueCallback(long chatId, String data) throws Exception {
        String leagueCode = data.replace("league_", "");

        ScheduleService scheduleService = new ScheduleService();
        List<ScheduleMatch> scheduleMatches = scheduleService.getLeagueSchedule(leagueCode);

        if (scheduleMatches.isEmpty()) {
            execute(SendMessage.builder()
                    .chatId(String.valueOf(chatId))
                    .text("Для лиги " + getLeagueName(leagueCode) + " расписание пока не добавлено.")
                    .replyMarkup(buildSingleBackKeyboard("back_matches"))
                    .build());
            return;
        }

        StringBuilder message = new StringBuilder();
        message.append("⚽ Расписание ")
                .append(getLeagueName(leagueCode))
                .append(":\n\n");

        String currentHeader = "";
        int limit = Math.min(scheduleMatches.size(), 10);

        for (int i = 0; i < limit; i++) {
            ScheduleMatch match = scheduleMatches.get(i);

            String header = buildCompetitionHeader(leagueCode, match);

            if (!header.equals(currentHeader)) {
                currentHeader = header;
                message.append(header).append("\n");
            }

            message.append(match.getHomeTeam())
                    .append(" vs ")
                    .append(match.getAwayTeam())
                    .append("\n📅 ")
                    .append(match.getKickoff())
                    .append("\n\n");
        }

        if (scheduleMatches.size() > 10) {
            message.append("Показаны ближайшие 10 матчей.");
        }

        execute(SendMessage.builder()
                .chatId(String.valueOf(chatId))
                .text(message.toString())
                .replyMarkup(buildSingleBackKeyboard("back_matches"))
                .build());
    }

    private void handleTableCallback(long chatId, String data) throws Exception {
        boolean fullTable = data.startsWith("table_full_");
        String leagueCode = fullTable
                ? data.substring("table_full_".length())
                : data.substring("table_".length());

        TableService tableService = new TableService();
        List<TableEntry> table = tableService.getLeagueTable(leagueCode);

        if (table.isEmpty()) {
            execute(SendMessage.builder()
                    .chatId(String.valueOf(chatId))
                    .text("Для лиги " + getLeagueName(leagueCode) + " таблица пока не добавлена.")
                    .replyMarkup(buildSingleBackKeyboard("back_tables"))
                    .build());
            return;
        }

        String tableText = buildLeagueTableMessage(leagueCode, table, fullTable);

        SendMessage sendMessage = new SendMessage();
        sendMessage.setChatId(String.valueOf(chatId));
        sendMessage.setText(tableText);
        sendMessage.setParseMode("HTML");

        List<List<InlineKeyboardButton>> rows;
        if (!fullTable) {
            rows = new ArrayList<>();
            rows.add(List.of(
                    InlineKeyboardButton.builder()
                            .text("📋 Показать полностью")
                            .callbackData("table_full_" + leagueCode)
                            .build()
            ));
        } else {
            rows = new ArrayList<>();
        }

        rows.add(List.of(
                InlineKeyboardButton.builder()
                        .text("⬅️ Назад")
                        .callbackData("back_tables")
                        .build()
        ));

        InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
        keyboard.setKeyboard(rows);
        sendMessage.setReplyMarkup(keyboard);

        execute(sendMessage);
    }

    private void handleSubscriptionCallback(long chatId, String data) throws Exception {
        SubscriptionService subscriptionService = new SubscriptionService();

        if (data.startsWith("subscribe_")) {
            String leagueCode = data.replace("subscribe_", "");

            subscriptionService.addSubscription(
                    new Subscription(chatId, leagueCode, 60)
            );

            execute(SendMessage.builder()
                    .chatId(String.valueOf(chatId))
                    .text("✅ Подписка оформлена. Уведомление придет за 60 минут до матча.")
                    .replyMarkup(buildSingleBackKeyboard("back_subscriptions"))
                    .build());
            return;
        }

        if (data.startsWith("unsubscribe_")) {
            String leagueCode = data.replace("unsubscribe_", "");
            boolean removed = subscriptionService.removeSubscription(chatId, leagueCode);

            execute(SendMessage.builder()
                    .chatId(String.valueOf(chatId))
                    .text(removed ? "✅ Подписка удалена." : "ℹ️ Подписка не найдена.")
                    .replyMarkup(buildSingleBackKeyboard("back_subscriptions"))
                    .build());
            return;
        }

        if (data.equals("menu_subscribe")) {
            sendLeagueSelectionMenuWithBack(chatId, "Выберите лигу для подписки:", "subscribe_", "back_subscriptions");
            return;
        }

        if (data.equals("menu_unsubscribe")) {
            sendLeagueSelectionMenuWithBack(chatId, "Выберите лигу, от которой хотите отписаться:", "unsubscribe_", "back_subscriptions");
            return;
        }

        if (data.equals("menu_mysubscriptions")) {
            showMySubscriptions(chatId);
        }
    }

    private void handleStatisticsCallback(long chatId, String data) throws Exception {
        if (data.equals("stats_menu_scorers")) {
            returnToStatsLeagueMenu(chatId, "scorers", getCurrentCallbackMessageId());
            return;
        }

        if (data.equals("stats_menu_assists")) {
            returnToStatsLeagueMenu(chatId, "assists", getCurrentCallbackMessageId());
            return;
        }

        if (data.equals("stats_menu_rating")) {
            returnToStatsLeagueMenu(chatId, "rating", getCurrentCallbackMessageId());
            return;
        }

        if (data.equals("stats_menu_goalpluspass")) {
            returnToStatsLeagueMenu(chatId, "goalpluspass", getCurrentCallbackMessageId());
            return;
        }

        if (data.equals("stats_menu_playeroftheleague")) {
            returnToStatsLeagueMenu(chatId, "playeroftheleague", getCurrentCallbackMessageId());
            return;
        }

        if (data.equals("stats_back_menu")) {
            editMessage(chatId, getCurrentCallbackMessageId(), "📊 Выберите тип статистики:", buildStatisticsKeyboard());
            return;
        }

        if (data.equals("stats_back_scorers")) {
            returnToStatsLeagueMenu(chatId, "scorers", getCurrentCallbackMessageId());
            return;
        }

        if (data.equals("stats_back_assists")) {
            returnToStatsLeagueMenu(chatId, "assists", getCurrentCallbackMessageId());
            return;
        }

        if (data.equals("stats_back_rating")) {
            returnToStatsLeagueMenu(chatId, "rating", getCurrentCallbackMessageId());
            return;
        }

        if (data.equals("stats_back_goalpluspass")) {
            returnToStatsLeagueMenu(chatId, "goalpluspass", getCurrentCallbackMessageId());
            return;
        }

        if (data.equals("stats_back_playeroftheleague")) {
            returnToStatsLeagueMenu(chatId, "playeroftheleague", getCurrentCallbackMessageId());
            return;
        }

        StatisticsService statisticsService = new StatisticsService();

        if (data.startsWith("stats_scorers_")) {
            String leagueCode = data.replace("stats_scorers_", "");
            List<PlayerStat> scorers = statisticsService.getTopScorers(leagueCode, CURRENT_SEASON);

            if (scorers.isEmpty()) {
                editMessage(chatId,
                        getCurrentCallbackMessageId(),
                        "Статистика бомбардиров для лиги " + getLeagueName(leagueCode) + " пока недоступна.",
                        buildStatsResultKeyboard("scorers"));
                return;
            }

            StringBuilder message = new StringBuilder("⚽ Топ бомбардиров " + getLeagueName(leagueCode) + ":\n\n");

            int index = 1;
            for (PlayerStat player : scorers) {
                message.append(index++)
                        .append(") ")
                        .append(player.getPlayerName())
                        .append(" — ")
                        .append(player.getTeamName())
                        .append("\nГолы: ")
                        .append(player.getGoals())
                        .append("\n\n");

                if (index > 10) {
                    break;
                }
            }

            editMessage(chatId, getCurrentCallbackMessageId(), message.toString(), buildStatsResultKeyboard("scorers"));
            return;
        }

        if (data.startsWith("stats_assists_")) {
            String leagueCode = data.replace("stats_assists_", "");
            List<PlayerStat> assistants = statisticsService.getTopAssists(leagueCode, CURRENT_SEASON);

            if (assistants.isEmpty()) {
                editMessage(chatId,
                        getCurrentCallbackMessageId(),
                        "Статистика ассистентов для лиги " + getLeagueName(leagueCode) + " пока недоступна.",
                        buildStatsResultKeyboard("assists"));
                return;
            }

            StringBuilder message = new StringBuilder("🎯 Топ ассистентов " + getLeagueName(leagueCode) + ":\n\n");

            int index = 1;
            for (PlayerStat player : assistants) {
                message.append(index++)
                        .append(") ")
                        .append(player.getPlayerName())
                        .append(" — ")
                        .append(player.getTeamName())
                        .append("\nАссисты: ")
                        .append(player.getAssists())
                        .append("\n\n");

                if (index > 10) {
                    break;
                }
            }

            editMessage(chatId, getCurrentCallbackMessageId(), message.toString(), buildStatsResultKeyboard("assists"));
            return;
        }

        if (data.startsWith("stats_rating_")) {
            String leagueCode = data.replace("stats_rating_", "");
            List<PlayerStat> ratedPlayers = statisticsService.getTopRatedPlayers(leagueCode, CURRENT_SEASON);

            if (ratedPlayers.isEmpty()) {
                editMessage(chatId,
                        getCurrentCallbackMessageId(),
                        "Рейтинг игроков для лиги " + getLeagueName(leagueCode) + " пока недоступен.",
                        buildStatsResultKeyboard("rating"));
                return;
            }

            StringBuilder message = new StringBuilder("⭐ Рейтинг игроков " + getLeagueName(leagueCode) + ":\n\n");

            int index = 1;
            for (PlayerStat player : ratedPlayers) {
                message.append(index++)
                        .append(") ")
                        .append(player.getPlayerName())
                        .append(" — ")
                        .append(player.getTeamName())
                        .append("\nГолы: ")
                        .append(player.getGoals())
                        .append("\nАссисты: ")
                        .append(player.getAssists())
                        .append("\nImpact Score: ")
                        .append(String.format("%.2f", player.getImpactScore()))
                        .append("\n\n");

                if (index > 10) {
                    break;
                }
            }

            editMessage(chatId, getCurrentCallbackMessageId(), message.toString(), buildStatsResultKeyboard("rating"));
            return;
        }

        if (data.startsWith("stats_goalpluspass_")) {
            String leagueCode = data.replace("stats_goalpluspass_", "");
            List<PlayerStat> players = statisticsService.getTopGoalPlusPass(leagueCode, CURRENT_SEASON);

            if (players.isEmpty()) {
                editMessage(chatId,
                        getCurrentCallbackMessageId(),
                        "Статистика гол + пас для лиги " + getLeagueName(leagueCode) + " пока недоступна.",
                        buildStatsResultKeyboard("goalpluspass"));
                return;
            }

            StringBuilder message = new StringBuilder("🔥 Топ 5 по показателю гол + пас " + getLeagueName(leagueCode) + ":\n\n");

            int index = 1;
            for (PlayerStat player : players) {
                int goalPlusPass = player.getGoals() + player.getAssists();

                message.append(index++)
                        .append(") ")
                        .append(player.getPlayerName())
                        .append(" — ")
                        .append(player.getTeamName())
                        .append("\nГолы: ")
                        .append(player.getGoals())
                        .append("\nАссисты: ")
                        .append(player.getAssists())
                        .append("\nГол + пас: ")
                        .append(goalPlusPass)
                        .append("\n\n");

                if (index > 5) {
                    break;
                }
            }

            editMessage(chatId, getCurrentCallbackMessageId(), message.toString(), buildStatsResultKeyboard("goalpluspass"));
            return;
        }

        if (data.startsWith("stats_playeroftheleague_")) {
            String leagueCode = data.replace("stats_playeroftheleague_", "");
            List<PlayerStat> ratedPlayers = statisticsService.getTopRatedPlayers(leagueCode, CURRENT_SEASON);

            if (ratedPlayers.isEmpty()) {
                editMessage(chatId,
                        getCurrentCallbackMessageId(),
                        "Игрок лиги для " + getLeagueName(leagueCode) + " пока недоступен.",
                        buildStatsResultKeyboard("playeroftheleague"));
                return;
            }

            PlayerStat bestPlayer = ratedPlayers.get(0);

            String message = "🏅 Игрок лиги " + getLeagueName(leagueCode) + ":\n\n"
                    + bestPlayer.getPlayerName() + " — " + bestPlayer.getTeamName()
                    + "\nГолы: " + bestPlayer.getGoals()
                    + "\nАссисты: " + bestPlayer.getAssists()
                    + "\nImpact Score: " + String.format("%.2f", bestPlayer.getImpactScore());

            editMessage(chatId, getCurrentCallbackMessageId(), message, buildStatsResultKeyboard("playeroftheleague"));
        }
    }

    private void handleCompareTeamsCallback(long chatId, String data) throws Exception {
        TableService tableService = new TableService();

        if (data.equals("compare_menu")) {
            sendLeagueSelectionMenuWithBack(chatId, "Выберите лигу для сравнения команд:", "compare_league_", "back_compare");
            return;
        }

        if (data.startsWith("compare_league_")) {
            String leagueCode = data.replace("compare_league_", "");
            compareLeagueByChat.put(chatId, leagueCode);
            compareFirstTeamByChat.remove(chatId);

            List<String> teams = tableService.getLeagueTeams(leagueCode);
            if (teams.isEmpty()) {
                sendText(chatId, "Список команд для " + getLeagueName(leagueCode) + " пока недоступен.");
                return;
            }

            sendTeamSelection(chatId, teams, "Выберите первую команду:", "compare_team1_", "back_compare");
            return;
        }

        if (data.startsWith("compare_team1_")) {
            String leagueCode = compareLeagueByChat.get(chatId);
            if (leagueCode == null) {
                sendText(chatId, "Сначала выберите лигу для сравнения.");
                return;
            }

            String firstTeam = data.replace("compare_team1_", "");
            compareFirstTeamByChat.put(chatId, firstTeam);

            List<String> teams = tableService.getLeagueTeams(leagueCode);
            if (teams.isEmpty()) {
                sendText(chatId, "Список команд недоступен.");
                return;
            }

            List<String> secondTeams = new ArrayList<>();
            for (String team : teams) {
                if (!TeamNameNormalizer.sameTeam(team, firstTeam)) {
                    secondTeams.add(team);
                }
            }

            sendTeamSelection(chatId, secondTeams, "Выберите вторую команду:", "compare_team2_", "back_compare");
            return;
        }

        if (data.startsWith("compare_team2_")) {
            String leagueCode = compareLeagueByChat.get(chatId);
            String firstTeam = compareFirstTeamByChat.get(chatId);

            if (leagueCode == null || firstTeam == null) {
                sendText(chatId, "Сначала выберите лигу и первую команду.");
                return;
            }

            String secondTeam = data.replace("compare_team2_", "");

            TableEntry firstEntry = tableService.getTeamEntry(leagueCode, firstTeam);
            TableEntry secondEntry = tableService.getTeamEntry(leagueCode, secondTeam);

            if (firstEntry == null || secondEntry == null) {
                sendText(chatId, "Не удалось получить данные для сравнения команд.");
                return;
            }

            StringBuilder message = new StringBuilder();
            message.append("⚖️ Сравнение команд\n\n");
            message.append("🏆 ").append(getLeagueName(leagueCode)).append("\n\n");

            message.append("1️⃣ ").append(firstEntry.getTeamName()).append("\n")
                    .append("Место: ").append(firstEntry.getPosition()).append("\n")
                    .append("Очки: ").append(firstEntry.getPoints()).append("\n")
                    .append("Игры: ").append(firstEntry.getPlayed()).append("\n")
                    .append("Победы: ").append(firstEntry.getWins()).append("\n")
                    .append("Ничьи: ").append(firstEntry.getDraws()).append("\n")
                    .append("Поражения: ").append(firstEntry.getLosses()).append("\n")
                    .append("Мячи: ").append(firstEntry.getGoalsFor()).append(":").append(firstEntry.getGoalsAgainst()).append("\n")
                    .append("Разница: ").append(firstEntry.getGoalDifference() >= 0 ? "+" : "").append(firstEntry.getGoalDifference()).append("\n\n");

            message.append("2️⃣ ").append(secondEntry.getTeamName()).append("\n")
                    .append("Место: ").append(secondEntry.getPosition()).append("\n")
                    .append("Очки: ").append(secondEntry.getPoints()).append("\n")
                    .append("Игры: ").append(secondEntry.getPlayed()).append("\n")
                    .append("Победы: ").append(secondEntry.getWins()).append("\n")
                    .append("Ничьи: ").append(secondEntry.getDraws()).append("\n")
                    .append("Поражения: ").append(secondEntry.getLosses()).append("\n")
                    .append("Мячи: ").append(secondEntry.getGoalsFor()).append(":").append(secondEntry.getGoalsAgainst()).append("\n")
                    .append("Разница: ").append(secondEntry.getGoalDifference() >= 0 ? "+" : "").append(secondEntry.getGoalDifference());

            compareLeagueByChat.remove(chatId);
            compareFirstTeamByChat.remove(chatId);

            sendText(chatId, message.toString());
        }
    }

    private void sendTeamSelection(long chatId,
                                   List<String> teams,
                                   String text,
                                   String callbackPrefix,
                                   String backCallback) throws Exception {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        for (String team : teams) {
            rows.add(List.of(
                    InlineKeyboardButton.builder()
                            .text(team)
                            .callbackData(callbackPrefix + team)
                            .build()
            ));
        }

        rows.add(List.of(
                InlineKeyboardButton.builder()
                        .text("⬅️ Назад")
                        .callbackData(backCallback)
                        .build()
        ));

        InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
        keyboard.setKeyboard(rows);

        execute(SendMessage.builder()
                .chatId(String.valueOf(chatId))
                .text(text)
                .replyMarkup(keyboard)
                .build());
    }

    private void handleFavoriteTeamCallback(long chatId, String data) throws Exception {
        FavoriteTeamService favoriteTeamService = new FavoriteTeamService();

        if (data.equals("favorite_select")) {
            sendLeagueSelectionMenuWithBack(chatId, "Выберите лигу вашей любимой команды:", "favorite_league_", "back_favorite");
            return;
        }

        if (data.startsWith("favorite_league_")) {
            String leagueCode = data.replace("favorite_league_", "");

            TableService tableService = new TableService();
            List<String> teams = tableService.getLeagueTeams(leagueCode);

            if (teams.isEmpty()) {
                sendText(chatId, "Для лиги " + getLeagueName(leagueCode) + " список команд пока недоступен.");
                return;
            }

            List<List<InlineKeyboardButton>> rows = new ArrayList<>();
            for (String team : teams) {
                rows.add(List.of(InlineKeyboardButton.builder()
                        .text(team)
                        .callbackData("favorite_team_" + leagueCode + "|" + team)
                        .build()));
            }

            rows.add(List.of(
                    InlineKeyboardButton.builder()
                            .text("⬅️ Назад")
                            .callbackData("back_favorite")
                            .build()
            ));

            InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
            keyboard.setKeyboard(rows);

            execute(SendMessage.builder()
                    .chatId(String.valueOf(chatId))
                    .text("Выберите любимую команду:")
                    .replyMarkup(keyboard)
                    .build());
            return;
        }

        if (data.startsWith("favorite_team_")) {
            String payload = data.replace("favorite_team_", "");
            String[] parts = payload.split("\\|", 2);

            String leagueCode = parts[0];
            String teamName = parts[1];

            favoriteTeamService.saveFavoriteTeam(
                    new FavoriteTeam(chatId, leagueCode, teamName)
            );

            sendText(chatId, "⭐ Любимая команда сохранена: " + teamName);
            return;
        }

        if (data.equals("favorite_show")) {
            FavoriteTeam favoriteTeam = favoriteTeamService.getFavoriteTeam(chatId);

            if (favoriteTeam == null) {
                sendText(chatId, "У вас пока не выбрана любимая команда.");
            } else {
                sendText(chatId,
                        "⭐ Ваша любимая команда:\n"
                                + favoriteTeam.getTeamName()
                                + "\nЛига: "
                                + getLeagueName(favoriteTeam.getLeagueCode()));
            }
            return;
        }

        if (data.equals("favorite_remove")) {
            boolean removed = favoriteTeamService.removeFavoriteTeam(chatId);

            sendText(chatId, removed
                    ? "✅ Любимая команда удалена."
                    : "ℹ️ У вас не выбрана любимая команда.");
            return;
        }

        if (data.equals("favorite_matches")) {
            showFavoriteTeamMatches(chatId);
            return;
        }

        if (data.equals("favorite_card")) {
            showFavoriteTeamCard(chatId);
        }
    }

    private void showFavoriteTeamMatches(long chatId) throws Exception {
        FavoriteTeamService favoriteTeamService = new FavoriteTeamService();
        FavoriteTeam favoriteTeam = favoriteTeamService.getFavoriteTeam(chatId);

        if (favoriteTeam == null) {
            sendText(chatId, "У вас пока не выбрана любимая команда.");
            return;
        }

        ScheduleService scheduleService = new ScheduleService();
        List<ScheduleMatch> scheduleMatches = scheduleService.getTeamSchedule(
                favoriteTeam.getLeagueCode(),
                favoriteTeam.getTeamName()
        );

        if (scheduleMatches.isEmpty()) {
            sendText(chatId, "Для команды " + favoriteTeam.getTeamName() + " ближайшие матчи не найдены.");
            return;
        }

        StringBuilder message = new StringBuilder();
        message.append("📅 Ближайшие матчи команды ")
                .append(favoriteTeam.getTeamName())
                .append(":\n\n");

        int index = 1;
        for (ScheduleMatch match : scheduleMatches) {
            message.append(index++)
                    .append(") ")
                    .append(match.getHomeTeam())
                    .append(" vs ")
                    .append(match.getAwayTeam())
                    .append("\n📅 ")
                    .append(match.getKickoff())
                    .append("\n\n");

            if (index > 5) {
                break;
            }
        }

        sendText(chatId, message.toString());
    }

    private void showFavoriteTeamCard(long chatId) throws Exception {
        FavoriteTeamService favoriteTeamService = new FavoriteTeamService();
        FavoriteTeam favoriteTeam = favoriteTeamService.getFavoriteTeam(chatId);

        if (favoriteTeam == null) {
            sendText(chatId, "У вас пока не выбрана любимая команда.");
            return;
        }

        TableService tableService = new TableService();
        ScheduleService scheduleService = new ScheduleService();

        TableEntry teamEntry = tableService.getTeamEntry(
                favoriteTeam.getLeagueCode(),
                favoriteTeam.getTeamName()
        );

        List<ScheduleMatch> scheduleMatches = scheduleService.getTeamSchedule(
                favoriteTeam.getLeagueCode(),
                favoriteTeam.getTeamName()
        );

        StringBuilder message = new StringBuilder();
        message.append("⭐ Любимая команда: ")
                .append(favoriteTeam.getTeamName())
                .append("\n");
        message.append("🏆 Лига: ")
                .append(getLeagueName(favoriteTeam.getLeagueCode()))
                .append("\n");

        if (teamEntry != null) {
            message.append("📍 Место: ")
                    .append(teamEntry.getPosition())
                    .append("\n");
            message.append("🎯 Очки: ")
                    .append(teamEntry.getPoints())
                    .append("\n");
            message.append("⚽ Мячи: ")
                    .append(teamEntry.getGoalsFor())
                    .append(":")
                    .append(teamEntry.getGoalsAgainst())
                    .append("\n");
            message.append("📈 Разница: ")
                    .append(teamEntry.getGoalDifference() >= 0 ? "+" : "")
                    .append(teamEntry.getGoalDifference())
                    .append("\n");
        } else {
            message.append("📍 Данные по месту в таблице пока недоступны.\n");
        }

        if (!scheduleMatches.isEmpty()) {
            ScheduleMatch nextMatch = scheduleMatches.get(0);

            message.append("\n📅 Ближайший матч:\n")
                    .append(nextMatch.getHomeTeam())
                    .append(" vs ")
                    .append(nextMatch.getAwayTeam())
                    .append("\n")
                    .append(nextMatch.getKickoff());
        } else {
            message.append("\n📅 Ближайшие матчи не найдены.");
        }

        sendText(chatId, message.toString());
    }

    private void sendMainMenu(long chatId) throws Exception {
        ReplyKeyboardMarkup keyboardMarkup = new ReplyKeyboardMarkup();
        keyboardMarkup.setResizeKeyboard(true);
        keyboardMarkup.setOneTimeKeyboard(false);

        List<KeyboardRow> keyboard = new ArrayList<>();

        KeyboardRow row1 = new KeyboardRow();
        row1.add(new KeyboardButton("⚽ Матчи"));
        row1.add(new KeyboardButton("🏆 Таблицы"));

        KeyboardRow row2 = new KeyboardRow();
        row2.add(new KeyboardButton("🔔 Подписки"));
        row2.add(new KeyboardButton("📊 Статистика"));

        KeyboardRow row3 = new KeyboardRow();
        row3.add(new KeyboardButton("⚖️ Сравнение команд"));
        row3.add(new KeyboardButton("⭐ Любимая команда"));

        KeyboardRow row4 = new KeyboardRow();
        row4.add(new KeyboardButton("ℹ️ Помощь"));
        row4.add(new KeyboardButton("🏠 Главное меню"));

        keyboard.add(row1);
        keyboard.add(row2);
        keyboard.add(row3);
        keyboard.add(row4);

        keyboardMarkup.setKeyboard(keyboard);

        execute(SendMessage.builder()
                .chatId(String.valueOf(chatId))
                .text("""
                        Добро пожаловать в Match Tracker Bot ⚽

                        Для начала работы ничего вводить не нужно — просто выбирайте нужный раздел кнопками ниже.

                        Доступные возможности:
                        • ⚽ Матчи — просмотр расписания
                        • 🏆 Таблицы — турнирные таблицы
                        • 📊 Статистика — бомбардиры, ассисты, рейтинг, гол + пас и игрок лиги
                        • ⚖️ Сравнение команд — сравнение клубов по таблице
                        • 🔔 Подписки — уведомления по лигам
                        • ⭐ Любимая команда — персональная карточка команды

                        Нажмите нужную кнопку в меню ниже.
                        """)
                .replyMarkup(keyboardMarkup)
                .build());
    }

    private void showMatchesMenu(long chatId) throws Exception {
        execute(SendMessage.builder()
                .chatId(String.valueOf(chatId))
                .text("⚽ Выберите турнир для просмотра расписания:")
                .replyMarkup(buildLeagueKeyboard("league_"))
                .build());
    }

    private void showTablesMenu(long chatId) throws Exception {
        execute(SendMessage.builder()
                .chatId(String.valueOf(chatId))
                .text("🏆 Выберите турнир для просмотра таблицы:")
                .replyMarkup(buildLeagueKeyboard("table_"))
                .build());
    }

    private void showSubscriptionsMenu(long chatId) throws Exception {
        execute(SendMessage.builder()
                .chatId(String.valueOf(chatId))
                .text("🔔 Управление подписками:")
                .replyMarkup(buildSubscriptionsKeyboard())
                .build());
    }

    private void showStatisticsMenu(long chatId) throws Exception {
        execute(SendMessage.builder()
                .chatId(String.valueOf(chatId))
                .text("📊 Выберите тип статистики:")
                .replyMarkup(buildStatisticsKeyboard())
                .build());
    }

    private void showCompareTeamsMenu(long chatId) throws Exception {
        execute(SendMessage.builder()
                .chatId(String.valueOf(chatId))
                .text("⚖️ Выберите лигу для сравнения команд:")
                .replyMarkup(buildLeagueKeyboard("compare_league_"))
                .build());
    }

    private void showFavoriteTeamMenu(long chatId) throws Exception {
        execute(SendMessage.builder()
                .chatId(String.valueOf(chatId))
                .text("⭐ Управление любимой командой:")
                .replyMarkup(buildFavoriteTeamKeyboard())
                .build());
    }

    private void showMySubscriptions(long chatId) throws Exception {
        SubscriptionService subscriptionService = new SubscriptionService();
        List<Subscription> subscriptions = subscriptionService.getSubscriptionsByChatId(chatId);

        if (subscriptions.isEmpty()) {
            sendText(chatId, "У вас пока нет активных подписок.");
            return;
        }

        StringBuilder message = new StringBuilder("📌 Ваши подписки:\n\n");

        int index = 1;
        for (Subscription subscription : subscriptions) {
            message.append(index++)
                    .append(") ")
                    .append(getLeagueName(subscription.getLeagueCode()))
                    .append(" — уведомление за ")
                    .append(subscription.getNotifyBeforeMinutes())
                    .append(" минут\n");
        }

        sendText(chatId, message.toString());
    }

    private void showHelp(long chatId) throws Exception {
        sendText(chatId, """
                Match Tracker Bot — информационно-аналитический Telegram-бот для отслеживания футбольных событий.

                Разделы:
                ⚽ Матчи — расписание по лигам и турнирам
                🏆 Таблицы — турнирные таблицы
                🔔 Подписки — управление уведомлениями
                📊 Статистика — бомбардиры, ассистенты, рейтинг игроков, гол + пас и игрок лиги
                ⚖️ Сравнение команд — сравнение клубов по таблице
                ⭐ Любимая команда — карточка, матчи и персональные уведомления

                Для возврата используйте кнопку «🏠 Главное меню».
                """);
    }

    private void editMessage(long chatId, Integer messageId, String text, InlineKeyboardMarkup keyboard) throws Exception {
        EditMessageText editMessage = new EditMessageText();
        editMessage.setChatId(String.valueOf(chatId));
        editMessage.setMessageId(messageId);
        editMessage.setText(text);

        if (keyboard != null) {
            editMessage.setReplyMarkup(keyboard);
        }

        execute(editMessage);
    }

    private InlineKeyboardMarkup buildStatsLeagueKeyboard(String statType) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("🇩🇪 Bundesliga")
                .callbackData("stats_" + statType + "_de1")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("🇬🇧 Premier League")
                .callbackData("stats_" + statType + "_en1")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("🇪🇸 La Liga")
                .callbackData("stats_" + statType + "_es1")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("🇮🇹 Serie A")
                .callbackData("stats_" + statType + "_it1")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("🇫🇷 Ligue 1")
                .callbackData("stats_" + statType + "_fr1")
                .build()));

        rows.add(List.of(
                InlineKeyboardButton.builder()
                        .text("⬅️ Назад")
                        .callbackData("stats_back_menu")
                        .build()
        ));

        InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
        keyboard.setKeyboard(rows);
        return keyboard;
    }

    private InlineKeyboardMarkup buildStatsResultKeyboard(String statType) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        rows.add(List.of(
                InlineKeyboardButton.builder()
                        .text("⬅️ Назад")
                        .callbackData("stats_back_" + statType)
                        .build()
        ));

        InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
        keyboard.setKeyboard(rows);
        return keyboard;
    }

    private int getCurrentCallbackMessageId() {
        return currentCallbackMessageId;
    }

    private void returnToStatsLeagueMenu(long chatId, String statType, int messageId) throws Exception {
        editMessage(chatId, messageId, "Выберите лигу:", buildStatsLeagueKeyboard(statType));
    }

    private InlineKeyboardMarkup buildSingleBackKeyboard(String backCallback) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();
        rows.add(List.of(
                InlineKeyboardButton.builder()
                        .text("⬅️ Назад")
                        .callbackData(backCallback)
                        .build()
        ));

        InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
        keyboard.setKeyboard(rows);
        return keyboard;
    }

    private InlineKeyboardMarkup buildLeagueKeyboardWithBack(String prefix, String backCallback) {
        List<List<InlineKeyboardButton>> rows = buildLeagueRows(prefix);

        rows.add(List.of(
                InlineKeyboardButton.builder()
                        .text("⬅️ Назад")
                        .callbackData(backCallback)
                        .build()
        ));

        InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
        keyboard.setKeyboard(rows);
        return keyboard;
    }

    private void sendLeagueSelectionMenu(long chatId, String text, String prefix) throws Exception {
        execute(SendMessage.builder()
                .chatId(String.valueOf(chatId))
                .text(text)
                .replyMarkup(buildLeagueKeyboard(prefix))
                .build());
    }

    private void sendLeagueSelectionMenuWithBack(long chatId,
                                                 String text,
                                                 String prefix,
                                                 String backCallback) throws Exception {
        execute(SendMessage.builder()
                .chatId(String.valueOf(chatId))
                .text(text)
                .replyMarkup(buildLeagueKeyboardWithBack(prefix, backCallback))
                .build());
    }

    private InlineKeyboardMarkup buildLeagueKeyboard(String prefix) {
        InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
        keyboard.setKeyboard(buildLeagueRows(prefix));
        return keyboard;
    }

    private List<List<InlineKeyboardButton>> buildLeagueRows(String prefix) {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("🇩🇪 Bundesliga")
                .callbackData(prefix + "de1")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("🇬🇧 Premier League")
                .callbackData(prefix + "en1")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("🇪🇸 La Liga")
                .callbackData(prefix + "es1")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("🇮🇹 Serie A")
                .callbackData(prefix + "it1")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("🇫🇷 Ligue 1")
                .callbackData(prefix + "fr1")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("🏆 Champions League")
                .callbackData(prefix + "cl")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("🌍 World Cup")
                .callbackData(prefix + "wc")
                .build()));

        return rows;
    }

    private InlineKeyboardMarkup buildSubscriptionsKeyboard() {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("➕ Подписаться")
                .callbackData("menu_subscribe")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("➖ Отписаться")
                .callbackData("menu_unsubscribe")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("📌 Мои подписки")
                .callbackData("menu_mysubscriptions")
                .build()));

        InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
        keyboard.setKeyboard(rows);
        return keyboard;
    }

    private InlineKeyboardMarkup buildStatisticsKeyboard() {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("⚽ Бомбардиры")
                .callbackData("stats_menu_scorers")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("🎯 Ассистенты")
                .callbackData("stats_menu_assists")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("⭐ Рейтинг игроков")
                .callbackData("stats_menu_rating")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("🔥 Гол + пас")
                .callbackData("stats_menu_goalpluspass")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("🏅 Игрок лиги")
                .callbackData("stats_menu_playeroftheleague")
                .build()));

        InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
        keyboard.setKeyboard(rows);
        return keyboard;
    }

    private InlineKeyboardMarkup buildFavoriteTeamKeyboard() {
        List<List<InlineKeyboardButton>> rows = new ArrayList<>();

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("➕ Выбрать команду")
                .callbackData("favorite_select")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("📌 Моя команда")
                .callbackData("favorite_show")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("📝 Карточка команды")
                .callbackData("favorite_card")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("📅 Матчи команды")
                .callbackData("favorite_matches")
                .build()));

        rows.add(List.of(InlineKeyboardButton.builder()
                .text("❌ Удалить")
                .callbackData("favorite_remove")
                .build()));

        InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
        keyboard.setKeyboard(rows);
        return keyboard;
    }

    private void sendText(long chatId, String text) throws Exception {
        if (text.length() <= MAX_MESSAGE_LENGTH) {
            SendMessage message = new SendMessage();
            message.setChatId(String.valueOf(chatId));
            message.setText(text);
            execute(message);
            return;
        }

        for (int start = 0; start < text.length(); start += MAX_MESSAGE_LENGTH) {
            int end = Math.min(start + MAX_MESSAGE_LENGTH, text.length());
            String part = text.substring(start, end);

            SendMessage message = new SendMessage();
            message.setChatId(String.valueOf(chatId));
            message.setText(part);
            execute(message);
        }
    }

    private String getLeagueName(String leagueCode) {
        return switch (leagueCode) {
            case "de1" -> "🇩🇪 Bundesliga";
            case "en1" -> "🇬🇧 Premier League";
            case "es1" -> "🇪🇸 La Liga";
            case "it1" -> "🇮🇹 Serie A";
            case "fr1" -> "🇫🇷 Ligue 1";
            case "cl" -> "🏆 UEFA Champions League";
            case "wc" -> "🌍 FIFA World Cup";
            default -> leagueCode;
        };
    }

    private String buildCompetitionHeader(String leagueCode, ScheduleMatch match) {
        if ("wc".equals(leagueCode)) {
            String groupName = match.getGroupName();
            if (groupName != null && !groupName.isBlank()) {
                return "🏁 " + formatGroupName(groupName);
            }

            String stage = match.getStage();
            if (stage != null && !stage.isBlank()) {
                return "🏆 " + formatStageName(stage);
            }

            return "🏁 Матчи";
        }

        if ("cl".equals(leagueCode)) {
            String stage = match.getStage();
            if (stage != null && !stage.isBlank()) {
                return "🏆 " + formatStageName(stage);
            }
            return "🏆 League Phase";
        }

        return "🏁 Тур " + match.getRound();
    }

    private String formatGroupName(String groupName) {
        return switch (groupName) {
            case "GROUP_A" -> "Группа A";
            case "GROUP_B" -> "Группа B";
            case "GROUP_C" -> "Группа C";
            case "GROUP_D" -> "Группа D";
            case "GROUP_E" -> "Группа E";
            case "GROUP_F" -> "Группа F";
            case "GROUP_G" -> "Группа G";
            case "GROUP_H" -> "Группа H";
            case "GROUP_I" -> "Группа I";
            case "GROUP_J" -> "Группа J";
            case "GROUP_K" -> "Группа K";
            case "GROUP_L" -> "Группа L";
            default -> groupName;
        };
    }

    private String formatStageName(String stage) {
        return switch (stage) {
            case "GROUP_STAGE" -> "Групповой этап";
            case "LEAGUE_STAGE" -> "League Phase";
            case "LAST_16" -> "1/8 финала";
            case "QUARTER_FINALS" -> "1/4 финала";
            case "SEMI_FINALS" -> "1/2 финала";
            case "THIRD_PLACE" -> "Матч за 3 место";
            case "FINAL" -> "Финал";
            case "PRELIMINARY_FINAL" -> "Предварительный финал";
            case "PRELIMINARY_SEMI_FINALS" -> "Предварительный полуфинал";
            case "PLAYOFF_ROUND_1" -> "Плей-офф";
            case "PLAYOFF_ROUND_2" -> "Плей-офф";
            case "PLAYOFFS" -> "Плей-офф";
            default -> stage;
        };
    }

    private String shortenTeamName(String teamName, int maxLength) {
        if (teamName == null) {
            return "";
        }

        teamName = teamName.trim();

        teamName = switch (teamName) {
            case "Manchester City FC" -> "Man City";
            case "Manchester United FC" -> "Man Utd";
            case "Aston Villa FC" -> "Aston V";
            case "Liverpool FC" -> "Liverpool";
            case "Chelsea FC" -> "Chelsea";
            case "Arsenal FC" -> "Arsenal";
            case "Brighton & Hove Albion FC" -> "Brighton";
            case "Newcastle United FC" -> "Newcastle";
            case "Nottingham Forest FC" -> "Nottm";
            case "Tottenham Hotspur FC" -> "Tottenham";
            case "Crystal Palace FC" -> "C Palace";
            case "West Ham United FC" -> "West Ham";
            case "AFC Bournemouth" -> "B'mouth";
            case "Leeds United FC" -> "Leeds";
            case "Everton FC" -> "Everton";
            case "Fulham FC" -> "Fulham";
            case "Brentford FC" -> "Brentford";

            case "FC Bayern München" -> "Bayern";
            case "FC Bayern Munchen" -> "Bayern";
            case "Bayer 04 Leverkusen" -> "Leverkusen";
            case "Borussia Dortmund" -> "Dortmund";
            case "RB Leipzig" -> "Leipzig";
            case "VfB Stuttgart" -> "Stuttgart";
            case "TSG Hoffenheim" -> "Hoffenhm";
            case "TSG 1899 Hoffenheim" -> "Hoffenhm";
            case "VfL Wolfsburg" -> "Wolfsburg";
            case "Eintracht Frankfurt" -> "E.Frankf";
            case "SC Freiburg" -> "Freiburg";
            case "Borussia Mönchengladbach" -> "Gladbach";

            case "Paris Saint-Germain FC" -> "PSG";
            case "Olympique de Marseille" -> "Marseille";
            case "Olympique Lyonnais" -> "Lyon";
            case "AS Monaco FC" -> "Monaco";
            case "LOSC Lille" -> "Lille";

            case "FC Barcelona" -> "Barcelona";
            case "Real Madrid CF" -> "Real M";
            case "Atlético de Madrid" -> "Atletico";
            case "Villarreal CF" -> "Villarreal";
            case "Athletic Club" -> "Athletic";
            case "Real Betis Balompié" -> "Betis";
            case "Real Sociedad de Fútbol" -> "Sociedad";

            case "FC Internazionale Milano" -> "Inter";
            case "Juventus FC" -> "Juventus";
            case "AC Milan" -> "Milan";
            case "AS Roma" -> "Roma";
            case "SS Lazio" -> "Lazio";
            case "SSC Napoli" -> "Napoli";
            case "Atalanta BC" -> "Atalanta";
            default -> teamName;
        };

        teamName = teamName
                .replace(" FC", "")
                .replace(" CF", "")
                .replace(" AFC", "")
                .replace(" Calcio", "")
                .replace(" Club", "")
                .replace("  ", " ")
                .trim();

        if (teamName.length() <= maxLength) {
            return teamName;
        }

        return teamName.substring(0, maxLength - 1) + "…";
    }

    private String getTableZoneMarker(String leagueCode, int position, int tableSize) {
        switch (leagueCode) {
            case "cl":
                if (position <= 8) {
                    return "1/8";
                }
                if (position <= 24) {
                    return "ПО";
                }
                return "В";

            case "en1":
            case "es1":
                if (position <= 5) {
                    return "ЛЧ";
                }
                if (position <= 7) {
                    return "ЛЕ";
                }
                if (position == 8) {
                    return "ЛК";
                }
                if (position > tableSize - 3) {
                    return "В";
                }
                return ".";

            case "de1":
            case "it1":
            case "fr1":
                if (position <= 4) {
                    return "ЛЧ";
                }
                if (position <= 6) {
                    return "ЛЕ";
                }
                if (position == 7) {
                    return "ЛК";
                }
                if (position > tableSize - 3) {
                    return "В";
                }
                return ".";

            default:
                if (position <= 4) {
                    return "ЛЧ";
                }
                if (position <= 6) {
                    return "ЛЕ";
                }
                if (position > tableSize - 3) {
                    return "В";
                }
                return ".";
        }
    }

    private String getTableLegend(String leagueCode) {
        return switch (leagueCode) {
            case "cl" -> "1/8 — выход в 1/8, ПО — плей-офф, В — вылет";
            case "en1", "es1" -> "ЛЧ — Лига чемпионов, ЛЕ — Лига Европы, ЛК — Лига конференций, В — вылет";
            case "de1", "it1", "fr1" -> "ЛЧ — Лига чемпионов, ЛЕ — Лига Европы, ЛК — Лига конференций, В — вылет";
            default -> "ЛЧ — еврокубки, ЛЕ — следующая зона, В — вылет";
        };
    }

    private String buildLeagueTableMessage(String leagueCode,
                                           List<TableEntry> table,
                                           boolean fullTable) {

        StringBuilder message = new StringBuilder();

        message.append("🏆 ")
                .append(getLeagueName(leagueCode))
                .append(" — сезон 2025/2026\n\n");

        message.append("<pre>");
        message.append(String.format("%-3s%2s %-8s %2s %2s %2s %2s %5s %2s%n",
                "З", "#", "Команда", "И", "В", "Н", "П", "М", "О"));
        message.append("-----------------------------------\n");

        int limit = fullTable ? table.size() : Math.min(10, table.size());

        for (int i = 0; i < limit; i++) {
            TableEntry entry = table.get(i);

            message.append(String.format("%-3s%2d %-8s %2d %2d %2d %2d %5s %2d%n",
                    getTableZoneMarker(leagueCode, entry.getPosition(), table.size()),
                    entry.getPosition(),
                    shortenTeamName(entry.getTeamName(), 8),
                    entry.getPlayed(),
                    entry.getWins(),
                    entry.getDraws(),
                    entry.getLosses(),
                    entry.getGoalsFor() + ":" + entry.getGoalsAgainst(),
                    entry.getPoints()
            ));
        }

        message.append("</pre>\n");
        message.append(getTableLegend(leagueCode));

        if (!fullTable && table.size() > 10) {
            message.append("\nПоказаны первые 10 команд.");
        }

        return message.toString();
    }
}