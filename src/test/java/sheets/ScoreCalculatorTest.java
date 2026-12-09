package sheets;

import org.junit.jupiter.api.Test;
import storage.Exercise;
import storage.Team;
import submission.Submission;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ScoreSummaryTest {

    // 1. Проверяем, что баллы за командную работу начисляются каждому участнику команды
    @Test
    void teamScoreIsAddedToEveryMember() {
        Exercise ex1 = new Exercise("ЛР1", LocalDate.of(2007, 11, 23));
        Exercise ex2 = new Exercise("ЛР2", LocalDate.of(2008, 11, 23));

        List<Submission> submissions = List.of(
                new Submission(1, new Team(List.of("Иванов", "Петров")), ex1, 2.0),
                new Submission(2, new Team(List.of("иванов")), ex2, 1.5)
        );

        List<String> roster = List.of("Петров", "Сидоров");

        List<StudentScore> result = ScoreCalculator.build(submissions, roster);

        // Петров набрал 2.0 (был в ЛР1)
        // Сидоров набрал 0.0 (есть в списке группы, но ничего не сдал)
        // Иванов набрал 3.5 (2.0 за ЛР1 + 1.5 за ЛР2, и добавлен, хотя его нет в ростере)
        assertEquals(List.of(
                new StudentScore("Петров", 2.0),
                new StudentScore("Сидоров", 0.0),
                new StudentScore("Иванов", 3.5)
        ), result);
    }

    // 2. Проверяем детерминированность: два одинаковых вызова возвращают идентичный результат
    @Test
    void sameCaseStaysTheSameWhenBuiltTwice() {
        Exercise ex = new Exercise("ЛР1", LocalDate.of(2026, 11, 23));
        List<Submission> submissions = List.of(
                new Submission(1, new Team(List.of("Иванов", "Петров")), ex, 2.0)
        );

        List<StudentScore> first = ScoreCalculator.build(submissions, List.of());
        List<StudentScore> second = ScoreCalculator.build(submissions, List.of());

        assertEquals(List.of(
                new StudentScore("Иванов", 2.0),
                new StudentScore("Петров", 2.0)
        ), first);
        assertEquals(first, second);
    }

    // 3. Одиночная сдача корректно считается
    @Test
    void singleSubmissionCountedCorrectly() {
        Exercise ex = new Exercise("ЛР1", LocalDate.of(2025, 11, 23));
        List<Submission> submissions = List.of(
                new Submission(1, new Team(List.of("Иванов")), ex, 2.0)
        );

        assertEquals(List.of(
                new StudentScore("Иванов", 2.0)
        ), ScoreCalculator.build(submissions, List.of()));
    }

    // 4. в сводку идёт последняя попытка, даже если она хуже предыдущей.
    @Test
    void lastAttemptWins() {
        Exercise ex = new Exercise("Игра", LocalDate.of(2026, 12, 20));
        List<Submission> submissions = List.of(
                new Submission(1, new Team(List.of("Кабаев")), ex, 0.5),
                new Submission(2, new Team(List.of("Кабаев")), ex, 1.5),
                new Submission(3, new Team(List.of("Кабаев")), ex, 1.0)
        );

        assertEquals(List.of(new StudentScore("Кабаев", 1.0)),
                ScoreCalculator.build(submissions, List.of()));
    }

    // 5. порядок фамилий не создаёт новую команду.
    @Test
    void teamOrderDoesNotMatter() {
        Exercise ex = new Exercise("Игра", LocalDate.of(2026, 12, 20));
        List<Submission> submissions = List.of(
                new Submission(1, new Team(List.of("Кабаев", "Иванов")), ex, 0.5),
                new Submission(2, new Team(List.of("Иванов", "Кабаев")), ex, 2.0)
        );

        assertEquals(List.of(
                new StudentScore("Кабаев", 2.0),
                new StudentScore("Иванов", 2.0)
        ), ScoreCalculator.build(submissions, List.of("Кабаев", "Иванов")));
    }

    // 6. Разные задачи складываются, попытки одной задачи - нет.
    @Test
    void differentTasksAreSummed() {
        Exercise game = new Exercise("Игра", LocalDate.of(2026, 12, 20));
        Exercise snake = new Exercise("Змейка", LocalDate.of(2026, 12, 27));
        List<Submission> submissions = List.of(
                new Submission(1, new Team(List.of("Кабаев")), game, 0.5),
                new Submission(2, new Team(List.of("Кабаев")), game, 1.0),
                new Submission(3, new Team(List.of("Кабаев")), snake, 2.0)
        );

        assertEquals(List.of(new StudentScore("Кабаев", 3.0)),
                ScoreCalculator.build(submissions, List.of()));
    }
}
