# AHMED GLASS: publishing shared data

## How the editions work
- Customer APK: read-only search and groups. It downloads the shared JSON database when opened and keeps a local Room copy for fast search.
- Admin APK: includes the management and data tools. On its first launch it downloads the shared database once. Later launches do not overwrite the admin's local edits.
- Only a GitHub repository maintainer can publish a new shared database. Customer phones cannot write to the repository.

## Publish an update from the admin phone
1. Open the AHMED GLASS Admin app and edit the models/groups.
2. Open **البيانات** and choose **تصدير JSON**.
3. Save the exported JSON file on the phone.
4. Open the repository in the browser: https://github.com/aalhykane66-hue/Ahmed-glass-
5. Open `database/global_compatibility.json`, choose the file replacement/upload flow, and upload the exported JSON using the same path and filename.
6. Commit the change to the `main` branch.
7. Customers receive the new database the next time they open the customer app while online.

Do not edit or replace the source file until you have exported and kept a backup copy. Do not put passwords or GitHub access tokens inside either APK.

## Important data-quality note
The starter database contains 13,437 model records grouped by matching external body dimensions. Its own source note says this is a candidate comparison only, not proof that two screen protectors fit. These entries are deliberately imported as unverified. Confirm real protector fit, curvature, camera/sensor cutouts, and actual sticker compatibility before marking any record verified.

## Build outputs
The GitHub Actions workflow publishes the customer APK as a GitHub Release and stores the admin APK as a separate workflow artifact. Share only the customer APK with customers. The admin APK does not contain a GitHub write token: installing it does not grant permission to publish shared data. Only an account with write access to this repository can replace the shared JSON file.
