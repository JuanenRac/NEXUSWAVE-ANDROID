# Changelog

## [Unreleased]

## [0.0.6] - Audio page and listening, RDS editing, visual pages and one amber sign for simulated data

- The picture of the README is the status page of the app as it is now, on an emulator with made-up readings.
- The notice of simulated data is one amber S in the top bar, on every page and only with simulated data; holding it says the words.
- Project manifest: maturity `functional` and evidence `simulator`, shown by the README files and the banner. Tried with automated tests and simulation, not on real hardware.
- The check that starts the release APK in an emulator gives up after a limit of time when the device stops answering.
- Signs in place of words on the everyday buttons (save, cancel, close, back, refresh, add, remove, edit and more). The words remain the name of each sign and show on a long press, in the eight languages. Orders that change or stop what goes on air, restart or replace something keep their words beside the sign and keep their confirmation.
- Audio page, signed in: meters at the input and output of the audio processor and of the stereo coder, chosen with drawing buttons.
- Listening on the phone, one point at a time (what arrives by the network, after the processor or after the stereo coder), with the switch of the server (off from the factory) and an account that is not an observer. It stops on leaving the page or the application. No node sends its audio yet: only the made up sound of the simulation is heard, marked as simulated. Not tried on a telephone.

- RDS page: the settings of a station edited on the phone with the same rules, routes, permissions and confirmations as NEXUSWAVE-STUDIO (name modes, character meters, a dial of alternative frequencies, programme type, RadioText, other networks, timetable, inputs, groups, traffic and warning messages, station files, saved stations and live texts), with a view profile (basic, intermediate, advanced, complete, rds2) that hides and grants nothing. A test or an alarm can now be started from it, after a ticked box and a confirmation. RDS2 is shown as off and simulated. A switch removes the page. Eight languages and tests. Not tried on a phone or against a receiver.
- The application starts with the mark drawn and moving (letters, orbit, network, radio waves and the name in white, silver and blue). A touch ends it, and with the animations of the phone off it stands still.
- Status page: a card for each transmitter whose node reports it, with an FM dial, the forward power and what holds it (fault, interlock, mute), read only; the transmitter stage of the signal chain says the same. It needs a NEXUSWAVE-SERVER with the power timetables. Old reports are not drawn as the state of now.
- Alarms: a bar of the severities whose buttons show only one. Emission log: a timeline of the last 24 hours with on air, silences and warnings that can be touched. Help: one card for each subject that opens. Server page: a picture of the link. Backup: how long the passphrase still has to be. Eight languages and tests. Not tried on a phone.
- The app asks the server for the alarms in its own language (`?lang=`), so the messages the server knows come in it.
- Shared project tool: `ctest` runs with `--no-tests=error`, and the changelog is no longer merged with `merge=union`.
- Simulated data is now said once, by one discreet mark in the top corner that every page shows. The chips that repeated it on cards, lists, diagrams and dialogs are gone. Eight languages and tests. Not tried on a phone.

## [0.0.5] - Visual screens with meters, signal chain and icon menus

- A new look on every screen: cards with icons and coloured states (icon, word and colour), a status page with large figures that open their pages and large buttons for every section, and a menu of tiles.
- Signal chain of each node (audio, RDS, MPX, transmitter) that can be touched to see its detail. The state of the transmitter is shown as not reported, because the server does not give it.
- Audio page: segmented level meters with the peak held for a moment, dials for deviation, pilot and RDS, and the level read since the page was opened.
- Diagrams of the main and backup chain and of network paths A and B; touching them shows the reasons and figures.
- History: an area chart that says the reading where it is touched. Alarms, orders, emission log, warnings, updates, backup, help, sign-in and lock screens have icons and cards, and empty and error states of their own.
- The bar at the bottom shows how many alarms are not acknowledged. Eight languages and tests. Not tried on a phone.
- The CI draws every screen in an emulator, with made-up readings marked as simulated, and keeps the pictures.

- Network paths on the audio page: which path brings packets, the packets each one missed, their difference and the playout time error, with a warning while a path is silent (from a server that offers them). Not tried with two real networks.
- The alarms of the scheduled reports (`report_attention`, `report_failed`) and of one network path down have their title and action in the eight languages.
- A test stops a password, PIN or token field without the eye that shows and hides it.

## [0.0.4] - Set up by QR, emergency warning banner and node silences

- A server switch lets operators start an emergency alarm or test too (changed by an administrator, off at the factory), with the same confirmation and record. Not checked against receivers. The switch is in the emission page; an alarm is still not started from the phone.
- Emergency warnings (EWS): a banner on every page while one is on, with the button to end it (operator, technician and administrator), its log in the emission page and the switches of warnings and of traffic messages (administrator), both off at the factory. A warning is not started from the phone. Not checked against receivers. Eight languages. It needs a NEXUSWAVE-SERVER with these functions; not tried on a phone.
- The writing down of silences can be switched on and off on the phone too (administrator and technician).
- Setting up without typing the address: scan the pairing QR code of Studio, or search the local network for servers. Each has its switch, off at the factory; neither signs anybody in. A server found on the network shows its certificate fingerprint to compare before it is used. Eight languages. It needs a NEXUSWAVE-SERVER with these functions; not tried on a phone.
- Emission page: the silences the nodes report, with their start and end, simulated ones marked.

## [0.0.3] - History, level meters and a lock timeout fix

- The lock of the application now counts the time the phone sleeps: it used a clock that stops then, so an application left for hours could open without asking.
- More tests: answers of the server cut at every length or with values of another kind are read without failing.
- README (eight languages): the phone lock, the level meters and the history and emission pages.
- Optional lock with the phone (fingerprint, face, PIN, pattern or password): to open the application, before orders that change something, and how long one check counts. Both off by factory; a phone without a screen lock is never shut out and the locked screen offers signing in again with the password. Stopping a transmission is never held back by it.
- Level meters of the audio input of each node on the audio page, with silence, clipping and composite figures, when the server gives them; readings that stop arriving are not shown as current, and simulated values are marked.
- History of the readings of a node (1 h, 6 h, 24 h) and the emission log, as NEXUSWAVE-SERVER gives them. Read only.
- A page for the lock and for switching each new section off on the phone. Eight languages and tests. Not tried on a device.
- CI: a push starts the workflows only on `main`, so a pull request is no longer checked twice.

## [0.0.2] - New sign-in and logo at start

- Sign-in as the first screen, as in the other phone applications of the family: official logo, state of the link, server address and certificate fingerprint, user, password with an eye, "remember me", the one-time code as its own step, saved servers, clear errors, where the first user of a new server comes from, and reading without an account. The session is kept encrypted on the phone (never the password) until it expires or the person signs out. Eight languages and tests. Not tried on a device.
- The application opens with the NEXUSWAVE logo, which now is also its icon; the splash does not hold back the start.
- A bar at the bottom with Status, Alarms, Audio and RDS, Redundancy, Orders and More; the account is behind the icon at the top. Sources are now in `model` and `network` packages and the screens in files by their part, as in the rest of the family.
- Workflow `Debug APK` (`.github/workflows/apk-debug.yml`): builds the debug APK of each pull request and of main and keeps it with its SHA-256.
- Alarms: the reading that raised one, the mark of simulated values and since when it is active; in the latest changes, when each one happened, who acknowledged it and how long the alarm lasted. Eight languages and tests.
- CodeQL workflow: newer pinned version of the CodeQL action.
- The project manifest and the texts of the README files (eight languages) describe what the repository does today in place of calling it a skeleton.
- An operator is no longer offered to restart a node; administrators and technicians are, as the server now requires. Identify and the orders of the transmitter stay for the three roles. Eight languages and a test.

### Added

- Workflow `Release APK starts` (`.github/workflows/release-smoke.yml`, with `tools/release_smoke.sh`): builds the release APK, signs it with a throwaway key made in the run, starts it twice in an emulator and fails when the app closes. It runs on pull requests that change the app or its build, and by hand. No release key is in it.

## [0.0.1] - Sign-in, alarms, chains and orders on the phone

- README in eight languages brought up to date with what is on `main`, generated from NEXUSWAVE-DOCS. The picture is taken again on the emulator and the notes of the manifest say what the application does now.
- Repository skeleton: manifest, documentation in eight languages, shared checks and CI.
- Remote operation and monitoring from phone or tablet: first minimal structure with its tests.

### Added

- Alarms of the server, with their title and action in the eight languages (the catalogue of NEXUSWAVE-CORE), acknowledging for operators, technicians and administrators after a confirmation, and a count of the pending ones on the first screen.
- Audio and RDS of each node of the chain (level, clock drift, RTP counters, peak limiter, PI and PS), read only.
- Main and backup chains (`/api/v1/redundancy`): selected path, mode, locks, health and latest events; operators and above can select a path, return to automatic and unlock, each after a confirmation. These orders never switch RF on.
- Orders to nodes (identify, restart, start and stop a transmitter) for operators and above, each after a confirmation. Starting a transmitter switches RF on: it is offered only after ticking a box that is off on every visit, and has its own warning.
- Old or missing data is never shown as current and nothing is offered about it. Tests of the parsers, the requests and the eight languages. Tried only against test doubles: not against an installed server or on a device.
- Manual workflow `APK build (manual)` (`.github/workflows/apk-build.yml`): builds the release APK unsigned, twice, with `SHA256SUMS`, a build manifest and a build provenance attestation. No signing key is in the workflow; the APK is signed on the maintainer's machine. It creates no release.
- Send the signed in session to the watch (NEXUSWAVE-WATCH-ANDROID) through the Data Layer of Wear OS, after a confirmation: address, certificate fingerprint and session token, never the password. Signing out erases it on the watch. Both packages must be signed with the same key. Eight languages and tests. Not tried on real devices.

### Documentation

- The screenshots of the README files are taken again on the emulator, with the colour themes.

- The application now connects to NEXUSWAVE-SERVER over HTTPS only (port 18543 when none is written), with the certificate fixed by its SHA-256 fingerprint when it is the equipment's own, and shows the state of the link and the nodes. No order is sent. Old data is never shown as the state of now.
- Sign-in with user name and password, with the one-time code (or a recovery code, showing how many are left) when the account asks for it, as an installed server requires to read; an optional read token can be used instead, kept in memory only. The session is kept in memory only and goes only to the address and certificate it came from.
- "Remember me", off by default: the user and the password are sealed with a key of the Android Keystore, for one server each; the one-time code is never kept.
- Updates for administrators and technicians as their role allows: state, checking GitHub, sending a signed package, and installing or going back only after a confirmation and only when the server has each switched on. An administrator can save an encrypted backup to a file.
- Several saved servers, an eye to show what is typed in the secret fields, help and about pages, and permission to reach the local network. Eight languages and tests. Not tried against a real installation or on a device.
- README (eight languages): describe the colour theme selector, not seen on a device.
- The default port of NEXUSWAVE-SERVER is now 18190 (it was 18090, which another program of the same machine uses); the defaults and examples here follow. That is the plain HTTP port on the server machine itself; from a phone the application uses the HTTPS port of the installation, 18543.
- Colour themes with a selector on the first screen, the same catalogue as NEXUSWAVE-STUDIO: the brand theme (white, silver and blue) plus silver, ocean, forest, amber, violet, ruby and graphite, each dark and light, and two high contrast ones. "Follow the system" is the default and the choice is remembered on the phone. A test checks the contrast of every theme (WCAG AA; the high contrast ones AAA). Texts in the eight languages. It has not been seen on a device.
- Screenshots in the eight READMEs, taken from the running software (`docs/screenshots/`); the captions say where the data comes from. The `Screenshots` workflow of NEXUSWAVE-DOCS takes them again.

- Tests of the server address rule cover the private-range boundaries, look-alike hosts, spaces and scheme case, hostless forms and malformed input that must not throw.
- The project manifest states its level of evidence (`evidence`: `none`, nothing has been shown to work on a bench or in use) and whether the repository depends on hardware (`hardware_bound`: `false`).
- **Compiles against Android SDK 37.1:** the updated Compose libraries need that minor API level; the target and minimum versions of the app do not change.

### Changed

- The banner has the same composition as in the sister ecosystem: the emblem on the left, the name, the group and the technologies.
- The name and e-mail of the author are now in the file headers and in an author section of the README in the eight languages.
- The shared validator requires `evidence` and `hardware_bound` in the project manifest.
- The workflows use the newer pinned versions of the actions they call.

### Fixed

- The release build no longer fails its lint check (`InvalidFragmentVersionForActivityResult`): the application requires `androidx.fragment` 1.8.9.
