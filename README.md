# RewardPe – Survey & Earn Rewards Android App

**RewardPe** is a Kotlin + Jetpack Compose Material 3 Android application backed by Firebase Authentication (Google Sign-In via Jetpack Credential Manager) and Cloud Firestore.

> **Demo Mode Notice:** External survey provider API keys (BitLabs, CPX Research, TheoremReach) and live UPI/gift-card payment gateways are not pre-configured. Surveys and payout requests run in a clearly labeled **Demo Mode** where submissions are stored in Cloud Firestore (`pending`) and require explicit Admin verification before coins or payout statuses are marked `completed`.

---

## Features Implemented

- **Splash & Onboarding**: Animated purple-and-white (`#7028D9`, `#A855F7`, `#FFC247`) splash screen, floating golden coins, and 3-slide onboarding flow.
- **Authentication & Profile Setup**: Google Sign-In via Jetpack Credential Manager (`GetSignInWithGoogleOption`), startup auto sign-in (`GetGoogleIdOption`), profile completion (name, mobile number, optional friend referral code), and `NonCancellable` sign-out.
- **Home Dashboard**: RewardPe branding, daily streak & XP pills, unread notification badge, hero wallet card with INR conversion & progress toward ₹50 minimum payout, Survey Partner cards (BitLabs, CPX Research, TheoremReach, Offerwall), filter chips, and pull-to-refresh.
- **Survey Hub & Verification**: Searchable/filterable survey catalog, interactive survey modal (and external provider URL launcher when configured), duplicate prevention (`${uid}_${surveyId}`), and submission history (`pending`, `completed`, `rejected`).
- **Daily Rewards & Referrals**: 7-day Daily Check-In streak tracker, animated Canvas Lucky Spin Wheel, interactive Scratch Card, unique referral code (`RP...`), WhatsApp share intent, and referral history.
- **Wallet & Withdrawals**: Available/Pending/Total Earned/Redeemed balances, full transaction ledger, and 6 withdrawal methods (UPI, Google Play, Amazon, Flipkart, PhonePe, Gift Card) with atomic Firestore balance deduction.
- **Admin Control Panel**: Role-gated dashboard (`admin_users` / verified admin email) for KPIs, seeding demo surveys, suspending/restoring users, survey CRUD, verifying pending survey completions & referrals, updating withdrawal status + transaction references, configuring coin rates/minimums, and sending broadcast announcements.
- **Adaptive & Dark Theme**: Light/Dark theme persistence via DataStore Preferences, connectivity banner, shimmer loading skeletons, and `NavigationBar` / `NavigationRail` responsive layout.

---

## 1. How to Run the Project

1. Open the project in Android Studio (AGP 9.1+, Kotlin 2.4+, Compile SDK 36, Min SDK 24).
2. Ensure `app/google-services.json` and `app/src/main/res/values/firebase_applet_config.xml` are present (automatically provisioned in AI Studio).
3. Build from CLI:
   ```bash
   gradle :app:compileDebugKotlin
   gradle :app:assembleDebug
   ```

---

## 2. Firebase Setup

- **Database**: Cloud Firestore (Enterprise edition) configured via `R.string.firestore_database_id` in `app/src/main/res/values/firebase_applet_config.xml`.
- **Collections**: `users`, `wallets`, `transactions`, `surveys`, `survey_completions`, `withdrawals`, `referrals`, `referral_codes`, `notifications`, `app_settings`, `admin_users`.
- **Security Rules**: Enforced in `firestore.rules` with zero-trust ownership checks, atomic `getAfter` withdrawal checks, and verified in `firestore.test.js` against the Firestore Emulator (`127.0.0.1:8085`).
- **Optional Auth Providers & FCM**: Google Sign-In is active out-of-the-box. To enable Email/Password, Phone OTP, Firebase Storage, or push notifications via Firebase Cloud Messaging (FCM), activate those providers/products in the Firebase Console.

---

## 3. Survey Provider Integration

- Reference S2S verification webhook code is provided in `functions/index.js`.
- Set `SURVEY_CALLBACK_SECRET` in Firebase Functions environment variables and point BitLabs / CPX Research / TheoremReach server-to-server callbacks to `surveyCallback`.
- Add live survey URLs in the **Admin Dashboard -> Surveys -> Add New Survey** form.

---

## 4. Admin Account Setup

- Admin access is enforced server-side in `firestore.rules` via `isAdmin()`, which checks `admin_users/{uid}` or the verified bootstrap admin email.
- To grant admin access to additional accounts, create a document in `admin_users/{uid}` with:
  ```json
  {
    "userId": "<uid>",
    "email": "admin@example.com",
    "role": "super_admin",
    "active": true
  }
  ```
- Open **Profile -> Admin Control Panel** and tap **Seed Demo Surveys & Global Settings** on first launch to populate cloud surveys and `app_settings/global`.

---

## 5. Payment Integration

- Withdrawal requests create a `pending` record in `withdrawals` and atomically deduct `availableCoins`.
- For production payouts, connect RazorpayX Payouts / Cashfree Payouts inside a Cloud Function triggered by `withdrawals/{id}` creation, and mark `status: "completed"` only after receiving verified payment confirmation.

---

## 6. Android APK Build Process

- Debug APK: `gradle :app:assembleDebug` -> `app/build/outputs/apk/debug/app-debug.apk`
- Release APK/AAB: Configure signing environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and run `gradle :app:bundleRelease` or `gradle :app:assembleRelease`.
