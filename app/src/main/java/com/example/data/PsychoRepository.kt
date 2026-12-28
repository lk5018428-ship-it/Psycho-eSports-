package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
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
import java.util.Locale
import kotlin.random.Random

class PsychoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun <T> Flow<T>.logAndRethrow(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // ---- Bootstrap & Admin Check ----
    suspend fun ensureUserBootstrapped(
        displayName: String,
        email: String,
        pendingSignup: PendingSignupData? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val safeName = (pendingSignup?.displayName?.takeIf { it.isNotBlank() } ?: displayName)
            .trim().ifBlank { "Operator" }.take(50)
        val safeUid = pendingSignup?.freeFireUid?.trim()?.take(20).orEmpty()
        val safePhone = pendingSignup?.phoneNumber?.trim()?.take(20).orEmpty()
        val safeRole = pendingSignup?.mainRole?.name ?: PlayerRole.RUSHER.name
        val safeEmail = email.trim().take(120)
        return try {
            val userRef = db.collection("users").document(uid)
            val dirRef = db.collection("playerDirectory").document(uid)
            val walletRef = db.collection("wallets").document(uid)

            val userSnap = userRef.get().await()
            val dirSnap = dirRef.get().await()
            val walletSnap = walletRef.get().await()

            val batch = db.batch()
            var needsCommit = false

            if (!userSnap.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    put("freeFireUid", safeUid)
                    if (safeEmail.isNotBlank()) put("email", safeEmail)
                    if (safePhone.isNotBlank()) put("phoneNumber", safePhone)
                    put("mainRole", safeRole)
                    put("teamId", "")
                    put("teamName", "")
                    put("matchesPlayed", 0L)
                    put("wins", 0L)
                    put("kills", 0L)
                    put("achievements", listOf("Verified Recruit"))
                    put("online", true)
                    put("banned", false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.set(userRef, payload)
                needsCommit = true
            } else if (pendingSignup != null) {
                val existingUpdates = buildMap<String, Any> {
                    put("displayName", safeName)
                    if (safeUid.isNotBlank()) put("freeFireUid", safeUid)
                    if (safePhone.isNotBlank()) put("phoneNumber", safePhone)
                    put("mainRole", safeRole)
                    put("online", true)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(userRef, existingUpdates)
                needsCommit = true
            } else {
                batch.update(userRef, mapOf("online" to true, "updatedAt" to FieldValue.serverTimestamp()))
                needsCommit = true
            }

            if (!dirSnap.exists()) {
                val dirPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "freeFireUid" to safeUid,
                    "mainRole" to safeRole,
                    "teamId" to "",
                    "teamName" to "",
                    "matchesPlayed" to 0L,
                    "wins" to 0L,
                    "kills" to 0L,
                    "online" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(dirRef, dirPayload)
                needsCommit = true
            } else if (pendingSignup != null) {
                val dirUpdates = buildMap<String, Any> {
                    put("displayName", safeName)
                    if (safeUid.isNotBlank()) put("freeFireUid", safeUid)
                    put("mainRole", safeRole)
                    put("online", true)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(dirRef, dirUpdates)
                needsCommit = true
            } else {
                batch.update(dirRef, mapOf("online" to true, "updatedAt" to FieldValue.serverTimestamp()))
                needsCommit = true
            }

            if (!walletSnap.exists()) {
                val walletPayload = mapOf(
                    "userId" to uid,
                    "balancePaise" to 0L,
                    "totalDepositedPaise" to 0L,
                    "totalWithdrawnPaise" to 0L,
                    "totalRewardsPaise" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(walletRef, walletPayload)
                needsCommit = true
            }

            if (needsCommit) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun checkIsAdmin(email: String?, emailVerified: Boolean): Boolean {
        if (email?.equals("laljikushwaha744@gmail.com", ignoreCase = true) == true && emailVerified) {
            return true
        }
        val uid = auth.currentUser?.uid ?: return false
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (_: Exception) {
            false
        }
    }

    // ---- Player Profile & Directory ----
    fun observeProfile(userId: String): Flow<PlayerProfile?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(PlayerProfile::class.java, estimate) else null
                }
                .logAndRethrow(uid, OperationType.GET, "users/$userId")
        )
    }

    fun observeDirectory(): Flow<List<PublicPlayerCard>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("playerDirectory")
                .whereGreaterThanOrEqualTo("matchesPlayed", 0L)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicPlayerCard::class.java, estimate)
                        .sortedByDescending { it.wins }
                }
                .logAndRethrow(uid, OperationType.LIST, "playerDirectory")
        )
    }

    fun observeAllUsersAdmin(): Flow<List<PlayerProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlayerProfile::class.java, estimate)
                        .sortedByDescending { it.wins }
                }
                .logAndRethrow(uid, OperationType.LIST, "users")
        )
    }

    suspend fun updateProfile(
        displayName: String,
        freeFireUid: String,
        phoneNumber: String,
        role: PlayerRole,
        avatarUrl: String?
    ): Result<Unit> {
        val cleanName = displayName.trim().take(50)
        val cleanUid = freeFireUid.trim().take(20)
        val cleanPhone = phoneNumber.trim().take(20)
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Player name cannot be blank."))
        }
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            val userUpdates = buildMap<String, Any> {
                put("displayName", cleanName)
                put("freeFireUid", cleanUid)
                put("phoneNumber", cleanPhone)
                put("mainRole", role.name)
                if (!avatarUrl.isNullOrBlank() && avatarUrl.length <= 500) {
                    put("avatarUrl", avatarUrl)
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            val dirUpdates = mapOf(
                "displayName" to cleanName,
                "freeFireUid" to cleanUid,
                "mainRole" to role.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.update(db.collection("users").document(uid), userUpdates)
            batch.update(db.collection("playerDirectory").document(uid), dirUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    // ---- Wallet (STRICT read-only balance for clients) ----
    fun observeWallet(userId: String): Flow<WalletAccount?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("wallets").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(WalletAccount::class.java, estimate) else null
                }
                .logAndRethrow(uid, OperationType.GET, "wallets/$userId")
        )
    }

    fun observeMyTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("walletTransactions")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "walletTransactions")
        )
    }

    fun observeAllTransactionsAdmin(): Flow<List<WalletTransaction>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("walletTransactions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "walletTransactions")
        )
    }

    suspend fun submitWalletRequest(
        displayName: String,
        type: WalletTxType,
        amountRupees: Long,
        upiId: String,
        referenceId: String
    ): Result<Unit> {
        if (type != WalletTxType.DEPOSIT_REQUEST && type != WalletTxType.WITHDRAW_REQUEST) {
            return Result.failure(IllegalArgumentException("Unsupported request type."))
        }
        if (amountRupees <= 0L || amountRupees > 1_000_000L) {
            return Result.failure(IllegalArgumentException("Enter an amount between ₹1 and ₹10,00,000."))
        }
        val cleanUpi = upiId.trim().take(100)
        val cleanRef = referenceId.trim().take(80)
        if (cleanUpi.isBlank()) {
            return Result.failure(IllegalArgumentException("UPI ID is required."))
        }
        if (type == WalletTxType.DEPOSIT_REQUEST && cleanRef.isBlank()) {
            return Result.failure(IllegalArgumentException("UPI transaction reference (UTR) is required."))
        }
        return try {
            val uid = requireUserId()
            val txRef = db.collection("walletTransactions").document()
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("displayName", displayName.trim().ifBlank { "Player" }.take(50))
                put("type", type.name)
                put("amountPaise", amountRupees * 100L)
                put("upiId", cleanUpi)
                if (cleanRef.isNotBlank()) put("referenceId", cleanRef)
                put("status", WalletTxStatus.PENDING_VERIFICATION.name)
                put("note", "Awaiting server/admin verification")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            txRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "walletTransactions")
            Result.failure(e)
        }
    }

    // Admin verifies deposit/withdrawal atomically
    suspend fun adminProcessWalletRequest(
        tx: WalletTransaction,
        approve: Boolean,
        note: String
    ): Result<Unit> {
        if (tx.id.isBlank() || tx.userId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid transaction."))
        }
        return try {
            val uid = requireUserId()
            val txRef = db.collection("walletTransactions").document(tx.id)
            val walletRef = db.collection("wallets").document(tx.userId)
            val cleanNote = note.trim().take(200).ifBlank {
                if (approve) "Verified by admin" else "Rejected by admin"
            }

            if (approve) {
                db.runTransaction { transaction ->
                    val walletSnap = transaction.get(walletRef)
                    val curBalance = (walletSnap.getLong("balancePaise") ?: 0L)
                    val curDep = (walletSnap.getLong("totalDepositedPaise") ?: 0L)
                    val curWith = (walletSnap.getLong("totalWithdrawnPaise") ?: 0L)
                    val curRew = (walletSnap.getLong("totalRewardsPaise") ?: 0L)

                    val (newBal, newDep, newWith, newRew) = when (tx.typeEnum) {
                        WalletTxType.DEPOSIT_REQUEST ->
                            listOf(curBalance + tx.amountPaise, curDep + tx.amountPaise, curWith, curRew)
                        WalletTxType.TOURNAMENT_REWARD ->
                            listOf(curBalance + tx.amountPaise, curDep, curWith, curRew + tx.amountPaise)
                        WalletTxType.WITHDRAW_REQUEST -> {
                            check(curBalance >= tx.amountPaise) { "Insufficient wallet balance for withdrawal." }
                            listOf(curBalance - tx.amountPaise, curDep, curWith + tx.amountPaise, curRew)
                        }
                        WalletTxType.ENTRY_FEE -> {
                            check(curBalance >= tx.amountPaise) { "Insufficient balance." }
                            listOf(curBalance - tx.amountPaise, curDep, curWith, curRew)
                        }
                    }

                    transaction.update(
                        txRef,
                        mapOf(
                            "status" to WalletTxStatus.APPROVED.name,
                            "note" to cleanNote,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    transaction.update(
                        walletRef,
                        mapOf(
                            "balancePaise" to newBal,
                            "totalDepositedPaise" to newDep,
                            "totalWithdrawnPaise" to newWith,
                            "totalRewardsPaise" to newRew,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }.await()
            } else {
                txRef.update(
                    mapOf(
                        "status" to WalletTxStatus.REJECTED.name,
                        "note" to cleanNote,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "walletTransactions/${tx.id}")
            Result.failure(e)
        }
    }

    // ---- Teams ----
    fun observePublicTeams(): Flow<List<Team>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("teams")
                .whereEqualTo("visibility", TeamVisibility.PUBLIC.name)
                .snapshots()
                .map { snap -> snap.toObjects(Team::class.java, estimate).sortedByDescending { it.wins } }
                .logAndRethrow(uid, OperationType.LIST, "teams")
        )
    }

    fun observeMyTeams(userId: String): Flow<List<Team>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("teams")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap -> snap.toObjects(Team::class.java, estimate) }
                .logAndRethrow(uid, OperationType.LIST, "teams")
        )
    }

    fun observeTeamMembers(teamId: String): Flow<List<TeamMember>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("teams").document(teamId).collection("members")
                .snapshots()
                .map { snap -> snap.toObjects(TeamMember::class.java, estimate) }
                .logAndRethrow(uid, OperationType.LIST, "teams/$teamId/members")
        )
    }

    fun observeTeamJoinRequests(teamId: String, captainId: String): Flow<List<TeamJoinRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("teams").document(teamId).collection("joinRequests")
                .whereEqualTo("captainId", captainId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TeamJoinRequest::class.java, estimate)
                        .filter { it.status == "PENDING" }
                }
                .logAndRethrow(uid, OperationType.LIST, "teams/$teamId/joinRequests")
        )
    }

    suspend fun createTeam(
        name: String,
        tag: String,
        description: String,
        visibility: TeamVisibility,
        profile: PlayerProfile
    ): Result<String> {
        val cleanName = name.trim().take(40)
        val cleanTag = tag.trim().uppercase(Locale.US).take(6)
        val cleanDesc = description.trim().take(250)
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Team name must be at least 2 characters."))
        if (cleanTag.length < 2) return Result.failure(IllegalArgumentException("Team tag must be 2–6 characters."))

        return try {
            val uid = requireUserId()
            val teamRef = db.collection("teams").document()
            val roomRef = db.collection("chatRooms").document("team_${teamRef.id}")
            val code = "PSY-${Random.nextInt(1000, 9999)}"
            val batch = db.batch()

            batch.set(
                teamRef,
                mapOf(
                    "teamCode" to code,
                    "name" to cleanName,
                    "tag" to cleanTag,
                    "description" to cleanDesc,
                    "captainId" to uid,
                    "captainName" to profile.displayName.ifBlank { "Captain" }.take(50),
                    "visibility" to visibility.name,
                    "memberUids" to listOf(uid),
                    "memberCount" to 1L,
                    "wins" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                teamRef.collection("members").document(uid),
                mapOf(
                    "userId" to uid,
                    "displayName" to profile.displayName.ifBlank { "Captain" }.take(50),
                    "freeFireUid" to profile.freeFireUid.take(20),
                    "role" to PlayerRole.CAPTAIN.name,
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                roomRef,
                mapOf(
                    "type" to "TEAM",
                    "title" to "$cleanName Squad",
                    "teamId" to teamRef.id,
                    "memberUids" to listOf(uid),
                    "lastMessageText" to "Team chat created.",
                    "lastSenderName" to "SYSTEM",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf("teamId" to teamRef.id, "teamName" to cleanName, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("playerDirectory").document(uid),
                mapOf("teamId" to teamRef.id, "teamName" to cleanName, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(teamRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "teams")
            Result.failure(e)
        }
    }

    suspend fun joinPublicTeam(team: Team, profile: PlayerProfile): Result<Unit> {
        if (team.visibilityEnum != TeamVisibility.PUBLIC) {
            return Result.failure(IllegalStateException("This team is private. Submit a join request."))
        }
        return try {
            val uid = requireUserId()
            if (uid in team.memberUids) return Result.success(Unit)
            val newMembers = (team.memberUids + uid).distinct()
            if (newMembers.size > 12) return Result.failure(IllegalStateException("Team roster is full (12 max)."))
            val teamRef = db.collection("teams").document(team.id)
            val batch = db.batch()
            batch.update(
                teamRef,
                mapOf(
                    "memberUids" to newMembers,
                    "memberCount" to newMembers.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                teamRef.collection("members").document(uid),
                mapOf(
                    "userId" to uid,
                    "displayName" to profile.displayName.ifBlank { "Player" }.take(50),
                    "freeFireUid" to profile.freeFireUid.take(20),
                    "role" to profile.mainRole,
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf("teamId" to team.id, "teamName" to team.name, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.update(
                db.collection("playerDirectory").document(uid),
                mapOf("teamId" to team.id, "teamName" to team.name, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "teams/${team.id}")
            Result.failure(e)
        }
    }

    suspend fun requestJoinTeam(team: Team, profile: PlayerProfile, message: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            val reqRef = db.collection("teams").document(team.id).collection("joinRequests").document(uid)
            val payload = buildMap<String, Any> {
                put("teamId", team.id)
                put("teamName", team.name.take(40))
                put("captainId", team.captainId)
                put("userId", uid)
                put("displayName", profile.displayName.ifBlank { "Player" }.take(50))
                put("freeFireUid", profile.freeFireUid.take(20))
                put("mainRole", profile.mainRole)
                val msg = message.trim().take(200)
                if (msg.isNotBlank()) put("message", msg)
                put("status", "PENDING")
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            reqRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "teams/${team.id}/joinRequests")
            Result.failure(e)
        }
    }

    suspend fun reviewJoinRequest(
        team: Team,
        req: TeamJoinRequest,
        approve: Boolean
    ): Result<Unit> {
        return try {
            requireUserId()
            val teamRef = db.collection("teams").document(team.id)
            val reqRef = teamRef.collection("joinRequests").document(req.userId)
            val batch = db.batch()
            batch.update(
                reqRef,
                mapOf(
                    "status" to if (approve) "APPROVED" else "REJECTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve) {
                val updated = (team.memberUids + req.userId).distinct()
                if (updated.size > 12) return Result.failure(IllegalStateException("Roster full (12 max)."))
                batch.update(
                    teamRef,
                    mapOf(
                        "memberUids" to updated,
                        "memberCount" to updated.size.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    teamRef.collection("members").document(req.userId),
                    mapOf(
                        "userId" to req.userId,
                        "displayName" to req.displayName,
                        "freeFireUid" to req.freeFireUid,
                        "role" to req.mainRole,
                        "joinedAt" to FieldValue.serverTimestamp()
                    )
                )
                val roomRef = db.collection("chatRooms").document("team_${team.id}")
                batch.update(
                    roomRef,
                    mapOf("memberUids" to updated, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "teams/${team.id}/joinRequests/${req.userId}")
            Result.failure(e)
        }
    }

    suspend fun invitePlayerToTeam(team: Team, player: PublicPlayerCard): Result<Unit> {
        return try {
            requireUserId()
            if (player.userId in team.memberUids) return Result.success(Unit)
            val updated = (team.memberUids + player.userId).distinct()
            if (updated.size > 12) return Result.failure(IllegalStateException("Roster is full (12 max)."))
            val teamRef = db.collection("teams").document(team.id)
            val batch = db.batch()
            batch.update(
                teamRef,
                mapOf(
                    "memberUids" to updated,
                    "memberCount" to updated.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                teamRef.collection("members").document(player.userId),
                mapOf(
                    "userId" to player.userId,
                    "displayName" to player.displayName,
                    "freeFireUid" to player.freeFireUid,
                    "role" to player.mainRole,
                    "joinedAt" to FieldValue.serverTimestamp()
                )
            )
            val roomRef = db.collection("chatRooms").document("team_${team.id}")
            batch.update(
                roomRef,
                mapOf("memberUids" to updated, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "teams/${team.id}")
            Result.failure(e)
        }
    }

    suspend fun removeTeamMember(team: Team, memberUid: String): Result<Unit> {
        if (memberUid == team.captainId) {
            return Result.failure(IllegalArgumentException("Captain cannot be removed."))
        }
        return try {
            requireUserId()
            val updated = team.memberUids.filter { it != memberUid }
            val teamRef = db.collection("teams").document(team.id)
            val batch = db.batch()
            batch.update(
                teamRef,
                mapOf(
                    "memberUids" to updated,
                    "memberCount" to updated.size.toLong().coerceAtLeast(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.delete(teamRef.collection("members").document(memberUid))
            batch.update(
                db.collection("chatRooms").document("team_${team.id}"),
                mapOf("memberUids" to updated, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "teams/${team.id}/members/$memberUid")
            Result.failure(e)
        }
    }

    suspend fun updateTeamMemberRole(teamId: String, memberUid: String, role: PlayerRole): Result<Unit> {
        return try {
            requireUserId()
            db.collection("teams").document(teamId).collection("members").document(memberUid)
                .update(mapOf("role" to role.name))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "teams/$teamId/members/$memberUid")
            Result.failure(e)
        }
    }

    // ---- Tournaments ----
    fun observeTournaments(): Flow<List<Tournament>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("tournaments")
                .whereIn("status", listOf("LIVE", "UPCOMING", "COMPLETED"))
                .snapshots()
                .map { snap ->
                    snap.toObjects(Tournament::class.java, estimate)
                        .sortedWith(
                            compareBy<Tournament> {
                                when (it.statusEnum) {
                                    TournamentStatus.LIVE -> 0
                                    TournamentStatus.UPCOMING -> 1
                                    TournamentStatus.COMPLETED -> 2
                                }
                            }.thenByDescending { it.prizePoolPaise }
                        )
                }
                .logAndRethrow(uid, OperationType.LIST, "tournaments")
        )
    }

    fun observeTournamentRegistrations(tournamentId: String): Flow<List<TournamentRegistration>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("tournaments").document(tournamentId).collection("registrations")
                .whereIn("status", listOf("REGISTERED", "DISQUALIFIED"))
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentRegistration::class.java, estimate)
                        .sortedByDescending { it.points }
                }
                .logAndRethrow(uid, OperationType.LIST, "tournaments/$tournamentId/registrations")
        )
    }

    suspend fun registerForTournament(tournament: Tournament, profile: PlayerProfile): Result<Unit> {
        if (tournament.statusEnum != TournamentStatus.UPCOMING) {
            return Result.failure(IllegalStateException("Registration is only open for upcoming tournaments."))
        }
        if (tournament.filledSlots >= tournament.maxSlots) {
            return Result.failure(IllegalStateException("Tournament slots are full."))
        }
        return try {
            val uid = requireUserId()
            val tRef = db.collection("tournaments").document(tournament.id)
            val regRef = tRef.collection("registrations").document(uid)
            val existingReg = regRef.get().await()
            if (existingReg.exists()) {
                return Result.failure(IllegalStateException("You are already registered for this tournament."))
            }
            val batch = db.batch()
            batch.set(
                regRef,
                mapOf(
                    "tournamentId" to tournament.id,
                    "userId" to uid,
                    "displayName" to profile.displayName.ifBlank { "Player" }.take(50),
                    "freeFireUid" to profile.freeFireUid.take(20),
                    "teamId" to profile.teamId,
                    "teamName" to profile.teamName,
                    "mode" to tournament.mode,
                    "status" to "REGISTERED",
                    "placement" to 0L,
                    "kills" to 0L,
                    "points" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                tRef,
                mapOf(
                    "filledSlots" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "tournaments/${tournament.id}/registrations")
            Result.failure(e)
        }
    }

    suspend fun adminCreateTournament(
        title: String,
        mode: TournamentMode,
        mapName: String,
        status: TournamentStatus,
        entryFeeRupees: Long,
        prizePoolRupees: Long,
        maxSlots: Long,
        scheduleLabel: String,
        roomInfo: String,
        rulesSummary: String
    ): Result<Unit> {
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.length < 3) return Result.failure(IllegalArgumentException("Title must be at least 3 characters."))
        return try {
            val uid = requireUserId()
            val ref = db.collection("tournaments").document()
            val payload = buildMap<String, Any> {
                put("title", cleanTitle)
                put("mode", mode.name)
                put("mapName", mapName.trim().ifBlank { "Bermuda" }.take(40))
                put("status", status.name)
                put("entryFeePaise", entryFeeRupees.coerceAtLeast(0L) * 100L)
                put("prizePoolPaise", prizePoolRupees.coerceAtLeast(0L) * 100L)
                put("maxSlots", maxSlots.coerceIn(2L, 100L))
                put("filledSlots", 0L)
                put("scheduleLabel", scheduleLabel.trim().ifBlank { "TBA" }.take(60))
                if (roomInfo.isNotBlank()) put("roomInfo", roomInfo.trim().take(120))
                if (rulesSummary.isNotBlank()) put("rulesSummary", rulesSummary.trim().take(400))
                put("createdBy", uid)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "tournaments")
            Result.failure(e)
        }
    }

    suspend fun adminPublishTournamentResult(
        tournamentId: String,
        winnerName: String,
        status: TournamentStatus,
        roomInfo: String
    ): Result<Unit> {
        return try {
            requireUserId()
            val updates = buildMap<String, Any> {
                put("status", status.name)
                put("winnerName", winnerName.trim().take(60))
                put("roomInfo", roomInfo.trim().take(120))
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("tournaments").document(tournamentId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "tournaments/$tournamentId")
            Result.failure(e)
        }
    }

    // ---- Chat (Team Group & Direct Messaging) ----
    fun observeChatRooms(userId: String): Flow<List<ChatRoom>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("chatRooms")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatRoom::class.java, estimate)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "chatRooms")
        )
    }

    fun observeMessages(roomId: String, userId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("chatRooms").document(roomId).collection("messages")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, estimate)
                        .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .logAndRethrow(uid, OperationType.LIST, "chatRooms/$roomId/messages")
        )
    }

    suspend fun getOrCreateDirectChat(other: PublicPlayerCard, self: PlayerProfile): Result<String> {
        return try {
            val uid = requireUserId()
            val sorted = listOf(uid, other.userId).sorted()
            val roomId = "dm_${sorted[0]}_${sorted[1]}"
            val ref = db.collection("chatRooms").document(roomId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "type" to "DIRECT",
                        "title" to other.displayName.take(60),
                        "memberUids" to sorted,
                        "lastMessageText" to "Direct chat opened.",
                        "lastSenderName" to self.displayName.take(50),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(roomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chatRooms")
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        room: ChatRoom,
        profile: PlayerProfile,
        text: String
    ): Result<Unit> {
        val cleanText = text.trim().take(1000)
        if (cleanText.isBlank()) return Result.failure(IllegalArgumentException("Message cannot be empty."))
        return try {
            val uid = requireUserId()
            val roomRef = db.collection("chatRooms").document(room.id)
            val msgRef = roomRef.collection("messages").document()
            val members = (room.memberUids + uid).distinct().take(12)
            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "roomId" to room.id,
                    "senderId" to uid,
                    "senderName" to profile.displayName.ifBlank { "Player" }.take(50),
                    "senderRole" to profile.mainRole,
                    "text" to cleanText,
                    "memberUids" to members,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                roomRef,
                mapOf(
                    "lastMessageText" to cleanText.take(500),
                    "lastSenderName" to profile.displayName.ifBlank { "Player" }.take(50),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "chatRooms/${room.id}/messages")
            Result.failure(e)
        }
    }

    // ---- Reports, Notifications, Leaderboard ----
    fun observeNotifications(): Flow<List<NotificationItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("notifications")
                .whereEqualTo("targetScope", "ALL")
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "notifications")
        )
    }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("leaderboard")
                .whereGreaterThanOrEqualTo("points", 0L)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, estimate)
                        .sortedByDescending { it.points }
                }
                .logAndRethrow(uid, OperationType.LIST, "leaderboard")
        )
    }

    fun observeReportsAdmin(): Flow<List<ReportItem>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reports")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReportItem::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "reports")
        )
    }

    suspend fun submitReport(
        reporterName: String,
        targetType: ReportTargetType,
        targetLabel: String,
        reason: String
    ): Result<Unit> {
        val cleanTarget = targetLabel.trim().take(80)
        val cleanReason = reason.trim().take(500)
        if (cleanTarget.isBlank()) return Result.failure(IllegalArgumentException("Specify who or what to report."))
        if (cleanReason.length < 5) return Result.failure(IllegalArgumentException("Provide at least 5 characters explaining the issue."))
        return try {
            val uid = requireUserId()
            db.collection("reports").document().set(
                mapOf(
                    "reporterId" to uid,
                    "reporterName" to reporterName.ifBlank { "Player" }.take(50),
                    "targetType" to targetType.name,
                    "targetLabel" to cleanTarget,
                    "reason" to cleanReason,
                    "status" to ReportStatus.OPEN.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reports")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateReportStatus(reportId: String, status: ReportStatus): Result<Unit> {
        return try {
            requireUserId()
            db.collection("reports").document(reportId)
                .update(
                    mapOf(
                        "status" to status.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "reports/$reportId")
            Result.failure(e)
        }
    }

    suspend fun adminPublishNotification(
        title: String,
        body: String,
        category: NotificationCategory
    ): Result<Unit> {
        val cleanTitle = title.trim().take(80)
        val cleanBody = body.trim().take(300)
        if (cleanTitle.length < 2 || cleanBody.length < 2) {
            return Result.failure(IllegalArgumentException("Title and message are required."))
        }
        return try {
            val uid = requireUserId()
            db.collection("notifications").document().set(
                mapOf(
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "category" to category.name,
                    "targetScope" to "ALL",
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun adminToggleBanPlayer(targetUid: String, banned: Boolean): Result<Unit> {
        return try {
            requireUserId()
            db.collection("users").document(targetUid)
                .update(mapOf("banned" to banned, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }
}
