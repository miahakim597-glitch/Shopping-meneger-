package com.example.utils

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class BiometricStatus {
    READY,
    NONE_ENROLLED,
    HW_UNAVAILABLE,
    NO_HARDWARE,
}

object BiometricHelper {

    private const val ALLOWED_AUTH =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.BIOMETRIC_WEAK

    tailrec fun Context?.findFragmentActivity(): FragmentActivity? = when (this) {
        is FragmentActivity -> this
        is ContextWrapper -> baseContext.findFragmentActivity()
        else -> null
    }

    fun getStatus(context: Context): BiometricStatus {
        val manager = BiometricManager.from(context)
        return when (manager.canAuthenticate(ALLOWED_AUTH)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.READY
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NONE_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE,
            BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED -> BiometricStatus.HW_UNAVAILABLE
            else -> BiometricStatus.NO_HARDWARE
        }
    }

    fun isBiometricAvailable(context: Context): Boolean = getStatus(context) == BiometricStatus.READY

    fun statusMessage(context: Context, langCode: String): String {
        val isBn = langCode == "bn"
        return when (getStatus(context)) {
            BiometricStatus.READY -> if (isBn) {
                "ফিঙ্গারপ্রিন্ট / বায়োমেট্রিক লক প্রস্তুত"
            } else {
                "Fingerprint / biometric lock is ready"
            }
            BiometricStatus.NONE_ENROLLED -> if (isBn) {
                "ফোনে এখনো ফিঙ্গারপ্রিন্ট সেটআপ করা নেই। ফোনের Settings থেকে যোগ করুন।"
            } else {
                "No fingerprint enrolled on this phone yet. Add one in Settings."
            }
            BiometricStatus.HW_UNAVAILABLE -> if (isBn) {
                "ফিঙ্গারপ্রিন্ট সেন্সর বর্তমানে ব্যস্ত বা বন্ধ আছে।"
            } else {
                "Biometric sensor is currently unavailable."
            }
            BiometricStatus.NO_HARDWARE -> if (isBn) {
                "এই ডিভাইসে ফিঙ্গারপ্রিন্ট সেন্সর নেই।"
            } else {
                "This device does not have biometric hardware."
            }
        }
    }

    fun openBiometricEnrollSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                putExtra(Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED, ALLOWED_AUTH)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching { context.startActivity(intent) }
            .onFailure {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
    }

    fun authenticate(
        context: Context,
        title: String,
        subtitle: String,
        negativeButtonText: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
    ) {
        val activity = context.findFragmentActivity()
        if (activity == null) {
            onError("Biometric prompt requires an active screen")
            return
        }
        when (getStatus(context)) {
            BiometricStatus.NONE_ENROLLED -> {
                onError(statusMessage(context, "bn"))
                return
            }
            BiometricStatus.HW_UNAVAILABLE,
            BiometricStatus.NO_HARDWARE -> {
                onError(statusMessage(context, "bn"))
                return
            }
            BiometricStatus.READY -> Unit
        }
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_CANCELED
                    ) {
                        onError(errString.toString())
                    }
                }
            }
        )
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(ALLOWED_AUTH)
            .setNegativeButtonText(negativeButtonText)
            .setConfirmationRequired(false)
            .build()
        prompt.authenticate(promptInfo)
    }
}
