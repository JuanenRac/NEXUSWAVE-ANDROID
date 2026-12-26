# Screens

What each screen of the app shows and how it behaves. Nothing here has been tried on a phone or against real equipment.

## Common rules

- A state is told by an icon, a word and a colour, never by colour alone: normal, check, alarm or no data.
- Readings are drawn only while the answer of the server is current. Old readings, a locked server or a missing route give an empty state that says why.
- Simulated readings carry the "Simulated data" mark wherever they appear.
- Nothing is computed to fill a gap: what a node does not report is shown as not reported or left out.

## Screens

| Screen | What it shows | What can be touched |
|---|---|---|
| Start | The mark drawn and moving, then the application | A touch ends it |
| Status | The link, figures of nodes, alarms, audio nodes and chains, the signal chain of a node, an FM dial and power for each transmitter that is reported, the nodes and a button for every section | The figures open their pages; each stage of the chain opens its detail |
| Alarms | A bar of the severities and one card for each active alarm with its severity, action, reading and time; the latest changes | A severity shows only its alarms; acknowledge, for the roles that may |
| Audio and RDS | For each node the signal chain, segmented level meters with the held peak, dials for deviation, pilot and RDS, the level read since the page was opened, and network paths A and B | Each stage and each network node opens its detail |
| Main and backup chain | The two legs, which one is selected and reaches the output, reasons and latest events | Each leg opens its reasons; select, return to automatic and unlock, for the roles that may |
| Orders | A card for each node with a button for each order | Every order asks to be confirmed; starting a transmitter needs its own box |
| History | An area chart for each reading with the lowest and highest of each span | Touching or dragging over a chart says the reading of that moment |
| RDS | Cards for the settings of a station, with character meters, a dial of alternative frequencies and a drawing of a receiver; the checks, the send to a node and the live texts. The view profile chooses the cards shown; what it hides is kept and sent | Fields and switches; open and save station files; send, a test or an alarm, and saving live texts each ask to be confirmed |
| Emission log | A timeline of the last 24 hours and the list of what was on air, warnings and silences; server switches | A bar of the timeline says what it was; switches, for the roles that may |
| Server, Backup, Help | A picture of the link to the server; the length of the passphrase; one card for each subject | A help card opens its words |
| More | The account, a tile for each remaining section and the colour theme | The tiles |

## Signal chain

Audio input, RDS, MPX and transmitter. Audio is in alarm with silence and to be checked with clipping. MPX is to be checked when the peak deviation passes 75 kHz. The transmitter stage is what its node reports to the server (frequency and forward power; alarm with a fault or an open interlock, to be checked when muted); without a fresh report it is "Not reported".

## Pictures

The workflow `release-smoke.yml` draws the screens in an emulator with made-up readings marked as simulated (`app/src/androidTest`) and keeps them as the artifact `screens`.
