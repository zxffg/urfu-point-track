import bot.PointBot;
import bot.ProgressService;
import console.ChoiceMode;
import console.ConsoleHandler;
import console.ModeOption;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import sheets.ResultExporter;
import sheets.SheetLayout;
import sheets.SheetsExporter;
import sheets.SheetsProgressRepository;
import storage.Storage;
import submission.SubmissionService;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

//! деплой
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;

public class Main {
    public static void main(String[] args) {
        String credentialsPath = System.getenv("SHEETS_CREDENTIALS_PATH");
        String spreadsheetId = System.getenv("SHEETS_SPREADSHEET_ID");
        String botToken = System.getenv("TELEGRAM_BOT_TOKEN");

        // при деплое создается переменная окружения RUN_MODE - она отвечает за автоматический выбор режима работы
        String envMode = System.getenv("RUN_MODE");
        Optional<ModeOption> runMode;

        if ("TELEGRAM_BOT".equalsIgnoreCase(envMode)) {
            runMode = Optional.of(ModeOption.TELEGRAM_BOT);
        } else {
            runMode = ChoiceMode.choiceMode();
        }

        if (runMode.isEmpty()) { return; }
        ModeOption mode = runMode.get();
        if (credentialsPath == null || spreadsheetId == null) {
            System.out.println("Не заданы SHEETS_CREDENTIALS_PATH / SHEETS_SPREADSHEET_ID");
            return;
        }
        if (mode != ModeOption.TERMINAL && (botToken == null || botToken.isBlank())) {
            System.out.println("Для бота нужен TELEGRAM_BOT_TOKEN");
            return;
        }

        try {
            SheetsProgressRepository repository = new SheetsProgressRepository(
                    credentialsPath, spreadsheetId, SheetLayout.SUMMARY_SHEET);

            Storage storage = new Storage();
            storage.init(repository.loadAllSubmissions());

            ResultExporter exporter = new SheetsExporter(credentialsPath, spreadsheetId);
            SubmissionService submissionService = new SubmissionService(storage, exporter);
            ProgressService progressService = new ProgressService(repository, admins(), submissionService);

            switch (mode) {
                case TERMINAL -> new ConsoleHandler(submissionService).run();
                case TELEGRAM_BOT -> startTelegramBot(botToken, progressService);
                case HYBRID -> startHybrid(botToken, progressService, submissionService);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void startTelegramBot(String botToken, ProgressService progressService) {
        try (TelegramBotsLongPollingApplication botsApplication = new TelegramBotsLongPollingApplication()) {
            botsApplication.registerBot(botToken, new PointBot(botToken, progressService));

            //! Старт сервера
            startPingServer();

            Thread.currentThread().join();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void startHybrid(String botToken, ProgressService progressService, SubmissionService submissionService) {
        try (TelegramBotsLongPollingApplication botsApplication = new TelegramBotsLongPollingApplication()) {
            botsApplication.registerBot(botToken, new PointBot(botToken, progressService));
            new ConsoleHandler(submissionService).run();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static Set<Long> admins() {
        String adminIds = System.getenv().getOrDefault("TELEGRAM_ADMIN_IDS", "");
        return Arrays.stream(adminIds.split(","))
                .map(String::strip)
                .filter(value -> !value.isEmpty())
                .map(Long::valueOf)
                .collect(Collectors.toSet());
    }

    /// Сервер, который нужен для того, чтобы Render не усыплял контейнер при бездействии.
    /// Так как бот написан с использованием Long Polling опроса, то ему необходимо постоянно
    /// находиться в ожидании обновлений от сервера/сообщений от пользователя.
    /// При GET запросе - отвечаем двумя байтами. На этом все. При опросе сервера раз в 10-15 минут
    /// Render не даст контейнеру уснуть.
    private static int getPort() {
        String port = System.getenv().getOrDefault("PORT", "10000");
        return Integer.parseInt(port);
    }

    private static void startPingServer() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(getPort()), 0);
        server.createContext("/", exchange -> {
            byte[] response = "Ok".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
        });
        server.setExecutor(null);
        server.start();
        System.out.println("Сервер keep-alive запущен. Слушает порт: " + getPort());
    }
}
