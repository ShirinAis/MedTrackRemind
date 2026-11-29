package medtrack;

import medtrack.db.Database;
import medtrack.db.DrugRepository;
import medtrack.db.InteractionRepository;
import medtrack.db.ScheduleRepository;
import medtrack.model.Dosage;
import medtrack.model.DosageFactory;
import medtrack.model.Drug;
import medtrack.model.ScheduleEntry;
import medtrack.reminder.ConflictMonitor;
import medtrack.reminder.ConsoleNotifier;
import medtrack.reminder.ReminderService;

import java.time.LocalTime;
import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Database db = new Database("medtrack.db");
        DrugRepository drugs = new DrugRepository(db);
        InteractionRepository interactions = new InteractionRepository(db);
        ScheduleRepository schedule = new ScheduleRepository(db);

        ConsoleNotifier notifier = new ConsoleNotifier();
        ReminderService reminders = new ReminderService(schedule);
        ConflictMonitor monitor = new ConflictMonitor(interactions, schedule);
        reminders.addListener(notifier);
        monitor.addListener(notifier);
        reminders.start();
        monitor.start();

        Scanner in = new Scanner(System.in);
        while (true) {
            System.out.println("""

                === MedTrackRemind ===
                1. Дәрі қосу
                2. Үйлеспейтін жұп қосу
                3. Кестеге қосу
                4. Кестені көру
                5. Үйлеспейтін жұптар
                6. Кестедегі қайшылықтарды тексеру
                0. Шығу""");
            System.out.print("> ");
            if (!in.hasNextLine()) break;
            String choice = in.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> {
                        System.out.print("Аты: ");
                        String name = in.nextLine();
                        System.out.print("Түрі (таблетка/инъекция/тамшы): ");
                        String form = in.nextLine();
                        System.out.print("Доза (мг): ");
                        double mg = Double.parseDouble(in.nextLine());
                        drugs.save(new Drug.Builder().name(name).form(form).doseMg(mg).build());
                        System.out.println("Қосылды.");
                    }
                    case "2" -> {
                        System.out.print("1-дәрі: ");
                        String a = in.nextLine();
                        System.out.print("2-дәрі: ");
                        String b = in.nextLine();
                        interactions.addConflict(a, b);
                        System.out.println("Жұп базаға қосылды (монитор ~1 сек ішінде тексереді).");
                    }
                    case "3" -> {
                        System.out.print("Дәрі аты: ");
                        String name = in.nextLine();
                        System.out.print("Түрі (TABLET/INJECTION/DROPS): ");
                        String type = in.nextLine();
                        System.out.print("Мөлшер: ");
                        double amount = Double.parseDouble(in.nextLine());
                        System.out.print("Уақыты (HH:mm): ");
                        LocalTime time = LocalTime.parse(in.nextLine());
                        Dosage dosage = DosageFactory.create(type, amount);
                        schedule.add(name, dosage, time);
                        System.out.println("Кестеге қосылды.");
                    }
                    case "4" -> {
                        List<ScheduleEntry> all = schedule.findAll();
                        if (all.isEmpty()) System.out.println("Кесте бос.");
                        all.forEach(System.out::println);
                    }
                    case "5" -> interactions.findAll().forEach(
                            p -> System.out.println(p.a() + " + " + p.b()));
                    case "6" -> {
                        List<String> found = monitor.findScheduleConflicts();
                        if (found.isEmpty()) System.out.println("Қайшылық жоқ.");
                        else found.forEach(s -> System.out.println("ҚАЙШЫЛЫҚ: " + s));
                    }
                    case "0" -> {
                        reminders.stop();
                        monitor.stop();
                        return;
                    }
                    default -> System.out.println("Белгісіз таңдау.");
                }
            } catch (RuntimeException e) {
                System.out.println("Қате: " + e.getMessage());
            }
        }
    }
}
