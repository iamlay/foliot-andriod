package com.iamlay.folio.core.storage

import java.util.UUID

data class PendingSharedImport(
    val id: String = UUID.randomUUID().toString(),
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val text: String? = null,
    val imageBytes: ByteArray? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PendingSharedImport) return false
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()
}
