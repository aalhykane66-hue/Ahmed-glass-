# AHMED GLASS central update foundation

## Authoritative customer dataset
- Source: the exact JSON file supplied by the owner on 2026-12-13.
- Verified source counts: exactly 502 models and 45 groups.
- Stored losslessly as gzip at `database/ahmed_glass_models.json.gz`.
- The customer updater downloads this snapshot from the URL in `database/remote-config.json`.
- Do not use `database/global_compatibility.json` or its builder workflow. That is a separate estimated-dimensions dataset and is not the owner's inventory.

## Android client status
- The Android client now has a central snapshot updater in `RemoteDatabaseSyncManager`.
- Customer edition checks the remote config at app startup, downloads the gzip snapshot over HTTPS, validates the format/version, minimum record counts, unique group codes, unique phone identities, and every model's group reference, then replaces Room data in one transaction.
- If download, parsing, validation, or the database transaction fails, the previous local database remains in place.
- The customer edition hides the management and data tabs and does not include a GitHub write token or write endpoint.
- The admin edition retains the management/data screens and does not overwrite the owner's local database with the customer snapshot.
- Both signed release variants were built successfully by GitHub Actions on 2026-12-13.

## Publishing and remaining limitations
- The owner must publish an updated JSON snapshot to this branch for customers to receive it on their next app startup. Editing records inside the admin APK does not automatically publish them to GitHub yet.
- Remote appearance settings are defined in `remote-config.json`, but the Android client does not yet apply those values dynamically. The existing local palette currently matches the configured light-blue/white palette.
- Native Android launcher icon changes require a new signed APK.
- The app has compiled successfully, but live multi-device runtime testing is still required before broad distribution.
- The customer APK uses a separate Android application ID suffix so the owner/admin installation can coexist with the customer edition.
