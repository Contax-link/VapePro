# Vape Pro

![Icona Vape Pro](docs/assets/icon-512.png)

App Android completa per chi svapa: calcolatori per **liquidi, coil, legge
di Ohm, batteria e strumenti**, in italiano, con ricette salvate sul
telefono.

**Offline, senza pubblicità, senza cloud, senza account, senza analytics e
senza internet.** Permessi Android richiesti, solo questi due:
`POST_NOTIFICATIONS` (avviso quando un liquido è pronto, chiesto in app) e
`RECEIVE_BOOT_COMPLETED` (riprogrammare l'avviso dopo un riavvio del
telefono). Design, testi e illustrazioni originali.

- **Versione:** 1.4.3 (versionCode 16)
- **Package:** `it.fabiomatacena.vapepro`
- **Android:** 8.0+ (minSdk 26, targetSdk 34)
- **Powered by Fabio Matacena e Fabio De Leo**

## Funzioni

Schede: **Liquido | Coil | Ohm | Strumenti | Ricette | Diario | Matura |
Inventario**, più tasto
**Calcolatrice svapo** in alto.

### 💧 Liquido
- Sezione nicotina chiarissima con esempio guidato: campo 1 = nicotina che
  vuoi **nel liquido finito**, campo 2 = nicotina **della base** che hai.
- Quantità finale, PG/VG desiderato, PG nella base, fino a **3 aromi**
  con nome, percentuale e PG di ciascun aroma.
- Risultato in evidenza ("Versa X ml di base nicotina…"), poi ml, % e
  gocce approssimative per ingrediente; boccetta a livelli
  VG/PG/aromi/base; avvisi se la ricetta è impossibile; nota tossicità.

### 🌀 Coil
- **18 materiali** con resistività e TCR mostrati in app: Kanthal A1/D,
  Nichrome Ni80/Ni60, acciai SS304/316/316L/317L/321/430, Titanio Grado
  1/2, Nickel Ni200, Nifethal 52/70, Resistherm NiFe30, Zirconio,
  Tungsteno. Avvisi "solo TC" dove serve.
- Tendine **colorate per categoria** con legenda, per capire a colpo
  d'occhio famiglia e modo d'uso.
- Tipo di filo: singolo, parallelo, twisted, Clapton, ribbon/piattina;
  diametro mm o AWG, diametro interno, spire (anche mezze), gambette,
  coil singola/doppia/quadrupla; diagramma coil aggiornato.
- Risultato: ohm totale e per coil, lunghezza filo, superficie, potenza
  consigliata indicativa (heat flux), volt/ampere, avvisi bassa
  resistenza/TC/CDR.

### ⚡ Ohm
- Resistenza + potenza oppure voltaggio → volt, watt, ampere, con nota sul
  CDR della batteria.

### 🧰 Strumenti
- **Miscelazione a peso**: ml → grammi per bilancia, pesi singoli e
  cumulativi, densità dichiarate in app.
- **Longfill/shot**: aroma nel flacone portato al totale desiderato.
- **Diluizione nicotina**: da base forte a concentrazione più bassa.
- **Batteria**: ampere stimati, confronto col CDR inserito, autonomia e
  puff stimati (approssimativi dichiarati).
- **Convertitore filo AWG ↔ mm** con tabella rapida.

### 🧮 Calcolatrice svapo
- Calcolatrice completa a tema: `+ − × ÷`, `%`, parentesi, decimali con
  virgola, cronologia; il risultato si può usare direttamente come
  quantità nel calcolatore liquido o copiarlo.

### 📒 Ricette
- Salva, riapri ed elimina ricette in locale (solo sul telefono).
  Compatibili con le versioni precedenti.
- **Condividi ricetta** (da Liquido o da una ricetta salvata): testo
  leggibile completo (nome, ml, nicotina, PG/VG, aromi %, ingredienti in
  ml) da mandare a un amico via WhatsApp ecc.; **Importa da testo** lo
  re-incolla e lo salva tra le ricette. QR rimandato: richiederebbe una
  libreria di generazione/scansione (e permesso camera per leggerlo).
- **Backup completo**: esporta/condividi un file JSON
  (`Vape-Pro-backup-AAAA-MM-GG.json`) con ricette, diario, maturazioni,
  inventario e impostazioni; importa con anteprima conteggi e scelta
  **Unisci** (senza duplicati) o **Sostituisci** (con conferma).
  Validazione del file, notifiche maturazione riprogrammate dopo il
  ripristino. Nessun permesso storage/internet: file picker di Android.

### 📈 Diario svapo e risparmio
- Data inizio senza sigarette, sigarette/giorno di prima, costo pacchetto,
  ml/giorno, spesa svapo e data ultimo cambio coil: giorni senza fumo,
  sigarette evitate, risparmio stimato e giorni dal cambio coil.

### ⏳ Maturazione liquidi
- Nome, data miscelazione, tipo aroma con giorni consigliati (fruttato 3,
  dessert 10, cremoso 14, tabaccoso 21), data pronta, conto alla rovescia,
  segna assaggiato, giorni ±1. **Notifica** verso le 9 del giorno pronto
  (allarme inesatto, orario approssimativo; tasto "Attiva notifiche" in app,
  riprogrammata dopo riavvio, cancellata se assaggi/elimini).

### 📦 Inventario aromi e basi
- Aromi, basi, PG/VG, filo, cotone, coil pronte: quantità, soglia avviso,
  scadenza facoltativa, +/- rapido, elenco colorato per tipo.
- **Esporta PDF inventario**: tabella A4 (nome/tipo/quantità/soglia/
  scadenza/stato) da stampare, salvare come PDF o condividere, per il
  cartaceo. Nessun permesso storage.

> I valori coil sono teorici e alcune approssimazioni (twisted, Clapton,
> gocce, autonomia batteria) sono dichiarate in app: misurare sempre la
> coil finita prima di svapare. La nicotina è tossica: maneggiare con cura.

## Installazione (APK)

Scarica l'APK `Vape-Pro-vX.Y.Z.apk` (nome sempre con la versione, es.
`Vape-Pro-v1.4.3.apk`) dalle Release del repository (quando pubblicate) oppure
compilalo (sotto), poi aprilo sul telefono. Installando sopra una versione
precedente le ricette restano. Fuori dal Play Store, Android/Play Protect
può mostrare un avviso per le app installate manualmente.

## Build da sorgente

Requisiti: JDK 17, Android SDK build-tools 34 (aapt2, d8, zipalign,
apksigner), Python 3 con Pillow per l'icona.

```bash
./build.sh
```

Lo script compila senza Gradle/AndroidX (Java puro, una Activity) e firma
con una chiave **debug** generata in locale (`debug.keystore`, esclusa da
Git): va bene per provare l'app, **non** per il Play Store. Per la
pubblicazione serve un AAB firmato con chiave release propria: vedi
[`docs/PLAY_STORE.md`](docs/PLAY_STORE.md).

Test dei calcoli: `test/TestCalc.java`.

## Struttura

```
src/            sorgente Java (MainActivity, Calc, DataTools, SteepReceiver, PdfShareProvider)
res/            risorse Android e icone
tools/          generazione icona
test/           test desktop dei calcoli
docs/           note Play Store, privacy, asset
store/          bozze scheda store
build.sh        build APK debug
CHANGELOG.md    storia delle versioni
```

## Licenza

Proposta: **MIT** — vedi [`LICENSE`](LICENSE). La scelta finale della
licenza spetta a Fabio prima della pubblicazione del repository.

## Autori

**Powered by Fabio Matacena e Fabio De Leo** · v1.4.3
