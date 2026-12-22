package com.example.game.data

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
import java.util.UUID
import kotlin.random.Random

class OnlineRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Sign in with Google before accessing online multiplayer.")

    fun observeOpenRooms(): Flow<List<MatchRoomDto>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("match_rooms")
                .whereEqualTo("status", "WAITING")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchRoomDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, "match_rooms")
                    }
                    throw error
                }
        )
    }

    fun observeRoom(roomId: String): Flow<MatchRoomDto?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("match_rooms").document(roomId)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) null
                    else snap.toObject(MatchRoomDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, "match_rooms/$roomId")
                    }
                    throw error
                }
        )
    }

    fun observeRoomPlayers(roomId: String): Flow<List<RoomPlayerDto>> = flow {
        val uid = requireUserId()
        val path = "match_rooms/$roomId/players"
        emitAll(
            db.collection("match_rooms").document(roomId).collection("players")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RoomPlayerDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureCloudProfile(local: LocalProfileStats): Result<UserProfileDto> = try {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid)
        val snap = ref.get().await()
        if (snap.exists()) {
            val dto = snap.toObject(UserProfileDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfileDto(userId = uid, callsign = local.callsign)
            Result.success(dto)
        } else {
            val safeCallsign = local.callsign.trim().ifBlank { "OPERATOR" }.take(24).padEnd(2, 'X')
            val payload = mapOf(
                "userId" to uid,
                "callsign" to safeCallsign,
                "operatorId" to local.operatorId.ifBlank { "wraith" }.take(40),
                "level" to local.level.coerceIn(1, 500),
                "xp" to local.xp.coerceIn(0L, 100000000L),
                "kills" to local.kills.coerceIn(0, 10000000),
                "deaths" to local.deaths.coerceIn(0, 10000000),
                "wins" to local.wins.coerceIn(0, 10000000),
                "matchesPlayed" to local.matchesPlayed.coerceIn(0, 10000000),
                "activeLoadoutIndex" to local.activeLoadoutIndex.coerceIn(0, 4),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(
                UserProfileDto(
                    id = uid,
                    userId = uid,
                    callsign = safeCallsign,
                    operatorId = local.operatorId,
                    level = local.level.toLong(),
                    xp = local.xp,
                    kills = local.kills.toLong(),
                    deaths = local.deaths.toLong(),
                    wins = local.wins.toLong(),
                    matchesPlayed = local.matchesPlayed.toLong(),
                    activeLoadoutIndex = local.activeLoadoutIndex.toLong()
                )
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid ?: "none"}")
        Result.failure(e)
    }

    suspend fun syncProfileStats(local: LocalProfileStats): Result<Unit> = try {
        val uid = requireUserId()
        val ref = db.collection("users").document(uid)
        val snap = ref.get().await()
        if (!snap.exists()) {
            ensureCloudProfile(local).map { }
        } else {
            val safeCallsign = local.callsign.trim().ifBlank { "OPERATOR" }.take(24).padEnd(2, 'X')
            ref.update(
                mapOf(
                    "callsign" to safeCallsign,
                    "operatorId" to local.operatorId.take(40),
                    "level" to local.level.coerceIn(1, 500),
                    "xp" to local.xp.coerceIn(0L, 100000000L),
                    "kills" to local.kills.coerceIn(0, 10000000),
                    "deaths" to local.deaths.coerceIn(0, 10000000),
                    "wins" to local.wins.coerceIn(0, 10000000),
                    "matchesPlayed" to local.matchesPlayed.coerceIn(0, 10000000),
                    "activeLoadoutIndex" to local.activeLoadoutIndex.coerceIn(0, 4),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid ?: "none"}")
        Result.failure(e)
    }

    suspend fun syncLoadout(loadout: LoadoutState): Result<Unit> = try {
        val uid = requireUserId()
        val docId = "slot_${loadout.slotIndex.coerceIn(0, 4)}"
        val ref = db.collection("users").document(uid).collection("loadouts").document(docId)
        val existing = ref.get().await()
        if (!existing.exists()) {
            ref.set(
                mapOf(
                    "slotIndex" to loadout.slotIndex.coerceIn(0, 4),
                    "name" to loadout.name.ifBlank { "LOADOUT" }.take(32),
                    "primaryWeaponId" to loadout.primaryWeaponId.take(40),
                    "secondaryWeaponId" to loadout.secondaryWeaponId.take(40),
                    "muzzleId" to loadout.muzzleId.take(40),
                    "barrelId" to loadout.barrelId.take(40),
                    "opticId" to loadout.opticId.take(40),
                    "stockId" to loadout.stockId.take(40),
                    "underbarrelId" to loadout.underbarrelId.take(40),
                    "magazineId" to loadout.magazineId.take(40),
                    "perkId" to loadout.perkId.take(40),
                    "operatorId" to loadout.operatorId.take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.update(
                mapOf(
                    "slotIndex" to loadout.slotIndex.coerceIn(0, 4),
                    "name" to loadout.name.ifBlank { "LOADOUT" }.take(32),
                    "primaryWeaponId" to loadout.primaryWeaponId.take(40),
                    "secondaryWeaponId" to loadout.secondaryWeaponId.take(40),
                    "muzzleId" to loadout.muzzleId.take(40),
                    "barrelId" to loadout.barrelId.take(40),
                    "opticId" to loadout.opticId.take(40),
                    "stockId" to loadout.stockId.take(40),
                    "underbarrelId" to loadout.underbarrelId.take(40),
                    "magazineId" to loadout.magazineId.take(40),
                    "perkId" to loadout.perkId.take(40),
                    "operatorId" to loadout.operatorId.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid ?: "none"}/loadouts")
        Result.failure(e)
    }

    suspend fun loadCloudLoadouts(): Result<List<LoadoutState>> = try {
        val uid = requireUserId()
        val snap = db.collection("users").document(uid).collection("loadouts").get().await()
        val list = snap.toObjects(LoadoutDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .map { it.toLoadoutState() }
        Result.success(list)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "users/${auth.currentUser?.uid ?: "none"}/loadouts")
        Result.failure(e)
    }

    suspend fun createRoom(
        roomName: String,
        mapId: String,
        mode: GameMode,
        maxPlayers: Int,
        fillBots: Boolean,
        callsign: String,
        loadout: LoadoutState
    ): Result<MatchRoomDto> = try {
        val uid = requireUserId()
        val roomId = "room_" + UUID.randomUUID().toString().replace("-", "").take(12)
        val roomCode = generateRoomCode()
        val cleanName = roomName.trim().ifBlank { "ZERO BREACH OPS" }.take(48).padEnd(2, 'X')
        val clampedMax = maxPlayers.coerceIn(2, 8)
        val roomRef = db.collection("match_rooms").document(roomId)
        val payload = mapOf(
            "hostId" to uid,
            "roomCode" to roomCode,
            "roomName" to cleanName,
            "mapId" to if (mapId == "overpass") "overpass" else "killhouse",
            "mode" to mode.name,
            "status" to "WAITING",
            "maxPlayers" to clampedMax,
            "memberUids" to listOf(uid),
            "redScore" to 0,
            "blueScore" to 0,
            "scoreLimit" to mode.defaultScoreLimit.coerceIn(5, 200),
            "fillBots" to fillBots,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        roomRef.set(payload).await()

        val playerPayload = buildPlayerPayload(
            uid = uid,
            callsign = callsign,
            team = "BLUE",
            loadout = loadout,
            memberUids = listOf(uid),
            ready = true
        )
        roomRef.collection("players").document(uid).set(playerPayload).await()

        Result.success(
            MatchRoomDto(
                id = roomId,
                hostId = uid,
                roomCode = roomCode,
                roomName = cleanName,
                mapId = if (mapId == "overpass") "overpass" else "killhouse",
                mode = mode.name,
                status = "WAITING",
                maxPlayers = clampedMax.toLong(),
                memberUids = listOf(uid),
                scoreLimit = mode.defaultScoreLimit.toLong(),
                fillBots = fillBots
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "match_rooms")
        Result.failure(e)
    }

    suspend fun joinRoomByCode(
        code: String,
        callsign: String,
        loadout: LoadoutState
    ): Result<MatchRoomDto> = try {
        val uid = requireUserId()
        val normalized = code.trim().uppercase()
        val snap = db.collection("match_rooms")
            .whereEqualTo("status", "WAITING")
            .get()
            .await()
        val room = snap.toObjects(MatchRoomDto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .firstOrNull { it.roomCode.equals(normalized, ignoreCase = true) }
            ?: return Result.failure(IllegalArgumentException("No waiting room found for code $normalized"))
        joinRoom(room, callsign, loadout)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "match_rooms")
        Result.failure(e)
    }

    suspend fun joinRoom(
        room: MatchRoomDto,
        callsign: String,
        loadout: LoadoutState
    ): Result<MatchRoomDto> = try {
        val uid = requireUserId()
        if (room.memberUids.size >= room.maxPlayers.toInt() && uid !in room.memberUids) {
            return Result.failure(IllegalStateException("Room is full"))
        }
        val roomRef = db.collection("match_rooms").document(room.id)
        val updatedMembers = (room.memberUids + uid).distinct()
        if (uid !in room.memberUids) {
            roomRef.update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        val team = if (updatedMembers.indexOf(uid) % 2 == 0) "BLUE" else "RED"
        roomRef.collection("players").document(uid).set(
            buildPlayerPayload(uid, callsign, team, loadout, updatedMembers, ready = true)
        ).await()

        // Propagate updated memberUids to existing players so every member can read all room transforms
        for (memberId in room.memberUids) {
            if (memberId != uid) {
                try {
                    roomRef.collection("players").document(memberId).update(
                        mapOf(
                            "memberUids" to updatedMembers,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (_: Exception) {
                    // Best effort sync for peer doc if already left
                }
            }
        }
        Result.success(room.copy(memberUids = updatedMembers))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "match_rooms/${room.id}")
        Result.failure(e)
    }

    suspend fun leaveRoom(room: MatchRoomDto): Result<Unit> = try {
        val uid = requireUserId()
        val roomRef = db.collection("match_rooms").document(room.id)
        if (room.hostId == uid && room.memberUids.size <= 1) {
            try {
                roomRef.collection("players").document(uid).delete().await()
            } catch (_: Exception) {}
            roomRef.delete().await()
        } else {
            val remaining = room.memberUids.filter { it != uid }
            if (remaining.isNotEmpty()) {
                roomRef.update(
                    mapOf(
                        "memberUids" to remaining,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            try {
                roomRef.collection("players").document(uid).delete().await()
            } catch (_: Exception) {}
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "match_rooms/${room.id}")
        Result.failure(e)
    }

    suspend fun startRoomMatch(roomId: String): Result<Unit> = try {
        requireUserId()
        db.collection("match_rooms").document(roomId).update(
            mapOf(
                "status" to "IN_PROGRESS",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "match_rooms/$roomId")
        Result.failure(e)
    }

    suspend fun pushLocalPlayerState(
        roomId: String,
        memberUids: List<String>,
        team: String,
        callsign: String,
        loadout: LoadoutState,
        posX: Float,
        posY: Float,
        posZ: Float,
        yaw: Float,
        pitch: Float,
        health: Int,
        kills: Int,
        deaths: Int,
        alive: Boolean,
        crouching: Boolean,
        sprinting: Boolean,
        shooting: Boolean
    ): Result<Unit> = try {
        val uid = requireUserId()
        val ref = db.collection("match_rooms").document(roomId).collection("players").document(uid)
        val safeMembers = (memberUids + uid).distinct().take(8)
        ref.update(
            mapOf(
                "callsign" to callsign.trim().ifBlank { "OPERATOR" }.take(24).padEnd(2, 'X'),
                "team" to if (team == "RED") "RED" else "BLUE",
                "operatorId" to loadout.operatorId.take(40),
                "weaponId" to loadout.primaryWeaponId.take(40),
                "muzzleId" to loadout.muzzleId.take(40),
                "opticId" to loadout.opticId.take(40),
                "posX" to posX.toDouble().coerceIn(-199.0, 199.0),
                "posY" to posY.toDouble().coerceIn(-49.0, 99.0),
                "posZ" to posZ.toDouble().coerceIn(-199.0, 199.0),
                "yaw" to yaw.toDouble().coerceIn(-999.0, 999.0),
                "pitch" to pitch.toDouble().coerceIn(-3.4, 3.4),
                "health" to health.coerceIn(0, 100),
                "kills" to kills.coerceIn(0, 500),
                "deaths" to deaths.coerceIn(0, 500),
                "alive" to alive,
                "crouching" to crouching,
                "sprinting" to sprinting,
                "shooting" to shooting,
                "memberUids" to safeMembers,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "match_rooms/$roomId/players/${auth.currentUser?.uid ?: "none"}")
        Result.failure(e)
    }

    suspend fun pushMatchScore(
        roomId: String,
        redScore: Int,
        blueScore: Int,
        finished: Boolean
    ): Result<Unit> = try {
        requireUserId()
        val payload = mutableMapOf<String, Any>(
            "redScore" to redScore.coerceIn(0, 500),
            "blueScore" to blueScore.coerceIn(0, 500),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (finished) payload["status"] = "FINISHED"
        db.collection("match_rooms").document(roomId).update(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "match_rooms/$roomId")
        Result.failure(e)
    }

    private fun buildPlayerPayload(
        uid: String,
        callsign: String,
        team: String,
        loadout: LoadoutState,
        memberUids: List<String>,
        ready: Boolean
    ): Map<String, Any> = mapOf(
        "playerId" to uid,
        "callsign" to callsign.trim().ifBlank { "OPERATOR" }.take(24).padEnd(2, 'X'),
        "team" to team,
        "operatorId" to loadout.operatorId.take(40),
        "weaponId" to loadout.primaryWeaponId.take(40),
        "muzzleId" to loadout.muzzleId.take(40),
        "opticId" to loadout.opticId.take(40),
        "posX" to if (team == "BLUE") -18.0 else 18.0,
        "posY" to 0.0,
        "posZ" to 0.0,
        "yaw" to if (team == "BLUE") 1.57 else -1.57,
        "pitch" to 0.0,
        "health" to 100,
        "kills" to 0,
        "deaths" to 0,
        "alive" to true,
        "crouching" to false,
        "sprinting" to false,
        "shooting" to false,
        "ready" to ready,
        "memberUids" to memberUids.distinct().take(8),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }
}
