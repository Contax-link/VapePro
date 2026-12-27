package it.fabiomatacena.vapepro;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.PrintManager;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.io.IOException;
import java.util.Locale;

/** Vape Pro: offline; permessi solo notifiche maturazione e avvio. */
public class MainActivity extends Activity {
    private static final int BG = Color.parseColor("#0B0F14");
    private static final int CARD = Color.parseColor("#161E27");
    private static final int CARD2 = Color.parseColor("#1E2A37");
    private static final int TEXT = Color.parseColor("#F2F5F8");
    private static final int MUTED = Color.parseColor("#9FB0BF");
    private static final int ACCENT = Color.parseColor("#35D0BA");
    private static final int AMBER = Color.parseColor("#FFB454");
    private static final int PINK = Color.parseColor("#FF7A9E");
    private static final int BLUE = Color.parseColor("#5AA9FF");
    private static final String PREFS = "ricette";
    private static final String KEY = "lista";

    private final LinearLayout[] sections = new LinearLayout[8];
    private final Button[] tabBtns = new Button[8];
    private int currentTab = 0;

    // Liquido
    private EditText total, targetNic, baseNic, pg, basePg;
    private final EditText[] aromaName = new EditText[3];
    private final EditText[] aromaPct = new EditText[3];
    private final EditText[] aromaPgF = new EditText[3];
    private TextView liquidResult, bottleLegend;
    private BottleView bottle;
    private String lastLiquidText = "";
    private Calc.Liquid lastLiquidCalc;

    // Coil
    private Spinner material, awg, coilCount, wireType;
    private EditText wireMm, innerMm, wraps, legsMm, chosenWatts;
    private EditText wrapMm, ribbonW, ribbonT;
    private LinearLayout wrapBox, ribbonBox;
    private TextView buildResult, materialInfo;
    private CoilView coilView;
    private double lastOhmsTotal = 0;

    // Ohm
    private EditText ohms, watts, volts;
    private TextView ohmResult;

    // Strumenti PRO
    private EditText wPgMl, wVgMl, wAromaMl, wBaseMl, wAromaPg, wBasePg;
    private TextView weightResult;
    private EditText lfAromaMl, lfTotalMl, lfTargetNic, lfBaseNic, lfPg, lfBasePg, lfAromaPg;
    private TextView longfillResult;
    private EditText dilTotalMl, dilFromNic, dilToNic, dilPg, dilBasePg;
    private TextView diluteResult;
    private EditText batMah, batNominalV, batFullV, batWatts, batOhms, batCdr, batPuffSec;
    private TextView batteryResult;
    private EditText convAwg, convMm;
    private TextView convResult;

    private LinearLayout recipesBox;

    // Diario / Maturazione / Inventario (v1.4.0, tutto locale)
    private EditText diaryStart, diaryCigs, diaryPack, diaryMl, diarySpend, diaryCoil;
    private TextView diaryResult;
    private EditText steepName, steepDate, steepDaysF;
    private TextView notifStatus;
    private Spinner steepType;
    private LinearLayout steepBox;
    private EditText invName, invQty, invThreshold, invExpiry;
    private Spinner invType;
    private LinearLayout invBox;

    // Calcolatrice svapo (cronologia solo in sessione)
    private String calcExpr = "";
    private boolean calcJustEvaluated = false;
    private final List<String> calcHistory = new ArrayList<>();

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(20), dp(16), dp(14));
        scroll.addView(root);

        TextView title = text("VAPE PRO", 30, TEXT, true);
        title.setLetterSpacing(0.08f);
        title.setSingleLine(true);
        root.addView(title);
        root.addView(text("Liquido e coil", 14, MUTED, false));
        Button calcBtn = button(root, "\uD83E\uDDEE  Calcolatrice svapo  \uD83D\uDCA8");
        calcBtn.setTextSize(16);
        calcBtn.setOnClickListener(v -> showCalculator());

        // Schede
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tabsLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tabsLp.topMargin = dp(16);
        tabs.setLayoutParams(tabsLp);
        // Solo testo, una riga: con emoji + maiuscole automatiche le schede
        // strette andavano a capo e il testo veniva tagliato in basso.
        String[] names = {"Liquido", "Coil", "Ohm", "Strumenti",
                "Ricette", "Diario", "Matura", "Inventario"};
        LinearLayout tabs2 = new LinearLayout(this);
        tabs2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams tabs2Lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tabs2Lp.topMargin = dp(6);
        tabs2.setLayoutParams(tabs2Lp);
        for (int i = 0; i < 8; i++) {
            final int idx = i;
            Button b = new Button(this);
            b.setText(names[i]);
            b.setAllCaps(false);
            b.setSingleLine(true);
            b.setEllipsize(TextUtils.TruncateAt.END);
            b.setTextSize(11f);
            b.setTypeface(Typeface.DEFAULT_BOLD);
            b.setGravity(Gravity.CENTER);
            b.setIncludeFontPadding(true);
            b.setMinWidth(0);
            b.setMinimumWidth(0);
            b.setMinHeight(0);
            b.setMinimumHeight(0);
            b.setPadding(dp(1), dp(12), dp(1), dp(12));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i % 4 > 0) blp.leftMargin = dp(3);
            b.setLayoutParams(blp);
            b.setOnClickListener(v -> showSection(idx));
            tabBtns[i] = b;
            (i < 4 ? tabs : tabs2).addView(b);
        }
        root.addView(tabs);
        root.addView(tabs2);

        sections[0] = buildLiquidSection(root);
        sections[1] = buildCoilSection(root);
        sections[2] = buildOhmSection(root);
        sections[3] = buildToolsSection(root);
        sections[4] = buildRecipesSection(root);
        sections[5] = buildDiarySection(root);
        sections[6] = buildSteepSection(root);
        sections[7] = buildInventorySection(root);

        // Footer: Powered by a sinistra, versione software a destra
        // (letta da versionName, si aggiorna da sola a ogni release).
        LinearLayout footerRow = new LinearLayout(this);
        footerRow.setOrientation(LinearLayout.HORIZONTAL);
        footerRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams footerLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        footerLp.topMargin = dp(16);
        footerLp.bottomMargin = dp(4);
        footerRow.setLayoutParams(footerLp);
        TextView footer = text("Powered by Fabio Matacena e Fabio De Leo", 9, MUTED, false);
        footer.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        footer.setIncludeFontPadding(true);
        footerRow.addView(footer, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        String versionName = appVersion();
        TextView version = text("v" + versionName, 9, MUTED, false);
        version.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        version.setSingleLine(true);
        version.setIncludeFontPadding(true);
        version.setPadding(dp(8), 0, 0, 0);
        footerRow.addView(version, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(footerRow);

        setContentView(scroll);
        SteepReceiver.ensureChannel(this);
        SteepReceiver.scheduleAll(this);
        showSection(0);
        calculateLiquid();
        calculateBuild();
        calculateOhm();
        calculateTools();
    }

    private String appVersion() {
        try {
            String vn = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            if (vn != null && !vn.isEmpty()) return vn;
        } catch (Exception ignored) {
        }
        return "1.4.3";
    }

    private void showSection(int idx) {
        currentTab = idx;
        if (idx == 5) calculateDiary();
        if (idx == 6) refreshSteep();
        if (idx == 7) refreshInventory();
        for (int i = 0; i < 8; i++) {
            sections[i].setVisibility(i == idx ? View.VISIBLE : View.GONE);
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(12));
            bg.setColor(i == idx ? ACCENT : CARD2);
            tabBtns[i].setBackground(bg);
            tabBtns[i].setTextColor(i == idx ? Color.BLACK : TEXT);
        }
    }

    // ---------------- Liquido ----------------
    private LinearLayout buildLiquidSection(LinearLayout root) {
        LinearLayout s = card(root, "💧  Liquido");
        bottle = new BottleView(this);
        bottle.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(210)));
        s.addView(bottle);
        bottleLegend = text("", 11.5f, MUTED, false);
        bottleLegend.setGravity(Gravity.CENTER);
        bottleLegend.setPadding(dp(2), dp(6), dp(2), 0);
        bottleLegend.setLineSpacing(0, 1.2f);
        s.addView(bottleLegend);

        total = field(s, "Quantità finale di liquido che vuoi fare (ml)", "100");
        s.addView(subHead("Nicotina — leggi bene i due campi"));
        TextView nicGuide = text("Esempio: vuoi un liquido a 3 mg/ml e hai una base "
                + "nicotina da 18 mg/ml → nel primo campo scrivi 3, nel secondo scrivi 18. "
                + "L'app ti dice quanti ml di base versare.", 13, MUTED, false);
        nicGuide.setPadding(0, dp(4), 0, dp(2));
        nicGuide.setLineSpacing(0, 1.25f);
        s.addView(nicGuide);
        targetNic = field(s, "1) Nicotina che vuoi NEL LIQUIDO FINITO (mg/ml)", "3");
        baseNic = field(s, "2) Nicotina della BASE che hai in bottiglia (mg/ml)", "18");
        basePg = field(s, "PG nella base nicotina %  (100 = base in PG, 0 = base in VG, 50 = 50/50)", "100");
        pg = field(s, "PG che vuoi nel liquido finito %  (VG = resto, es. 50 = 50/50)", "50");
        String[] defPct = {"10", "0", "0"};
        for (int i = 0; i < 3; i++) {
            s.addView(subHead("Aroma " + (i + 1) + (i == 0 ? "" : " (facoltativo)")));
            aromaName[i] = textField(s, "Nome aroma " + (i + 1), i == 0 ? "Aroma" : "");
            aromaPct[i] = field(s, "Aroma " + (i + 1) + " %", defPct[i]);
            aromaPgF[i] = field(s, "PG nell'aroma " + (i + 1) + " %  (100 se in PG)", "100");
        }
        Button calc = button(s, "CALCOLA LIQUIDO");
        calc.setOnClickListener(v -> calculateLiquid());
        liquidResult = result(s);
        Button save = button(s, "💾  SALVA COME RICETTA");
        save.setOnClickListener(v -> askSaveRecipe());
        Button share = button(s, "📤  CONDIVIDI RICETTA (TESTO)");
        share.setOnClickListener(v -> shareCurrentRecipe());
        return s;
    }

    private void calculateLiquid() {
        double[] pcts = new double[3], pgs = new double[3];
        for (int i = 0; i < 3; i++) { pcts[i] = num(aromaPct[i]); pgs[i] = num(aromaPgF[i]); }
        Calc.Liquid r = Calc.liquidMulti(num(total), num(targetNic), num(baseNic),
                num(pg), num(basePg), pcts, pgs);
        if (r.error != null) {
            lastLiquidText = "";
            lastLiquidCalc = null;
            bottle.setFractions(0, 0, 0, 0);
            bottleLegend.setText("");
            liquidResult.setText("⚠️ " + r.error);
            return;
        }
        double t = num(total);
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ITALIAN,
                "👉 VERSA %.1f ml di base nicotina da %.0f mg/ml\n(per ottenere %.1f ml a %.1f mg/ml)\n\n",
                r.baseMl, num(baseNic), t, num(targetNic)));
        sb.append(line("Base nicotina da versare", r.baseMl, t));
        sb.append(line("PG da aggiungere", r.pgMl, t));
        sb.append(line("VG da aggiungere", r.vgMl, t));
        for (int i = 0; i < 3; i++) {
            if (r.aromaMls[i] > 0) {
                String n = aromaName[i].getText().toString().trim();
                if (n.isEmpty()) n = "Aroma " + (i + 1);
                sb.append(line(n, r.aromaMls[i], t));
            }
        }
        sb.append(String.format(Locale.ITALIAN,
                "Totale: %.1f ml · %.1f mg/ml · PG/VG %.0f/%.0f\n(Gocce approssimative: 20 gocce ≈ 1 ml. La nicotina è tossica: guanti, lontano da bambini e animali.)",
                t, num(targetNic), num(pg), 100 - num(pg)));
        lastLiquidText = sb.toString();
        lastLiquidCalc = r;
        liquidResult.setText(lastLiquidText);
        bottle.setFractions(r.vgMl / t, r.pgMl / t, r.aromaMl / t, r.baseMl / t);
        bottleLegend.setText("■ VG   ■ PG   ■ Aromi   ■ Base nicotina");
    }

    private String line(String name, double ml, double totalMl) {
        return String.format(Locale.ITALIAN, "%s: %.1f ml  (%.1f%%, ~%d gocce)\n",
                name, ml, totalMl > 0 ? ml * 100.0 / totalMl : 0, drops(ml));
    }

    // ---------------- Coil ----------------
    private LinearLayout buildCoilSection(LinearLayout root) {
        LinearLayout s = card(root, "🌀  Coil");
        coilView = new CoilView(this);
        coilView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(170)));
        s.addView(coilView);

        s.addView(label("Materiale filo (tutti i materiali comuni)"));
        material = materialSpinner(s);
        TextView legend = text("", 12, MUTED, false);
        legend.setText(colorLegend());
        legend.setPadding(0, dp(6), 0, 0);
        legend.setLineSpacing(0, 1.3f);
        s.addView(legend);
        materialInfo = text("", 13, MUTED, false);
        materialInfo.setPadding(0, dp(6), 0, 0);
        materialInfo.setLineSpacing(0, 1.25f);
        s.addView(materialInfo);
        material.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                updateMaterialInfo(pos);
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        s.addView(label("Tipo di filo / coil"));
        wireType = spinner(s, Calc.WIRE_TYPES, new int[]{0xFF35D0BA,0xFF5AA9FF,0xFFB388FF,0xFFFFB454,0xFFFF7A9E});
        wireType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                updateWireTypeBoxes(pos);
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        s.addView(label("Filo in AWG (scegli per compilare i mm)"));
        String[] awgs = new String[13];
        awgs[0] = "— scegli AWG —";
        for (int i = 0; i < 12; i++) awgs[i + 1] = String.valueOf(22 + i) + " AWG";
        int[] awgColors = new int[awgs.length];
        for (int i = 0; i < awgs.length; i++)
            awgColors[i] = i == 0 ? 0xFF9FB0BF : (i <= 4 ? 0xFFFFB454 : i <= 8 ? 0xFF35D0BA : 0xFF5AA9FF);
        awg = spinner(s, awgs, awgColors);
        awg.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                if (pos > 0) wireMm.setText(String.format(Locale.US, "%.3f", Calc.awgToMm(21 + pos)));
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        wireMm = field(s, "Diametro filo (mm) — per Clapton: diametro ANIMA", "0.40");
        wrapBox = new LinearLayout(this);
        wrapBox.setOrientation(LinearLayout.VERTICAL);
        s.addView(wrapBox);
        wrapMm = field(wrapBox, "Clapton: diametro filo di rivestimento (mm, es. 0.10 = 38 AWG)", "0.10");
        ribbonBox = new LinearLayout(this);
        ribbonBox.setOrientation(LinearLayout.VERTICAL);
        s.addView(ribbonBox);
        ribbonW = field(ribbonBox, "Piattina: larghezza (mm, es. 0.8)", "0.8");
        ribbonT = field(ribbonBox, "Piattina: spessore (mm, es. 0.1)", "0.1");
        innerMm = field(s, "Diametro interno coil (mm)", "3");
        wraps = field(s, "Numero spire (anche 6.5)", "6");
        legsMm = field(s, "Gambette totali per coil (mm)", "5");
        s.addView(label("Numero coil"));
        coilCount = spinner(s, new String[]{"Singola", "Doppia", "Quadrupla"}, new int[]{0xFF35D0BA,0xFFFFD54F,0xFFFF7A9E});
        chosenWatts = field(s, "Potenza scelta (W) — vuoto = consigliata", "");
        Button calc = button(s, "CALCOLA COIL");
        calc.setOnClickListener(v -> calculateBuild());
        buildResult = result(s);
        Button toOhm = button(s, "⚡  USA QUESTA RESISTENZA IN OHM");
        toOhm.setOnClickListener(v -> {
            calculateBuild();
            if (lastOhmsTotal > 0) {
                ohms.setText(String.format(Locale.US, "%.3f", lastOhmsTotal));
                watts.setText(chosenWatts.getText().toString().trim());
                calculateOhm();
                showSection(2);
            }
        });
        updateMaterialInfo(0);
        updateWireTypeBoxes(0);
        return s;
    }

    private void updateMaterialInfo(int pos) {
        if (materialInfo == null) return;
        int mode = Calc.MATERIAL_MODE[pos];
        String modeText = mode == 0 ? "solo potenza (W), niente TC"
                : mode == 1 ? "potenza (W) oppure controllo temperatura (TC)"
                : mode == 2 ? "SOLO controllo temperatura (TC)"
                : "controllo temperatura (TC) fortemente consigliato";
        materialInfo.setText(String.format(Locale.ITALIAN,
                "%s · resistività %.3f Ω·mm²/m · TCR %d ppm/°C · %s.",
                Calc.MATERIALS[pos], Calc.RESISTIVITY[pos], Calc.TCR_PPM[pos], modeText));
    }

    private void updateWireTypeBoxes(int pos) {
        if (wrapBox != null) wrapBox.setVisibility(pos == 3 ? View.VISIBLE : View.GONE);
        if (ribbonBox != null) ribbonBox.setVisibility(pos == 4 ? View.VISIBLE : View.GONE);
    }

    private void calculateBuild() {
        int mat = material.getSelectedItemPosition();
        int count = coilCount.getSelectedItemPosition() == 1 ? 2
                : coilCount.getSelectedItemPosition() == 2 ? 4 : 1;
        int type = wireType.getSelectedItemPosition();
        Calc.Build b = Calc.buildAdvanced(Calc.RESISTIVITY[mat], type, num(wireMm),
                num(wrapMm), num(ribbonW), num(ribbonT),
                num(innerMm), num(wraps), num(legsMm), count);
        updateMaterialInfo(mat);
        updateWireTypeBoxes(type);
        coilView.setCoil(num(wraps), count);
        if (b.error != null) {
            lastOhmsTotal = 0;
            buildResult.setText("⚠️ " + b.error);
            return;
        }
        lastOhmsTotal = b.ohmsTotal;
        double w = num(chosenWatts) > 0 ? num(chosenWatts) : b.wattsMid;
        Calc.Coil c = Calc.coil(b.ohmsTotal, w, 0);
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ITALIAN,
                "Resistenza totale: %.3f Ω%s\nFilo per coil: %.1f mm · totale %.1f mm\n%sSuperficie %.0f mm²\nPotenza consigliata indicativa: %.0f–%.0f W (centro %.0f W)\nA %.0f W: %.2f V · %.2f A\n",
                b.ohmsTotal,
                count > 1 ? String.format(Locale.ITALIAN, "  (%.3f Ω a coil × %d)", b.ohmsEach, count) : "",
                b.wireMmEach, b.wireMmEach * count,
                type == 4 ? "" : String.format(Locale.ITALIAN, "Filo ≈ %.0f AWG · ", Calc.mmToAwg(num(wireMm))),
                b.surfaceMm2,
                b.wattsLow, b.wattsHigh, b.wattsMid, w, c.volts, c.amps));
        sb.append(String.format(Locale.ITALIAN,
                "Materiale: %s · %s\nResistività %.3f Ω·mm²/m · TCR %d ppm/°C\n",
                Calc.MATERIALS[mat], Calc.WIRE_TYPES[type],
                Calc.RESISTIVITY[mat], Calc.TCR_PPM[mat]));
        int mode = Calc.MATERIAL_MODE[mat];
        if (mode == 2) sb.append("⚠️ SOLO controllo temperatura (TC): non usare in potenza né su meccanico.\n");
        else if (mode == 3) sb.append("⚠️ Controllo temperatura (TC) fortemente consigliato per questo materiale.\n");
        else if (mode == 0) sb.append("Materiale da potenza (W): TCR troppo basso per il TC.\n");
        if (type == 2) sb.append("Twisted: valore approssimativo (intreccio stimato +15% di filo).\n");
        if (type == 3) sb.append("Clapton: resistenza circa quella dell'anima, valore approssimativo.\n");
        if (b.ohmsTotal < 0.1) sb.append("⚠️ Resistenza molto bassa: verifica batteria, CDR e contatti.\n");
        sb.append("Valori teorici: misura sempre la coil finita con atomizzatore/box prima di svapare. Controlla che gli ampere restino sotto il CDR della batteria.");
        buildResult.setText(sb.toString());
    }

    // ---------------- Ohm ----------------
    private LinearLayout buildOhmSection(LinearLayout root) {
        LinearLayout s = card(root, "⚡  Legge di Ohm");
        ohms = field(s, "Resistenza (ohm Ω)", "0.5");
        watts = field(s, "Potenza (W) — oppure lascia vuoto e usa i volt", "30");
        volts = field(s, "Voltaggio (V) — usato solo se potenza vuota", "");
        Button calc = button(s, "CALCOLA");
        calc.setOnClickListener(v -> calculateOhm());
        ohmResult = result(s);
        return s;
    }

    private void calculateOhm() {
        Calc.Coil c = Calc.coil(num(ohms), num(watts), num(volts));
        if (c.error != null) { ohmResult.setText("⚠️ " + c.error); return; }
        ohmResult.setText(String.format(Locale.ITALIAN,
                "Resistenza: %.3f Ω\nVoltaggio: %.2f V\nPotenza: %.1f W\nCorrente: %.2f A\n⚠️ Controlla che la corrente resti sotto il limite di scarica continuo (CDR) della tua batteria, soprattutto con meccanici e resistenze basse.",
                num(ohms), c.volts, c.watts, c.amps));
    }

    // ---------------- Strumenti PRO ----------------
    private LinearLayout buildToolsSection(LinearLayout root) {
        LinearLayout s = card(root, "🧰  Strumenti PRO");

        // 1) Miscelazione a peso
        s.addView(subHead("⚖️  Miscelazione a peso (bilancia)"));
        TextView wGuide = text("Converti i ml in grammi: metti il flacone sulla bilancia, "
                + "tara, versa un ingrediente alla volta fino al peso indicato. Densità usate: "
                + "PG 1,038 g/ml · VG 1,261 g/ml · aroma circa 1,038 (approssimativo, varia per aroma) · "
                + "base nicotina calcolata dal suo PG/VG (approssimativo).", 13, MUTED, false);
        wGuide.setPadding(0, dp(4), 0, dp(2));
        wGuide.setLineSpacing(0, 1.25f);
        s.addView(wGuide);
        Button fromLiquid = button(s, "USA L'ULTIMO LIQUIDO CALCOLATO");
        fromLiquid.setOnClickListener(v -> {
            calculateLiquid();
            if (lastLiquidCalc == null) {
                Toast.makeText(this, "Prima calcola un liquido valido nella scheda Liquido.", Toast.LENGTH_SHORT).show();
                return;
            }
            wPgMl.setText(fmtMl(lastLiquidCalc.pgMl));
            wVgMl.setText(fmtMl(lastLiquidCalc.vgMl));
            wAromaMl.setText(fmtMl(lastLiquidCalc.aromaMl));
            wBaseMl.setText(fmtMl(lastLiquidCalc.baseMl));
            wBasePg.setText(basePg.getText().toString().trim());
            calculateWeight();
        });
        wPgMl = field(s, "PG da versare (ml)", "23.3");
        wVgMl = field(s, "VG da versare (ml)", "50");
        wAromaMl = field(s, "Aroma/i da versare (ml totali)", "10");
        wAromaPg = field(s, "PG nell'aroma %  (per densità approssimativa)", "100");
        wBaseMl = field(s, "Base nicotina da versare (ml)", "16.7");
        wBasePg = field(s, "PG nella base nicotina %  (100 = in PG, 0 = in VG)", "100");
        Button wCalc = button(s, "CALCOLA PESI");
        wCalc.setOnClickListener(v -> calculateWeight());
        weightResult = result(s);

        // 2) Longfill / shot
        s.addView(subHead("🧴  Longfill / shot"));
        TextView lfGuide = text("Flacone con aroma già dentro da portare al totale: "
                + "es. aroma 20 ml → liquido finale 60 ml. L'app calcola base nicotina, PG e VG da aggiungere.", 13, MUTED, false);
        lfGuide.setPadding(0, dp(4), 0, dp(2));
        lfGuide.setLineSpacing(0, 1.25f);
        s.addView(lfGuide);
        lfAromaMl = field(s, "Aroma già nel flacone (ml, es. 10 o 20)", "20");
        lfTotalMl = field(s, "Liquido finale che vuoi ottenere (ml, es. 60)", "60");
        lfTargetNic = field(s, "1) Nicotina che vuoi NEL LIQUIDO FINITO (mg/ml)", "3");
        lfBaseNic = field(s, "2) Nicotina della BASE che hai in bottiglia (mg/ml)", "18");
        lfBasePg = field(s, "PG nella base nicotina %  (100 = in PG, 0 = in VG)", "100");
        lfAromaPg = field(s, "PG nell'aroma del flacone %  (100 se in PG)", "100");
        lfPg = field(s, "PG che vuoi nel liquido finito %  (VG = resto)", "50");
        Button lfCalc = button(s, "CALCOLA LONGFILL");
        lfCalc.setOnClickListener(v -> calculateLongfill());
        longfillResult = result(s);

        // 3) Diluizione nicotina
        s.addView(subHead("💧  Diluizione nicotina"));
        TextView dilGuide = text("Da una base forte a una più leggera: es. da 18 mg/ml a 9 mg/ml. "
                + "L'app calcola quanta base forte versare e quanto PG/VG aggiungere.", 13, MUTED, false);
        dilGuide.setPadding(0, dp(4), 0, dp(2));
        dilGuide.setLineSpacing(0, 1.25f);
        s.addView(dilGuide);
        dilTotalMl = field(s, "Quantità finale che vuoi fare (ml)", "100");
        dilFromNic = field(s, "Base forte che hai (mg/ml)", "18");
        dilToNic = field(s, "Concentrazione finale che vuoi (mg/ml)", "9");
        dilBasePg = field(s, "PG nella base forte %  (100 = in PG, 0 = in VG)", "100");
        dilPg = field(s, "PG che vuoi nel liquido finito %  (VG = resto)", "50");
        Button dilCalc = button(s, "CALCOLA DILUIZIONE");
        dilCalc.setOnClickListener(v -> calculateDilute());
        diluteResult = result(s);

        // 4) Batteria
        s.addView(subHead("🔋  Batteria: ampere e autonomia"));
        TextView batGuide = text("Stime approssimative: efficienza box 90% e capacità utilizzabile 85% "
                + "sono già conteggiate. Se lasci la potenza vuota e metti la resistenza, il calcolo è "
                + "diretto/meccanico e gli ampere massimi sono a piena carica: confrontali col CDR.", 13, MUTED, false);
        batGuide.setPadding(0, dp(4), 0, dp(2));
        batGuide.setLineSpacing(0, 1.25f);
        s.addView(batGuide);
        batMah = field(s, "Capacità batteria (mAh, es. 3000)", "3000");
        batNominalV = field(s, "Voltaggio nominale (V, di solito 3.7)", "3.7");
        batFullV = field(s, "Voltaggio a piena carica (V, di solito 4.2)", "4.2");
        batWatts = field(s, "Potenza box regolata (W) — vuoto se meccanico", "30");
        batOhms = field(s, "Resistenza (ohm Ω) — per meccanico/diretto", "0.5");
        batCdr = field(s, "CDR batteria: scarica continua massima (A, dalla scheda batteria)", "20");
        batPuffSec = field(s, "Durata media di un puff (secondi)", "3");
        Button batCalc = button(s, "CALCOLA BATTERIA");
        batCalc.setOnClickListener(v -> calculateBattery());
        batteryResult = result(s);

        // 5) Convertitore filo AWG <-> mm
        s.addView(subHead("🧵  Convertitore filo AWG ↔ mm"));
        convAwg = field(s, "AWG → mm: scrivi AWG (es. 26)", "26");
        convMm = field(s, "mm → AWG: scrivi diametro filo (mm, es. 0.40)", "0.40");
        Button convCalc = button(s, "CONVERTI FILO");
        convCalc.setOnClickListener(v -> calculateConverter());
        convResult = result(s);
        TextView table = text(wireTable(), 13, MUTED, false);
        table.setTypeface(Typeface.MONOSPACE);
        table.setPadding(0, dp(12), 0, 0);
        table.setLineSpacing(0, 1.3f);
        s.addView(table);
        return s;
    }

    private String fmtMl(double ml) {
        return String.format(Locale.US, "%.1f", ml);
    }

    private void calculateTools() {
        calculateWeight();
        calculateLongfill();
        calculateDilute();
        calculateBattery();
        calculateConverter();
    }

    private void calculateWeight() {
        if (weightResult == null) return;
        double pgMl = num(wPgMl), vgMl = num(wVgMl), arMl = num(wAromaMl), baMl = num(wBaseMl);
        if (pgMl < 0 || vgMl < 0 || arMl < 0 || baMl < 0) {
            weightResult.setText("⚠️ I ml non possono essere negativi.");
            return;
        }
        double pgG = Calc.grams(pgMl, Calc.DENSITY_PG);
        double vgG = Calc.grams(vgMl, Calc.DENSITY_VG);
        double arG = Calc.grams(arMl, Calc.blendDensity(num(wAromaPg)));
        double baG = Calc.grams(baMl, Calc.blendDensity(num(wBasePg)));
        double totMl = pgMl + vgMl + arMl + baMl;
        double totG = pgG + vgG + arG + baG;
        StringBuilder sb = new StringBuilder();
        sb.append("Pesa così (tara tra un ingrediente e l'altro):\n");
        sb.append(String.format(Locale.ITALIAN, "PG: %.1f ml = %.2f g\n", pgMl, pgG));
        sb.append(String.format(Locale.ITALIAN, "VG: %.1f ml = %.2f g\n", vgMl, vgG));
        sb.append(String.format(Locale.ITALIAN, "Aroma/i: %.1f ml = %.2f g (densità approssimativa)\n", arMl, arG));
        sb.append(String.format(Locale.ITALIAN, "Base nicotina: %.1f ml = %.2f g (densità approssimativa)\n", baMl, baG));
        sb.append(String.format(Locale.ITALIAN,
                "Totale: %.1f ml ≈ %.2f g\nSenza tara, pesi cumulativi sul display: PG %.2f g → +VG %.2f g → +aroma %.2f g → +base %.2f g",
                totMl, totG, pgG, pgG + vgG, pgG + vgG + arG, totG));
        weightResult.setText(sb.toString());
    }

    private void calculateLongfill() {
        if (longfillResult == null) return;
        Calc.Liquid r = Calc.longfill(num(lfAromaMl), num(lfTotalMl), num(lfTargetNic),
                num(lfBaseNic), num(lfPg), num(lfBasePg), num(lfAromaPg));
        if (r.error != null) { longfillResult.setText("⚠️ " + r.error); return; }
        double t = num(lfTotalMl);
        longfillResult.setText(String.format(Locale.ITALIAN,
                "👉 Nel flacone con %.1f ml di aroma aggiungi:\nBase nicotina da %.0f mg/ml: %.1f ml (~%d gocce)\nPG: %.1f ml (~%d gocce)\nVG: %.1f ml (~%d gocce)\nTotale finale: %.1f ml · %.1f mg/ml · PG/VG %.0f/%.0f\n(La nicotina è tossica: guanti, lontano da bambini e animali.)",
                num(lfAromaMl), num(lfBaseNic), r.baseMl, drops(r.baseMl),
                r.pgMl, drops(r.pgMl), r.vgMl, drops(r.vgMl),
                t, num(lfTargetNic), num(lfPg), 100 - num(lfPg)));
    }

    private void calculateDilute() {
        if (diluteResult == null) return;
        Calc.Liquid r = Calc.diluteNic(num(dilTotalMl), num(dilFromNic), num(dilToNic),
                num(dilPg), num(dilBasePg));
        if (r.error != null) { diluteResult.setText("⚠️ " + r.error); return; }
        diluteResult.setText(String.format(Locale.ITALIAN,
                "👉 Per %.1f ml a %.1f mg/ml versa:\nBase forte da %.0f mg/ml: %.1f ml (~%d gocce)\nPG da aggiungere: %.1f ml (~%d gocce)\nVG da aggiungere: %.1f ml (~%d gocce)\nPG/VG finale %.0f/%.0f · (La nicotina è tossica: guanti, lontano da bambini e animali.)",
                num(dilTotalMl), num(dilToNic), num(dilFromNic), r.baseMl, drops(r.baseMl),
                r.pgMl, drops(r.pgMl), r.vgMl, drops(r.vgMl), num(dilPg), 100 - num(dilPg)));
    }

    private void calculateBattery() {
        if (batteryResult == null) return;
        boolean regulated = num(batWatts) > 0;
        Calc.Battery b = Calc.battery(num(batMah), num(batNominalV), num(batFullV),
                num(batWatts), num(batOhms), num(batCdr), num(batPuffSec), 90, 85);
        if (b.error != null) { batteryResult.setText("⚠️ " + b.error); return; }
        StringBuilder sb = new StringBuilder();
        sb.append(String.format(Locale.ITALIAN,
                "Potenza: %.1f W · Energia batteria: %.2f Wh\nCorrente batteria stimata: %.2f A\n",
                b.watts, b.wattHours, b.amps));
        if (regulated) {
            sb.append(String.format(Locale.ITALIAN,
                    "A batteria quasi scarica (circa 3,2 V) la corrente sale a circa %.2f A: è questo il valore da confrontare col CDR.\n",
                    b.ampsLow));
        } else {
            sb.append(String.format(Locale.ITALIAN,
                    "Meccanico/diretto: a piena carica %.1f V la corrente massima è %.2f A: è questo il valore da confrontare col CDR.\n",
                    num(batFullV), b.ampsFull));
        }
        sb.append(String.format(Locale.ITALIAN,
                "Autonomia stimata di svapo continuo: circa %.0f minuti (%.2f ore)\nPuff stimati: circa %.0f puff da %.0f secondi\n",
                b.minutes, b.hours, b.puffs, num(batPuffSec) > 0 ? num(batPuffSec) : 3));
        if (num(batCdr) > 0) {
            sb.append(b.overCdr
                    ? "⚠️ ATTENZIONE: la corrente stimata supera il CDR inserito (" + trimNum(num(batCdr))
                            + " A). Non usare questa configurazione con questa batteria.\n"
                    : "✅ Corrente stimata sotto il CDR inserito (" + trimNum(num(batCdr)) + " A).\n");
        }
        sb.append("Stime approssimative (efficienza 90%, capacità utilizzabile 85%): autonomia reale dipende da batteria, temperatura e modo di svapare. Usa solo batterie integre e adatte.");
        batteryResult.setText(sb.toString());
    }

    private String trimNum(double v) {
        return v == Math.floor(v) ? String.valueOf((long) v)
                : String.format(Locale.ITALIAN, "%.1f", v);
    }

    private void calculateConverter() {
        if (convResult == null) return;
        StringBuilder sb = new StringBuilder();
        if (num(convAwg) > 0) sb.append(String.format(Locale.ITALIAN,
                "%.0f AWG = %.3f mm\n", num(convAwg), Calc.awgToMm(num(convAwg))));
        if (num(convMm) > 0) sb.append(String.format(Locale.ITALIAN,
                "%.3f mm ≈ %.1f AWG\n", num(convMm), Calc.mmToAwg(num(convMm))));
        if (sb.length() == 0) sb.append("Scrivi un valore AWG oppure un diametro in mm.");
        convResult.setText(sb.toString().trim());
    }

    private String wireTable() {
        StringBuilder sb = new StringBuilder("Tabella rapida filo:\nAWG    mm\n");
        for (int awg = 20; awg <= 40; awg += 2) {
            sb.append(String.format(Locale.ITALIAN, "%3d    %.3f\n", awg, Calc.awgToMm(awg)));
        }
        return sb.toString().trim();
    }


    // ---------------- Diario svapo e risparmio ----------------
    private String todayStr() {
        return Calc.formatDate(java.time.LocalDate.now().toEpochDay());
    }
    private LinearLayout buildDiarySection(LinearLayout root) {
        LinearLayout s = card(root, "📈  Diario svapo e risparmio");
        s.addView(text("Tutto salvato solo su questo telefono.", 13, MUTED, false));
        SharedPreferences p = getSharedPreferences("diario", MODE_PRIVATE);
        diaryStart = textField(s, "Data inizio senza sigarette (GG/MM/AAAA)",
                p.getString("start", todayStr()));
        diaryCigs = field(s, "Sigarette al giorno che fumavi prima", p.getString("cigs", "20"));
        diaryPack = field(s, "Costo pacchetto (€, 20 sigarette)", p.getString("pack", "6"));
        diaryMl = field(s, "Liquido svapato al giorno (ml)", p.getString("ml", "5"));
        diarySpend = field(s, "Spesa svapo totale finora (€)", p.getString("spend", "0"));
        diaryCoil = textField(s, "Data ultimo cambio coil (GG/MM/AAAA)",
                p.getString("coil", todayStr()));
        Button calc = button(s, "SALVA E CALCOLA RISPARMIO");
        calc.setOnClickListener(v -> calculateDiary());
        Button coilBtn = button(s, "🔧  COIL CAMBIATA OGGI");
        coilBtn.setOnClickListener(v -> { diaryCoil.setText(todayStr()); calculateDiary(); });
        diaryResult = result(s);
        return s;
    }
    private void calculateDiary() {
        if (diaryResult == null) return;
        getSharedPreferences("diario", MODE_PRIVATE).edit()
                .putString("start", diaryStart.getText().toString())
                .putString("cigs", diaryCigs.getText().toString())
                .putString("pack", diaryPack.getText().toString())
                .putString("ml", diaryMl.getText().toString())
                .putString("spend", diarySpend.getText().toString())
                .putString("coil", diaryCoil.getText().toString()).apply();
        long start = Calc.parseDate(diaryStart.getText().toString());
        long coil = Calc.parseDate(diaryCoil.getText().toString());
        long today = java.time.LocalDate.now().toEpochDay();
        if (start == Long.MIN_VALUE) {
            diaryResult.setText("⚠️ Data inizio non valida: usa GG/MM/AAAA, es. 27/12/2026.");
            return;
        }
        Calc.Diary d = Calc.diary(today - start, num(diaryCigs), num(diaryPack),
                num(diaryMl), num(diarySpend));
        if (d.error != null) { diaryResult.setText("⚠️ " + d.error); return; }
        String coilTxt = coil == Long.MIN_VALUE
                ? "data cambio coil non valida (GG/MM/AAAA)"
                : (today - coil) + " giorni dall'ultimo cambio coil"
                  + (today - coil >= 14 ? " — valuta di cambiarla 🔧" : "");
        diaryResult.setText(String.format(Locale.ITALIAN,
                "🎉 %d giorni senza sigarette%n🚭 Sigarette evitate: %d%n"
                + "💶 Avresti speso in sigarette: %.2f €%n💰 Risparmio stimato: %.2f €%n"
                + "💨 Liquido svapato stimato: %.0f ml%n🔧 %s",
                d.days, d.avoided, d.cigCost, d.saving, d.mlTotal, coilTxt));
    }

    // ---------------- Timer maturazione liquidi ----------------
    private LinearLayout buildSteepSection(LinearLayout root) {
        LinearLayout s = card(root, "⏳  Maturazione liquidi");
        s.addView(text("Quando un liquido è pronto ricevi una notifica "
                + "(verso le 9 del giorno pronto, orario approssimativo). "
                + "Solo su questo telefono, niente cloud.", 13, MUTED, false));
        Button notifBtn = button(s, "🔔  ATTIVA NOTIFICHE MATURAZIONE");
        notifBtn.setOnClickListener(v -> requestNotificationPermission());
        notifStatus = text("", 13, MUTED, false);
        s.addView(notifStatus);
        updateNotifStatus();
        steepName = textField(s, "Nome liquido / ricetta", "");
        steepDate = textField(s, "Data miscelazione (GG/MM/AAAA)", todayStr());
        s.addView(label("Tipo aroma (imposta i giorni consigliati)"));
        steepType = spinner(s, Calc.STEEP_TYPES,
                new int[]{0xFFFF8A3D, 0xFFFFD54F, 0xFFB388FF, 0xFFFF7A9E, 0xFF5AA9FF});
        steepDaysF = field(s, "Giorni di maturazione", "3");
        steepType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> a, View v, int pos, long id) {
                steepDaysF.setText(String.valueOf(Calc.steepPresetDays(pos)));
            }
            @Override public void onNothingSelected(AdapterView<?> a) {}
        });
        Button add = button(s, "➕  AGGIUNGI LIQUIDO IN MATURAZIONE");
        add.setOnClickListener(v -> addSteep());
        steepBox = new LinearLayout(this);
        steepBox.setOrientation(LinearLayout.VERTICAL);
        s.addView(steepBox);
        refreshSteep();
        return s;
    }
    private JSONArray loadList(String prefs, String key) {
        try { return new JSONArray(getSharedPreferences(prefs, MODE_PRIVATE).getString(key, "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }
    private void saveList(String prefs, String key, JSONArray arr) {
        getSharedPreferences(prefs, MODE_PRIVATE).edit().putString(key, arr.toString()).apply();
    }
    private void addSteep() {
        long mix = Calc.parseDate(steepDate.getText().toString());
        if (mix == Long.MIN_VALUE) {
            Toast.makeText(this, "Data non valida: usa GG/MM/AAAA.", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            JSONArray arr = loadList("maturazione", "lista");
            JSONObject o = new JSONObject();
            String n = steepName.getText().toString().trim();
            o.put("name", n.isEmpty() ? "Liquido" : n);
            o.put("mix", mix);
            o.put("days", (int) Math.max(0, Math.round(num(steepDaysF))));
            o.put("type", Calc.STEEP_TYPES[steepType.getSelectedItemPosition()]);
            o.put("tasted", false);
            o.put("id", (int) (System.currentTimeMillis() & 0x3fffffff) + arr.length() + 1);
            arr.put(o);
            saveList("maturazione", "lista", arr);
            SteepReceiver.scheduleOne(this, o);
            steepName.setText("");
            refreshSteep();
            Toast.makeText(this, SteepReceiver.notificationsAllowed(this)
                    ? "Liquido aggiunto: ti avviso quando è pronto 🔔"
                    : "Liquido aggiunto. Attiva le notifiche qui sopra per l'avviso.",
                    Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Salvataggio non riuscito.", Toast.LENGTH_SHORT).show();
        }
    }
    private void refreshSteep() {
        if (steepBox == null) return;
        steepBox.removeAllViews();
        JSONArray arr = loadList("maturazione", "lista");
        if (arr.length() == 0) {
            steepBox.addView(text("Nessun liquido in maturazione. Aggiungine uno qui sopra.",
                    14, MUTED, false));
            return;
        }
        long today = java.time.LocalDate.now().toEpochDay();
        for (int i = 0; i < arr.length(); i++) {
            final int idx = i;
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            long mix = o.optLong("mix", today);
            int days = o.optInt("days", 7);
            long rem = Calc.steepRemaining(mix, days, today);
            boolean tasted = o.optBoolean("tasted", false);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, dp(10), 0, dp(10));
            String state = tasted ? "✅ Assaggiato / pronto"
                    : rem > 0 ? "⏳ In maturazione: mancano " + rem + (rem == 1 ? " giorno" : " giorni")
                    : "🎉 Pronto da assaggiare!";
            row.addView(text(o.optString("name", "Liquido") + "  ·  " + o.optString("type", ""),
                    17, TEXT, true));
            row.addView(text("Miscelato " + Calc.formatDate(mix) + " · pronto il "
                    + Calc.formatDate(mix + days) + " (" + days + " giorni)\n" + state,
                    13, rem > 0 && !tasted ? MUTED : ACCENT, false));
            LinearLayout buttons = new LinearLayout(this);
            Button taste = smallButton(tasted ? "Non assaggiato" : "Segna assaggiato");
            taste.setOnClickListener(v -> {
                try {
                    JSONArray a = loadList("maturazione", "lista");
                    JSONObject oo = a.optJSONObject(idx);
                    if (oo != null) {
                        oo.put("tasted", !oo.optBoolean("tasted", false));
                        if (oo.optBoolean("tasted", false))
                            SteepReceiver.cancel(this, oo.optInt("id", 0));
                        else SteepReceiver.scheduleOne(this, oo);
                    }
                    saveList("maturazione", "lista", a);
                    refreshSteep();
                } catch (Exception ignored) {}
            });
            Button delete = deleteButton();
            delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle("Eliminare il liquido?")
                    .setMessage("“" + o.optString("name", "Liquido") + "” verrà cancellato.")
                    .setPositiveButton("Elimina", (d, w) -> {
                        JSONArray a = loadList("maturazione", "lista");
                        JSONObject oo = a.optJSONObject(idx);
                        if (oo != null) SteepReceiver.cancel(this, oo.optInt("id", 0));
                        a.remove(idx);
                        saveList("maturazione", "lista", a);
                        refreshSteep();
                    })
                    .setNegativeButton("Annulla", null).show());
            buttons.addView(taste);
            buttons.addView(delete);
            row.addView(buttons);
            LinearLayout daysRow = new LinearLayout(this);
            Button dayMinus = smallButton("Giorni −1");
            dayMinus.setOnClickListener(v -> changeSteepDays(idx, -1));
            Button dayPlus = smallButton("Giorni +1");
            dayPlus.setOnClickListener(v -> changeSteepDays(idx, 1));
            daysRow.addView(dayMinus);
            daysRow.addView(dayPlus);
            row.addView(daysRow);
            steepBox.addView(row);
        }
    }

    private void changeSteepDays(int idx, int delta) {
        try {
            JSONArray a = loadList("maturazione", "lista");
            JSONObject oo = a.optJSONObject(idx);
            if (oo == null) return;
            oo.put("days", Math.max(0, oo.optInt("days", 7) + delta));
            saveList("maturazione", "lista", a);
            SteepReceiver.scheduleOne(this, oo); // riprogramma con nuova data pronta
            refreshSteep();
        } catch (Exception ignored) {}
    }
    private void updateNotifStatus() {
        if (notifStatus == null) return;
        notifStatus.setText(SteepReceiver.notificationsAllowed(this)
                ? "🔔 Notifiche attive: avviso verso le 9 del giorno pronto."
                : "🔕 Notifiche non attive: tocca il tasto qui sopra per attivarle.");
    }
    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            new AlertDialog.Builder(this)
                    .setTitle("Notifiche maturazione")
                    .setMessage("Vape Pro ti avvisa solo quando un liquido è pronto. "
                            + "Nessuna pubblicità, nessun dato esce dal telefono.")
                    .setPositiveButton("Attiva", (d, w) -> requestPermissions(
                            new String[]{"android.permission.POST_NOTIFICATIONS"}, 41))
                    .setNegativeButton("Non ora", null).show();
        } else {
            SteepReceiver.ensureChannel(this);
            SteepReceiver.scheduleAll(this);
            updateNotifStatus();
            Toast.makeText(this, SteepReceiver.notificationsAllowed(this)
                    ? "Notifiche maturazione attive 🔔"
                    : "Notifiche bloccate: attivala da Impostazioni Android > App > Vape Pro.",
                    Toast.LENGTH_LONG).show();
        }
    }
    @Override public void onRequestPermissionsResult(int requestCode,
            String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 41) {
            SteepReceiver.ensureChannel(this);
            SteepReceiver.scheduleAll(this);
            updateNotifStatus();
            Toast.makeText(this, SteepReceiver.notificationsAllowed(this)
                    ? "Notifiche maturazione attive 🔔"
                    : "Notifiche non attivate: le vedi comunque aprendo l'app.",
                    Toast.LENGTH_LONG).show();
        }
    }

    // ---------------- Inventario aromi e basi ----------------
    private static final String[] INV_TYPES = {"Aroma", "Base nicotina", "PG", "VG",
            "Filo", "Cotone", "Coil pronta", "Altro"};
    private static final int[] INV_COLORS = {0xFFFF7A9E, 0xFFFFB454, 0xFF5AA9FF, 0xFF35D0BA,
            0xFFFFD54F, 0xFFF2F5F8, 0xFF69D98C, 0xFFB388FF};
    private LinearLayout buildInventorySection(LinearLayout root) {
        LinearLayout s = card(root, "📦  Inventario aromi e basi");
        s.addView(text("Solo su questo telefono. Avviso quando scendi sotto soglia.",
                13, MUTED, false));
        invName = textField(s, "Nome articolo", "");
        s.addView(label("Tipo"));
        invType = spinner(s, INV_TYPES, INV_COLORS);
        invQty = field(s, "Quantità (ml per liquidi, pezzi per il resto)", "0");
        invThreshold = field(s, "Soglia avviso (0 = nessun avviso)", "0");
        invExpiry = textField(s, "Scadenza facoltativa (GG/MM/AAAA)", "");
        Button add = button(s, "➕  AGGIUNGI ALL'INVENTARIO");
        add.setOnClickListener(v -> addInventory());
        Button pdfBtn = button(s, "📄  ESPORTA PDF INVENTARIO (STAMPA / SALVA)");
        pdfBtn.setOnClickListener(v -> printInventoryPdf());
        Button shareBtn = button(s, "📤  CONDIVIDI PDF INVENTARIO");
        shareBtn.setOnClickListener(v -> shareInventoryPdf());
        invBox = new LinearLayout(this);
        invBox.setOrientation(LinearLayout.VERTICAL);
        s.addView(invBox);
        refreshInventory();
        return s;
    }
    private void addInventory() {
        try {
            JSONArray arr = loadList("inventario", "lista");
            JSONObject o = new JSONObject();
            String n = invName.getText().toString().trim();
            o.put("name", n.isEmpty() ? "Articolo" : n);
            o.put("type", invType.getSelectedItemPosition());
            o.put("qty", num(invQty));
            o.put("threshold", num(invThreshold));
            o.put("expiry", invExpiry.getText().toString().trim());
            arr.put(o);
            saveList("inventario", "lista", arr);
            invName.setText(""); invQty.setText("0"); invThreshold.setText("0"); invExpiry.setText("");
            refreshInventory();
            Toast.makeText(this, "Articolo aggiunto all'inventario.", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Salvataggio non riuscito.", Toast.LENGTH_SHORT).show();
        }
    }
    private void changeInventoryQty(int idx, double delta) {
        try {
            JSONArray a = loadList("inventario", "lista");
            JSONObject o = a.optJSONObject(idx);
            if (o == null) return;
            o.put("qty", Math.max(0, o.optDouble("qty", 0) + delta));
            saveList("inventario", "lista", a);
            refreshInventory();
        } catch (Exception ignored) {}
    }
    private void refreshInventory() {
        if (invBox == null) return;
        invBox.removeAllViews();
        JSONArray arr = loadList("inventario", "lista");
        if (arr.length() == 0) {
            invBox.addView(text("Inventario vuoto. Aggiungi aromi, basi, filo, cotone…",
                    14, MUTED, false));
            return;
        }
        long today = java.time.LocalDate.now().toEpochDay();
        for (int i = 0; i < arr.length(); i++) {
            final int idx = i;
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            int type = Math.max(0, Math.min(INV_TYPES.length - 1, o.optInt("type", 7)));
            double qty = o.optDouble("qty", 0), thr = o.optDouble("threshold", 0);
            boolean low = Calc.inventoryLow(qty, thr);
            String unit = type <= 3 ? "ml" : "pz";
            String expiry = o.optString("expiry", "");
            long exp = Calc.parseDate(expiry);
            String expTxt = expiry.isEmpty() ? ""
                    : exp == Long.MIN_VALUE ? " · scadenza: " + expiry
                    : exp < today ? " · ⚠️ SCADUTO il " + expiry
                    : " · scade il " + expiry;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, dp(10), 0, dp(10));
            TextView title = text("", 17, TEXT, true);
            title.setText(coloredRow(o.optString("name", "Articolo"),
                    INV_TYPES[type], INV_COLORS[type]));
            row.addView(title);
            row.addView(text(String.format(Locale.ITALIAN, "Quantità: %.1f %s%s%s",
                    qty, unit, low ? "  ⚠️ SOTTO SOGLIA (" + thr + " " + unit + ") — ricompra!"
                            : "", expTxt),
                    13, low ? AMBER : MUTED, low));
            LinearLayout buttons = new LinearLayout(this);
            double step = type <= 3 ? 10 : 1;
            Button minus = smallButton("-" + (int) step);
            minus.setOnClickListener(v -> changeInventoryQty(idx, -step));
            Button minus1 = smallButton("-1");
            minus1.setOnClickListener(v -> changeInventoryQty(idx, -1));
            Button plus1 = smallButton("+1");
            plus1.setOnClickListener(v -> changeInventoryQty(idx, 1));
            Button plus = smallButton("+" + (int) step);
            plus.setOnClickListener(v -> changeInventoryQty(idx, step));
            Button delete = deleteButton();
            delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle("Eliminare l'articolo?")
                    .setMessage("“" + o.optString("name", "Articolo") + "” verrà cancellato.")
                    .setPositiveButton("Elimina", (d, w) -> {
                        JSONArray a = loadList("inventario", "lista");
                        a.remove(idx);
                        saveList("inventario", "lista", a);
                        refreshInventory();
                    })
                    .setNegativeButton("Annulla", null).show());
            buttons.addView(minus); buttons.addView(minus1);
            buttons.addView(plus1); buttons.addView(plus); buttons.addView(delete);
            row.addView(buttons);
            invBox.addView(row);
        }
    }


    // ---------------- PDF inventario (A4, stampa/salvataggio/condivisione) ----------------
    private static final int PDF_W = 595, PDF_H = 842, PDF_ROWS = 26;
    private int inventoryPdfPages(JSONArray arr) {
        return Math.max(1, (arr.length() + PDF_ROWS - 1) / PDF_ROWS);
    }
    private void drawInventoryPage(Canvas c, JSONArray arr, int page) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(Color.WHITE);
        c.drawRect(0, 0, PDF_W, PDF_H, paint);
        paint.setColor(Color.BLACK);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextSize(20);
        c.drawText("Vape Pro - Inventario", 40, 52, paint);
        paint.setTypeface(Typeface.DEFAULT);
        paint.setTextSize(11);
        c.drawText("Data: " + todayStr() + "   ·   Pagina " + (page + 1) + " di "
                + inventoryPdfPages(arr), 40, 72, paint);
        // Intestazione tabella
        int[] colX = {40, 215, 315, 385, 455, 520};
        String[] heads = {"Nome", "Tipo", "Quantità", "Soglia", "Scadenza", "Stato"};
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextSize(10);
        float y = 100;
        for (int i = 0; i < heads.length; i++) c.drawText(heads[i], colX[i], y, paint);
        paint.setStrokeWidth(1.2f);
        c.drawLine(40, y + 6, PDF_W - 40, y + 6, paint);
        paint.setTypeface(Typeface.DEFAULT);
        long today = java.time.LocalDate.now().toEpochDay();
        int start = page * PDF_ROWS;
        int end = Math.min(arr.length(), start + PDF_ROWS);
        if (arr.length() == 0) {
            c.drawText("Inventario vuoto.", 40, y + 30, paint);
        }
        for (int i = start; i < end; i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            int type = Math.max(0, Math.min(INV_TYPES.length - 1, o.optInt("type", 7)));
            double qty = o.optDouble("qty", 0), thr = o.optDouble("threshold", 0);
            String unit = type <= 3 ? "ml" : "pz";
            String expiry = o.optString("expiry", "");
            String status = Calc.inventoryStatus(qty, thr, Calc.parseDate(expiry), today);
            // Riga logica completa (stessa usata nei test desktop)
            String row = Calc.inventoryPdfRow(o.optString("name", "Articolo"),
                    INV_TYPES[type], qty, unit, thr, expiry, status);
            y += 24;
            paint.setColor("OK".equals(status) ? Color.BLACK : Color.parseColor("#B00020"));
            String[] cells = {
                clip(o.optString("name", "Articolo"), 24),
                clip(INV_TYPES[type], 14),
                String.format(Locale.ITALIAN, "%.1f %s", qty, unit),
                String.format(Locale.ITALIAN, "%.1f %s", thr, unit),
                expiry.isEmpty() ? "-" : expiry,
                clip(status, 12)};
            for (int j = 0; j < cells.length; j++) c.drawText(cells[j], colX[j], y, paint);
            paint.setColor(Color.LTGRAY);
            paint.setStrokeWidth(0.5f);
            c.drawLine(40, y + 6, PDF_W - 40, y + 6, paint);
            paint.setColor(Color.BLACK);
            if (row.isEmpty()) { /* mai: riga sempre valorizzata */ }
        }
        paint.setColor(Color.DKGRAY);
        paint.setTextSize(9);
        c.drawText("Powered by Fabio Matacena e Fabio De Leo", 40, PDF_H - 36, paint);
        String v = "v" + appVersion();
        c.drawText(v, PDF_W - 40 - paint.measureText(v), PDF_H - 36, paint);
    }
    private String clip(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
    private File writeInventoryPdfFile() throws IOException {
        JSONArray arr = loadList("inventario", "lista");
        PdfDocument doc = new PdfDocument();
        try {
            for (int pg = 0; pg < inventoryPdfPages(arr); pg++) {
                PdfDocument.Page page = doc.startPage(
                        new PdfDocument.PageInfo.Builder(PDF_W, PDF_H, pg).create());
                drawInventoryPage(page.getCanvas(), arr, pg);
                doc.finishPage(page);
            }
            File f = new File(getCacheDir(), PdfShareProvider.FILE_NAME);
            FileOutputStream out = new FileOutputStream(f);
            doc.writeTo(out);
            out.close();
            return f;
        } finally {
            doc.close();
        }
    }
    private void shareInventoryPdf() {
        try {
            writeInventoryPdfFile();
            Uri uri = Uri.parse("content://" + PdfShareProvider.AUTHORITY
                    + "/" + PdfShareProvider.FILE_NAME);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("application/pdf");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.putExtra(Intent.EXTRA_SUBJECT, "Vape Pro - Inventario " + todayStr());
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "Condividi PDF inventario"));
        } catch (Exception e) {
            Toast.makeText(this, "PDF non riuscito: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }
    private void printInventoryPdf() {
        final JSONArray arr = loadList("inventario", "lista");
        PrintManager pm = (PrintManager) getSystemService(PRINT_SERVICE);
        if (pm == null) { shareInventoryPdf(); return; }
        PrintDocumentAdapter adapter = new PrintDocumentAdapter() {
            @Override public void onLayout(PrintAttributes oldA, PrintAttributes newA,
                    CancellationSignal signal, LayoutResultCallback cb, android.os.Bundle extras) {
                if (signal.isCanceled()) { cb.onLayoutCancelled(); return; }
                cb.onLayoutFinished(new PrintDocumentInfo.Builder("Vape-Pro-Inventario.pdf")
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(inventoryPdfPages(arr)).build(), true);
            }
            @Override public void onWrite(PageRange[] pages, ParcelFileDescriptor dest,
                    CancellationSignal signal, WriteResultCallback cb) {
                PdfDocument doc = new PdfDocument();
                try {
                    for (int pg = 0; pg < inventoryPdfPages(arr); pg++) {
                        if (signal.isCanceled()) { cb.onWriteCancelled(); return; }
                        PdfDocument.Page page = doc.startPage(
                                new PdfDocument.PageInfo.Builder(PDF_W, PDF_H, pg).create());
                        drawInventoryPage(page.getCanvas(), arr, pg);
                        doc.finishPage(page);
                    }
                    FileOutputStream out = new FileOutputStream(dest.getFileDescriptor());
                    doc.writeTo(out);
                    out.flush();
                    cb.onWriteFinished(new PageRange[]{PageRange.ALL_PAGES});
                } catch (Exception e) {
                    cb.onWriteFailed(e.getMessage());
                } finally {
                    doc.close();
                }
            }
        };
        pm.print("Vape Pro - Inventario", adapter,
                new PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4).build());
    }

    // ---------------- Ricette ----------------
    private LinearLayout buildRecipesSection(LinearLayout root) {
        LinearLayout s = card(root, "📒  Ricette salvate");
        s.addView(text("Solo su questo telefono. Condividi una ricetta con un amico "
                + "in testo (WhatsApp ecc.): lui la incolla qui con Importa da testo.", 13, MUTED, false));
        Button importText = button(s, "📥  IMPORTA RICETTA DA TESTO INCOLLATO");
        importText.setOnClickListener(v -> askImportRecipeText());
        s.addView(subHead("Backup completo (ricette, diario, maturazioni, inventario)"));
        s.addView(text("Esporta un file JSON da conservare o passare a un altro telefono. "
                + "Nessun cloud, nessun permesso storage: scegli tu dove salvarlo.", 13, MUTED, false));
        Button exp = button(s, "💾  ESPORTA BACKUP (FILE JSON)");
        exp.setOnClickListener(v -> exportBackupFile());
        Button expShare = button(s, "📤  CONDIVIDI BACKUP");
        expShare.setOnClickListener(v -> shareBackup());
        Button imp = button(s, "⬆  IMPORTA / RIPRISTINA BACKUP");
        imp.setOnClickListener(v -> importBackupFile());
        recipesBox = new LinearLayout(this);
        recipesBox.setOrientation(LinearLayout.VERTICAL);
        s.addView(recipesBox);
        refreshRecipes();
        return s;
    }

    private void askSaveRecipe() {
        calculateLiquid();
        if (lastLiquidText.isEmpty()) {
            Toast.makeText(this, "Prima correggi i valori del liquido.", Toast.LENGTH_SHORT).show();
            return;
        }
        EditText name = new EditText(this);
        name.setHint("Nome ricetta");
        new AlertDialog.Builder(this)
                .setTitle("Salva ricetta")
                .setView(name)
                .setPositiveButton("Salva", (d, w) -> {
                    String n = name.getText().toString().trim();
                    if (n.isEmpty()) n = "Ricetta";
                    try {
                        JSONArray arr = loadRecipes();
                        JSONObject o = new JSONObject();
                        o.put("name", n);
                        o.put("total", total.getText().toString());
                        o.put("targetNic", targetNic.getText().toString());
                        o.put("baseNic", baseNic.getText().toString());
                        o.put("pg", pg.getText().toString());
                        o.put("basePg", basePg.getText().toString());
                        // compatibilità vecchia versione (un solo aroma)
                        o.put("aroma", aromaPct[0].getText().toString());
                        o.put("aromaPg", aromaPgF[0].getText().toString());
                        for (int i = 0; i < 3; i++) {
                            o.put("aromaName" + i, aromaName[i].getText().toString());
                            o.put("aromaPct" + i, aromaPct[i].getText().toString());
                            o.put("aromaPg" + i, aromaPgF[i].getText().toString());
                        }
                        o.put("result", lastLiquidText);
                        arr.put(o);
                        saveRecipes(arr);
                        refreshRecipes();
                        Toast.makeText(this, "Ricetta salvata sul telefono.", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        Toast.makeText(this, "Salvataggio non riuscito.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Annulla", null)
                .show();
    }

    private void refreshRecipes() {
        if (recipesBox == null) return;
        recipesBox.removeAllViews();
        JSONArray arr = loadRecipes();
        if (arr.length() == 0) {
            recipesBox.addView(text("Nessuna ricetta salvata. Calcola un liquido e tocca “Salva come ricetta”.", 14, MUTED, false));
            return;
        }
        for (int i = 0; i < arr.length(); i++) {
            final int idx = i;
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, dp(10), 0, dp(10));
            row.addView(text(o.optString("name", "Ricetta"), 17, TEXT, true));
            row.addView(text(o.optString("result", ""), 13, MUTED, false));
            LinearLayout buttons = new LinearLayout(this);
            Button open = smallButton("Apri");
            open.setOnClickListener(v -> {
                total.setText(o.optString("total", ""));
                targetNic.setText(o.optString("targetNic", ""));
                baseNic.setText(o.optString("baseNic", ""));
                pg.setText(o.optString("pg", ""));
                basePg.setText(o.optString("basePg", "100"));
                if (o.has("aromaPct0")) {
                    for (int k = 0; k < 3; k++) {
                        aromaName[k].setText(o.optString("aromaName" + k, ""));
                        aromaPct[k].setText(o.optString("aromaPct" + k, "0"));
                        aromaPgF[k].setText(o.optString("aromaPg" + k, "100"));
                    }
                } else {
                    // ricetta salvata con la vecchia versione: un solo aroma
                    aromaName[0].setText("Aroma");
                    aromaPct[0].setText(o.optString("aroma", ""));
                    aromaPgF[0].setText(o.optString("aromaPg", "100"));
                    aromaName[1].setText(""); aromaPct[1].setText("0"); aromaPgF[1].setText("100");
                    aromaName[2].setText(""); aromaPct[2].setText("0"); aromaPgF[2].setText("100");
                }
                calculateLiquid();
                showSection(0);
                Toast.makeText(this, "Ricetta caricata in Liquido.", Toast.LENGTH_SHORT).show();
            });
            Button delete = deleteButton();
            delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle("Eliminare la ricetta?")
                    .setMessage("“" + o.optString("name", "Ricetta") + "” verrà cancellata da questo telefono.")
                    .setPositiveButton("Elimina", (d, w) -> {
                        JSONArray a = loadRecipes();
                        a.remove(idx);
                        saveRecipes(a);
                        refreshRecipes();
                    })
                    .setNegativeButton("Annulla", null)
                    .show());
            Button share = smallButton("Condividi");
            share.setOnClickListener(v -> shareRecipeText(recipeDataFromJson(o)));
            buttons.addView(open);
            buttons.addView(share);
            buttons.addView(delete);
            row.addView(buttons);
            recipesBox.addView(row);
        }
    }


    // ---------------- Condivisione ricetta ----------------
    private DataTools.RecipeData currentRecipeData(String name) {
        DataTools.RecipeData r = new DataTools.RecipeData();
        r.name = name;
        r.total = total.getText().toString();
        r.targetNic = targetNic.getText().toString();
        r.baseNic = baseNic.getText().toString();
        r.pg = pg.getText().toString();
        r.basePg = basePg.getText().toString();
        for (int i = 0; i < 3; i++) {
            r.aromaName[i] = aromaName[i].getText().toString();
            r.aromaPct[i] = aromaPct[i].getText().toString();
            r.aromaPg[i] = aromaPgF[i].getText().toString();
        }
        return r;
    }
    private DataTools.RecipeData recipeDataFromJson(JSONObject o) {
        DataTools.RecipeData r = new DataTools.RecipeData();
        r.name = o.optString("name", "Ricetta");
        r.total = o.optString("total", "");
        r.targetNic = o.optString("targetNic", "");
        r.baseNic = o.optString("baseNic", "");
        r.pg = o.optString("pg", "");
        r.basePg = o.optString("basePg", "100");
        if (o.has("aromaPct0")) {
            for (int i = 0; i < 3; i++) {
                r.aromaName[i] = o.optString("aromaName" + i, "");
                r.aromaPct[i] = o.optString("aromaPct" + i, "0");
                r.aromaPg[i] = o.optString("aromaPg" + i, "100");
            }
        } else {
            r.aromaName[0] = "Aroma";
            r.aromaPct[0] = o.optString("aroma", "0");
            r.aromaPg[0] = o.optString("aromaPg", "100");
        }
        return r;
    }
    private void shareCurrentRecipe() {
        calculateLiquid();
        if (lastLiquidText.isEmpty()) {
            Toast.makeText(this, "Prima correggi i valori del liquido.", Toast.LENGTH_SHORT).show();
            return;
        }
        EditText name = new EditText(this);
        name.setHint("Nome ricetta da condividere");
        new AlertDialog.Builder(this)
                .setTitle("Condividi ricetta")
                .setView(name)
                .setPositiveButton("Condividi", (d, w) -> {
                    String n = name.getText().toString().trim();
                    shareRecipeText(currentRecipeData(n.isEmpty() ? "Ricetta" : n));
                })
                .setNegativeButton("Annulla", null).show();
    }
    private void shareRecipeText(DataTools.RecipeData r) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_SUBJECT, "Vape Pro - Ricetta: " + r.name);
        i.putExtra(Intent.EXTRA_TEXT, DataTools.recipeShareText(r));
        startActivity(Intent.createChooser(i, "Condividi ricetta"));
    }
    private void askImportRecipeText() {
        EditText input = new EditText(this);
        input.setHint("Incolla qui la ricetta condivisa da Vape Pro");
        input.setMinLines(6);
        input.setGravity(Gravity.TOP);
        // Precompila dagli appunti se c'è testo (nessun permesso speciale)
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip().getItemCount() > 0) {
                CharSequence cs = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
                if (cs != null && cs.toString().contains("Vape Pro")) input.setText(cs.toString());
            }
        } catch (Exception ignored) {}
        new AlertDialog.Builder(this)
                .setTitle("Importa ricetta da testo")
                .setView(input)
                .setPositiveButton("Importa e salva", (d, w) -> {
                    try {
                        DataTools.RecipeData r = DataTools.parseRecipeText(input.getText().toString());
                        JSONArray arr = loadRecipes();
                        arr.put(recipeJson(r));
                        saveRecipes(arr);
                        refreshRecipes();
                        Toast.makeText(this, "Ricetta “" + r.name + "” importata e salvata.",
                                Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Annulla", null).show();
    }
    private JSONObject recipeJson(DataTools.RecipeData r) throws Exception {
        JSONObject o = new JSONObject();
        o.put("name", r.name);
        o.put("total", r.total); o.put("targetNic", r.targetNic);
        o.put("baseNic", r.baseNic); o.put("pg", r.pg); o.put("basePg", r.basePg);
        o.put("aroma", r.aromaPct[0]); o.put("aromaPg", r.aromaPg[0]);
        for (int i = 0; i < 3; i++) {
            o.put("aromaName" + i, r.aromaName[i]);
            o.put("aromaPct" + i, r.aromaPct[i]);
            o.put("aromaPg" + i, r.aromaPg[i]);
        }
        o.put("result", DataTools.recipeShareText(r));
        return o;
    }

    // ---------------- Backup completo JSON ----------------
    private static final int REQ_EXPORT_BACKUP = 51;
    private static final int REQ_IMPORT_BACKUP = 52;

    private String backupFileName() {
        java.time.LocalDate d = java.time.LocalDate.now();
        return String.format(Locale.ROOT, "Vape-Pro-backup-%04d-%02d-%02d.json",
                d.getYear(), d.getMonthValue(), d.getDayOfMonth());
    }
    private Map<String, Object> backupMap() throws Exception {
        // Salva prima lo stato corrente del diario dai campi a schermo
        calculateDiary();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("app", "Vape Pro");
        m.put("type", "backup");
        m.put("formatVersion", 1);
        m.put("appVersion", appVersion());
        m.put("exportedAt", todayStr());
        m.put("recipes", DataTools.parseJson(loadRecipes().toString()));
        m.put("steeping", DataTools.parseJson(loadList("maturazione", "lista").toString()));
        m.put("inventory", DataTools.parseJson(loadList("inventario", "lista").toString()));
        Map<String, Object> diary = new LinkedHashMap<>();
        SharedPreferences p = getSharedPreferences("diario", MODE_PRIVATE);
        for (String k : new String[]{"start", "cigs", "pack", "ml", "spend", "coil"})
            if (p.contains(k)) diary.put(k, p.getString(k, ""));
        m.put("diary", diary);
        Map<String, Object> settings = new LinkedHashMap<>();
        settings.put("notificationsAllowed", SteepReceiver.notificationsAllowed(this));
        m.put("settings", settings);
        return m;
    }
    private String backupJson() throws Exception {
        return DataTools.stringifyJson(backupMap()) + "\n";
    }
    private void exportBackupFile() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("application/json");
        i.putExtra(Intent.EXTRA_TITLE, backupFileName());
        try { startActivityForResult(i, REQ_EXPORT_BACKUP); }
        catch (Exception e) { shareBackup(); }
    }
    private void shareBackup() {
        try {
            String name = backupFileName();
            File f = new File(getCacheDir(), name);
            FileOutputStream out = new FileOutputStream(f);
            out.write(backupJson().getBytes(StandardCharsets.UTF_8));
            out.close();
            Uri uri = Uri.parse("content://" + PdfShareProvider.AUTHORITY + "/" + name);
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("application/json");
            i.putExtra(Intent.EXTRA_STREAM, uri);
            i.putExtra(Intent.EXTRA_SUBJECT, "Vape Pro - Backup " + todayStr());
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, "Condividi backup Vape Pro"));
        } catch (Exception e) {
            Toast.makeText(this, "Backup non riuscito: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    private void importBackupFile() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES,
                new String[]{"application/json", "text/plain", "application/octet-stream"});
        try { startActivityForResult(i, REQ_IMPORT_BACKUP); }
        catch (Exception e) {
            Toast.makeText(this, "Selettore file non disponibile.", Toast.LENGTH_LONG).show();
        }
    }
    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == REQ_EXPORT_BACKUP) {
            try {
                FileOutputStream out = (FileOutputStream)
                        getContentResolver().openOutputStream(uri, "wt");
                if (out == null) throw new IOException("File non scrivibile.");
                out.write(backupJson().getBytes(StandardCharsets.UTF_8));
                out.close();
                Toast.makeText(this, "Backup salvato: " + backupFileName(), Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "Salvataggio backup non riuscito: " + e.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == REQ_IMPORT_BACKUP) {
            try {
                InputStream in = getContentResolver().openInputStream(uri);
                if (in == null) throw new IOException("File non leggibile.");
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[8192]; int n;
                while ((n = in.read(buf)) > 0) {
                    bos.write(buf, 0, n);
                    if (bos.size() > 5 * 1024 * 1024)
                        throw new IOException("File troppo grande per un backup Vape Pro.");
                }
                in.close();
                Map<String, Object> backup = DataTools.validateBackup(
                        new String(bos.toByteArray(), StandardCharsets.UTF_8));
                confirmRestore(backup);
            } catch (IllegalArgumentException e) {
                Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "Importazione non riuscita: " + e.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        }
    }
    private void confirmRestore(final Map<String, Object> backup) {
        new AlertDialog.Builder(this)
                .setTitle("Ripristinare il backup?")
                .setMessage(DataTools.backupSummary(backup)
                        + "\n\nUnisci: aggiunge senza duplicare, tiene i tuoi dati attuali."
                        + "\nSostituisci: cancella i dati attuali e mette solo quelli del backup.")
                .setPositiveButton("Unisci (consigliato)", (d, w) -> applyRestore(backup, true))
                .setNegativeButton("Annulla", null)
                .setNeutralButton("Sostituisci", (d, w) -> new AlertDialog.Builder(this)
                        .setTitle("Sostituire tutto?")
                        .setMessage("Ricette, diario, maturazioni e inventario attuali "
                                + "verranno sostituiti da quelli del backup. Continuare?")
                        .setPositiveButton("Sì, sostituisci", (d2, w2) -> applyRestore(backup, false))
                        .setNegativeButton("Annulla", null).show())
                .show();
    }
    @SuppressWarnings("unchecked")
    private void applyRestore(Map<String, Object> backup, boolean merge) {
        try {
            java.util.List<Object> recipes = (java.util.List<Object>) backup.get("recipes");
            java.util.List<Object> steep = (java.util.List<Object>) backup.get("steeping");
            java.util.List<Object> inv = (java.util.List<Object>) backup.get("inventory");
            if (merge) {
                recipes = DataTools.mergeLists(
                        (java.util.List<Object>) DataTools.parseJson(loadRecipes().toString()), recipes);
                steep = DataTools.mergeLists(
                        (java.util.List<Object>) DataTools.parseJson(loadList("maturazione", "lista").toString()), steep);
                inv = DataTools.mergeLists(
                        (java.util.List<Object>) DataTools.parseJson(loadList("inventario", "lista").toString()), inv);
            }
            saveRecipes(new JSONArray(DataTools.stringifyJson(recipes)));
            saveList("maturazione", "lista", new JSONArray(DataTools.stringifyJson(steep)));
            saveList("inventario", "lista", new JSONArray(DataTools.stringifyJson(inv)));
            Map<String, Object> diary = (Map<String, Object>) backup.get("diary");
            if (diary != null && (!merge || !diary.isEmpty())) {
                SharedPreferences.Editor e = getSharedPreferences("diario", MODE_PRIVATE).edit();
                if (!merge) e.clear();
                for (String k : new String[]{"start", "cigs", "pack", "ml", "spend", "coil"})
                    if (diary.get(k) != null) e.putString(k, String.valueOf(diary.get(k)));
                e.apply();
                SharedPreferences p = getSharedPreferences("diario", MODE_PRIVATE);
                diaryStart.setText(p.getString("start", todayStr()));
                diaryCigs.setText(p.getString("cigs", "20"));
                diaryPack.setText(p.getString("pack", "6"));
                diaryMl.setText(p.getString("ml", "5"));
                diarySpend.setText(p.getString("spend", "0"));
                diaryCoil.setText(p.getString("coil", todayStr()));
            }
            // Riprogramma le notifiche maturazione sui dati ripristinati
            SteepReceiver.ensureChannel(this);
            SteepReceiver.scheduleAll(this);
            refreshRecipes();
            refreshSteep();
            refreshInventory();
            calculateDiary();
            Toast.makeText(this, merge ? "Backup unito ai tuoi dati ✓"
                    : "Backup ripristinato ✓", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Ripristino non riuscito: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private JSONArray loadRecipes() {
        SharedPreferences p = getSharedPreferences(PREFS, MODE_PRIVATE);
        try { return new JSONArray(p.getString(KEY, "[]")); }
        catch (Exception e) { return new JSONArray(); }
    }

    private void saveRecipes(JSONArray arr) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply();
    }

    // ---------------- Diagrammi originali ----------------
    /** Boccetta con livelli proporzionali: VG, PG, aromi, base nicotina (dal basso). */
    static class BottleView extends View {
        private final double[] fr = new double[4];
        private final int[] colors = {BLUE, ACCENT, PINK, AMBER};
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        BottleView(Context c) { super(c); }
        void setFractions(double vg, double pg, double aroma, double base) {
            fr[0] = vg; fr[1] = pg; fr[2] = aroma; fr[3] = base;
            invalidate();
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            float bw = Math.min(w * 0.42f, h * 0.62f);
            float left = (w - bw) / 2f, right = left + bw;
            float top = h * 0.22f, bottom = h * 0.96f;
            // tappo e collo
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(MUTED);
            canvas.drawRoundRect(new RectF(left + bw * 0.30f, h * 0.02f, right - bw * 0.30f, h * 0.13f), 8, 8, paint);
            canvas.drawRect(left + bw * 0.38f, h * 0.13f, right - bw * 0.38f, top, paint);
            // corpo con livelli
            Path body = new Path();
            body.addRoundRect(new RectF(left, top, right, bottom), 26, 26, Path.Direction.CW);
            canvas.save();
            canvas.clipPath(body);
            paint.setColor(CARD2);
            canvas.drawRect(left, top, right, bottom, paint);
            double sum = fr[0] + fr[1] + fr[2] + fr[3];
            if (sum > 0) {
                float y = bottom;
                for (int i = 0; i < 4; i++) {
                    float lh = (float) ((bottom - top) * fr[i] / sum);
                    if (lh > 0) {
                        paint.setColor(colors[i]);
                        canvas.drawRect(left, y - lh, right, y, paint);
                        y -= lh;
                    }
                }
            }
            // riflesso
            paint.setColor(Color.argb(70, 255, 255, 255));
            canvas.drawRoundRect(new RectF(left + bw * 0.12f, top + 14, left + bw * 0.24f, bottom - 14), 12, 12, paint);
            canvas.restore();
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(4f);
            paint.setColor(MUTED);
            canvas.drawPath(body, paint);
            // tacche ml ai lati
            paint.setStrokeWidth(3f);
            for (int i = 1; i <= 3; i++) {
                float y = top + (bottom - top) * i / 4f;
                canvas.drawLine(right + 10, y, right + 34, y, paint);
            }
        }
    }

    /** Diagramma coil originale: spire secondo il numero inserito, gambette e basetta. */
    static class CoilView extends View {
        private double wraps = 6;
        private int count = 1;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        CoilView(Context c) { super(c); }
        void setCoil(double wraps, int count) {
            this.wraps = wraps > 0 ? wraps : 6;
            this.count = Math.max(1, count);
            invalidate();
        }
        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth(), h = getHeight();
            int rows = count == 4 ? 2 : count;
            int cols = count == 4 ? 2 : 1;
            float cellW = w / cols, cellH = h / rows;
            for (int r = 0; r < rows; r++)
                for (int c = 0; c < cols; c++)
                    drawOne(canvas, c * cellW, r * cellH, cellW, cellH);
        }
        private void drawOne(Canvas canvas, float ox, float oy, float w, float h) {
            float cy = oy + h * 0.42f;
            float coilW = w * 0.62f;
            float startX = ox + (w - coilW) / 2f;
            float radiusY = h * 0.26f;
            int loops = (int) Math.max(2, Math.min(14, Math.round(wraps)));
            float step = coilW / loops;
            // basetta
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(CARD2);
            canvas.drawRoundRect(new RectF(ox + w * 0.18f, oy + h * 0.82f, ox + w * 0.82f, oy + h * 0.94f), 10, 10, paint);
            // gambette
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(Math.max(5f, h * 0.045f));
            paint.setColor(AMBER);
            canvas.drawLine(startX, cy + radiusY * 0.7f, ox + w * 0.34f, oy + h * 0.84f, paint);
            canvas.drawLine(startX + coilW, cy + radiusY * 0.7f, ox + w * 0.66f, oy + h * 0.84f, paint);
            // spire: ellissi sovrapposte
            paint.setColor(ACCENT);
            for (int i = 0; i < loops; i++) {
                float cx = startX + step * (i + 0.5f);
                canvas.drawOval(new RectF(cx - step * 0.62f, cy - radiusY, cx + step * 0.62f, cy + radiusY), paint);
            }
            // nucleo cotone
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(Color.argb(55, 255, 255, 255));
            canvas.drawRoundRect(new RectF(startX - step * 0.4f, cy - radiusY * 0.45f,
                    startX + coilW + step * 0.4f, cy + radiusY * 0.45f), radiusY * 0.45f, radiusY * 0.45f, paint);
        }
    }


    // ---------------- Calcolatrice svapo ----------------
    private void showCalculator() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(14), dp(16), dp(10));
        box.setBackgroundColor(BG);

        TextView head = text("💧  Calcolatrice svapo  💨", 19, ACCENT, true);
        head.setGravity(Gravity.CENTER);
        box.addView(head);
        TextView sub = text("~  ~  ~  per liquidi, coil e conti veloci  ~  ~  ~", 12, MUTED, false);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(2), 0, dp(10));
        box.addView(sub);

        final TextView display = text(calcExpr.isEmpty() ? "0" : calcExpr, 30, TEXT, true);
        display.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        display.setSingleLine(false);
        display.setIncludeFontPadding(true);
        display.setMinHeight(dp(64));
        display.setPadding(dp(14), dp(12), dp(14), dp(12));
        GradientDrawable dbg = new GradientDrawable();
        dbg.setColor(CARD2); dbg.setCornerRadius(dp(14));
        dbg.setStroke(dp(1), ACCENT);
        display.setBackground(dbg);
        box.addView(display);

        final TextView history = text("", 13, MUTED, false);
        history.setGravity(Gravity.END);
        history.setPadding(0, dp(8), 0, dp(4));
        box.addView(history);
        updateCalcHistory(history);

        String[][] keys = {
                {"C", "(", ")", "÷"},
                {"7", "8", "9", "×"},
                {"4", "5", "6", "−"},
                {"1", "2", "3", "+"},
                {"±", "0", ",", "%"},
                {"⌫", "=", "", ""},
        };
        for (String[] row : keys) {
            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = 0; i < row.length; i++) {
                final String k = row[i];
                if (k.isEmpty()) {
                    View spacer = new View(this);
                    spacer.setLayoutParams(new LinearLayout.LayoutParams(0, dp(56), 1f));
                    r.addView(spacer);
                    continue;
                }
                Button b = new Button(this);
                b.setText(k);
                b.setAllCaps(false);
                b.setSingleLine(true);
                b.setIncludeFontPadding(true);
                b.setMinWidth(0); b.setMinimumWidth(0);
                b.setMinHeight(0); b.setMinimumHeight(0);
                b.setPadding(dp(2), dp(14), dp(2), dp(14));
                boolean op = "÷×−+%()±".contains(k);
                boolean eq = k.equals("=");
                boolean clear = k.equals("C") || k.equals("⌫");
                b.setTextSize(eq || clear ? 20 : 19);
                b.setTypeface(Typeface.DEFAULT_BOLD);
                b.setTextColor(eq ? Color.BLACK : clear ? PINK : op ? AMBER : TEXT);
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(eq ? ACCENT : CARD2);
                bg.setCornerRadius(dp(12));
                if (op) bg.setStroke(dp(1), AMBER);
                b.setBackground(bg);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, k.equals("=") ? 2f : 1f);
                lp.setMargins(dp(3), dp(3), dp(3), dp(3));
                b.setLayoutParams(lp);
                b.setOnClickListener(v -> calcKey(k, display, history));
                r.addView(b);
                if (k.equals("=")) break;
            }
            box.addView(r);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.addView(box);

        final AlertDialog dlg = new AlertDialog.Builder(this)
                .setView(scroll)
                .setPositiveButton("Usa risultato nel liquido", null)
                .setNeutralButton("Copia risultato", null)
                .setNegativeButton("Chiudi", null)
                .create();
        dlg.setOnShowListener(d -> {
            dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                Double val = calcCurrentValue(display);
                if (val == null) return;
                total.setText(fmtCalc(val));
                showSection(0);
                calculateLiquid();
                Toast.makeText(this, "Risultato inserito come quantità finale del liquido (ml).",
                        Toast.LENGTH_LONG).show();
                dlg.dismiss();
            });
            dlg.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> {
                Double val = calcCurrentValue(display);
                if (val == null) return;
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Vape PRO", fmtCalc(val)));
                Toast.makeText(this, "Risultato copiato: " + fmtCalc(val), Toast.LENGTH_SHORT).show();
            });
        });
        dlg.show();
    }

    private Double calcCurrentValue(TextView display) {
        try {
            double v = Calc.evalExpression(calcExpr);
            calcExpr = fmtCalc(v);
            calcJustEvaluated = true;
            display.setText(calcExpr);
            return v;
        } catch (Exception ex) {
            Toast.makeText(this, ex.getMessage(), Toast.LENGTH_SHORT).show();
            return null;
        }
    }

    private void calcKey(String k, TextView display, TextView history) {
        if (k.equals("C")) {
            calcExpr = "";
            calcJustEvaluated = false;
        } else if (k.equals("⌫")) {
            if (!calcExpr.isEmpty()) calcExpr = calcExpr.substring(0, calcExpr.length() - 1);
            calcJustEvaluated = false;
        } else if (k.equals("=")) {
            if (calcExpr.isEmpty()) return;
            try {
                double v = Calc.evalExpression(calcExpr);
                String line = calcExpr + " = " + fmtCalc(v);
                calcHistory.add(0, line);
                while (calcHistory.size() > 8) calcHistory.remove(calcHistory.size() - 1);
                calcExpr = fmtCalc(v);
                calcJustEvaluated = true;
                updateCalcHistory(history);
            } catch (Exception ex) {
                Toast.makeText(this, ex.getMessage(), Toast.LENGTH_SHORT).show();
                return;
            }
        } else if (k.equals("±")) {
            if (calcExpr.isEmpty()) calcExpr = "-";
            else if (calcExpr.startsWith("-(") && calcExpr.endsWith(")"))
                calcExpr = calcExpr.substring(2, calcExpr.length() - 1);
            else calcExpr = "-(" + calcExpr + ")";
            calcJustEvaluated = false;
        } else {
            boolean digitOrDot = Character.isDigit(k.charAt(0)) || k.equals(",") || k.equals("(");
            if (calcJustEvaluated && digitOrDot) calcExpr = "";
            calcJustEvaluated = false;
            calcExpr += k;
        }
        display.setText(calcExpr.isEmpty() ? "0" : calcExpr);
    }

    private void updateCalcHistory(TextView history) {
        if (calcHistory.isEmpty()) {
            history.setText("Cronologia: nessun calcolo in questa sessione.");
            return;
        }
        StringBuilder sb = new StringBuilder();
        int n = Math.min(5, calcHistory.size());
        for (int i = 0; i < n; i++) {
            if (i > 0) sb.append("\n");
            sb.append(calcHistory.get(i));
        }
        history.setText(sb.toString());
    }

    private String fmtCalc(double v) {
        if (v == Math.rint(v) && Math.abs(v) < 1e15)
            return String.format(Locale.ITALIAN, "%.0f", v);
        String s = String.format(Locale.ITALIAN, "%.8f", v);
        while (s.contains(",") && s.endsWith("0")) s = s.substring(0, s.length() - 1);
        if (s.endsWith(",")) s = s.substring(0, s.length() - 1);
        return s;
    }

    // ---------------- Helper UI ----------------
    private LinearLayout card(LinearLayout root, String heading) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(14), dp(14), dp(14), dp(16));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD);
        bg.setCornerRadius(dp(16));
        c.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(14);
        c.setLayoutParams(lp);
        c.addView(text(heading, 18, TEXT, true));
        root.addView(c);
        return c;
    }

    private TextView label(String s) {
        TextView l = text(s, 13, MUTED, false);
        l.setPadding(0, dp(12), 0, dp(2));
        return l;
    }

    private TextView subHead(String s) {
        TextView l = text(s, 15, ACCENT, true);
        l.setPadding(0, dp(16), 0, 0);
        return l;
    }

    private EditText field(LinearLayout parent, String label, String value) {
        parent.addView(label(label));
        EditText e = baseEdit(value);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        parent.addView(e);
        return e;
    }

    private EditText textField(LinearLayout parent, String label, String value) {
        parent.addView(label(label));
        EditText e = baseEdit(value);
        e.setInputType(InputType.TYPE_CLASS_TEXT);
        parent.addView(e);
        return e;
    }

    private EditText baseEdit(String value) {
        EditText e = new EditText(this);
        e.setText(value);
        e.setTextColor(TEXT);
        e.setHintTextColor(MUTED);
        e.setTextSize(16);
        e.setSingleLine(true);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD2);
        bg.setCornerRadius(dp(10));
        e.setBackground(bg);
        e.setIncludeFontPadding(true);
        e.setPadding(dp(12), dp(14), dp(12), dp(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(4);
        e.setLayoutParams(lp);
        return e;
    }

    // Colori categorie materiali: intuito immediato nelle tendine.
    private static int materialColor(int pos) {
        if (pos <= 1) return 0xFFFF8A3D;          // Kanthal: arancio
        if (pos <= 3) return 0xFFFFD54F;          // Nichrome: giallo
        if (pos <= 9) return 0xFF5AA9FF;          // Acciai SS: azzurro
        if (pos <= 11) return 0xFFB388FF;         // Titanio: viola
        if (pos == 12) return 0xFFFF5A76;         // Nickel Ni200: rosso-rosa, solo TC
        if (pos <= 15) return 0xFF69D98C;         // Nifethal / Resistherm: verde
        return 0xFFC9A7B8;                        // Zirconio / Tungsteno: grigio-rosa
    }
    private static int darkTint(int color) {
        int r = (int) (Color.red(color) * 0.22f), g = (int) (Color.green(color) * 0.22f),
            b = (int) (Color.blue(color) * 0.22f);
        return Color.rgb(r + 12, g + 14, b + 18);
    }
    private static String modeLabel(int pos) {
        int m = Calc.MATERIAL_MODE[pos];
        return m == 0 ? "Potenza" : m == 1 ? "Potenza o TC" : m == 2 ? "Solo TC" : "TC consigliato";
    }
    private CharSequence colorLegend() {
        String[] names = {"Kanthal", "Nichrome", "Acciai SS", "Titanio", "Nickel (solo TC)",
                "Nifethal/Resistherm", "Zirconio/Tungsteno"};
        int[] cols = {0xFFFF8A3D, 0xFFFFD54F, 0xFF5AA9FF, 0xFFB388FF, 0xFFFF5A76, 0xFF69D98C, 0xFFC9A7B8};
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < names.length; i++) {
            if (i > 0) sb.append(i == 4 ? "\n" : "   ");
            sb.append("\u25CF ").append(names[i]);
        }
        SpannableString ss = new SpannableString(sb.toString());
        int idx = 0;
        for (int i = 0; i < names.length; i++) {
            int at = sb.indexOf("\u25CF", idx);
            ss.setSpan(new ForegroundColorSpan(cols[i]), at, at + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            idx = at + 1;
        }
        return ss;
    }
    private CharSequence coloredRow(String main, String suffix, int color) {
        String txt = "\u25CF  " + main + (suffix == null ? "" : "  \u00B7  " + suffix);
        SpannableString ss = new SpannableString(txt);
        ss.setSpan(new ForegroundColorSpan(color), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (suffix != null) ss.setSpan(new ForegroundColorSpan(color),
                txt.length() - suffix.length(), txt.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return ss;
    }

    // Riga tendina: altezza automatica generosa, font padding incluso,
    // cosi ascendenti/discendenti (g, p, ecc.) non vengono mai tagliati.
    private TextView spinnerRow(CharSequence txt, boolean dropdown) {
        TextView t = new TextView(this);
        t.setText(txt);
        t.setTextColor(TEXT);
        t.setTextSize(15);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setIncludeFontPadding(true);
        t.setLineSpacing(dp(2), 1.2f);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setMinHeight(dp(dropdown ? 58 : 52));
        t.setPadding(dp(14), dp(16), dp(14), dp(16));
        t.setLayoutParams(new android.widget.AbsListView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return t;
    }

    private Spinner materialSpinner(LinearLayout parent) {
        final Spinner sp = new Spinner(this);
        ArrayAdapter<String> ad = new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_item, Calc.MATERIALS) {
            @Override public View getView(int pos, View convert, ViewGroup parent) {
                int c = materialColor(pos);
                TextView t = spinnerRow(coloredRow(Calc.MATERIALS[pos], modeLabel(pos), c), false);
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(darkTint(c)); bg.setCornerRadius(dp(10));
                bg.setStroke(dp(1), c);
                sp.setBackground(bg);
                return t;
            }
            @Override public View getDropDownView(int pos, View convert, ViewGroup parent) {
                int c = materialColor(pos);
                // Riga colorata per categoria: fondo tinta scura, pallino e categoria a colori.
                TextView t = spinnerRow(coloredRow(Calc.MATERIALS[pos], modeLabel(pos), c), true);
                t.setBackgroundColor(darkTint(c));
                return t;
            }
        };
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad);
        sp.setPadding(dp(4), dp(2), dp(4), dp(2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(4);
        sp.setLayoutParams(lp);
        parent.addView(sp);
        return sp;
    }

    private Spinner spinner(LinearLayout parent, final String[] items, final int[] colors) {
        Spinner sp = new Spinner(this);
        ArrayAdapter<String> ad = new ArrayAdapter<String>(this,
                android.R.layout.simple_spinner_item, items) {
            @Override public View getView(int pos, View convert, ViewGroup parent) {
                return spinnerRow(coloredRow(items[pos], null, colors[pos % colors.length]), false);
            }
            @Override public View getDropDownView(int pos, View convert, ViewGroup parent) {
                int c = colors[pos % colors.length];
                TextView t = spinnerRow(coloredRow(items[pos], null, c), true);
                t.setBackgroundColor(darkTint(c));
                return t;
            }
        };
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(ad);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD2); bg.setCornerRadius(dp(10));
        sp.setBackground(bg);
        sp.setPadding(dp(4), dp(2), dp(4), dp(2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(4);
        sp.setLayoutParams(lp);
        parent.addView(sp);
        return sp;
    }

    private Button button(LinearLayout parent, String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(true);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(8), dp(16), dp(8), dp(16));
        b.setTextColor(Color.BLACK);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(ACCENT);
        bg.setCornerRadius(dp(12));
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(16);
        b.setLayoutParams(lp);
        parent.addView(b);
        return b;
    }

    private Button smallButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setSingleLine(true);
        b.setTextSize(14);
        b.setIncludeFontPadding(true);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setMinHeight(0);
        b.setMinimumHeight(0);
        b.setPadding(dp(16), dp(14), dp(16), dp(14));
        b.setTextColor(TEXT);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD2);
        bg.setCornerRadius(dp(10));
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(10);
        b.setLayoutParams(lp);
        return b;
    }

    private Button deleteButton() {
        Button b = smallButton("🗑");
        b.setTextSize(20);
        b.setContentDescription("Elimina");
        b.setPadding(dp(14), dp(10), dp(14), dp(10));
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) b.getLayoutParams();
        lp.width = dp(58);
        b.setLayoutParams(lp);
        return b;
    }

    private TextView result(LinearLayout parent) {
        TextView t = text("", 15, TEXT, false);
        t.setPadding(0, dp(14), 0, 0);
        t.setLineSpacing(0, 1.25f);
        parent.addView(t);
        return t;
    }

    private TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setIncludeFontPadding(true);
        t.setLineSpacing(dp(1), 1.2f);
        return t;
    }

    private double num(EditText e) {
        if (e == null) return 0;
        try { return Double.parseDouble(e.getText().toString().trim().replace(',', '.')); }
        catch (Exception ex) { return 0; }
    }

    private long drops(double ml) { return Math.round(ml * 20.0); }
    private int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
}
