package medtrack.model;

/** Дозалау түрінің абстракт класы: әр түрі өзінше сипатталады (2-студент, полиморфизм). */
public abstract class Dosage {
    protected final double amount;

    protected Dosage(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("Мөлшер оң болуы керек");
        this.amount = amount;
    }

    public double getAmount() { return amount; }

    /** Базада сақталатын түр коды. */
    public abstract String type();

    /** Қолданушыға көрсетілетін сипаттама. */
    public abstract String describe();
}
