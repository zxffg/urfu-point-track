package storage;

import config.AppConfig;

import java.util.ArrayList;
import java.util.List;

// Класс представляет одну запись типа Team с полями список фамилий и ID
public record Team(List<String> surnames) {
    public Team {
        if (surnames == null || surnames.size() < AppConfig.MIN_TEAM_SIZE || surnames.size() > AppConfig.MAX_TEAM_SIZE) {
            throw new IllegalArgumentException("Недопустимое число участников.");
        }
        for (String name : surnames) {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Фамилия не может быть пустой.");
            }
        }
        // защитное копирование
        surnames = List.copyOf(surnames);
    }
}
