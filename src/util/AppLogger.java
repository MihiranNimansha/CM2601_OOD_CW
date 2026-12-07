package util;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// Writes short lines to a log file
public class AppLogger {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static String logFile = "data/rescue_log.txt";

    // Choose another log file (the tests use this one)
    public static synchronized void setLogFile(String path) {
        logFile = path;
    }

    public static void info(String message) {
        write("INFO", message);
    }

    public static void error(String message) {
        write("ERROR", message);
    }

    // synchronized, many threads can write at the same time
    private static synchronized void write(String level, String message) {
        String line = LocalDateTime.now().format(TIME) + " [" + level + "] "
                + String.valueOf(message).replace("\r", " ").replace("\n", " ").trim();
        try {
            File file = new File(logFile);
            File folder = file.getAbsoluteFile().getParentFile();
            if (folder != null) {
                folder.mkdirs();
            }
            try (FileWriter writer = new FileWriter(file, true)) {
                writer.write(line + System.lineSeparator());
            }
        } catch (IOException e) {
            // a problem with the log must never stop the program
        }
    }
}
