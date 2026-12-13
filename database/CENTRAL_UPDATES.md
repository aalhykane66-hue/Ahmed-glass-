# AHMED GLASS central update foundation

This branch establishes the remote configuration contract only. It is not yet wired into the Android client.

## Owner-controlled publishing
- The repository owner publishes the database JSON and app configuration.
- Customer installs must be read-only; no customer write endpoint or GitHub token is embedded in the APK.
- The app must validate the downloaded payload before replacing local data and retain the last known-good copy.
- Database and in-app appearance settings can be remotely refreshed after the Android client implements this contract.
- Native Android launcher icon changes require a new signed APK and reinstall/update flow.

## Protected source data
The authoritative customer dataset supplied on 2026-12-13 contains 502 models and 45 groups. It must be published unchanged as `database/ahmed_glass_models.json`. Do not use `database/global_compatibility.json` or the global database builder workflow as a substitute: those belong to a separate estimated-dimensions dataset and do not represent the customer's 502-model inventory.

## Status
This branch currently contains the configuration contract and this note. The customer JSON has not yet been added to this repository, and the Android app does not yet fetch this configuration. Do not distribute a build as centrally updating until client integration and multi-device tests pass.
