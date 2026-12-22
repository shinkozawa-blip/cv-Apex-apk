package com.example.game.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class GameMode(val label: String, val shortLabel: String, val defaultScoreLimit: Int) {
    TDM("Team Deathmatch", "TDM", 30),
    FFA("Free-For-All", "FFA", 20),
    HARDPOINT("Hardpoint", "HP", 60)
}

enum class BotDifficulty(val label: String, val reactionMs: Long, val accuracy: Float, val fireBurstRate: Float) {
    RECRUIT("Recruit", 760L, 0.24f, 0.45f),
    REGULAR("Regular", 500L, 0.36f, 0.62f),
    VETERAN("Veteran", 310L, 0.50f, 0.78f),
    LEGENDARY("Legendary", 190L, 0.64f, 0.92f)
}

enum class GraphicsQuality(val label: String, val maxParticles: Int, val resolutionScale: Float, val fogDetail: Float, val tracerDensity: Float) {
    LOW("Low", 24, 0.68f, 0.75f, 0.5f),
    MEDIUM("Medium", 48, 0.82f, 0.90f, 0.75f),
    HIGH("High", 80, 0.94f, 1.0f, 1.0f),
    ULTRA("Ultra", 120, 1.0f, 1.15f, 1.0f)
}

enum class FiringMode(val label: String) {
    SIMPLE("Simple (Auto-Fire)"),
    ADVANCED("Advanced (Manual)")
}

enum class WeaponClass(val label: String) {
    ASSAULT("Assault Rifle"),
    SMG("SMG"),
    SNIPER("Sniper Rifle"),
    SHOTGUN("Shotgun"),
    PISTOL("Sidearm")
}

enum class AttachmentSlot(val label: String) {
    MUZZLE("Muzzle"),
    BARREL("Barrel"),
    OPTIC("Optic"),
    STOCK("Stock"),
    UNDERBARREL("Underbarrel"),
    MAGAZINE("Magazine"),
    PERK("Perk")
}

data class AttachmentDef(
    val id: String,
    val slot: AttachmentSlot,
    val name: String,
    val shortCode: String,
    val description: String,
    val damageBonus: Float = 0f,
    val fireRateBonus: Float = 0f,
    val accuracyBonus: Float = 0f,
    val mobilityBonus: Float = 0f,
    val rangeBonus: Float = 0f,
    val controlBonus: Float = 0f,
    val magMultiplier: Float = 1f,
    val reloadMultiplier: Float = 1f,
    val adsMultiplier: Float = 1f,
    val recoilMultiplier: Float = 1f,
    val spreadMultiplier: Float = 1f,
    val suppressed: Boolean = false,
    val hasLaser: Boolean = false,
    val zoomFov: Float = 0f
)

data class WeaponDef(
    val id: String,
    val name: String,
    val weaponClass: WeaponClass,
    val damage: Float,
    val fireRateRpm: Int,
    val magSize: Int,
    val reserveMags: Int,
    val reloadSeconds: Float,
    val adsSeconds: Float,
    val rangeMeters: Float,
    val baseSpread: Float,
    val adsSpread: Float,
    val recoilPitch: Float,
    val recoilYaw: Float,
    val mobilitySpeed: Float,
    val pellets: Int = 1,
    val isAuto: Boolean = true,
    val isPrimary: Boolean = true,
    val bodyColorHex: Long = 0xFF282D35,
    val accentColorHex: Long = 0xFFD4A039
)

data class ComputedWeaponStats(
    val damage: Float,
    val fireRateRpm: Int,
    val magSize: Int,
    val reserveAmmo: Int,
    val reloadSeconds: Float,
    val adsSeconds: Float,
    val rangeMeters: Float,
    val baseSpread: Float,
    val adsSpread: Float,
    val recoilPitch: Float,
    val recoilYaw: Float,
    val mobilitySpeed: Float,
    val suppressed: Boolean,
    val hasLaser: Boolean,
    val adsFov: Float,
    val statDamage: Int,
    val statFireRate: Int,
    val statAccuracy: Int,
    val statMobility: Int,
    val statRange: Int,
    val statControl: Int
)

data class OperatorDef(
    val id: String,
    val name: String,
    val role: String,
    val uniformColor: FloatArray,
    val vestColor: FloatArray,
    val helmetColor: FloatArray,
    val accentColor: FloatArray,
    val visorColor: FloatArray,
    val skinColor: FloatArray,
    val camoTint: Int
) {
    override fun equals(other: Any?): Boolean = other is OperatorDef && id == other.id
    override fun hashCode(): Int = id.hashCode()
}

data class MapDef(
    val id: String,
    val name: String,
    val subtitle: String,
    val sizeMeters: Float,
    val fogColor: FloatArray,
    val skyTopColor: FloatArray,
    val skyHorizonColor: FloatArray,
    val sunDir: FloatArray,
    val sunColor: FloatArray,
    val ambientColor: FloatArray
) {
    override fun equals(other: Any?): Boolean = other is MapDef && id == other.id
    override fun hashCode(): Int = id.hashCode()
}

data class LoadoutState(
    val slotIndex: Int = 0,
    val name: String = "TACTICAL ALPHA",
    val primaryWeaponId: String = "m4a1",
    val secondaryWeaponId: String = "glock19",
    val muzzleId: String = "none_muzzle",
    val barrelId: String = "std_barrel",
    val opticId: String = "iron_sights",
    val stockId: String = "std_stock",
    val underbarrelId: String = "none_under",
    val magazineId: String = "std_mag",
    val perkId: String = "none_perk",
    val operatorId: String = "wraith"
) {
    fun attachmentFor(slot: AttachmentSlot): String = when (slot) {
        AttachmentSlot.MUZZLE -> muzzleId
        AttachmentSlot.BARREL -> barrelId
        AttachmentSlot.OPTIC -> opticId
        AttachmentSlot.STOCK -> stockId
        AttachmentSlot.UNDERBARREL -> underbarrelId
        AttachmentSlot.MAGAZINE -> magazineId
        AttachmentSlot.PERK -> perkId
    }

    fun withAttachment(slot: AttachmentSlot, attachmentId: String): LoadoutState = when (slot) {
        AttachmentSlot.MUZZLE -> copy(muzzleId = attachmentId)
        AttachmentSlot.BARREL -> copy(barrelId = attachmentId)
        AttachmentSlot.OPTIC -> copy(opticId = attachmentId)
        AttachmentSlot.STOCK -> copy(stockId = attachmentId)
        AttachmentSlot.UNDERBARREL -> copy(underbarrelId = attachmentId)
        AttachmentSlot.MAGAZINE -> copy(magazineId = attachmentId)
        AttachmentSlot.PERK -> copy(perkId = attachmentId)
    }
}

data class HudControlTransform(
    val xFraction: Float,
    val yFraction: Float,
    val scale: Float = 1.0f
)

data class GameSettings(
    val firingMode: FiringMode = FiringMode.ADVANCED,
    val aimSensitivity: Float = 1.0f,
    val adsSensitivity: Float = 0.72f,
    val sniperSensitivity: Float = 0.45f,
    val gyroscopeEnabled: Boolean = false,
    val gyroSensitivity: Float = 1.0f,
    val aimAssistEnabled: Boolean = true,
    val invertYAxis: Boolean = false,
    val leftHandedFire: Boolean = false,
    val autoSprint: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val targetFps: Int = 60,
    val fieldOfView: Float = 72f,
    val dynamicMuzzleFlash: Boolean = true,
    val screenShake: Boolean = true,
    val showDamageNumbers: Boolean = true,
    val masterVolume: Float = 0.85f,
    val sfxVolume: Float = 0.90f,
    val ambientVolume: Float = 0.35f,
    val hapticsEnabled: Boolean = true,
    val showFpsCounter: Boolean = true,
    val showKillfeed: Boolean = true,
    val fireBtnPos: HudControlTransform = HudControlTransform(0.84f, 0.72f, 1.0f),
    val adsBtnPos: HudControlTransform = HudControlTransform(0.92f, 0.49f, 1.0f),
    val reloadBtnPos: HudControlTransform = HudControlTransform(0.75f, 0.84f, 1.0f),
    val jumpBtnPos: HudControlTransform = HudControlTransform(0.93f, 0.69f, 1.0f),
    val crouchBtnPos: HudControlTransform = HudControlTransform(0.84f, 0.90f, 1.0f),
    val grenadeBtnPos: HudControlTransform = HudControlTransform(0.72f, 0.63f, 0.95f)
)

@Keep
@IgnoreExtraProperties
data class UserProfileDto(
    @DocumentId val id: String = "",
    val userId: String = "",
    val callsign: String = "OPERATOR",
    val operatorId: String = "wraith",
    val level: Long = 1L,
    val xp: Long = 0L,
    val kills: Long = 0L,
    val deaths: Long = 0L,
    val wins: Long = 0L,
    val matchesPlayed: Long = 0L,
    val activeLoadoutIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LoadoutDto(
    @DocumentId val id: String = "",
    val slotIndex: Long = 0L,
    val name: String = "TACTICAL ALPHA",
    val primaryWeaponId: String = "m4a1",
    val secondaryWeaponId: String = "glock19",
    val muzzleId: String = "none_muzzle",
    val barrelId: String = "std_barrel",
    val opticId: String = "iron_sights",
    val stockId: String = "std_stock",
    val underbarrelId: String = "none_under",
    val magazineId: String = "std_mag",
    val perkId: String = "none_perk",
    val operatorId: String = "wraith",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toLoadoutState(): LoadoutState = LoadoutState(
        slotIndex = slotIndex.toInt().coerceIn(0, 4),
        name = name,
        primaryWeaponId = primaryWeaponId,
        secondaryWeaponId = secondaryWeaponId,
        muzzleId = muzzleId,
        barrelId = barrelId,
        opticId = opticId,
        stockId = stockId,
        underbarrelId = underbarrelId,
        magazineId = magazineId,
        perkId = perkId,
        operatorId = operatorId
    )
}

@Keep
@IgnoreExtraProperties
data class MatchRoomDto(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val roomCode: String = "",
    val roomName: String = "",
    val mapId: String = "killhouse",
    val mode: String = "TDM",
    val status: String = "WAITING",
    val maxPlayers: Long = 6L,
    val memberUids: List<String> = emptyList(),
    val redScore: Long = 0L,
    val blueScore: Long = 0L,
    val scoreLimit: Long = 30L,
    val fillBots: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomPlayerDto(
    @DocumentId val id: String = "",
    val playerId: String = "",
    val callsign: String = "OPERATOR",
    val team: String = "BLUE",
    val operatorId: String = "wraith",
    val weaponId: String = "m4a1",
    val muzzleId: String = "none_muzzle",
    val opticId: String = "iron_sights",
    val posX: Double = 0.0,
    val posY: Double = 0.0,
    val posZ: Double = 0.0,
    val yaw: Double = 0.0,
    val pitch: Double = 0.0,
    val health: Long = 100L,
    val kills: Long = 0L,
    val deaths: Long = 0L,
    val alive: Boolean = true,
    val crouching: Boolean = false,
    val sprinting: Boolean = false,
    val shooting: Boolean = false,
    val ready: Boolean = false,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)
