package it.fabiomatacena.vapepro;

/** Calcoli puri, testabili anche da desktop. Nessuna dipendenza Android. */
public final class Calc {
    private Calc() {}

    // ---------- Liquido ----------
    public static class Liquid {
        public double baseMl, pgMl, vgMl, aromaMl;
        public double[] aromaMls = new double[0];
        public String error;
    }

    public static Liquid liquid(double totalMl, double targetNic, double baseNic,
                                double pgPercent, double aromaPercent,
                                double aromaPgPercent, double basePgPercent) {
        return liquidMulti(totalMl, targetNic, baseNic, pgPercent, basePgPercent,
                new double[]{aromaPercent}, new double[]{aromaPgPercent});
    }

    /** Liquido con più aromi: aromaPercents[i] e aromaPgPercents[i] (% PG in quell'aroma). */
    public static Liquid liquidMulti(double totalMl, double targetNic, double baseNic,
                                     double pgPercent, double basePgPercent,
                                     double[] aromaPercents, double[] aromaPgPercents) {
        Liquid r = new Liquid();
        int n = aromaPercents == null ? 0 : aromaPercents.length;
        r.aromaMls = new double[n];
        if (totalMl <= 0) { r.error = "Inserisci una quantità finale maggiore di 0 ml."; return r; }
        if (targetNic < 0 || baseNic < 0) { r.error = "La nicotina non può essere negativa."; return r; }
        if (targetNic > 0 && baseNic <= 0) { r.error = "Serve una base con nicotina maggiore di 0 mg/ml."; return r; }
        if (targetNic > baseNic) { r.error = "Impossibile: nicotina desiderata (" + trim(targetNic)
                + " mg/ml) superiore alla base (" + trim(baseNic) + " mg/ml)."; return r; }
        if (pgPercent < 0 || pgPercent > 100 || basePgPercent < 0 || basePgPercent > 100) {
            r.error = "Le percentuali devono stare tra 0 e 100."; return r;
        }
        double pgFromAromas = 0, vgFromAromas = 0;
        for (int i = 0; i < n; i++) {
            double ap = aromaPercents[i];
            double app = (aromaPgPercents != null && i < aromaPgPercents.length) ? aromaPgPercents[i] : 100;
            if (ap < 0 || ap > 100 || app < 0 || app > 100) {
                r.error = "Le percentuali degli aromi devono stare tra 0 e 100."; return r;
            }
            r.aromaMls[i] = totalMl * ap / 100.0;
            r.aromaMl += r.aromaMls[i];
            pgFromAromas += r.aromaMls[i] * app / 100.0;
            vgFromAromas += r.aromaMls[i] * (100 - app) / 100.0;
        }
        r.baseMl = baseNic > 0 ? totalMl * targetNic / baseNic : 0;
        if (r.aromaMl + r.baseMl > totalMl + 1e-9) {
            r.error = "Impossibile: aromi + base nicotina superano la quantità finale. Riduci aromi o nicotina, o usa una base più concentrata.";
            return r;
        }
        double targetPg = totalMl * pgPercent / 100.0;
        double targetVg = totalMl - targetPg;
        double pgFromBase = r.baseMl * basePgPercent / 100.0;
        double vgFromBase = r.baseMl - pgFromBase;
        r.pgMl = targetPg - pgFromAromas - pgFromBase;
        r.vgMl = targetVg - vgFromAromas - vgFromBase;
        if (r.pgMl < -1e-9 || r.vgMl < -1e-9) {
            r.error = "Impossibile con questo rapporto PG/VG: aromi e/o base portano già più "
                    + (r.pgMl < 0 ? "PG" : "VG") + " di quanto ne vuoi nel liquido finale. Cambia rapporto PG/VG o tipo di base/aromi.";
            r.pgMl = Math.max(0, r.pgMl); r.vgMl = Math.max(0, r.vgMl);
            return r;
        }
        r.pgMl = Math.max(0, r.pgMl); r.vgMl = Math.max(0, r.vgMl);
        return r;
    }

    // ---------- Legge di Ohm ----------
    public static class Coil { public double volts, watts, amps; public String error; }

    /** Se watts > 0 usa la potenza, altrimenti usa volts. */
    public static Coil coil(double ohms, double watts, double volts) {
        Coil c = new Coil();
        if (ohms <= 0) { c.error = "Inserisci una resistenza maggiore di 0 ohm."; return c; }
        if (watts > 0) {
            c.watts = watts;
            c.volts = Math.sqrt(watts * ohms);
        } else if (volts > 0) {
            c.volts = volts;
            c.watts = volts * volts / ohms;
        } else {
            c.error = "Inserisci la potenza (W) oppure il voltaggio (V)."; return c;
        }
        c.amps = c.volts / ohms;
        return c;
    }

    // ---------- Costruzione coil ----------
    /**
     * Materiali filo: resistività a 20°C in ohm·mm²/m e TCR in ppm/°C,
     * valori tipici da schede produttori/tabelle tecniche (possono variare
     * leggermente per lotto e produttore). Modo: 0 = solo potenza,
     * 1 = potenza o TC, 2 = solo controllo temperatura (TC),
     * 3 = TC fortemente consigliato.
     */
    public static final String[] MATERIALS = {
            "Kanthal A1",
            "Kanthal D",
            "Nichrome Ni80",
            "Nichrome Ni60",
            "Acciaio SS304",
            "Acciaio SS316",
            "Acciaio SS316L",
            "Acciaio SS317L",
            "Acciaio SS321",
            "Acciaio SS430",
            "Titanio Grado 1 (solo TC)",
            "Titanio Grado 2 (solo TC)",
            "Nickel Ni200 (solo TC)",
            "Nifethal 52 (NiFe52, TC)",
            "Nifethal 70 (NiFe70, TC)",
            "Resistherm NiFe30 (solo TC)",
            "Zirconio (solo TC)",
            "Tungsteno (solo TC)"
    };
    public static final double[] RESISTIVITY = {
            1.45, 1.35, 1.09, 1.11, 0.72, 0.74, 0.74, 0.75, 0.72, 0.60,
            0.42, 0.52, 0.096, 0.37, 0.20, 0.32, 0.42, 0.055
    };
    public static final int[] TCR_PPM = {
            2, 0, 112, 160, 1050, 915, 920, 880, 950, 1380,
            3500, 3500, 6200, 4036, 5250, 3200, 4400, 4500
    };
    public static final int[] MATERIAL_MODE = {
            0, 0, 0, 0, 1, 1, 1, 1, 1, 1,
            2, 2, 2, 3, 3, 2, 2, 2
    };

    /** Tipi di filo/coil. */
    public static final String[] WIRE_TYPES = {
            "Tondo singolo",
            "Parallelo (2 fili)",
            "Twisted / intrecciato (2 fili)",
            "Clapton semplice (anima + rivestimento)",
            "Ribbon / piattina"
    };

    public static class Build {
        public double ohmsEach;      // resistenza di una coil
        public double ohmsTotal;     // con coil in parallelo
        public double wireMmEach;    // lunghezza filo per coil (spire + gambette)
        public double surfaceMm2;    // superficie totale parte avvolta
        public double wattsLow, wattsMid, wattsHigh; // potenza indicativa heat flux 150/200/250 mW/mm²
        public String error;
    }

    /**
     * @param resistivity ohm·mm²/m del materiale
     * @param wireMm diametro filo
     * @param innerMm diametro interno coil
     * @param wraps numero spire (anche mezze, es. 6.5)
     * @param legsMm lunghezza totale gambette per coil
     * @param count numero coil in parallelo (1, 2, 4)
     */
    public static Build build(double resistivity, double wireMm, double innerMm,
                              double wraps, double legsMm, int count) {
        Build b = new Build();
        if (resistivity <= 0) { b.error = "Scegli il materiale del filo."; return b; }
        if (wireMm <= 0) { b.error = "Inserisci il diametro del filo in mm (o scegli AWG)."; return b; }
        if (innerMm <= 0) { b.error = "Inserisci il diametro interno della coil in mm."; return b; }
        if (wraps <= 0) { b.error = "Inserisci il numero di spire."; return b; }
        if (legsMm < 0) { b.error = "Le gambette non possono essere negative."; return b; }
        if (count < 1) count = 1;
        double meanD = innerMm + wireMm;                    // diametro medio spira
        double coilLen = wraps * Math.PI * meanD;           // filo avvolto
        b.wireMmEach = coilLen + legsMm;
        double section = Math.PI * wireMm * wireMm / 4.0;   // mm²
        b.ohmsEach = resistivity * (b.wireMmEach / 1000.0) / section;
        b.ohmsTotal = b.ohmsEach / count;
        b.surfaceMm2 = Math.PI * wireMm * coilLen * count;
        b.wattsLow = b.surfaceMm2 * 0.150;
        b.wattsMid = b.surfaceMm2 * 0.200;
        b.wattsHigh = b.surfaceMm2 * 0.250;
        return b;
    }

    /**
     * Coil avanzata. wireType: 0 tondo, 1 parallelo 2 fili, 2 twisted 2 fili
     * (lunghezza filo +15% circa per l'intreccio, approssimazione dichiarata),
     * 3 Clapton semplice (resistenza circa quella dell'anima wireMm,
     * rivestimento wrapMm contato in superficie e lunghezza, approssimativo),
     * 4 ribbon/piattina (larghezza ribbonWMm x spessore ribbonTMm).
     */
    public static Build buildAdvanced(double resistivity, int wireType, double wireMm,
                                      double wrapMm, double ribbonWMm, double ribbonTMm,
                                      double innerMm, double wraps, double legsMm, int count) {
        Build b = new Build();
        if (resistivity <= 0) { b.error = "Scegli il materiale del filo."; return b; }
        if (innerMm <= 0) { b.error = "Inserisci il diametro interno della coil in mm."; return b; }
        if (wraps <= 0) { b.error = "Inserisci il numero di spire."; return b; }
        if (legsMm < 0) { b.error = "Le gambette non possono essere negative."; return b; }
        if (count < 1) count = 1;
        double section, radial, surfacePerMm, lengthFactor = 1, extraWireMm = 0;
        if (wireType == 4) {
            if (ribbonWMm <= 0 || ribbonTMm <= 0) {
                b.error = "Inserisci larghezza e spessore della piattina (mm)."; return b;
            }
            section = ribbonWMm * ribbonTMm;
            radial = ribbonTMm;
            surfacePerMm = 2 * (ribbonWMm + ribbonTMm);
        } else {
            if (wireMm <= 0) { b.error = "Inserisci il diametro del filo in mm (o scegli AWG)."; return b; }
            double single = Math.PI * wireMm * wireMm / 4.0;
            if (wireType == 1) {            // parallelo: 2 fili affiancati
                section = single * 2;
                radial = wireMm;
                surfacePerMm = Math.PI * wireMm * 2;
                lengthFactor = 2;
            } else if (wireType == 2) {     // twisted: 2 fili intrecciati
                section = single * 2;
                radial = wireMm * 1.6;
                surfacePerMm = Math.PI * wireMm * 1.7;
                lengthFactor = 2 * 1.15;
            } else if (wireType == 3) {     // Clapton semplice
                if (wrapMm <= 0) { b.error = "Inserisci il diametro del filo di rivestimento Clapton (mm)."; return b; }
                section = single;           // resistenza circa dell'anima
                radial = wireMm + 2 * wrapMm;
                surfacePerMm = Math.PI * radial;
            } else {                        // tondo singolo
                section = single;
                radial = wireMm;
                surfacePerMm = Math.PI * wireMm;
            }
        }
        double meanD = innerMm + radial;
        double coilLen = wraps * Math.PI * meanD;
        double resistLen = coilLen + legsMm;
        if (wireType == 2) resistLen = coilLen * 1.15 + legsMm;
        b.ohmsEach = resistivity * (resistLen / 1000.0) / section;
        b.ohmsTotal = b.ohmsEach / count;
        b.wireMmEach = coilLen * lengthFactor + legsMm * (wireType == 1 || wireType == 2 ? 2 : 1);
        if (wireType == 3) {
            // filo di rivestimento: giri fitti attorno all'anima
            extraWireMm = coilLen / wrapMm * Math.PI * (wireMm + wrapMm);
            b.wireMmEach += extraWireMm;
        }
        b.surfaceMm2 = surfacePerMm * coilLen * count;
        b.wattsLow = b.surfaceMm2 * 0.150;
        b.wattsMid = b.surfaceMm2 * 0.200;
        b.wattsHigh = b.surfaceMm2 * 0.250;
        return b;
    }

    /** Diametro mm da AWG. */
    public static double awgToMm(double awg) {
        return 0.127 * Math.pow(92.0, (36.0 - awg) / 39.0);
    }

    /** AWG approssimativo da diametro mm. */
    public static double mmToAwg(double mm) {
        if (mm <= 0) return 0;
        return 36.0 - 39.0 * (Math.log(mm / 0.127) / Math.log(92.0));
    }

    // ---------- Strumenti PRO ----------
    /** Densità dichiarate per miscelazione a peso (g/ml, circa 20°C). */
    public static final double DENSITY_PG = 1.038;
    public static final double DENSITY_VG = 1.261;
    /** Aroma concentrato: densità approssimativa tipo PG (varia per aroma). */
    public static final double DENSITY_AROMA_APPROX = 1.038;

    public static double grams(double ml, double density) { return ml * density; }

    /** Densità approssimativa di una miscela PG/VG (base nicotina o aroma). */
    public static double blendDensity(double pgPercent) {
        double p = Math.max(0, Math.min(100, pgPercent)) / 100.0;
        return p * DENSITY_PG + (1 - p) * DENSITY_VG;
    }

    /**
     * Longfill/shot: aroma già nel flacone (aromaMl) da portare a totalMl.
     * Riusa il calcolo liquido con aroma % = aromaMl/totalMl.
     * Risultato: baseMl/pgMl/vgMl da aggiungere, aromaMl già presente.
     */
    public static Liquid longfill(double aromaMl, double totalMl, double targetNic,
                                  double baseNic, double pgPercent,
                                  double basePgPercent, double aromaPgPercent) {
        Liquid r = new Liquid();
        if (aromaMl < 0) { r.error = "L'aroma nel flacone non può essere negativo."; return r; }
        if (totalMl <= aromaMl) {
            r.error = "La quantità finale deve essere maggiore dell'aroma già nel flacone (es. aroma 20 ml → totale 60 ml).";
            return r;
        }
        return liquidMulti(totalMl, targetNic, baseNic, pgPercent, basePgPercent,
                new double[]{aromaMl * 100.0 / totalMl}, new double[]{aromaPgPercent});
    }

    /**
     * Diluizione nicotina: da base forte (fromNic) a concentrazione più
     * bassa (toNic) per totalMl finali, rapporto PG finale pgPercent.
     * Risultato: baseMl = base forte da versare, pgMl/vgMl da aggiungere.
     */
    public static Liquid diluteNic(double totalMl, double fromNic, double toNic,
                                   double pgPercent, double basePgPercent) {
        if (fromNic > 0 && toNic >= fromNic) {
            Liquid r = new Liquid();
            r.error = "La concentrazione finale deve essere più bassa della base forte (es. da 18 a 9 mg/ml).";
            return r;
        }
        return liquidMulti(totalMl, toNic, fromNic, pgPercent, basePgPercent,
                new double[]{0}, new double[]{100});
    }

    public static class Battery {
        public double watts, amps, ampsFull, ampsLow, wattHours, hours, minutes, puffs;
        public boolean overCdr;
        public String error;
    }

    /**
     * Batteria (stime approssimative dichiarate in app).
     * Se watts > 0: box regolata, ampere circa W/(V nominale x efficienza),
     * ampere peggiori a batteria scarica circa W/(3,2 V x efficienza).
     * Se watts = 0 e ohms > 0: meccanico/diretto, W e A a voltaggio nominale,
     * ampere massimi a piena carica = V carica / ohm (confronto CDR su questi).
     * Autonomia: Wh = mAh/1000 x V nominale, ore = Wh x utilizzabile% / W.
     * Puff stimati = secondi totali / durata puff.
     */
    public static Battery battery(double mah, double nominalV, double fullV,
                                  double watts, double ohms, double cdrAmps,
                                  double puffSeconds, double efficiencyPercent,
                                  double usablePercent) {
        Battery b = new Battery();
        if (mah <= 0) { b.error = "Inserisci la capacità della batteria in mAh (es. 3000)."; return b; }
        if (nominalV <= 0) { b.error = "Inserisci il voltaggio nominale (di solito 3,7 V)."; return b; }
        if (fullV <= 0) fullV = 4.2;
        if (puffSeconds <= 0) puffSeconds = 3;
        double eff = efficiencyPercent > 0 ? Math.min(100, efficiencyPercent) / 100.0 : 0.90;
        double usable = usablePercent > 0 ? Math.min(100, usablePercent) / 100.0 : 0.85;
        if (watts > 0) {
            b.watts = watts;
            b.amps = watts / (nominalV * eff);
            b.ampsLow = watts / (3.2 * eff);
            b.ampsFull = b.amps;
        } else if (ohms > 0) {
            b.watts = nominalV * nominalV / ohms;
            b.amps = nominalV / ohms;
            b.ampsFull = fullV / ohms;
            b.ampsLow = b.amps;
        } else {
            b.error = "Inserisci la potenza (W) oppure la resistenza (ohm) per il calcolo diretto.";
            return b;
        }
        b.wattHours = mah / 1000.0 * nominalV;
        b.hours = b.wattHours * usable / b.watts;
        b.minutes = b.hours * 60.0;
        b.puffs = b.hours * 3600.0 / puffSeconds;
        double worst = Math.max(b.amps, Math.max(b.ampsFull, b.ampsLow));
        b.overCdr = cdrAmps > 0 && worst > cdrAmps;
        return b;
    }

    static String trim(double v) {
        if (v == Math.floor(v)) return String.valueOf((long) v);
        return String.valueOf(Math.round(v * 100.0) / 100.0);
    }

    // ---------- Calcolatrice ----------
    /** Valuta un'espressione aritmetica: + - * / % (postfisso, /100), parentesi, decimali con . o , */
    public static double evalExpression(String expr) {
        if (expr == null || expr.trim().isEmpty())
            throw new IllegalArgumentException("Espressione vuota.");
        String e = expr.replace('\u00D7', '*').replace('\u00F7', '/')
                .replace('\u2212', '-').replace(',', '.').replace(" ", "");
        int[] pos = {0};
        double v = parseExpr(e, pos);
        if (pos[0] != e.length())
            throw new IllegalArgumentException("Espressione non valida.");
        if (Double.isNaN(v) || Double.isInfinite(v))
            throw new IllegalArgumentException("Risultato non valido.");
        return v;
    }
    private static double parseExpr(String e, int[] pos) {
        double v = parseTerm(e, pos);
        while (pos[0] < e.length() && (e.charAt(pos[0]) == '+' || e.charAt(pos[0]) == '-')) {
            char op = e.charAt(pos[0]++);
            double r = parseTerm(e, pos);
            v = op == '+' ? v + r : v - r;
        }
        return v;
    }
    private static double parseTerm(String e, int[] pos) {
        double v = parseFactor(e, pos);
        while (pos[0] < e.length() && (e.charAt(pos[0]) == '*' || e.charAt(pos[0]) == '/')) {
            char op = e.charAt(pos[0]++);
            double r = parseFactor(e, pos);
            if (op == '/') {
                if (r == 0) throw new IllegalArgumentException("Divisione per zero non possibile.");
                v = v / r;
            } else v = v * r;
        }
        return v;
    }
    private static double parseFactor(String e, int[] pos) {
        double v = parseAtom(e, pos);
        while (pos[0] < e.length() && e.charAt(pos[0]) == '%') { pos[0]++; v = v / 100.0; }
        return v;
    }
    private static double parseAtom(String e, int[] pos) {
        if (pos[0] >= e.length()) throw new IllegalArgumentException("Espressione incompleta.");
        char c = e.charAt(pos[0]);
        if (c == '+' || c == '-') { pos[0]++; double v = parseAtom(e, pos); return c == '-' ? -v : v; }
        if (c == '(') {
            pos[0]++;
            double v = parseExpr(e, pos);
            if (pos[0] >= e.length() || e.charAt(pos[0]) != ')')
                throw new IllegalArgumentException("Manca una parentesi chiusa.");
            pos[0]++;
            return v;
        }
        int start = pos[0]; boolean dot = false, digit = false;
        while (pos[0] < e.length()) {
            char ch = e.charAt(pos[0]);
            if (Character.isDigit(ch)) { digit = true; pos[0]++; }
            else if (ch == '.' && !dot) { dot = true; pos[0]++; }
            else break;
        }
        if (!digit) throw new IllegalArgumentException("Espressione non valida.");
        return Double.parseDouble(e.substring(start, pos[0]));
    }

    // ---------------- Diario / maturazione / inventario (v1.4.0) ----------------
    public static class Diary {
        public long days, avoided; public double cigCost, saving, mlTotal; public String error;
    }
    /** days = giorni senza sigarette; pack = 20 sigarette. */
    public static Diary diary(long days, double cigsPerDay, double packCost,
                              double mlPerDay, double vapeSpend) {
        Diary d = new Diary();
        if (days < 0) { d.error = "La data di inizio è nel futuro."; return d; }
        if (cigsPerDay < 0 || packCost < 0 || mlPerDay < 0 || vapeSpend < 0) {
            d.error = "I valori non possono essere negativi."; return d;
        }
        d.days = days;
        d.avoided = Math.round(days * cigsPerDay);
        d.cigCost = d.avoided / 20.0 * packCost;
        d.saving = d.cigCost - vapeSpend;
        d.mlTotal = days * mlPerDay;
        return d;
    }
    public static final String[] STEEP_TYPES = {"Fruttato", "Cremoso", "Tabaccoso", "Dessert", "Altro"};
    public static int steepPresetDays(int type) {
        switch (type) { case 0: return 3; case 1: return 14; case 2: return 21; case 3: return 10; default: return 7; }
    }
    /** Giorni rimanenti: >0 in maturazione, <=0 pronto. */
    public static long steepRemaining(long mixEpochDay, int steepDays, long todayEpochDay) {
        return mixEpochDay + steepDays - todayEpochDay;
    }
    public static boolean inventoryLow(double qty, double threshold) {
        return threshold > 0 && qty <= threshold;
    }
    /** Stato articolo per elenco/PDF: OK, SOTTO SOGLIA, SCADUTO o entrambi. */
    public static String inventoryStatus(double qty, double threshold,
                                         long expiryEpochDay, long todayEpochDay) {
        boolean low = inventoryLow(qty, threshold);
        boolean expired = expiryEpochDay != Long.MIN_VALUE && expiryEpochDay < todayEpochDay;
        if (low && expired) return "SOTTO SOGLIA + SCADUTO";
        if (expired) return "SCADUTO";
        if (low) return "SOTTO SOGLIA";
        return "OK";
    }
    /** Riga testuale inventario usata nel PDF (verificabile da desktop). */
    public static String inventoryPdfRow(String name, String type, double qty, String unit,
                                         double threshold, String expiry, String status) {
        return String.format(java.util.Locale.ITALIAN,
                "%s | %s | %.1f %s | soglia %.1f %s | scadenza %s | %s",
                name, type, qty, unit, threshold, unit,
                expiry == null || expiry.isEmpty() ? "-" : expiry, status);
    }
    /**
     * Istante notifica maturazione: giorno pronto alle 9:00 ora locale.
     * utcOffsetMinutes = scarto locale da UTC (es. Italia invernale +60).
     */
    public static long steepTriggerMillis(long mixEpochDay, int steepDays, int utcOffsetMinutes) {
        long readyDay = mixEpochDay + steepDays;
        return readyDay * 86400000L + 9L * 3600000L - (long) utcOffsetMinutes * 60000L;
    }
    public static boolean steepShouldNotify(long mixEpochDay, int steepDays, boolean tasted,
                                            long nowMillis, int utcOffsetMinutes) {
        return !tasted && steepTriggerMillis(mixEpochDay, steepDays, utcOffsetMinutes) > nowMillis;
    }
    /** "27/12/2026" -> epoch day, Long.MIN_VALUE se non valida. */
    public static long parseDate(String s) {
        if (s == null) return Long.MIN_VALUE;
        try {
            String[] a = s.trim().split("/");
            if (a.length != 3) return Long.MIN_VALUE;
            return java.time.LocalDate.of(Integer.parseInt(a[2]), Integer.parseInt(a[1]),
                    Integer.parseInt(a[0])).toEpochDay();
        } catch (Exception e) { return Long.MIN_VALUE; }
    }
    public static String formatDate(long epochDay) {
        java.time.LocalDate d = java.time.LocalDate.ofEpochDay(epochDay);
        return String.format(java.util.Locale.ITALY, "%02d/%02d/%04d",
                d.getDayOfMonth(), d.getMonthValue(), d.getYear());
    }
}
