# Enable Email/Password & Mobile OTP Sign-Up (Without Google)

In the AI Studio Android build environment, automated Firebase provisioning only enables **Google Sign-In**. To allow players to create accounts **without Google**, follow these steps after exporting this project (via **ZIP** or **GitHub**) to Android Studio.

---

## 1. Enable Providers in Firebase Console

Open your project's authentication providers page:

`https://console.firebase.google.com/project/gen-lang-client-0830451544/authentication/providers`

1. **Email/Password**
   - Click **Add new provider → Email/Password**.
   - Toggle **Enable** on and click **Save**.
2. **Phone (Mobile Number OTP)**
   - Click **Add new provider → Phone**.
   - Toggle **Enable** on and click **Save**.
   - For development testing without SMS charges, expand **Phone numbers for testing** and add a test number like `+91 9876543210` with OTP `123456`.
   - For production SMS delivery in India, ensure Blaze billing and Play Integrity / SHA-256 certificates are configured in **Project Settings**.

---

## 2. Email/Password Sign-Up, Login & Password Reset (Kotlin)

After exporting to Android Studio, add these helper functions to `app/src/main/java/com/example/data/AuthHelper.kt` and call them from `AuthScreen.kt`:

```kotlin
suspend fun signUpWithEmail(
    email: String,
    password: String,
    displayName: String
): Result<Unit> = runCatching {
    val authResult = Firebase.auth
        .createUserWithEmailAndPassword(email.trim(), password)
        .await()
    authResult.user?.sendEmailVerification()?.await()
    val profileUpdate = com.google.firebase.auth.userProfileChangeRequest {
        this.displayName = displayName.trim()
    }
    authResult.user?.updateProfile(profileUpdate)?.await()
}

suspend fun signInWithEmail(
    email: String,
    password: String
): Result<Unit> = runCatching {
    Firebase.auth.signInWithEmailAndPassword(email.trim(), password).await()
}

suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
    Firebase.auth.sendPasswordResetEmail(email.trim()).await()
}
```

---

## 3. Mobile Number (+91) OTP Login (Kotlin)

```kotlin
fun sendPhoneOtp(
    activity: Activity,
    phoneNumberWithCountryCode: String, // e.g. "+919876543210"
    callbacks: PhoneAuthProvider.OnVerificationStateChangedCallbacks
) {
    val options = PhoneAuthOptions.newBuilder(Firebase.auth)
        .setPhoneNumber(phoneNumberWithCountryCode)
        .setTimeout(60L, TimeUnit.SECONDS)
        .setActivity(activity)
        .setCallbacks(callbacks)
        .build()
    PhoneAuthProvider.verifyPhoneNumber(options)
}

suspend fun verifyPhoneOtp(
    verificationId: String,
    otpCode: String
): Result<Unit> = runCatching {
    val credential = PhoneAuthProvider.getCredential(verificationId, otpCode.trim())
    Firebase.auth.signInWithCredential(credential).await()
}
```

---

## 4. Compatibility With Existing Firestore Rules

Your existing `firestore.rules` already works with **Email/Password** and **Phone** accounts because all player, team, tournament, chat, and wallet rules check `request.auth.uid`.

- **Admin access for non-Google accounts:** Email/Password admins must verify their email (`email_verified == true`), or you can add any user's Firebase UID as an empty document at `/admins/{uid}` in the Firestore console (`ai-studio-android-psychoes-21f7cfa7-6b75-477d-9952-9fe0ca6bcf76`).
- **Pending signup data:** The `PendingSignupData` flow in `AuthScreen.kt` and `PsychoViewModel.kt` works identically — simply call `onAuthSuccess(signupData)` once `signUpWithEmail` or `verifyPhoneOtp` succeeds.
