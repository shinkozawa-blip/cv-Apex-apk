package com.example.game.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.data.GameCatalog
import com.example.game.data.GameMode
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Full 3D OpenGL ES 2.0 FPS Renderer:
 * - Procedural sky dome + sunlit atmospheric arena
 * - Hierarchical articulated 3D human operators with full skeletal combat animations
 * - Muzzle flashes, tracers, flying sparks/casings, frag grenades, glowing hardpoint zone
 * - Animated first-person gloved arms + modular weapon with live visual attachments
 */
class ZeroBreachRenderer(
    private val engine: GameWorldEngine,
    private val onHudTick: (HudSnapshot) -> Unit
) : GLSurfaceView.Renderer {

    private var litProgram = 0
    private var unlitProgram = 0
    private val textures = TextureFactory()

    // Lit shader handles
    private var lMvp = 0; private var lModel = 0; private var lTex = 0
    private var lPos = 0; private var lNorm = 0; private var lUv = 0; private var lCol = 0
    private var lSunDir = 0; private var lSunCol = 0; private var lAmbCol = 0
    private var lFogCol = 0; private var lFogDen = 0; private var lCamPos = 0
    private var lTint = 0; private var lMuzzlePos = 0; private var lMuzzlePow = 0; private var lSpec = 0

    // Unlit shader handles
    private var uMvp = 0; private var uTex = 0; private var uTint = 0
    private var uPos = 0; private var uUv = 0; private var uCol = 0

    // Cached 3D meshes
    private lateinit var skyDome: GlMesh
    private lateinit var unitCube: GlMesh
    private lateinit var unitSphere: GlMesh
    private lateinit var zoneRingMesh: GlMesh
    private val operatorPartsMap = mutableMapOf<String, OperatorParts>()
    private var primaryWeaponMesh: FirstPersonWeaponMesh? = null
    private var secondaryWeaponMesh: FirstPersonWeaponMesh? = null

    // Matrices (zero allocation per frame)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tempMatrix = FloatArray(16)
    private val partMatrix = FloatArray(16)

    // Dynamic line/tracer buffer
    private val lineFloats = FloatArray(16)
    private val lineBuffer = ByteBuffer.allocateDirect(lineFloats.size * 4)
        .order(ByteOrder.nativeOrder()).asFloatBuffer()

    private var viewWidth = 1280
    private var viewHeight = 720
    private var aspectRatio = 16f / 9f
    private var lastFrameNs = 0L
    private var fpsAccum = 0f
    private var fpsFrames = 0
    private var measuredFps = 60
    private var hudEmitAccum = 0f
    private var totalTime = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        val fc = engine.mapDef.fogColor
        GLES20.glClearColor(fc[0], fc[1], fc[2], 1f)

        litProgram = FpsShaders.createProgram(FpsShaders.LIT_VERTEX_SHADER, FpsShaders.LIT_FRAGMENT_SHADER)
        unlitProgram = FpsShaders.createProgram(FpsShaders.UNLIT_VERTEX_SHADER, FpsShaders.UNLIT_FRAGMENT_SHADER)

        lMvp = GLES20.glGetUniformLocation(litProgram, "uMVPMatrix")
        lModel = GLES20.glGetUniformLocation(litProgram, "uModelMatrix")
        lTex = GLES20.glGetUniformLocation(litProgram, "uTexture")
        lPos = GLES20.glGetAttribLocation(litProgram, "aPosition")
        lNorm = GLES20.glGetAttribLocation(litProgram, "aNormal")
        lUv = GLES20.glGetAttribLocation(litProgram, "aTexCoord")
        lCol = GLES20.glGetAttribLocation(litProgram, "aColor")
        lSunDir = GLES20.glGetUniformLocation(litProgram, "uSunDir")
        lSunCol = GLES20.glGetUniformLocation(litProgram, "uSunColor")
        lAmbCol = GLES20.glGetUniformLocation(litProgram, "uAmbientColor")
        lFogCol = GLES20.glGetUniformLocation(litProgram, "uFogColor")
        lFogDen = GLES20.glGetUniformLocation(litProgram, "uFogDensity")
        lCamPos = GLES20.glGetUniformLocation(litProgram, "uCameraPos")
        lTint = GLES20.glGetUniformLocation(litProgram, "uTint")
        lMuzzlePos = GLES20.glGetUniformLocation(litProgram, "uMuzzlePos")
        lMuzzlePow = GLES20.glGetUniformLocation(litProgram, "uMuzzlePower")
        lSpec = GLES20.glGetUniformLocation(litProgram, "uSpecular")

        uMvp = GLES20.glGetUniformLocation(unlitProgram, "uMVPMatrix")
        uTex = GLES20.glGetUniformLocation(unlitProgram, "uTexture")
        uTint = GLES20.glGetUniformLocation(unlitProgram, "uTint")
        uPos = GLES20.glGetAttribLocation(unlitProgram, "aPosition")
        uUv = GLES20.glGetAttribLocation(unlitProgram, "aTexCoord")
        uCol = GLES20.glGetAttribLocation(unlitProgram, "aColor")

        textures.loadAll()

        skyDome = MeshBuilder().apply {
            addSphere(0f, 0f, 0f, 120f, 95f, 120f, stacks = 12, slices = 20, insideOut = true)
        }.build()
        unitCube = MeshBuilder().apply {
            addBox(0f, 0f, 0f, 1f, 1f, 1f, 1f, 1f, 1f, 1f, 1f)
        }.build()
        unitSphere = MeshBuilder().apply {
            addSphere(0f, 0f, 0f, 0.5f, 0.5f, 0.5f, 6, 8, 1f, 1f, 1f)
        }.build()
        zoneRingMesh = MeshBuilder().apply {
            addCylinderY(0f, 0.04f, 0.95f, 0f, 4.7f, 4.7f, 28, 1f, 1f, 1f, 0.30f, caps = false)
        }.build()

        operatorPartsMap.clear()
        for (op in GameCatalog.operators) {
            operatorPartsMap[op.id] = CharacterMeshFactory.buildOperatorParts(op)
        }

        primaryWeaponMesh = WeaponMeshFactory.build(
            GameCatalog.weaponById(engine.loadout.primaryWeaponId),
            engine.loadout,
            includeHands = true
        )
        secondaryWeaponMesh = WeaponMeshFactory.build(
            GameCatalog.weaponById(engine.loadout.secondaryWeaponId),
            engine.loadout,
            includeHands = true
        )

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        aspectRatio = viewWidth.toFloat() / viewHeight.toFloat()
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        totalTime += dt

        fpsAccum += dt
        fpsFrames++
        if (fpsAccum >= 0.5f) {
            measuredFps = (fpsFrames / fpsAccum).toInt().coerceIn(1, 144)
            fpsAccum = 0f
            fpsFrames = 0
        }

        engine.step(dt, measuredFps)

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.05f) { // ~20Hz crisp HUD state emission
            hudEmitAccum = 0f
            onHudTick(engine.snapshot())
        }

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Dynamic FOV for crisp ADS zoom + sprint warp
        val baseFov = engine.settings.fieldOfView.coerceIn(58f, 95f)
        val adsFov = engine.activeStats.adsFov
        val sprintBoost = if (engine.isPlayerSprinting) 5.5f else 0f
        val curFov = baseFov + sprintBoost + (adsFov - baseFov) * engine.adsBlend
        Matrix.perspectiveM(projMatrix, 0, curFov, aspectRatio, 0.12f, 220f)

        // Camera position with head bob + recoil shake
        val shakeX = if (engine.cameraShake > 0.01f) (Random.nextFloat() - 0.5f) * engine.cameraShake * 0.09f else 0f
        val shakeY = if (engine.cameraShake > 0.01f) (Random.nextFloat() - 0.5f) * engine.cameraShake * 0.09f else 0f
        val bobY = if (engine.playerAlive && engine.adsBlend < 0.5f) sin(engine.walkBobTime * 2f) * 0.032f else 0f
        val camX = engine.playerX + shakeX
        val camY = engine.playerY + engine.eyeHeight + bobY + shakeY
        val camZ = engine.playerZ

        val lookX = camX + sin(engine.playerYaw) * cos(engine.playerPitch)
        val lookY = camY + sin(engine.playerPitch)
        val lookZ = camZ + cos(engine.playerYaw) * cos(engine.playerPitch)
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // 1. Sky Dome
        drawSkyDome(camX, camY, camZ)

        // 2. Lit World Pass
        GLES20.glUseProgram(litProgram)
        val map = engine.mapDef
        GLES20.glUniform3f(lSunDir, map.sunDir[0], map.sunDir[1], map.sunDir[2])
        GLES20.glUniform3f(lSunCol, map.sunColor[0], map.sunColor[1], map.sunColor[2])
        GLES20.glUniform3f(lAmbCol, map.ambientColor[0], map.ambientColor[1], map.ambientColor[2])
        GLES20.glUniform3f(lFogCol, map.fogColor[0], map.fogColor[1], map.fogColor[2])
        val fogBase = if (engine.mapId == "overpass") 0.018f else 0.013f
        GLES20.glUniform1f(lFogDen, fogBase * engine.settings.graphicsQuality.fogDetail)
        GLES20.glUniform3f(lCamPos, camX, camY, camZ)

        val muzzleWorldX = camX + sin(engine.playerYaw) * 0.8f
        val muzzleWorldY = camY - 0.1f
        val muzzleWorldZ = camZ + cos(engine.playerYaw) * 0.8f
        GLES20.glUniform3f(lMuzzlePos, muzzleWorldX, muzzleWorldY, muzzleWorldZ)
        GLES20.glUniform1f(lMuzzlePow, if (engine.muzzleFlashTimer > 0f) 2.2f else 0f)
        GLES20.glUniform1f(lSpec, 0.14f)

        // Draw batched arena meshes
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(lModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(lMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(lTint, 1f, 1f, 1f, 1f)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1i(lTex, 0)

        for ((texId, mesh) in engine.arena.meshesByTex) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.get(texId))
            mesh.bindAndDraw(lPos, lNorm, lUv, lCol)
        }

        // 3. Draw Articulated 3D Human Operators (bots + online players)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.get(TexId.FABRIC))
        GLES20.glUniform1f(lSpec, 0.24f)
        for (c in engine.combatants) {
            drawCombatant(c)
        }

        // 4. Draw Live Grenades
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.get(TexId.GUNMETAL))
        for (g in engine.grenades) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, g.x, g.y, g.z)
            Matrix.scaleM(modelMatrix, 0, 0.18f, 0.24f, 0.18f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(lModel, 1, false, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(lMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(lTint, 0.35f, 0.42f, 0.28f, 1f)
            unitSphere.bindAndDraw(lPos, lNorm, lUv, lCol)
        }

        // 5. Unlit VFX Pass (tracers, sparks, hardpoint zone, muzzle flashes, team pips)
        drawVfxPass()

        // 6. First-Person Gloved Human Hands & Modular Weapon (cleared depth so gun never clips walls!)
        if (engine.playerAlive && !(engine.showSniperScopeOverlay())) {
            GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
            drawFirstPersonWeapon(camX, camY, camZ)
        }
    }

    private fun GameWorldEngine.showSniperScopeOverlay(): Boolean =
        (loadout.opticId == "sniper_scope" || activeWeapon.id == "m24") && adsBlend > 0.78f && usingPrimary

    private fun drawSkyDome(camX: Float, camY: Float, camZ: Float) {
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(unlitProgram)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, camX, camY * 0.2f - 4f, camZ)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(uTint, 1f, 1f, 1f, 1f)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.get(if (engine.mapId == "overpass") TexId.SKY_URBAN else TexId.SKY_DESERT))
        GLES20.glUniform1i(uTex, 0)
        skyDome.bindAndDraw(uPos, -1, uUv, uCol)
        GLES20.glDepthMask(true)
    }

    private fun drawCombatant(c: Combatant) {
        val parts = operatorPartsMap[c.operatorId] ?: operatorPartsMap.values.first()
        val yawDeg = Math.toDegrees(c.yaw.toDouble()).toFloat()
        val pitchDeg = Math.toDegrees(c.pitch.toDouble()).toFloat()

        // Hit flinch white-red flash tint
        if (c.hitFlinch > 0.05f) {
            GLES20.glUniform4f(lTint, 1f, 0.75f, 0.75f, 1f)
        } else {
            GLES20.glUniform4f(lTint, 1f, 1f, 1f, 1f)
        }

        // Root matrix
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, c.x, c.y, c.z)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)

        // Death ragdoll collapse animation
        if (!c.alive) {
            val fall = (c.deathTimer / 0.55f).coerceIn(0f, 1f)
            val eased = 1f - (1f - fall) * (1f - fall)
            Matrix.translateM(modelMatrix, 0, 0f, -0.18f * eased, -0.35f * eased)
            Matrix.rotateM(modelMatrix, 0, -86f * eased, 1f, 0f, 0f)
        }

        val moving = c.speed > 0.35f && c.alive
        val swingAmp = if (!moving) 0f else if (c.sprinting) 38f else 24f
        val legSwing = sin(c.animCycle) * swingAmp
        val kneeBendL = if (c.crouching) 42f else if (moving) (sin(c.animCycle + 1.2f) * 20f).coerceAtLeast(0f) else 4f
        val kneeBendR = if (c.crouching) 42f else if (moving) (sin(c.animCycle + PI.toFloat() + 1.2f) * 20f).coerceAtLeast(0f) else 4f
        val breathe = if (c.alive) sin(totalTime * 2.2f + c.id.hashCode()) * 0.015f else 0f
        val crouchDrop = if (c.crouching) -0.30f else 0f
        val bobY = if (moving) kotlin.math.abs(sin(c.animCycle)) * 0.045f else breathe
        val hipY = 0.88f + crouchDrop + bobY
        val leanForward = when {
            !c.alive -> 0f
            c.sprinting -> 14f
            c.crouching -> 18f
            else -> 4f
        } - c.hitFlinch * 14f

        // Torso
        System.arraycopy(modelMatrix, 0, tempMatrix, 0, 16)
        Matrix.translateM(tempMatrix, 0, 0f, hipY, 0f)
        Matrix.rotateM(tempMatrix, 0, leanForward, 1f, 0f, 0f)
        drawLitPart(parts.torso, tempMatrix)

        // Head (tracks aim pitch slightly)
        System.arraycopy(tempMatrix, 0, partMatrix, 0, 16)
        Matrix.translateM(partMatrix, 0, 0f, 0.56f, 0f)
        Matrix.rotateM(partMatrix, 0, -pitchDeg * 0.45f, 1f, 0f, 0f)
        drawLitPart(parts.head, partMatrix)

        // Right Arm + Weapon Aiming Rig
        val recoilKick = if (c.firingTimer > 0f) 0.045f else 0f
        System.arraycopy(tempMatrix, 0, partMatrix, 0, 16)
        Matrix.translateM(partMatrix, 0, -0.24f, 0.46f, 0.02f)
        Matrix.rotateM(partMatrix, 0, -78f - pitchDeg * 0.65f, 1f, 0f, 0f)
        Matrix.rotateM(partMatrix, 0, -14f, 0f, 1f, 0f)
        drawLitPart(parts.upperArm, partMatrix)
        Matrix.translateM(partMatrix, 0, 0f, -0.26f, 0f)
        Matrix.rotateM(partMatrix, 0, -24f, 1f, 0f, 0f)
        drawLitPart(parts.forearm, partMatrix)

        // Left Support Arm reaching toward rifle handguard
        System.arraycopy(tempMatrix, 0, partMatrix, 0, 16)
        Matrix.translateM(partMatrix, 0, 0.24f, 0.46f, 0.03f)
        Matrix.rotateM(partMatrix, 0, -72f - pitchDeg * 0.65f, 1f, 0f, 0f)
        Matrix.rotateM(partMatrix, 0, 34f, 0f, 1f, 0f)
        drawLitPart(parts.upperArm, partMatrix)
        Matrix.translateM(partMatrix, 0, 0f, -0.26f, 0f)
        Matrix.rotateM(partMatrix, 0, -20f, 1f, 0f, 0f)
        drawLitPart(parts.forearm, partMatrix)

        // 3rd-Person Rifle aligned with operator aim
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.get(TexId.GUNMETAL))
        System.arraycopy(tempMatrix, 0, partMatrix, 0, 16)
        Matrix.translateM(partMatrix, 0, -0.14f, 0.42f, 0.24f - recoilKick)
        Matrix.rotateM(partMatrix, 0, -pitchDeg * 0.7f, 1f, 0f, 0f)
        drawLitPart(parts.rifle, partMatrix)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.get(TexId.FABRIC))

        // Left Leg (thigh + bent knee + shin/boot)
        System.arraycopy(modelMatrix, 0, partMatrix, 0, 16)
        Matrix.translateM(partMatrix, 0, 0.115f, hipY, 0f)
        Matrix.rotateM(partMatrix, 0, legSwing - (if (c.crouching) 36f else 0f), 1f, 0f, 0f)
        drawLitPart(parts.thigh, partMatrix)
        Matrix.translateM(partMatrix, 0, 0f, -0.41f, 0f)
        Matrix.rotateM(partMatrix, 0, kneeBendL, 1f, 0f, 0f)
        drawLitPart(parts.shin, partMatrix)

        // Right Leg
        System.arraycopy(modelMatrix, 0, partMatrix, 0, 16)
        Matrix.translateM(partMatrix, 0, -0.115f, hipY, 0f)
        Matrix.rotateM(partMatrix, 0, -legSwing - (if (c.crouching) 36f else 0f), 1f, 0f, 0f)
        drawLitPart(parts.thigh, partMatrix)
        Matrix.translateM(partMatrix, 0, 0f, -0.41f, 0f)
        Matrix.rotateM(partMatrix, 0, kneeBendR, 1f, 0f, 0f)
        drawLitPart(parts.shin, partMatrix)
    }

    private fun drawLitPart(mesh: GlMesh, mat: FloatArray) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, mat, 0)
        GLES20.glUniformMatrix4fv(lModel, 1, false, mat, 0)
        GLES20.glUniformMatrix4fv(lMvp, 1, false, mvpMatrix, 0)
        mesh.bindAndDraw(lPos, lNorm, lUv, lCol)
    }

    private fun drawVfxPass() {
        GLES20.glUseProgram(unlitProgram)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.get(TexId.WHITE))
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        // Hardpoint capture zone pulsing ring
        if (engine.mode == GameMode.HARDPOINT) {
            val hp = engine.arena.hardpoints[engine.hardpointIdx % engine.arena.hardpoints.size]
            val pulse = 0.65f + 0.35f * sin(totalTime * 4f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, hp.x, hp.y, hp.z)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
            when (engine.hardpointHolder) {
                "BLUE" -> GLES20.glUniform4f(uTint, 0.22f, 0.56f, 1f, 0.85f * pulse)
                "RED" -> GLES20.glUniform4f(uTint, 1f, 0.26f, 0.24f, 0.85f * pulse)
                "CONTESTED" -> GLES20.glUniform4f(uTint, 1f, 0.72f, 0.12f, 0.9f * pulse)
                else -> GLES20.glUniform4f(uTint, 0.96f, 0.62f, 0.04f, 0.72f * pulse)
            }
            zoneRingMesh.bindAndDraw(uPos, -1, uUv, uCol)
        }

        // Team diamond markers above heads (ally blue, enemy subtle red on LOS/close) & enemy muzzle flashes
        for (c in engine.combatants) {
            if (!c.alive) continue
            val isAlly = engine.mode != GameMode.FFA && c.team == engine.localTeam
            val d = c.x.let { (it - engine.playerX) * (it - engine.playerX) + (c.z - engine.playerZ) * (c.z - engine.playerZ) }
            if (isAlly || d < 520f || c.firingTimer > 0f) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, c.x, c.y + (if (c.crouching) 1.55f else 2.02f), c.z)
                Matrix.rotateM(modelMatrix, 0, totalTime * 90f, 0f, 1f, 0f)
                Matrix.scaleM(modelMatrix, 0, 0.12f, 0.12f, 0.12f)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
                if (isAlly) GLES20.glUniform4f(uTint, 0.25f, 0.68f, 1f, 0.92f)
                else GLES20.glUniform4f(uTint, 1f, 0.24f, 0.22f, 0.85f)
                unitCube.bindAndDraw(uPos, -1, uUv, uCol)
            }
            if (c.firingTimer > 0.04f) {
                Matrix.setIdentityM(modelMatrix, 0)
                Matrix.translateM(modelMatrix, 0, c.x + sin(c.yaw) * 0.72f, c.y + 1.32f, c.z + cos(c.yaw) * 0.72f)
                Matrix.scaleM(modelMatrix, 0, 0.28f, 0.28f, 0.28f)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
                GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
                GLES20.glUniform4f(uTint, 1f, 0.78f, 0.26f, 0.92f)
                unitSphere.bindAndDraw(uPos, -1, uUv, uCol)
            }
        }

        // Bullet Tracers (GL_LINES)
        Matrix.setIdentityM(modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, vpMatrix, 0)
        GLES20.glLineWidth(3.2f)
        for (tr in engine.tracers) {
            val alpha = (tr.life / tr.maxLife).coerceIn(0f, 1f)
            GLES20.glUniform4f(uTint, tr.r, tr.g, tr.b, alpha)
            lineFloats[0] = tr.x0; lineFloats[1] = tr.y0; lineFloats[2] = tr.z0
            lineFloats[3] = 0f; lineFloats[4] = 0f
            lineFloats[5] = 1f; lineFloats[6] = 1f; lineFloats[7] = 1f; lineFloats[8] = 1f
            lineBuffer.clear()
            lineBuffer.put(tr.x0); lineBuffer.put(tr.y0); lineBuffer.put(tr.z0); lineBuffer.put(0f); lineBuffer.put(0f); lineBuffer.put(1f); lineBuffer.put(1f); lineBuffer.put(1f)
            lineBuffer.put(tr.x1); lineBuffer.put(tr.y1); lineBuffer.put(tr.z1); lineBuffer.put(1f); lineBuffer.put(1f); lineBuffer.put(1f); lineBuffer.put(1f); lineBuffer.put(1f)
            lineBuffer.position(0)
            GLES20.glVertexAttribPointer(uPos, 3, GLES20.GL_FLOAT, false, 32, lineBuffer)
            GLES20.glEnableVertexAttribArray(uPos)
            lineBuffer.position(3)
            GLES20.glVertexAttribPointer(uUv, 2, GLES20.GL_FLOAT, false, 32, lineBuffer)
            GLES20.glEnableVertexAttribArray(uUv)
            lineBuffer.position(5)
            GLES20.glVertexAttribPointer(uCol, 3, GLES20.GL_FLOAT, false, 32, lineBuffer)
            GLES20.glEnableVertexAttribArray(uCol)
            GLES20.glDrawArrays(GLES20.GL_LINES, 0, 2)
        }

        // Particles (sparks, dust, explosions, brass shells)
        for (p in engine.particles) {
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            Matrix.scaleM(modelMatrix, 0, p.size, p.size, p.size)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(uTint, p.r, p.g, p.b, alpha)
            unitCube.bindAndDraw(uPos, -1, uUv, uCol)
        }

        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawFirstPersonWeapon(camX: Float, camY: Float, camZ: Float) {
        val wMesh = if (engine.usingPrimary) primaryWeaponMesh else secondaryWeaponMesh
        wMesh ?: return

        // Use dedicated crisp viewmodel perspective so gun never distorts
        val vmProj = FloatArray(16)
        Matrix.perspectiveM(vmProj, 0, 62f - engine.adsBlend * 14f, aspectRatio, 0.04f, 14f)

        val bob = if (engine.adsBlend < 0.5f) sin(engine.walkBobTime) * 0.015f else 0f
        val bobY = if (engine.adsBlend < 0.5f) kotlin.math.abs(cos(engine.walkBobTime)) * 0.012f else 0f
        val ads = engine.adsBlend

        // Base hip position smoothly lerped to exact eye-centered ADS optic alignment
        val hipX = 0.21f; val hipY = -0.20f; val hipZ = -0.44f
        val adsX = 0f; val adsY = -wMesh.opticY; val adsZ = -0.34f + wMesh.opticZ * 0.22f

        var gx = hipX + (adsX - hipX) * ads + bob
        var gy = hipY + (adsY - hipY) * ads - bobY
        var gz = hipZ + (adsZ - hipZ) * ads + engine.weaponKick * 0.065f

        // Slide canting, sprint tuck, swap drop, reload tilt, and inspect roll
        var rotX = engine.weaponKick * 4.5f + engine.weaponClimb * 5.0f
        var rotY = 180f // Model muzzle points along +Z, view looks along -Z
        var rotZ = 0f

        if (engine.isPlayerSprinting && ads < 0.1f) {
            gx -= 0.07f; gy -= 0.06f
            rotZ = -24f; rotX -= 14f
        }
        if (engine.slideTimer > 0f) {
            rotZ -= 18f; gy -= 0.04f
        }
        if (engine.swapAnimTimer > 0f) {
            val sFrac = (engine.swapAnimTimer / 0.34f).coerceIn(0f, 1f)
            gy -= sFrac * 0.32f
            rotX -= sFrac * 35f
        }
        if (engine.reloadTimer > 0f) {
            val prog = 1f - (engine.reloadTimer / engine.reloadDuration).coerceIn(0f, 1f)
            val arc = sin(prog * PI).toFloat()
            gy -= arc * 0.14f
            rotZ += arc * 26f
            rotX -= arc * 22f
        }
        if (engine.inspectTimer > 0f) {
            val ip = 1f - (engine.inspectTimer / 2.0f).coerceIn(0f, 1f)
            val wave = sin(ip * PI).toFloat()
            rotY += wave * 34f
            rotZ += wave * 28f
            gx -= wave * 0.09f
            gy += wave * 0.04f
        }

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, gx, gy, gz)
        Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
        Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)

        Matrix.multiplyMM(mvpMatrix, 0, vmProj, 0, modelMatrix, 0)

        GLES20.glUseProgram(litProgram)
        val map = engine.mapDef
        GLES20.glUniform3f(lSunDir, map.sunDir[0], map.sunDir[1], map.sunDir[2])
        GLES20.glUniform3f(lSunCol, map.sunColor[0], map.sunColor[1], map.sunColor[2])
        GLES20.glUniform3f(lAmbCol, map.ambientColor[0] * 1.25f, map.ambientColor[1] * 1.25f, map.ambientColor[2] * 1.25f)
        GLES20.glUniform3f(lFogCol, map.fogColor[0], map.fogColor[1], map.fogColor[2])
        GLES20.glUniform1f(lFogDen, 0.001f)
        GLES20.glUniform3f(lCamPos, 0f, 0f, 0f)
        GLES20.glUniform3f(lMuzzlePos, 0f, 0f, -0.8f)
        GLES20.glUniform1f(lMuzzlePow, if (engine.muzzleFlashTimer > 0f) 3.4f else 0f)
        GLES20.glUniform4f(lTint, 1f, 1f, 1f, 1f)
        GLES20.glUniform1f(lSpec, 0.42f)

        GLES20.glUniformMatrix4fv(lModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(lMvp, 1, false, mvpMatrix, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.get(TexId.GUNMETAL))
        wMesh.bodyMesh.bindAndDraw(lPos, lNorm, lUv, lCol)

        GLES20.glUniform1f(lSpec, 0.14f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.get(TexId.FABRIC))
        wMesh.handsMesh.bindAndDraw(lPos, lNorm, lUv, lCol)

        // Glowing tactical laser sight beam, muzzle flash star, and illuminated Red Dot / Holo dot
        GLES20.glUseProgram(unlitProgram)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.get(TexId.WHITE))
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        if (wMesh.hasLaser && engine.usingPrimary) {
            Matrix.multiplyMM(mvpMatrix, 0, vmProj, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(uTint, 0.18f, 1f, 0.42f, 0.72f)
            GLES20.glLineWidth(2.4f)
            lineBuffer.clear()
            lineBuffer.put(wMesh.laserOriginX); lineBuffer.put(wMesh.laserOriginY); lineBuffer.put(wMesh.laserOriginZ)
            lineBuffer.put(0f); lineBuffer.put(0f); lineBuffer.put(1f); lineBuffer.put(1f); lineBuffer.put(1f)
            lineBuffer.put(wMesh.laserOriginX * 0.25f); lineBuffer.put(wMesh.laserOriginY * 0.35f); lineBuffer.put(wMesh.muzzleZ + 8.0f)
            lineBuffer.put(1f); lineBuffer.put(1f); lineBuffer.put(1f); lineBuffer.put(1f); lineBuffer.put(1f)
            lineBuffer.position(0)
            GLES20.glVertexAttribPointer(uPos, 3, GLES20.GL_FLOAT, false, 32, lineBuffer)
            GLES20.glEnableVertexAttribArray(uPos)
            lineBuffer.position(3)
            GLES20.glVertexAttribPointer(uUv, 2, GLES20.GL_FLOAT, false, 32, lineBuffer)
            GLES20.glEnableVertexAttribArray(uUv)
            lineBuffer.position(5)
            GLES20.glVertexAttribPointer(uCol, 3, GLES20.GL_FLOAT, false, 32, lineBuffer)
            GLES20.glEnableVertexAttribArray(uCol)
            GLES20.glDrawArrays(GLES20.GL_LINES, 0, 2)
        }

        if (engine.muzzleFlashTimer > 0f && !engine.activeStats.suppressed) {
            System.arraycopy(modelMatrix, 0, tempMatrix, 0, 16)
            Matrix.translateM(tempMatrix, 0, 0f, 0.022f, wMesh.muzzleZ + 0.08f)
            Matrix.rotateM(tempMatrix, 0, totalTime * 900f, 0f, 0f, 1f)
            val s = 0.14f + Random.nextFloat() * 0.08f
            Matrix.scaleM(tempMatrix, 0, s, s, s * 1.9f)
            Matrix.multiplyMM(mvpMatrix, 0, vmProj, 0, tempMatrix, 0)
            GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(uTint, 1f, 0.80f, 0.25f, 0.92f)
            unitSphere.bindAndDraw(uPos, -1, uUv, uCol)
        }

        if ((wMesh.hasRedDot || wMesh.hasHolo) && engine.usingPrimary) {
            System.arraycopy(modelMatrix, 0, tempMatrix, 0, 16)
            Matrix.translateM(tempMatrix, 0, 0f, wMesh.opticY, wMesh.opticZ)
            val dotSize = if (wMesh.hasHolo) 0.011f else 0.008f
            Matrix.scaleM(tempMatrix, 0, dotSize, dotSize, dotSize)
            Matrix.multiplyMM(mvpMatrix, 0, vmProj, 0, tempMatrix, 0)
            GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
            if (wMesh.hasHolo) GLES20.glUniform4f(uTint, 1f, 0.28f, 0.20f, 0.95f)
            else GLES20.glUniform4f(uTint, 1f, 0.12f, 0.12f, 0.95f)
            unitSphere.bindAndDraw(uPos, -1, uUv, uCol)
        }

        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    fun release() {
        textures.release()
    }
}
