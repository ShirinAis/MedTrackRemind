package medtrack.model;

/** Базадағы түр кодынан Dosage объектісін жасайды. */
public final class DosageFactory {
    private DosageFactory() {}

    public static Dosage create(String type, double amount) {
        return switch (type.toUpperCase()) {
            case "TABLET" -> new TabletDosage(amount);
            case "INJECTION" -> new InjectionDosage(amount);
            case "DROPS" -> new DropsDosage(amount);
            default -> throw new IllegalArgumentException("Белгісіз дозалау түрі: " + type);
        };
    }
}
