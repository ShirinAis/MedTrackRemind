package medtrack.reminder;

import medtrack.model.ScheduleEntry;

/** Observer интерфейсі (2-студент). */
public interface ReminderListener {
    /** Дәрі қабылдайтын уақыт келгенде. */
    void onReminder(ScheduleEntry entry);

    /** Үйлеспейтін дәрілер табылғанда (dangerous = екеуі де кестеде тұр). */
    void onConflict(String message, boolean dangerous);
}
