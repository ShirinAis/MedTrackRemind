package medtrack.reminder;

import medtrack.model.ScheduleEntry;

public class ConsoleNotifier implements ReminderListener {
    @Override
    public void onReminder(ScheduleEntry entry) {
        System.out.println("\n[ЕСКЕ САЛУ] Дәрі қабылдау уақыты: " + entry);
    }

    @Override
    public void onConflict(String message, boolean dangerous) {
        System.out.println("\n" + (dangerous ? "[!!! ДАБЫЛ] " : "[ЕСКЕРТУ] ") + message);
    }
}
