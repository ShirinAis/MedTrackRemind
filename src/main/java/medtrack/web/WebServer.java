package medtrack.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import medtrack.db.Database;
import medtrack.db.DrugRepository;
import medtrack.db.InteractionRepository;
import medtrack.db.ScheduleRepository;
import medtrack.model.DosageFactory;
import medtrack.model.Drug;
import medtrack.model.ScheduleEntry;
import medtrack.reminder.ConflictMonitor;
import medtrack.reminder.ReminderService;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Терминал мәзірінің веб нұсқасы: http://127.0.0.1:8765 */
public class WebServer {
    /** 8080 көбіне Docker-де бос емес; "localhost" IPv6 арқылы басқа серверге түсуі мүмкін, сондықтан 127.0.0.1. */
    private static final String HOST = "127.0.0.1";
    private static final int PORT = 8765;
    private static final Map<String, String> CONTENT_TYPES = Map.of(
            "html", "text/html; charset=utf-8",
            "css", "text/css; charset=utf-8",
            "js", "text/javascript; charset=utf-8");

    private final DrugRepository drugs;
    private final InteractionRepository interactions;
    private final ScheduleRepository schedule;
    private final ConflictMonitor monitor;
    private final WebNotifier notifier;

    WebServer(Database db) {
        drugs = new DrugRepository(db);
        interactions = new InteractionRepository(db);
        schedule = new ScheduleRepository(db);
        monitor = new ConflictMonitor(interactions, schedule);
        notifier = new WebNotifier();
    }

    public static void main(String[] args) throws IOException {
        WebServer app = new WebServer(new Database("medtrack.db"));
        app.start();
        System.out.println("MedTrackRemind: http://" + HOST + ":" + PORT);
    }

    void start() throws IOException {
        ReminderService reminders = new ReminderService(schedule);
        reminders.addListener(notifier);
        monitor.addListener(notifier);
        reminders.start();
        monitor.start();

        HttpServer server = HttpServer.create(new InetSocketAddress(HOST, PORT), 0);
        server.createContext("/api/", this::serveApi);
        server.createContext("/", this::serveStatic);
        server.start();
    }

    private void serveApi(HttpExchange ex) throws IOException {
        String route = ex.getRequestMethod() + " " + ex.getRequestURI().getPath();
        try {
            String body = switch (route) {
                case "GET /api/drugs" -> listDrugs();
                case "POST /api/drugs" -> addDrug(readForm(ex));
                case "GET /api/interactions" -> listInteractions();
                case "POST /api/interactions" -> addInteraction(readForm(ex));
                case "GET /api/schedule" -> listSchedule();
                case "POST /api/schedule" -> addScheduleEntry(readForm(ex));
                case "GET /api/conflicts" -> listScheduleConflicts();
                case "GET /api/events" -> listEvents(ex);
                default -> null;
            };
            if (body == null) send(ex, 404, "application/json", "{\"error\":\"Табылмады\"}");
            else send(ex, 200, "application/json", body);
        } catch (IllegalArgumentException | DateTimeParseException e) {
            send(ex, 400, "application/json", "{\"error\":" + quote(e.getMessage()) + "}");
        } catch (RuntimeException e) {
            send(ex, 500, "application/json", "{\"error\":" + quote("Сервер қатесі: " + e.getMessage()) + "}");
        }
    }

    private String listDrugs() {
        return drugs.findAll().stream()
                .map(d -> "{\"name\":" + quote(d.getName()) + ",\"form\":" + quote(d.getForm())
                        + ",\"doseMg\":" + d.getDoseMg() + "}")
                .collect(Collectors.joining(",", "[", "]"));
    }

    private String addDrug(Map<String, String> form) {
        drugs.save(new Drug.Builder().name(required(form, "name")).form(required(form, "form"))
                .doseMg(Double.parseDouble(required(form, "doseMg"))).build());
        return "{}";
    }

    private String listInteractions() {
        return interactions.findAll().stream()
                .map(p -> "{\"a\":" + quote(p.a()) + ",\"b\":" + quote(p.b()) + "}")
                .collect(Collectors.joining(",", "[", "]"));
    }

    private String addInteraction(Map<String, String> form) {
        String a = required(form, "a");
        String b = required(form, "b");
        if (a.trim().equalsIgnoreCase(b.trim())) throw new IllegalArgumentException("Екі түрлі дәрі таңдаңыз");
        interactions.addConflict(a, b);
        return "{}";
    }

    private String listSchedule() {
        return schedule.findAll().stream()
                .map(this::toJson)
                .collect(Collectors.joining(",", "[", "]"));
    }

    private String toJson(ScheduleEntry e) {
        return "{\"id\":" + e.id() + ",\"drug\":" + quote(e.drugName()) + ",\"type\":" + quote(e.dosage().type())
                + ",\"amount\":" + e.dosage().getAmount() + ",\"description\":" + quote(e.dosage().describe())
                + ",\"time\":" + quote(e.time().toString()) + "}";
    }

    private String addScheduleEntry(Map<String, String> form) {
        schedule.add(required(form, "name"),
                DosageFactory.create(required(form, "type"), Double.parseDouble(required(form, "amount"))),
                LocalTime.parse(required(form, "time")));
        return "{}";
    }

    private String listScheduleConflicts() {
        return monitor.findScheduleConflicts().stream()
                .map(WebServer::quote)
                .collect(Collectors.joining(",", "[", "]"));
    }

    private String listEvents(HttpExchange ex) {
        String query = ex.getRequestURI().getQuery();
        long after = query != null && query.startsWith("after=") ? Long.parseLong(query.substring(6)) : 0;
        List<WebNotifier.Event> events = notifier.findAfter(after);
        return events.stream()
                .map(e -> "{\"id\":" + e.id() + ",\"kind\":" + quote(e.kind().name())
                        + ",\"message\":" + quote(e.message()) + ",\"at\":" + quote(e.at().toString()) + "}")
                .collect(Collectors.joining(",", "[", "]"));
    }

    private void serveStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        if (path.contains("..")) {
            send(ex, 400, "text/plain", "Bad path");
            return;
        }
        try (InputStream in = WebServer.class.getResourceAsStream("/web" + path)) {
            if (in == null) {
                send(ex, 404, "text/plain", "Not found");
                return;
            }
            String ext = path.substring(path.lastIndexOf('.') + 1);
            send(ex, 200, CONTENT_TYPES.getOrDefault(ext, "application/octet-stream"), in.readAllBytes());
        }
    }

    private static Map<String, String> readForm(HttpExchange ex) throws IOException {
        String raw = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> form = new HashMap<>();
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            if (eq < 0) continue;
            form.put(URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8),
                    URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8));
        }
        return form;
    }

    private static String required(Map<String, String> form, String field) {
        String value = form.get(field);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Өріс толтырылмаған: " + field);
        return value.trim();
    }

    private static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : String.valueOf(s).toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        return sb.append('"').toString();
    }

    private static void send(HttpExchange ex, int status, String type, String body) throws IOException {
        send(ex, status, type.contains("charset") ? type : type + "; charset=utf-8",
                body.getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange ex, int status, String type, byte[] body) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.sendResponseHeaders(status, body.length);
        ex.getResponseBody().write(body);
        ex.close();
    }
}
