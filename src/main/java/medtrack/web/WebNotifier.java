package medtrack.web;

import medtrack.model.ScheduleEntry;
import medtrack.reminder.ReminderListener;

import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/** Observer: фондық ағындардың хабарларын браузер сұрап алғанша сақтайды. */
public class WebNotifier implements ReminderListener {

    public enum Kind { REMINDER, WARNING, DANGER }

    public record Event(long id, Kind kind, String message, LocalTime at) {}

    /** Браузер ~2 секунд сайын сұрайды: ескі хабарлар қайта керек емес. */
    private static final int CAPACITY = 200;

    private final Deque<Event> events = new ArrayDeque<>();
    private long lastId = 0;

    @Override
    public void onReminder(ScheduleEntry entry) {
        publish(Kind.REMINDER, entry.drugName() + ": " + entry.dosage().describe());
    }

    @Override
    public void onConflict(String message, boolean dangerous) {
        publish(dangerous ? Kind.DANGER : Kind.WARNING, message);
    }

    public synchronized List<Event> findAfter(long afterId) {
        return events.stream().filter(e -> e.id() > afterId).toList();
    }

    private synchronized void publish(Kind kind, String message) {
        events.addLast(new Event(++lastId, kind, message, LocalTime.now().truncatedTo(ChronoUnit.SECONDS)));
        if (events.size() > CAPACITY) events.removeFirst();
    }
}
