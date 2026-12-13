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
            LOG.error("Console mode error: {}", exception.getMessage());
            System.out.println("[-] " + exception.getMessage());
        }
    }

    /** Последовательно просит у пользователя параметры и создаёт пароль. */
    private static void runDialog(Scanner scanner) {
        int length = SettingsValidator.parseLength(ask(scanner, "Длина: "));
        String language = ask(scanner, "Язык (en/ru/both): ");
        boolean upper = yes(ask(scanner, "Прописные (y/n): "));
        boolean lower = yes(ask(scanner, "Строчные (y/n): "));
        String digits = ask(scanner, "Цифры (пусто - нет): ").trim();
        boolean special = yes(ask(scanner, "Спецсимволы (y/n): "));

        long start = System.nanoTime();
        String password = new PasswordGenerator().generate(length, language, lower, upper, digits, special);
        double milliseconds = (System.nanoTime() - start) / 1_000_000.0;
        printResult(password, milliseconds);
    }

    /** Выводит вопрос и возвращает введённую пользователем строку. */
    private static String ask(Scanner scanner, String question) {
        System.out.print(question);
        return scanner.nextLine();
    }

    /** Проверяет положительный ответ пользователя. */
    private static boolean yes(String value) {
        return value.trim().equalsIgnoreCase("y") || value.trim().equalsIgnoreCase("д");
    }

    /** Выводит пароль или краткое сообщение для большой длины. */
    private static void printResult(String password, double milliseconds) {
        if (password.length() <= 200) {
            System.out.println("[+] " + password);
        } else {
            boolean copied = copyToClipboard(password);
            String message = copied ? "полный пароль в буфере обмена" : "полный пароль не скопирован";
            System.out.println("[+] " + password.substring(0, 32)
                    + "... (обрезано; " + message + ")");
        }
        System.out.printf(Locale.US, "[+] %.3f мс%n", milliseconds);
        LOG.info("Console generation: length={}, time={} ms", password.length(), milliseconds);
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