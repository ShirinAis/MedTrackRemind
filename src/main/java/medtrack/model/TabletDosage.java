package medtrack.model;

public class TabletDosage extends Dosage {
    public TabletDosage(double amount) { super(amount); }
    @Override public String type() { return "TABLET"; }
    @Override public String describe() { return amount + " таблетка ішу"; }
}
