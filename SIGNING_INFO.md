# DueBook Release Signing Info

> **Security rule:** Never commit `my-upload-key.jks`, `keystore.properties`, or any keystore password to Git. Both files are already listed in `.gitignore`.

## Permanent App Identity & Keystore Details

| Property | Value |
|---|---|
| **Application ID (Package Name)** | `com.duebook.app` |
| **Keystore File (local, gitignored)** | `my-upload-key.jks` (project root) |
| **Key Alias** | `upload` |
| **Signing Scheme** | V2 enabled (`minSdk = 24`), V1 disabled |
| **Certificate DN** | `CN=DueBook, OU=Mobile, O=DueBook, L=Dhaka, ST=Dhaka, C=BD` |
| **SHA-1 (Google Cloud OAuth)** | `6D:D4:DC:6A:0B:2E:83:67:5F:F3:D8:B0:DD:31:F6:11:66:91:84:34` |
| **SHA-1 (lowercase, no colons)** | `6dd4dc6a0b2e83675ff3d8b0dd31f61166918434` |
| **SHA-256** | `31:01:F7:FA:A1:B1:99:8D:51:C5:61:A2:B7:63:3A:0A:19:35:0C:40:75:2D:88:6C:84:32:95:20:9C:14:CA:C6` |
| **MD5** | `6F:E8:7A:82:5C:DE:E1:DF:C0:CC:49:EE:39:DB:AF:A5` |

> **Important:** The fingerprints above were verified from the existing locally signed `DueBook-release.apk`. Whenever you build a new release APK with `.\build-release.ps1`, the script prints the live SHA-1 and SHA-256 via `apksigner` so you can confirm they match.

## One-Time Local Setup (So Keys Never Change)

1. Keep `my-upload-key.jks` in the project root AND store a safe encrypted backup copy outside this repo (e.g., personal cloud vault / password manager).
2. Copy `keystore.properties.example` to `keystore.properties` (gitignored):
   ```properties
   storeFile=my-upload-key.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=upload
   keyPassword=YOUR_KEY_PASSWORD
   ```
3. Run `.\build-release.ps1` anytime to build and sign `DueBook-release.apk`.

## Why You Must Keep This Single Keystore Forever

- Android only allows in-place APK upgrades when the new APK is signed with the exact same key.
- Google Cloud OAuth Android client (`com.duebook.app`) verifies this exact SHA-1 fingerprint for Google Sign-In & Google Drive backup.
- As long as you build with `my-upload-key.jks`, **you never need to change the SHA-1 in Google Cloud again.**
