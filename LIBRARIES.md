# Library routes (M1)

Compile classpath = `libs/*.jar`. Versions for downloaded jars are pinned
guesses contemporary with the 3.294 APK, **not proven identical** to the
versions dexed into 3.294; M2 must verify API/behavior parity per library
(or carry prebuilt dex interim). No library produced a missing-symbol
error in the M1 census, so the app-facing API surface resolves.

| Jar | Route | Version | sha256 (first 12) |
|---|---|---|---|
| bcprov-jdk18on.jar | vendored from 1.44 source `libs/` | BouncyCastle 1.84 (per 1.44 build script) | ba8219ac6b3b |
| bctls-jdk18on.jar | vendored from 1.44 | 1.84 | 92605c639027 |
| bcutil-jdk18on.jar | vendored from 1.44 | 1.84 | 79a68c5765bc |
| zxing-core.jar | vendored from 1.44 | as vendored | 8d8064c1636f |
| vosk-classes.jar | vendored from 1.44 | Vosk 0.3.45 classes | 4810d2871142 |
| jna-classes.jar | vendored from 1.44 | JNA 5.19.1 classes | 4be6bd933a47 |
| commons-compress-1.26.2.jar | Maven Central download | 1.26.2 | 9168a03141d8 |
| commons-lang3-3.17.0.jar | Maven Central download | 3.17.0 | 6ee731df5c8e |
| commons-io-2.18.0.jar | Maven Central download | 2.18.0 | f3ca0f8d63c4 |
| xz-1.10.jar | Maven Central download | XZ for Java 1.10 | 95c63c1a55b2 |
| shizuku-api-13.1.5.jar | classes.jar extracted from Maven AAR `dev.rikka.shizuku:api:13.1.5` | 13.1.5 | 4315fcd853f4 |
| shizuku-provider-13.1.5.jar | classes.jar extracted from Maven AAR `dev.rikka.shizuku:provider:13.1.5` | 13.1.5 | 35aee86b938c |
| webrtc-classes-125.6422.07.jar | classes.jar extracted from Maven AAR `io.github.webrtc-sdk:android:125.6422.07` | 125.6422.07 | b22004ca77ae |

Known mismatches to resolve in M2:
- 3.294 dex contains newer BouncyCastle than 1.84 (PQC/ML-DSA/SLH-DSA
  classes in classes2.dex). App code compiles against 1.84, but runtime
  behavior/crypto providers may differ; pin the APK's BC version or
  carry prebuilt dex until verified.
- WebRTC Java classes 125.6422.07 vs vendored native
  `libjingle_peerconnection_so.so` version unverified; mismatched pairs
  can crash at JNI registration. Verify before first parity install.
- Shizuku provider AAR manifest entries: 3.294 manifest already declares
  the Shizuku provider/permission verbatim, so only classes.jar is used.
- Native libs are prebuilt-only, vendored from the 3.294 apktool tree:
  67 `.so` total, asymmetric (63 arm64-v8a, 4 armeabi-v7a).

## M2 verification (2026-12-25, vs 3.294 dex class sets)

Dex defined classes: classes.dex 9,831 + classes2.dex 2,857 +
classes3.dex 696 = 13,384.

- **BouncyCastle**: dex `org/bouncycastle` 5,900 classes; vendored
  bcprov 4,732 + bctls 557 + bcutil 611 = 5,900, every jar class in
  dex, zero dex-only BC. The M1 "newer BC in dex" concern is
  disproved by class set — PQC classes ship in 1.84. Not byte-for-byte
  method proof.
- **ZXing** 291/291 exact. **Vosk** 5/5. **JNA** jar 125 in dex;
  dex 129 with 4 synthetic lambdas. **XZ** jar 129, 116 in dex
  (13 jar-only incl. multi-release), zero dex-only non-synthetic.
- **Commons Compress** jar 571 all in dex; dex 709, extras synthetic
  lambdas. **Commons Lang3** jar 395, 386 in dex; dex 658 with 17
  non-synthetic dex-only `DiffBuilder$2..$18` anonymous classes —
  app source does not reference DiffBuilder (grep), runtime risk low
  unless reflective/library-internal; version pin not proven identical.
  **Commons IO** jar 370, 346 in dex; dex 673, extras synthetic
  lambdas; pin not proven identical.
- **WebRTC**: jar 387 all in dex; dex 454, extras synthetic/-IA.
  JNI pairing: 219 native methods declared in jar, 217
  `Java_org_webrtc_*` symbols in `libjingle_peerconnection_so.so`;
  missing only `LibaomAv1Encoder.nativeCreate` and
  `nativeGetSupportedScalabilityModes`; zero .so symbols undeclared.
  Java/native generation matches; AV1 encode native not built — same
  limitation as 3.294 if same jar/.so pair. Fails only if AV1 encode
  attempted.
- **Shizuku**: 18 dex classes were missing from api/provider jars
  (16 `moe.shizuku.server.*` AIDL + `rikka.shizuku.ShizukuApiConstants`
  + `rikka.shizuku.shared.BuildConfig`). Added from Maven Central
  `dev.rikka.shizuku:aidl:13.1.5` and `shared:13.1.5` AAR classes.jar:
  `libs/shizuku-aidl-13.1.5.jar` sha256
  584945c98f21b0c4e3ccdb74b51528f89852174c30bb2a4786c43a8ca456e496,
  `libs/shizuku-shared-13.1.5.jar` sha256
  8557b8c715d374f8da18e148ca5b971d1c7435e91447e6d4f7664403c7328760.
- Native libs confirmed 67 `.so` (63 arm64-v8a + 4 armeabi-v7a).
