package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.BallEvent
import com.example.data.model.DismissalType
import com.example.data.model.ExtraType
import com.example.data.model.InningsSetup
import com.example.data.model.MatchPhase
import com.example.data.model.MatchScorecardRecord
import com.example.data.model.TossDecision
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class ScorerEmailEntry(
    val email: String,
    val label: String,
    val addedBy: String,
    val addedAtMs: Long
)

class LiveMatchRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing live matches.")
    }

    suspend fun isAdminAllowlisted(uid: String): Boolean {
        if (uid.isBlank() || !VALID_ID_REGEX.matches(uid)) return false
        val docPath = "admins/$uid"
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            false
        }
    }

    fun observeIsScorerEmailAllowlisted(email: String): Flow<Boolean> = flow {
        val normEmail = normalizeEmail(email)
        if (!isValidEmailFormat(normEmail)) {
            emit(false)
            return@flow
        }
        val uid = requireUserId()
        val docPath = "$COLLECTION_SCORER_EMAILS/$normEmail"
        emitAll(
            db.collection(COLLECTION_SCORER_EMAILS)
                .document(normEmail)
                .snapshots()
                .map { it.exists() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docPath)
                    }
                    emit(false)
                }
        )
    }

    fun observeScorerEmails(): Flow<List<ScorerEmailEntry>> = flow {
        val uid = requireUserId()
        val path = COLLECTION_SCORER_EMAILS
        emitAll(
            db.collection(COLLECTION_SCORER_EMAILS)
                .snapshots()
                .map { querySnapshot ->
                    querySnapshot.documents.mapNotNull { doc ->
                        if (!doc.exists()) return@mapNotNull null
                        val data = doc.data ?: return@mapNotNull null
                        val ts = doc.getTimestamp("addedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ScorerEmailEntry(
                            email = (data["email"] as? String)?.lowercase() ?: doc.id.lowercase(),
                            label = data["label"] as? String ?: "",
                            addedBy = data["addedBy"] as? String ?: "",
                            addedAtMs = ts?.toDate()?.time ?: 0L
                        )
                    }.sortedWith(compareByDescending<ScorerEmailEntry> { it.addedAtMs }.thenBy { it.email })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addScorerEmail(email: String, label: String): Result<Unit> {
        val normEmail = normalizeEmail(email)
        val docPath = "$COLLECTION_SCORER_EMAILS/$normEmail"
        return try {
            val uid = requireUserId()
            require(isValidEmailFormat(normEmail)) { "Valid Gmail / email address daalein." }
            val payload = mapOf(
                "email" to normEmail,
                "label" to label.trim().take(60),
                "addedBy" to uid,
                "addedAt" to FieldValue.serverTimestamp()
            )
            db.collection(COLLECTION_SCORER_EMAILS).document(normEmail).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeScorerEmail(email: String): Result<Unit> {
        val normEmail = normalizeEmail(email)
        val docPath = "$COLLECTION_SCORER_EMAILS/$normEmail"
        return try {
            requireUserId()
            require(isValidEmailFormat(normEmail)) { "Invalid email address." }
            db.collection(COLLECTION_SCORER_EMAILS).document(normEmail).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeLiveMatches(): Flow<Map<String, MatchScorecardRecord>> = flow {
        val uid = requireUserId()
        val path = COLLECTION_LIVE_MATCHES
        emitAll(
            db.collection(COLLECTION_LIVE_MATCHES)
                .whereEqualTo("tournamentId", TOURNAMENT_ID)
                .snapshots()
                .map { querySnapshot ->
                    querySnapshot.documents.mapNotNull { doc ->
                        fromDocumentSnapshot(doc)?.let { doc.id to it }
                    }.toMap()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveMatchRecord(
        matchId: String,
        record: MatchScorecardRecord,
        scorerDisplayName: String
    ): Result<Unit> {
        var docPath = "$COLLECTION_LIVE_MATCHES/$matchId"
        return try {
            val uid = requireUserId()
            require(VALID_ID_REGEX.matches(matchId)) { "Invalid match ID" }

            val docRef = db.collection(COLLECTION_LIVE_MATCHES).document(matchId)
            docPath = docRef.path
            val existingSnap = docRef.get().await()

            val effectiveScorerId = record.scorerId.ifBlank { uid }
            val effectiveScorerName = record.scorerName.ifBlank {
                scorerDisplayName.ifBlank { "SRPL Scorer" }
            }.take(80)

            if (!existingSnap.exists()) {
                val payload = buildCreatePayload(
                    record = record.copy(
                        scorerId = uid,
                        scorerName = effectiveScorerName
                    )
                )
                docRef.set(payload).await()
            } else {
                val updatePayload = buildUpdatePayload(
                    record = record.copy(
                        scorerId = effectiveScorerId,
                        scorerName = effectiveScorerName
                    ),
                    includeScorerSwap = false
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun takeOverScoring(
        matchId: String,
        scorerDisplayName: String
    ): Result<Unit> {
        var docPath = "$COLLECTION_LIVE_MATCHES/$matchId"
        return try {
            val uid = requireUserId()
            require(VALID_ID_REGEX.matches(matchId)) { "Invalid match ID" }
            val docRef = db.collection(COLLECTION_LIVE_MATCHES).document(matchId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "scorerId" to uid,
                    "scorerName" to scorerDisplayName.ifBlank { "Tournament Admin" }.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMatchRecord(matchId: String): Result<Unit> {
        var docPath = "$COLLECTION_LIVE_MATCHES/$matchId"
        return try {
            requireUserId()
            require(VALID_ID_REGEX.matches(matchId)) { "Invalid match ID" }
            val docRef = db.collection(COLLECTION_LIVE_MATCHES).document(matchId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun buildCreatePayload(record: MatchScorecardRecord): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "tournamentId" to TOURNAMENT_ID,
            "scorerId" to record.scorerId,
            "scorerName" to record.scorerName.take(80),
            "teamAOverride" to record.teamAOverride.take(60),
            "teamBOverride" to record.teamBOverride.take(60),
            "maxOvers" to record.maxOvers.coerceIn(1, 20),
            "tossWinner" to record.tossWinner.take(60),
            "tossDecision" to record.tossDecision.name,
            "phase" to record.phase.name,
            "innings1" to record.innings1?.toFirestoreMap(),
            "innings2" to record.innings2?.toFirestoreMap(),
            "resultSummary" to record.resultSummary.take(160),
            "winnerTeam" to record.winnerTeam.take(60),
            "manOfTheMatch" to record.manOfTheMatch.take(80),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun buildUpdatePayload(
        record: MatchScorecardRecord,
        includeScorerSwap: Boolean
    ): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "teamAOverride" to record.teamAOverride.take(60),
            "teamBOverride" to record.teamBOverride.take(60),
            "maxOvers" to record.maxOvers.coerceIn(1, 20),
            "tossWinner" to record.tossWinner.take(60),
            "tossDecision" to record.tossDecision.name,
            "phase" to record.phase.name,
            "resultSummary" to record.resultSummary.take(160),
            "winnerTeam" to record.winnerTeam.take(60),
            "manOfTheMatch" to record.manOfTheMatch.take(80),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (includeScorerSwap) {
            map["scorerId"] = record.scorerId
            map["scorerName"] = record.scorerName.take(80)
        }
        map["innings1"] = record.innings1?.toFirestoreMap() ?: FieldValue.delete()
        map["innings2"] = record.innings2?.toFirestoreMap() ?: FieldValue.delete()
        return map
    }

    private fun InningsSetup.toFirestoreMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "battingTeam" to battingTeam.take(60),
            "bowlingTeam" to bowlingTeam.take(60),
            "openingStriker" to openingStriker.take(80),
            "openingNonStriker" to openingNonStriker.take(80),
            "openingBowler" to openingBowler.take(80),
            "manualStrikeSwaps" to manualStrikeSwaps.coerceIn(0, 1000),
            "pendingBowlerOverride" to pendingBowlerOverride?.take(80),
            "bowlingPowerplayOver" to bowlingPowerplayOver?.coerceIn(2, 20),
            "balls" to balls.take(150).map { it.toFirestoreMap() }
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun BallEvent.toFirestoreMap(): Map<String, Any> {
        val raw = mutableMapOf<String, Any?>(
            "striker" to striker.take(80),
            "nonStriker" to nonStriker.take(80),
            "bowler" to bowler.take(80),
            "runsOffBat" to runsOffBat,
            "extraType" to extraType.name,
            "extraRuns" to extraRuns,
            "isWicket" to isWicket,
            "dismissalType" to dismissalType?.name,
            "outBatter" to outBatter?.take(80),
            "fielder" to fielder.take(80),
            "fielder2" to fielder2.take(80),
            "isDirectHit" to isDirectHit,
            "nextBatter" to nextBatter?.take(80),
            "manualStrikeSwapAfter" to manualStrikeSwapAfter
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun fromDocumentSnapshot(doc: DocumentSnapshot): MatchScorecardRecord? {
        if (!doc.exists()) return null
        val data = doc.data ?: return null
        val tossRaw = data["tossDecision"] as? String
        val phaseRaw = data["phase"] as? String
        val updatedTs = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

        @Suppress("UNCHECKED_CAST")
        val inn1Map = data["innings1"] as? Map<String, Any?>
        @Suppress("UNCHECKED_CAST")
        val inn2Map = data["innings2"] as? Map<String, Any?>

        return MatchScorecardRecord(
            matchId = doc.id,
            scorerId = data["scorerId"] as? String ?: "",
            scorerName = data["scorerName"] as? String ?: "",
            teamAOverride = data["teamAOverride"] as? String ?: "",
            teamBOverride = data["teamBOverride"] as? String ?: "",
            maxOvers = (data["maxOvers"] as? Number)?.toInt() ?: 4,
            tossWinner = data["tossWinner"] as? String ?: "",
            tossDecision = enumValues<TossDecision>().firstOrNull { it.name == tossRaw } ?: TossDecision.BAT,
            phase = enumValues<MatchPhase>().firstOrNull { it.name == phaseRaw } ?: MatchPhase.NOT_STARTED,
            innings1 = inn1Map?.let { parseInningsMap(it) },
            innings2 = inn2Map?.let { parseInningsMap(it) },
            resultSummary = data["resultSummary"] as? String ?: "",
            winnerTeam = data["winnerTeam"] as? String ?: "",
            manOfTheMatch = data["manOfTheMatch"] as? String ?: "",
            updatedAtMs = updatedTs?.toDate()?.time ?: 0L
        )
    }

    private fun parseInningsMap(map: Map<String, Any?>): InningsSetup {
        @Suppress("UNCHECKED_CAST")
        val rawBalls = map["balls"] as? List<Map<String, Any?>> ?: emptyList()
        return InningsSetup(
            battingTeam = map["battingTeam"] as? String ?: "",
            bowlingTeam = map["bowlingTeam"] as? String ?: "",
            openingStriker = map["openingStriker"] as? String ?: "",
            openingNonStriker = map["openingNonStriker"] as? String ?: "",
            openingBowler = map["openingBowler"] as? String ?: "",
            balls = rawBalls.map { parseBallMap(it) },
            pendingBowlerOverride = map["pendingBowlerOverride"] as? String,
            manualStrikeSwaps = (map["manualStrikeSwaps"] as? Number)?.toInt() ?: 0,
            bowlingPowerplayOver = (map["bowlingPowerplayOver"] as? Number)?.toInt()
        )
    }

    private fun parseBallMap(map: Map<String, Any?>): BallEvent {
        val extraRaw = map["extraType"] as? String
        val dismissalRaw = map["dismissalType"] as? String
        return BallEvent(
            striker = map["striker"] as? String ?: "",
            nonStriker = map["nonStriker"] as? String ?: "",
            bowler = map["bowler"] as? String ?: "",
            runsOffBat = (map["runsOffBat"] as? Number)?.toInt() ?: 0,
            extraType = enumValues<ExtraType>().firstOrNull { it.name == extraRaw } ?: ExtraType.NONE,
            extraRuns = (map["extraRuns"] as? Number)?.toInt() ?: 0,
            isWicket = map["isWicket"] as? Boolean ?: false,
            dismissalType = dismissalRaw?.let { raw ->
                enumValues<DismissalType>().firstOrNull { it.name == raw }
            },
            outBatter = map["outBatter"] as? String,
            fielder = map["fielder"] as? String ?: "",
            fielder2 = map["fielder2"] as? String ?: "",
            isDirectHit = map["isDirectHit"] as? Boolean ?: false,
            nextBatter = map["nextBatter"] as? String,
            manualStrikeSwapAfter = map["manualStrikeSwapAfter"] as? Boolean ?: false
        )
    }

    companion object {
        const val COLLECTION_LIVE_MATCHES = "live_matches"
        const val COLLECTION_SCORER_EMAILS = "scorer_emails"
        const val TOURNAMENT_ID = "srpl_s4"
        private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")
        private val EMAIL_REGEX = Regex("^[^/\\s@]+@[^/\\s@]+\\.[^/\\s@]+$")

        fun normalizeEmail(email: String): String = email.trim().lowercase()

        fun isValidEmailFormat(email: String): Boolean {
            val norm = normalizeEmail(email)
            return norm.length in 5..120 && EMAIL_REGEX.matches(norm)
        }
    }
}
