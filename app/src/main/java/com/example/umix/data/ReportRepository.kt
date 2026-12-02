package com.example.umix.data

import java.util.UUID

interface ReportRepository {
    suspend fun createReport(
        type: String, // "post", "comment", "topic", "user"
        targetId: String,
        targetTitle: String,
        reason: String,
        currentUser: UserProfile
    ): Result<Unit>
}

object Reports {
    val repository: ReportRepository = DefaultReportRepository
}

object DefaultReportRepository : ReportRepository {
    private val db get() = FirebaseRuntime.firestore

    override suspend fun createReport(
        type: String,
        targetId: String,
        targetTitle: String,
        reason: String,
        currentUser: UserProfile
    ): Result<Unit> {
        val cleanReason = reason.trim()
        if (cleanReason.isBlank()) {
            return Result.failure(AccountException("O motivo da denúncia é obrigatório"))
        }

        val reportId = "rep_" + UUID.randomUUID().toString()
        val reportMap = mapOf(
            "type" to type,
            "targetId" to targetId,
            "targetTitle" to targetTitle,
            "reason" to cleanReason,
            "reportedByUid" to currentUser.uid,
            "reportedByName" to currentUser.name,
            "createdAt" to System.currentTimeMillis(),
            "status" to "pending"
        )

        return if (FirebaseRuntime.isConfigured) {
            runCatching {
                db.collection("reports").document(reportId).set(reportMap).awaitResult()
            }
        } else {
            Result.success(Unit)
        }
    }
}
