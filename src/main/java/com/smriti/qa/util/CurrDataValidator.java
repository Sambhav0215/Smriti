package com.smriti.qa.util;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.io.BufferedReader;

/**
 * Downloaded "Current based" CSV ko ClickHouse ke energy tables se compare karta hai.
 * Mismatch ki ginti return karta hai, aur downloads folder me validation_mismatches.<datetime>.csv me likhta hai.
 */
public class CurrDataValidator {

    private static final int BATCH = 2000;
    static final List<String> COLS = new ArrayList<>();
    static {
        COLS.add("EXISTS_IN_MASTER");
        COLS.add("SOLOR_TAG");
        COLS.add("RDATE");
        for (int i = 1; i <= 8; i++) COLS.add("CURR_TOD" + i + "_KVAH");
        for (int i = 1; i <= 8; i++) COLS.add("CURR_TOD" + i + "_KWH");
        COLS.addAll(Arrays.asList("KVAH_I", "KVAH_E", "KWH_I", "KWH_E", "KVA", "KW"));
    }

    /**
     * mmyyyy example: "102026" (10th month 2026)
     * baseUrl example: "http://40.64.60.141:8124"  (ClickHouse HTTP port, koi JDBC driver nahi chahiye)
     */
    public static int validate(File csv, String mmyyyy, String baseUrl, String user, String password,
                               String energyDb, String masterDb,
                               String pgHostPort, String pgDb, String pgUser, String pgPass) throws Exception {
        return run(csv, mmyyyy, baseUrl, user, password, energyDb, masterDb, pgHostPort, pgDb, pgUser, pgPass,
                "expected_curr.sql", "validation_mismatches");
    }

    /** History based download CSV ki validation (expected_hist.sql: sirf H1 row, fallback nahi). */
    public static int validateHistory(File csv, String mmyyyy, String baseUrl, String user, String password,
                                      String energyDb, String masterDb,
                                      String pgHostPort, String pgDb, String pgUser, String pgPass) throws Exception {
        return run(csv, mmyyyy, baseUrl, user, password, energyDb, masterDb, pgHostPort, pgDb, pgUser, pgPass,
                "expected_hist.sql", "validation_mismatches_history");
    }

    private static int run(File csv, String mmyyyy, String baseUrl, String user, String password,
                           String energyDb, String masterDb,
                           String pgHostPort, String pgDb, String pgUser, String pgPass,
                           String sqlFile, String outPrefix) throws Exception {
        int month = Integer.parseInt(mmyyyy.substring(0, 2));
        int year = Integer.parseInt(mmyyyy.substring(2));
        LocalDate from = LocalDate.of(year, month, 1);
        LocalDate to = from.withDayOfMonth(from.lengthOfMonth());

        List<Map<String, String>> rows = readCsv(csv);
        // History CSV me columns H1_ prefix ke saath hon (H1_TOD1_KVAH, H1_KVAH_I ...) to unhe wahi naam de do jo hum compare karte hain
        for (Map<String, String> r : rows) {
            for (String k : new ArrayList<>(r.keySet())) {
                if (k.startsWith("H1_")) {
                    String a = k.substring(3);
                    if (a.startsWith("TOD")) a = "CURR_" + a;
                    r.putIfAbsent(a, r.get(k));
                }
            }
        }
        List<String> cols = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        Set<String> header = rows.isEmpty() ? new HashSet<>() : rows.get(0).keySet();
        for (String c : COLS) (header.contains(c) ? cols : skipped).add(c);
        if (!skipped.isEmpty()) System.out.println("CSV me ye columns nahi mile, inka check nahi hua: " + skipped);
        Set<String> meterSet = new LinkedHashSet<>();
        for (Map<String, String> r : rows) meterSet.add(r.get("METER_ID"));
        List<String> meters = new ArrayList<>(meterSet);
        System.out.println("CSV rows: " + rows.size() + ", unique meters: " + meters.size());

        String sqlTemplate = new String(Files.readAllBytes(
                Paths.get(System.getProperty("user.dir"), "src", "test", "resources", sqlFile)),
                StandardCharsets.UTF_8);

        // 1) DB se expected values (meter wise)
        Map<String, Map<String, String>> expected = new HashMap<>();
        for (int i = 0; i < meters.size(); i += BATCH) {
            List<String> part = meters.subList(i, Math.min(i + BATCH, meters.size()));
            String sql = sqlTemplate
                    .replace("{{DB}}", energyDb)
                    .replace("{{MDB}}", masterDb)
                    .replace("{{MMYYYY}}", mmyyyy)
                    .replace("{{YYYYMM}}", String.format("%04d%02d", year, month))
                    .replace("{{MM}}", String.format("%02d", month))
                    .replace("{{YYYY}}", String.valueOf(year))
                    .replace("{{PGHOST}}", sq(pgHostPort))
                    .replace("{{PGDB}}", sq(pgDb))
                    .replace("{{PGUSER}}", sq(pgUser))
                    .replace("{{PGPASS}}", sq(pgPass))
                    .replace("{{FROM}}", from.toString())
                    .replace("{{TO}}", to.toString())
                    .replace("{{METERS}}", inList(part));
            for (Map<String, String> m : query(baseUrl, user, password, energyDb, sql)) {
                expected.put(m.get("METER_ID"), m);
            }
            System.out.println("DB batch done: " + Math.min(i + BATCH, meters.size()) + " / " + meters.size());
        }

        // 2) Har CSV row compare
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy_MM_dd_HH_mm_ss"));
        File out = new File(System.getProperty("user.dir") + File.separator + "downloads",
                outPrefix + "." + stamp + ".csv");
        out.getParentFile().mkdirs();
        int bad = 0;
        int badRows = 0;
        try (BufferedWriter w = Files.newBufferedWriter(out.toPath(), StandardCharsets.UTF_8)) {
            w.write("meter_id,file_meter_time,column,csv_value,db_value");
            w.newLine();
            for (Map<String, String> r : rows) {
                String meter = r.get("METER_ID");
                Map<String, String> db = expected.get(meter);
                if (db == null) {            // galat/ajeeb meter id: query me gaya hi nahi, master me nahi hoga
                    db = new HashMap<>();
                    db.put("EXISTS_IN_MASTER", "N");
                    db.put("HAS_SOLAR", "0");
                    db.put("HAS_NONSOLAR", "0");
                }
                String csvTag = nz(r.get("SOLOR_TAG")).trim().toUpperCase();
                boolean csvSolar = csvTag.equals("Y") || csvTag.equals("YES");
                boolean inCm = "1".equals(db.get("HAS_SOLAR")) || "1".equals(db.get("HAS_NONSOLAR"));
                boolean rowBad = false;
                for (String c : cols) {
                    String csvVal = r.get(c);
                    String dbVal = db.get(c);
                    boolean ok;
                    if (c.equals("SOLOR_TAG")) {
                        // CSV me Y hai to master me solar entry honi chahiye; khaali hai to master me non-solar entry
                        // (ya meter master me hi na ho)
                        if (csvSolar) { ok = "1".equals(db.get("HAS_SOLAR")); dbVal = ok ? "Y" : "master me solar entry nahi"; }
                        else if (csvTag.isEmpty()) { ok = !inCm || "1".equals(db.get("HAS_NONSOLAR")); dbVal = ok ? "" : "master me sirf solar entry"; }
                        else { ok = false; dbVal = ""; }
                    } else if (isTod(c)) {
                        // solar-tag wali row me TOD NULL hona chahiye
                        ok = same(c, csvVal, csvSolar ? null : dbVal);
                        if (csvSolar) dbVal = "";
                    } else {
                        ok = same(c, csvVal, dbVal);
                    }
                    if (!ok) {
                        bad++;
                        rowBad = true;
                        w.write(meter + "," + r.get("FILE_METER_TIME") + "," + c + ","
                                + nz(csvVal) + "," + nz(dbVal));
                        w.newLine();
                    }
                }
                if (rowBad) badRows++;
            }
        }
        System.out.println("Rows checked: " + rows.size() + ", rows with mismatch: " + badRows
                + ", total column mismatches: " + bad);
        System.out.println("Mismatch file: " + out.getAbsolutePath());
        return bad;
    }

    // ---------- helpers ----------

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30)).build();

    /** ClickHouse HTTP interface se query chalata hai. Result: har row ek Map (column naam -> value, NULL = null) */
    static List<Map<String, String>> query(String baseUrl, String user, String password,
                                           String db, String sql) throws Exception {
        String url = baseUrl + (baseUrl.endsWith("/") ? "" : "/")
                + "?database=" + URLEncoder.encode(db, "UTF-8")
                + "&default_format=TabSeparatedWithNames";
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMinutes(5))
                .header("X-ClickHouse-User", user)
                .header("X-ClickHouse-Key", password)
                .POST(HttpRequest.BodyPublishers.ofString(sql, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (resp.statusCode() != 200) {
            throw new RuntimeException("ClickHouse error " + resp.statusCode() + ": " + resp.body());
        }
        List<Map<String, String>> out = new ArrayList<>();
        String[] lines = resp.body().split("\n");
        if (lines.length == 0 || lines[0].isEmpty()) return out;
        String[] h = lines[0].split("\t", -1);
        for (int i = 1; i < lines.length; i++) {
            if (lines[i].isEmpty()) continue;
            String[] v = lines[i].split("\t", -1);
            Map<String, String> m = new HashMap<>();
            for (int j = 0; j < h.length; j++) {
                String val = j < v.length ? v[j] : null;
                m.put(h[j], "\\N".equals(val) ? null : val);   // \N = NULL
            }
            out.add(m);
        }
        return out;
    }

    static List<Map<String, String>> readCsv(File f) throws IOException {
        List<Map<String, String>> out = new ArrayList<>();
        try (BufferedReader br = Files.newBufferedReader(f.toPath(), StandardCharsets.UTF_8)) {
            String line = br.readLine();
            if (line == null) return out;
            if (line.startsWith("\uFEFF")) line = line.substring(1);
            String[] h = line.split(",", -1);
            for (int i = 0; i < h.length; i++) h[i] = clean(h[i]);
            while ((line = br.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                String[] v = line.split(",", -1);
                Map<String, String> m = new HashMap<>();
                for (int i = 0; i < h.length; i++) m.put(h[i], i < v.length ? clean(v[i]) : "");
                out.add(m);
            }
        }
        return out;
    }

    /** ="06333475"  ->  06333475 */
    static String clean(String s) {
        s = s.trim();
        if (s.startsWith("=")) s = s.substring(1);
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) s = s.substring(1, s.length() - 1);
        return s.trim();
    }

    static boolean same(String col, String csv, String db) {
        boolean csvBlank = csv == null || csv.trim().isEmpty();
        boolean dbBlank = db == null || db.trim().isEmpty();
        if (csvBlank && dbBlank) return true;
        if (csvBlank != dbBlank) return false;
        if (col.equals("RDATE")) return norm(csv).equals(norm(db));
        try {
            BigDecimal diff = new BigDecimal(csv.trim()).subtract(new BigDecimal(db.trim())).abs();
            BigDecimal tol = (col.equals("KVA") || col.equals("KW")) ? new BigDecimal("0.01") : BigDecimal.ZERO;
            return diff.compareTo(tol) <= 0;
        } catch (NumberFormatException e) {
            return csv.trim().equals(db.trim());
        }
    }

    /** SQL string literal ke andar safe rakhne ke liye ' aur \\ ko escape karta hai. */
    private static String sq(String v) {
        return v.replace("\\", "\\\\").replace("'", "\\'");
    }

    private static boolean isTod(String col) {
        return col.startsWith("CURR_TOD");
    }

    private static String norm(String t) {
        t = t.trim();
        return t.length() > 19 ? t.substring(0, 19) : t;
    }

    private static String nz(String s) { return s == null ? "" : s; }

    private static String inList(List<String> ids) {
        StringBuilder sb = new StringBuilder();
        for (String id : ids) {
            if (!id.matches("[A-Za-z0-9_\\-]+")) continue;   // galat/ajeeb meter id query me nahi jayega
            if (sb.length() > 0) sb.append(',');
            sb.append('\'').append(id).append('\'');
        }
        return sb.toString();
    }
}