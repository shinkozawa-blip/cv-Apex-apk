package com.example.game.engine

import android.opengl.GLES20
import android.util.Log

/**
 * Custom OpenGL ES 2.0 shaders with hemisphere ambient lighting, directional sun diffuse/specular,
 * dynamic muzzle flash point light, and atmospheric distance fog.
 */
object FpsShaders {

    const val LIT_VERTEX_SHADER = """
        uniform mat4 uMVPMatrix;
        uniform mat4 uModelMatrix;
        attribute vec3 aPosition;
        attribute vec3 aNormal;
        attribute vec2 aTexCoord;
        attribute vec4 aColor;
        varying vec3 vWorldPos;
        varying vec3 vWorldNormal;
        varying vec2 vTexCoord;
        varying vec4 vColor;
        void main() {
            vec4 wp = uModelMatrix * vec4(aPosition, 1.0);
            vWorldPos = wp.xyz;
            vWorldNormal = normalize(mat3(uModelMatrix) * aNormal);
            vTexCoord = aTexCoord;
            vColor = aColor;
            gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
        }
    """

    const val LIT_FRAGMENT_SHADER = """
        precision mediump float;
        uniform sampler2D uTexture;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uAmbientColor;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform vec3 uCameraPos;
        uniform vec4 uTint;
        uniform vec3 uMuzzlePos;
        uniform float uMuzzlePower;
        uniform float uSpecular;
        varying vec3 vWorldPos;
        varying vec3 vWorldNormal;
        varying vec2 vTexCoord;
        varying vec4 vColor;

        void main() {
            vec4 texCol = texture2D(uTexture, vTexCoord);
            vec3 baseColor = texCol.rgb * vColor.rgb * uTint.rgb;
            vec3 n = normalize(vWorldNormal);
            vec3 sun = normalize(uSunDir);
            float ndl = max(dot(n, sun), 0.0);

            // Hemisphere ambient for rich sky/ground bounce
            float hemi = n.y * 0.5 + 0.5;
            vec3 ambient = uAmbientColor * mix(0.62, 1.22, hemi);

            // Subtle Blinn-Phong specular highlight for gunmetal & armor
            vec3 viewDir = normalize(uCameraPos - vWorldPos);
            vec3 halfVec = normalize(sun + viewDir);
            float spec = pow(max(dot(n, halfVec), 0.0), 28.0) * uSpecular;

            // Dynamic muzzle flash illumination
            vec3 toMuzzle = uMuzzlePos - vWorldPos;
            float mDist = length(toMuzzle);
            float mAtten = uMuzzlePower / (1.0 + mDist * mDist * 0.45);
            vec3 muzzleLight = vec3(1.0, 0.72, 0.30) * mAtten * max(dot(n, toMuzzle / max(mDist, 0.01)), 0.15);

            vec3 lit = baseColor * (ambient + uSunColor * ndl * 0.92 + muzzleLight) + uSunColor * spec;

            // Atmospheric distance fog
            float dist = length(uCameraPos - vWorldPos);
            float fogFactor = clamp(1.0 - exp(-dist * uFogDensity), 0.0, 0.92);
            vec3 finalColor = mix(lit, uFogColor, fogFactor);
            gl_FragColor = vec4(finalColor, vColor.a * uTint.a * texCol.a);
        }
    """

    const val UNLIT_VERTEX_SHADER = """
        uniform mat4 uMVPMatrix;
        attribute vec3 aPosition;
        attribute vec2 aTexCoord;
        attribute vec4 aColor;
        varying vec2 vTexCoord;
        varying vec4 vColor;
        void main() {
            vTexCoord = aTexCoord;
            vColor = aColor;
            gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
        }
    """

    const val UNLIT_FRAGMENT_SHADER = """
        precision mediump float;
        uniform sampler2D uTexture;
        uniform vec4 uTint;
        varying vec2 vTexCoord;
        varying vec4 vColor;
        void main() {
            gl_FragColor = texture2D(uTexture, vTexCoord) * vColor * uTint;
        }
    """

    fun createProgram(vsCode: String, fsCode: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsCode)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsCode)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            Log.e("FpsShaders", "Program link failed: ${GLES20.glGetProgramInfoLog(prog)}")
        }
        return prog
    }

    private fun compileShader(type: Int, code: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, code)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            Log.e("FpsShaders", "Shader compile failed: ${GLES20.glGetShaderInfoLog(shader)}")
        }
        return shader
    }
}
