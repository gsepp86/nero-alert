# NeroAlert

🇬🇧 [English version](README.en.md)

Avviso batteria scarica per Android, con overlay nero a tutto schermo.

## Cosa fa

- Controlla il livello della batteria in background.
- Quando la batteria arriva alla soglia scelta (1% – 50%), mostra un overlay nero a tutto schermo con la scritta **SPEGNI IL DISPOSITIVO**.
- Riparte da solo dopo un riavvio del telefono.
- Tema scuro con accento sul nero.


Se vuoi sostenere il mio lavoro, premi il pulsante qui sotto per donare una somma a tua scelta. Ti ringrazio se lo farai! 😉

<a href="https://paypal.me/PeppeCP"><img src="https://img.shields.io/badge/Donate-PayPal-blue.svg?logo=paypal&style=for-the-badge" alt="Donate via PayPal" width="220"></a>

## Compatibilità

- Android 4.4 (API 19) e versioni successive.
- Su Android 6.0 e successivi serve il permesso **Visualizza sopra altre app**. L'app lo chiede al primo avvio.
- Su Android 13 e successivi serve il permesso per le notifiche (la notifica tiene il servizio attivo).

## Download

Scarica l'APK dalla pagina [Releases](../../releases) e installalo sul telefono.
Può essere necessario abilitare "Installa app sconosciute" nelle impostazioni.

## Come si usa

1. Apri NeroAlert.
2. Scegli la percentuale con lo slider.
3. Tocca **ATTIVA AVVISO**.
4. Concedi il permesso overlay se richiesto.

Per fermare l'avviso, tocca **DISATTIVA AVVISO**.

## Build da sorgente

Serve JDK 17 e Android SDK (platform 34, build-tools 34.0.0).

```bash
gradle assembleDebug
```

APK generato in `app/build/outputs/apk/debug/app-debug.apk`.

Puoi anche aprire il progetto in Android Studio (Gradle gestisce il wrapper).

Per la variante release firmata:

```bash
gradle assembleRelease
```

La chiave di firma è inclusa nel repository (`signing/neroa-lert.jks`, vedi `keystore.properties`).
È una chiave pubblica usata solo per firmare questa app: permette aggiornamenti con la stessa firma.
Non usarla per altro.

La GitHub Action `.github/workflows/release.yml` compila l'APK firmato e lo allega a ogni release con tag `v*`.

## Licenza

MIT.

