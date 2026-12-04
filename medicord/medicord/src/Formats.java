// LAYER: UI helper (non-visual) - turns model dates/times into the exact text the old tables showed.
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class Formats {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM dd, yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    private Formats() {}

    /** e.g. "Nov 20, 2026" */
    public static String date(LocalDate d) {
        return DATE.format(d);
    }

    /** e.g. "09:30 AM" */
    public static String time(LocalTime t) {
        return TIME.format(t);
    }
}
