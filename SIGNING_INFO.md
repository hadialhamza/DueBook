# DueBook Release Signing Info

> **Security rule:** Never commit `my-upload-key.jks`, `keystore.properties`, or any keystore password to Git. Both files are already listed in `.gitignore`.

## Permanent App Identity & Keystore Details

| Property | Value |
|---|---|
| **Application ID (Package Name)** | `com.duebook.app` |
| **Keystore File (local, gitignored)** | `my-upload-key.jks` (project root, PKCS12) |
| **Key Alias** | `upload` |
| **Key Algorithm / Validity** | RSA 2048-bit, 10,000 days (Dec 2026 – May 2054) |
| **Signing Scheme** | V2 enabled (`minSdk = 24`), V1 disabled |
| **Certificate DN** | `CN=DueBook, OU=Mobile, O=DueBook, L=Dhaka, ST=Dhaka, C=BD` |
| **SHA-1 (Google Cloud OAuth)** | `AE:38:7E:FB:4C:22:31:AD:A9:85:20:AE:6C:2B:A7:08:8F:5B:08:5F` |
| **SHA-1 (lowercase, no colons)** | `ae387efb4c2231ada98520ae6c2ba7088f5b085f` |
| **SHA-256** | `92:A3:EE:0F:3D:65:13:70:90:C2:D1:02:3F:1F:09:02:1E:46:48:83:32:11:1A:70:C2:BC:4D:5A:6C:51:42:1C` |

> **Important:** In PKCS12 keystores, `storePassword` and `keyPassword` must match. Use the SHA-1 above when creating your Android OAuth Client ID (`com.duebook.app`) in Google Cloud Console.

## One-Time Local Setup (So Keys Never Change)

1. Keep `my-upload-key.jks` in the project root AND store a safe backup copy outside this repo (e.g., personal cloud vault / password manager).
2. Keep `keystore.properties` (gitignored) in the project root matching `keystore.properties.example`:
   ```properties
   storeFile=my-upload-key.jks
   storePassword=YOUR_PASSWORD
   keyAlias=upload
   keyPassword=YOUR_PASSWORD
   ```
3. Run `.\build-release.ps1` anytime to build and sign `DueBook-release.apk`.

## Why You Must Keep This Single Keystore Forever

- Android only allows in-place APK upgrades when the new APK is signed with the exact same key.
- Google Cloud OAuth Android client (`com.duebook.app`) verifies this exact SHA-1 fingerprint for Google Sign-In & Google Drive backup.
- As long as you build with `my-upload-key.jks`, **you never need to change the SHA-1 in Google Cloud again.**
