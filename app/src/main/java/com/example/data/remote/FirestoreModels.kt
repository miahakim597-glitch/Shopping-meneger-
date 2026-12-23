package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class CloudShopProfile(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val shopName: String = "HAKIM SHOP MANAGER",
    val ownerEmail: String = "",
    val ownerPhone: String = "",
    val language: String = "bn",
    val currency: String = "৳",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CloudBackupDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val fileName: String = "",
    val recordCount: Long = 0L,
    val checksum: String = "",
    val summary: Map<String, Any> = emptyMap(),
    val snapshot: Map<String, Any> = emptyMap(),
    val appVersion: String = "1.0",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
