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
  <b>Deutsch</b> |
  <a href="README_fra.md">Français</a> |
  <a href="README_ita.md">Italiano</a> |
  <a href="README_jpn.md">日本語</a> |
  <a href="README_zho.md">简体中文</a> |
  <a href="README_por.md">Português</a>
</p>

### Fernbedienung und Überwachung auf Android

<p align="center">
  <img src="https://img.shields.io/badge/License-GPL--3.0--or--later-0284c7.svg" alt="License">
  <img src="https://img.shields.io/badge/Version-0.0.6-1d4ed8.svg" alt="Version">
  <img src="https://img.shields.io/badge/Maturity-functional-94a3b8.svg" alt="Maturity">
</p>

---

**Stand:** Version 0.0.6. Bisher gibt es erste funktionierende Teile, nur mit automatischen Tests am PC erprobt; die übrigen unten beschriebenen Funktionen sind geplant. Nichts wurde auf echter Hardware erprobt.

## Überblick

NEXUSWAVE ist eine modulare Plattform aus Knoten, Teilsystemen und Werkzeugen, um analogen UKW-Rundfunk zu erzeugen, zu verarbeiten, zu verteilen, zu überwachen und zu steuern. Sie arbeitet mit MPX im Basisband; sie erzeugt und verstärkt kein HF-Signal.

Die App für Telefon und Tablet zum Überwachen und Bedienen über den Server, ohne zeitkritische Funktionen. Heute verbindet sie sich nur über HTTPS mit NEXUSWAVE-SERVER, wobei das eigene Zertifikat des Servers über seinen Fingerabdruck festgelegt ist, und zeigt den Zustand der Verbindung und der Knoten; alte Daten werden nie als aktueller Stand angezeigt. Sie bietet Anmeldung mit Rollen und optionalem zweitem Faktor (oder ein optionales Lese-Token), mehrere gespeicherte Server, Aktualisierungen und verschlüsselte Sicherung je nach Rolle, Hilfe- und Info-Seiten und kann die Sitzung nach einer Bestätigung an die Uhr-App übergeben. Sie zeigt die Alarme, Audio und RDS jedes Knotens sowie die Haupt- und Reservekette; berechtigte Rollen quittieren Alarme, wählen einen Weg und senden Befehle an Knoten, jeweils nach einer Bestätigung. Das Starten eines Senders schaltet HF ein und verlangt zusätzlich ein Häkchen. Nur gegen Testattrappen erprobt, nicht gegen einen installierten Server oder auf einem Gerät. Der erste Bildschirm hat außerdem eine Auswahl von Farbthemen, denselben Katalog wie NEXUSWAVE-STUDIO, mit dem Markenthema zuerst; die Wahl bleibt auf dem Telefon gespeichert. Auf einem Gerät wurde es nicht gesehen. Außerdem gibt es eine optionale Sperre über das Telefon, ab Werk aus, Pegelanzeigen je Knoten, wenn der Server sie liefert, den Verlauf der Messwerte und das Sendeprotokoll, nur zum Lesen, mit einem Schalter für jeden neuen Bereich; simulierte Werte sind gekennzeichnet. Auf keinem Gerät erprobt. Der Server lässt sich auch durch Scannen des Kopplungs-QR-Codes von Studio oder durch Suche im lokalen Netzwerk einrichten, jeweils mit eigenem, ab Werk ausgeschaltetem Schalter; keines davon meldet jemanden an. Die Sendeseite zeigt die Stille, die die Knoten melden. Nur Unit-Tests; nicht auf einem Telefon erprobt. Solange eine Notfallwarnung läuft, zeigt jede Seite ein Banner mit der Schaltfläche zum Beenden; ein Test oder ein Alarm wird nur von der RDS-Seite aus gestartet, mit angehaktem Kästchen und Bestätigung. Die RDS-Seite bearbeitet die Einstellungen eines Senders nach denselben Regeln wie NEXUSWAVE-STUDIO, mit fünf Ansichtsprofilen, Dateien und gespeicherten Sendern, Live-Texten und dem Senden an einen Knoten nach Bestätigung. RDS2 wird als ausgeschaltet und simuliert angezeigt. Die Sendeseite enthält das Warnprotokoll, und ein Administrator ändert die Serverschalter für Warnungen und Verkehrsmeldungen (ab Werk ausgeschaltet) und den Schalter des Stille-Protokolls. Mit keinem Empfänger geprüft; nur Unit-Tests.

## Bildschirmfotos

<p align="center">
  <img src="docs/screenshots/android-app.png" alt="Die Statusseite der App in einem Emulator, mit erfundenen Werten; kein echtes Telefon und kein Server." width="35%">
</p>

<p align="center"><em>Die Statusseite der App in einem Emulator, mit erfundenen Werten; kein echtes Telefon und kein Server.</em></p>

## Projektstatus

🟢 Fertig und geprüft · 🟡 Funktioniert mit bekannten Grenzen · 🟠 Teilweise oder ungeprüft · 🔴 Nicht vorhanden

| Bereich | Stand | Bedeutung |
|---|---|---|
| Software | 🟠 | Teilweise geschrieben: die ersten Teile sind da; die übrigen geplanten Funktionen fehlen. |
| Tests | 🟠 | Automatische Tests am PC mit erfundenen Daten; keine echten Geräte. |
| Hardware | 🔴 | Nichts lief auf echter Hardware. |
| Dokumentation | 🟠 | Acht README und erste Notizen; wächst mit dem Code. |

## Geplanter Umfang

- Zustand von Knoten und Alarmen
- Bestätigte Befehle über den Server
- Acht Sprachen

## Architektur

<p align="center">
  <img src="images/architecture.svg" alt="NEXUSWAVE-ANDROID - Architektur" width="100%">
</p>

Hauptbestandteile: Server address policy, Status screen.

## Aufbau des Repositorys

<p align="center">
  <img src="images/repository-structure.svg" alt="NEXUSWAVE-ANDROID - Aufbau des Repositorys" width="100%">
</p>

## Erste Schritte

Repository klonen, dann Prüfung und Tests ausführen (Python 3.11 oder neuer; die übrigen Werkzeuge hängen von der Sprache des Repositorys ab):

```bash
git clone https://github.com/JuanenRac/NEXUSWAVE-ANDROID.git
cd NEXUSWAVE-ANDROID
python tools/nexuswave_ci_validate.py
python tools/nexuswave_project_tool.py build-test .
```

## Grundregeln

- Nichts hier ist auf echter Hardware validiert; Ergebnisse stammen aus Dokumenten, Tests oder Simulatoren.
- Kritische Schutzfunktionen sind physisch oder in einer unabhängigen Steuerung; keine Rolle und kein Befehl setzt sie außer Kraft, und jeder Knoten bleibt eigenständig.
- Am Prüfstand mit Kunstlast oder ohne HF-Stufe arbeiten und die Gesetze des Landes einhalten.

## Verwandte Repositorys

**NEXUSWAVE** besteht aus unabhängigen Repositorys. Jedes hat seine eigene Version, eigene Tests und ein eigenes README; das ist die ganze Familie:

* **[NEXUSWAVE-DOCS](https://github.com/JuanenRac/NEXUSWAVE-DOCS)** - Dokumentation, Marke und README-Generator von NEXUSWAVE
* **[NEXUSWAVE-CORE](https://github.com/JuanenRac/NEXUSWAVE-CORE)** - Gemeinsame Verträge, Modelle und Schemata von NEXUSWAVE
* **[NEXUSWAVE-API](https://github.com/JuanenRac/NEXUSWAVE-API)** - Versionierter HTTP-, WebSocket- und MQTT-Vertrag von NEXUSWAVE
* **[NEXUSWAVE-SDK](https://github.com/JuanenRac/NEXUSWAVE-SDK)** - Client-Bibliotheken der NEXUSWAVE-API
* **[NEXUSWAVE-TEST](https://github.com/JuanenRac/NEXUSWAVE-TEST)** - Simulatoren, Konformitätsvektoren und Prüfstände von NEXUSWAVE
* **[NEXUSWAVE-AUDIO-DSP](https://github.com/JuanenRac/NEXUSWAVE-AUDIO-DSP)** - Wiederverwendbare DSP-Algorithmen sowie MPX- und RDS-Engine
* **[NEXUSWAVE-FIRMWARE](https://github.com/JuanenRac/NEXUSWAVE-FIRMWARE)** - Gemeinsame Embedded-Software der NEXUSWAVE-Knoten
* **[NEXUSWAVE-NODE-IP-MPX](https://github.com/JuanenRac/NEXUSWAVE-NODE-IP-MPX)** - IP-Audio zu Stereo-MPX und RDS
* **[NEXUSWAVE-NODE-RDS](https://github.com/JuanenRac/NEXUSWAVE-NODE-RDS)** - Knoten für die RDS-Erzeugung
* **[NEXUSWAVE-NODE-AUDIO-PROCESSOR](https://github.com/JuanenRac/NEXUSWAVE-NODE-AUDIO-PROCESSOR)** - Knoten für Audioverarbeitung und Quellenredundanz
* **[NEXUSWAVE-NODE-MONITOR](https://github.com/JuanenRac/NEXUSWAVE-NODE-MONITOR)** - Monitor und Analysator für Audio, MPX und RDS
* **[NEXUSWAVE-NODE-TRANSMITTER-CONTROL](https://github.com/JuanenRac/NEXUSWAVE-NODE-TRANSMITTER-CONTROL)** - Telemetrie, Alarme und autorisierte Steuerung von Sendern
* **[NEXUSWAVE-SERVER](https://github.com/JuanenRac/NEXUSWAVE-SERVER)** - API-Server von NEXUSWAVE
* **[NEXUSWAVE-NETWORK](https://github.com/JuanenRac/NEXUSWAVE-NETWORK)** - Transport, Erkennung und sichere Kommunikation
* **[NEXUSWAVE-MONITORING](https://github.com/JuanenRac/NEXUSWAVE-MONITORING)** - Telemetrie- und Alarmdienst des Servers
* **[NEXUSWAVE-UI](https://github.com/JuanenRac/NEXUSWAVE-UI)** - Gemeinsame Web-Komponenten und Designregeln
* **[NEXUSWAVE-STUDIO](https://github.com/JuanenRac/NEXUSWAVE-STUDIO)** - Webkonsole von NEXUSWAVE
* **[NEXUSWAVE-HMI-LOCAL](https://github.com/JuanenRac/NEXUSWAVE-HMI-LOCAL)** - Lokaler Touchscreen zur Bedienung
* **[NEXUSWAVE-HMI-NETWORK](https://github.com/JuanenRac/NEXUSWAVE-HMI-NETWORK)** - Ein eigenständiges Bedienpult für Werkbank oder Wand: ein 10,1-Zoll-Touchbildschirm mit ESP32-P4, der für sich allein arbeitet und den Server über Ethernet oder WLAN erreicht
* **[NEXUSWAVE-HARDWARE](https://github.com/JuanenRac/NEXUSWAVE-HARDWARE)** - Elektronik, Mechanik und analoge MPX-Kette
* **[NEXUSWAVE-TOOLS](https://github.com/JuanenRac/NEXUSWAVE-TOOLS)** - Werkzeuge für Test, Diagnose und Wartung
* **[NEXUSWAVE-UPDATER](https://github.com/JuanenRac/NEXUSWAVE-UPDATER)** - Installiert und aktualisiert NEXUSWAVE auf einem Rechner
* **NEXUSWAVE-ANDROID** (dieses Repository) - Fernbedienung und Überwachung auf Android
* **[NEXUSWAVE-IOS](https://github.com/JuanenRac/NEXUSWAVE-IOS)** - Fernbedienung und Überwachung auf dem iPhone
* **[NEXUSWAVE-WATCH-ANDROID](https://github.com/JuanenRac/NEXUSWAVE-WATCH-ANDROID)** - Zustand und Alarme auf einer Wear-OS-Uhr

## 👤 Autor

**JuanenRac (Electro Hobby 3D)** · electrohobby3d@gmail.com

## Lizenz

GPL-3.0-or-later. Siehe [LICENSE](LICENSE). Lizenzen von Drittcode vor der Wiederverwendung prüfen.
