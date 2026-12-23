package com.example.data.repository

import android.os.Build
import com.example.core.SecurityUtils
import com.example.data.local.HakimDatabase
import com.example.data.local.LoginSessionEntity
import com.example.data.local.UserEntity
import kotlinx.coroutines.flow.Flow

class AuthLocalRepository(private val db: HakimDatabase) {
    private val userDao = db.userDao()

    val ownerFlow: Flow<UserEntity?> = userDao.observeOwner()
    val sessionsFlow: Flow<List<LoginSessionEntity>> = userDao.observeSessions()

    suspend fun getOwner(): UserEntity? = userDao.getOwnerOnce()

    suspend fun createOwnerAccount(
        ownerName: String,
        email: String,
        phone: String,
        password: String,
        pin: String,
        recoveryCode: String,
        biometricEnabled: Boolean,
    ): Result<UserEntity> {
        return try {
            val existing = userDao.getOwnerOnce()
            if (existing != null) {
                return Result.failure(IllegalStateException("Owner account already exists. Public registration is disabled."))
            }
            require(ownerName.isNotBlank()) { "Owner name required" }
            require(email.isNotBlank() || phone.isNotBlank()) { "Email or phone required" }
            require(password.length >= 6) { "Password must be at least 6 characters" }
            require(pin.length in 4..6 && pin.all { it.isDigit() }) { "PIN must be 4-6 digits" }
            require(recoveryCode.length >= 4) { "Recovery code must be at least 4 characters" }

            val passSalt = SecurityUtils.generateSalt()
            val pinSalt = SecurityUtils.generateSalt()
            val recSalt = SecurityUtils.generateSalt()
            val now = System.currentTimeMillis()
            val owner = UserEntity(
                id = "owner_primary",
                ownerName = ownerName.trim(),
                email = email.trim(),
                phone = phone.trim(),
                passwordHash = SecurityUtils.hashSecret(password, passSalt),
                passwordSalt = passSalt,
                pinHash = SecurityUtils.hashSecret(pin, pinSalt),
                pinSalt = pinSalt,
                recoveryCodeHash = SecurityUtils.hashSecret(recoveryCode.trim(), recSalt),
                recoveryCodeSalt = recSalt,
                biometricEnabled = biometricEnabled,
                firebaseUid = null,
                role = "OWNER",
                createdAt = now,
                lastLoginAt = now,
            )
            userDao.upsertOwner(owner)
            recordSession(owner.id, "SETUP")
            Result.success(owner)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loginWithCredentials(identifier: String, password: String): Result<UserEntity> {
        val owner = userDao.getOwnerOnce()
            ?: return Result.failure(IllegalStateException("No owner account configured."))
        val cleanId = identifier.trim()
        val idMatches = (owner.email.isNotBlank() && owner.email.equals(cleanId, ignoreCase = true)) ||
            (owner.phone.isNotBlank() && owner.phone == cleanId)
        if (!idMatches) {
            return Result.failure(IllegalArgumentException("Email or phone does not match owner record."))
        }
        if (!SecurityUtils.verifySecret(password, owner.passwordSalt, owner.passwordHash)) {
            return Result.failure(IllegalArgumentException("Incorrect password."))
        }
        val updated = owner.copy(lastLoginAt = System.currentTimeMillis())
        userDao.upsertOwner(updated)
        recordSession(owner.id, "PASSWORD")
        return Result.success(updated)
    }

    suspend fun unlockWithPin(pin: String): Result<UserEntity> {
        val owner = userDao.getOwnerOnce()
            ?: return Result.failure(IllegalStateException("No owner account configured."))
        if (!SecurityUtils.verifySecret(pin, owner.pinSalt, owner.pinHash)) {
            return Result.failure(IllegalArgumentException("Incorrect PIN."))
        }
        val updated = owner.copy(lastLoginAt = System.currentTimeMillis())
        userDao.upsertOwner(updated)
        recordSession(owner.id, "PIN")
        return Result.success(updated)
    }

    suspend fun recordBiometricUnlock(): Result<UserEntity> {
        val owner = userDao.getOwnerOnce()
            ?: return Result.failure(IllegalStateException("No owner account configured."))
        val updated = owner.copy(lastLoginAt = System.currentTimeMillis())
        userDao.upsertOwner(updated)
        recordSession(owner.id, "BIOMETRIC")
        return Result.success(updated)
    }

    suspend fun linkFirebaseUid(uid: String) {
        val owner = userDao.getOwnerOnce() ?: return
        userDao.upsertOwner(owner.copy(firebaseUid = uid, lastLoginAt = System.currentTimeMillis()))
        recordSession(owner.id, "GOOGLE_AUTH")
    }

    suspend fun signInOrRegisterWithGoogle(
        uid: String,
        displayName: String?,
        email: String?,
    ): Result<UserEntity> {
        return try {
            val existing = userDao.getOwnerOnce()
            val now = System.currentTimeMillis()
            if (existing != null) {
                val updated = existing.copy(
                    firebaseUid = uid,
                    ownerName = existing.ownerName.ifBlank { displayName?.takeIf { it.isNotBlank() } ?: "Shop User" },
                    email = existing.email.ifBlank { email.orEmpty() },
                    lastLoginAt = now,
                )
                userDao.upsertOwner(updated)
                recordSession(updated.id, "GOOGLE")
                Result.success(updated)
            } else {
                val passSalt = SecurityUtils.generateSalt()
                val pinSalt = SecurityUtils.generateSalt()
                val recSalt = SecurityUtils.generateSalt()
                val randomPass = SecurityUtils.newId("gp")
                val randomRec = SecurityUtils.newId("gr").take(8).uppercase()
                val newUser = UserEntity(
                    id = "owner_primary",
                    ownerName = displayName?.takeIf { it.isNotBlank() }
                        ?: email?.substringBefore("@").orEmpty().ifBlank { "Shop User" },
                    email = email.orEmpty(),
                    phone = "",
                    passwordHash = SecurityUtils.hashSecret(randomPass, passSalt),
                    passwordSalt = passSalt,
                    pinHash = SecurityUtils.hashSecret("1234", pinSalt),
                    pinSalt = pinSalt,
                    recoveryCodeHash = SecurityUtils.hashSecret(randomRec, recSalt),
                    recoveryCodeSalt = recSalt,
                    biometricEnabled = false,
                    firebaseUid = uid,
                    role = "OWNER",
                    createdAt = now,
                    lastLoginAt = now,
                )
                userDao.upsertOwner(newUser)
                recordSession(newUser.id, "GOOGLE_REGISTER")
                Result.success(newUser)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recoverAccountWithCode(
        identifier: String,
        recoveryCode: String,
        newPassword: String,
        newPin: String,
    ): Result<Unit> {
        val owner = userDao.getOwnerOnce()
            ?: return Result.failure(IllegalStateException("No owner account configured."))
        val cleanId = identifier.trim()
        val idMatches = (owner.email.isNotBlank() && owner.email.equals(cleanId, ignoreCase = true)) ||
            (owner.phone.isNotBlank() && owner.phone == cleanId)
        if (!idMatches) {
            return Result.failure(IllegalArgumentException("Email or phone does not match."))
        }
        if (!SecurityUtils.verifySecret(recoveryCode.trim(), owner.recoveryCodeSalt, owner.recoveryCodeHash)) {
            return Result.failure(IllegalArgumentException("Invalid recovery code."))
        }
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("New password must be at least 6 characters."))
        }
        if (newPin.length !in 4..6 || !newPin.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("PIN must be 4-6 digits."))
        }
        val passSalt = SecurityUtils.generateSalt()
        val pinSalt = SecurityUtils.generateSalt()
        userDao.upsertOwner(
            owner.copy(
                passwordHash = SecurityUtils.hashSecret(newPassword, passSalt),
                passwordSalt = passSalt,
                pinHash = SecurityUtils.hashSecret(newPin, pinSalt),
                pinSalt = pinSalt,
                lastLoginAt = System.currentTimeMillis(),
            )
        )
        recordSession(owner.id, "RECOVERY")
        return Result.success(Unit)
    }

    suspend fun changePassword(currentPassword: String, newPassword: String): Result<Unit> {
        val owner = userDao.getOwnerOnce()
            ?: return Result.failure(IllegalStateException("Owner not found."))
        if (!SecurityUtils.verifySecret(currentPassword, owner.passwordSalt, owner.passwordHash)) {
            return Result.failure(IllegalArgumentException("Current password is incorrect."))
        }
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("New password must be at least 6 characters."))
        }
        val passSalt = SecurityUtils.generateSalt()
        userDao.upsertOwner(
            owner.copy(
                passwordHash = SecurityUtils.hashSecret(newPassword, passSalt),
                passwordSalt = passSalt,
            )
        )
        return Result.success(Unit)
    }

    suspend fun changePin(currentPin: String, newPin: String): Result<Unit> {
        val owner = userDao.getOwnerOnce()
            ?: return Result.failure(IllegalStateException("Owner not found."))
        if (!SecurityUtils.verifySecret(currentPin, owner.pinSalt, owner.pinHash)) {
            return Result.failure(IllegalArgumentException("Current PIN is incorrect."))
        }
        if (newPin.length !in 4..6 || !newPin.all { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("New PIN must be 4-6 digits."))
        }
        val pinSalt = SecurityUtils.generateSalt()
        userDao.upsertOwner(
            owner.copy(
                pinHash = SecurityUtils.hashSecret(newPin, pinSalt),
                pinSalt = pinSalt,
            )
        )
        return Result.success(Unit)
    }

    suspend fun updateBiometricEnabled(enabled: Boolean) {
        val owner = userDao.getOwnerOnce() ?: return
        userDao.upsertOwner(owner.copy(biometricEnabled = enabled))
    }

    suspend fun updateOwnerContact(name: String, email: String, phone: String) {
        val owner = userDao.getOwnerOnce() ?: return
        userDao.upsertOwner(
            owner.copy(
                ownerName = name.trim().ifBlank { owner.ownerName },
                email = email.trim(),
                phone = phone.trim(),
            )
        )
    }

    suspend fun logoutSession() {
        userDao.deactivateAllSessions()
    }

    private suspend fun recordSession(userId: String, method: String) {
        userDao.deactivateAllSessions()
        userDao.insertSession(
            LoginSessionEntity(
                id = SecurityUtils.newId("sess"),
                userId = userId,
                loginMethod = method,
                deviceInfo = "${Build.MANUFACTURER} ${Build.MODEL}",
                timestamp = System.currentTimeMillis(),
                active = true,
            )
        )
    }
}
