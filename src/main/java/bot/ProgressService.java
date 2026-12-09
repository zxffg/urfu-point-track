package bot;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import submission.DeleteSubmissionDialog;
import submission.SubmissionDialog;
import submission.SubmissionService;

public class ProgressService {
    private final Progress progress;
    private final SubmissionService submissionService;
    private final Set<Long> admins;
    private final Map<Long, SubmissionDialog> dialogs; // активные диалоги пользователей
    private final Map<Long, DeleteSubmissionDialog> deleteDialogs;

    public ProgressService(Progress progress, Set<Long> admins, SubmissionService submissionService) {
        this.progress = progress;
        this.admins = Set.copyOf(admins);
        this.submissionService = submissionService;
        this.dialogs = new HashMap<>();
        this.deleteDialogs = new HashMap<>();
    }

    public boolean isActiveState(long userId) {
        return dialogs.containsKey(userId) || deleteDialogs.containsKey(userId);
    }

    public boolean isAdmin(long userId) {
        return admins.contains(userId);
    }

    public String handle(long userId, String username, BotCommand command) throws IOException {
        return switch (command) {
            case START, HELP -> {
                if (!isAdmin(userId)) {
                    yield "Команды: /points - мои баллы.";
                }
                yield "Команды: /group - успеваемость группы, /recalculate - пересчитать итоги, "
                        + "/add_submission - добавить запись, /delete_submission - удалить запись." + "\n"
                        + "администратор: @vladnowords";
            }
            case GROUP -> {
                if (!isAdmin(userId)) {
                    yield "Доступ запрещен.";
                }
                yield groupReport();
            }
            case RECALCULATE -> {
                if (!isAdmin(userId)) {
                    yield "Доступ запрещен.";
                }
                submissionService.rewriteSummary();
                yield "Итоги пересчитаны.";
            }
            case POINTS -> {
                if (userId == 0) {
                    yield "Укажите userId в настройках таблицы.";
                }
                yield ownScore(userId);
            }
            case ADD_SUBMISSION -> {
                if (!isAdmin(userId)) {
                    yield "Доступ запрещен.";
                }
                yield addSubmissionState(userId);
            }
            case DELETE_SUBMISSION -> {
                if (!isAdmin(userId)) {
                    yield "Доступ запрещен.";
                }
                yield startDelete(userId);
            }
            case CANCEL -> cancel(userId);
            case UNKNOWN -> "Неизвестная команда. Используйте /help.";
        };
    }

    // диалог с пользователем
    public String handleDialog(long userId, String text) {
        if (BotCommand.fromText(text) == BotCommand.CANCEL) {
            return cancel(userId);
        }

        SubmissionDialog dialog = dialogs.get(userId);
        if (dialog != null) {
            String answer = dialog.handle(text);
            if (dialog.isFinished()) {
                dialogs.remove(userId);
            }
            return answer;
        }

        DeleteSubmissionDialog deleteDialog = deleteDialogs.get(userId);
        if (deleteDialog != null) {
            String answer = deleteDialog.handle(text);
            if (deleteDialog.isFinished()) {
                deleteDialogs.remove(userId);
            }
            return answer;
        }

        return "Диалог не найден. Начните заново: /add_submission";
    }

    private String groupReport() throws IOException {
        StringBuilder result = new StringBuilder("Успеваемость группы:\n");
        for (StudentScore score : progress.readProgress()) {
            result.append(score.surname()).append(": ").append(format(score.score())).append('\n');
        }
        return result.toString();
    }

    private String ownScore(long userId) throws IOException {
        List<TelegramAccount> accounts = progress.readUsers().stream()
                .filter(account -> account.userId() == userId).toList();

        if (accounts.size() > 1) {
            return "Найдены повторяющиеся записи пользователя. Обратитесь к преподавателю.";
        }
        if (accounts.isEmpty()) {
            return "Ваш userId не найден в таблице. Обратитесь к преподавателю.";
        }
        String student = accounts.getFirst().surname();

        List<StudentScore> scores = progress.readProgress().stream()
                .filter(score -> score.surname().equalsIgnoreCase(student))
                .toList();
        if (scores.size() > 1) {
            return "Найдены повторяющиеся записи студента. Обратитесь к преподавателю.";
        }
        if (scores.isEmpty()) {
            return "Баллы пока не найдены.";
        }
        StudentScore score = scores.getFirst();
        return score.surname() + ": " + format(score.score());
    }

    private String addSubmissionState(long userId) {
        deleteDialogs.remove(userId);
        deleteDialogs.remove(userId);
        SubmissionDialog dialog = new SubmissionDialog(submissionService);
        dialogs.put(userId, dialog);
        return dialog.start();
    }

    // показываем 5 последних записей и запоминаем их для пользователя
    private String startDelete(long userId) {
        dialogs.remove(userId);
        DeleteSubmissionDialog dialog = new DeleteSubmissionDialog(submissionService);
        String answer = dialog.start();
        if (!dialog.isFinished()) { // если записей нет - не оставляем активный диалог
            deleteDialogs.put(userId, dialog);
        }
        return answer;
    }

    private String cancel(long userId) {
        if (dialogs.remove(userId) != null) {
            return "Добавление записи прервано.";
        }
        if (deleteDialogs.remove(userId) != null) return "Удаление отменено.";
        return "Нет активного добавления.";
    }

    private String format(double score) {
        if (Double.isFinite(score) && score % 1 == 0) {
            return Integer.toString((int) score);
        }
        return Double.toString(score);
    }
}