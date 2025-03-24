import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Utility class for timestamp formatting
 */
public class TimestampFormatter {
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    public static String getCurrentTimestamp() {
        return LocalDateTime.now().format(formatter);
    }
    
    public static String formatWithTimestamp(String message) {
        return "[" + getCurrentTimestamp() + "] " + message;
    }
}