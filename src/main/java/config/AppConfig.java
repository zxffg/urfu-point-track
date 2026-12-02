package config;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;

/// конфиг для бота и консоли.
public class AppConfig {
    private AppConfig() {};

    public final static int MAX_ATTEMPTS = 3; // максимльное кол-во попыток сдачи задачи
    public final static long DEFAULT_DEADLINE_WEEKS = 3L; // максимальное время для сдачи после первой попытки

    // время, которое будет использоваться во всем проекте (если деплоить на сервер то будет использоваться врем сервера)
    public final static ZoneId TIME_ZONE = ZoneId.of("Asia/Yekaterinburg");
    public final static String DATE_PATTERN = "dd-MM-uuuu";
    public final static DateTimeFormatter DEADLINE_FORMAT = DateTimeFormatter.ofPattern(DATE_PATTERN)
            .withResolverStyle(ResolverStyle.STRICT);


    public final static int RECENT_SUBMISSIONS = 5; // удаление -> выбор последниз n записей

    // баллы (LATE_SCORE -> макс.балл после дедлайна)
    public final static double MIN_SCORE = 0.0;
    public final static double LATE_SCORE = 1.0;
    public final static double MAX_SCORE = 2.0;

    // размер команды
    public final static int MIN_TEAM_SIZE = 1;
    public final static int MAX_TEAM_SIZE = 3;
}
