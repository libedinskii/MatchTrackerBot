package ru.matchtracker.bot;

import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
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

import java.util.ArrayList;
import java.util.List;

public class MatchTrackerBot extends TelegramLongPollingBot {

    private static final int CURRENT_SEASON = 2025;
    private static final int MAX_MESSAGE_LENGTH = 4000;

    private final BotConfig botConfig = new BotConfig();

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
        } else if (data.startsWith("favorite_") || data.equals("favorite_card")) {
            handleFavoriteTeamCallback(chatId, data);
        }
    }

    private void handleLeagueCallback(long chatId, String data) throws Exception {
        String leagueCode = data.replace("league_", "");

        ScheduleService scheduleService = new ScheduleService();
        List<ScheduleMatch> scheduleMatches = scheduleService.getLeagueSchedule(leagueCode);

        if (scheduleMatches.isEmpty()) {
            sendText(chatId, "Для лиги " + getLeagueName(leagueCode) + " расписание пока не добавлено.");
            return;
        }

        StringBuilder message = new StringBuilder();
        message.append("⚽ Расписание ")
                .append(getLeagueName(leagueCode))
                .append(":\n\n");

        int currentRound = -1;
        int limit = Math.min(scheduleMatches.size(), 10);

        for (int i = 0; i < limit; i++) {
            ScheduleMatch match = scheduleMatches.get(i);

            if (match.getRound() != currentRound) {
                currentRound = match.getRound();
                message.append("🏁 Тур ").append(currentRound).append("\n");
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

        sendText(chatId, message.toString());
    }

    private void handleTableCallback(long chatId, String data) throws Exception {
        boolean fullTable = data.startsWith("table_full_");
        String leagueCode = fullTable
                ? data.substring("table_full_".length())
                : data.substring("table_".length());

        TableService tableService = new TableService();
        List<TableEntry> table = tableService.getLeagueTable(leagueCode);

        if (table.isEmpty()) {
            sendText(chatId, "Для лиги " + getLeagueName(leagueCode) + " таблица пока не добавлена.");
            return;
        }

        String tableText = buildLeagueTableMessage(leagueCode, table, fullTable);

        SendMessage sendMessage = new SendMessage();
        sendMessage.setChatId(String.valueOf(chatId));
        sendMessage.setText(tableText);
        sendMessage.setParseMode("HTML");

        if (!fullTable) {
            List<List<InlineKeyboardButton>> rows = new ArrayList<>();
            rows.add(List.of(
                    InlineKeyboardButton.builder()
                            .text("📋 Показать полностью")
                            .callbackData("table_full_" + leagueCode)
                            .build()
            ));

            InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
            keyboard.setKeyboard(rows);
            sendMessage.setReplyMarkup(keyboard);
        }

        execute(sendMessage);
    }

    private void handleSubscriptionCallback(long chatId, String data) throws Exception {
        SubscriptionService subscriptionService = new SubscriptionService();

        if (data.startsWith("subscribe_")) {
            String leagueCode = data.replace("subscribe_", "");

            subscriptionService.addSubscription(
                    new Subscription(chatId, leagueCode, 60)
            );

            sendText(chatId, "✅ Подписка оформлена. Уведомление придет за 60 минут до матча.");
            return;
        }

        if (data.startsWith("unsubscribe_")) {
            String leagueCode = data.replace("unsubscribe_", "");
            boolean removed = subscriptionService.removeSubscription(chatId, leagueCode);

            sendText(chatId, removed
                    ? "✅ Подписка удалена."
                    : "ℹ️ Подписка не найдена.");
            return;
        }

        if (data.equals("menu_subscribe")) {
            sendLeagueSelectionMenu(chatId, "Выберите лигу для подписки:", "subscribe_");
            return;
        }

        if (data.equals("menu_unsubscribe")) {
            sendLeagueSelectionMenu(chatId, "Выберите лигу, от которой хотите отписаться:", "unsubscribe_");
            return;
        }

        if (data.equals("menu_mysubscriptions")) {
            showMySubscriptions(chatId);
        }
    }

    private void handleStatisticsCallback(long chatId, String data) throws Exception {
        if (data.equals("stats_menu_scorers")) {
            sendStatsLeagueMenu(chatId, "scorers");
            return;
        }

        if (data.equals("stats_menu_assists")) {
            sendStatsLeagueMenu(chatId, "assists");
            return;
        }

        if (data.equals("stats_menu_rating")) {
            sendStatsLeagueMenu(chatId, "rating");
            return;
        }

        StatisticsService statisticsService = new StatisticsService();

        if (data.startsWith("stats_scorers_")) {
            String leagueCode = data.replace("stats_scorers_", "");
            List<PlayerStat> scorers = statisticsService.getTopScorers(leagueCode, CURRENT_SEASON);

            if (scorers.isEmpty()) {
                sendText(chatId, "Статистика бомбардиров для лиги " + getLeagueName(leagueCode) + " пока недоступна.");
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

            sendText(chatId, message.toString());
            return;
        }

        if (data.startsWith("stats_assists_")) {
            String leagueCode = data.replace("stats_assists_", "");
            List<PlayerStat> assistants = statisticsService.getTopAssists(leagueCode, CURRENT_SEASON);

            if (assistants.isEmpty()) {
                sendText(chatId, "Статистика ассистентов для лиги " + getLeagueName(leagueCode) + " пока недоступна.");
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

            sendText(chatId, message.toString());
            return;
        }

        if (data.startsWith("stats_rating_")) {
            String leagueCode = data.replace("stats_rating_", "");
            List<PlayerStat> ratedPlayers = statisticsService.getTopRatedPlayers(leagueCode, CURRENT_SEASON);

            if (ratedPlayers.isEmpty()) {
                sendText(chatId, "Рейтинг игроков для лиги " + getLeagueName(leagueCode) + " пока недоступен.");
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
                        .append("\nImpact Score: ")
                        .append(String.format("%.2f", player.getImpactScore()))
                        .append("\nСредний рейтинг: ")
                        .append(String.format("%.2f", player.getAverageRating()))
                        .append("\n\n");

                if (index > 10) {
                    break;
                }
            }

            sendText(chatId, message.toString());
        }
    }

    private void handleFavoriteTeamCallback(long chatId, String data) throws Exception {
        FavoriteTeamService favoriteTeamService = new FavoriteTeamService();

        if (data.equals("favorite_select")) {
            sendLeagueSelectionMenu(chatId, "Выберите лигу вашей любимой команды:", "favorite_league_");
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
        row3.add(new KeyboardButton("⭐ Любимая команда"));
        row3.add(new KeyboardButton("ℹ️ Помощь"));

        KeyboardRow row4 = new KeyboardRow();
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

                        Здесь вы можете:
                        • смотреть ближайшие матчи
                        • просматривать таблицы лиг
                        • управлять подписками
                        • получать статистику

                        Выберите нужный раздел:
                        """)
                .replyMarkup(keyboardMarkup)
                .build());
    }

    private void showMatchesMenu(long chatId) throws Exception {
        execute(SendMessage.builder()
                .chatId(String.valueOf(chatId))
                .text("⚽ Выберите лигу для просмотра расписания:")
                .replyMarkup(buildLeagueKeyboard("league_"))
                .build());
    }

    private void showTablesMenu(long chatId) throws Exception {
        execute(SendMessage.builder()
                .chatId(String.valueOf(chatId))
                .text("🏆 Выберите лигу для просмотра таблицы:")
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
                ⚽ Матчи — расписание по лигам
                🏆 Таблицы — турнирные таблицы
                🔔 Подписки — управление уведомлениями
                📊 Статистика — бомбардиры, ассистенты и рейтинги
                ⭐ Любимая команда — карточка, матчи и персональные уведомления

                Для возврата используйте кнопку «🏠 Главное меню».
                """);
    }

    private void sendStatsLeagueMenu(long chatId, String statType) throws Exception {
        execute(SendMessage.builder()
                .chatId(String.valueOf(chatId))
                .text("Выберите лигу:")
                .replyMarkup(buildLeagueKeyboard("stats_" + statType + "_"))
                .build());
    }

    private void sendLeagueSelectionMenu(long chatId, String text, String prefix) throws Exception {
        execute(SendMessage.builder()
                .chatId(String.valueOf(chatId))
                .text(text)
                .replyMarkup(buildLeagueKeyboard(prefix))
                .build());
    }

    private InlineKeyboardMarkup buildLeagueKeyboard(String prefix) {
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

        InlineKeyboardMarkup keyboard = new InlineKeyboardMarkup();
        keyboard.setKeyboard(rows);
        return keyboard;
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
            default -> leagueCode;
        };
    }

    private String shortenTeamName(String teamName, int maxLength) {
        if (teamName.length() <= maxLength) {
            return teamName;
        }
        return teamName.substring(0, maxLength - 1) + "…";
    }

    private String getTableZoneMarker(int position, int tableSize) {
        if (position <= 4) {
            return "U";
        }
        if (position <= 6) {
            return "E";
        }
        if (position > tableSize - 3) {
            return "R";
        }
        return ".";
    }

    private String buildLeagueTableMessage(String leagueCode,
                                           List<TableEntry> table,
                                           boolean fullTable) {

        StringBuilder message = new StringBuilder();

        message.append("🏆 ")
                .append(getLeagueName(leagueCode))
                .append(" — сезон 2025/2026\n\n");

        message.append("<pre>");
        message.append(String.format("%-1s %-2s %-11s %2s %2s %2s %2s %6s %3s%n",
                "Z", "#", "Команда", "И", "В", "Н", "П", "Мячи", "О"));
        message.append("------------------------------------------\n");

        int limit = fullTable ? table.size() : Math.min(10, table.size());

        for (int i = 0; i < limit; i++) {
            TableEntry entry = table.get(i);

            message.append(String.format("%-1s %-2d %-11s %2d %2d %2d %2d %6s %3d%n",
                    getTableZoneMarker(entry.getPosition(), table.size()),
                    entry.getPosition(),
                    shortenTeamName(entry.getTeamName(), 11),
                    entry.getPlayed(),
                    entry.getWins(),
                    entry.getDraws(),
                    entry.getLosses(),
                    entry.getGoalsFor() + ":" + entry.getGoalsAgainst(),
                    entry.getPoints()
            ));
        }

        message.append("</pre>\n");
        message.append("U — Топ-4   E — Еврокубки   R — Вылет");

        if (!fullTable && table.size() > 10) {
            message.append("\nПоказаны первые 10 команд.");
        }

        return message.toString();
    }
}