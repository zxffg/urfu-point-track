package submission;

import console.FakeExporter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sheets.ResultExporter;
import storage.Exercise;
import storage.Storage;
import storage.Team;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SubmissionServiceTest {
    private Storage storage;
    private FakeExporter exporter;
    private SubmissionService service;

    // дедлайн в будущем, чтобы правило «после дедлайна максимум 1» не мешало
    private final LocalDate future = LocalDate.now().plusWeeks(1);

    @BeforeEach
    void setUp() {
        storage = new Storage();
        exporter = new FakeExporter();
        service = new SubmissionService(storage, exporter);
    }

    // проверка присваивания следующего айди
    @Test
    void assignsSequentialIds() throws Exception {
        Submission first = service.createSubmission(
                List.of("Иванов"), "ООП", future, 2.0);
        Submission second = service.createSubmission(
                List.of("Петров"), "ООП", future, 1.5);

        assertEquals(1, first.id());
        assertEquals(2, second.id());
    }

    // продолжение айди после создания сторадж
    @Test
    void continuesIdsAfterInit() throws Exception {
        storage.init(List.of(
                new Submission(3, new Team(List.of("Иванов")),
                        new Exercise("ООП", future), 2.0),
                new Submission(7, new Team(List.of("Петров")),
                        new Exercise("ООП", future), 1.0)
        ));

        Submission created = service.createSubmission(
                List.of("Сидоров"), "ООП", future, 2.0);

        assertEquals(8, created.id());
        assertEquals(created, storage.getByID(8));
    }

    // три попытки можно, четвёртая блокируется
    @Test
    void blocksFourthAttempt() throws Exception {
        service.createSubmission(List.of("Иванов"), "ООП", future, 1.0);
        service.createSubmission(List.of("Иванов"), "ООП", future, 1.5);
        service.createSubmission(List.of("Иванов"), "ООП", future, 2.0);

        assertThrows(IllegalArgumentException.class, () ->
                service.createSubmission(List.of("Иванов"), "ООП", future, 2.0));

        assertEquals(3, storage.getAll().size());
    }

    // порядок фамилий и регистр задачи не создают новую команду
    @Test
    void teamOrderDoesNotResetAttempts() throws Exception {
        service.createSubmission(List.of("Иванов", "Петров"), "ООП", future, 1.0);
        service.createSubmission(List.of("Петров", "Иванов"), "ооп", future, 1.5);
        service.createSubmission(List.of("Иванов", "Петров"), "ООП", future, 2.0);

        assertThrows(IllegalArgumentException.class, () ->
                service.createSubmission(List.of("Петров", "Иванов"), "ООП", future, 2.0));
    }

    // дедлайн фиксируется на первой попытке и переиспользуется
    @Test
    void reusesDeadlineForSameTeamAndTask() throws Exception {
        LocalDate firstDeadline = LocalDate.now().plusWeeks(2);
        LocalDate otherDeadline = LocalDate.now().plusWeeks(5);

        Submission first = service.createSubmission(
                List.of("Иванов"), "ООП", firstDeadline, 1.0);
        Submission second = service.createSubmission(
                List.of("Иванов"), "ООП", otherDeadline, 1.5);

        assertEquals(firstDeadline, first.exercise().deadline());
        assertEquals(firstDeadline, second.exercise().deadline());
    }

    // у разных команд свои дедлайны
    @Test
    void differentTeamsKeepDifferentDeadlines() throws Exception {
        LocalDate firstDeadline = LocalDate.now().plusWeeks(2);
        LocalDate secondDeadline = LocalDate.now().plusWeeks(4);

        Submission first = service.createSubmission(
                List.of("Иванов"), "ООП", firstDeadline, 2.0);
        Submission second = service.createSubmission(
                List.of("Петров"), "ООП", secondDeadline, 2.0);

        assertEquals(firstDeadline, first.exercise().deadline());
        assertEquals(secondDeadline, second.exercise().deadline());
    }

    // пустой дедлайн → сегодня + 3 недели
    @Test
    void defaultsDeadlineToThreeWeeks() throws Exception {
        Submission created = service.createSubmission(
                List.of("Иванов"), "ООП", null, 2.0);

        assertEquals(LocalDate.now().plusWeeks(3), created.exercise().deadline());
    }

    // после дедлайна максимум 1
    @Test
    void lateSubmissionIsCappedAtOne() throws Exception {
        Submission created = service.createSubmission(
                List.of("Иванов"), "ООП", LocalDate.now().minusDays(1), 2.0);

        assertEquals(1.0, created.score(), 0.0001);
    }

    // до дедлайна балл сохраняется
    @Test
    void onTimeSubmissionKeepsScore() throws Exception {
        Submission created = service.createSubmission(
                List.of("Иванов"), "ООП", future, 2.0);

        assertEquals(2.0, created.score(), 0.0001);
    }

    // переписывание итогов
    @Test
    void rewriteSummaryDelegatesToExporter() throws Exception {
        service.rewriteSummary();

        assertEquals(1, exporter.getRewriteSummaryCalls());
    }

    // удаление убирает запись из Storage и зовёт таблицу
    @Test
    void deleteRemovesFromStorageAndSheet() throws Exception {
        Submission created = service.createSubmission(
                List.of("Иванов"), "ООП", future, 2.0);

        service.deleteSubmission(created);

        assertTrue(storage.getAll().isEmpty());
        assertEquals(List.of(created), exporter.getDeleted());
        assertEquals(1, exporter.getRewriteSummaryCalls());
    }

    // если таблица не удалила, Storage не трогаем
    @Test
    void deleteFailureKeepsStorage() {
        Submission created = new Submission(1, new Team(List.of("Иванов")),
                new Exercise("ООП", future), 2.0);
        storage.init(List.of(created));

        ResultExporter failing = new ResultExporter() {
            public void export(Submission submission) {}

            public void deleteSubmission(Submission submission) throws IOException {
                throw new IOException("boom");
            }

            public void rewriteSummary() {}
        };

        SubmissionService failingService = new SubmissionService(storage, failing);

        assertThrows(IOException.class, () -> failingService.deleteSubmission(created));
        assertEquals(1, storage.getAll().size());
    }
}
