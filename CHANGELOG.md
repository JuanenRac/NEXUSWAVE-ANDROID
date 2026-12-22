# Changelog

## [Unreleased]

### Documentation

- The screenshots of the README files are taken again on the emulator, with the colour themes.

- README (eight languages): describe the colour theme selector, not seen on a device.
- The default port of NEXUSWAVE-SERVER is now 18190 (it was 18090, which another program of the same machine uses); the defaults and examples here follow.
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

## [0.0.1]

- Repository skeleton: manifest, documentation in eight languages, shared checks and CI.
- Remote operation and monitoring from phone or tablet: first minimal structure with its tests.
