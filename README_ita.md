<!-- =============================================================================
NEXUSWAVE-ANDROID
Copyright (C) JuanenRac (Electro Hobby 3D) <electrohobby3d@gmail.com>
GPL-3.0-or-later - see LICENSE
============================================================================= -->

<p align="center">
  <img src="images/NEXUSWAVE_BANNER.svg" alt="NEXUSWAVE-ANDROID banner" width="100%">
</p>

# NEXUSWAVE-ANDROID

<p align="center">
  <a href="README.md">English</a> |
  <a href="README_spa.md">Español</a> |
  <a href="README_deu.md">Deutsch</a> |
  <a href="README_fra.md">Français</a> |
  <b>Italiano</b> |
  <a href="README_jpn.md">日本語</a> |
  <a href="README_zho.md">简体中文</a> |
  <a href="README_por.md">Português</a>
</p>

### Controllo remoto e supervisione su Android

<p align="center">
  <img src="https://img.shields.io/badge/License-GPL--3.0--or--later-0284c7.svg" alt="License">
  <img src="https://img.shields.io/badge/Version-0.0.6-1d4ed8.svg" alt="Version">
  <img src="https://img.shields.io/badge/Maturity-functional-94a3b8.svg" alt="Maturity">
</p>

---

**A che punto è:** versione 0.0.6. Finora ci sono i primi pezzi funzionanti, provati solo con test automatici su PC; le altre funzioni descritte sotto sono previste. Nulla è stato provato su hardware reale.

## Panoramica

NEXUSWAVE è una piattaforma modulare di nodi, sottosistemi e strumenti per generare, elaborare, distribuire, sorvegliare e controllare la radiodiffusione FM analogica. Lavora con MPX in banda base; non genera né amplifica RF.

L'app per telefono e tablet per sorvegliare e usare il sistema tramite il server, senza funzioni critiche in tempo reale. Oggi si collega a NEXUSWAVE-SERVER solo in HTTPS, con il certificato proprio del server fissato dalla sua impronta, e mostra lo stato del collegamento e dei nodi; i dati vecchi non vengono mai mostrati come stato attuale. Ha l'accesso con ruoli e secondo fattore facoltativo (o un token di lettura facoltativo), più server salvati, aggiornamenti e backup cifrato secondo il ruolo, pagine di aiuto e informazioni, e può passare la sessione all'app dell'orologio dopo una conferma. Mostra gli allarmi, l'audio e l'RDS di ogni nodo e le catene principale e di riserva; i ruoli autorizzati riconoscono gli allarmi, scelgono un percorso e inviano comandi ai nodi, ciascuno dopo una conferma. L'avvio di un trasmettitore accende la RF e richiede anche di spuntare una casella. Provata solo contro simulacri di prova, non con un server installato né su un dispositivo. La prima schermata ha anche un selettore di temi colore, lo stesso catalogo di NEXUSWAVE-STUDIO, con il tema del marchio per primo; la scelta viene ricordata sul telefono. Non è stato visto su un dispositivo. Ha anche un blocco facoltativo con il telefono, spento alla consegna, misuratori di livello di ogni nodo quando il server li fornisce, lo storico delle letture e il registro di emissione, in sola lettura, con un interruttore per ogni nuova sezione; i valori simulati sono contrassegnati. Non provato su un dispositivo. Il server si può configurare anche scansionando il QR di abbinamento di Studio o cercando sulla rete locale, ciascuno con il suo interruttore, disattivato di fabbrica; nessuno dei due effettua l'accesso. La pagina di emissione mostra i silenzi segnalati dai nodi. Solo test unitari; non provato su un telefono. Mentre è attivo un avviso di emergenza, ogni pagina mostra una fascia con il pulsante per terminarlo; una prova o un allarme si avviano solo dalla pagina RDS, con una casella spuntata e una conferma. La pagina RDS modifica le impostazioni di una stazione con le stesse regole di NEXUSWAVE-STUDIO, con cinque profili di vista, file e stazioni salvate, testi in diretta e l'invio a un nodo dopo una conferma. RDS2 è mostrato spento e simulato. La pagina di emissione ha il registro degli avvisi, e un amministratore cambia gli interruttori del server per avvisi e messaggi sul traffico (disattivati di fabbrica) e quello del registro dei silenzi. Non verificato con alcun ricevitore; solo test unitari.

## Schermate

<p align="center">
  <img src="docs/screenshots/android-app.png" alt="La pagina di stato dell'app su un emulatore, con letture inventate; non un telefono reale né un server." width="35%">
</p>

<p align="center"><em>La pagina di stato dell'app su un emulatore, con letture inventate; non un telefono reale né un server.</em></p>

## Stato del progetto

🟢 Fatto e verificato · 🟡 Funziona con limiti noti · 🟠 Parziale o non verificato · 🔴 Non fatto

| Area | Stato | Cosa significa |
|---|---|---|
| Software | 🟠 | Scritto in parte: esistono i primi pezzi; le altre funzioni previste non sono scritte. |
| Test | 🟠 | Test automatici su PC con dati inventati; nessun apparecchio reale. |
| Hardware | 🔴 | Nulla è stato eseguito su hardware reale. |
| Documentazione | 🟠 | Otto README e prime note; crescerà con il codice. |

## Ambito previsto

- Stato dei nodi e degli allarmi
- Comandi confermati tramite il server
- Otto lingue

## Architettura

<p align="center">
  <img src="images/architecture.svg" alt="NEXUSWAVE-ANDROID - Architettura" width="100%">
</p>

Parti principali: Server address policy, Status screen.

## Struttura del repository

<p align="center">
  <img src="images/repository-structure.svg" alt="NEXUSWAVE-ANDROID - Struttura del repository" width="100%">
</p>

## Per iniziare

Clona il repository ed esegui il controllo e i test (Python 3.11 o superiore; gli altri strumenti dipendono dal linguaggio del repository):

```bash
git clone https://github.com/JuanenRac/NEXUSWAVE-ANDROID.git
cd NEXUSWAVE-ANDROID
python tools/nexuswave_ci_validate.py
python tools/nexuswave_project_tool.py build-test .
```

## Regole di base

- Qui nulla è validato su hardware reale; i risultati vengono da documenti, test o simulatori.
- Le protezioni critiche sono fisiche o in un controllore indipendente; nessun ruolo o comando le esclude e ogni nodo resta autonomo.
- Al banco usa un carico fittizio o nessuno stadio RF e rispetta la legge del tuo paese.

## Repository collegati

**NEXUSWAVE** è formato da repository indipendenti. Ognuno ha la sua versione, i suoi test e il suo README; questa è l'intera famiglia:

* **[NEXUSWAVE-DOCS](https://github.com/JuanenRac/NEXUSWAVE-DOCS)** - Documentazione, marchio e generatore di README di NEXUSWAVE
* **[NEXUSWAVE-CORE](https://github.com/JuanenRac/NEXUSWAVE-CORE)** - Contratti, modelli e schemi condivisi di NEXUSWAVE
* **[NEXUSWAVE-API](https://github.com/JuanenRac/NEXUSWAVE-API)** - Contratto HTTP, WebSocket e MQTT versionato di NEXUSWAVE
* **[NEXUSWAVE-SDK](https://github.com/JuanenRac/NEXUSWAVE-SDK)** - Librerie client dell'API di NEXUSWAVE
* **[NEXUSWAVE-TEST](https://github.com/JuanenRac/NEXUSWAVE-TEST)** - Simulatori, vettori di conformità e banchi di NEXUSWAVE
* **[NEXUSWAVE-AUDIO-DSP](https://github.com/JuanenRac/NEXUSWAVE-AUDIO-DSP)** - Algoritmi DSP riutilizzabili e motori MPX e RDS
* **[NEXUSWAVE-FIRMWARE](https://github.com/JuanenRac/NEXUSWAVE-FIRMWARE)** - Software embedded comune dei nodi NEXUSWAVE
* **[NEXUSWAVE-NODE-IP-MPX](https://github.com/JuanenRac/NEXUSWAVE-NODE-IP-MPX)** - Audio IP in MPX stereo e RDS
* **[NEXUSWAVE-NODE-RDS](https://github.com/JuanenRac/NEXUSWAVE-NODE-RDS)** - Nodo di generazione RDS
* **[NEXUSWAVE-NODE-AUDIO-PROCESSOR](https://github.com/JuanenRac/NEXUSWAVE-NODE-AUDIO-PROCESSOR)** - Nodo di elaborazione audio e ridondanza delle sorgenti
* **[NEXUSWAVE-NODE-MONITOR](https://github.com/JuanenRac/NEXUSWAVE-NODE-MONITOR)** - Monitor e analizzatore di audio, MPX e RDS
* **[NEXUSWAVE-NODE-TRANSMITTER-CONTROL](https://github.com/JuanenRac/NEXUSWAVE-NODE-TRANSMITTER-CONTROL)** - Telemetria, allarmi e controllo autorizzato dei trasmettitori
* **[NEXUSWAVE-SERVER](https://github.com/JuanenRac/NEXUSWAVE-SERVER)** - Server API di NEXUSWAVE
* **[NEXUSWAVE-NETWORK](https://github.com/JuanenRac/NEXUSWAVE-NETWORK)** - Trasporto, rilevamento e comunicazione sicura
* **[NEXUSWAVE-MONITORING](https://github.com/JuanenRac/NEXUSWAVE-MONITORING)** - Servizio di telemetria e allarmi del server
* **[NEXUSWAVE-UI](https://github.com/JuanenRac/NEXUSWAVE-UI)** - Componenti web condivisi e regole di design
* **[NEXUSWAVE-STUDIO](https://github.com/JuanenRac/NEXUSWAVE-STUDIO)** - Console web di NEXUSWAVE
* **[NEXUSWAVE-HMI-LOCAL](https://github.com/JuanenRac/NEXUSWAVE-HMI-LOCAL)** - Schermo tattile locale di esercizio
* **[NEXUSWAVE-HMI-NETWORK](https://github.com/JuanenRac/NEXUSWAVE-HMI-NETWORK)** - Un pannello autonomo per il banco o la parete: uno schermo touch ESP32-P4 da 10,1 pollici che funziona da solo e raggiunge il server via Ethernet o Wi-Fi
* **[NEXUSWAVE-HARDWARE](https://github.com/JuanenRac/NEXUSWAVE-HARDWARE)** - Elettronica, meccanica e catena MPX analogica
* **[NEXUSWAVE-TOOLS](https://github.com/JuanenRac/NEXUSWAVE-TOOLS)** - Utilità di prova, diagnostica e manutenzione
* **[NEXUSWAVE-UPDATER](https://github.com/JuanenRac/NEXUSWAVE-UPDATER)** - Installa e aggiorna NEXUSWAVE su un computer
* **NEXUSWAVE-ANDROID** (questo repository) - Controllo remoto e supervisione su Android
* **[NEXUSWAVE-IOS](https://github.com/JuanenRac/NEXUSWAVE-IOS)** - Gestione e monitoraggio remoti su iPhone
* **[NEXUSWAVE-WATCH-ANDROID](https://github.com/JuanenRac/NEXUSWAVE-WATCH-ANDROID)** - Stato e allarmi su un orologio Wear OS

## 👤 Autore

**JuanenRac (Electro Hobby 3D)** · electrohobby3d@gmail.com

## Licenza

GPL-3.0-or-later. Vedi [LICENSE](LICENSE). Controlla le licenze del codice di terzi prima di riutilizzarlo.
