package console;

import java.util.Optional;
import java.util.Scanner;

public class ChoiceMode {
    private static final Scanner scanner = new Scanner(System.in);

    public static ModeOption choiceMode() {
        while (true) {
            printMode();
            String choice = scanner.nextLine();
            Optional<ModeOption> selected = ModeOption.fromCode(choice);

            if (selected.isEmpty()) {
                System.out.println("Неизвестная команда.\n");
                continue;
            }

            return selected.get();
        }
    }

    // выбор режима работы
    private static void printMode() {
        for (ModeOption option : ModeOption.values()) {
            System.out.println(option.getCode() + " - " + option.getLabel());
        }
        System.out.print("Введите команду: ");
    }
}
