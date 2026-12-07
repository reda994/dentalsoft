package ma.dentalsoft.shared.consoleLog;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class ConsoleLogger {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private ConsoleLogger() {}

    public static void info(String msg) {
        System.out.println("[INFO] [" + LocalDateTime.now().format(FMT) + "] " + msg);
    }

    public static void warn(String msg) {
        System.out.println("[WARN] [" + LocalDateTime.now().format(FMT) + "] " + msg);
    }

    public static void error(String msg) {
        System.err.println("[ERROR] [" + LocalDateTime.now().format(FMT) + "] " + msg);
    }
}
