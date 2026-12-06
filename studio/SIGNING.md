# Signing

There are **two** signing identities in this project. They are different keys, they cannot
stand in for each other, and an APK signed with one can never install over an APK signed
with the other. Read this before building anything that a person will install.

## Identity A — CI key (main app)

- Certificate: `CN=apk3rade, O=apk3rade, C=EG`
- SHA-256: `1a258d59efc90c3abeb6cbaee10b5bed4cb6730561b97650907f683102768576`
- Held in: GitHub Actions secrets `KEYSTORE_BASE64` and `KEYSTORE_PASSWORD` of the
  `apk3rade/apk3rade-app` repository. Not on this machine, and not recoverable from here.
- Used by: `.github/workflows/release.yml`, which runs on `v*` tags, restores the keystore,
  runs the tests, runs `assembleRelease` for `:app` and publishes the APK as a release asset.
- Signs package: **`online.mangoad.apk3rade`** (the user app, «إيبك عربي»).
- Published builds: v2.0.0, v2.0.1, v3.0.0 (v3.0.0 asset sha256
  `430ccff7fb5407f0e25ec7e8a89885316acd7a085d1a9581aa5aaef3f37b38ba`, CI-built).

## Identity B — local key (studio app)

- Certificate: `CN=Apk3rade, O=Apk3rade, C=EG`
- SHA-256: `9137ace70a9a2338411ca06cfb01b5af64c72d7f678997a71c591af0b277b229`
- Keystore: `~/ab/keys/ebekarabi.jks`, alias `ebekarabi`, valid until 2054-04-20.
- Password: `~/ab/keys/ks.pass` (mode 600), next to the keystore. Never paste it into a
  message, a build log or a repo file.
- Second copy of the key file (no password): `/downloads/keystore-backup/ebekarabi.jks`,
  same sha256 `d79438653c1cfb79895beb6d6c3625598a24554efe31ff0714f40b17dddb0ffc`.
  Same machine, so it survives a restart or a deleted directory, not the loss of the machine.
- Signs package: **`online.mangoad.apk3rade.dev`** («إيبك عربي ستوديو»).
- Published builds: studio 0.1.0 and 0.2.1. The studio-v0.2.1 release asset sha256 is
  `0163f7a7fbb11a86de0c700545a21dda02cf03c6ef3c2b67be09cde7326aadac`, signed with this key.
- This is now a **store key with users behind it**. It is the only key that can ever update
  the studio package.

## The rule, closed

Studio is signed by the local key and can never be CI-signed without every user reinstalling.
ebek-arabi is signed by the CI key and the same is true in reverse. **Neither key may ever be
used for the other package.** ebek-arabi stays on 3.0.0 (CI-signed, 8 lifetime downloads);
the studio app stays on the local key, which is now a key with a published app behind it.

## What breaks, and how

- Losing Identity B ends updates for `online.mangoad.apk3rade.dev` permanently. Every
  installed copy would have to be uninstalled and reinstalled, losing its data and sessions.
- Losing Identity A ends updates for `online.mangoad.apk3rade`. It lives only in GitHub
  secrets; nothing on this machine can replace it.
- A build signed with the wrong identity fails at install time with a signature mismatch.
  It does not silently downgrade; the user just cannot update.
- Do not generate a keystore to get a release build moving. A missing keystore is a stop
  and report, not a step to improvise around. That mistake happened once already
  (`~/ab/app/dev/none.jks`, generated 23:26, cert `a3d5c9f4...`, since deleted).

## Local files that are NOT the published build

`/downloads/ebek-arabi-3.0.0.apk` (sha256 `321161eb044beb4cf5fb67b39103850e5f5bd07c9a4922fa91c92b3d410232a7`)
was built and signed here with Identity B. The live 3.0.0 is the CI build
`430ccff7...`. Same source, different signer; treat the local file as a test artifact only.

## Building locally (test builds only, unless the package is the studio app)

    export JAVA_HOME=$HOME/ab/jdk-17.0.21.1+2
    export PATH=$JAVA_HOME/bin:$HOME/ab/gradle-8.7/bin:$PATH
    export ANDROID_HOME=$HOME/ab/sdk
    export KS_FILE=$HOME/ab/keys/ebekarabi.jks
    export KS_PASS=$(cat $HOME/ab/keys/ks.pass)
    gradle --no-daemon :dev:assembleRelease     # studio, Identity B
    gradle --no-daemon :app:assembleRelease     # user app, Identity B: cannot install over a live CI build

## Verify after every release build

    $ANDROID_HOME/build-tools/35.0.0/apksigner verify --print-certs <apk>

`9137ace7...b229` for the studio app, `1a258d59...8576` for a CI-built user app.
Anything else is not publishable for that package.
