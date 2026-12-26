# Client boundary

The app watches and operates through the server. It has no real-time critical function and it does not talk to equipment directly. Offline behaviour and synchronisation are not defined yet: without a connection it shows that the data is old or missing and keeps no order to send later.

## Connection

HTTPS only, port 18543 unless another is written. A certificate made by the installation is accepted by its SHA-256 fingerprint. The health route gets no secret.

## Alarms, audio, chains and orders

- Alarms, the audio chain and the main and backup chains are read with the rest of the state, every few seconds while the application is on screen. A server without one of these routes is said not to give that data.
- Operators, technicians and administrators acknowledge alarms, order the chains (select, release, unlock) and order nodes; observers and a read token only read. Restarting a node is offered to technicians and administrators only, not to operators. The server decides again.
- Every order asks for confirmation and none is kept to be sent later. Chain orders only choose the selected path. `transmitter.start` is the one order that switches RF on: a box that is off on every visit has to be ticked first, and only that order carries `confirm`.

## RDS settings

- Editing sends nothing and needs no account. Station files and saved stations stay on the phone, as does the view profile of each user, which only chooses what is shown.
- Operators, technicians and administrators send the settings to a node, with a ticked box and a confirmation. While a warning is on at the node nothing is sent.
- A test or an alarm is started by administrators and technicians, and by operators only when the server allows it, with its own ticked box and a confirmation; only that request carries `confirm`.
- The live texts are read and saved by administrators and technicians. Saving asks for confirmation.
- RDS2 is shown as off and simulated; nothing about it is sent.

## Accounts, updates and backup

- Sign-in with user name, password and, when asked, a one-time code; or an optional read token. The read token lives in memory only. The session is kept sealed with a key of the Android Keystore, tied to the address and certificate that gave it, and is only sent back to them.
- "Remember me" is off by default and seals the user and the password with a key of the Android Keystore.
- The role decides what is offered; the server decides again on every request. Administrators and technicians see updates; only an administrator installs, goes back and makes backups.
- Updates do what the server has switched on (GitHub, signed package), and installing or going back asks for confirmation.
- A backup is received encrypted and saved where the person chooses. Restoring is left to the console.

## Handing the session over to the watch

When signed in, the account page can send the session to NEXUSWAVE-WATCH-ANDROID through the Data Layer of Wear OS: the address, the certificate fingerprint and the session token, never the password, and only after a confirmation that names the watch and the server. It needs the fingerprint: without one nothing is offered. The message is a request that is not stored on the way, and nothing of it is logged. When the session ends on the phone (signing out, the server ending it or choosing another server) a data item without any secret tells the watch to erase it, also when the watch is reached later. The phone keeps its own session sealed and takes it up at the next start after asking the server; it forgets it on signing out or when the server refuses it.

Both applications have the identifier `es.electrohobby3d.nexuswave`, and the Data Layer also requires them to be signed with the same key. No release key is configured: a debug build is signed with the debug key of the computer that builds it, so the phone and watch packages must come from the same computer (or be signed afterwards with one key). The packages of two separate GitHub Actions runs have different keys and do not find each other. Both devices need Google Play services.

Tried only with unit tests and a build: not with a real phone and watch.
