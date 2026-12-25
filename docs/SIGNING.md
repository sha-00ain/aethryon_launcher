# Release signing

No key is stored in the repository.

**Create a key (once, on your machine):** `scripts/make-keystore.sh` creates `release.jks` and a git-ignored `keystore.properties`, and prints the GitHub secrets to add. Back the keystore up: losing it means you cannot update an installed release.

**Local release build:** with `keystore.properties` present, `gradle assembleRelease bundleRelease` produces signed `app-release.apk` and `app-release.aab`.

**GitHub Actions:** add secrets `AETHRYON_KEYSTORE_B64`, `AETHRYON_KEYSTORE_PASSWORD`, `AETHRYON_KEY_ALIAS`, `AETHRYON_KEY_PASSWORD`, then push a tag such as `v1.0.0`. `release.yml` signs with that key.

**No key configured:** the release workflow passes `-Paethryon.debugSignedRelease=true`, which signs the optimized build with the *debug* key so it can be installed for testing. Such files are not distributable; the job summary says so. A plain local `gradle assembleRelease` without a key is unsigned.
