# Control Launcher — 3.x reconstructed source (hybrid tree)

Baseline: smali-line 3.321 / versionCode 526. Signed source parity
candidate: **3.322 / versionCode 527**, same package and 3.152 signer,
installs over 3.321. Not device-confirmed until Tim tests it.

This tree is the hybrid reconstruction: exact patch Java where it
exists, jadx-decompiled Java elsewhere, synced with every smali build
through 3.321. See `provenance.json` and `LIBRARIES.md`.

Layout maps onto the `doeyeknow/ControlLauncher` repo root structure
(same as the 1.44 tree on `main`: `AndroidManifest.xml`, `src/`, `res/`,
`assets/`, `libs/`, `native-libs/`, `build-apk.sh`, `env.sh`), plus
`inject-src/`, `LIBRARIES.md`, `provenance.json`.

**Branch decision (Tim, 2026-12-24):** this tree lives on the
`source-3x` branch in the existing `doeyeknow/ControlLauncher` repo —
not a new repo. `main` stays at 1.44 until parity is device-confirmed
and Tim decides to merge.

Build (unsigned; release signing is a separate step, no keystore in
this tree):

    ./build-apk.sh census   # aapt2 + javac error census
    ./build-apk.sh          # full unsigned APK

Do NOT rerun `assemble_m1.py` / `fix_m1.py` from the migration
directory — they would overwrite the reconciled tree.

Binary note: `libs/*.jar`, `native-libs/**/*.so`, and
`assets/control-inject.dex` are prebuilt binaries. The GitHub snapshot
push that created this branch carries UTF-8 text only, so binaries
inherited from `main` (1.44-era jars and vosk/jnidispatch natives) are
present, but the additional 3.x jars/natives must be restored from the
local tree or re-fetched per `LIBRARIES.md` before a from-branch build
matches the 3.322 parity APK.
