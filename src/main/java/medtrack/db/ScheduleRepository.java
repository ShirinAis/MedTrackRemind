package medtrack.db;

import medtrack.model.Dosage;
import medtrack.model.DosageFactory;
import medtrack.model.ScheduleEntry;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Дәрі қабылдау кестесі (2-студент). */
public class ScheduleRepository {
    private final Database db;

    public ScheduleRepository(Database db) { this.db = db; }

    public void add(String drugName, Dosage dosage, LocalTime time) {
        String sql = "INSERT INTO schedule(drug_name, dosage_type, amount, time) VALUES(?, ?, ?, ?)";
        try (Connection c = db.connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, drugName.trim().toLowerCase());
            ps.setString(2, dosage.type());
            ps.setDouble(3, dosage.getAmount());
            ps.setString(4, time.toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public List<ScheduleEntry> findAll() {
        String sql = "SELECT id, drug_name, dosage_type, amount, time FROM schedule ORDER BY time";
        List<ScheduleEntry> list = new ArrayList<>();
        try (Connection c = db.connect();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new ScheduleEntry(rs.getLong(1), rs.getString(2),
                        DosageFactory.create(rs.getString(3), rs.getDouble(4)),
                        LocalTime.parse(rs.getString(5))));
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return list;
    }
}
