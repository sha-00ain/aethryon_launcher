# Release signing

No key is stored in the repository. Create a keystore once and keep it private:
```
keytool -genkeypair -v -keystore release.jks -alias aethryon -keyalg RSA -keysize 4096 -validity 10000
```
**Locally:** create `keystore.properties` (git-ignored) next to `settings.gradle.kts`:
```
storeFile=/absolute/path/release.jks
storePassword=...
keyAlias=aethryon
keyPassword=...
```
**GitHub Actions:** add secrets `AETHRYON_KEYSTORE_B64` (`base64 -w0 release.jks`), `AETHRYON_KEYSTORE_PASSWORD`, `AETHRYON_KEY_ALIAS`, `AETHRYON_KEY_PASSWORD`, then push a tag such as `v1.0.0`.

Without these values the release build still succeeds but is **unsigned** and cannot be installed. Back up your keystore: losing it means you cannot update an installed release.
