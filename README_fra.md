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
  <b>Français</b> |
  <a href="README_ita.md">Italiano</a> |
  <a href="README_jpn.md">日本語</a> |
  <a href="README_zho.md">简体中文</a> |
  <a href="README_por.md">Português</a>
</p>

### Exploitation et supervision à distance sur Android

<p align="center">
  <img src="https://img.shields.io/badge/License-GPL--3.0--or--later-0284c7.svg" alt="License">
  <img src="https://img.shields.io/badge/Version-0.0.6-1d4ed8.svg" alt="Version">
  <img src="https://img.shields.io/badge/Maturity-functional-94a3b8.svg" alt="Maturity">
</p>

---

**Où en est le projet :** version 0.0.6. Pour l'instant, il y a de premières pièces qui fonctionnent, essayées seulement avec des tests automatiques sur PC ; les autres fonctions décrites ci-dessous sont prévues. Rien n'a été essayé sur du matériel réel.

## Vue d'ensemble

NEXUSWAVE est une plateforme modulaire de nœuds, de sous-systèmes et d'outils pour générer, traiter, distribuer, surveiller et contrôler la radiodiffusion FM analogique. Elle travaille en MPX bande de base ; elle ne génère ni n'amplifie de RF.

L'application pour téléphone et tablette pour superviser et exploiter le système par le serveur, sans fonctions critiques en temps réel. Aujourd'hui, elle se connecte à NEXUSWAVE-SERVER uniquement en HTTPS, avec le certificat propre du serveur fixé par son empreinte, et montre l'état de la liaison et des nœuds ; les données anciennes ne sont jamais présentées comme l'état actuel. Elle offre la connexion avec rôles et second facteur facultatif (ou un jeton de lecture facultatif), plusieurs serveurs enregistrés, les mises à jour et la sauvegarde chiffrée selon le rôle, des pages d'aide et à propos, et peut transmettre la session à l'application de la montre après confirmation. Elle montre les alarmes, l'audio et le RDS de chaque nœud ainsi que les chaînes principale et de secours ; les rôles autorisés acquittent les alarmes, choisissent un chemin et envoient des ordres aux nœuds, chacun après confirmation. Démarrer un émetteur met la RF en marche et demande en plus de cocher une case. Essayée seulement contre des doublures de test, pas contre un serveur installé ni sur un appareil. Le premier écran a aussi un sélecteur de thèmes de couleur, le même catalogue que NEXUSWAVE-STUDIO, avec le thème de la marque en premier ; le choix est mémorisé sur le téléphone. Il n'a pas été vu sur un appareil. Elle a aussi un verrouillage facultatif par le téléphone, désactivé à la livraison, des indicateurs de niveau de chaque nœud quand le serveur les fournit, l'historique des mesures et le journal d'émission, en lecture seule, avec un interrupteur pour chaque nouvelle section ; les valeurs simulées sont marquées. Non essayé sur un appareil. Le serveur peut aussi être configuré en scannant le QR code d'appairage de Studio ou en cherchant sur le réseau local, chacun avec son interrupteur, désactivé à la livraison ; aucun n'ouvre de session. La page d'émission montre les silences signalés par les nœuds. Tests unitaires seulement ; non essayé sur un téléphone. Tant qu'une alerte d'urgence est active, chaque page affiche un bandeau avec le bouton pour y mettre fin ; un essai ou une alarme ne se lance que depuis la page RDS, avec une case cochée et une confirmation. La page RDS modifie les réglages d'une station avec les mêmes règles que NEXUSWAVE-STUDIO, avec cinq profils d'affichage, des fichiers et des stations enregistrées, des textes en direct et l'envoi à un nœud après confirmation. RDS2 est montré éteint et simulé. La page d'émission contient le journal des alertes, et un administrateur change les interrupteurs du serveur pour les alertes et les messages de trafic (désactivés d'usine) ainsi que celui du journal des silences. Vérifié avec aucun récepteur ; tests unitaires seulement.

## Captures d'écran

<p align="center">
  <img src="docs/screenshots/android-app.png" alt="La page d'état de l'application dans un émulateur, avec des mesures inventées ; ni un vrai téléphone ni un serveur." width="35%">
</p>

<p align="center"><em>La page d'état de l'application dans un émulateur, avec des mesures inventées ; ni un vrai téléphone ni un serveur.</em></p>

## État du projet

🟢 Fait et vérifié · 🟡 Fonctionne avec des limites connues · 🟠 Partiel ou non vérifié · 🔴 Pas fait

| Domaine | État | Signification |
|---|---|---|
| Logiciel | 🟠 | Écrit en partie : les premières pièces existent ; les autres fonctions prévues ne sont pas écrites. |
| Tests | 🟠 | Tests automatiques sur PC avec des données inventées ; aucun matériel réel. |
| Matériel | 🔴 | Rien n'a tourné sur du matériel réel. |
| Documentation | 🟠 | Huit README et premières notes ; elle grandira avec le code. |

## Périmètre prévu

- État des nœuds et des alarmes
- Commandes confirmées par le serveur
- Huit langues

## Architecture

<p align="center">
  <img src="images/architecture.svg" alt="NEXUSWAVE-ANDROID - Architecture" width="100%">
</p>

Parties principales: Server address policy, Status screen.

## Structure du dépôt

<p align="center">
  <img src="images/repository-structure.svg" alt="NEXUSWAVE-ANDROID - Structure du dépôt" width="100%">
</p>

## Démarrage

Clonez le dépôt puis lancez le contrôle et les tests (Python 3.11 ou plus récent ; les autres outils dépendent du langage du dépôt) :

```bash
git clone https://github.com/JuanenRac/NEXUSWAVE-ANDROID.git
cd NEXUSWAVE-ANDROID
python tools/nexuswave_ci_validate.py
python tools/nexuswave_project_tool.py build-test .
```

## Règles de base

- Rien ici n'est validé sur du matériel réel ; les résultats viennent de documents, de tests ou de simulateurs.
- Les protections critiques sont physiques ou dans un contrôleur indépendant ; aucun rôle ni commande ne les annule, et chaque nœud reste autonome.
- Au banc, utilisez une charge fictive ou aucun étage RF et respectez la loi de votre pays.

## Dépôts liés

**NEXUSWAVE** est composé de dépôts indépendants. Chacun a sa version, ses tests et son README ; voici toute la famille :

* **[NEXUSWAVE-DOCS](https://github.com/JuanenRac/NEXUSWAVE-DOCS)** - Documentation, marque et générateur de README de NEXUSWAVE
* **[NEXUSWAVE-CORE](https://github.com/JuanenRac/NEXUSWAVE-CORE)** - Contrats, modèles et schémas partagés de NEXUSWAVE
* **[NEXUSWAVE-API](https://github.com/JuanenRac/NEXUSWAVE-API)** - Contrat HTTP, WebSocket et MQTT versionné de NEXUSWAVE
* **[NEXUSWAVE-SDK](https://github.com/JuanenRac/NEXUSWAVE-SDK)** - Bibliothèques clientes de l'API NEXUSWAVE
* **[NEXUSWAVE-TEST](https://github.com/JuanenRac/NEXUSWAVE-TEST)** - Simulateurs, vecteurs de conformité et bancs de NEXUSWAVE
* **[NEXUSWAVE-AUDIO-DSP](https://github.com/JuanenRac/NEXUSWAVE-AUDIO-DSP)** - Algorithmes DSP réutilisables et moteurs MPX et RDS
* **[NEXUSWAVE-FIRMWARE](https://github.com/JuanenRac/NEXUSWAVE-FIRMWARE)** - Logiciel embarqué commun des nœuds NEXUSWAVE
* **[NEXUSWAVE-NODE-IP-MPX](https://github.com/JuanenRac/NEXUSWAVE-NODE-IP-MPX)** - Audio IP vers MPX stéréo et RDS
* **[NEXUSWAVE-NODE-RDS](https://github.com/JuanenRac/NEXUSWAVE-NODE-RDS)** - Nœud de génération RDS
* **[NEXUSWAVE-NODE-AUDIO-PROCESSOR](https://github.com/JuanenRac/NEXUSWAVE-NODE-AUDIO-PROCESSOR)** - Nœud de traitement audio et de redondance des sources
* **[NEXUSWAVE-NODE-MONITOR](https://github.com/JuanenRac/NEXUSWAVE-NODE-MONITOR)** - Moniteur et analyseur audio, MPX et RDS
* **[NEXUSWAVE-NODE-TRANSMITTER-CONTROL](https://github.com/JuanenRac/NEXUSWAVE-NODE-TRANSMITTER-CONTROL)** - Télémétrie, alarmes et contrôle autorisé d'émetteurs
* **[NEXUSWAVE-SERVER](https://github.com/JuanenRac/NEXUSWAVE-SERVER)** - Serveur d'API de NEXUSWAVE
* **[NEXUSWAVE-NETWORK](https://github.com/JuanenRac/NEXUSWAVE-NETWORK)** - Transport, découverte et communication sécurisée
* **[NEXUSWAVE-MONITORING](https://github.com/JuanenRac/NEXUSWAVE-MONITORING)** - Service de télémétrie et d'alarmes du serveur
* **[NEXUSWAVE-UI](https://github.com/JuanenRac/NEXUSWAVE-UI)** - Composants web partagés et règles de design
* **[NEXUSWAVE-STUDIO](https://github.com/JuanenRac/NEXUSWAVE-STUDIO)** - Console web de NEXUSWAVE
* **[NEXUSWAVE-HMI-LOCAL](https://github.com/JuanenRac/NEXUSWAVE-HMI-LOCAL)** - Écran tactile local d'exploitation
* **[NEXUSWAVE-HMI-NETWORK](https://github.com/JuanenRac/NEXUSWAVE-HMI-NETWORK)** - Un panneau autonome pour l'établi ou le mur : un écran tactile ESP32-P4 de 10,1 pouces qui fonctionne seul et joint le serveur par Ethernet ou Wi-Fi
* **[NEXUSWAVE-HARDWARE](https://github.com/JuanenRac/NEXUSWAVE-HARDWARE)** - Électronique, mécanique et chaîne MPX analogique
* **[NEXUSWAVE-TOOLS](https://github.com/JuanenRac/NEXUSWAVE-TOOLS)** - Utilitaires de test, de diagnostic et de maintenance
* **[NEXUSWAVE-UPDATER](https://github.com/JuanenRac/NEXUSWAVE-UPDATER)** - Installe et met à jour NEXUSWAVE sur un ordinateur
* **NEXUSWAVE-ANDROID** (ce dépôt) - Exploitation et supervision à distance sur Android
* **[NEXUSWAVE-IOS](https://github.com/JuanenRac/NEXUSWAVE-IOS)** - Exploitation et supervision à distance sur iPhone
* **[NEXUSWAVE-WATCH-ANDROID](https://github.com/JuanenRac/NEXUSWAVE-WATCH-ANDROID)** - État et alarmes sur une montre Wear OS

## 👤 Auteur

**JuanenRac (Electro Hobby 3D)** · electrohobby3d@gmail.com

## Licence

GPL-3.0-or-later. Voir [LICENSE](LICENSE). Vérifiez les licences du code tiers avant de le réutiliser.
