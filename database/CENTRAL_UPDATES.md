# AHMED GLASS central update foundation

This branch contains the central dataset and remote configuration foundation. The Android client is not yet wired to download or apply remote updates.

## Authoritative customer dataset
- Source: the JSON file supplied by the owner on 2026-12-13.
- Verified source counts before upload: exactly 502 models and 45 groups.
- Stored as lossless gzip at `database/ahmed_glass_models.json.gz` to keep the Git payload small.
- Decompressing the gzip reproduces the supplied JSON bytes exactly; no model/group records were edited.
- Runtime URL: `https://raw.githubusercontent.com/aalhykane66-hue/Ahmed-glass-/central-updates-foundation/database/ahmed_glass_models.json.gz`.

Do not use `database/global_compatibility.json` or its builder workflow. That is a separate estimated-dimensions dataset and is not the owner's inventory.

## Publishing and security
- Only the repository owner should publish changes to the central JSON/configuration.
- Customer APKs must be read-only and must never contain a GitHub token.
- The Android client must decompress, parse, and validate the complete dataset before an atomic Room replacement.
- On network, parsing, or validation failure, the existing local database must remain untouched.
- The app must preserve a last-known-good local copy and never accept an empty/partial dataset.
- Database and in-app appearance settings can refresh remotely after client integration.
- Native Android launcher icon changes require a newly signed APK.

## Current status
The exact source dataset has now been uploaded to this branch in lossless compressed form, and the config points to it. The Android client still does not fetch/apply it. Admin-only write protection, appearance refresh, automated build, and multi-device tests remain outstanding. Do not distribute this branch as a finished central-update release.
