package com.example.game.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.zeroBreachDataStore: DataStore<Preferences> by preferencesDataStore(name = "zero_breach_prefs")

data class LocalProfileStats(
    val callsign: String = "OPERATOR-01",
    val operatorId: String = "wraith",
    val level: Int = 1,
    val xp: Long = 0L,
    val kills: Int = 0,
    val deaths: Int = 0,
    val wins: Int = 0,
    val matchesPlayed: Int = 0,
    val activeLoadoutIndex: Int = 0
)

class LocalPrefsRepository(private val context: Context) {

    private object Keys {
        val CALLSIGN = stringPreferencesKey("callsign")
        val OPERATOR_ID = stringPreferencesKey("operator_id")
        val LEVEL = intPreferencesKey("level")
        val XP = longPreferencesKey("xp")
        val KILLS = intPreferencesKey("kills")
        val DEATHS = intPreferencesKey("deaths")
        val WINS = intPreferencesKey("wins")
        val MATCHES = intPreferencesKey("matches")
        val ACTIVE_LOADOUT = intPreferencesKey("active_loadout")

        val FIRING_MODE = stringPreferencesKey("firing_mode")
        val AIM_SENS = floatPreferencesKey("aim_sens")
        val ADS_SENS = floatPreferencesKey("ads_sens")
        val SNIPER_SENS = floatPreferencesKey("sniper_sens")
        val GYRO_ENABLED = booleanPreferencesKey("gyro_enabled")
        val GYRO_SENS = floatPreferencesKey("gyro_sens")
        val AIM_ASSIST = booleanPreferencesKey("aim_assist")
        val INVERT_Y = booleanPreferencesKey("invert_y")
        val LEFT_FIRE = booleanPreferencesKey("left_fire")
        val AUTO_SPRINT = booleanPreferencesKey("auto_sprint")
        val GFX_QUALITY = stringPreferencesKey("gfx_quality")
        val TARGET_FPS = intPreferencesKey("target_fps")
        val FOV = floatPreferencesKey("fov")
        val MUZZLE_FLASH = booleanPreferencesKey("muzzle_flash")
        val SCREEN_SHAKE = booleanPreferencesKey("screen_shake")
        val DMG_NUMBERS = booleanPreferencesKey("dmg_numbers")
        val MASTER_VOL = floatPreferencesKey("master_vol")
        val SFX_VOL = floatPreferencesKey("sfx_vol")
        val AMB_VOL = floatPreferencesKey("amb_vol")
        val HAPTICS = booleanPreferencesKey("haptics")
        val SHOW_FPS = booleanPreferencesKey("show_fps")
        val SHOW_KILLFEED = booleanPreferencesKey("show_killfeed")

        val HUD_FIRE_X = floatPreferencesKey("hud_fire_x")
        val HUD_FIRE_Y = floatPreferencesKey("hud_fire_y")
        val HUD_FIRE_S = floatPreferencesKey("hud_fire_s")
        val HUD_ADS_X = floatPreferencesKey("hud_ads_x")
        val HUD_ADS_Y = floatPreferencesKey("hud_ads_y")
        val HUD_ADS_S = floatPreferencesKey("hud_ads_s")
        val HUD_RLD_X = floatPreferencesKey("hud_rld_x")
        val HUD_RLD_Y = floatPreferencesKey("hud_rld_y")
        val HUD_RLD_S = floatPreferencesKey("hud_rld_s")
        val HUD_JMP_X = floatPreferencesKey("hud_jmp_x")
        val HUD_JMP_Y = floatPreferencesKey("hud_jmp_y")
        val HUD_JMP_S = floatPreferencesKey("hud_jmp_s")
        val HUD_CRC_X = floatPreferencesKey("hud_crc_x")
        val HUD_CRC_Y = floatPreferencesKey("hud_crc_y")
        val HUD_CRC_S = floatPreferencesKey("hud_crc_s")
        val HUD_GRN_X = floatPreferencesKey("hud_grn_x")
        val HUD_GRN_Y = floatPreferencesKey("hud_grn_y")
        val HUD_GRN_S = floatPreferencesKey("hud_grn_s")

        fun loadoutKey(slot: Int) = stringPreferencesKey("loadout_slot_$slot")
    }

    val settingsFlow: Flow<GameSettings> = context.zeroBreachDataStore.data.map { p ->
        val def = GameSettings()
        GameSettings(
            firingMode = enumValues<FiringMode>().firstOrNull { it.name == p[Keys.FIRING_MODE] } ?: def.firingMode,
            aimSensitivity = p[Keys.AIM_SENS] ?: def.aimSensitivity,
            adsSensitivity = p[Keys.ADS_SENS] ?: def.adsSensitivity,
            sniperSensitivity = p[Keys.SNIPER_SENS] ?: def.sniperSensitivity,
            gyroscopeEnabled = p[Keys.GYRO_ENABLED] ?: def.gyroscopeEnabled,
            gyroSensitivity = p[Keys.GYRO_SENS] ?: def.gyroSensitivity,
            aimAssistEnabled = p[Keys.AIM_ASSIST] ?: def.aimAssistEnabled,
            invertYAxis = p[Keys.INVERT_Y] ?: def.invertYAxis,
            leftHandedFire = p[Keys.LEFT_FIRE] ?: def.leftHandedFire,
            autoSprint = p[Keys.AUTO_SPRINT] ?: def.autoSprint,
            graphicsQuality = enumValues<GraphicsQuality>().firstOrNull { it.name == p[Keys.GFX_QUALITY] } ?: def.graphicsQuality,
            targetFps = p[Keys.TARGET_FPS] ?: def.targetFps,
            fieldOfView = p[Keys.FOV] ?: def.fieldOfView,
            dynamicMuzzleFlash = p[Keys.MUZZLE_FLASH] ?: def.dynamicMuzzleFlash,
            screenShake = p[Keys.SCREEN_SHAKE] ?: def.screenShake,
            showDamageNumbers = p[Keys.DMG_NUMBERS] ?: def.showDamageNumbers,
            masterVolume = p[Keys.MASTER_VOL] ?: def.masterVolume,
            sfxVolume = p[Keys.SFX_VOL] ?: def.sfxVolume,
            ambientVolume = p[Keys.AMB_VOL] ?: def.ambientVolume,
            hapticsEnabled = p[Keys.HAPTICS] ?: def.hapticsEnabled,
            showFpsCounter = p[Keys.SHOW_FPS] ?: def.showFpsCounter,
            showKillfeed = p[Keys.SHOW_KILLFEED] ?: def.showKillfeed,
            fireBtnPos = HudControlTransform(p[Keys.HUD_FIRE_X] ?: def.fireBtnPos.xFraction, p[Keys.HUD_FIRE_Y] ?: def.fireBtnPos.yFraction, p[Keys.HUD_FIRE_S] ?: def.fireBtnPos.scale),
            adsBtnPos = HudControlTransform(p[Keys.HUD_ADS_X] ?: def.adsBtnPos.xFraction, p[Keys.HUD_ADS_Y] ?: def.adsBtnPos.yFraction, p[Keys.HUD_ADS_S] ?: def.adsBtnPos.scale),
            reloadBtnPos = HudControlTransform(p[Keys.HUD_RLD_X] ?: def.reloadBtnPos.xFraction, p[Keys.HUD_RLD_Y] ?: def.reloadBtnPos.yFraction, p[Keys.HUD_RLD_S] ?: def.reloadBtnPos.scale),
            jumpBtnPos = HudControlTransform(p[Keys.HUD_JMP_X] ?: def.jumpBtnPos.xFraction, p[Keys.HUD_JMP_Y] ?: def.jumpBtnPos.yFraction, p[Keys.HUD_JMP_S] ?: def.jumpBtnPos.scale),
            crouchBtnPos = HudControlTransform(p[Keys.HUD_CRC_X] ?: def.crouchBtnPos.xFraction, p[Keys.HUD_CRC_Y] ?: def.crouchBtnPos.yFraction, p[Keys.HUD_CRC_S] ?: def.crouchBtnPos.scale),
            grenadeBtnPos = HudControlTransform(p[Keys.HUD_GRN_X] ?: def.grenadeBtnPos.xFraction, p[Keys.HUD_GRN_Y] ?: def.grenadeBtnPos.yFraction, p[Keys.HUD_GRN_S] ?: def.grenadeBtnPos.scale)
        )
    }

    val profileFlow: Flow<LocalProfileStats> = context.zeroBreachDataStore.data.map { p ->
        LocalProfileStats(
            callsign = p[Keys.CALLSIGN] ?: "OPERATOR-01",
            operatorId = p[Keys.OPERATOR_ID] ?: "wraith",
            level = p[Keys.LEVEL] ?: 1,
            xp = p[Keys.XP] ?: 0L,
            kills = p[Keys.KILLS] ?: 0,
            deaths = p[Keys.DEATHS] ?: 0,
            wins = p[Keys.WINS] ?: 0,
            matchesPlayed = p[Keys.MATCHES] ?: 0,
            activeLoadoutIndex = (p[Keys.ACTIVE_LOADOUT] ?: 0).coerceIn(0, 4)
        )
    }

    val loadoutsFlow: Flow<List<LoadoutState>> = context.zeroBreachDataStore.data.map { p ->
        GameCatalog.defaultLoadouts.mapIndexed { idx, fallback ->
            val raw = p[Keys.loadoutKey(idx)]
            if (raw.isNullOrBlank()) fallback else decodeLoadout(idx, raw, fallback)
        }
    }

    suspend fun saveSettings(s: GameSettings) {
        context.zeroBreachDataStore.edit { p ->
            p[Keys.FIRING_MODE] = s.firingMode.name
            p[Keys.AIM_SENS] = s.aimSensitivity
            p[Keys.ADS_SENS] = s.adsSensitivity
            p[Keys.SNIPER_SENS] = s.sniperSensitivity
            p[Keys.GYRO_ENABLED] = s.gyroscopeEnabled
            p[Keys.GYRO_SENS] = s.gyroSensitivity
            p[Keys.AIM_ASSIST] = s.aimAssistEnabled
            p[Keys.INVERT_Y] = s.invertYAxis
            p[Keys.LEFT_FIRE] = s.leftHandedFire
            p[Keys.AUTO_SPRINT] = s.autoSprint
            p[Keys.GFX_QUALITY] = s.graphicsQuality.name
            p[Keys.TARGET_FPS] = s.targetFps
            p[Keys.FOV] = s.fieldOfView
            p[Keys.MUZZLE_FLASH] = s.dynamicMuzzleFlash
            p[Keys.SCREEN_SHAKE] = s.screenShake
            p[Keys.DMG_NUMBERS] = s.showDamageNumbers
            p[Keys.MASTER_VOL] = s.masterVolume
            p[Keys.SFX_VOL] = s.sfxVolume
            p[Keys.AMB_VOL] = s.ambientVolume
            p[Keys.HAPTICS] = s.hapticsEnabled
            p[Keys.SHOW_FPS] = s.showFpsCounter
            p[Keys.SHOW_KILLFEED] = s.showKillfeed
            p[Keys.HUD_FIRE_X] = s.fireBtnPos.xFraction
            p[Keys.HUD_FIRE_Y] = s.fireBtnPos.yFraction
            p[Keys.HUD_FIRE_S] = s.fireBtnPos.scale
            p[Keys.HUD_ADS_X] = s.adsBtnPos.xFraction
            p[Keys.HUD_ADS_Y] = s.adsBtnPos.yFraction
            p[Keys.HUD_ADS_S] = s.adsBtnPos.scale
            p[Keys.HUD_RLD_X] = s.reloadBtnPos.xFraction
            p[Keys.HUD_RLD_Y] = s.reloadBtnPos.yFraction
            p[Keys.HUD_RLD_S] = s.reloadBtnPos.scale
            p[Keys.HUD_JMP_X] = s.jumpBtnPos.xFraction
            p[Keys.HUD_JMP_Y] = s.jumpBtnPos.yFraction
            p[Keys.HUD_JMP_S] = s.jumpBtnPos.scale
            p[Keys.HUD_CRC_X] = s.crouchBtnPos.xFraction
            p[Keys.HUD_CRC_Y] = s.crouchBtnPos.yFraction
            p[Keys.HUD_CRC_S] = s.crouchBtnPos.scale
            p[Keys.HUD_GRN_X] = s.grenadeBtnPos.xFraction
            p[Keys.HUD_GRN_Y] = s.grenadeBtnPos.yFraction
            p[Keys.HUD_GRN_S] = s.grenadeBtnPos.scale
        }
    }

    suspend fun saveLoadout(loadout: LoadoutState) {
        context.zeroBreachDataStore.edit { p ->
            p[Keys.loadoutKey(loadout.slotIndex.coerceIn(0, 4))] = encodeLoadout(loadout)
        }
    }

    suspend fun saveActiveLoadoutIndex(index: Int) {
        context.zeroBreachDataStore.edit { p ->
            p[Keys.ACTIVE_LOADOUT] = index.coerceIn(0, 4)
        }
    }

    suspend fun saveProfile(profile: LocalProfileStats) {
        context.zeroBreachDataStore.edit { p ->
            p[Keys.CALLSIGN] = profile.callsign.take(20)
            p[Keys.OPERATOR_ID] = profile.operatorId
            p[Keys.LEVEL] = profile.level.coerceIn(1, 500)
            p[Keys.XP] = profile.xp.coerceAtLeast(0L)
            p[Keys.KILLS] = profile.kills.coerceAtLeast(0)
            p[Keys.DEATHS] = profile.deaths.coerceAtLeast(0)
            p[Keys.WINS] = profile.wins.coerceAtLeast(0)
            p[Keys.MATCHES] = profile.matchesPlayed.coerceAtLeast(0)
            p[Keys.ACTIVE_LOADOUT] = profile.activeLoadoutIndex.coerceIn(0, 4)
        }
    }

    suspend fun recordMatchResult(killsAdded: Int, deathsAdded: Int, won: Boolean, xpEarned: Long) {
        context.zeroBreachDataStore.edit { p ->
            val newXp = (p[Keys.XP] ?: 0L) + xpEarned.coerceAtLeast(0L)
            val newLevel = (1 + (newXp / 1000L).toInt()).coerceIn(1, 500)
            p[Keys.XP] = newXp
            p[Keys.LEVEL] = newLevel
            p[Keys.KILLS] = (p[Keys.KILLS] ?: 0) + killsAdded.coerceAtLeast(0)
            p[Keys.DEATHS] = (p[Keys.DEATHS] ?: 0) + deathsAdded.coerceAtLeast(0)
            p[Keys.WINS] = (p[Keys.WINS] ?: 0) + if (won) 1 else 0
            p[Keys.MATCHES] = (p[Keys.MATCHES] ?: 0) + 1
        }
    }

    private fun encodeLoadout(l: LoadoutState): String = listOf(
        l.name.replace("|", " "),
        l.primaryWeaponId,
        l.secondaryWeaponId,
        l.muzzleId,
        l.barrelId,
        l.opticId,
        l.stockId,
        l.underbarrelId,
        l.magazineId,
        l.perkId,
        l.operatorId
    ).joinToString("|")

    private fun decodeLoadout(slot: Int, raw: String, fallback: LoadoutState): LoadoutState {
        val parts = raw.split("|")
        if (parts.size < 11) return fallback
        return LoadoutState(
            slotIndex = slot,
            name = parts[0].ifBlank { fallback.name },
            primaryWeaponId = parts[1].ifBlank { fallback.primaryWeaponId },
            secondaryWeaponId = parts[2].ifBlank { fallback.secondaryWeaponId },
            muzzleId = parts[3].ifBlank { fallback.muzzleId },
            barrelId = parts[4].ifBlank { fallback.barrelId },
            opticId = parts[5].ifBlank { fallback.opticId },
            stockId = parts[6].ifBlank { fallback.stockId },
            underbarrelId = parts[7].ifBlank { fallback.underbarrelId },
            magazineId = parts[8].ifBlank { fallback.magazineId },
            perkId = parts[9].ifBlank { fallback.perkId },
            operatorId = parts[10].ifBlank { fallback.operatorId }
        )
    }
}
