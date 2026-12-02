package storage;

import submission.Submission;

import java.util.*;
import java.util.stream.Collectors;

/// Класс хранит список попыток/сдач задач.
public class Storage {
    private final List<Submission> submissionsList;
    private int lastId = 0;

    public int nextId() {
        return ++lastId;
    }

    public Storage() {
        this.submissionsList = new ArrayList<>();
    }

    /// добавление задания в хранилище всех сдач
    public void add(Submission submission) {
        if (submission == null) {
            throw new IllegalArgumentException("Запись не может быть пустой.");
        }
        submissionsList.add(submission);
    }

    /// подсчет попыток для команды по задаче
    public int attempts(Team team, String exerciseName) {
        int attempts = 0;
        for (Submission submission : submissionsList) {
            if (sameWork(submission, team, exerciseName)) {
                ++attempts;
            }
        }
        return attempts;
    }

    /// удаление записи из хранилища. lastId не откатываем, id не переиспользуются.
    public void remove(Submission submission) {
        if (submission == null || !submissionsList.remove(submission)) {
            throw new IllegalArgumentException("Запись не найдена.");
        }
    }

    /// получение списка всех задач
    public List<Submission> getAll() { return Collections.unmodifiableList(submissionsList); }

    /// получение последних n записей
    public List<Submission> getLast(int limit) {
        int from = Math.max(0, submissionsList.size() - limit);
        return List.copyOf(submissionsList.subList(from, submissionsList.size()));
    }

    /// поиск сдачи по айди
    public Submission getByID(int id) throws NoSuchElementException {
        for (Submission submission : submissionsList) {
            if (submission.id() == id) {
                return submission;
            }
        }
        throw new NoSuchElementException("Submission с id=" + id + " не найдена.");
    }

    /// поиск последней сдачи по команде и задаче
    public Submission findSubmission(Team team, String exerciseName) {
        Submission lastSubmission = null;
        for (Submission submission : submissionsList) {
            if (sameWork(submission, team, exerciseName)) {
                lastSubmission = submission;
            }
        }
        return lastSubmission;
    }

    /// одна команда (порядок фамилий не важен) и одна задача (регистр не важен)
    private boolean sameWork(Submission submission, Team team, String exerciseName) {
        return submission.exercise().name().equalsIgnoreCase(exerciseName)
                && surnames(submission.team()).equals(surnames(team));
    }

    private Set<String> surnames(Team team) {
        return team.surnames().stream()
                .map(surname -> surname.strip().toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
    }

    /// первичное чтение записей после запуска Main
    public void init(List<Submission> initialData) {
        this.submissionsList.addAll(initialData);
        this.lastId = initialData.stream().mapToInt(Submission::id).max().orElse(0);
    }
}