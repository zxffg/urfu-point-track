package bot;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import storage.Storage;
import submission.Submission;
import submission.SubmissionService;
import console.FakeExporter;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SubmissionDialogTest {
    private Storage storage;
    private FakeExporter exporter;
    private SubmissionDialog dialog;

    @BeforeEach
    void setUp() {
        storage = new Storage();
        exporter = new FakeExporter();
        dialog = new SubmissionDialog(new SubmissionService(storage, exporter));
    }

    private String fillUntilApproving() {
        dialog.handle("Иванов, Петров");
        dialog.handle("ООП");
        dialog.handle("24-09-2027");
        return dialog.handle("2");
    }

    // 1. диалог начинается с ввода фамилий и идёт дальше
    @Test
    void startsAtSurnamesAndAdvances() {
        String answer = dialog.handle("Иванов, Петров");

        assertTrue(answer.contains("название задачи"));
        assertFalse(dialog.isFinished());
    }

    // 2. неверные фамилии не пускают дальше
    @Test
    void invalidSurnamesKeepState() {
        assertTrue(dialog.handle("").contains("от 1 до 3"));
        assertTrue(dialog.handle("А, Б, В, Г").contains("от 1 до 3"));
        assertFalse(dialog.isFinished());

        assertTrue(dialog.handle("Иванов").contains("название задачи"));
    }

    // 3. пустое название задачи не пускает дальше
    @Test
    void blankExerciseKeepsState() {
        dialog.handle("Иванов");

        assertTrue(dialog.handle("   ").contains("не может быть пустым"));
        assertTrue(dialog.handle("ООП").contains("дедлайн"));
    }

    // 4. неверный дедлайн не пускает дальше
    @Test
    void invalidDeadlineKeepsState() {
        dialog.handle("Иванов");
        dialog.handle("ООП");

        for (String value : List.of("2026-09-24", "31-02-2026", "1-1-2026")) {
            assertTrue(dialog.handle(value).contains("Неверный формат"));
        }

        assertTrue(dialog.handle("29-02-2024").contains("количество баллов"));
    }

    // 5. неверные баллы не пускают дальше
    @Test
    void invalidScoreKeepsState() {
        dialog.handle("Иванов");
        dialog.handle("ООП");
        dialog.handle("24-09-2027");

        for (String value : List.of("abc", "-1", "2.1", "NaN")) {
            String answer = dialog.handle(value);
            assertTrue(answer.contains("формат") || answer.contains("от 0 до 2"));
        }

        assertTrue(dialog.handle("1,5").contains("Подтвердить"));
    }

    // 6. в подтверждении есть введённые данные
    @Test
    void summaryContainsEnteredData() {
        String summary = fillUntilApproving();

        assertTrue(summary.contains("Иванов, Петров"));
        assertTrue(summary.contains("ООП"));
        assertTrue(summary.contains("24-09-2027"));
        assertTrue(summary.contains("2.0"));
        assertTrue(summary.contains("Подтвердить"));
    }

    // 7. успешное создание
    @Test
    void yesCreatesSubmissionAndFinishes() {
        fillUntilApproving();

        String answer = dialog.handle("да");

        assertTrue(answer.contains("Успешно создана запись"));
        assertTrue(dialog.isFinished());
        assertEquals(1, storage.getAll().size());
        assertEquals(1, exporter.getExported().size());

        Submission created = storage.getAll().getFirst();
        assertEquals(1, created.id());
        assertEquals(2.0, created.score(), 0.0001);
    }

    // 8. отмена не создаёт запись
    @Test
    void noCancelsAndDoesNotCreate() {
        fillUntilApproving();

        String answer = dialog.handle("нет");

        assertEquals("Добавление отменено.", answer);
        assertTrue(dialog.isFinished());
        assertTrue(storage.getAll().isEmpty());
        assertTrue(exporter.getExported().isEmpty());
    }

    // 9. неверное подтверждение не закрывает диалог
    @Test
    void invalidApprovalKeepsDialog() {
        fillUntilApproving();

        assertTrue(dialog.handle("может быть").contains("да"));
        assertFalse(dialog.isFinished());
        assertTrue(storage.getAll().isEmpty());

        dialog.handle("Да");
        assertTrue(dialog.isFinished());
        assertEquals(1, storage.getAll().size());
    }

    // 10. запятая в балле принимается
    @Test
    void commaScoreIsAccepted() {
        dialog.handle("Иванов");
        dialog.handle("ООП");
        dialog.handle("24-09-2027");

        assertTrue(dialog.handle("1,5").contains("1.5"));
        dialog.handle("да");

        assertEquals(1.5, storage.getAll().getFirst().score(), 0.0001);
    }

    // 11. три попытки можно, четвёртая блокируется
    @Test
    void fourthAttemptIsRejected() {
        for (int i = 0; i < 3; i++) {
            SubmissionDialog next = new SubmissionDialog(new SubmissionService(storage, exporter));
            next.handle("Иванов, Петров");
            next.handle("ООП");
            next.handle("24-09-2027");
            next.handle("2");
            assertTrue(next.handle("да").contains("Успешно создана запись"));
        }
        assertEquals(3, storage.getAll().size());

        SubmissionDialog fourth = new SubmissionDialog(new SubmissionService(storage, exporter));
        fourth.handle("Иванов, Петров");
        String answer = fourth.handle("ООП");

        assertTrue(answer.contains("Использовано 3 попытки"));
        assertTrue(fourth.isFinished());
        assertEquals(3, storage.getAll().size());
    }
}
