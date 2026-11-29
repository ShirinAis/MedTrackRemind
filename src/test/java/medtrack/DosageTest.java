package medtrack;

import medtrack.model.*;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DosageTest {
    @Test
    void polymorphicDescribe() {
        List<Dosage> list = List.of(new TabletDosage(2), new InjectionDosage(1.5), new DropsDosage(5));
        assertTrue(list.get(0).describe().contains("таблетка"));
        assertTrue(list.get(1).describe().contains("инъекция"));
        assertTrue(list.get(2).describe().contains("тамшы"));
    }

    @Test
    void factoryCreatesRightType() {
        assertInstanceOf(DropsDosage.class, DosageFactory.create("drops", 3));
    }

    @Test
    void factoryRejectsUnknownType() {
        assertThrows(IllegalArgumentException.class, () -> DosageFactory.create("SYRUP", 1));
    }

    @Test
    void rejectsNonPositiveAmount() {
        assertThrows(IllegalArgumentException.class, () -> new TabletDosage(0));
    }
}
