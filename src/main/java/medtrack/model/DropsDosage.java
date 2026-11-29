package medtrack.model;

public class DropsDosage extends Dosage {
    public DropsDosage(double amount) { super(amount); }
    @Override public String type() { return "DROPS"; }
    @Override public String describe() { return amount + " тамшы тамызу"; }
}
