package medtrack.reminder;

import medtrack.db.ScheduleRepository;
import medtrack.model.ScheduleEntry;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Фондық ағында кестені тексеріп, уақыты келгенде тыңдаушыларға хабарлайды (2-студент). */
public class ReminderService {
    private final ScheduleRepository schedule;
    private final List<ReminderListener> listeners = new CopyOnWriteArrayList<>();
    private final Set<String> fired = new HashSet<>();
    private ScheduledExecutorService executor;

    public ReminderService(ScheduleRepository schedule) { this.schedule = schedule; }

    public void addListener(ReminderListener l) { listeners.add(l); }

    public void start() {
        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "reminder-thread");
            t.setDaemon(true);
            return t;
        });
        executor.scheduleAtFixedRate(this::checkOnce, 1, 1, TimeUnit.SECONDS);
    }

    public void stop() {
        if (executor != null) executor.shutdownNow();
    }

    /** Қазіргі минутқа сәйкес келетін жазбаларды хабарлайды. Тестілеуге ашық. */
    public void checkOnce() {
        LocalTime now = LocalTime.now().truncatedTo(ChronoUnit.MINUTES);
        for (ScheduleEntry e : schedule.findAll()) {
            String key = LocalDate.now() + "#" + e.id() + "#" + e.time();
            if (e.time().truncatedTo(ChronoUnit.MINUTES).equals(now) && fired.add(key)) {
                listeners.forEach(l -> l.onReminder(e));
            }
        }
    }
}
