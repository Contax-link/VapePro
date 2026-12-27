package it.fabiomatacena.vapepro;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Logica pura (senza Android) per backup JSON e condivisione ricette.
 * Testabile da desktop in test/TestCalc.java.
 */
public final class DataTools {
    private DataTools() {}

    // ---------------- JSON minimo: Map/List/String/Double/Boolean/null ----------------
    public static Object parseJson(String s) {
        if (s == null) throw new IllegalArgumentException("File vuoto.");
        Parser p = new Parser(s);
        p.ws();
        Object v = p.value();
        p.ws();
        if (p.i != s.length()) throw new IllegalArgumentException("Contenuto extra dopo il JSON.");
        return v;
    }

    private static final class Parser {
        final String s; int i;
        Parser(String s) { this.s = s; }
        void ws() { while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++; }
        char peek() {
            if (i >= s.length()) throw new IllegalArgumentException("JSON incompleto.");
            return s.charAt(i);
        }
        void expect(char c) {
            ws();
            if (peek() != c) throw new IllegalArgumentException("JSON non valido: atteso '" + c + "'.");
            i++;
        }
        Object value() {
            ws();
            char c = peek();
            if (c == '{') return object();
            if (c == '[') return array();
            if (c == '"') return string();
            if (s.startsWith("true", i)) { i += 4; return Boolean.TRUE; }
            if (s.startsWith("false", i)) { i += 5; return Boolean.FALSE; }
            if (s.startsWith("null", i)) { i += 4; return null; }
            return number();
        }
        Map<String, Object> object() {
            expect('{');
            Map<String, Object> m = new LinkedHashMap<>();
            ws();
            if (peek() == '}') { i++; return m; }
            while (true) {
                ws();
                String k = string();
                expect(':');
                m.put(k, value());
                ws();
                char c = peek(); i++;
                if (c == '}') return m;
                if (c != ',') throw new IllegalArgumentException("JSON non valido in oggetto.");
            }
        }
        List<Object> array() {
            expect('[');
            List<Object> a = new ArrayList<>();
            ws();
            if (peek() == ']') { i++; return a; }
            while (true) {
                a.add(value());
                ws();
                char c = peek(); i++;
                if (c == ']') return a;
                if (c != ',') throw new IllegalArgumentException("JSON non valido in elenco.");
            }
        }
        String string() {
            expect('"');
            StringBuilder b = new StringBuilder();
            while (i < s.length()) {
                char c = s.charAt(i++);
                if (c == '"') return b.toString();
                if (c == '\\') {
                    if (i >= s.length()) break;
                    char e = s.charAt(i++);
                    switch (e) {
                        case '"': b.append('"'); break;
                        case '\\': b.append('\\'); break;
                        case '/': b.append('/'); break;
                        case 'b': b.append('\b'); break;
                        case 'f': b.append('\f'); break;
                        case 'n': b.append('\n'); break;
                        case 'r': b.append('\r'); break;
                        case 't': b.append('\t'); break;
                        case 'u':
                            if (i + 4 > s.length()) throw new IllegalArgumentException("Escape Unicode non valido.");
                            b.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                            i += 4; break;
                        default: throw new IllegalArgumentException("Escape JSON non valido.");
                    }
                } else b.append(c);
            }
            throw new IllegalArgumentException("Stringa JSON non chiusa.");
        }
        Double number() {
            int start = i;
            if (i < s.length() && s.charAt(i) == '-') i++;
            while (i < s.length() && "0123456789.eE+-".indexOf(s.charAt(i)) >= 0) i++;
            if (start == i) throw new IllegalArgumentException("Valore JSON non valido.");
            try { return Double.parseDouble(s.substring(start, i)); }
            catch (NumberFormatException e) { throw new IllegalArgumentException("Numero JSON non valido."); }
        }
    }

    public static String stringifyJson(Object v) {
        StringBuilder b = new StringBuilder();
        writeJson(b, v, 0);
        return b.toString();
    }

    private static void writeJson(StringBuilder b, Object v, int indent) {
        if (v == null) { b.append("null"); return; }
        if (v instanceof String) { quote(b, (String) v); return; }
        if (v instanceof Boolean) { b.append(v); return; }
        if (v instanceof Number) {
            double d = ((Number) v).doubleValue();
            if (d == Math.floor(d) && Math.abs(d) < 1e15) b.append(String.valueOf((long) d));
            else b.append(String.valueOf(d));
            return;
        }
        String pad = repeat("  ", indent + 1), closePad = repeat("  ", indent);
        if (v instanceof Map) {
            Map<?, ?> m = (Map<?, ?>) v;
            if (m.isEmpty()) { b.append("{}"); return; }
            b.append("{\n");
            boolean first = true;
            for (Map.Entry<?, ?> e : m.entrySet()) {
                if (!first) b.append(",\n");
                first = false;
                b.append(pad); quote(b, String.valueOf(e.getKey())); b.append(": ");
                writeJson(b, e.getValue(), indent + 1);
            }
            b.append("\n").append(closePad).append("}");
            return;
        }
        if (v instanceof List) {
            List<?> a = (List<?>) v;
            if (a.isEmpty()) { b.append("[]"); return; }
            b.append("[\n");
            for (int i = 0; i < a.size(); i++) {
                if (i > 0) b.append(",\n");
                b.append(pad); writeJson(b, a.get(i), indent + 1);
            }
            b.append("\n").append(closePad).append("]");
            return;
        }
        quote(b, String.valueOf(v));
    }

    private static String repeat(String s, int n) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) b.append(s);
        return b.toString();
    }

    private static void quote(StringBuilder b, String s) {
        b.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\n': b.append("\\n"); break;
                case '\r': b.append("\\r"); break;
                case '\t': b.append("\\t"); break;
                case '\b': b.append("\\b"); break;
                case '\f': b.append("\\f"); break;
                default:
                    if (c < 0x20) b.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    else b.append(c);
            }
        }
        b.append('"');
    }

    // ---------------- Backup ----------------
    @SuppressWarnings("unchecked")
    public static Map<String, Object> validateBackup(String json) {
        Object root;
        try { root = parseJson(json); }
        catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("File non valido: non è un backup JSON leggibile (" + e.getMessage() + ")");
        }
        if (!(root instanceof Map))
            throw new IllegalArgumentException("File non valido: manca la struttura del backup Vape Pro.");
        Map<String, Object> m = (Map<String, Object>) root;
        if (!"Vape Pro".equals(m.get("app")) || !"backup".equals(m.get("type")))
            throw new IllegalArgumentException("File non valido: non è un backup di Vape Pro.");
        Object fv = m.get("formatVersion");
        if (!(fv instanceof Number) || ((Number) fv).intValue() != 1)
            throw new IllegalArgumentException("Backup di formato non supportato.");
        for (String k : new String[]{"recipes", "steeping", "inventory"}) {
            if (!(m.get(k) instanceof List))
                throw new IllegalArgumentException("Backup incompleto: manca l'elenco " + k + ".");
            for (Object o : (List<?>) m.get(k))
                if (!(o instanceof Map))
                    throw new IllegalArgumentException("Backup non valido: elemento non corretto in " + k + ".");
        }
        if (!(m.get("diary") instanceof Map))
            throw new IllegalArgumentException("Backup incompleto: manca il diario.");
        return m;
    }

    public static String backupSummary(Map<String, Object> m) {
        return "Ricette: " + size(m.get("recipes"))
                + "\nLiquidi in maturazione: " + size(m.get("steeping"))
                + "\nArticoli inventario: " + size(m.get("inventory"))
                + "\nDiario: " + (m.get("diary") instanceof Map
                        && !((Map<?, ?>) m.get("diary")).isEmpty() ? "presente" : "vuoto")
                + (m.get("exportedAt") != null ? "\nEsportato: " + m.get("exportedAt") : "")
                + (m.get("appVersion") != null ? "\nVersione app: " + m.get("appVersion") : "");
    }

    private static int size(Object o) { return o instanceof List ? ((List<?>) o).size() : 0; }

    /** Unione senza duplicati identici (confronto sul JSON canonico). */
    public static List<Object> mergeLists(List<Object> existing, List<Object> imported) {
        List<Object> out = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (List<Object> src : new List[]{existing, imported}) {
            if (src == null) continue;
            for (Object o : src) {
                String key = stringifyJson(o);
                if (seen.add(key)) out.add(o);
            }
        }
        return out;
    }

    // ---------------- Condivisione ricetta ----------------
    public static class RecipeData {
        public String name = "Ricetta", total = "", targetNic = "", baseNic = "",
                pg = "", basePg = "100", result = "";
        public final String[] aromaName = {"", "", ""};
        public final String[] aromaPct = {"0", "0", "0"};
        public final String[] aromaPg = {"100", "100", "100"};
    }

    private static double d(String s) {
        try { return Double.parseDouble(String.valueOf(s).trim().replace(',', '.')); }
        catch (Exception e) { return 0; }
    }
    private static String n(double v) {
        return v == Math.floor(v) ? String.valueOf((long) v)
                : String.format(Locale.ITALIAN, "%.1f", v);
    }

    /** Testo leggibile e re-importabile da Vape Pro (incolla in Ricette). */
    public static String recipeShareText(RecipeData r) {
        double total = d(r.total), pg = d(r.pg);
        double[] pcts = new double[3], pgs = new double[3];
        for (int i = 0; i < 3; i++) { pcts[i] = d(r.aromaPct[i]); pgs[i] = d(r.aromaPg[i]); }
        Calc.Liquid calc = Calc.liquidMulti(total, d(r.targetNic), d(r.baseNic), pg,
                d(r.basePg), pcts, pgs);
        StringBuilder b = new StringBuilder();
        b.append("🧪 Vape Pro - Ricetta: ").append(r.name == null || r.name.trim().isEmpty()
                ? "Ricetta" : r.name.trim()).append("\n");
        b.append("Quantità finale: ").append(n(total)).append(" ml\n");
        b.append("Nicotina liquido finito: ").append(n(d(r.targetNic))).append(" mg/ml\n");
        b.append("Base nicotina: ").append(n(d(r.baseNic))).append(" mg/ml (PG ")
                .append(n(d(r.basePg))).append("%)\n");
        b.append("PG/VG: ").append(n(pg)).append("/").append(n(100 - pg)).append("\n");
        for (int i = 0; i < 3; i++) {
            if (pcts[i] > 0) {
                String an = r.aromaName[i] == null || r.aromaName[i].trim().isEmpty()
                        ? "Aroma " + (i + 1) : r.aromaName[i].trim();
                b.append("Aroma ").append(i + 1).append(": ").append(an)
                        .append(" - ").append(n(pcts[i])).append("% (PG ")
                        .append(n(pgs[i])).append("%)\n");
            }
        }
        if (calc.error == null) {
            b.append("Ingredienti:\n");
            b.append("- Base nicotina: ").append(n(calc.baseMl)).append(" ml\n");
            b.append("- PG da aggiungere: ").append(n(calc.pgMl)).append(" ml\n");
            b.append("- VG da aggiungere: ").append(n(calc.vgMl)).append(" ml\n");
            for (int i = 0; i < 3; i++) if (calc.aromaMls[i] > 0) {
                String an = r.aromaName[i] == null || r.aromaName[i].trim().isEmpty()
                        ? "Aroma " + (i + 1) : r.aromaName[i].trim();
                b.append("- ").append(an).append(": ").append(n(calc.aromaMls[i])).append(" ml\n");
            }
        }
        b.append("Powered by Fabio Matacena e Fabio De Leo · Vape Pro");
        return b.toString();
    }

    private static String find(String text, String regex) {
        Matcher m = Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.MULTILINE).matcher(text);
        return m.find() ? m.group(1).trim() : null;
    }

    /** Parser robusto del formato condiviso: tollera virgole decimali e righe extra. */
    public static RecipeData parseRecipeText(String text) {
        if (text == null || text.trim().isEmpty())
            throw new IllegalArgumentException("Testo vuoto: incolla la ricetta condivisa.");
        RecipeData r = new RecipeData();
        String name = find(text, "Vape Pro\\s*-\\s*Ricetta:\\s*(.+)");
        if (name == null) name = find(text, "^Ricetta:\\s*(.+)");
        if (name != null && !name.isEmpty()) r.name = name;
        r.total = orEmpty(find(text, "Quantit[aà] finale:\\s*([0-9]+(?:[.,][0-9]+)?)"));
        r.targetNic = orEmpty(find(text, "Nicotina liquido finito:\\s*([0-9]+(?:[.,][0-9]+)?)"));
        String base = find(text, "Base nicotina:\\s*([0-9]+(?:[.,][0-9]+)?)\\s*mg/ml\\s*\\(PG\\s*([0-9]+(?:[.,][0-9]+)?)%\\)");
        if (base != null) {
            Matcher m = Pattern.compile("Base nicotina:\\s*([0-9]+(?:[.,][0-9]+)?)\\s*mg/ml\\s*\\(PG\\s*([0-9]+(?:[.,][0-9]+)?)%\\)",
                    Pattern.CASE_INSENSITIVE).matcher(text);
            if (m.find()) { r.baseNic = m.group(1); r.basePg = m.group(2); }
        } else {
            r.baseNic = orEmpty(find(text, "Base nicotina:\\s*([0-9]+(?:[.,][0-9]+)?)"));
        }
        String pgvg = find(text, "PG/VG:\\s*([0-9]+(?:[.,][0-9]+)?)\\s*/");
        r.pg = orEmpty(pgvg);
        for (int i = 0; i < 3; i++) {
            Matcher m = Pattern.compile("Aroma\\s*" + (i + 1) + ":\\s*(.+?)\\s*-\\s*([0-9]+(?:[.,][0-9]+)?)%\\s*\\(PG\\s*([0-9]+(?:[.,][0-9]+)?)%\\)",
                    Pattern.CASE_INSENSITIVE).matcher(text);
            if (m.find()) {
                r.aromaName[i] = m.group(1).trim();
                r.aromaPct[i] = m.group(2);
                r.aromaPg[i] = m.group(3);
            }
        }
        if (d(r.total) <= 0 || r.targetNic.isEmpty() || d(r.baseNic) <= 0 || r.pg.isEmpty())
            throw new IllegalArgumentException(
                    "Ricetta non riconosciuta: servono quantità finale, nicotina, base e PG/VG nel formato condiviso da Vape Pro.");
        double[] pcts = new double[3], pgs = new double[3];
        for (int i = 0; i < 3; i++) { pcts[i] = d(r.aromaPct[i]); pgs[i] = d(r.aromaPg[i]); }
        Calc.Liquid calc = Calc.liquidMulti(d(r.total), d(r.targetNic), d(r.baseNic),
                d(r.pg), d(r.basePg), pcts, pgs);
        if (calc.error != null) throw new IllegalArgumentException("Ricetta non valida: " + calc.error);
        r.result = recipeShareText(r);
        return r;
    }

    private static String orEmpty(String s) { return s == null ? "" : s; }
}
