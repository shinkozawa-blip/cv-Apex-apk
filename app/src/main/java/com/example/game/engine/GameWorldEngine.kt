package com.example.game.engine

import com.example.game.audio.SoundEngine
import com.example.game.data.BotDifficulty
import com.example.game.data.ComputedWeaponStats
import com.example.game.data.FiringMode
import com.example.game.data.GameCatalog
import com.example.game.data.GameMode
import com.example.game.data.GameSettings
import com.example.game.data.LoadoutState
import com.example.game.data.RoomPlayerDto
import com.example.game.data.WeaponDef
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class CombatTeam { BLUE, RED }

data class KillFeedEntry(
    val id: Long,
    val killer: String,
    val victim: String,
    val weaponName: String,
    val headshot: Boolean,
    val isPlayerKiller: Boolean,
    val isPlayerVictim: Boolean,
    val ageSec: Float = 0f
)

data class DamageIndicator(
    val angleRad: Float,
    var timer: Float
)

data class FloatingDamage(
    val text: String,
    val headshot: Boolean,
    val xFrac: Float,
    val yFrac: Float,
    val timer: Float
)

data class TracerVfx(
    var x0: Float, var y0: Float, var z0: Float,
    var x1: Float, var y1: Float, var z1: Float,
    var life: Float,
    var maxLife: Float,
    var r: Float, var g: Float, var b: Float
)

data class ParticleVfx(
    var x: Float, var y: Float, var z: Float,
    var vx: Float, var vy: Float, var vz: Float,
    var size: Float,
    var life: Float,
    var maxLife: Float,
    var r: Float, var g: Float, var b: Float,
    var gravity: Float = 9.8f
)

data class GrenadeEntity(
    var x: Float, var y: Float, var z: Float,
    var vx: Float, var vy: Float, var vz: Float,
    var fuse: Float,
    val ownerIsPlayer: Boolean,
    val ownerTeam: CombatTeam,
    val ownerCallsign: String
)

class Combatant(
    val id: String,
    var callsign: String,
    val isBot: Boolean,
    var team: CombatTeam,
    var operatorId: String,
    var weaponId: String,
    var x: Float,
    var y: Float,
    var z: Float,
    var yaw: Float,
    var pitch: Float = 0f,
    var health: Int = 100,
    var alive: Boolean = true,
    var kills: Int = 0,
    var deaths: Int = 0
) {
    // Smooth interpolation targets for online remote players
    var targetX: Float = x
    var targetY: Float = y
    var targetZ: Float = z
    var targetYaw: Float = yaw
    var targetPitch: Float = pitch

    // Animation & action states
    var speed: Float = 0f
    var animCycle: Float = Random.nextFloat() * 6.28f
    var crouching: Boolean = false
    var sprinting: Boolean = false
    var firingTimer: Float = 0f
    var hitFlinch: Float = 0f
    var reloadTimer: Float = 0f
    var deathTimer: Float = 0f
    var respawnTimer: Float = 0f

    // AI state
    var waypointIdx: Int = Random.nextInt(9)
    var aiFireCooldown: Float = 0.5f
    var aiStrafeDir: Float = if (Random.nextBoolean()) 1f else -1f
    var aiStrafeTimer: Float = 1.5f
    var aiReactionTimer: Float = 0f
    var aiTargetVisible: Boolean = false
    var aiMagAmmo: Int = 25
}

data class HudPlayerDot(
    val xFrac: Float,
    val zFrac: Float,
    val isAlly: Boolean,
    val isFiring: Boolean,
    val yaw: Float
)

data class HudSnapshot(
    val health: Int = 100,
    val alive: Boolean = true,
    val respawnSeconds: Float = 0f,
    val ammoInMag: Int = 30,
    val maxMag: Int = 30,
    val reserveAmmo: Int = 120,
    val weaponName: String = "M4A1 TACTICAL",
    val isPrimary: Boolean = true,
    val grenades: Int = 2,
    val reloading: Boolean = false,
    val reloadProgress: Float = 0f,
    val adsBlend: Float = 0f,
    val showScopeOverlay: Boolean = false,
    val scopeMagnification: String = "6X",
    val blueScore: Int = 0,
    val redScore: Int = 0,
    val scoreLimit: Int = 30,
    val timeRemainingSec: Int = 240,
    val kills: Int = 0,
    val deaths: Int = 0,
    val streakBanner: String = "",
    val hitmarkerAlpha: Float = 0f,
    val hitmarkerCrit: Boolean = false,
    val crosshairSpread: Float = 1f,
    val damageFlashAlpha: Float = 0f,
    val damageIndicators: List<DamageIndicator> = emptyList(),
    val killFeed: List<KillFeedEntry> = emptyList(),
    val floatingDamage: List<FloatingDamage> = emptyList(),
    val playerXFrac: Float = 0.5f,
    val playerZFrac: Float = 0.5f,
    val playerYaw: Float = 0f,
    val minimapDots: List<HudPlayerDot> = emptyList(),
    val hardpointXFrac: Float = 0.5f,
    val hardpointZFrac: Float = 0.5f,
    val hardpointActive: Boolean = false,
    val hardpointHolder: String = "",
    val fps: Int = 60,
    val matchEnded: Boolean = false,
    val victory: Boolean = false,
    val sprinting: Boolean = false,
    val crouching: Boolean = false,
    val targetOnCrosshair: Boolean = false,
    val targetName: String = "",
    val xpEarned: Long = 0L,
    val scoreboard: List<ScoreboardRow> = emptyList()
)

data class ScoreboardRow(
    val callsign: String,
    val team: CombatTeam,
    val kills: Int,
    val deaths: Int,
    val isPlayer: Boolean,
    val isBot: Boolean
)

/**
 * Real-time thread-safe FPS game simulation engine driving physics, combat, AI bots,
 * online remote player interpolation, grenades, tracers, particles, and HUD snapshots.
 */
class GameWorldEngine(
    val mapId: String,
    val mode: GameMode,
    val difficulty: BotDifficulty,
    val isOnline: Boolean,
    val localPlayerId: String,
    val localCallsign: String,
    val localTeam: CombatTeam,
    val loadout: LoadoutState,
    private val soundEngine: SoundEngine,
    private val fillBots: Boolean = true,
    private val scoreLimitOverride: Int? = null
) {
    val arena: ArenaData = ArenaBuilder.build(mapId)
    val mapDef = GameCatalog.mapById(mapId)
    val scoreLimit: Int = scoreLimitOverride ?: mode.defaultScoreLimit

    @Volatile var settings: GameSettings = GameSettings()
    @Volatile var paused: Boolean = false

    // Input state written by Compose touch overlay (volatile/atomic friendly)
    @Volatile var moveInputX: Float = 0f
    @Volatile var moveInputY: Float = 0f
    @Volatile var firePressed: Boolean = false
    @Volatile var adsPressed: Boolean = false
    @Volatile var crouchToggle: Boolean = false
    @Volatile var jumpRequested: Boolean = false
    @Volatile var reloadRequested: Boolean = false
    @Volatile var swapRequested: Boolean = false
    @Volatile var inspectRequested: Boolean = false
    @Volatile var grenadeRequested: Boolean = false

    private val lock = Any()
    private var pendingLookYaw = 0f
    private var pendingLookPitch = 0f

    // Player physical state
    var playerX = 0f
    var playerY = 0f
    var playerZ = 0f
    var playerVy = 0f
    var playerYaw = 0f
    var playerPitch = 0f
    var playerGrounded = true
    var playerHealth = 100
    var playerAlive = true
    var playerRespawnTimer = 0f
    var playerKills = 0
    var playerDeaths = 0
    var currentStreak = 0
    var grenadesLeft = 2

    // Weapon state
    var usingPrimary = true
    var activeWeapon: WeaponDef = GameCatalog.weaponById(loadout.primaryWeaponId)
    var activeStats: ComputedWeaponStats = GameCatalog.computeStats(activeWeapon, loadout, applyAttachments = true)
    var primaryMagAmmo = activeStats.magSize
    var primaryReserveAmmo = activeStats.reserveAmmo
    private val secWeapon = GameCatalog.weaponById(loadout.secondaryWeaponId)
    private val secStats = GameCatalog.computeStats(secWeapon, loadout, applyAttachments = false)
    var secondaryMagAmmo = secStats.magSize
    var secondaryReserveAmmo = secStats.reserveAmmo

    var fireCooldown = 0f
    var reloadTimer = 0f
    var reloadDuration = 1.9f
    private var reloadMidPlayed = false
    var adsBlend = 0f
    var walkBobTime = 0f
    var slideTimer = 0f
    var slideDirX = 0f
    var slideDirZ = 0f
    var eyeHeight = 1.66f
    var weaponKick = 0f
    var weaponClimb = 0f
    var cameraShake = 0f
    var muzzleFlashTimer = 0f
    var swapAnimTimer = 0f
    var inspectTimer = 0f
    var stepTimer = 0f
    var regenDelay = 0f
    var isPlayerSprinting = false
    var isPlayerShootingPulse = false
    private var shootingPulseTimer = 0f

    // Feedback & VFX
    var blueScore = 0
    var redScore = 0
    var timeRemaining = 240f
    var matchEnded = false
    var victory = false
    var hitmarkerAlpha = 0f
    var hitmarkerCrit = false
    var damageFlashAlpha = 0f
    var streakBanner = ""
    var streakBannerTimer = 0f
    private var nextFeedId = 1L
    private var lastFpsSample = 60

    val combatants = ArrayList<Combatant>()
    val tracers = ArrayList<TracerVfx>(48)
    val particles = ArrayList<ParticleVfx>(140)
    val grenades = ArrayList<GrenadeEntity>(8)
    private val killFeed = ArrayList<KillFeedEntry>(6)
    private val damageIndicators = ArrayList<DamageIndicator>(6)
    private val floatingDamage = ArrayList<FloatingDamage>(8)

    // Hardpoint state
    var hardpointIdx = 0
    private var hardpointTimer = 35f
    private var hardpointTick = 0f
    var hardpointHolder = ""

    // Online callback for score pushing
    var onLocalKillScored: ((red: Int, blue: Int, finished: Boolean) -> Unit)? = null
    var onMatchComplete: ((kills: Int, deaths: Int, won: Boolean, xp: Long) -> Unit)? = null
    private var completionNotified = false

    init {
        spawnLocalPlayer(initial = true)
        if (!isOnline || fillBots) {
            populateBots()
        }
    }

    fun addLookDelta(dYaw: Float, dPitch: Float) {
        synchronized(lock) {
            pendingLookYaw += dYaw
            pendingLookPitch += dPitch
        }
    }

    fun updateRemotePlayers(peers: List<RoomPlayerDto>) {
        synchronized(lock) {
            val activeIds = peers.map { it.playerId }.toSet()
            // Remove disconnected human peers
            combatants.removeAll { !it.isBot && it.id !in activeIds }

            for (p in peers) {
                if (p.playerId == localPlayerId) continue
                val existing = combatants.firstOrNull { it.id == p.playerId }
                val teamEnum = if (p.team == "RED") CombatTeam.RED else CombatTeam.BLUE
                if (existing == null) {
                    combatants += Combatant(
                        id = p.playerId,
                        callsign = p.callsign,
                        isBot = false,
                        team = teamEnum,
                        operatorId = p.operatorId,
                        weaponId = p.weaponId,
                        x = p.posX.toFloat(),
                        y = p.posY.toFloat(),
                        z = p.posZ.toFloat(),
                        yaw = p.yaw.toFloat(),
                        pitch = p.pitch.toFloat(),
                        health = p.health.toInt(),
                        alive = p.alive,
                        kills = p.kills.toInt(),
                        deaths = p.deaths.toInt()
                    )
                } else {
                    existing.callsign = p.callsign
                    existing.team = teamEnum
                    existing.operatorId = p.operatorId
                    existing.weaponId = p.weaponId
                    existing.targetX = p.posX.toFloat()
                    existing.targetY = p.posY.toFloat()
                    existing.targetZ = p.posZ.toFloat()
                    existing.targetYaw = p.yaw.toFloat()
                    existing.targetPitch = p.pitch.toFloat()
                    existing.crouching = p.crouching
                    existing.sprinting = p.sprinting
                    existing.kills = p.kills.toInt()
                    existing.deaths = p.deaths.toInt()
                    if (p.shooting && existing.firingTimer <= 0f) existing.firingTimer = 0.14f
                    if (existing.alive && !p.alive) existing.deathTimer = 0.01f
                    existing.alive = p.alive
                    existing.health = p.health.toInt()
                }
            }
        }
    }

    fun applyRemoteScores(red: Int, blue: Int, finished: Boolean) {
        synchronized(lock) {
            if (red > redScore) redScore = red
            if (blue > blueScore) blueScore = blue
            if (finished && !matchEnded) {
                endMatch()
            }
        }
    }

    fun step(rawDt: Float, measuredFps: Int) {
        lastFpsSample = measuredFps
        if (paused) return
        val dt = rawDt.coerceIn(0.001f, 0.05f)

        synchronized(lock) {
            if (matchEnded) {
                updateVfx(dt)
                return
            }

            timeRemaining -= dt
            if (timeRemaining <= 0f) {
                timeRemaining = 0f
                endMatch()
                return
            }

            updatePlayer(dt)
            updateCombatants(dt)
            updateGrenades(dt)
            updateHardpoint(dt)
            updateVfx(dt)
            updateFeedback(dt)
        }
    }

    private fun spawnLocalPlayer(initial: Boolean) {
        val spawns = if (localTeam == CombatTeam.BLUE) arena.blueSpawns else arena.redSpawns
        val s = spawns[Random.nextInt(spawns.size)]
        playerX = s.x + (Random.nextFloat() - 0.5f) * 1.4f
        playerY = 0f
        playerZ = s.z + (Random.nextFloat() - 0.5f) * 1.4f
        playerYaw = atan2(-playerX, -playerZ) // Face arena center
        playerPitch = 0f
        playerVy = 0f
        playerGrounded = true
        playerHealth = 100
        playerAlive = true
        playerRespawnTimer = 0f
        grenadesLeft = 2
        regenDelay = 0f
        primaryMagAmmo = GameCatalog.computeStats(GameCatalog.weaponById(loadout.primaryWeaponId), loadout, true).magSize
        primaryReserveAmmo = GameCatalog.computeStats(GameCatalog.weaponById(loadout.primaryWeaponId), loadout, true).reserveAmmo
        secondaryMagAmmo = secStats.magSize
        secondaryReserveAmmo = secStats.reserveAmmo
        reloadTimer = 0f
        if (!initial) {
            currentStreak = 0
            swapAnimTimer = 0.25f
        }
    }

    private fun populateBots() {
        val names = GameCatalog.botCallsigns.shuffled()
        var nameIdx = 0
        val ops = GameCatalog.operators
        val weapons = listOf("m4a1", "ak47", "mp5k", "vector", "m870", "m24")

        val allyCount = if (mode == GameMode.FFA) 0 else if (isOnline) 1 else 3
        val enemyCount = if (mode == GameMode.FFA) 6 else if (isOnline) 2 else 4

        for (i in 0 until allyCount) {
            val sp = arena.blueSpawns[i % arena.blueSpawns.size]
            val op = ops[(i + 1) % ops.size]
            combatants += Combatant(
                id = "bot_ally_$i",
                callsign = names[nameIdx++ % names.size],
                isBot = true,
                team = localTeam,
                operatorId = op.id,
                weaponId = weapons[i % weapons.size],
                x = sp.x + (i * 0.8f - 1f),
                y = 0f,
                z = sp.z,
                yaw = atan2(-sp.x, -sp.z)
            )
        }

        val enemyTeam = if (localTeam == CombatTeam.BLUE) CombatTeam.RED else CombatTeam.BLUE
        for (i in 0 until enemyCount) {
            val sp = arena.redSpawns[i % arena.redSpawns.size]
            val op = ops[(i + 2) % ops.size]
            combatants += Combatant(
                id = "bot_enemy_$i",
                callsign = names[nameIdx++ % names.size],
                isBot = true,
                team = enemyTeam,
                operatorId = op.id,
                weaponId = weapons[(i + 1) % weapons.size],
                x = sp.x - (i * 0.7f - 1f),
                y = 0f,
                z = sp.z,
                yaw = atan2(-sp.x, -sp.z)
            )
        }
    }

    private fun updatePlayer(dt: Float) {
        if (!playerAlive) {
            playerRespawnTimer -= dt
            eyeHeight = (eyeHeight - dt * 1.4f).coerceAtLeast(0.42f)
            if (playerRespawnTimer <= 0f) {
                spawnLocalPlayer(initial = false)
            }
            return
        }

        // Apply touch & gyro look deltas
        val dYaw = pendingLookYaw
        val dPitch = pendingLookPitch
        pendingLookYaw = 0f
        pendingLookPitch = 0f

        val sensScale = if (adsBlend > 0.5f) {
            if (activeWeapon.id == "m24" || loadout.opticId == "sniper_scope") settings.sniperSensitivity
            else settings.adsSensitivity
        } else {
            settings.aimSensitivity
        }
        playerYaw += dYaw * sensScale
        val ySign = if (settings.invertYAxis) -1f else 1f
        playerPitch = (playerPitch + dPitch * sensScale * ySign).coerceIn(-1.28f, 1.28f)

        // Gentle magnetic aim assist onto visible enemy near reticle
        if (settings.aimAssistEnabled && (adsBlend > 0.2f || firePressed)) {
            applyAimAssist(dt)
        }

        // Swap weapon
        if (swapRequested) {
            swapRequested = false
            usingPrimary = !usingPrimary
            activeWeapon = if (usingPrimary) GameCatalog.weaponById(loadout.primaryWeaponId)
            else GameCatalog.weaponById(loadout.secondaryWeaponId)
            activeStats = GameCatalog.computeStats(activeWeapon, loadout, applyAttachments = usingPrimary)
            reloadTimer = 0f
            swapAnimTimer = 0.34f
            inspectTimer = 0f
            soundEngine.playReloadIn()
        }

        // Weapon inspect
        if (inspectRequested) {
            inspectRequested = false
            if (reloadTimer <= 0f && !firePressed) {
                inspectTimer = 2.0f
                soundEngine.playUiEquip()
            }
        }
        if (inspectTimer > 0f) inspectTimer = (inspectTimer - dt).coerceAtLeast(0f)
        if (swapAnimTimer > 0f) swapAnimTimer = (swapAnimTimer - dt).coerceAtLeast(0f)

        // Throw grenade
        if (grenadeRequested) {
            grenadeRequested = false
            if (grenadesLeft > 0) {
                grenadesLeft--
                val dirX = sin(playerYaw) * cos(playerPitch)
                val dirY = sin(playerPitch)
                val dirZ = cos(playerYaw) * cos(playerPitch)
                grenades += GrenadeEntity(
                    x = playerX + dirX * 0.6f,
                    y = playerY + eyeHeight - 0.1f,
                    z = playerZ + dirZ * 0.6f,
                    vx = dirX * 14.5f,
                    vy = dirY * 14.5f + 4.8f,
                    vz = dirZ * 14.5f,
                    fuse = 1.9f,
                    ownerIsPlayer = true,
                    ownerTeam = localTeam,
                    ownerCallsign = localCallsign
                )
                soundEngine.playReloadOut()
            }
        }

        // Movement & tactical slide
        val inX = moveInputX.coerceIn(-1f, 1f)
        val inY = moveInputY.coerceIn(-1f, 1f)
        val mag = sqrt(inX * inX + inY * inY).coerceAtMost(1f)
        val wantSprint = settings.autoSprint && inY > 0.72f && adsBlend < 0.25f && !crouchToggle && reloadTimer <= 0f && !firePressed

        if (crouchToggle && isPlayerSprinting && slideTimer <= 0f && playerGrounded) {
            slideTimer = 0.58f
            slideDirX = sin(playerYaw)
            slideDirZ = cos(playerYaw)
            soundEngine.playSlide()
        }

        isPlayerSprinting = wantSprint && slideTimer <= 0f

        val baseSpeed = activeStats.mobilitySpeed
        val speed = when {
            slideTimer > 0f -> baseSpeed * 1.48f
            isPlayerSprinting -> baseSpeed * 1.32f
            crouchToggle -> baseSpeed * 0.58f
            adsBlend > 0.4f -> baseSpeed * 0.72f
            else -> baseSpeed
        }

        var moveX = 0f
        var moveZ = 0f
        if (slideTimer > 0f) {
            slideTimer -= dt
            moveX = slideDirX * speed * dt
            moveZ = slideDirZ * speed * dt
        } else if (mag > 0.05f) {
            val fwdX = sin(playerYaw)
            val fwdZ = cos(playerYaw)
            val rightX = -cos(playerYaw)
            val rightZ = sin(playerYaw)
            moveX = (fwdX * inY + rightX * inX) * speed * dt
            moveZ = (fwdZ * inY + rightZ * inX) * speed * dt
            walkBobTime += dt * (if (isPlayerSprinting) 13.5f else 8.8f) * mag
            stepTimer -= dt
            if (stepTimer <= 0f && playerGrounded) {
                stepTimer = if (isPlayerSprinting) 0.30f else 0.44f
                soundEngine.playFootstep(isPlayerSprinting)
            }
        }

        moveWithCollision(moveX, moveZ)

        // Jump & gravity
        if (jumpRequested) {
            jumpRequested = false
            if (playerGrounded) {
                playerVy = 6.2f
                playerGrounded = false
                crouchToggle = false
                slideTimer = 0f
            }
        }
        playerVy -= 16.5f * dt
        playerY += playerVy * dt
        if (playerY <= 0f) {
            playerY = 0f
            playerVy = 0f
            playerGrounded = true
        }

        // Smooth eye height (standing 1.66m, crouch 1.08m, slide 0.88m)
        val targetEye = when {
            slideTimer > 0f -> 0.88f
            crouchToggle -> 1.08f
            else -> 1.66f
        }
        eyeHeight += (targetEye - eyeHeight) * (dt * 12f).coerceAtMost(1f)

        // ADS smoothing
        val wantAds = if (adsPressed && !isPlayerSprinting && reloadTimer <= 0f) 1f else 0f
        val adsSpeed = 1f / activeStats.adsSeconds.coerceAtLeast(0.08f)
        adsBlend += ((wantAds - adsBlend) * (dt * adsSpeed * 1.3f).coerceAtMost(1f))

        // Reload logic
        if (reloadRequested && reloadTimer <= 0f && currentMagAmmo() < activeStats.magSize && currentReserveAmmo() > 0) {
            reloadRequested = false
            reloadDuration = activeStats.reloadSeconds
            reloadTimer = reloadDuration
            reloadMidPlayed = false
            inspectTimer = 0f
            soundEngine.playReloadOut()
        } else {
            reloadRequested = false
        }
        if (reloadTimer > 0f) {
            reloadTimer -= dt
            if (!reloadMidPlayed && reloadTimer < reloadDuration * 0.42f) {
                reloadMidPlayed = true
                soundEngine.playReloadIn()
            }
            if (reloadTimer <= 0f) {
                val needed = activeStats.magSize - currentMagAmmo()
                val taken = min(needed, currentReserveAmmo())
                if (usingPrimary) {
                    primaryMagAmmo += taken
                    primaryReserveAmmo -= taken
                } else {
                    secondaryMagAmmo += taken
                    secondaryReserveAmmo -= taken
                }
                reloadTimer = 0f
            }
        }

        // Simple Mode auto-fire when enemy is on crosshair
        val targetOnSight = findCrosshairEnemy() != null
        val triggerFire = firePressed || (settings.firingMode == FiringMode.SIMPLE && targetOnSight)

        fireCooldown = (fireCooldown - dt).coerceAtLeast(0f)
        shootingPulseTimer = (shootingPulseTimer - dt).coerceAtLeast(0f)
        isPlayerShootingPulse = shootingPulseTimer > 0f

        if (triggerFire && reloadTimer <= 0f && swapAnimTimer <= 0f && fireCooldown <= 0f) {
            if (currentMagAmmo() > 0) {
                firePlayerWeapon()
            } else if (currentReserveAmmo() > 0) {
                reloadRequested = true
            }
        }

        // Recoil recovery & muzzle flash decay
        weaponKick = (weaponKick - dt * 6.5f).coerceAtLeast(0f)
        weaponClimb = (weaponClimb - dt * 5.2f).coerceAtLeast(0f)
        cameraShake = (cameraShake - dt * 5.5f).coerceAtLeast(0f)
        muzzleFlashTimer = (muzzleFlashTimer - dt).coerceAtLeast(0f)

        // Passive health regen out of combat
        if (regenDelay > 0f) {
            regenDelay -= dt
        } else if (playerHealth < 100) {
            playerHealth = (playerHealth + (dt * 18f).toInt().coerceAtLeast(1)).coerceAtMost(100)
        }
    }

    private fun firePlayerWeapon() {
        if (usingPrimary) primaryMagAmmo = (primaryMagAmmo - 1).coerceAtLeast(0)
        else secondaryMagAmmo = (secondaryMagAmmo - 1).coerceAtLeast(0)

        fireCooldown = 60f / activeStats.fireRateRpm.toFloat()
        weaponKick = 1.0f
        weaponClimb = (weaponClimb + activeStats.recoilPitch * 24f).coerceAtMost(1.2f)
        if (settings.screenShake) cameraShake = (cameraShake + 0.35f).coerceAtMost(1.0f)
        if (!activeStats.suppressed && settings.dynamicMuzzleFlash) muzzleFlashTimer = 0.055f
        shootingPulseTimer = 0.16f
        inspectTimer = 0f

        // Slight real camera recoil climb
        playerPitch = (playerPitch + activeStats.recoilPitch * (if (adsBlend > 0.5f) 0.55f else 0.9f)).coerceIn(-1.28f, 1.28f)
        playerYaw += (Random.nextFloat() - 0.5f) * activeStats.recoilYaw * (if (adsBlend > 0.5f) 0.5f else 1.0f)

        soundEngine.playGunshot(activeWeapon.id, activeWeapon.weaponClass, activeStats.suppressed, 1.0f)

        val ox = playerX
        val oy = playerY + eyeHeight
        val oz = playerZ
        val spread = lerp(activeStats.baseSpread, activeStats.adsSpread, adsBlend)

        var anyHit = false
        var anyHeadshot = false
        var totalDmg = 0f
        var hitScreenX = 0.5f
        var hitScreenY = 0.44f

        for (p in 0 until activeWeapon.pellets) {
            val sx = (Random.nextFloat() - 0.5f) * spread * 2f
            val sy = (Random.nextFloat() - 0.5f) * spread * 2f
            val yaw = playerYaw + sx
            val pitch = playerPitch + sy
            val dx = sin(yaw) * cos(pitch)
            val dy = sin(pitch)
            val dz = cos(yaw) * cos(pitch)

            val wallDist = raycastWorld(ox, oy, oz, dx, dy, dz, activeStats.rangeMeters + 25f)
            var bestDist = wallDist
            var hitTarget: Combatant? = null
            var hitHead = false

            for (c in combatants) {
                if (!c.alive) continue
                if (mode != GameMode.FFA && c.team == localTeam) continue
                val headY = c.y + if (c.crouching) 1.06f else 1.56f
                val tHead = RayMath.intersectSphere(ox, oy, oz, dx, dy, dz, c.x, headY, c.z, 0.23f, bestDist)
                if (tHead < bestDist) {
                    bestDist = tHead
                    hitTarget = c
                    hitHead = true
                } else {
                    val bodyTop = c.y + if (c.crouching) 0.92f else 1.38f
                    val tBody = RayMath.intersectCylinderY(ox, oy, oz, dx, dy, dz, c.x, c.y, bodyTop, c.z, 0.34f, bestDist)
                    if (tBody < bestDist) {
                        bestDist = tBody
                        hitTarget = c
                        hitHead = false
                    }
                }
            }

            val endX = ox + dx * bestDist
            val endY = oy + dy * bestDist
            val endZ = oz + dz * bestDist

            // Bullet tracer offset from right hand muzzle
            val rightX = -cos(playerYaw)
            val rightZ = sin(playerYaw)
            if (Random.nextFloat() <= settings.graphicsQuality.tracerDensity) {
                addTracer(
                    ox + rightX * 0.16f + dx * 0.55f,
                    oy - 0.12f + dy * 0.55f,
                    oz + rightZ * 0.16f + dz * 0.55f,
                    endX, endY, endZ,
                    1.0f, 0.84f, 0.42f, 0.08f
                )
            }

            if (hitTarget != null) {
                val falloff = if (bestDist <= activeStats.rangeMeters) 1f
                else (1f - (bestDist - activeStats.rangeMeters) / 40f).coerceIn(0.45f, 1f)
                val mult = if (hitHead) 2.0f else 1.0f
                val dmg = activeStats.damage * falloff * mult
                totalDmg += dmg
                anyHit = true
                if (hitHead) anyHeadshot = true
                hitScreenX = 0.5f + (Random.nextFloat() - 0.5f) * 0.06f
                hitScreenY = 0.43f + (Random.nextFloat() - 0.5f) * 0.05f
                spawnSparks(endX, endY, endZ, if (hitHead) 1.0f else 0.92f, if (hitHead) 0.25f else 0.18f, 0.14f, if (hitHead) 9 else 5)
                applyDamageToCombatant(hitTarget, dmg.toInt(), hitHead, localCallsign, isPlayerAttacker = true)
            } else if (bestDist < activeStats.rangeMeters + 24f) {
                // Concrete impact spark & dust burst
                spawnSparks(endX, endY, endZ, 0.95f, 0.78f, 0.45f, 4)
            }
        }

        if (anyHit) {
            hitmarkerAlpha = 1.0f
            hitmarkerCrit = anyHeadshot
            soundEngine.playHitmarker(anyHeadshot)
            if (settings.showDamageNumbers && totalDmg >= 1f) {
                floatingDamage += FloatingDamage(totalDmg.toInt().toString(), anyHeadshot, hitScreenX, hitScreenY, 0.65f)
                if (floatingDamage.size > 6) floatingDamage.removeAt(0)
            }
        }

        // Brass shell casing ejection particle
        val rightX = -cos(playerYaw)
        val rightZ = sin(playerYaw)
        particles += ParticleVfx(
            x = ox + rightX * 0.22f + sin(playerYaw) * 0.3f,
            y = oy - 0.12f,
            z = oz + rightZ * 0.22f + cos(playerYaw) * 0.3f,
            vx = rightX * (1.8f + Random.nextFloat()),
            vy = 1.6f + Random.nextFloat() * 0.8f,
            vz = rightZ * (1.8f + Random.nextFloat()),
            size = 0.025f,
            life = 0.45f,
            maxLife = 0.45f,
            r = 0.92f, g = 0.74f, b = 0.28f,
            gravity = 11f
        )

        if (currentMagAmmo() == 0 && currentReserveAmmo() > 0) {
            reloadRequested = true
        }
    }

    private fun applyDamageToCombatant(target: Combatant, dmg: Int, headshot: Boolean, attackerName: String, isPlayerAttacker: Boolean) {
        if (!target.alive) return
        target.health = (target.health - dmg).coerceAtLeast(0)
        target.hitFlinch = 1.0f
        if (target.health <= 0) {
            target.alive = false
            target.deaths++
            target.deathTimer = 0.01f
            target.respawnTimer = 3.2f

            if (isPlayerAttacker) {
                playerKills++
                currentStreak++
                soundEngine.playKillConfirm()
                val streakLabel = when (currentStreak) {
                    2 -> "DOUBLE KILL"
                    3 -> "TRIPLE KILL"
                    4 -> "QUADRA KILL"
                    5 -> "BLOODTHIRSTY"
                    7 -> "MERCILESS"
                    10 -> "UNSTOPPABLE"
                    else -> if (headshot) "HEADSHOT" else ""
                }
                if (streakLabel.isNotEmpty()) {
                    streakBanner = streakLabel
                    streakBannerTimer = 2.0f
                }
                scoreTeam(localTeam)
            } else if (target.team == CombatTeam.BLUE) {
                scoreTeam(CombatTeam.RED)
            } else {
                scoreTeam(CombatTeam.BLUE)
            }

            pushKillFeed(
                KillFeedEntry(
                    id = nextFeedId++,
                    killer = attackerName,
                    victim = target.callsign,
                    weaponName = if (isPlayerAttacker) activeWeapon.name else GameCatalog.weaponById("m4a1").name,
                    headshot = headshot,
                    isPlayerKiller = isPlayerAttacker,
                    isPlayerVictim = false
                )
            )
        }
    }

    private fun applyDamageToPlayer(dmg: Int, attackerX: Float, attackerZ: Float, attackerName: String, attackerTeam: CombatTeam) {
        if (!playerAlive) return
        playerHealth = (playerHealth - dmg).coerceAtLeast(0)
        regenDelay = 3.6f
        damageFlashAlpha = (damageFlashAlpha + 0.55f).coerceAtMost(0.95f)
        if (settings.screenShake) cameraShake = (cameraShake + 0.55f).coerceAtMost(1.0f)
        soundEngine.playPlayerHit()

        val angleToAttacker = atan2(attackerX - playerX, attackerZ - playerZ)
        val rel = RayMath.normalizeAngleDiff(angleToAttacker, playerYaw)
        damageIndicators += DamageIndicator(rel, 1.1f)
        if (damageIndicators.size > 4) damageIndicators.removeAt(0)

        if (playerHealth <= 0) {
            playerAlive = false
            playerDeaths++
            playerRespawnTimer = 3.2f
            adsPressed = false
            firePressed = false
            scoreTeam(attackerTeam)
            pushKillFeed(
                KillFeedEntry(
                    id = nextFeedId++,
                    killer = attackerName,
                    victim = localCallsign,
                    weaponName = "RIFLE",
                    headshot = false,
                    isPlayerKiller = false,
                    isPlayerVictim = true
                )
            )
        }
    }

    private fun scoreTeam(team: CombatTeam) {
        if (mode == GameMode.FFA) {
            if (team == localTeam) blueScore = playerKills
            else redScore = max(redScore, combatants.maxOfOrNull { it.kills } ?: 0)
        } else if (mode != GameMode.HARDPOINT) {
            if (team == CombatTeam.BLUE) blueScore++ else redScore++
        }
        val finished = blueScore >= scoreLimit || redScore >= scoreLimit
        onLocalKillScored?.invoke(redScore, blueScore, finished)
        if (finished) endMatch()
    }

    private fun endMatch() {
        matchEnded = true
        victory = if (mode == GameMode.FFA) {
            playerKills >= (combatants.maxOfOrNull { it.kills } ?: 0)
        } else {
            if (localTeam == CombatTeam.BLUE) blueScore >= redScore else redScore >= blueScore
        }
        if (!completionNotified) {
            completionNotified = true
            val xp = (playerKills * 120L + if (victory) 450L else 180L).coerceAtLeast(100L)
            onMatchComplete?.invoke(playerKills, playerDeaths, victory, xp)
        }
    }

    private fun updateCombatants(dt: Float) {
        for (c in combatants) {
            c.firingTimer = (c.firingTimer - dt).coerceAtLeast(0f)
            c.hitFlinch = (c.hitFlinch - dt * 6f).coerceAtLeast(0f)

            if (!c.isBot) {
                // Smooth interpolation for remote human players
                val lerpF = (dt * 10f).coerceAtMost(1f)
                val prevX = c.x; val prevZ = c.z
                c.x += (c.targetX - c.x) * lerpF
                c.y += (c.targetY - c.y) * lerpF
                c.z += (c.targetZ - c.z) * lerpF
                c.yaw += RayMath.normalizeAngleDiff(c.targetYaw, c.yaw) * lerpF
                c.pitch += (c.targetPitch - c.pitch) * lerpF
                c.speed = sqrt((c.x - prevX) * (c.x - prevX) + (c.z - prevZ) * (c.z - prevZ)) / dt
                if (c.alive) c.animCycle += dt * (2.5f + c.speed * 1.9f)
                else c.deathTimer = (c.deathTimer + dt).coerceAtMost(1.2f)
                continue
            }

            if (!c.alive) {
                c.deathTimer = (c.deathTimer + dt).coerceAtMost(1.2f)
                c.respawnTimer -= dt
                if (c.respawnTimer <= 0f) {
                    val spawns = if (c.team == CombatTeam.BLUE) arena.blueSpawns else arena.redSpawns
                    val sp = spawns[Random.nextInt(spawns.size)]
                    c.x = sp.x + (Random.nextFloat() - 0.5f) * 2.4f
                    c.y = 0f
                    c.z = sp.z + (Random.nextFloat() - 0.5f) * 2.4f
                    c.health = 100
                    c.alive = true
                    c.deathTimer = 0f
                    c.aiMagAmmo = 25
                }
                continue
            }

            if (c.reloadTimer > 0f) {
                c.reloadTimer -= dt
                if (c.reloadTimer <= 0f) c.aiMagAmmo = 25
            }

            // Pick nearest visible opponent (player or enemy bot)
            var bestTargetX = 0f
            var bestTargetY = 0f
            var bestTargetZ = 0f
            var bestTargetDist = 42f
            var targetIsPlayer = false
            var targetBot: Combatant? = null

            val isEnemyOfPlayer = mode == GameMode.FFA || c.team != localTeam
            if (isEnemyOfPlayer && playerAlive) {
                val d = sqrt((playerX - c.x) * (playerX - c.x) + (playerZ - c.z) * (playerZ - c.z))
                if (d < bestTargetDist && hasLineOfSight(c.x, c.y + 1.45f, c.z, playerX, playerY + 1.35f, playerZ)) {
                    bestTargetDist = d
                    bestTargetX = playerX; bestTargetY = playerY + 1.25f; bestTargetZ = playerZ
                    targetIsPlayer = true
                }
            }
            for (other in combatants) {
                if (other === c || !other.alive) continue
                if (mode != GameMode.FFA && other.team == c.team) continue
                val d = sqrt((other.x - c.x) * (other.x - c.x) + (other.z - c.z) * (other.z - c.z))
                if (d < bestTargetDist && hasLineOfSight(c.x, c.y + 1.45f, c.z, other.x, other.y + 1.25f, other.z)) {
                    bestTargetDist = d
                    bestTargetX = other.x; bestTargetY = other.y + 1.25f; bestTargetZ = other.z
                    targetIsPlayer = false
                    targetBot = other
                }
            }

            val hasTarget = targetIsPlayer || targetBot != null
            c.aiFireCooldown = (c.aiFireCooldown - dt).coerceAtLeast(0f)

            if (hasTarget) {
                val desiredYaw = atan2(bestTargetX - c.x, bestTargetZ - c.z)
                c.yaw += RayMath.normalizeAngleDiff(desiredYaw, c.yaw) * (dt * 7.5f).coerceAtMost(1f)
                c.pitch = atan2(bestTargetY - (c.y + 1.45f), bestTargetDist).coerceIn(-0.6f, 0.6f)

                if (!c.aiTargetVisible) {
                    c.aiTargetVisible = true
                    c.aiReactionTimer = difficulty.reactionMs / 1000f
                }
                c.aiReactionTimer -= dt

                // Tactical strafe during gunfight
                c.aiStrafeTimer -= dt
                if (c.aiStrafeTimer <= 0f) {
                    c.aiStrafeTimer = 0.8f + Random.nextFloat() * 1.1f
                    c.aiStrafeDir = -c.aiStrafeDir
                }
                val strafeSpeed = 2.6f
                val mx = -cos(c.yaw) * c.aiStrafeDir * strafeSpeed * dt
                val mz = sin(c.yaw) * c.aiStrafeDir * strafeSpeed * dt
                moveBotWithCollision(c, mx, mz)
                c.speed = strafeSpeed
                c.sprinting = false
                c.crouching = bestTargetDist > 16f && (c.id.hashCode() % 3 == 0)

                if (c.aiReactionTimer <= 0f && c.reloadTimer <= 0f && c.aiFireCooldown <= 0f) {
                    if (c.aiMagAmmo <= 0) {
                        c.reloadTimer = 1.9f
                    } else {
                        c.aiMagAmmo--
                        c.firingTimer = 0.14f
                        c.aiFireCooldown = 0.18f + (1f - difficulty.fireBurstRate) * 0.28f
                        val hitRoll = Random.nextFloat() < difficulty.accuracy * (1f - (bestTargetDist / 60f)).coerceIn(0.35f, 1f)
                        val ex = if (hitRoll) bestTargetX else bestTargetX + (Random.nextFloat() - 0.5f) * 2.2f
                        val ey = if (hitRoll) bestTargetY else bestTargetY + (Random.nextFloat() - 0.5f) * 1.2f
                        val ez = if (hitRoll) bestTargetZ else bestTargetZ + (Random.nextFloat() - 0.5f) * 2.2f

                        addTracer(
                            c.x + sin(c.yaw) * 0.6f, c.y + 1.32f, c.z + cos(c.yaw) * 0.6f,
                            ex, ey, ez,
                            if (c.team == CombatTeam.RED) 1f else 0.35f,
                            if (c.team == CombatTeam.RED) 0.42f else 0.78f,
                            if (c.team == CombatTeam.RED) 0.25f else 1f,
                            0.09f
                        )
                        val distScale = (1f - bestTargetDist / 42f).coerceIn(0.12f, 0.55f)
                        soundEngine.playGunshot(c.weaponId, GameCatalog.weaponById(c.weaponId).weaponClass, false, distScale)

                        if (hitRoll) {
                            val dmg = if (targetIsPlayer) (9..16).random() else (14..24).random()
                            if (targetIsPlayer) applyDamageToPlayer(dmg, c.x, c.z, c.callsign, c.team)
                            else if (targetBot != null) {
                                c.kills.let { }
                                val wasAlive = targetBot.alive
                                applyDamageToCombatant(targetBot, dmg, false, c.callsign, isPlayerAttacker = false)
                                if (wasAlive && !targetBot.alive) c.kills++
                            }
                        }
                    }
                }
            } else {
                c.aiTargetVisible = false
                c.crouching = false
                val wp = if (mode == GameMode.HARDPOINT) arena.hardpoints[hardpointIdx % arena.hardpoints.size]
                else arena.waypoints[c.waypointIdx % arena.waypoints.size]
                val dx = wp.x - c.x
                val dz = wp.z - c.z
                val d = sqrt(dx * dx + dz * dz)
                if (d < 2.2f) {
                    c.waypointIdx = Random.nextInt(arena.waypoints.size)
                } else {
                    val desiredYaw = atan2(dx, dz)
                    c.yaw += RayMath.normalizeAngleDiff(desiredYaw, c.yaw) * (dt * 4.5f).coerceAtMost(1f)
                    val runSpd = 3.9f
                    moveBotWithCollision(c, (dx / d) * runSpd * dt, (dz / d) * runSpd * dt)
                    c.speed = runSpd
                    c.sprinting = true
                }
            }

            c.animCycle += dt * (2.2f + c.speed * 1.9f)
        }
    }

    private fun updateGrenades(dt: Float) {
        val it = grenades.iterator()
        while (it.hasNext()) {
            val g = it.next()
            g.fuse -= dt
            g.vy -= 14.5f * dt
            val nx = g.x + g.vx * dt
            val ny = g.y + g.vy * dt
            val nz = g.z + g.vz * dt

            if (isPointBlocked(nx, g.y, g.z, 0.2f)) g.vx = -g.vx * 0.48f else g.x = nx
            if (isPointBlocked(g.x, g.y, nz, 0.2f)) g.vz = -g.vz * 0.48f else g.z = nz
            if (ny < 0.14f) {
                g.y = 0.14f
                g.vy = abs(g.vy) * 0.42f
                g.vx *= 0.72f
                g.vz *= 0.72f
            } else {
                g.y = ny
            }

            if (g.fuse <= 0f) {
                soundEngine.playExplosion(1.0f)
                cameraShake = (cameraShake + 0.9f).coerceAtMost(1.0f)
                spawnSparks(g.x, g.y + 0.3f, g.z, 1.0f, 0.62f, 0.18f, 22)
                spawnSparks(g.x, g.y + 0.6f, g.z, 0.42f, 0.40f, 0.38f, 16)
                val blastRadius = 7.2f
                for (c in combatants) {
                    if (!c.alive) continue
                    val dist = sqrt((c.x - g.x) * (c.x - g.x) + (c.z - g.z) * (c.z - g.z))
                    if (dist < blastRadius && (mode == GameMode.FFA || c.team != g.ownerTeam)) {
                        val dmg = ((1f - dist / blastRadius) * 145f).toInt().coerceAtLeast(18)
                        applyDamageToCombatant(c, dmg, false, g.ownerCallsign, g.ownerIsPlayer)
                        if (g.ownerIsPlayer) {
                            hitmarkerAlpha = 1f
                            hitmarkerCrit = dmg >= 90
                        }
                    }
                }
                if (playerAlive) {
                    val pDist = sqrt((playerX - g.x) * (playerX - g.x) + (playerZ - g.z) * (playerZ - g.z))
                    if (pDist < blastRadius * 0.85f && !g.ownerIsPlayer) {
                        applyDamageToPlayer(((1f - pDist / blastRadius) * 95f).toInt(), g.x, g.z, g.ownerCallsign, g.ownerTeam)
                    }
                }
                it.remove()
            }
        }
    }

    private fun updateHardpoint(dt: Float) {
        if (mode != GameMode.HARDPOINT) return
        hardpointTimer -= dt
        if (hardpointTimer <= 0f) {
            hardpointTimer = 35f
            hardpointIdx = (hardpointIdx + 1) % arena.hardpoints.size
        }
        val hp = arena.hardpoints[hardpointIdx]
        var blueIn = if (playerAlive && localTeam == CombatTeam.BLUE && hypot2(playerX - hp.x, playerZ - hp.z) < 4.8f) 1 else 0
        var redIn = if (playerAlive && localTeam == CombatTeam.RED && hypot2(playerX - hp.x, playerZ - hp.z) < 4.8f) 1 else 0
        for (c in combatants) {
            if (!c.alive) continue
            if (hypot2(c.x - hp.x, c.z - hp.z) < 4.8f) {
                if (c.team == CombatTeam.BLUE) blueIn++ else redIn++
            }
        }
        hardpointHolder = when {
            blueIn > 0 && redIn > 0 -> "CONTESTED"
            blueIn > 0 -> "BLUE"
            redIn > 0 -> "RED"
            else -> ""
        }
        hardpointTick += dt
        if (hardpointTick >= 1.0f) {
            hardpointTick = 0f
            if (hardpointHolder == "BLUE") blueScore++
            if (hardpointHolder == "RED") redScore++
            if (blueScore >= scoreLimit || redScore >= scoreLimit) endMatch()
        }
    }

    private fun updateVfx(dt: Float) {
        val ti = tracers.iterator()
        while (ti.hasNext()) {
            val t = ti.next()
            t.life -= dt
            if (t.life <= 0f) ti.remove()
        }

        val pi = particles.iterator()
        while (pi.hasNext()) {
            val p = pi.next()
            p.life -= dt
            if (p.life <= 0f) {
                pi.remove()
            } else {
                p.vy -= p.gravity * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.z += p.vz * dt
                if (p.y < 0.02f) {
                    p.y = 0.02f
                    p.vy = abs(p.vy) * 0.3f
                    p.vx *= 0.65f
                    p.vz *= 0.65f
                }
            }
        }
    }

    private fun updateFeedback(dt: Float) {
        hitmarkerAlpha = (hitmarkerAlpha - dt * 4.5f).coerceAtLeast(0f)
        damageFlashAlpha = (damageFlashAlpha - dt * 1.9f).coerceAtLeast(0f)
        streakBannerTimer = (streakBannerTimer - dt).coerceAtLeast(0f)
        if (streakBannerTimer <= 0f) streakBanner = ""

        val di = damageIndicators.iterator()
        while (di.hasNext()) {
            val d = di.next()
            d.timer -= dt
            if (d.timer <= 0f) di.remove()
        }
        for (i in killFeed.lastIndex downTo 0) {
            val f = killFeed[i]
            val nf = f.copy(ageSec = f.ageSec + dt)
            if (nf.ageSec > 5.0f) killFeed.removeAt(i) else killFeed[i] = nf
        }
        for (i in floatingDamage.lastIndex downTo 0) {
            val fd = floatingDamage[i]
            val next = fd.copy(yFrac = fd.yFrac - dt * 0.12f, timer = fd.timer - dt)
            if (next.timer <= 0f) floatingDamage.removeAt(i) else floatingDamage[i] = next
        }
    }

    private fun applyAimAssist(dt: Float) {
        val target = findAssistEnemy() ?: return
        val desiredYaw = atan2(target.x - playerX, target.z - playerZ)
        val dy = RayMath.normalizeAngleDiff(desiredYaw, playerYaw)
        if (abs(dy) < 0.14f) {
            playerYaw += dy * (dt * 4.5f).coerceAtMost(0.35f)
        }
    }

    private fun findCrosshairEnemy(): Combatant? {
        val ox = playerX; val oy = playerY + eyeHeight; val oz = playerZ
        val dx = sin(playerYaw) * cos(playerPitch)
        val dy = sin(playerPitch)
        val dz = cos(playerYaw) * cos(playerPitch)
        val wallDist = raycastWorld(ox, oy, oz, dx, dy, dz, activeStats.rangeMeters + 10f)
        var best = wallDist
        var found: Combatant? = null
        for (c in combatants) {
            if (!c.alive) continue
            if (mode != GameMode.FFA && c.team == localTeam) continue
            val t = RayMath.intersectCylinderY(ox, oy, oz, dx, dy, dz, c.x, c.y, c.y + 1.65f, c.z, 0.44f, best)
            if (t < best) {
                best = t
                found = c
            }
        }
        return found
    }

    private fun findAssistEnemy(): Combatant? {
        val ox = playerX; val oy = playerY + eyeHeight; val oz = playerZ
        val dx = sin(playerYaw) * cos(playerPitch)
        val dy = sin(playerPitch)
        val dz = cos(playerYaw) * cos(playerPitch)
        val wallDist = raycastWorld(ox, oy, oz, dx, dy, dz, 36f)
        var found: Combatant? = null
        var best = wallDist
        for (c in combatants) {
            if (!c.alive) continue
            if (mode != GameMode.FFA && c.team == localTeam) continue
            val t = RayMath.intersectCylinderY(ox, oy, oz, dx, dy, dz, c.x, c.y, c.y + 1.7f, c.z, 1.15f, best)
            if (t < best) {
                best = t
                found = c
            }
        }
        return found
    }

    private fun addTracer(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float, r: Float, g: Float, b: Float, life: Float) {
        if (tracers.size > 38) tracers.removeAt(0)
        tracers += TracerVfx(x0, y0, z0, x1, y1, z1, life, life, r, g, b)
    }

    private fun spawnSparks(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
        val maxP = settings.graphicsQuality.maxParticles
        val allowed = count.coerceAtMost((maxP - particles.size).coerceAtLeast(0))
        for (i in 0 until allowed) {
            particles += ParticleVfx(
                x = x, y = y, z = z,
                vx = (Random.nextFloat() - 0.5f) * 6.5f,
                vy = Random.nextFloat() * 4.5f + 0.8f,
                vz = (Random.nextFloat() - 0.5f) * 6.5f,
                size = 0.05f + Random.nextFloat() * 0.08f,
                life = 0.25f + Random.nextFloat() * 0.32f,
                maxLife = 0.55f,
                r = r, g = g, b = b,
                gravity = 12f
            )
        }
    }

    private fun moveWithCollision(dx: Float, dz: Float) {
        val r = 0.42f
        val tryX = (playerX + dx).coerceIn(-arena.halfSize + r, arena.halfSize - r)
        if (!isPointBlocked(tryX, playerY + 0.3f, playerZ, r)) playerX = tryX
        val tryZ = (playerZ + dz).coerceIn(-arena.halfSize + r, arena.halfSize - r)
        if (!isPointBlocked(playerX, playerY + 0.3f, tryZ, r)) playerZ = tryZ
    }

    private fun moveBotWithCollision(c: Combatant, dx: Float, dz: Float) {
        val r = 0.44f
        val tryX = (c.x + dx).coerceIn(-arena.halfSize + r, arena.halfSize - r)
        if (!isPointBlocked(tryX, c.y + 0.3f, c.z, r)) c.x = tryX
        val tryZ = (c.z + dz).coerceIn(-arena.halfSize + r, arena.halfSize - r)
        if (!isPointBlocked(c.x, c.y + 0.3f, tryZ, r)) c.z = tryZ
    }

    private fun isPointBlocked(x: Float, y: Float, z: Float, radius: Float): Boolean {
        for (b in arena.colliders) {
            if (y < b.maxY && y + 1.1f > b.minY) {
                if (x + radius > b.minX && x - radius < b.maxX && z + radius > b.minZ && z - radius < b.maxZ) {
                    return true
                }
            }
        }
        return false
    }

    private fun raycastWorld(ox: Float, oy: Float, oz: Float, dx: Float, dy: Float, dz: Float, maxDist: Float): Float {
        var best = maxDist
        for (b in arena.colliders) {
            val t = RayMath.intersectAabb(ox, oy, oz, dx, dy, dz, b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, best)
            if (t < best) best = t
        }
        if (dy < -1e-4f) {
            val tFloor = -oy / dy
            if (tFloor in 0f..best) best = tFloor
        }
        return best
    }

    private fun hasLineOfSight(x0: Float, y0: Float, z0: Float, x1: Float, y1: Float, z1: Float): Boolean {
        val vx = x1 - x0; val vy = y1 - y0; val vz = z1 - z0
        val dist = sqrt(vx * vx + vy * vy + vz * vz).coerceAtLeast(0.01f)
        return raycastWorld(x0, y0, z0, vx / dist, vy / dist, vz / dist, dist) >= dist - 0.1f
    }

    private fun pushKillFeed(entry: KillFeedEntry) {
        killFeed.add(0, entry)
        if (killFeed.size > 4) killFeed.removeAt(killFeed.lastIndex)
    }

    private fun currentMagAmmo(): Int = if (usingPrimary) primaryMagAmmo else secondaryMagAmmo
    private fun currentReserveAmmo(): Int = if (usingPrimary) primaryReserveAmmo else secondaryReserveAmmo

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t
    private fun hypot2(x: Float, z: Float) = sqrt(x * x + z * z)

    fun snapshot(): HudSnapshot = synchronized(lock) {
        val half = arena.halfSize
        val target = findCrosshairEnemy()
        val dots = combatants.filter { it.alive }.mapNotNull { c ->
            val isAlly = mode != GameMode.FFA && c.team == localTeam
            if (isAlly || c.firingTimer > 0f || hypot2(c.x - playerX, c.z - playerZ) < 16f) {
                HudPlayerDot(
                    xFrac = ((c.x + half) / (half * 2f)).coerceIn(0f, 1f),
                    zFrac = ((c.z + half) / (half * 2f)).coerceIn(0f, 1f),
                    isAlly = isAlly,
                    isFiring = c.firingTimer > 0f,
                    yaw = c.yaw
                )
            } else null
        }
        val hp = arena.hardpoints[hardpointIdx % arena.hardpoints.size]
        val rows = (listOf(ScoreboardRow(localCallsign, localTeam, playerKills, playerDeaths, isPlayer = true, isBot = false)) +
            combatants.map { ScoreboardRow(it.callsign, it.team, it.kills, it.deaths, isPlayer = false, isBot = it.isBot) })
            .sortedByDescending { it.kills }

        val spreadVisual = (1f + weaponKick * 1.4f + if (isPlayerSprinting) 0.7f else 0f) * (1f - adsBlend * 0.72f)
        val isSniperZoom = (loadout.opticId == "sniper_scope" || activeWeapon.id == "m24") && adsBlend > 0.78f && usingPrimary

        HudSnapshot(
            health = playerHealth,
            alive = playerAlive,
            respawnSeconds = playerRespawnTimer.coerceAtLeast(0f),
            ammoInMag = currentMagAmmo(),
            maxMag = activeStats.magSize,
            reserveAmmo = currentReserveAmmo(),
            weaponName = activeWeapon.name,
            isPrimary = usingPrimary,
            grenades = grenadesLeft,
            reloading = reloadTimer > 0f,
            reloadProgress = if (reloadTimer > 0f) 1f - (reloadTimer / reloadDuration).coerceIn(0f, 1f) else 0f,
            adsBlend = adsBlend,
            showScopeOverlay = isSniperZoom,
            scopeMagnification = if (loadout.opticId == "acog") "3X" else "6X",
            blueScore = blueScore,
            redScore = redScore,
            scoreLimit = scoreLimit,
            timeRemainingSec = timeRemaining.toInt().coerceAtLeast(0),
            kills = playerKills,
            deaths = playerDeaths,
            streakBanner = streakBanner,
            hitmarkerAlpha = hitmarkerAlpha,
            hitmarkerCrit = hitmarkerCrit,
            crosshairSpread = spreadVisual,
            damageFlashAlpha = damageFlashAlpha,
            damageIndicators = damageIndicators.toList(),
            killFeed = killFeed.toList(),
            floatingDamage = floatingDamage.toList(),
            playerXFrac = ((playerX + half) / (half * 2f)).coerceIn(0f, 1f),
            playerZFrac = ((playerZ + half) / (half * 2f)).coerceIn(0f, 1f),
            playerYaw = playerYaw,
            minimapDots = dots,
            hardpointXFrac = ((hp.x + half) / (half * 2f)).coerceIn(0f, 1f),
            hardpointZFrac = ((hp.z + half) / (half * 2f)).coerceIn(0f, 1f),
            hardpointActive = mode == GameMode.HARDPOINT,
            hardpointHolder = hardpointHolder,
            fps = lastFpsSample,
            matchEnded = matchEnded,
            victory = victory,
            sprinting = isPlayerSprinting,
            crouching = crouchToggle || slideTimer > 0f,
            targetOnCrosshair = target != null,
            targetName = target?.callsign ?: "",
            xpEarned = (playerKills * 120L + if (victory) 450L else 180L),
            scoreboard = rows
        )
    }
}
