// Первое меню общения с пользователем

package console;

import submission.DeleteSubmissionDialog;
import submission.Submission;
import submission.SubmissionDialog;
import submission.SubmissionService;

import java.io.IOException;
import java.util.*;

/// Класс ConsoleHandler принимает ввод пользователя и создает запись
/// в таблице.
public class ConsoleHandler {
    private final SubmissionService service;
    private final Scanner scanner;

    public ConsoleHandler(SubmissionService service) {
        this.service = service;
        this.scanner = new Scanner(System.in);
    }

    /// старт и менюшка в режиме работы терминала
    public void run() {
        while (true) {
            printMenu();
            String choice = scanner.nextLine();
            Optional<MenuOption> selected = MenuOption.fromCode(choice);

            if (selected.isEmpty()) {
                System.out.println("Неизвестная команда.");
                continue;
            }

            switch (selected.get()) {
                case ADD_SUBMISSION -> addSubmission();
                case SHOW_ALL -> showAll();
                case REWRITE_SUMMARY -> rewriteSummary();
                case DELETE_SUBMISSION -> deleteSubmission();
                case EXIT -> { return; }
                default -> System.out.println("Неизвестная команда.");
            }
        }
    }

    // меню
    private void printMenu() {
        for (MenuOption option : MenuOption.values()) {
            System.out.println(option.getCode() + " - " + option.getLabel());
        }
        System.out.print("Введите команду: ");
    }

    // пересчет итогов
    private void rewriteSummary() {
        try {
            service.rewriteSummary();
            System.out.println("Итоги пересчитаны.");
        } catch (IOException e) {
            System.out.println("Не удалось пересчитать итоги: " + e.getMessage());
        }
    }

    /// Ветвление "Добавить запись". Получаем данные для метода createSubmission()
    private void addSubmission() {
        SubmissionDialog dialog = new SubmissionDialog(service);
        System.out.println(dialog.start() + " (или «Отмена» для выхода)");

        while (!dialog.isFinished()) {
            String input = scanner.nextLine();
            if (input.strip().equalsIgnoreCase("отмена")) {
                System.out.println("Добавление отменено.");
                return;
            }
            System.out.println(dialog.handle(input));
        }
    }

    /// удаление записи: показываем 5 последних, выбираем номер, подтверждаем
    private void deleteSubmission() {
        DeleteSubmissionDialog dialog = new DeleteSubmissionDialog(service);
        System.out.println(dialog.start());

        while (!dialog.isFinished()) {
            String input = scanner.nextLine();
            if (input.strip().equalsIgnoreCase("отмена")) {
                System.out.println("Удаление отменено.");
                return;
            }
            System.out.println(dialog.handle(input));
        }
    }

    private void showAll() {
        List<Submission> submissions = service.getAllSubmissions();
        if (submissions.isEmpty()) {
            System.out.println("Нет ни одной записи.");
            return;
        }

        for (Submission sub : submissions) {
            List<String> teamName = sub.team().surnames();
            String exerciseName = sub.exercise().name();

            System.out.printf("ID: %d | Команда: %s | Задание: %s | Баллы: %.1f%n",
                    sub.id(), teamName, exerciseName, sub.score());
        }
    }
}