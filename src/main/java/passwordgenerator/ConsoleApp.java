package passwordgenerator;

import java.awt.HeadlessException;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Locale;
import java.util.Scanner;

/** Реализует консольный диалог генерации пароля. */
public class ConsoleApp {
    private static final Logger LOG = LogManager.getLogger(ConsoleApp.class);

    /** Запускает диалог и обрабатывает ошибки ввода и завершения потока. */
    public static void run() {
        try {
            runDialog(new Scanner(System.in));
        } catch (Exception exception) {
            LOG.error("Console mode error: {}", exception.getMessage(), exception);
            System.out.println("[-] " + exception.getMessage());
            System.exit(1);
        }
    }

    /** Последовательно просит у пользователя параметры и создаёт пароль. */
    private static void runDialog(Scanner scanner) {
        int length = SettingsValidator.parseLength(ask(scanner, "Длина: "));
        String language = ask(scanner, "Язык (en/ru/both): ");
        boolean upper = parseYesNo(ask(scanner, "Прописные (y/n): "));
        boolean lower = parseYesNo(ask(scanner, "Строчные (y/n): "));
        String digits = ask(scanner, "Цифры (пусто - нет): ").trim();
        boolean special = parseYesNo(ask(scanner, "Спецсимволы (y/n): "));

        long start = System.nanoTime();
        String password = new PasswordGenerator().generate(length, language, lower, upper, digits, special);
        double milliseconds = (System.nanoTime() - start) / 1_000_000.0;
        boolean copied = isTooLong(password) && copyToClipboard(password);
        printResult(password, copied, milliseconds);
        LOG.info("Console generation: length={}, time={} ms", password.length(), milliseconds);
    }

    /** Выводит вопрос и возвращает введённую пользователем строку. */
    private static String ask(Scanner scanner, String question) {
        System.out.print(question);
        if (!scanner.hasNextLine()) {
            throw new IllegalStateException("Ввод прерван: получены не все параметры");
        }
        return scanner.nextLine();
    }

    /** Разбирает ответ да/нет и отклоняет любые другие значения. */
    private static boolean parseYesNo(String value) {
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "y", "yes", "д", "да" -> true;
            case "n", "no", "нет", "не", "н" -> false;
            default -> throw new IllegalArgumentException("Ответ должен быть y или n");
        };
    }

    /** Проверяет, слишком ли длинен пароль для вывода целиком. */
    private static boolean isTooLong(String password) {
        return password.length() > 200;
    }

    /** Выводит пароль или его начало, а также время генерации. */
    private static void printResult(String password, boolean copied, double milliseconds) {
        if (isTooLong(password)) {
            String message = copied ? "полный пароль в буфере обмена" : "полный пароль не скопирован";
            System.out.println("[+] " + password.substring(0, 32) + "... (обрезано; " + message + ")");
        } else {
            System.out.println("[+] " + password);
        }
        System.out.printf(Locale.US, "[+] %.3f мс%n", milliseconds);
    }

    /** Копирует текст в системный буфер обмена. */
    private static boolean copyToClipboard(String text) {
        try {
            Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
            clipboard.setContents(new StringSelection(text), null);
            return true;
        } catch (HeadlessException exception) {
            System.out.println("[!] Буфер обмена недоступен без графической среды");
        } catch (IllegalStateException exception) {
            System.out.println("[!] Буфер обмена занят, попробуйте ещё раз");
        }
        return false;
    }
}
