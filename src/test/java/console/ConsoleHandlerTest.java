// Тесты функции createSubmission(). Был произведен небольшой рефакторинг
// с разделением общения в консоли и созданием Submission

package console;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sheets.ResultExporter;
import storage.Storage;
import submission.Submission;
import submission.SubmissionService;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ConsoleHandlerTest {

    //SUT переменные
    private Storage storage;
    private SubmissionService service;

    private final LocalDate future = LocalDate.now().plusWeeks(1);

    @BeforeEach
    void setUp() {
        storage = new Storage();
        ResultExporter fakeExporter = new FakeExporter();
        this.service = new SubmissionService(storage, fakeExporter);
    }

    // 1. Валидное создание
    @Test
    void validCreateSubmission() throws Exception {
        Submission result = service.createSubmission(
                List.of("Иванов"), "ООП", future, 2.0);

        assertEquals(1, storage.getAll().size());
        assertTrue(storage.getAll().contains(result));
    }

    // 2. Одна команда на одну задачу — дедлайн фиксируется и переиспользуется
    @Test
    void sameTeamReusesDeadlineForSameTask() throws Exception {
        LocalDate firstDeadline = LocalDate.now().plusWeeks(2);

        Submission first = service.createSubmission(
                List.of("Иванов"), "ООП", firstDeadline, 2.0);
        Submission second = service.createSubmission(
                List.of("Иванов"), "ООП", LocalDate.now().plusWeeks(5), 1.5);

        assertEquals(firstDeadline, first.exercise().deadline());
        assertEquals(firstDeadline, second.exercise().deadline());
    }

    // 3. У разных команд свои дедлайны
    @Test
    void differentTeamsKeepDifferentDeadlines() throws Exception {
        LocalDate firstDeadline = LocalDate.now().plusWeeks(2);
        LocalDate secondDeadline = LocalDate.now().plusWeeks(4);

        Submission first = service.createSubmission(
                List.of("Иванов"), "ООП", firstDeadline, 2.0);
        Submission second = service.createSubmission(
                List.of("Петров"), "ООП", secondDeadline, 1.5);

        assertEquals(firstDeadline, first.exercise().deadline());
        assertEquals(secondDeadline, second.exercise().deadline());
    }

    // 4. Валидация
    @Test
    void throwsWhenTooManySurnames() {
        assertThrows(IllegalArgumentException.class, () ->
                service.createSubmission(
                        List.of("A", "B", "C", "D"), "ООП", future, 2.0));
    }

    // 5. Проверка вызова .exporter()
    @Test
    void callsExporterOnEverySubmission() throws Exception {
        FakeExporter fakeExporter = new FakeExporter();
        SubmissionService service = new SubmissionService(storage, fakeExporter);

        Submission result = service.createSubmission(
                List.of("Иванов"), "ООП", future, 2.0);

        assertEquals(1, fakeExporter.getExported().size());
        assertEquals(result, fakeExporter.getExported().get(0));
    }
}
