# Vape Pro — percorso Google Play Store

Nota preparata il 27/12/2026. Nessuna chiave o segreto in questo repository.

## Cosa serve (account e costi)

1. **Account sviluppatore Google Play**: registrazione una tantum di
   **25 USD** su Play Console, con verifica identità. Per account personali
   nuovi Google richiede in genere un **test chiuso** (almeno 12 tester per
   14 giorni consecutivi) prima di poter chiedere l'accesso alla
   produzione: verificare le regole vigenti al momento dell'iscrizione.
2. **Chiave di firma release propria**: da generare e conservare fuori dal
   repository (backup sicuro!). Se si perde, non si possono più pubblicare
   aggiornamenti della stessa app (salvo reset tramite Play App Signing).
   Consigliato attivare **Play App Signing**: Google custodisce la chiave
   finale, tu firmi con una chiave di upload.
3. **Privacy policy** pubblica (URL raggiungibile): bozza in
   `docs/PRIVACY_POLICY.md`, da pubblicare es. su GitHub Pages o sito.
   L'app non raccoglie dati; permessi solo `POST_NOTIFICATIONS` e
   `RECEIVE_BOOT_COMPLETED` per gli avvisi di maturazione. Play richiede comunque
   e va compilata la sezione **Sicurezza dei dati** (Data safety).

## Cosa manca tecnicamente

- [ ] **AAB** (Android App Bundle) firmato release: Play non accetta APK
      per le nuove app. Script preparato: `build-aab.sh` (richiede
      bundletool e chiave release via variabili d'ambiente, nessuna chiave
      nel repo). In alternativa migrare a Gradle/Android Gradle Plugin,
      che genera l'AAB in modo standard.
- [ ] **targetSdk aggiornato**: oggi 34. Play richiede ogni anno un target
      recente (verificare il minimo vigente al momento dell'invio; alzare
      targetSdk e ritestare l'app).
- [ ] **Icona store 512×512**: già pronta, `docs/assets/icon-512.png`.
- [ ] **Feature graphic 1024×500**: da creare.
- [ ] **Screenshot telefono** (min. 2, consigliati 4–8): da fare sul
      telefono con l'app vera (Liquido, Coil, Strumenti, Calcolatrice).
- [ ] **Scheda store**: bozza in `store/listing-it.md` (nome, descrizione
      breve/lunga, categoria, contatti).
- [ ] **Classificazione contenuti** (questionario IARC in Play Console).
- [ ] **Dichiarazioni policy**: vedi sotto.

## Attenzione: policy tabacco/nicotina

Vape Pro è un calcolatore per liquidi con nicotina e coil: rientra
nell'area **tabacco e prodotti correlati** delle policy Google Play.
Possibili conseguenze da verificare in Play Console prima dell'invio:

- restrizione **solo maggiorenni** / classificazione alta;
- divieto di vendita/promozione di prodotti del tabacco: l'app non vende
  nulla e non fa pubblicità, va dichiarato chiaramente nella scheda;
- eventuali limiti per paese e per la monetizzazione (l'app è gratuita e
  senza pubblicità: dichiararlo).

Non dare per scontata l'approvazione: leggere la policy "Tobacco and
related products" vigente e, se serve, chiedere chiarimento al supporto
Play prima di pagare/annunciare.

## Passi consigliati

1. Repository GitHub (pubblica o privata: decide Fabio) con questo codice.
2. Release GitHub v1.4.2 con APK `Vape-Pro-v1.4.2.apk` allegato per i tester.
3. Account Play Console (25 USD) + verifica identità.
4. Generare chiave upload, attivare Play App Signing, produrre AAB.
5. Privacy policy online + Data safety + classificazione contenuti.
6. Scheda store completa (icona, feature graphic, screenshot, testi).
7. Test chiuso con almeno 12 tester (se richiesto per il nuovo account).
8. Richiesta produzione e invio in revisione.

## Sicurezza repository

- Mai committare `*.keystore`, `*.jks`, password, `key.properties`:
  già esclusi in `.gitignore`.
- La chiave debug attuale serve solo per le prove locali/di Fabio e non va
  usata per Play.
