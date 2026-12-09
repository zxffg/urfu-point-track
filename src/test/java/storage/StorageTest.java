package storage;

import org.junit.jupiter.api.Test;
import submission.Submission;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import static org.junit.jupiter.api.Assertions.*;

public class StorageTest {

    Team team = new Team(List.of("Кабаев", "Перервенко"));
    Exercise exercise = new Exercise("Как отчислить студента", LocalDate.of(2026, 9, 24));
    Submission submission = new Submission(2, team, exercise, 2.0);
    private final Storage storage = new Storage();

    // .add() и проверка что .getAll() содержит первую запись
    @Test
    void addIntoStorage() {
        storage.add(submission);
        assertTrue(storage.getAll().contains(submission));
    }

    // Одна команда теперь может сдать одну задачу несколько раз:
    // каждая запись — отдельная попытка.
    @Test
    void allowsMultipleAttempts() {
        storage.add(submission);

        Team reversed = new Team(List.of("Перервенко", "Кабаев"));
        Exercise sameTask = new Exercise("КАК ОТЧИСЛИТЬ СТУДЕНТА", LocalDate.of(2026, 10, 1));
        storage.add(new Submission(9, reversed, sameTask, 1.0));

        assertEquals(2, storage.getAll().size());
        assertEquals(2, storage.attempts(team, "как отчислить студента"));
    }

    // Попытки считаются только по этой команде и этой задаче.
    @Test
    void attemptsIgnoreOtherTaskAndOtherTeam() {
        storage.add(submission);
        storage.add(new Submission(3, team,
                new Exercise("Другая задача", LocalDate.of(2026, 10, 1)), 1.0));
        storage.add(new Submission(4, new Team(List.of("Иванов")), exercise, 1.0));

        assertEquals(1, storage.attempts(team, "как отчислить студента"));
    }

    // findSubmission возвращает именно последнюю попытку.
    @Test
    void findSubmissionReturnsLastAttempt() {
        storage.add(submission); // 2.0

        Submission second = new Submission(9, team, exercise, 1.0);
        storage.add(second);

        assertSame(second, storage.findSubmission(team, "Как отчислить студента"));
    }

    // Дедлайн другой команды не должен находиться.
    @Test
    void findSubmissionIsTeamSpecific() {
        storage.add(submission);

        Team other = new Team(List.of("Иванов"));
        assertNull(storage.findSubmission(other, "Как отчислить студента"));
    }

    // Попробовать изменить получаемую коллекцию
    @Test
    void throwsUnsupportedOperationException() {
        assertThrows(UnsupportedOperationException.class, () -> {
            storage.add(submission);
            storage.getAll().add(submission);
        });
    }

    // Получение существующего ID
    @Test
    void getValidId() {
        storage.add(submission);
        assertEquals(submission, storage.getByID(2));
    }

    // Получение несуществующего ID
    @Test
    void getNonValidId() {
        assertThrows(NoSuchElementException.class, () -> storage.getByID(9999));
    }

    // init следующий id
    @Test
    void maxIdInInit() {
        List<Submission> initialData = List.of(
                new Submission(1, team, exercise, 2.0),
                new Submission(2, team, exercise, 1.0)
        );
        storage.init(initialData);

        assertEquals(initialData.size() + 1, storage.nextId());
    }

    // init нулевой id
    @Test
    void zeroIdInit() {
        List<Submission> initialData = new ArrayList<>();
        storage.init(initialData);

        assertEquals(initialData.size() + 1, storage.nextId());
    }

    // удаление существующей записи
    @Test
    void removeExisting() {
        storage.add(submission);
        storage.remove(submission);
        assertTrue(storage.getAll().isEmpty());
    }

    // удаление несуществующей записи
    @Test
    void removeMissingThrows() {
        assertThrows(IllegalArgumentException.class, () -> storage.remove(submission));
    }
}
