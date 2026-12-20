package com.example.data.repository

import com.example.data.model.BallEvent
import com.example.data.model.CustomMatchEntry
import com.example.data.model.CustomTeam
import com.example.data.model.CustomTournament
import com.example.data.model.DismissalType
import com.example.data.model.ExtraType
import com.example.data.model.InningsSetup
import com.example.data.model.MatchPhase
import com.example.data.model.MatchScorecardRecord
import com.example.data.model.PlanTier
import com.example.data.model.ScoringRulesConfig
import com.example.data.model.TossDecision
import com.example.data.model.TournamentFormat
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

class CustomTournamentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) {

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google first.")

    fun observePublicTournaments(): Flow<List<CustomTournament>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_TOURNAMENTS)
                .whereEqualTo("isPublic", true)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { parseTournament(it) }
                        .sortedByDescending { it.updatedAtMs }
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, COLLECTION_TOURNAMENTS) }
        )
    }

    fun observeMyOwnedTournaments(ownerUid: String): Flow<List<CustomTournament>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_TOURNAMENTS)
                .whereEqualTo("ownerId", ownerUid)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { parseTournament(it) }
                        .sortedByDescending { it.updatedAtMs }
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, COLLECTION_TOURNAMENTS) }
        )
    }

    fun observeAssignedScorerTournaments(email: String): Flow<List<CustomTournament>> = flow {
        val norm = LiveMatchRepository.normalizeEmail(email)
        if (!LiveMatchRepository.isValidEmailFormat(norm)) {
            emit(emptyList())
            return@flow
        }
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_TOURNAMENTS)
                .whereArrayContains("scorerEmails", norm)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { parseTournament(it) }
                        .sortedByDescending { it.updatedAtMs }
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, COLLECTION_TOURNAMENTS) }
        )
    }

    fun observeTournamentMatches(tournamentId: String, isPublic: Boolean, ownerId: String, userEmail: String): Flow<List<CustomMatchEntry>> = flow {
        val uid = requireUserId()
        if (!VALID_ID_REGEX.matches(tournamentId)) {
            emit(emptyList())
            return@flow
        }
        val path = "$COLLECTION_TOURNAMENTS/$tournamentId/$SUBCOLLECTION_MATCHES"
        val collectionRef = db.collection(COLLECTION_TOURNAMENTS)
            .document(tournamentId)
            .collection(SUBCOLLECTION_MATCHES)

        val query = when {
            isPublic -> collectionRef.whereEqualTo("isPublic", true)
            uid == ownerId -> collectionRef.whereEqualTo("ownerId", ownerId)
            userEmail.isNotBlank() -> collectionRef.whereArrayContains("scorerEmails", LiveMatchRepository.normalizeEmail(userEmail))
            else -> collectionRef.whereEqualTo("isPublic", true)
        }

        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { parseCustomMatch(tournamentId, it) }
                        .sortedBy { it.record.updatedAtMs }
                }
                .catch { error -> handleStreamError(error, uid, OperationType.LIST, path) }
        )
    }

    suspend fun createTournament(draft: CustomTournament): Result<CustomTournament> {
        val tid = draft.id.takeIf { VALID_ID_REGEX.matches(it) }
            ?: "t_${System.currentTimeMillis()}_${(1000..9999).random()}"
        val docPath = "$COLLECTION_TOURNAMENTS/$tid"
        return try {
            val uid = requireUserId()
            val email = LiveMatchRepository.normalizeEmail(auth.currentUser?.email.orEmpty())
            val safeName = draft.name.trim().take(60)
            require(safeName.length >= 2) { "Tournament name kam se kam 2 characters ka hona chahiye." }

            val payload = mapOf<String, Any>(
                "ownerId" to uid,
                "ownerEmail" to email.take(120),
                "name" to safeName,
                "city" to draft.city.trim().take(40),
                "venue" to draft.venue.trim().take(80),
                "format" to draft.format.name,
                "defaultOvers" to draft.defaultOvers.coerceIn(1, 20),
                "battingPpOvers" to draft.rules.battingPpOvers.coerceIn(0, 6),
                "bowlingPpCount" to draft.rules.bowlingPpCount.coerceIn(0, 2),
                "netOutEnabled" to draft.rules.netOutEnabled,
                "noBallCountsBatterBall" to draft.rules.noBallCountsBatterBall,
                "wideCountsBatterBall" to draft.rules.wideCountsBatterBall,
                "isPublic" to draft.isPublic,
                "planTier" to draft.planTier.name,
                "scorerEmails" to draft.scorerEmails.map { LiveMatchRepository.normalizeEmail(it) }
                    .filter { LiveMatchRepository.isValidEmailFormat(it) }
                    .distinct()
                    .take(25),
                "teams" to draft.teams.take(32).map { it.toMap() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(COLLECTION_TOURNAMENTS).document(tid).set(payload).await()
            val now = System.currentTimeMillis()
            Result.success(
                draft.copy(
                    id = tid,
                    ownerId = uid,
                    ownerEmail = email,
                    name = safeName,
                    createdAtMs = now,
                    updatedAtMs = now
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateTournament(tournament: CustomTournament): Result<Unit> {
        val docPath = "$COLLECTION_TOURNAMENTS/${tournament.id}"
        return try {
            requireUserId()
            require(VALID_ID_REGEX.matches(tournament.id)) { "Invalid tournament ID" }
            val safeName = tournament.name.trim().take(60)
            require(safeName.length >= 2) { "Tournament name kam se kam 2 characters ka hona chahiye." }

            val normEmails = tournament.scorerEmails
                .map { LiveMatchRepository.normalizeEmail(it) }
                .filter { LiveMatchRepository.isValidEmailFormat(it) }
                .distinct()
                .take(25)

            val updateMap = mapOf<String, Any>(
                "name" to safeName,
                "city" to tournament.city.trim().take(40),
                "venue" to tournament.venue.trim().take(80),
                "format" to tournament.format.name,
                "defaultOvers" to tournament.defaultOvers.coerceIn(1, 20),
                "battingPpOvers" to tournament.rules.battingPpOvers.coerceIn(0, 6),
                "bowlingPpCount" to tournament.rules.bowlingPpCount.coerceIn(0, 2),
                "netOutEnabled" to tournament.rules.netOutEnabled,
                "noBallCountsBatterBall" to tournament.rules.noBallCountsBatterBall,
                "wideCountsBatterBall" to tournament.rules.wideCountsBatterBall,
                "isPublic" to tournament.isPublic,
                "planTier" to tournament.planTier.name,
                "scorerEmails" to normEmails,
                "teams" to tournament.teams.take(32).map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection(COLLECTION_TOURNAMENTS).document(tournament.id).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteTournament(tournamentId: String): Result<Unit> {
        val docPath = "$COLLECTION_TOURNAMENTS/$tournamentId"
        return try {
            requireUserId()
            require(VALID_ID_REGEX.matches(tournamentId)) { "Invalid tournament ID" }
            db.collection(COLLECTION_TOURNAMENTS).document(tournamentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveCustomMatch(
        tournament: CustomTournament,
        entry: CustomMatchEntry,
        isNew: Boolean
    ): Result<Unit> {
        val matchId = entry.matchId.takeIf { VALID_ID_REGEX.matches(it) }
            ?: "m_${System.currentTimeMillis()}_${(100..999).random()}"
        val docPath = "$COLLECTION_TOURNAMENTS/${tournament.id}/$SUBCOLLECTION_MATCHES/$matchId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection(COLLECTION_TOURNAMENTS)
                .document(tournament.id)
                .collection(SUBCOLLECTION_MATCHES)
                .document(matchId)

            val safeScorerEmails = tournament.scorerEmails
                .map { LiveMatchRepository.normalizeEmail(it) }
                .filter { LiveMatchRepository.isValidEmailFormat(it) }
                .distinct()
                .take(25)

            if (isNew) {
                val payload = buildCreateMatchPayload(
                    tournamentId = tournament.id,
                    ownerId = tournament.ownerId,
                    isPublic = tournament.isPublic,
                    scorerEmails = safeScorerEmails,
                    entry = entry.copy(matchId = matchId),
                    scorerUid = uid
                )
                docRef.set(payload).await()
            } else {
                val payload = buildUpdateMatchPayload(
                    entry = entry,
                    isOwner = (uid == tournament.ownerId || isPrimaryOwnerEmail()),
                    isPublic = entry.isPublic,
                    scorerEmails = entry.scorerEmails
                )
                docRef.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomMatch(tournamentId: String, matchId: String): Result<Unit> {
        val docPath = "$COLLECTION_TOURNAMENTS/$tournamentId/$SUBCOLLECTION_MATCHES/$matchId"
        return try {
            requireUserId()
            require(VALID_ID_REGEX.matches(tournamentId) && VALID_ID_REGEX.matches(matchId))
            db.collection(COLLECTION_TOURNAMENTS)
                .document(tournamentId)
                .collection(SUBCOLLECTION_MATCHES)
                .document(matchId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncMatchAccessMetadata(
        tournamentId: String,
        matchIds: List<String>,
        isPublic: Boolean,
        scorerEmails: List<String>
    ): Result<Unit> {
        return try {
            requireUserId()
            val batch = db.batch()
            val safeEmails = scorerEmails.map { LiveMatchRepository.normalizeEmail(it) }
                .filter { LiveMatchRepository.isValidEmailFormat(it) }
                .distinct()
                .take(25)
            val col = db.collection(COLLECTION_TOURNAMENTS)
                .document(tournamentId)
                .collection(SUBCOLLECTION_MATCHES)
            matchIds.take(400).forEach { mid ->
                if (VALID_ID_REGEX.matches(mid)) {
                    batch.update(
                        col.document(mid),
                        mapOf(
                            "isPublic" to isPublic,
                            "scorerEmails" to safeEmails,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "$COLLECTION_TOURNAMENTS/$tournamentId/$SUBCOLLECTION_MATCHES")
            Result.failure(e)
        }
    }

    private fun isPrimaryOwnerEmail(): Boolean =
        auth.currentUser?.email.equals("shoaibaadat217@gmail.com", ignoreCase = true)

    private fun handleStreamError(
        error: Throwable,
        uid: String,
        op: OperationType,
        path: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    private fun CustomTeam.toMap(): Map<String, Any> = mapOf(
        "id" to id.ifBlank { "tm_${name.lowercase().replace(Regex("[^a-z0-9]+"), "_").take(24)}" },
        "name" to name.trim().take(60),
        "shortName" to shortName.trim().take(16),
        "captain" to captain.trim().take(60),
        "group" to group.trim().take(8),
        "colorHex" to colorHex,
        "players" to players.map { it.trim().take(60) }.filter { it.isNotBlank() }.distinct().take(25)
    )

    private fun buildCreateMatchPayload(
        tournamentId: String,
        ownerId: String,
        isPublic: Boolean,
        scorerEmails: List<String>,
        entry: CustomMatchEntry,
        scorerUid: String
    ): Map<String, Any> {
        val rec = entry.record
        val raw = mutableMapOf<String, Any?>(
            "tournamentId" to tournamentId,
            "ownerId" to ownerId,
            "isPublic" to isPublic,
            "scorerEmails" to scorerEmails,
            "label" to entry.label.trim().take(80),
            "group" to entry.group.takeIf { it in setOf("L", "PO", "FRIENDLY") }.orEmpty().ifBlank { "L" },
            "timeLabel" to entry.timeLabel.trim().take(40),
            "scorerId" to scorerUid,
            "scorerName" to rec.scorerName.ifBlank { "Scorer" }.take(80),
            "teamAOverride" to rec.teamAOverride.take(60),
            "teamBOverride" to rec.teamBOverride.take(60),
            "maxOvers" to rec.maxOvers.coerceIn(1, 20),
            "tossWinner" to rec.tossWinner.take(60),
            "tossDecision" to rec.tossDecision.name,
            "phase" to rec.phase.name,
            "innings1" to rec.innings1?.toFirestoreMap(),
            "innings2" to rec.innings2?.toFirestoreMap(),
            "resultSummary" to rec.resultSummary.take(160),
            "winnerTeam" to rec.winnerTeam.take(60),
            "manOfTheMatch" to rec.manOfTheMatch.take(80),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }

    private fun buildUpdateMatchPayload(
        entry: CustomMatchEntry,
        isOwner: Boolean,
        isPublic: Boolean,
        scorerEmails: List<String>
    ): Map<String, Any> {
        val rec = entry.record
        val map = mutableMapOf<String, Any>(
            "label" to entry.label.trim().take(80),
            "group" to entry.group.takeIf { it in setOf("L", "PO", "FRIENDLY") }.orEmpty().ifBlank { "L" },
            "timeLabel" to entry.timeLabel.trim().take(40),
            "scorerId" to rec.scorerId.ifBlank { requireUserId() },
            "scorerName" to rec.scorerName.ifBlank { "Scorer" }.take(80),
            "teamAOverride" to rec.teamAOverride.take(60),
            "teamBOverride" to rec.teamBOverride.take(60),
            "maxOvers" to rec.maxOvers.coerceIn(1, 20),
            "tossWinner" to rec.tossWinner.take(60),
            "tossDecision" to rec.tossDecision.name,
            "phase" to rec.phase.name,
            "resultSummary" to rec.resultSummary.take(160),
            "winnerTeam" to rec.winnerTeam.take(60),
            "manOfTheMatch" to rec.manOfTheMatch.take(80),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isOwner) {
            map["isPublic"] = isPublic
            map["scorerEmails"] = scorerEmails.map { LiveMatchRepository.normalizeEmail(it) }
                .filter { LiveMatchRepository.isValidEmailFormat(it) }
                .distinct()
                .take(25)
        }
        map["innings1"] = rec.innings1?.toFirestoreMap() ?: FieldValue.delete()
        map["innings2"] = rec.innings2?.toFirestoreMap() ?: FieldValue.delete()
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

    private fun parseTournament(doc: DocumentSnapshot): CustomTournament? {
        if (!doc.exists()) return null
        val d = doc.data ?: return null
        val createdTs = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedTs = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val fmtRaw = d["format"] as? String
        val planRaw = d["planTier"] as? String

        @Suppress("UNCHECKED_CAST")
        val rawScorers = d["scorerEmails"] as? List<String> ?: emptyList()

        @Suppress("UNCHECKED_CAST")
        val rawTeams = d["teams"] as? List<Map<String, Any?>> ?: emptyList()
        val teams = rawTeams.mapNotNull { tm ->
            val tName = (tm["name"] as? String).orEmpty().trim()
            if (tName.isBlank()) return@mapNotNull null
            @Suppress("UNCHECKED_CAST")
            val pl = (tm["players"] as? List<String>).orEmpty()
            CustomTeam(
                id = (tm["id"] as? String).orEmpty(),
                name = tName,
                shortName = (tm["shortName"] as? String).orEmpty(),
                captain = (tm["captain"] as? String).orEmpty(),
                group = (tm["group"] as? String).orEmpty().ifBlank { "A" },
                colorHex = (tm["colorHex"] as? Number)?.toLong() ?: 0xFFFFC61AL,
                players = pl
            )
        }

        return CustomTournament(
            id = doc.id,
            ownerId = (d["ownerId"] as? String).orEmpty(),
            ownerEmail = (d["ownerEmail"] as? String).orEmpty(),
            name = (d["name"] as? String).orEmpty(),
            city = (d["city"] as? String).orEmpty(),
            venue = (d["venue"] as? String).orEmpty(),
            format = enumValues<TournamentFormat>().firstOrNull { it.name == fmtRaw } ?: TournamentFormat.BOX_TURF,
            defaultOvers = (d["defaultOvers"] as? Number)?.toInt() ?: 5,
            rules = ScoringRulesConfig(
                battingPpOvers = (d["battingPpOvers"] as? Number)?.toInt() ?: 1,
                bowlingPpCount = (d["bowlingPpCount"] as? Number)?.toInt() ?: 1,
                netOutEnabled = d["netOutEnabled"] as? Boolean ?: true,
                noBallCountsBatterBall = d["noBallCountsBatterBall"] as? Boolean ?: true,
                wideCountsBatterBall = d["wideCountsBatterBall"] as? Boolean ?: false
            ),
            isPublic = d["isPublic"] as? Boolean ?: true,
            planTier = enumValues<PlanTier>().firstOrNull { it.name == planRaw } ?: PlanTier.FREE_TEST,
            scorerEmails = rawScorers.map { it.lowercase() },
            teams = teams,
            createdAtMs = createdTs?.toDate()?.time ?: 0L,
            updatedAtMs = updatedTs?.toDate()?.time ?: 0L
        )
    }

    private fun parseCustomMatch(tournamentId: String, doc: DocumentSnapshot): CustomMatchEntry? {
        if (!doc.exists()) return null
        val d = doc.data ?: return null
        val tossRaw = d["tossDecision"] as? String
        val phaseRaw = d["phase"] as? String
        val updatedTs = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

        @Suppress("UNCHECKED_CAST")
        val rawScorers = d["scorerEmails"] as? List<String> ?: emptyList()

        @Suppress("UNCHECKED_CAST")
        val inn1Map = d["innings1"] as? Map<String, Any?>
        @Suppress("UNCHECKED_CAST")
        val inn2Map = d["innings2"] as? Map<String, Any?>

        val record = MatchScorecardRecord(
            matchId = doc.id,
            scorerId = (d["scorerId"] as? String).orEmpty(),
            scorerName = (d["scorerName"] as? String).orEmpty(),
            teamAOverride = (d["teamAOverride"] as? String).orEmpty(),
            teamBOverride = (d["teamBOverride"] as? String).orEmpty(),
            maxOvers = (d["maxOvers"] as? Number)?.toInt() ?: 5,
            tossWinner = (d["tossWinner"] as? String).orEmpty(),
            tossDecision = enumValues<TossDecision>().firstOrNull { it.name == tossRaw } ?: TossDecision.BAT,
            phase = enumValues<MatchPhase>().firstOrNull { it.name == phaseRaw } ?: MatchPhase.NOT_STARTED,
            innings1 = inn1Map?.let { parseInningsMap(it) },
            innings2 = inn2Map?.let { parseInningsMap(it) },
            resultSummary = (d["resultSummary"] as? String).orEmpty(),
            winnerTeam = (d["winnerTeam"] as? String).orEmpty(),
            manOfTheMatch = (d["manOfTheMatch"] as? String).orEmpty(),
            updatedAtMs = updatedTs?.toDate()?.time ?: 0L
        )
        return CustomMatchEntry(
            matchId = doc.id,
            tournamentId = (d["tournamentId"] as? String).orEmpty().ifBlank { tournamentId },
            ownerId = (d["ownerId"] as? String).orEmpty(),
            isPublic = d["isPublic"] as? Boolean ?: true,
            scorerEmails = rawScorers.map { it.lowercase() },
            label = (d["label"] as? String).orEmpty(),
            group = (d["group"] as? String).orEmpty().ifBlank { "L" },
            timeLabel = (d["timeLabel"] as? String).orEmpty(),
            record = record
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
        const val COLLECTION_TOURNAMENTS = "tournaments"
        const val SUBCOLLECTION_MATCHES = "matches"
        private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")
    }
}
