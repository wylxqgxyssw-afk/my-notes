# Record2 personal update protocol (main branch)

Web releases: update root and record2-release assets together; increment the internal build marker, display version and service worker accordingly; generate Git blob SHA-1 for every release asset, and place the complete manifest at both root/version.json and record2-release/version.json. A normal web release does not rebuild the APK.

Native updates: record2-build/native-manifest.json identifies the exact files and hashes. Increment desktopRevision for changed desktop source, androidRevision for changed Android source, and regenerate their Git blob hashes. Desktop checks it independently and compiles on the user's PC, verifies WebView2, then replaces the executable only when closed. The stable EXE path and native-profile remain unchanged. Branding follows the web manifest.

Android: the initial CMD builds with the existing signing key and generates a per-user AES-256 key stored in the signing directory and embedded only in the personal APK. Do not commit the key, keystore, passwords, unencrypted APK, profile, or personal data. A Windows updater builds/signs native or branding changes and publishes only encrypted APK and identity/hash metadata at record2-native/. The app validates key ID, AES-GCM, SHA-256, package, version and original signer before showing Android's system-required confirmation. If Git push credentials are unavailable, the updater reports the exact failure. Website updates are independent of native APK updates.

Do not use public Releases for personal packages. No plaintext private APK publish. Never modify unrelated apps or databases. Run compile and update tests on main; device acceptance is separate.
