package submission; // или dialog, если вынесешь туда

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class DeleteSubmissionDialog {
    private final SubmissionService service;
    private List<Submission> page = List.of();
    private Submission selected;
    private boolean finished;

    public DeleteSubmissionDialog(SubmissionService service) {
        this.service = service;
    }

    public boolean isFinished() {
        return finished;
    }

    public String start() {
        page = service.getLastSubmissions();
        if (page.isEmpty()) {
            finished = true;
            return "Нет записей для удаления.";
        }
        StringBuilder result = new StringBuilder("Последние записи:\n");
        for (int i = 0; i < page.size(); i++) {
            result.append(i + 1).append(") ").append(describe(page.get(i))).append('\n');
        }
        result.append("Введите номер от 1 до ").append(page.size()).append(" или «Отмена».");
        return result.toString();
    }

    public String handle(String text) {
        if (isFinished()) return "Диалог окончен.";
        String input = text == null ? "" : text.strip();

        if (selected != null) {
            return handleConfirm(input);
        }
        return handleChoice(input);
    }

    private String handleChoice(String input) {
        int number;
        try {
            number = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            return "Введите номер от 1 до " + page.size() + " или «Отмена».";
        }
        if (number < 1 || number > page.size()) {
            return "Введите номер от 1 до " + page.size() + " или «Отмена».";
        }
        selected = page.get(number - 1);
        return "Удалить запись " + number + ": " + describe(selected) + "?\nНапишите «да» или «нет».";
    }

    private String handleConfirm(String input) {
        String answer = input.toLowerCase(Locale.ROOT);
        if (answer.equals("да") || answer.equals("yes")) {
            finished = true;
            try {
                service.deleteSubmission(selected);
                return "Запись удалена.";
            } catch (IOException | RuntimeException e) {
                return "Ошибка удаления: " + e.getMessage();
            }
        }
        if (answer.equals("нет") || answer.equals("no")) {
            finished = true;
            return "Удаление отменено.";
        }
        return "Напишите «да» или «нет».";
    }

    private String describe(Submission submission) {
        return String.join(", ", submission.team().surnames())
                + " | " + submission.exercise().name()
                + " | " + formatScore(submission.score());
    }

    private String formatScore(double score) {
        if (Double.isFinite(score) && score % 1 == 0) {
            return Integer.toString((int) score);
        }
        return Double.toString(score);
    }
}
