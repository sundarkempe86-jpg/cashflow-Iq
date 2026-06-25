package com.expenseiq.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.expenseiq.dao.*;
import com.expenseiq.model.Transaction;
import com.expenseiq.model.User;
import com.expenseiq.service.*;
import com.expenseiq.util.PasswordUtil;

import java.io.*;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.Executors;

public class ApiServer {

    private final UserDAO userDAO               = new UserDAOImpl();
    private final TransactionDAO txDAO          = new TransactionDAOImpl();
    private final BudgetDAO budgetDAO           = new BudgetDAOImpl();
    private final AnalyticsDAOImpl analyticsDAO = new AnalyticsDAOImpl();
    private final ReminderDAOImpl reminderDAO   = new ReminderDAOImpl();
    private final SecurityScannerService scanner          = new SecurityScannerService();
    private final FinancialAnalyticsService analytics     = new FinancialAnalyticsService(txDAO, budgetDAO);
    private final JwtService jwt                          = new JwtService();
    private final AIAdvisorService aiService              = new AIAdvisorService();
    private final PdfReportService pdfService             = new PdfReportService();
    private final ObjectMapper mapper                     = new ObjectMapper();

    public void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // Auth (public)
        server.createContext("/api/auth/register", this::handleRegister);
        server.createContext("/api/auth/login",    this::handleLogin);

        // Protected
        server.createContext("/api/analytics/summary",  this::handleSummary);
        server.createContext("/api/analytics/timeseries", this::handleTimeSeries);
        server.createContext("/api/transactions",        this::handleTransactions);
        server.createContext("/api/security/scan",       this::handleScan);
        server.createContext("/api/ai/parse",            this::handleAiParse);
        server.createContext("/api/ai/advisory",         this::handleAiAdvisory);
        server.createContext("/api/v1/reports/download", this::handlePdfDownload);
        server.createContext("/api/reminders",           this::handleReminders);

        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        System.out.println("ExpenseIQ API v2 running on http://localhost:" + port);
    }

    // ── AUTH ──────────────────────────────────────────────────────────────────

    private void handleRegister(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        addCors(ex);
        if (!ex.getRequestMethod().equals("POST")) { ex.sendResponseHeaders(405, -1); return; }
        String body = readBody(ex);
        String username = extract(body, "username");
        String email    = extract(body, "email");
        String password = extract(body, "password");

        if (username.isBlank() || email.isBlank() || password.isBlank()) {
            respond(ex, 400, "{\"error\":\"All fields required\"}"); return;
        }
        if (userDAO.findByUsername(username).isPresent()) {
            respond(ex, 409, "{\"error\":\"Username already exists\"}"); return;
        }
        User user = new User(0, username, PasswordUtil.hash(password), email, "USER");
        userDAO.insert(user);
        String token = jwt.generate(user.getUserId(), username, "USER");
        respond(ex, 201, "{\"token\":\"" + token + "\",\"userId\":" + user.getUserId() +
            ",\"username\":\"" + username + "\"}");
    }

    private void handleLogin(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        addCors(ex);
        if (!ex.getRequestMethod().equals("POST")) { ex.sendResponseHeaders(405, -1); return; }
        String body = readBody(ex);
        String username = extract(body, "username");
        String password = extract(body, "password");

        Optional<User> opt = userDAO.findByUsername(username);
        if (opt.isEmpty() || !PasswordUtil.verify(password, opt.get().getPasswordHash())) {
            respond(ex, 401, "{\"error\":\"Invalid credentials\"}"); return;
        }
        User user = opt.get();
        String token = jwt.generate(user.getUserId(), username, user.getRole());
        respond(ex, 200, "{\"token\":\"" + token + "\",\"userId\":" + user.getUserId() +
            ",\"username\":\"" + username + "\",\"role\":\"" + user.getRole() + "\"}");
    }

    // ── ANALYTICS ─────────────────────────────────────────────────────────────

    private void handleSummary(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        addCors(ex);
        int userId = authUserId(ex); if (userId < 0) return;

        List<BigDecimal> cumul   = analytics.cumulativeNetBalance(userId);
        Map<String, BigDecimal> catPct = analytics.categoryPercentages(userId);

        StringBuilder sb = new StringBuilder("{");
        sb.append("\"totalCredited\":").append(analytics.totalCredited(userId)).append(",");
        sb.append("\"totalDebited\":").append(analytics.totalDebited(userId)).append(",");
        sb.append("\"netBalance\":").append(analytics.netBalance(userId)).append(",");
        sb.append("\"flaggedCount\":").append(analytics.countFlagged(userId)).append(",");
        sb.append("\"cumulativeBalance\":[");
        for (int i = 0; i < cumul.size(); i++) { if (i > 0) sb.append(","); sb.append(cumul.get(i)); }
        sb.append("],\"categoryPercentages\":{");
        boolean first = true;
        for (Map.Entry<String, BigDecimal> e : catPct.entrySet()) {
            if (!first) sb.append(",");
            sb.append("\"").append(e.getKey()).append("\":").append(e.getValue());
            first = false;
        }
        sb.append("}}");
        respond(ex, 200, sb.toString());
    }

    // GET /api/analytics/timeseries?userId=1&range=week
    private void handleTimeSeries(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        addCors(ex);
        int userId = authUserId(ex); if (userId < 0) return;

        String range = parseParam(ex.getRequestURI().getQuery(), "range", "week");
        List<Map<String, Object>> data = switch (range) {
            case "day"   -> analyticsDAO.aggregateDay(userId);
            case "month" -> analyticsDAO.aggregateMonth(userId);
            case "year"  -> analyticsDAO.aggregateYear(userId);
            default      -> analyticsDAO.aggregateWeek(userId);
        };
        respond(ex, 200, mapper.writeValueAsString(data));
    }

    // ── TRANSACTIONS ──────────────────────────────────────────────────────────

    private void handleTransactions(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        addCors(ex);
        int userId = authUserId(ex); if (userId < 0) return;

        if (ex.getRequestMethod().equals("GET")) {
            List<Transaction> list = txDAO.findByUserId(userId);
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) { if (i > 0) sb.append(","); sb.append(toJson(list.get(i))); }
            respond(ex, 200, sb.append("]").toString());

        } else if (ex.getRequestMethod().equals("POST")) {
            String body = readBody(ex);
            Transaction t = parseTransaction(body, userId);
            scanner.scanTransactionText(t);
            txDAO.insert(t);
            respond(ex, 201, toJson(t));
        } else {
            ex.sendResponseHeaders(405, -1);
        }
    }

    // ── SECURITY SCAN ─────────────────────────────────────────────────────────

    private void handleScan(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        addCors(ex);
        String body = readBody(ex);
        String desc = extract(body, "description");
        Transaction tmp = new Transaction(); tmp.setDescription(desc);
        scanner.scanTransactionText(tmp);
        String threat = tmp.getThreatDetails() == null ? "null" : "\"" + esc(tmp.getThreatDetails()) + "\"";
        respond(ex, 200, "{\"status\":\"" + tmp.getSecurityStatus() + "\",\"threatDetails\":" + threat + "}");
    }

    // ── AI ENDPOINTS ──────────────────────────────────────────────────────────

    // POST /api/ai/parse  body: {"text":"Spent 350 on pizza yesterday"}
    private void handleAiParse(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        addCors(ex);
        int userId = authUserId(ex); if (userId < 0) return;
        String body = readBody(ex);
        String text = extract(body, "text");
        Transaction t = aiService.parseNaturalLanguage(text, userId);
        if (t == null) {
            respond(ex, 422, "{\"error\":\"Could not parse. Please enter manually.\"}");
        } else {
            scanner.scanTransactionText(t);
            respond(ex, 200, toJson(t));
        }
    }

    // GET /api/ai/advisory?userId=1
    private void handleAiAdvisory(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        addCors(ex);
        int userId = authUserId(ex); if (userId < 0) return;
        Map<String, BigDecimal> catPct = analytics.categoryPercentages(userId);
        Map<String, Double> pctDoubles = new LinkedHashMap<>();
        catPct.forEach((k, v) -> pctDoubles.put(k, v.doubleValue()));
        double net = analytics.netBalance(userId).doubleValue();
        String advisory = aiService.getFinancialAdvisory(pctDoubles, net);
        respond(ex, 200, "{\"advisory\":" + mapper.writeValueAsString(advisory) + "}");
    }

    // ── PDF REPORT ────────────────────────────────────────────────────────────

    // GET /api/v1/reports/download?from=2024-01-01&to=2024-12-31
    private void handlePdfDownload(HttpExchange ex) throws IOException {
        if ("OPTIONS".equals(ex.getRequestMethod())) {
            ex.getResponseHeaders().set("Access-Control-Allow-Origin",  "*");
            ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET,OPTIONS");
            ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type,Authorization");
            ex.sendResponseHeaders(204, -1); return;
        }
        // Set CORS before anything else so browser can read the response
        ex.getResponseHeaders().set("Access-Control-Allow-Origin",  "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type,Authorization");

        int userId = authUserId(ex); if (userId < 0) return;

        String query = ex.getRequestURI().getQuery();
        LocalDate from = LocalDate.parse(parseParam(query, "from", LocalDate.now().withDayOfMonth(1).toString()));
        LocalDate to   = LocalDate.parse(parseParam(query, "to",   LocalDate.now().toString()));

        User user = userDAO.findById(userId).orElseThrow();
        List<Transaction> txList = txDAO.findByUserId(userId).stream()
            .filter(t -> !t.getTransactionDate().isBefore(from) && !t.getTransactionDate().isAfter(to))
            .toList();

        byte[] pdf = pdfService.generate(user, txList, from, to);

        ex.getResponseHeaders().set("Content-Type", "application/pdf");
        ex.getResponseHeaders().set("Content-Disposition",
            "attachment; filename=\"ExpenseIQ_Statement_" + from + "_" + to + ".pdf\"");
        ex.sendResponseHeaders(200, pdf.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(pdf); }
    }

    // GET /api/reminders  |  POST /api/reminders  |  POST /api/reminders/settle/{id}  |  DELETE /api/reminders/{id}
    private void handleReminders(HttpExchange ex) throws IOException {
        if (handleOptions(ex)) return;
        addCors(ex);
        int userId = authUserId(ex); if (userId < 0) return;

        String path   = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();

        // POST /api/reminders/settle/123
        if (method.equals("POST") && path.contains("/settle/")) {
            int id = Integer.parseInt(path.substring(path.lastIndexOf('/') + 1));
            reminderDAO.settle(id);
            respond(ex, 200, "{\"ok\":true}"); return;
        }
        // DELETE /api/reminders/123
        if (method.equals("DELETE") && path.matches(".*/reminders/\\d+")) {
            int id = Integer.parseInt(path.substring(path.lastIndexOf('/') + 1));
            reminderDAO.delete(id);
            respond(ex, 200, "{\"ok\":true}"); return;
        }
        // GET — list all
        if (method.equals("GET")) {
            List<com.expenseiq.model.Reminder> list = reminderDAO.findByUserId(userId);
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(",");
                sb.append(reminderToJson(list.get(i)));
            }
            respond(ex, 200, sb.append("]").toString()); return;
        }
        // POST — create
        if (method.equals("POST")) {
            String body = readBody(ex);
            com.expenseiq.model.Reminder r = new com.expenseiq.model.Reminder();
            r.setUserId(userId);
            r.setPersonName(extract(body, "personName"));
            r.setAmount(new BigDecimal(extract(body, "amount")));
            r.setDirection(extract(body, "direction"));
            r.setNote(extract(body, "note"));
            String dd = extract(body, "dueDate");
            r.setDueDate(dd.isBlank() ? null : LocalDate.parse(dd));
            reminderDAO.insert(r);
            respond(ex, 201, reminderToJson(r)); return;
        }
        ex.sendResponseHeaders(405, -1);
    }

    private String reminderToJson(com.expenseiq.model.Reminder r) {
        return "{" +
            "\"reminderId\":"  + r.getReminderId()  + "," +
            "\"personName\":\"" + esc(r.getPersonName()) + "\"," +
            "\"amount\":"      + r.getAmount()      + "," +
            "\"direction\":\"" + r.getDirection()   + "\"," +
            "\"note\":\""      + esc(r.getNote() == null ? "" : r.getNote()) + "\"," +
            "\"dueDate\":\""   + (r.getDueDate() != null ? r.getDueDate() : "") + "\"," +
            "\"settled\":"     + r.isSettled() +
            "}";
    }

    // ── HELPERS ───────────────────────────────────────────────────────────────

    private boolean handleOptions(HttpExchange ex) throws IOException {
        addCors(ex);
        if ("OPTIONS".equals(ex.getRequestMethod())) { ex.sendResponseHeaders(204, -1); return true; }
        return false;
    }

    private void addCors(HttpExchange ex) {
        ex.getResponseHeaders().set("Access-Control-Allow-Origin",  "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET,POST,OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type,Authorization");
        ex.getResponseHeaders().set("Content-Type", "application/json");
    }

    private void respond(HttpExchange ex, int code, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        ex.sendResponseHeaders(code, bytes.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(bytes); }
    }

    /** Extracts Bearer token, validates it, returns userId or sends 401. */
    private int authUserId(HttpExchange ex) throws IOException {
        String auth = ex.getRequestHeaders().getFirst("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            respond(ex, 401, "{\"error\":\"Missing token\"}"); return -1;
        }
        String token = auth.substring(7);
        if (!jwt.isValid(token)) {
            respond(ex, 401, "{\"error\":\"Invalid or expired token\"}"); return -1;
        }
        return jwt.extractUserId(token);
    }

    private String readBody(HttpExchange ex) throws IOException {
        return new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private String parseParam(String query, String key, String def) {
        if (query == null) return def;
        for (String p : query.split("&")) {
            if (p.startsWith(key + "=")) return p.substring(key.length() + 1);
        }
        return def;
    }

    private int parseUserId(String query) {
        return Integer.parseInt(parseParam(query, "userId", "1"));
    }

    private String toJson(Transaction t) {
        return "{" +
            "\"transactionId\":"   + t.getTransactionId()  + "," +
            "\"userId\":"          + t.getUserId()          + "," +
            "\"type\":\""          + t.getType()            + "\"," +
            "\"amount\":"          + t.getAmount()          + "," +
            "\"category\":\""      + esc(t.getCategory())   + "\"," +
            "\"description\":\""   + esc(t.getDescription())+ "\"," +
            "\"securityStatus\":\"" + t.getSecurityStatus() + "\"," +
            "\"threatDetails\":"   + (t.getThreatDetails() == null ? "null" : "\"" + esc(t.getThreatDetails()) + "\"") + "," +
            "\"transactionDate\":\"" + t.getTransactionDate() + "\"" +
            "}";
    }

    private String esc(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
    }

    private Transaction parseTransaction(String json, int userId) {
        Transaction t = new Transaction();
        t.setUserId(userId);
        t.setType(extract(json, "type"));
        t.setAmount(new BigDecimal(extract(json, "amount")));
        t.setCategory(extract(json, "category"));
        t.setDescription(extract(json, "description"));
        String dateStr = extract(json, "transactionDate");
        t.setTransactionDate(dateStr.isBlank() ? LocalDate.now() : LocalDate.parse(dateStr));
        return t;
    }

    private String extract(String json, String key) {
        String search = "\"" + key + "\"";
        int idx = json.indexOf(search); if (idx < 0) return "";
        int colon = json.indexOf(':', idx) + 1;
        while (colon < json.length() && json.charAt(colon) == ' ') colon++;
        if (colon < json.length() && json.charAt(colon) == '"') {
            int end = colon + 1;
            while (end < json.length() && !(json.charAt(end) == '"' && json.charAt(end - 1) != '\\')) end++;
            return json.substring(colon + 1, end);
        }
        int end = colon;
        while (end < json.length() && ",}".indexOf(json.charAt(end)) < 0) end++;
        return json.substring(colon, end).trim();
    }
}
