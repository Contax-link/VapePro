# Changelog — Vape Pro

Tutte le versioni note dell'app. Formato ispirato a Keep a Changelog.

## [1.4.3] — 2026-12-27
- Pulsante elimina con icona cestino 🗑, più grande e intuitivo, in
  Inventario, Matura e Ricette (prima il testo "Elimina" poteva risultare
  troncato). Conferma di eliminazione invariata.

## [1.4.2] — 2026-12-27
- **Backup e ripristino completo**: esporta/condividi JSON
  `Vape-Pro-backup-AAAA-MM-GG.json` (ricette, diario, maturazioni,
  inventario, impostazioni) via file picker/share Android; importa con
  anteprima conteggi, scelta Unisci (dedupe) / Sostituisci (conferma),
  validazione file ed errore chiaro se non valido; notifiche maturazione
  riprogrammate dopo il ripristino. Nessun permesso storage/internet.
- **Condivisione ricetta**: testo leggibile completo da Liquido o da
  ricetta salvata (share Android/WhatsApp) e importazione da testo
  incollato con parser del formato condiviso. QR rimandato (libreria +
  permesso camera per la scansione).

## [1.4.1] — 2026-12-27
- **Inventario in PDF**: tasto "Esporta PDF inventario" (stampa / salva
  come PDF, tabella A4 con stato sotto soglia/scaduto) e "Condividi PDF
  inventario", senza permessi storage.
- **Notifiche maturazione**: avviso verso le 9 del giorno pronto (allarme
  inesatto, orario approssimativo), tasto "Attiva notifiche" con richiesta
  permesso in app, riprogrammazione dopo riavvio e al cambio giorni,
  cancellazione se assaggi/elimini. Permessi ora: `POST_NOTIFICATIONS` e
  `RECEIVE_BOOT_COMPLETED` (niente internet/storage/posizione).

## [1.4.0] — 2026-12-27
- Nuove schede **Diario** (giorni senza sigarette, sigarette evitate,
  risparmio stimato, cambio coil), **Matura** (timer maturazione liquidi
  in-app, preset per tipo aroma, data pronta) e **Inventario** (aromi,
  basi, filo, cotone con soglia avviso e +/- rapido). Tutto locale,
  offline, nessun permesso.
- Rinominata ovunque in **Vape Pro**, anche nel pacchetto interno
  (`it.fabiomatacena.vapepro`); APK sempre con versione nel nome
  (`Vape-Pro-v1.4.0.apk`).

## [1.3.4] — 2026-12-27
- Passaggio interno di rinomina, confluito nella 1.4.0.

## [1.3.3] — 2026-12-27
- Footer: "Powered by Fabio Matacena e Fabio De Leo" a sinistra e versione
  software a destra (letta da versionName, si aggiorna da sola).

## [1.3.2] — 2026-12-27
- Nome app accorciato in **Vape Pro** (via "Calcolatore" dal nome).
- Sottotitolo header "Liquido e coil", titoli sezioni ripuliti.

## [1.3.1] — 2026-12-27
- Tasto **Calcolatrice svapo** a tema: operazioni, %, parentesi, cronologia,
  "Usa risultato nel liquido" e "Copia risultato".

## [1.3.0] — 2026-12-27
- Nuova scheda **Strumenti**: miscelazione a peso (grammi), longfill/shot,
  diluizione nicotina, calcolatore batteria con controllo CDR,
  convertitore filo AWG ↔ mm con tabella.

## [1.2.2] — 2026-12-27
- Corretti font/altezza righe delle tendine: testi interi, niente tagli.

## [1.2.1] — 2026-12-27
- Tendine colorate per categoria (materiali coil per famiglia/modo, tipo
  filo, AWG, numero coil) con legenda colori.

## [1.2.0] — 2026-12-27
- Coil: 18 materiali con resistività e TCR, tipi di filo singolo,
  parallelo, twisted, Clapton, ribbon.
- Liquido: sezione nicotina chiarissima con esempio guidato.

## [1.1.1] — 2026-12-27
- Aggiustati font e formato schede: niente testo fuori schermo.

## [1.1.0] — 2026-12-27
- Nome **VAPE PRO**, calcolatore coil completo con diagramma, liquido fino
  a 3 aromi con boccetta a livelli, schede Liquido | Coil | Ohm | Ricette.

## [1.0.1] — 2026-12-27
- Header pulito, rimosso slogan.

## [1.0.0] — 2026-12-27
- Prima versione: calcolatore liquido/nicotina, coil/legge di Ohm, ricette
  salvate in locale. Offline, senza pubblicità, senza cloud, nessun permesso.
