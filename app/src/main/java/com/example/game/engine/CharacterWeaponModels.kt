package com.example.game.engine

import com.example.game.data.GameCatalog
import com.example.game.data.LoadoutState
import com.example.game.data.OperatorDef
import com.example.game.data.WeaponClass
import com.example.game.data.WeaponDef

/**
 * Sculpted hierarchical 3D human operator meshes (rounded head, FAST ballistic helmet, dual NVGs,
 * tinted visor, comms headset, armored plate carrier vest with mag pouches, tactical backpack,
 * sculpted shoulders, articulated arms/hands, thighs with cargo pockets & holster, knee pads, boots).
 */
class OperatorParts(
    val head: GlMesh,
    val torso: GlMesh,
    val upperArm: GlMesh,
    val forearm: GlMesh,
    val thigh: GlMesh,
    val shin: GlMesh,
    val rifle: GlMesh
)

object CharacterMeshFactory {

    fun buildOperatorParts(op: OperatorDef): OperatorParts {
        val u = op.uniformColor
        val v = op.vestColor
        val h = op.helmetColor
        val a = op.accentColor
        val vis = op.visorColor
        val s = op.skinColor

        // 1. Head: realistic human cranium + balaclava + FAST ballistic helmet + NVG mount + visor + headset
        val headB = MeshBuilder()
        // Neck & dark balaclava collar
        headB.addCylinderY(0f, -0.06f, 0.04f, 0f, 0.072f, 0.065f, 10, v[0] * 0.85f, v[1] * 0.85f, v[2] * 0.85f)
        // Human jaw/face rounded sphere
        headB.addSphere(0f, 0.10f, 0.01f, 0.105f, 0.125f, 0.112f, 8, 12, s[0], s[1], s[2])
        // Balaclava lower face mask
        headB.addSphere(0f, 0.055f, 0.032f, 0.098f, 0.068f, 0.092f, 6, 10, v[0], v[1], v[2])
        // Tactical visor / ballistic goggles
        headB.addBox(0f, 0.125f, 0.095f, 0.165f, 0.058f, 0.052f, vis[0], vis[1], vis[2])
        headB.addBox(0f, 0.155f, 0.092f, 0.175f, 0.015f, 0.06f, h[0], h[1], h[2])
        // FAST Ballistic Helmet dome + brim
        headB.addSphere(0f, 0.168f, -0.008f, 0.132f, 0.112f, 0.142f, 8, 12, h[0], h[1], h[2])
        headB.addBox(0f, 0.168f, 0.118f, 0.068f, 0.045f, 0.038f, v[0] * 0.9f, v[1] * 0.9f, v[2] * 0.9f) // NVG shroud
        // Dual NVG tubes mounted on brow
        headB.addCylinderZ(-0.025f, 0.195f, 0.115f, 0.195f, 0.018f, 0.020f, 8, 0.14f, 0.15f, 0.17f)
        headB.addCylinderZ(0.025f, 0.195f, 0.115f, 0.195f, 0.018f, 0.020f, 8, 0.14f, 0.15f, 0.17f)
        headB.addCylinderZ(-0.025f, 0.195f, 0.195f, 0.205f, 0.014f, 0.014f, 8, a[0], a[1], a[2])
        headB.addCylinderZ(0.025f, 0.195f, 0.195f, 0.205f, 0.014f, 0.014f, 8, a[0], a[1], a[2])
        // Tactical ear-pro comms cups & mic boom
        headB.addBox(-0.125f, 0.115f, -0.01f, 0.04f, 0.075f, 0.075f, 0.12f, 0.13f, 0.15f)
        headB.addBox(0.125f, 0.115f, -0.01f, 0.04f, 0.075f, 0.075f, 0.12f, 0.13f, 0.15f)
        headB.addBox(-0.09f, 0.068f, 0.095f, 0.08f, 0.014f, 0.014f, 0.10f, 0.11f, 0.13f)

        // 2. Torso: athletic human chest + plate carrier + 3 rifle mag pouches + radio + tactical pack + belt rig
        val torsoB = MeshBuilder()
        // Core chest & waist taper
        torsoB.addCylinderY(0f, 0.0f, 0.24f, 0f, 0.155f, 0.178f, 10, u[0], u[1], u[2])
        torsoB.addCylinderY(0f, 0.24f, 0.56f, 0f, 0.178f, 0.205f, 10, u[0], u[1], u[2])
        // Sculpted upper shoulders
        torsoB.addSphere(-0.22f, 0.49f, 0f, 0.095f, 0.088f, 0.092f, 6, 8, u[0], u[1], u[2])
        torsoB.addSphere(0.22f, 0.49f, 0f, 0.095f, 0.088f, 0.092f, 6, 8, u[0], u[1], u[2])
        // Armored Plate Carrier Vest (front + back + shoulder straps)
        torsoB.addBox(0f, 0.34f, 0.105f, 0.31f, 0.36f, 0.14f, v[0], v[1], v[2])
        torsoB.addBox(0f, 0.34f, -0.105f, 0.31f, 0.36f, 0.13f, v[0], v[1], v[2])
        torsoB.addBox(-0.125f, 0.525f, 0f, 0.07f, 0.06f, 0.25f, v[0], v[1], v[2])
        torsoB.addBox(0.125f, 0.525f, 0f, 0.07f, 0.06f, 0.25f, v[0], v[1], v[2])
        // 3 Front magazine pouches + team accent chest patch
        torsoB.addBox(-0.088f, 0.23f, 0.185f, 0.065f, 0.115f, 0.048f, h[0], h[1], h[2])
        torsoB.addBox(0f, 0.23f, 0.185f, 0.065f, 0.115f, 0.048f, h[0], h[1], h[2])
        torsoB.addBox(0.088f, 0.23f, 0.185f, 0.065f, 0.115f, 0.048f, h[0], h[1], h[2])
        torsoB.addBox(0.0f, 0.425f, 0.182f, 0.11f, 0.048f, 0.02f, a[0], a[1], a[2])
        // Tactical combat belt & hip pouches
        torsoB.addCylinderY(0f, -0.02f, 0.07f, 0f, 0.168f, 0.168f, 10, 0.10f, 0.11f, 0.12f)
        torsoB.addBox(-0.17f, 0.02f, 0.05f, 0.055f, 0.095f, 0.10f, h[0], h[1], h[2])
        torsoB.addBox(0.17f, 0.02f, 0.05f, 0.055f, 0.095f, 0.10f, h[0], h[1], h[2])
        // Rear assault backpack & radio antenna
        torsoB.addBox(0f, 0.31f, -0.21f, 0.24f, 0.34f, 0.12f, h[0] * 0.92f, h[1] * 0.92f, h[2] * 0.92f)
        torsoB.addCylinderY(-0.095f, 0.46f, 0.72f, -0.17f, 0.008f, 0.005f, 6, 0.08f, 0.08f, 0.09f)

        // 3. Upper Arm (pivot at shoulder y=0, extends down to -0.28)
        val uArmB = MeshBuilder()
        uArmB.addCylinderY(0f, -0.28f, 0f, 0f, 0.058f, 0.072f, 8, u[0], u[1], u[2])
        uArmB.addBox(0f, -0.07f, 0f, 0.135f, 0.11f, 0.125f, v[0], v[1], v[2]) // shoulder armor pad

        // 4. Forearm + tactical glove (pivot at elbow y=0, extends down to -0.27)
        val fArmB = MeshBuilder()
        fArmB.addCylinderY(0f, -0.20f, 0f, 0f, 0.048f, 0.058f, 8, u[0] * 0.95f, u[1] * 0.95f, u[2] * 0.95f)
        fArmB.addBox(0f, -0.04f, 0f, 0.105f, 0.085f, 0.105f, v[0], v[1], v[2]) // elbow pad
        fArmB.addBox(0f, -0.245f, 0.005f, 0.078f, 0.085f, 0.092f, 0.11f, 0.12f, 0.13f) // gloved hand

        // 5. Thigh (pivot at hip y=0, extends down to -0.43) + cargo pocket
        val thighB = MeshBuilder()
        thighB.addCylinderY(0f, -0.43f, 0f, 0f, 0.078f, 0.104f, 8, u[0], u[1], u[2])
        thighB.addBox(0.085f, -0.18f, 0.01f, 0.048f, 0.14f, 0.10f, v[0], v[1], v[2]) // thigh holster/pocket

        // 6. Shin + armored knee pad + laced combat boot (pivot at knee y=0, extends down to -0.45)
        val shinB = MeshBuilder()
        shinB.addSphere(0f, 0f, 0.052f, 0.068f, 0.068f, 0.055f, 6, 8, 0.12f, 0.13f, 0.15f) // knee pad
        shinB.addCylinderY(0f, -0.34f, 0f, 0f, 0.062f, 0.078f, 8, u[0] * 0.9f, u[1] * 0.9f, u[2] * 0.9f)
        shinB.addBox(0f, -0.40f, 0.045f, 0.122f, 0.11f, 0.23f, 0.10f, 0.10f, 0.11f) // tactical combat boot

        // 7. Compact 3rd-person assault rifle silhouette
        val rifleB = MeshBuilder()
        rifleB.addBox(0f, 0f, 0.14f, 0.055f, 0.085f, 0.42f, 0.18f, 0.20f, 0.23f)
        rifleB.addBox(0f, -0.09f, 0.16f, 0.042f, 0.15f, 0.075f, 0.14f, 0.15f, 0.17f) // mag
        rifleB.addBox(0f, -0.08f, 0.02f, 0.04f, 0.11f, 0.055f, 0.12f, 0.13f, 0.15f) // pistol grip
        rifleB.addBox(0f, 0.005f, -0.17f, 0.048f, 0.10f, 0.22f, 0.14f, 0.15f, 0.17f) // stock
        rifleB.addCylinderZ(0f, 0.015f, 0.34f, 0.62f, 0.016f, 0.014f, 8, 0.12f, 0.13f, 0.15f) // barrel
        rifleB.addBox(0f, 0.062f, 0.10f, 0.038f, 0.042f, 0.08f, 0.16f, 0.18f, 0.20f) // optic

        return OperatorParts(
            head = headB.build(),
            torso = torsoB.build(),
            upperArm = uArmB.build(),
            forearm = fArmB.build(),
            thigh = thighB.build(),
            shin = shinB.build(),
            rifle = rifleB.build()
        )
    }
}

/**
 * Modular 3D First-Person Weapon + Attachment builder.
 * Every attachment chosen in Gunsmith literally appears on the 3D weapon both in the Gunsmith
 * turntable preview AND in first-person gameplay!
 */
class FirstPersonWeaponMesh(
    val bodyMesh: GlMesh,
    val handsMesh: GlMesh,
    val muzzleZ: Float,
    val opticY: Float,
    val opticZ: Float,
    val laserOriginX: Float,
    val laserOriginY: Float,
    val laserOriginZ: Float,
    val hasLaser: Boolean,
    val hasRedDot: Boolean,
    val hasHolo: Boolean,
    val hasScope: Boolean
)

object WeaponMeshFactory {

    fun build(weapon: WeaponDef, loadout: LoadoutState, includeHands: Boolean = true): FirstPersonWeaponMesh {
        val mb = MeshBuilder()
        val bodyR = ((weapon.bodyColorHex shr 16) and 0xFF) / 255f
        val bodyG = ((weapon.bodyColorHex shr 8) and 0xFF) / 255f
        val bodyB = (weapon.bodyColorHex and 0xFF) / 255f
        val accR = ((weapon.accentColorHex shr 16) and 0xFF) / 255f
        val accG = ((weapon.accentColorHex shr 8) and 0xFF) / 255f
        val accB = (weapon.accentColorHex and 0xFF) / 255f

        val metalR = 0.20f; val metalG = 0.22f; val metalB = 0.26f
        val darkR = 0.11f; val darkG = 0.12f; val darkB = 0.14f

        val isPistol = weapon.weaponClass == WeaponClass.PISTOL
        val isSniper = weapon.weaponClass == WeaponClass.SNIPER
        val isSmg = weapon.weaponClass == WeaponClass.SMG
        val isShotgun = weapon.weaponClass == WeaponClass.SHOTGUN

        val receiverLen = when {
            isPistol -> 0.24f
            isSmg -> 0.34f
            isSniper -> 0.56f
            isShotgun -> 0.48f
            else -> 0.44f
        }
        val recZ0 = -receiverLen * 0.38f
        val recZ1 = receiverLen * 0.62f

        // Upper & lower receiver sculpted blocks
        val recH = if (isPistol) 0.055f else 0.088f
        val recW = if (isPistol) 0.042f else 0.068f
        mb.addBox(0f, 0.01f, (recZ0 + recZ1) * 0.5f, recW, recH, receiverLen, bodyR, bodyG, bodyB)
        // Picatinny top rail
        if (!isPistol) {
            mb.addBox(0f, 0.058f, (recZ0 + recZ1) * 0.5f, 0.036f, 0.016f, receiverLen * 0.92f, darkR, darkG, darkB)
            // Accent anodized charging handle / bolt trim
            mb.addBox(recW * 0.52f, 0.025f, recZ0 + 0.09f, 0.016f, 0.018f, 0.065f, accR, accG, accB)
        }
        // Pistol grip (angled look using stepped offset)
        val gripZ = recZ0 + if (isPistol) 0.04f else 0.08f
        mb.addBox(0f, -0.075f, gripZ, 0.044f, 0.13f, 0.062f, darkR, darkG, darkB)
        // Trigger guard
        mb.addBox(0f, -0.052f, gripZ + 0.058f, 0.022f, 0.012f, 0.065f, metalR, metalG, metalB)

        // Barrel length based on Barrel attachment
        val baseBarrelLen = when {
            isPistol -> 0.09f
            isSmg -> 0.16f
            isSniper -> 0.42f
            isShotgun -> 0.28f
            else -> 0.24f
        }
        val barrelLen = when (loadout.barrelId) {
            "extended" -> baseBarrelLen * 1.38f
            "short_cqb" -> baseBarrelLen * 0.68f
            "heavy_fluted" -> baseBarrelLen * 1.12f
            else -> baseBarrelLen
        }
        val barrelR = if (loadout.barrelId == "heavy_fluted") 0.022f else if (isSniper) 0.018f else 0.015f
        val barrelStart = recZ1 - 0.02f
        val barrelEnd = barrelStart + barrelLen

        // Handguard shroud
        if (!isPistol) {
            val hgLen = (barrelLen * 0.68f).coerceAtLeast(0.10f)
            mb.addBox(0f, 0.012f, barrelStart + hgLen * 0.45f, if (isShotgun) 0.062f else 0.058f, 0.068f, hgLen, bodyR * 0.9f, bodyG * 0.9f, bodyB * 0.9f)
            if (isShotgun) {
                mb.addCylinderZ(0f, -0.028f, barrelStart, barrelEnd - 0.02f, 0.020f, 0.020f, 10, metalR, metalG, metalB) // tube mag
            }
        }
        // Main barrel tube
        mb.addCylinderZ(0f, 0.022f, barrelStart, barrelEnd, barrelR, barrelR * 0.92f, 10, metalR, metalG, metalB)

        // Muzzle Attachment
        var muzzleZ = barrelEnd
        when (loadout.muzzleId) {
            "suppressor" -> {
                val supLen = if (isPistol) 0.15f else 0.21f
                mb.addCylinderZ(0f, 0.022f, barrelEnd - 0.01f, barrelEnd + supLen, 0.028f, 0.028f, 12, 0.12f, 0.13f, 0.15f)
                mb.addCylinderZ(0f, 0.022f, barrelEnd + 0.01f, barrelEnd + 0.03f, 0.031f, 0.031f, 12, accR, accG, accB)
                muzzleZ = barrelEnd + supLen
            }
            "compensator" -> {
                mb.addBox(0f, 0.022f, barrelEnd + 0.038f, 0.044f, 0.044f, 0.08f, darkR, darkG, darkB)
                mb.addBox(0f, 0.042f, barrelEnd + 0.04f, 0.038f, 0.014f, 0.05f, accR, accG, accB)
                muzzleZ = barrelEnd + 0.078f
            }
            "tac_brake" -> {
                mb.addCylinderZ(0f, 0.022f, barrelEnd, barrelEnd + 0.068f, 0.025f, 0.021f, 10, metalR, metalG, metalB)
                muzzleZ = barrelEnd + 0.068f
            }
        }

        // Stock Attachment (non-pistol)
        if (!isPistol) {
            when (loadout.stockId) {
                "no_stock" -> {
                    mb.addCylinderZ(0f, 0.01f, recZ0 - 0.06f, recZ0 + 0.01f, 0.022f, 0.022f, 8, metalR, metalG, metalB)
                }
                "tactical" -> {
                    mb.addBox(0f, 0.012f, recZ0 - 0.12f, 0.028f, 0.028f, 0.22f, metalR, metalG, metalB)
                    mb.addBox(0f, -0.022f, recZ0 - 0.21f, 0.048f, 0.125f, 0.045f, darkR, darkG, darkB)
                    mb.addBox(0f, -0.015f, recZ0 - 0.10f, 0.024f, 0.020f, 0.16f, accR, accG, accB)
                }
                "heavy_stock" -> {
                    mb.addBox(0f, -0.005f, recZ0 - 0.135f, 0.056f, 0.115f, 0.26f, bodyR * 0.9f, bodyG * 0.9f, bodyB * 0.9f)
                    mb.addBox(0f, -0.012f, recZ0 - 0.265f, 0.058f, 0.135f, 0.032f, darkR, darkG, darkB)
                }
                else -> {
                    mb.addBox(0f, 0.008f, recZ0 - 0.11f, 0.044f, 0.088f, 0.22f, darkR, darkG, darkB)
                }
            }
        }

        // Magazine Attachment
        if (!isPistol) {
            val magZ = recZ0 + receiverLen * 0.56f
            when (loadout.magazineId) {
                "extended_mag" -> {
                    mb.addBox(0f, -0.115f, magZ + 0.02f, 0.042f, 0.215f, 0.072f, darkR, darkG, darkB)
                    mb.addBox(0f, -0.21f, magZ + 0.02f, 0.046f, 0.028f, 0.078f, accR, accG, accB)
                }
                "fast_mag" -> {
                    mb.addBox(0f, -0.095f, magZ + 0.01f, 0.042f, 0.17f, 0.068f, metalR, metalG, metalB)
                    mb.addBox(0f, -0.165f, magZ + 0.01f, 0.048f, 0.026f, 0.076f, 0.22f, 0.74f, 0.97f)
                }
                "fmj_mag" -> {
                    mb.addBox(0f, -0.095f, magZ + 0.01f, 0.042f, 0.165f, 0.068f, 0.34f, 0.26f, 0.16f)
                    mb.addBox(0f, -0.16f, magZ + 0.01f, 0.046f, 0.025f, 0.072f, accR, accG, accB)
                }
                else -> {
                    val magColorR = if (weapon.id == "ak47") 0.42f else darkR
                    val magColorG = if (weapon.id == "ak47") 0.25f else darkG
                    val magColorB = if (weapon.id == "ak47") 0.14f else darkB
                    mb.addBox(0f, -0.092f, magZ + 0.01f, 0.040f, 0.165f, 0.066f, magColorR, magColorG, magColorB)
                }
            }
        }

        // Underbarrel Attachment
        var hasLaser = false
        val laserX = 0.048f
        val laserY = 0.014f
        val laserZ = barrelStart + 0.13f
        if (!isPistol) {
            when (loadout.underbarrelId) {
                "vertical_grip" -> {
                    mb.addCylinderY(0f, -0.135f, -0.02f, barrelStart + 0.09f, 0.022f, 0.024f, 8, darkR, darkG, darkB)
                }
                "angled_grip" -> {
                    mb.addBox(0f, -0.052f, barrelStart + 0.09f, 0.044f, 0.062f, 0.105f, darkR, darkG, darkB)
                }
                "tac_laser" -> {
                    hasLaser = true
                    mb.addBox(0.045f, 0.014f, barrelStart + 0.08f, 0.032f, 0.030f, 0.095f, darkR, darkG, darkB)
                    mb.addCylinderZ(0.048f, 0.014f, barrelStart + 0.12f, barrelStart + 0.135f, 0.008f, 0.008f, 8, 0.15f, 1.0f, 0.35f)
                }
            }
        }

        // Optic Attachment (sits on top rail)
        val opticZ = (recZ0 + recZ1) * 0.44f
        var opticY = 0.088f
        var hasRedDot = false
        var hasHolo = false
        var hasScope = false
        when (loadout.opticId) {
            "red_dot" -> {
                hasRedDot = true
                opticY = 0.096f
                mb.addBox(0f, 0.072f, opticZ, 0.052f, 0.016f, 0.076f, darkR, darkG, darkB)
                mb.addBox(-0.024f, 0.102f, opticZ, 0.009f, 0.052f, 0.068f, darkR, darkG, darkB)
                mb.addBox(0.024f, 0.102f, opticZ, 0.009f, 0.052f, 0.068f, darkR, darkG, darkB)
                mb.addBox(0f, 0.125f, opticZ, 0.056f, 0.009f, 0.068f, darkR, darkG, darkB)
            }
            "holo" -> {
                hasHolo = true
                opticY = 0.102f
                mb.addBox(0f, 0.075f, opticZ, 0.064f, 0.022f, 0.095f, darkR, darkG, darkB)
                mb.addBox(-0.030f, 0.112f, opticZ, 0.012f, 0.062f, 0.086f, metalR, metalG, metalB)
                mb.addBox(0.030f, 0.112f, opticZ, 0.012f, 0.062f, 0.086f, metalR, metalG, metalB)
                mb.addBox(0f, 0.138f, opticZ, 0.072f, 0.012f, 0.086f, metalR, metalG, metalB)
            }
            "acog" -> {
                hasScope = true
                opticY = 0.110f
                mb.addBox(0f, 0.078f, opticZ, 0.042f, 0.028f, 0.11f, darkR, darkG, darkB)
                mb.addCylinderZ(0f, 0.112f, opticZ - 0.075f, opticZ + 0.095f, 0.028f, 0.034f, 12, metalR, metalG, metalB)
                mb.addCylinderZ(0f, 0.112f, opticZ + 0.095f, opticZ + 0.102f, 0.027f, 0.027f, 12, 0.18f, 0.48f, 0.72f)
            }
            "sniper_scope" -> {
                hasScope = true
                opticY = 0.118f
                mb.addBox(-0.00f, 0.080f, opticZ - 0.04f, 0.034f, 0.036f, 0.028f, darkR, darkG, darkB)
                mb.addBox(0.00f, 0.080f, opticZ + 0.08f, 0.034f, 0.036f, 0.028f, darkR, darkG, darkB)
                mb.addCylinderZ(0f, 0.118f, opticZ - 0.13f, opticZ + 0.18f, 0.028f, 0.040f, 14, darkR, darkG, darkB)
                mb.addCylinderZ(0f, 0.118f, opticZ + 0.02f, opticZ + 0.038f, 0.036f, 0.036f, 12, accR, accG, accB)
            }
            else -> {
                // Crisp open iron sights
                mb.addBox(0f, 0.076f, recZ0 + 0.04f, 0.038f, 0.034f, 0.028f, darkR, darkG, darkB)
                mb.addBox(0f, 0.072f, barrelEnd - 0.03f, 0.012f, 0.046f, 0.016f, accR, accG, accB)
                opticY = 0.086f
            }
        }

        // First-person gloved tactical human hands & forearms gripping the weapon
        val handsB = MeshBuilder()
        if (includeHands) {
            val op = GameCatalog.operatorById(loadout.operatorId)
            val u = op.uniformColor
            val gR = 0.14f; val gG = 0.15f; val gB = 0.17f
            // Right forearm + gloved hand on pistol grip
            handsB.addBox(0.06f, -0.14f, gripZ - 0.08f, 0.088f, 0.085f, 0.24f, u[0], u[1], u[2])
            handsB.addBox(0.018f, -0.08f, gripZ + 0.01f, 0.072f, 0.076f, 0.082f, gR, gG, gB)
            // Left forearm + gloved hand supporting handguard / vertical grip
            val suppZ = if (isPistol) gripZ + 0.04f else barrelStart + 0.10f
            handsB.addBox(-0.11f, -0.12f, suppZ - 0.14f, 0.092f, 0.086f, 0.28f, u[0], u[1], u[2])
            handsB.addBox(-0.022f, -0.042f, suppZ, 0.076f, 0.068f, 0.095f, gR, gG, gB)
        }

        return FirstPersonWeaponMesh(
            bodyMesh = mb.build(),
            handsMesh = handsB.build(),
            muzzleZ = muzzleZ,
            opticY = opticY,
            opticZ = opticZ,
            laserOriginX = laserX,
            laserOriginY = laserY,
            laserOriginZ = laserZ,
            hasLaser = hasLaser,
            hasRedDot = hasRedDot,
            hasHolo = hasHolo,
            hasScope = hasScope
        )
    }
}
