package com.example.game.data

import kotlin.math.roundToInt

object GameCatalog {

    val maps: List<MapDef> = listOf(
        MapDef(
            id = "killhouse",
            name = "DUSTY COMPOUND",
            subtitle = "Desert shipping yard · CQB & mid-range",
            sizeMeters = 52f,
            fogColor = floatArrayOf(0.76f, 0.59f, 0.41f),
            skyTopColor = floatArrayOf(0.20f, 0.34f, 0.56f),
            skyHorizonColor = floatArrayOf(0.92f, 0.63f, 0.36f),
            sunDir = floatArrayOf(0.65f, 0.58f, 0.48f),
            sunColor = floatArrayOf(1.0f, 0.87f, 0.68f),
            ambientColor = floatArrayOf(0.46f, 0.42f, 0.39f)
        ),
        MapDef(
            id = "overpass",
            name = "DEPOT OVERPASS",
            subtitle = "Urban concrete viaduct · Multi-lane tactical",
            sizeMeters = 56f,
            fogColor = floatArrayOf(0.20f, 0.25f, 0.33f),
            skyTopColor = floatArrayOf(0.08f, 0.11f, 0.18f),
            skyHorizonColor = floatArrayOf(0.30f, 0.37f, 0.48f),
            sunDir = floatArrayOf(-0.55f, 0.62f, 0.56f),
            sunColor = floatArrayOf(0.78f, 0.86f, 1.0f),
            ambientColor = floatArrayOf(0.36f, 0.40f, 0.48f)
        )
    )

    val operators: List<OperatorDef> = listOf(
        OperatorDef(
            id = "wraith",
            name = "WRAITH",
            role = "Black Ops Recon",
            uniformColor = floatArrayOf(0.16f, 0.18f, 0.21f),
            vestColor = floatArrayOf(0.11f, 0.12f, 0.14f),
            helmetColor = floatArrayOf(0.14f, 0.15f, 0.17f),
            accentColor = floatArrayOf(0.96f, 0.62f, 0.04f),
            visorColor = floatArrayOf(0.96f, 0.64f, 0.10f),
            skinColor = floatArrayOf(0.76f, 0.57f, 0.45f),
            camoTint = 0xFF282D36.toInt()
        ),
        OperatorDef(
            id = "nomad",
            name = "NOMAD",
            role = "Desert Assault",
            uniformColor = floatArrayOf(0.56f, 0.47f, 0.34f),
            vestColor = floatArrayOf(0.36f, 0.30f, 0.21f),
            helmetColor = floatArrayOf(0.45f, 0.38f, 0.27f),
            accentColor = floatArrayOf(0.84f, 0.58f, 0.28f),
            visorColor = floatArrayOf(0.14f, 0.20f, 0.28f),
            skinColor = floatArrayOf(0.68f, 0.49f, 0.36f),
            camoTint = 0xFF8C7554.toInt()
        ),
        OperatorDef(
            id = "specter",
            name = "SPECTER",
            role = "Urban Breacher",
            uniformColor = floatArrayOf(0.18f, 0.24f, 0.33f),
            vestColor = floatArrayOf(0.12f, 0.16f, 0.22f),
            helmetColor = floatArrayOf(0.15f, 0.20f, 0.28f),
            accentColor = floatArrayOf(0.22f, 0.74f, 0.97f),
            visorColor = floatArrayOf(0.18f, 0.80f, 0.98f),
            skinColor = floatArrayOf(0.80f, 0.62f, 0.50f),
            camoTint = 0xFF2E3D54.toInt()
        ),
        OperatorDef(
            id = "valkyrie",
            name = "VALKYRIE",
            role = "Woodland Marksman",
            uniformColor = floatArrayOf(0.24f, 0.30f, 0.20f),
            vestColor = floatArrayOf(0.17f, 0.21f, 0.14f),
            helmetColor = floatArrayOf(0.20f, 0.25f, 0.17f),
            accentColor = floatArrayOf(0.48f, 0.78f, 0.34f),
            visorColor = floatArrayOf(0.22f, 0.30f, 0.18f),
            skinColor = floatArrayOf(0.74f, 0.55f, 0.42f),
            camoTint = 0xFF3E4D33.toInt()
        )
    )

    val primaryWeapons: List<WeaponDef> = listOf(
        WeaponDef(
            id = "m4a1", name = "M4A1 TACTICAL", weaponClass = WeaponClass.ASSAULT,
            damage = 28f, fireRateRpm = 720, magSize = 30, reserveMags = 4,
            reloadSeconds = 1.9f, adsSeconds = 0.21f, rangeMeters = 48f,
            baseSpread = 0.032f, adsSpread = 0.008f, recoilPitch = 0.015f, recoilYaw = 0.006f,
            mobilitySpeed = 5.6f, bodyColorHex = 0xFF262B33, accentColorHex = 0xFFF59E0B
        ),
        WeaponDef(
            id = "ak47", name = "AK-47 BREACH", weaponClass = WeaponClass.ASSAULT,
            damage = 37f, fireRateRpm = 560, magSize = 30, reserveMags = 4,
            reloadSeconds = 2.25f, adsSeconds = 0.24f, rangeMeters = 52f,
            baseSpread = 0.042f, adsSpread = 0.012f, recoilPitch = 0.025f, recoilYaw = 0.011f,
            mobilitySpeed = 5.3f, bodyColorHex = 0xFF342A24, accentColorHex = 0xFFB87333
        ),
        WeaponDef(
            id = "mp5k", name = "MP5K PHANTOM", weaponClass = WeaponClass.SMG,
            damage = 23f, fireRateRpm = 880, magSize = 32, reserveMags = 5,
            reloadSeconds = 1.65f, adsSeconds = 0.16f, rangeMeters = 32f,
            baseSpread = 0.038f, adsSpread = 0.013f, recoilPitch = 0.013f, recoilYaw = 0.008f,
            mobilitySpeed = 6.3f, bodyColorHex = 0xFF1F242C, accentColorHex = 0xFF38BDF8
        ),
        WeaponDef(
            id = "vector", name = "VECTOR X9", weaponClass = WeaponClass.SMG,
            damage = 20f, fireRateRpm = 1040, magSize = 25, reserveMags = 5,
            reloadSeconds = 1.55f, adsSeconds = 0.15f, rangeMeters = 26f,
            baseSpread = 0.045f, adsSpread = 0.016f, recoilPitch = 0.014f, recoilYaw = 0.010f,
            mobilitySpeed = 6.5f, bodyColorHex = 0xFF31353D, accentColorHex = 0xFFF59E0B
        ),
        WeaponDef(
            id = "m24", name = "M24 INTERVENTION", weaponClass = WeaponClass.SNIPER,
            damage = 92f, fireRateRpm = 58, magSize = 6, reserveMags = 5,
            reloadSeconds = 2.65f, adsSeconds = 0.34f, rangeMeters = 95f,
            baseSpread = 0.068f, adsSpread = 0.0018f, recoilPitch = 0.055f, recoilYaw = 0.008f,
            mobilitySpeed = 4.9f, isAuto = false, bodyColorHex = 0xFF2B322C, accentColorHex = 0xFF9CA3AF
        ),
        WeaponDef(
            id = "m870", name = "M870 BREACHER", weaponClass = WeaponClass.SHOTGUN,
            damage = 19f, fireRateRpm = 88, magSize = 8, reserveMags = 4,
            reloadSeconds = 2.4f, adsSeconds = 0.22f, rangeMeters = 18f,
            baseSpread = 0.085f, adsSpread = 0.058f, recoilPitch = 0.048f, recoilYaw = 0.015f,
            mobilitySpeed = 5.7f, pellets = 7, isAuto = false, bodyColorHex = 0xFF2E2F34, accentColorHex = 0xFFEF4444
        )
    )

    val secondaryWeapons: List<WeaponDef> = listOf(
        WeaponDef(
            id = "glock19", name = "G19 TACTICAL", weaponClass = WeaponClass.PISTOL,
            damage = 22f, fireRateRpm = 420, magSize = 15, reserveMags = 4,
            reloadSeconds = 1.25f, adsSeconds = 0.13f, rangeMeters = 24f,
            baseSpread = 0.036f, adsSpread = 0.014f, recoilPitch = 0.018f, recoilYaw = 0.007f,
            mobilitySpeed = 6.7f, isAuto = true, isPrimary = false, bodyColorHex = 0xFF23272F
        ),
        WeaponDef(
            id = "kimber45", name = ".45 TAC-OPS", weaponClass = WeaponClass.PISTOL,
            damage = 31f, fireRateRpm = 310, magSize = 9, reserveMags = 5,
            reloadSeconds = 1.35f, adsSeconds = 0.14f, rangeMeters = 26f,
            baseSpread = 0.032f, adsSpread = 0.012f, recoilPitch = 0.025f, recoilYaw = 0.008f,
            mobilitySpeed = 6.6f, isAuto = false, isPrimary = false, bodyColorHex = 0xFF34312C
        ),
        WeaponDef(
            id = "deagle50", name = "DESERT .50", weaponClass = WeaponClass.PISTOL,
            damage = 54f, fireRateRpm = 195, magSize = 7, reserveMags = 5,
            reloadSeconds = 1.65f, adsSeconds = 0.18f, rangeMeters = 36f,
            baseSpread = 0.045f, adsSpread = 0.010f, recoilPitch = 0.045f, recoilYaw = 0.014f,
            mobilitySpeed = 6.3f, isAuto = false, isPrimary = false, bodyColorHex = 0xFF7B8089
        )
    )

    val allWeapons: List<WeaponDef> = primaryWeapons + secondaryWeapons

    val attachments: List<AttachmentDef> = listOf(
        // Muzzle
        AttachmentDef("none_muzzle", AttachmentSlot.MUZZLE, "Standard Flash", "STD", "Factory muzzle device"),
        AttachmentDef("suppressor", AttachmentSlot.MUZZLE, "Monolithic Suppressor", "SUP", "Silences shots & hides flash", rangeBonus = 8f, controlBonus = 6f, recoilMultiplier = 0.88f, adsMultiplier = 1.06f, suppressed = true),
        AttachmentDef("compensator", AttachmentSlot.MUZZLE, "OWC Compensator", "CMP", "Tight horizontal & vertical recoil", controlBonus = 14f, accuracyBonus = 7f, recoilMultiplier = 0.72f, adsMultiplier = 1.05f),
        AttachmentDef("tac_brake", AttachmentSlot.MUZZLE, "Muzzle Brake", "BRK", "Crisp follow-up stability", controlBonus = 9f, mobilityBonus = 2f, recoilMultiplier = 0.82f),
        // Barrel
        AttachmentDef("std_barrel", AttachmentSlot.BARREL, "Standard Barrel", "STD", "Balanced factory barrel"),
        AttachmentDef("extended", AttachmentSlot.BARREL, "Marksman Extended", "EXT", "Boosts range, damage falloff & precision", rangeBonus = 14f, accuracyBonus = 10f, damageBonus = 4f, spreadMultiplier = 0.82f, adsMultiplier = 1.09f, mobilityBonus = -4f),
        AttachmentDef("short_cqb", AttachmentSlot.BARREL, "Short CQB Barrel", "CQB", "Faster ADS & agile strafe speed", mobilityBonus = 11f, adsMultiplier = 0.82f, rangeBonus = -6f, spreadMultiplier = 1.08f),
        AttachmentDef("heavy_fluted", AttachmentSlot.BARREL, "Heavy Fluted", "HVY", "Recoil control with armor punch", controlBonus = 10f, damageBonus = 2f, recoilMultiplier = 0.84f, mobilityBonus = -3f),
        // Optic
        AttachmentDef("iron_sights", AttachmentSlot.OPTIC, "Iron Sights", "IRN", "Open tactical sights · fastest ADS", mobilityBonus = 4f, adsMultiplier = 0.94f, zoomFov = 54f),
        AttachmentDef("red_dot", AttachmentSlot.OPTIC, "Red Dot Reflex", "RD", "Clean illuminated reflex sight", accuracyBonus = 7f, adsMultiplier = 1.02f, zoomFov = 48f),
        AttachmentDef("holo", AttachmentSlot.OPTIC, "EOTech Holo", "HOL", "Wide crisp holographic reticle", accuracyBonus = 9f, controlBonus = 3f, adsMultiplier = 1.04f, zoomFov = 46f),
        AttachmentDef("acog", AttachmentSlot.OPTIC, "3x ACOG Tactical", "3X", "Medium-long range magnified prism", accuracyBonus = 14f, rangeBonus = 8f, adsMultiplier = 1.12f, zoomFov = 32f),
        AttachmentDef("sniper_scope", AttachmentSlot.OPTIC, "6x Precision Scope", "6X", "High-magnification ballistic optics", accuracyBonus = 20f, rangeBonus = 16f, adsMultiplier = 1.20f, zoomFov = 19f),
        // Stock
        AttachmentDef("std_stock", AttachmentSlot.STOCK, "Factory Stock", "STD", "Balanced shoulder support"),
        AttachmentDef("no_stock", AttachmentSlot.STOCK, "No Stock", "NO", "Peak mobility & instant snap ADS", mobilityBonus = 16f, adsMultiplier = 0.78f, controlBonus = -10f, recoilMultiplier = 1.22f),
        AttachmentDef("tactical", AttachmentSlot.STOCK, "Tactical Skeleton", "TAC", "Balanced agility & stability", mobilityBonus = 8f, controlBonus = 6f, adsMultiplier = 0.88f, recoilMultiplier = 0.90f),
        AttachmentDef("heavy_stock", AttachmentSlot.STOCK, "Heavy Stabilizer", "STB", "Rock-solid steady fire", controlBonus = 15f, accuracyBonus = 8f, recoilMultiplier = 0.75f, mobilityBonus = -6f),
        // Underbarrel
        AttachmentDef("none_under", AttachmentSlot.UNDERBARREL, "Empty Rail", "STD", "No underbarrel attachment"),
        AttachmentDef("vertical_grip", AttachmentSlot.UNDERBARREL, "Vertical Foregrip", "VFG", "Cuts vertical recoil kick", controlBonus = 13f, recoilMultiplier = 0.78f, adsMultiplier = 1.04f),
        AttachmentDef("angled_grip", AttachmentSlot.UNDERBARREL, "Angled Grip", "AFG", "Snappier ADS & lateral control", mobilityBonus = 6f, controlBonus = 6f, adsMultiplier = 0.88f, recoilMultiplier = 0.88f),
        AttachmentDef("tac_laser", AttachmentSlot.UNDERBARREL, "OWC Laser Sight", "LSR", "Visible green laser tightens hipfire", accuracyBonus = 12f, mobilityBonus = 5f, spreadMultiplier = 0.68f, adsMultiplier = 0.86f, hasLaser = true),
        // Magazine
        AttachmentDef("std_mag", AttachmentSlot.MAGAZINE, "Standard Mag", "STD", "Factory magazine capacity"),
        AttachmentDef("extended_mag", AttachmentSlot.MAGAZINE, "Extended 45-Mag", "EXT", "+50% rounds before reload", magMultiplier = 1.5f, reloadMultiplier = 1.08f, mobilityBonus = -3f),
        AttachmentDef("fast_mag", AttachmentSlot.MAGAZINE, "Fast Reload Mag", "FST", "-35% tactical reload time", reloadMultiplier = 0.65f, mobilityBonus = 3f),
        AttachmentDef("fmj_mag", AttachmentSlot.MAGAZINE, "AP High-Grain Mag", "AP", "Armor-piercing rounds boost damage", damageBonus = 7f, rangeBonus = 6f, magMultiplier = 0.9f),
        // Perk
        AttachmentDef("none_perk", AttachmentSlot.PERK, "No Perk", "STD", "Standard combat configuration"),
        AttachmentDef("sleight", AttachmentSlot.PERK, "Sleight of Hand", "SOH", "Rapid magazine swap speed", reloadMultiplier = 0.76f),
        AttachmentDef("fmj_perk", AttachmentSlot.PERK, "FMJ Penetration", "FMJ", "Heavy impact stopping power", damageBonus = 5f, rangeBonus = 5f),
        AttachmentDef("quickdraw", AttachmentSlot.PERK, "Quickdraw", "QDW", "Blazing fast ADS transition", adsMultiplier = 0.80f, mobilityBonus = 5f),
        AttachmentDef("agile", AttachmentSlot.PERK, "Agile Sprint", "AGL", "Higher sprint & strafe speed", mobilityBonus = 12f)
    )

    val defaultLoadouts: List<LoadoutState> = listOf(
        LoadoutState(0, "ASSAULT ALPHA", "m4a1", "glock19", "suppressor", "extended", "red_dot", "tactical", "vertical_grip", "extended_mag", "quickdraw", "wraith"),
        LoadoutState(1, "HEAVY BREACH", "ak47", "deagle50", "compensator", "heavy_fluted", "holo", "heavy_stock", "angled_grip", "fmj_mag", "fmj_perk", "nomad"),
        LoadoutState(2, "CQB RUSH", "mp5k", "glock19", "tac_brake", "short_cqb", "red_dot", "no_stock", "tac_laser", "fast_mag", "agile", "specter"),
        LoadoutState(3, "RECON OVERWATCH", "m24", "kimber45", "suppressor", "extended", "sniper_scope", "heavy_stock", "tac_laser", "fast_mag", "sleight", "valkyrie"),
        LoadoutState(4, "CLOSE QUARTERS", "m870", "deagle50", "compensator", "short_cqb", "iron_sights", "tactical", "tac_laser", "extended_mag", "agile", "wraith")
    )

    fun mapById(id: String): MapDef = maps.firstOrNull { it.id == id } ?: maps.first()
    fun operatorById(id: String): OperatorDef = operators.firstOrNull { it.id == id } ?: operators.first()
    fun weaponById(id: String): WeaponDef = allWeapons.firstOrNull { it.id == id } ?: primaryWeapons.first()
    fun attachmentById(id: String): AttachmentDef = attachments.firstOrNull { it.id == id } ?: attachments.first()
    fun attachmentsForSlot(slot: AttachmentSlot): List<AttachmentDef> = attachments.filter { it.slot == slot }

    fun computeStats(weapon: WeaponDef, loadout: LoadoutState, applyAttachments: Boolean = true): ComputedWeaponStats {
        if (!applyAttachments) {
            return ComputedWeaponStats(
                damage = weapon.damage,
                fireRateRpm = weapon.fireRateRpm,
                magSize = weapon.magSize,
                reserveAmmo = weapon.magSize * weapon.reserveMags,
                reloadSeconds = weapon.reloadSeconds,
                adsSeconds = weapon.adsSeconds,
                rangeMeters = weapon.rangeMeters,
                baseSpread = weapon.baseSpread,
                adsSpread = weapon.adsSpread,
                recoilPitch = weapon.recoilPitch,
                recoilYaw = weapon.recoilYaw,
                mobilitySpeed = weapon.mobilitySpeed,
                suppressed = false,
                hasLaser = false,
                adsFov = 54f,
                statDamage = ((weapon.damage * weapon.pellets).coerceAtMost(100f)).roundToInt(),
                statFireRate = ((weapon.fireRateRpm / 11f).coerceIn(10f, 100f)).roundToInt(),
                statAccuracy = (100f - weapon.baseSpread * 750f).coerceIn(20f, 96f).roundToInt(),
                statMobility = ((weapon.mobilitySpeed / 6.9f) * 100f).coerceIn(30f, 100f).roundToInt(),
                statRange = ((weapon.rangeMeters / 95f) * 100f).coerceIn(18f, 98f).roundToInt(),
                statControl = (100f - weapon.recoilPitch * 1300f).coerceIn(22f, 95f).roundToInt()
            )
        }

        val equipped = AttachmentSlot.entries.map { attachmentById(loadout.attachmentFor(it)) }
        val dmgBonus = equipped.sumOf { it.damageBonus.toDouble() }.toFloat()
        val rngBonus = equipped.sumOf { it.rangeBonus.toDouble() }.toFloat()
        val accBonus = equipped.sumOf { it.accuracyBonus.toDouble() }.toFloat()
        val mobBonus = equipped.sumOf { it.mobilityBonus.toDouble() }.toFloat()
        val ctlBonus = equipped.sumOf { it.controlBonus.toDouble() }.toFloat()

        val magMul = equipped.fold(1f) { acc, a -> acc * a.magMultiplier }
        val rldMul = equipped.fold(1f) { acc, a -> acc * a.reloadMultiplier }
        val adsMul = equipped.fold(1f) { acc, a -> acc * a.adsMultiplier }
        val recMul = equipped.fold(1f) { acc, a -> acc * a.recoilMultiplier }
        val sprMul = equipped.fold(1f) { acc, a -> acc * a.spreadMultiplier }

        val finalMag = (weapon.magSize * magMul).roundToInt().coerceAtLeast(4)
        val optic = attachmentById(loadout.opticId)
        val defaultZoom = if (weapon.weaponClass == WeaponClass.SNIPER) 24f else 50f
        val adsFov = if (optic.zoomFov > 0f) optic.zoomFov else defaultZoom

        val finalDmg = (weapon.damage + dmgBonus).coerceAtLeast(10f)
        val finalRange = (weapon.rangeMeters + rngBonus).coerceAtLeast(12f)
        val finalMob = (weapon.mobilitySpeed + mobBonus * 0.06f).coerceIn(4.0f, 7.6f)
        val finalReload = (weapon.reloadSeconds * rldMul).coerceIn(0.85f, 3.6f)
        val finalAds = (weapon.adsSeconds * adsMul).coerceIn(0.09f, 0.55f)
        val finalRecoilPitch = (weapon.recoilPitch * recMul).coerceIn(0.006f, 0.09f)
        val finalRecoilYaw = (weapon.recoilYaw * recMul).coerceIn(0.003f, 0.04f)
        val finalBaseSpread = (weapon.baseSpread * sprMul).coerceIn(0.012f, 0.11f)
        val finalAdsSpread = (weapon.adsSpread * sprMul).coerceIn(0.001f, 0.07f)

        val baseAccuracy = (100f - weapon.baseSpread * 750f).coerceIn(20f, 92f)
        val baseControl = (100f - weapon.recoilPitch * 1300f).coerceIn(22f, 92f)
        val baseMobility = ((weapon.mobilitySpeed / 6.9f) * 100f).coerceIn(30f, 96f)
        val baseRange = ((weapon.rangeMeters / 95f) * 100f).coerceIn(18f, 95f)

        return ComputedWeaponStats(
            damage = finalDmg,
            fireRateRpm = weapon.fireRateRpm,
            magSize = finalMag,
            reserveAmmo = finalMag * weapon.reserveMags,
            reloadSeconds = finalReload,
            adsSeconds = finalAds,
            rangeMeters = finalRange,
            baseSpread = finalBaseSpread,
            adsSpread = finalAdsSpread,
            recoilPitch = finalRecoilPitch,
            recoilYaw = finalRecoilYaw,
            mobilitySpeed = finalMob,
            suppressed = equipped.any { it.suppressed },
            hasLaser = equipped.any { it.hasLaser },
            adsFov = adsFov,
            statDamage = ((finalDmg * weapon.pellets).coerceAtMost(100f)).roundToInt(),
            statFireRate = ((weapon.fireRateRpm / 11f).coerceIn(10f, 100f)).roundToInt(),
            statAccuracy = (baseAccuracy + accBonus).coerceIn(15f, 99f).roundToInt(),
            statMobility = (baseMobility + mobBonus).coerceIn(20f, 100f).roundToInt(),
            statRange = (baseRange + rngBonus * 0.85f).coerceIn(15f, 99f).roundToInt(),
            statControl = (baseControl + ctlBonus).coerceIn(15f, 99f).roundToInt()
        )
    }

    val botCallsigns: List<String> = listOf(
        "REAPER-7", "KESTREL", "FALCON-2", "VIPER-X", "IRONCLAD",
        "PHANTOM-4", "JACKAL", "SENTINEL", "SABER-9", "FROSTBYTE",
        "STRIKER", "HUNTER-6", "COBALT", "NOMAD-5", "SHADOW"
    )
}
