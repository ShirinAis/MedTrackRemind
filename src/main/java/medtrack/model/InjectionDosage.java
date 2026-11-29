package medtrack.model;

public class InjectionDosage extends Dosage {
    public InjectionDosage(double amount) { super(amount); }
    @Override public String type() { return "INJECTION"; }
    @Override public String describe() { return amount + " мл инъекция жасау"; }
}
