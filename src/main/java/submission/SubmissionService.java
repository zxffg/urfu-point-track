package submission;

import sheets.ResultExporter;
import storage.Exercise;
import storage.Storage;
import storage.Team;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/// место для хранения правил сдач
public class SubmissionService {
    private final Storage storage;
    private final ResultExporter exporter;

    public static final int MAX_ATTEMPTS = 3;

    public SubmissionService(Storage storage, ResultExporter exporter) {
        this.storage = storage;
        this.exporter = exporter;
    }

    /// Добавление Submission в таблицу
    public Submission createSubmission(List<String> surnames,
                                       String exerciseName,
                                       LocalDate deadline,
                                       double score) throws IOException {
        Team team = new Team(surnames);

        if (storage.attempts(team, exerciseName) >= 3) {
            throw new IllegalArgumentException("Использовано 3 попытки: больше сдать нельзя.");
        }

        LocalDate existingDeadline = deadlineFor(team.surnames(), exerciseName);
        deadline = existingDeadline != null ? existingDeadline
                : (deadline != null ? deadline : LocalDate.now(ZoneId.of("Asia/Yekaterinburg")).plusWeeks(3L));
        double effectiveScore = effectiveScore(deadline, score);

        Exercise exercise = new Exercise(exerciseName, deadline);
        Submission submission = new Submission(storage.nextId(), team, exercise, effectiveScore);

        exporter.export(submission);
        storage.add(submission);

        return submission;
    }

    /// сколько попыток уже было
    public int attempts(List<String> surnames, String exerciseName) {
        // использует одноименную функцию из банка сдач
        return storage.attempts(new Team(surnames), exerciseName);
    }

    /// какой дедлайн уже стоит, чтобы не спрашивать при второй и третьей попытках
    public LocalDate deadlineFor(List<String> surnames, String exerciseName) {
        Submission previous = storage.findSubmission(new Team(surnames), exerciseName);
        if (previous == null) return null;
        return previous.exercise().deadline();
    }

    /// какой балл реально запишется
    public double effectiveScore(LocalDate deadline, double score) {
        return isLate(deadline) ? Math.min(score, 1.0) : score;
    }

    /// пропущен ли дедлайн?
    public boolean isLate(LocalDate deadline) {
        return LocalDate.now().isAfter(deadline);
    }

    /// Использует getAll() из Storage.java
    public List<Submission> getAllSubmissions() {
        return storage.getAll();
    }

    /// удаление: сначала таблица, потом Storage, потом итоги
    public void deleteSubmission(Submission submission) throws IOException {
        exporter.deleteSubmission(submission);
        storage.remove(submission);

        try {
            exporter.rewriteSummary();
        } catch (IOException e) {
            throw new IOException(
                    "Запись удалена, но итоги не обновлены. Нажмите «Пересчитать итоги».", e);
        }
    }

    /// перерасчет итогов
    public void rewriteSummary() throws IOException {
        exporter.rewriteSummary();
    }
}
