package ru.matchtracker.config;

import java.io.InputStream;
import java.util.Properties;

public class BotConfig {

    private final Properties properties = new Properties();

    public BotConfig() {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("bot.properties")) {
            if (input == null) {
                throw new RuntimeException("Файл bot.properties не найден");
            }
            properties.load(input);
        } catch (Exception e) {
            throw new RuntimeException("Ошибка загрузки bot.properties", e);
        }
    }

    public String getBotUsername() {
        return properties.getProperty("bot.username");
    }

    public String getBotToken() {
        return properties.getProperty("bot.token");
    }
}