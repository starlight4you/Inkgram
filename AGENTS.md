# Inkgram build and release rules

These rules apply to automated agents and humans working in this repository.

## Nightly releases

- After every completed CI build, publish a nightly pre-release.
- Every nightly release must contain both architectures:
  - `Inkgram-nightly-arm64-v8a.apk`
  - `Inkgram-nightly-arm32-v7a.apk`
- Nightly releases are pre-releases and must never replace the latest stable release.
- Tag format: `v<version.name>-nightly.<YYYYMMDD>.<short-sha>`.
- Title format: `v<version.name> Nightly <YYYYMMDD> (<short-sha>)`.
- The `Android build` workflow builds both ABIs by default and publishes the
  nightly automatically. Do not create a nightly from only one architecture.
- CI signs every APK with the Inkgram Debug keystore from repository secrets
  (`INKGRAM_KEYSTORE_BASE64`, `INKGRAM_KEYSTORE_PASSWORD`, `INKGRAM_KEY_ALIAS`,
  `INKGRAM_KEY_PASSWORD`) before uploading it. Never publish an APK signed with
  the Android Debug key.
