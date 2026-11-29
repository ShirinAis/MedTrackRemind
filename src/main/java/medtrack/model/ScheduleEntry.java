package medtrack.model;

import java.time.LocalTime;

/** Кестедегі бір жазба: қай дәрі, қандай дозамен, қай уақытта. */
public record ScheduleEntry(long id, String drugName, Dosage dosage, LocalTime time) {
    @Override
    public String toString() {
        return String.format("%s  %s  (%s)", time, drugName, dosage.describe());
    }
}
