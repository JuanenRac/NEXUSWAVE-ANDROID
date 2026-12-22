# Client boundary

The app watches and operates through the server. It has no real-time critical function and it does not talk to equipment directly. Offline behaviour and synchronisation are not defined yet: without a connection it shows that the data is old or missing and keeps no order to send later.

## Connection

HTTPS only, port 18543 unless another is written. A certificate made by the installation is accepted by its SHA-256 fingerprint. The health route gets no secret.

## Accounts, updates and backup

- Sign-in with user name, password and, when asked, a one-time code; or an optional read token. Both tokens live in memory only and the session is only sent to the address and certificate that gave it.
- "Remember me" is off by default and seals the user and the password with a key of the Android Keystore.
- The role decides what is offered; the server decides again on every request. Administrators and technicians see updates; only an administrator installs, goes back and makes backups.
- Updates do what the server has switched on (GitHub, signed package), and installing or going back asks for confirmation.
- A backup is received encrypted and saved where the person chooses. Restoring is left to the console.
