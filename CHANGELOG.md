# Changelog

## [Unreleased]

- Screenshots in the eight READMEs, taken from the running software (`docs/screenshots/`); the captions say where the data comes from. The `Screenshots` workflow of NEXUSWAVE-DOCS takes them again.

- Tests of the server address rule cover the private-range boundaries, look-alike hosts, spaces and scheme case, hostless forms and malformed input that must not throw.
- The project manifest states its level of evidence (`evidence`: `none`, nothing has been shown to work on a bench or in use) and whether the repository depends on hardware (`hardware_bound`: `false`).
- **Compiles against Android SDK 37.1:** the updated Compose libraries need that minor API level; the target and minimum versions of the app do not change.

### Changed

- The banner has the same composition as in the sister ecosystem: the emblem on the left, the name, the group and the technologies.
- The name and e-mail of the author are now in the file headers and in an author section of the README in the eight languages.
- The shared validator requires `evidence` and `hardware_bound` in the project manifest.
- The workflows use the newer pinned versions of the actions they call.

## [0.0.1]

- Repository skeleton: manifest, documentation in eight languages, shared checks and CI.
- Remote operation and monitoring from phone or tablet: first minimal structure with its tests.
