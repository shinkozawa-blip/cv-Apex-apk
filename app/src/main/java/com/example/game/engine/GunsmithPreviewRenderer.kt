package com.example.game.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.data.GameCatalog
import com.example.game.data.LoadoutState
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * Interactive 3D Gunsmith Turntable Renderer:
 * Players can drag-rotate their equipped modular weapon with all selected attachments live in 3D!
 */
class GunsmithPreviewRenderer : GLSurfaceView.Renderer {

    @Volatile var loadout: LoadoutState = LoadoutState()
        set(value) {
            if (field != value) {
                field = value
                meshDirty = true
            }
        }
    @Volatile var yawDeg: Float = 42f
    @Volatile var pitchDeg: Float = 8f
    @Volatile var autoSpin: Boolean = true
    @Volatile private var meshDirty = true

    private var litProgram = 0
    private val textures = TextureFactory()
    private var weaponMesh: FirstPersonWeaponMesh? = null
    private lateinit var pedestalMesh: GlMesh

    private var lMvp = 0; private var lModel = 0; private var lTex = 0
    private var lPos = 0; private var lNorm = 0; private var lUv = 0; private var lCol = 0
    private var lSunDir = 0; private var lSunCol = 0; private var lAmbCol = 0
    private var lFogCol = 0; private var lFogDen = 0; private var lCamPos = 0
    private var lTint = 0; private var lMuzzlePos = 0; private var lMuzzlePow = 0; private var lSpec = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glClearColor(0.055f, 0.07f, 0.095f, 0f)

        litProgram = FpsShaders.createProgram(FpsShaders.LIT_VERTEX_SHADER, FpsShaders.LIT_FRAGMENT_SHADER)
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

        textures.loadAll()
        pedestalMesh = MeshBuilder().apply {
            addCylinderY(0f, -0.34f, -0.29f, 0f, 0.56f, 0.52f, 24, 0.14f, 0.17f, 0.22f)
            addCylinderY(0f, -0.29f, -0.28f, 0f, 0.52f, 0.50f, 24, 0.96f, 0.62f, 0.04f)
        }.build()
        meshDirty = true
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, w, h)
        Matrix.perspectiveM(projMatrix, 0, 40f, w.toFloat() / h.toFloat(), 0.1f, 20f)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (meshDirty) {
            meshDirty = false
            val l = loadout
            weaponMesh = WeaponMeshFactory.build(
                GameCatalog.weaponById(l.primaryWeaponId),
                l,
                includeHands = false
            )
        }
        if (autoSpin) yawDeg = (yawDeg + 0.35f) % 360f

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        Matrix.setLookAtM(viewMatrix, 0, 0f, 0.14f, 1.55f, 0f, -0.02f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUseProgram(litProgram)
        GLES20.glUniform3f(lSunDir, 0.55f, 0.72f, 0.65f)
        GLES20.glUniform3f(lSunCol, 1.0f, 0.94f, 0.85f)
        GLES20.glUniform3f(lAmbCol, 0.42f, 0.48f, 0.58f)
        GLES20.glUniform3f(lFogCol, 0.06f, 0.07f, 0.10f)
        GLES20.glUniform1f(lFogDen, 0.0f)
        GLES20.glUniform3f(lCamPos, 0f, 0.14f, 1.55f)
        GLES20.glUniform3f(lMuzzlePos, 0.5f, 0.4f, 0.9f)
        GLES20.glUniform1f(lMuzzlePow, 0.5f)
        GLES20.glUniform4f(lTint, 1f, 1f, 1f, 1f)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glUniform1i(lTex, 0)

        // Draw turntable pedestal
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures.get(TexId.GUNMETAL))
        GLES20.glUniform1f(lSpec, 0.32f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(lModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(lMvp, 1, false, mvpMatrix, 0)
        pedestalMesh.bindAndDraw(lPos, lNorm, lUv, lCol)

        // Draw modular weapon with live attachments
        val wMesh = weaponMesh ?: return
        GLES20.glUniform1f(lSpec, 0.55f)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, 0.03f, 0f)
        Matrix.rotateM(modelMatrix, 0, pitchDeg.coerceIn(-35f, 35f), 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, yawDeg + 90f, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, 0f, 0f, -0.18f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(lModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(lMvp, 1, false, mvpMatrix, 0)
        wMesh.bodyMesh.bindAndDraw(lPos, lNorm, lUv, lCol)
    }
}
