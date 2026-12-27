import it.fabiomatacena.vapepro.Calc;
import it.fabiomatacena.vapepro.DataTools;
import java.util.*;
public class TestCalc {
    static void check(String name, boolean ok) {
        System.out.println((ok ? "OK  " : "FAIL") + " " + name);
        if (!ok) System.exit(1);
    }
    public static void main(String[] a) {
        // 100ml, 3mg, base 18mg PG, 50/50, aroma 10% PG
        Calc.Liquid r = Calc.liquid(100, 3, 18, 50, 10, 100, 100);
        check("liquido senza errore", r.error == null);
        check("base 16.7ml", Math.abs(r.baseMl - 16.6667) < 0.01);
        check("aroma 10ml", Math.abs(r.aromaMl - 10) < 0.01);
        check("PG add 23.3ml", Math.abs(r.pgMl - 23.3333) < 0.01);
        check("VG add 50ml", Math.abs(r.vgMl - 50) < 0.01);
        check("totale 100", Math.abs(r.baseMl + r.pgMl + r.vgMl + r.aromaMl - 100) < 0.01);
        // impossibile: nicotina desiderata > base
        check("nic>base errore", Calc.liquid(100, 20, 18, 50, 10, 100, 100).error != null);
        // impossibile: 90% VG con aroma+base in PG
        check("PG/VG impossibile errore", Calc.liquid(100, 3, 18, 10, 10, 100, 100).error != null);
        // coil 0.5 ohm 30W
        Calc.Coil c = Calc.coil(0.5, 30, 0);
        check("coil V 3.87", Math.abs(c.volts - 3.873) < 0.01);
        check("coil A 7.75", Math.abs(c.amps - 7.746) < 0.01);
        // coil da volt: 1 ohm 4V => 16W 4A
        Calc.Coil c2 = Calc.coil(1, 0, 4);
        check("coil volt W16 A4", Math.abs(c2.watts - 16) < 0.01 && Math.abs(c2.amps - 4) < 0.01);
        // coil build: Kanthal A1 0.40mm, interno 3mm, 6 spire, gambette totali 5mm, singola
        Calc.Build b = Calc.build(Calc.RESISTIVITY[0], 0.40, 3, 6, 5, 1);
        System.out.printf("coil Kanthal: %.3f ohm, filo %.1f mm, consigliata %.1f-%.1f W%n",
                b.ohmsTotal, b.wireMmEach, b.wattsLow, b.wattsHigh);
        check("build senza errore", b.error == null);
        check("build ohm ~0.797", Math.abs(b.ohmsTotal - 0.797) < 0.01);
        check("build filo ~69.1mm", Math.abs(b.wireMmEach - 69.09) < 0.1);
        Calc.Build bd = Calc.build(Calc.RESISTIVITY[0], 0.40, 3, 6, 5, 2);
        check("doppia meta ohm", Math.abs(bd.ohmsTotal - b.ohmsTotal / 2) < 1e-9);
        check("AWG 26 ~0.405mm", Math.abs(Calc.awgToMm(26) - 0.405) < 0.005);
        check("mm->AWG 0.40 ~26", Math.abs(Calc.mmToAwg(0.40) - 26.1) < 0.3);
        // liquido multi-aroma: 100ml 3mg base18 50/50, aromi 10%+5% in PG
        Calc.Liquid m = Calc.liquidMulti(100, 3, 18, 50, 100,
                new double[]{10, 5, 0}, new double[]{100, 100, 100});
        check("multi senza errore", m.error == null);
        check("multi aromi 10+5", Math.abs(m.aromaMls[0] - 10) < 0.01 && Math.abs(m.aromaMls[1] - 5) < 0.01);
        check("multi totale 100", Math.abs(m.baseMl + m.pgMl + m.vgMl + m.aromaMl - 100) < 0.01);
        // materiali: stessa geometria, ohm proporzionali alla resistivita
        check("18 materiali", Calc.MATERIALS.length == 18
                && Calc.RESISTIVITY.length == 18 && Calc.TCR_PPM.length == 18);
        int ss = 6; // SS316L
        Calc.Build bss = Calc.buildAdvanced(Calc.RESISTIVITY[ss], 0, 0.40, 0, 0, 0, 3, 6, 5, 1);
        System.out.printf("coil SS316L: %.3f ohm (Kanthal %.3f)%n", bss.ohmsTotal, b.ohmsTotal);
        check("SS316L ohm < Kanthal", bss.ohmsTotal < b.ohmsTotal);
        check("rapporto ohm = rapporto resistivita",
                Math.abs(bss.ohmsTotal / b.ohmsTotal - Calc.RESISTIVITY[ss] / Calc.RESISTIVITY[0]) < 0.01);
        check("Ni200 solo TC", Calc.MATERIAL_MODE[12] == 2 && Calc.TCR_PPM[12] == 6200);
        // parallelo 2 fili = meta resistenza, twisted un po' piu del parallelo
        Calc.Build par = Calc.buildAdvanced(1.45, 1, 0.40, 0, 0, 0, 3, 6, 5, 1);
        Calc.Build tw = Calc.buildAdvanced(1.45, 2, 0.40, 0, 0, 0, 3, 6, 5, 1);
        check("parallelo meta ohm circa", Math.abs(par.ohmsTotal - b.ohmsTotal / 2) < 0.01);
        check("twisted > parallelo", tw.ohmsTotal > par.ohmsTotal);
        // Clapton: resistenza circa anima, piu filo totale
        Calc.Build cl = Calc.buildAdvanced(1.09, 3, 0.40, 0.10, 0, 0, 3, 6, 5, 1);
        Calc.Build core = Calc.buildAdvanced(1.09, 0, 0.40, 0, 0, 0, 3, 6, 5, 1);
        check("clapton ohm circa anima", Math.abs(cl.ohmsTotal - core.ohmsTotal) / core.ohmsTotal < 0.15);
        check("clapton piu filo", cl.wireMmEach > core.wireMmEach * 3);
        // ribbon 0.8x0.1 Kanthal
        Calc.Build rib = Calc.buildAdvanced(1.45, 4, 0, 0, 0.8, 0.1, 3, 6, 5, 1);
        System.out.printf("ribbon 0.8x0.1 Kanthal: %.3f ohm%n", rib.ohmsTotal);
        check("ribbon senza errore", rib.error == null && rib.ohmsTotal > 0.5 && rib.ohmsTotal < 1.5);
        // nicotina esempio guida: vuoi 3, base 18, 60ml
        Calc.Liquid nic = Calc.liquid(60, 3, 18, 50, 10, 100, 100);
        check("esempio nicotina base 10ml", Math.abs(nic.baseMl - 10) < 0.01);
        // --- Strumenti PRO ---
        // peso: 50ml VG = 63.05g, 50ml PG = 51.9g
        check("peso VG 50ml=63.05g", Math.abs(Calc.grams(50, Calc.DENSITY_VG) - 63.05) < 0.01);
        check("peso PG 50ml=51.9g", Math.abs(Calc.grams(50, Calc.DENSITY_PG) - 51.9) < 0.01);
        check("densita blend 50/50", Math.abs(Calc.blendDensity(50) - (1.038 + 1.261) / 2) < 1e-9);
        // longfill 20ml aroma -> 60ml, 3mg, base 18 PG, aroma PG, finale 50/50
        Calc.Liquid lf = Calc.longfill(20, 60, 3, 18, 50, 100, 100);
        System.out.printf("longfill: base %.1f PG %.1f VG %.1f aroma %.1f%n", lf.baseMl, lf.pgMl, lf.vgMl, lf.aromaMl);
        check("longfill senza errore", lf.error == null);
        check("longfill base 10ml", Math.abs(lf.baseMl - 10) < 0.01);
        check("longfill aroma 20ml", Math.abs(lf.aromaMl - 20) < 0.01);
        check("longfill VG 30ml", Math.abs(lf.vgMl - 30) < 0.01);
        check("longfill PG 0ml", Math.abs(lf.pgMl) < 0.01);
        check("longfill totale 60", Math.abs(lf.baseMl + lf.pgMl + lf.vgMl + lf.aromaMl - 60) < 0.01);
        check("longfill totale<=aroma errore", Calc.longfill(20, 20, 3, 18, 50, 100, 100).error != null);
        // diluizione 18 -> 9 mg, 100ml, finale 50/50, base in PG
        Calc.Liquid dil = Calc.diluteNic(100, 18, 9, 50, 100);
        System.out.printf("diluizione: base %.1f PG %.1f VG %.1f%n", dil.baseMl, dil.pgMl, dil.vgMl);
        check("diluizione senza errore", dil.error == null);
        check("diluizione base 50ml", Math.abs(dil.baseMl - 50) < 0.01);
        check("diluizione VG 50ml PG 0", Math.abs(dil.vgMl - 50) < 0.01 && Math.abs(dil.pgMl) < 0.01);
        check("diluizione finale>=base errore", Calc.diluteNic(100, 18, 18, 50, 100).error != null);
        // batteria 3000mAh 3.7V 30W regolata eff90% utilizzabile85%
        Calc.Battery bat = Calc.battery(3000, 3.7, 4.2, 30, 0.5, 20, 3, 90, 85);
        System.out.printf("batteria: %.2f A, scarica %.2f A, %.1f min, %.0f puff%n",
                bat.amps, bat.ampsLow, bat.minutes, bat.puffs);
        check("batteria senza errore", bat.error == null);
        check("batteria A circa 9.01", Math.abs(bat.amps - 30 / (3.7 * 0.9)) < 0.01);
        check("batteria Wh 11.1", Math.abs(bat.wattHours - 11.1) < 0.01);
        check("batteria autonomia circa 18.9 min", Math.abs(bat.minutes - 11.1 * 0.85 / 30 * 60) < 0.1);
        check("batteria puff circa 377", Math.abs(bat.puffs - bat.minutes * 20) < 1);
        check("batteria sotto CDR20", !bat.overCdr);
        check("batteria sopra CDR5", Calc.battery(3000, 3.7, 4.2, 30, 0.5, 5, 3, 90, 85).overCdr);
        // batteria meccanico: 0.5 ohm, piena carica 4.2V => 8.4A
        Calc.Battery mech = Calc.battery(3000, 3.7, 4.2, 0, 0.5, 20, 3, 90, 85);
        check("meccanico A piena carica 8.4", Math.abs(mech.ampsFull - 8.4) < 0.01);
        check("meccanico W nominale 27.38", Math.abs(mech.watts - 27.38) < 0.01);
        check("batteria senza W/ohm errore", Calc.battery(3000, 3.7, 4.2, 0, 0, 20, 3, 90, 85).error != null);
        // calcolatrice svapo
        check("calc 2+3*4=14", Math.abs(Calc.evalExpression("2+3\u00D74") - 14) < 1e-9);
        check("calc (2+3)*4=20", Math.abs(Calc.evalExpression("(2+3)\u00D74") - 20) < 1e-9);
        check("calc 10%=0.1", Math.abs(Calc.evalExpression("10%") - 0.1) < 1e-9);
        check("calc 100+10%=100.1 postfisso", Math.abs(Calc.evalExpression("100+10%") - 100.1) < 1e-9);
        check("calc decimali virgola", Math.abs(Calc.evalExpression("1,5\u00F70,5") - 3) < 1e-9);
        check("calc meno unario", Math.abs(Calc.evalExpression("-(2+3)") + 5) < 1e-9);
        boolean div0 = false;
        try { Calc.evalExpression("1/0"); } catch (IllegalArgumentException ex) { div0 = true; }
        check("calc divisione per zero gestita", div0);
        boolean bad = false;
        try { Calc.evalExpression("(2+3"); } catch (IllegalArgumentException ex) { bad = true; }
        check("calc parentesi mancante gestita", bad);

        // diario: 100 giorni, 20 sig/giorno, pacchetto 6 euro, 5 ml/giorno, spesa svapo 150
        Calc.Diary di = Calc.diary(100, 20, 6, 5, 150);
        System.out.printf("diario: evitate %d costo %.2f risparmio %.2f ml %.0f%n",
                di.avoided, di.cigCost, di.saving, di.mlTotal);
        check("diario evitate 2000", di.avoided == 2000);
        check("diario costo sigarette 600", Math.abs(di.cigCost - 600) < 0.01);
        check("diario risparmio 450", Math.abs(di.saving - 450) < 0.01);
        check("diario ml totali 500", Math.abs(di.mlTotal - 500) < 0.01);
        check("diario data futura errore", Calc.diary(-1, 20, 6, 5, 0).error != null);
        // maturazione preset e date
        check("preset fruttato 3", Calc.steepPresetDays(0) == 3);
        check("preset cremoso 14", Calc.steepPresetDays(1) == 14);
        check("preset tabaccoso 21", Calc.steepPresetDays(2) == 21);
        check("preset dessert 10", Calc.steepPresetDays(3) == 10);
        long mix = Calc.parseDate("27/12/2026");
        check("data valida", mix != Long.MIN_VALUE);
        check("data pronta cremoso 10/01/2027", Calc.formatDate(mix + 14).equals("10/01/2027"));
        check("maturazione restano 14", Calc.steepRemaining(mix, 14, mix) == 14);
        check("maturazione pronto a scadenza", Calc.steepRemaining(mix, 14, mix + 14) == 0);
        check("data non valida", Calc.parseDate("31/02/2026") == Long.MIN_VALUE);
        check("data formato errato", Calc.parseDate("2026-12-27") == Long.MIN_VALUE);
        // inventario soglie
        check("inventario sotto soglia", Calc.inventoryLow(5, 10));
        check("inventario a soglia avvisa", Calc.inventoryLow(10, 10));
        check("inventario sopra soglia ok", !Calc.inventoryLow(11, 10));
        check("inventario soglia zero nessun avviso", !Calc.inventoryLow(0, 0));
        // inventario PDF: stato e riga
        long today = Calc.parseDate("27/12/2026");
        check("stato OK", Calc.inventoryStatus(50, 10, Calc.parseDate("01/06/2027"), today).equals("OK"));
        check("stato sotto soglia", Calc.inventoryStatus(5, 10, Long.MIN_VALUE, today).equals("SOTTO SOGLIA"));
        check("stato scaduto", Calc.inventoryStatus(50, 10, Calc.parseDate("01/12/2026"), today).equals("SCADUTO"));
        check("stato entrambi", Calc.inventoryStatus(5, 10, Calc.parseDate("01/12/2026"), today).equals("SOTTO SOGLIA + SCADUTO"));
        String row = Calc.inventoryPdfRow("Fragola", "Aroma", 5, "ml", 10, "01/12/2026",
                Calc.inventoryStatus(5, 10, Calc.parseDate("01/12/2026"), today));
        System.out.println("riga PDF: " + row);
        check("riga PDF completa", row.contains("Fragola") && row.contains("Aroma")
                && row.contains("5,0 ml") && row.contains("SOTTO SOGLIA + SCADUTO"));
        check("riga PDF senza scadenza", Calc.inventoryPdfRow("Cotone", "Cotone", 20, "pz", 5, "", "OK")
                .contains("scadenza -"));
        // notifiche maturazione: pronto 10/01/2027 ore 9 Italia (+60) = 08:00 UTC
        long trig = Calc.steepTriggerMillis(mix, 14, 60);
        check("trigger giorno pronto 9 locale", trig == (mix + 14) * 86400000L + 8L * 3600000L);
        check("notifica da programmare", Calc.steepShouldNotify(mix, 14, false, trig - 1000, 60));
        check("niente notifica se assaggiato", !Calc.steepShouldNotify(mix, 14, true, trig - 1000, 60));
        check("niente notifica se gia pronto", !Calc.steepShouldNotify(mix, 14, false, trig + 1000, 60));
        check("giorni +1 sposta trigger 24h",
                Calc.steepTriggerMillis(mix, 15, 60) - trig == 86400000L);

        // --- Backup JSON roundtrip / merge / validazione (v1.4.2) ---
        Map<String,Object> bk = new LinkedHashMap<>();
        bk.put("app","Vape Pro"); bk.put("type","backup"); bk.put("formatVersion",1);
        bk.put("appVersion","1.4.2"); bk.put("exportedAt","27/12/2026");
        List<Object> recs = new ArrayList<>();
        Map<String,Object> rec1 = new LinkedHashMap<>();
        rec1.put("name","Fragola \"speciale\""); rec1.put("total","100"); rec1.put("qty",2.5);
        rec1.put("tasted",Boolean.FALSE);
        recs.add(rec1);
        bk.put("recipes",recs);
        bk.put("steeping",new ArrayList<>());
        List<Object> inv = new ArrayList<>();
        Map<String,Object> inv1 = new LinkedHashMap<>();
        inv1.put("name","Base 18"); inv1.put("qty",50.0);
        inv.add(inv1);
        bk.put("inventory",inv);
        Map<String,Object> diary = new LinkedHashMap<>();
        diary.put("start","01/12/2026"); diary.put("cigs","20");
        bk.put("diary",diary);
        String bkJson = DataTools.stringifyJson(bk);
        Map<String,Object> bk2 = DataTools.validateBackup(bkJson);
        check("backup roundtrip ricette", ((List<?>)bk2.get("recipes")).size()==1);
        check("backup roundtrip nome con virgolette",
            ((Map<?,?>)((List<?>)bk2.get("recipes")).get(0)).get("name").equals("Fragola \"speciale\""));
        check("backup summary conteggi", DataTools.backupSummary(bk2).contains("Ricette: 1")
            && DataTools.backupSummary(bk2).contains("Articoli inventario: 1"));
        // merge: duplicato identico non raddoppia, nuovo si aggiunge
        List<Object> existing = new ArrayList<>(recs);
        List<Object> imported = new ArrayList<>();
        imported.add(DataTools.parseJson(DataTools.stringifyJson(rec1)));
        Map<String,Object> rec2 = new LinkedHashMap<>(rec1); rec2.put("name","Vaniglia");
        imported.add(rec2);
        List<Object> merged = DataTools.mergeLists(existing, imported);
        check("backup merge dedupe", merged.size()==2);
        check("backup merge vuoto", DataTools.mergeLists(new ArrayList<>(), imported).size()==2);
        boolean badBk=false;
        try { DataTools.validateBackup("{\"app\":\"Altro\"}"); }
        catch (IllegalArgumentException e) { badBk=e.getMessage().contains("non è un backup"); }
        check("backup file estraneo rifiutato", badBk);
        boolean badJson=false;
        try { DataTools.validateBackup("non json {"); }
        catch (IllegalArgumentException e) { badJson=e.getMessage().contains("non valido"); }
        check("backup json rotto rifiutato", badJson);
        boolean incomplete=false;
        try { DataTools.validateBackup("{\"app\":\"Vape Pro\",\"type\":\"backup\",\"formatVersion\":1,\"recipes\":[]}"); }
        catch (IllegalArgumentException e) { incomplete=e.getMessage().contains("incompleto"); }
        check("backup incompleto rifiutato", incomplete);

        // --- Condivisione ricetta: testo -> parser roundtrip ---
        DataTools.RecipeData rd = new DataTools.RecipeData();
        rd.name="Fragola crema"; rd.total="100"; rd.targetNic="3"; rd.baseNic="18";
        rd.pg="50"; rd.basePg="100";
        rd.aromaName[0]="Fragola"; rd.aromaPct[0]="10"; rd.aromaPg[0]="100";
        rd.aromaName[1]="Crema"; rd.aromaPct[1]="2,5"; rd.aromaPg[1]="100";
        String shared = DataTools.recipeShareText(rd);
        System.out.println(shared);
        check("condivisione contiene ingredienti ml", shared.contains("Base nicotina: 16,7 ml")
            && shared.contains("Fragola: 10 ml") && shared.contains("PG/VG: 50/50")
            && shared.contains("Powered by Fabio Matacena e Fabio De Leo"));
        DataTools.RecipeData parsed = DataTools.parseRecipeText(
            "Ciao, prova questa!\n"+shared+"\nFammi sapere");
        check("parser ricetta nome", parsed.name.equals("Fragola crema"));
        check("parser ricetta valori", parsed.total.equals("100") && parsed.targetNic.equals("3")
            && parsed.baseNic.equals("18") && parsed.basePg.equals("100") && parsed.pg.equals("50"));
        check("parser ricetta aromi", parsed.aromaName[0].equals("Fragola")
            && parsed.aromaPct[0].equals("10") && parsed.aromaName[1].equals("Crema")
            && parsed.aromaPct[1].replace(',','.').equals("2.5"));
        check("parser ricetta rigenera uguale",
            DataTools.recipeShareText(parsed).equals(shared));
        boolean badRecipe=false;
        try { DataTools.parseRecipeText("ciao come va"); }
        catch (IllegalArgumentException e) { badRecipe=e.getMessage().contains("non riconosciuta"); }
        check("parser testo estraneo rifiutato", badRecipe);
        boolean impossible=false;
        try { DataTools.parseRecipeText(shared.replace("Nicotina liquido finito: 3",
                "Nicotina liquido finito: 20")); }
        catch (IllegalArgumentException e) { impossible=e.getMessage().contains("non valida"); }
        check("parser ricetta impossibile rifiutata", impossible);
        System.out.println("TUTTI I TEST SUPERATI");
    }
}
