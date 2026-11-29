package medtrack;

import medtrack.db.*;
import medtrack.model.ScheduleEntry;
import medtrack.model.TabletDosage;
import medtrack.reminder.ConflictMonitor;
import medtrack.reminder.ReminderListener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConflictMonitorTest {
    @TempDir Path dir;
    InteractionRepository interactions;
    ScheduleRepository schedule;
    ConflictMonitor monitor;
    List<String> alerts = new ArrayList<>();
    List<Boolean> dangerFlags = new ArrayList<>();

    @BeforeEach
    void setUp() {
        Database db = new Database(dir.resolve("t.db").toString());
        interactions = new InteractionRepository(db);
        schedule = new ScheduleRepository(db);
        monitor = new ConflictMonitor(interactions, schedule);
        monitor.addListener(new ReminderListener() {
            public void onReminder(ScheduleEntry e) {}
            public void onConflict(String m, boolean dangerous) { alerts.add(m); dangerFlags.add(dangerous); }
        });
    }

    @Test
    void newPairTriggersAlert() {
        interactions.addConflict("a", "b");
        monitor.checkOnce();
        assertEquals(1, alerts.size());
    }

    @Test
    void pairAlertedOnlyOnce() {
        interactions.addConflict("a", "b");
        monitor.checkOnce();
        monitor.checkOnce();
        assertEquals(1, alerts.size());
    }

    @Test
    void dangerousWhenBothScheduled() {
        schedule.add("a", new TabletDosage(1), LocalTime.of(8, 0));
        schedule.add("b", new TabletDosage(1), LocalTime.of(9, 0));
        interactions.addConflict("a", "b");
        monitor.checkOnce();
        assertTrue(dangerFlags.get(0));
        assertEquals(List.of("a + b"), monitor.findScheduleConflicts());
    }

    @Test
    void notDangerousWhenNotScheduled() {
        interactions.addConflict("x", "y");
        monitor.checkOnce();
        assertFalse(dangerFlags.get(0));
    }
}
