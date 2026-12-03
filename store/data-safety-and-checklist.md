# Data Safety Form Answers & Multi-Store Release Checklist

## Google Play Data Safety Summary
- **Does your app collect or share any of the required user data types?**
  - **Yes (ephemeral/functional only if user requests weather or coarse GPS), Zero sharing with third parties, Zero ads/analytics:**
    - **Location (Approximate Location):** Requested *only* when user taps "My Location" (`ACCESS_COARSE_LOCATION`) to resolve the nearest Iranian city; used solely on-device for prayer times and HTTPS weather queries. *Ephemeral, optional, not linked to identity, not shared.*
    - **User-generated notes & personal events:** Stored strictly on-device in private SQLite (`mahnegar.db`) with `android:allowBackup="false"`. Never uploaded to any server.
- **Is all user data encrypted in transit?** Yes (`network_security_config.xml` enforces `cleartextTrafficPermitted="false"`, HTTPS only).
- **Do you provide a way for users to request that their data be deleted?** Users can delete individual notes/events in-app or clear app storage; no server-side accounts or data exist.

## Multi-Store Distribution Checklist (Google Play • Cafe Bazaar • Myket)
1. **Single Application ID:** `com.aistudio.banoocalendar.rlvkpw` (shared across Google Play, Cafe Bazaar, and Myket; billing abstracted via `com.example.billing.StoreBillingFactory`).
2. **Release Signing:** Provide `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` via CI/environment variables (never commit `.jks` or secrets).
3. **Build Commands:**
   - Google Play AAB: `gradle :app:bundleRelease`
   - Cafe Bazaar / Myket APK: `gradle :app:assembleRelease`
4. **Permissions Verification:** Only `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_COARSE_LOCATION` (optional runtime), and `POST_NOTIFICATIONS` (optional runtime). No broad storage permissions; no exact-alarm abusive permissions; no background polling wakeups.
5. **Offline in Iran Check:** Verified with bundled fonts, bundled occasions JSON, bundled city database, HTTPS weather timeout + `wttr.in` fallback + 3h cache, and zero Google Play Services hard requirement at runtime.
6. **Pre-Upload Assets:**
   - High-res icon: `store/icon-512.png` (`512x512`)
   - Feature graphic: `store/feature-graphic.png` (`1024x500`)
   - Privacy policy HTML: `store/privacy-policy.html`
