package medtrack.reminder;

import medtrack.db.InteractionRepository;
import medtrack.db.ScheduleRepository;
import medtrack.graph.InteractionGraph;
import medtrack.model.Drug;
import medtrack.model.ScheduleEntry;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Базаға жаңа үйлеспейтін жұп қосылса, фондық ағын оны бірден тауып, дабыл береді.
 * Қорғау сценарийі: оқытушы базаға жаңа жұп қосады -> ~1 секундта дабыл.
 */
public class ConflictMonitor {
    private final InteractionRepository interactions;
    private final ScheduleRepository schedule;
    private final InteractionGraph graph = new InteractionGraph();
    private final List<ReminderListener> listeners = new CopyOnWriteArrayList<>();
    private volatile long lastId = 0;
    private ScheduledExecutorService executor;

    public ConflictMonitor(InteractionRepository interactions, ScheduleRepository schedule) {
        this.interactions = interactions;
        this.schedule = schedule;
        // бастапқы жүктеу: бар қайшылықтар графқа түседі, дабыл берілмейді
        for (InteractionRepository.Pair p : interactions.findAll()) {
            graph.addConflict(Drug.ofName(p.a()), Drug.ofName(p.b()));
            lastId = Math.max(lastId, p.id());
        }
    }

    public InteractionGraph getGraph() { return graph; }

    public void addListener(ReminderListener l) { listeners.add(l); }

    public void start() {
        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "conflict-monitor");
            t.setDaemon(true);
            return t;
        });
        executor.scheduleAtFixedRate(this::checkOnce, 1, 1, TimeUnit.SECONDS);
    }

    public void stop() {
        if (executor != null) executor.shutdownNow();
    }

    /** Жаңа жұптарды тексереді. Тестілеуге ашық. */
    public synchronized void checkOnce() {
        try {
            List<InteractionRepository.Pair> fresh = interactions.findAfter(lastId);
            if (fresh.isEmpty()) return;

            Set<String> scheduled = schedule.findAll().stream()
                    .map(ScheduleEntry::drugName)
                    .map(String::toLowerCase)
                    .collect(Collectors.toSet());

            for (InteractionRepository.Pair p : fresh) {
                graph.addConflict(Drug.ofName(p.a()), Drug.ofName(p.b()));
                lastId = Math.max(lastId, p.id());
                boolean dangerous = scheduled.contains(p.a().toLowerCase())
                        && scheduled.contains(p.b().toLowerCase());
                String msg = dangerous
                        ? p.a() + " және " + p.b() + " бір кестеде тұр және бір-біріне үйлеспейді!"
                        : "Базаға жаңа қайшылық қосылды: " + p.a() + " + " + p.b();
                listeners.forEach(l -> l.onConflict(msg, dangerous));
            }
        } catch (RuntimeException e) {
            System.err.println("Мониторинг қатесі: " + e.getMessage());
        }
    }

    /** Кестедегі дәрілер арасындағы барлық қайшылықтар. Stream/Lambda қолданылады. */
    public List<String> findScheduleConflicts() {
        List<String> names = schedule.findAll().stream()
                .map(ScheduleEntry::drugName).distinct().collect(Collectors.toList());
        return names.stream()
                .flatMap(a -> names.stream()
                        .filter(b -> a.compareTo(b) < 0)
                        .filter(b -> graph.hasConflict(Drug.ofName(a), Drug.ofName(b)))
                        .map(b -> a + " + " + b))
                .collect(Collectors.toList());
    }
}
