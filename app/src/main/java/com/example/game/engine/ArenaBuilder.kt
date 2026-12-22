package com.example.game.engine

data class ArenaData(
    val mapId: String,
    val halfSize: Float,
    val boxes: List<ArenaBox>,
    val colliders: List<ArenaBox>,
    val blueSpawns: List<Vec3>,
    val redSpawns: List<Vec3>,
    val waypoints: List<Vec3>,
    val hardpoints: List<Vec3>,
    val meshesByTex: Map<TexId, GlMesh>
)

object ArenaBuilder {

    fun build(mapId: String): ArenaData {
        val boxes = ArrayList<ArenaBox>()
        val half = if (mapId == "overpass") 28f else 26f
        val blueSpawns: List<Vec3>
        val redSpawns: List<Vec3>
        val waypoints: List<Vec3>
        val hardpoints: List<Vec3>

        if (mapId == "overpass") {
            buildOverpass(boxes, half)
            blueSpawns = listOf(Vec3(-21f, 0f, -12f), Vec3(-21f, 0f, 0f), Vec3(-21f, 0f, 12f), Vec3(-17f, 0f, -18f))
            redSpawns = listOf(Vec3(21f, 0f, 12f), Vec3(21f, 0f, 0f), Vec3(21f, 0f, -12f), Vec3(17f, 0f, 18f))
            waypoints = listOf(
                Vec3(0f, 0f, 0f), Vec3(-11f, 0f, -11f), Vec3(11f, 0f, -11f),
                Vec3(-11f, 0f, 11f), Vec3(11f, 0f, 11f), Vec3(0f, 0f, -18f),
                Vec3(0f, 0f, 18f), Vec3(-18f, 0f, 0f), Vec3(18f, 0f, 0f)
            )
            hardpoints = listOf(Vec3(0f, 0f, 0f), Vec3(-10f, 0f, -14f), Vec3(10f, 0f, 14f))
        } else {
            buildKillhouse(boxes, half)
            blueSpawns = listOf(Vec3(-20f, 0f, -10f), Vec3(-20f, 0f, 4f), Vec3(-18f, 0f, 14f), Vec3(-15f, 0f, -16f))
            redSpawns = listOf(Vec3(20f, 0f, 10f), Vec3(20f, 0f, -4f), Vec3(18f, 0f, -14f), Vec3(15f, 0f, 16f))
            waypoints = listOf(
                Vec3(0f, 0f, 0f), Vec3(-10f, 0f, 0f), Vec3(10f, 0f, 0f),
                Vec3(0f, 0f, -12f), Vec3(0f, 0f, 12f), Vec3(-13f, 0f, -12f),
                Vec3(13f, 0f, 12f), Vec3(-13f, 0f, 12f), Vec3(13f, 0f, -12f)
            )
            hardpoints = listOf(Vec3(0f, 0f, 0f), Vec3(0f, 0f, -14f), Vec3(0f, 0f, 14f))
        }

        // Batch meshes by texture for ultra-fast draw calls
        val builders = mutableMapOf<TexId, MeshBuilder>()
        for (b in boxes) {
            val mb = builders.getOrPut(b.tex) { MeshBuilder() }
            mb.addAabb(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, b.tintR, b.tintG, b.tintB, b.uvScale)
        }
        val meshes = builders.mapValues { it.value.build() }
        val colliders = boxes.filter { it.collidable }

        return ArenaData(
            mapId = mapId,
            halfSize = half,
            boxes = boxes,
            colliders = colliders,
            blueSpawns = blueSpawns,
            redSpawns = redSpawns,
            waypoints = waypoints,
            hardpoints = hardpoints,
            meshesByTex = meshes
        )
    }

    private fun buildKillhouse(out: MutableList<ArenaBox>, half: Float) {
        // Ground slab
        out += ArenaBox(-half - 16f, -0.4f, -half - 16f, half + 16f, 0f, half + 16f, TexId.FLOOR_DESERT, 1f, 0.96f, 0.90f, uvScale = 0.25f, collidable = false)

        // Perimeter reinforced concrete walls
        val wallH = 6.5f
        out += ArenaBox(-half - 1f, 0f, -half - 1f, half + 1f, wallH, -half, TexId.CONCRETE_WALL, 1f, 0.94f, 0.86f, 0.28f)
        out += ArenaBox(-half - 1f, 0f, half, half + 1f, wallH, half + 1f, TexId.CONCRETE_WALL, 1f, 0.94f, 0.86f, 0.28f)
        out += ArenaBox(-half - 1f, 0f, -half, -half, wallH, half, TexId.CONCRETE_WALL, 1f, 0.94f, 0.86f, 0.28f)
        out += ArenaBox(half, 0f, -half, half + 1f, wallH, half, TexId.CONCRETE_WALL, 1f, 0.94f, 0.86f, 0.28f)

        // Central tactical bunker (4 corner pillars + canopy roof + half sandbag walls)
        out += ArenaBox(-4.2f, 0f, -4.2f, -3.1f, 4.2f, -3.1f, TexId.CONCRETE_WALL, 0.88f, 0.84f, 0.78f, 0.5f)
        out += ArenaBox(3.1f, 0f, -4.2f, 4.2f, 4.2f, -3.1f, TexId.CONCRETE_WALL, 0.88f, 0.84f, 0.78f, 0.5f)
        out += ArenaBox(-4.2f, 0f, 3.1f, -3.1f, 4.2f, 4.2f, TexId.CONCRETE_WALL, 0.88f, 0.84f, 0.78f, 0.5f)
        out += ArenaBox(3.1f, 0f, 3.1f, 4.2f, 4.2f, 4.2f, TexId.CONCRETE_WALL, 0.88f, 0.84f, 0.78f, 0.5f)
        // Roof deck (non-collidable from below but casts rich structure)
        out += ArenaBox(-4.8f, 4.2f, -4.8f, 4.8f, 4.8f, 4.8f, TexId.CONCRETE_WALL, 0.75f, 0.72f, 0.68f, 0.35f, collidable = false)
        // Hazard trim on central bunker base
        out += ArenaBox(-3.0f, 0f, -4.1f, -0.9f, 1.05f, -3.2f, TexId.SANDBAG, 1f, 0.95f, 0.88f, 0.8f)
        out += ArenaBox(0.9f, 0f, 3.2f, 3.0f, 1.05f, 4.1f, TexId.SANDBAG, 1f, 0.95f, 0.88f, 0.8f)

        // Stacked Shipping Containers (classic 3-lane CODM flow)
        out += ArenaBox(-14.5f, 0f, -9.5f, -11.3f, 2.9f, -1.5f, TexId.CONTAINER_OCHRE, 1f, 1f, 1f, 0.35f)
        out += ArenaBox(-14.5f, 2.9f, -9.2f, -11.3f, 5.6f, -3.2f, TexId.CONTAINER_RUST, 0.95f, 0.95f, 0.95f, 0.35f, collidable = false)

        out += ArenaBox(11.3f, 0f, 1.5f, 14.5f, 2.9f, 9.5f, TexId.CONTAINER_BLUE, 1f, 1f, 1f, 0.35f)
        out += ArenaBox(11.3f, 2.9f, 3.2f, 14.5f, 5.6f, 9.2f, TexId.CONTAINER_OCHRE, 0.95f, 0.95f, 0.95f, 0.35f, collidable = false)

        out += ArenaBox(-6.5f, 0f, -16.5f, 2.5f, 2.8f, -13.3f, TexId.CONTAINER_RUST, 1f, 1f, 1f, 0.35f)
        out += ArenaBox(-2.5f, 0f, 13.3f, 6.5f, 2.8f, 16.5f, TexId.CONTAINER_BLUE, 1f, 1f, 1f, 0.35f)

        // Angled flanking walls & crate stacks
        out += ArenaBox(-12.5f, 0f, 6.5f, -8.5f, 2.4f, 8.0f, TexId.CONCRETE_WALL, 0.92f, 0.88f, 0.82f, 0.45f)
        out += ArenaBox(8.5f, 0f, -8.0f, 12.5f, 2.4f, -6.5f, TexId.CONCRETE_WALL, 0.92f, 0.88f, 0.82f, 0.45f)

        // Tactical crate clusters (jump-friendly waist/head cover)
        val crates = listOf(
            floatArrayOf(-8.5f, -5.5f, 1.4f, 1.4f, 1.4f),
            floatArrayOf(-7.0f, -5.4f, 1.2f, 1.2f, 1.2f),
            floatArrayOf(7.2f, 5.2f, 1.4f, 1.4f, 1.4f),
            floatArrayOf(8.6f, 5.0f, 1.2f, 1.2f, 1.2f),
            floatArrayOf(-16.5f, -15.5f, 2.2f, 1.9f, 2.2f),
            floatArrayOf(14.5f, 14.5f, 2.2f, 1.9f, 2.2f),
            floatArrayOf(15.5f, -16.5f, 2.0f, 1.8f, 2.0f),
            floatArrayOf(-16.5f, 14.5f, 2.0f, 1.8f, 2.0f),
            floatArrayOf(-1.2f, -9.8f, 2.4f, 1.15f, 1.1f),
            floatArrayOf(-1.2f, 8.8f, 2.4f, 1.15f, 1.1f)
        )
        for (c in crates) {
            out += ArenaBox(c[0], 0f, c[1], c[0] + c[2], c[3], c[1] + c[4], TexId.WOOD_CRATE, 1f, 0.96f, 0.92f, 0.65f)
        }

        // Sandbag lane dividers near spawns
        out += ArenaBox(-17.5f, 0f, -1.8f, -16.3f, 1.1f, 2.6f, TexId.SANDBAG, 1f, 0.95f, 0.88f, 0.75f)
        out += ArenaBox(16.3f, 0f, -2.6f, 17.5f, 1.1f, 1.8f, TexId.SANDBAG, 1f, 0.95f, 0.88f, 0.75f)

        // Hazard concrete roadblocks
        out += ArenaBox(-7.8f, 0f, 12.2f, -5.2f, 1.0f, 13.0f, TexId.HAZARD, 1f, 1f, 1f, 0.85f)
        out += ArenaBox(5.2f, 0f, -13.0f, 7.8f, 1.0f, -12.2f, TexId.HAZARD, 1f, 1f, 1f, 0.85f)

        // Distant perimeter watchtowers & backdrop silhouettes for rich 3D skyline
        val towers = listOf(Pair(-half - 5f, -half - 4f), Pair(half + 2f, -half - 5f), Pair(half + 3f, half + 2f), Pair(-half - 4f, half + 3f))
        for ((tx, tz) in towers) {
            out += ArenaBox(tx, 0f, tz, tx + 3.8f, 11.5f, tz + 3.8f, TexId.CONCRETE_WALL, 0.68f, 0.62f, 0.56f, 0.25f, collidable = false)
            out += ArenaBox(tx - 0.6f, 11.5f, tz - 0.6f, tx + 4.4f, 14.5f, tz + 4.4f, TexId.CONTAINER_RUST, 0.6f, 0.55f, 0.52f, 0.2f, collidable = false)
        }
        // Distant desert mesa silhouettes
        out += ArenaBox(-80f, 0f, -72f, -18f, 18f, -58f, TexId.CONCRETE_WALL, 0.72f, 0.54f, 0.38f, 0.08f, collidable = false)
        out += ArenaBox(12f, 0f, -74f, 78f, 22f, -56f, TexId.CONCRETE_WALL, 0.70f, 0.52f, 0.37f, 0.08f, collidable = false)
        out += ArenaBox(-75f, 0f, 56f, 75f, 16f, 72f, TexId.CONCRETE_WALL, 0.68f, 0.50f, 0.36f, 0.08f, collidable = false)
    }

    private fun buildOverpass(out: MutableList<ArenaBox>, half: Float) {
        out += ArenaBox(-half - 16f, -0.4f, -half - 16f, half + 16f, 0f, half + 16f, TexId.FLOOR_URBAN, 1f, 1f, 1f, 0.28f, collidable = false)

        val wallH = 6.2f
        out += ArenaBox(-half - 1f, 0f, -half - 1f, half + 1f, wallH, -half, TexId.CONCRETE_WALL, 0.66f, 0.72f, 0.80f, 0.28f)
        out += ArenaBox(-half - 1f, 0f, half, half + 1f, wallH, half + 1f, TexId.CONCRETE_WALL, 0.66f, 0.72f, 0.80f, 0.28f)
        out += ArenaBox(-half - 1f, 0f, -half, -half, wallH, half, TexId.CONCRETE_WALL, 0.66f, 0.72f, 0.80f, 0.28f)
        out += ArenaBox(half, 0f, -half, half + 1f, wallH, half, TexId.CONCRETE_WALL, 0.66f, 0.72f, 0.80f, 0.28f)

        // Overhead concrete viaduct bridge running along X axis
        out += ArenaBox(-half, 8.2f, -5.5f, half, 9.8f, 5.5f, TexId.CONCRETE_WALL, 0.52f, 0.56f, 0.64f, 0.18f, collidable = false)
        // Massive viaduct support pillars
        val pillarXs = listOf(-14f, -5f, 5f, 14f)
        for (px in pillarXs) {
            out += ArenaBox(px - 1.15f, 0f, -4.8f, px + 1.15f, 8.2f, -2.6f, TexId.CONCRETE_WALL, 0.64f, 0.68f, 0.75f, 0.35f)
            out += ArenaBox(px - 1.15f, 0f, 2.6f, px + 1.15f, 8.2f, 4.8f, TexId.CONCRETE_WALL, 0.64f, 0.68f, 0.75f, 0.35f)
        }

        // Side yard shipping containers & armored barriers
        out += ArenaBox(-12.5f, 0f, -15.5f, -4.5f, 2.9f, -12.3f, TexId.CONTAINER_BLUE, 0.92f, 0.95f, 1f, 0.35f)
        out += ArenaBox(4.5f, 0f, 12.3f, 12.5f, 2.9f, 15.5f, TexId.CONTAINER_RUST, 0.92f, 0.92f, 0.95f, 0.35f)
        out += ArenaBox(10f, 0f, -16f, 16.5f, 2.9f, -13f, TexId.CONTAINER_BLUE, 0.85f, 0.9f, 1f, 0.35f)
        out += ArenaBox(-16.5f, 0f, 13f, -10f, 2.9f, 16f, TexId.CONTAINER_OCHRE, 0.85f, 0.88f, 0.92f, 0.35f)

        // Central concrete jersey barriers & HVAC cover
        out += ArenaBox(-1.6f, 0f, -1.6f, 1.6f, 1.25f, 1.6f, TexId.HAZARD, 0.92f, 0.92f, 0.92f, 0.65f)
        out += ArenaBox(-19f, 0f, -7.5f, -16.2f, 1.8f, -5.0f, TexId.WOOD_CRATE, 0.78f, 0.80f, 0.85f, 0.6f)
        out += ArenaBox(16.2f, 0f, 5.0f, 19f, 1.8f, 7.5f, TexId.WOOD_CRATE, 0.78f, 0.80f, 0.85f, 0.6f)
        out += ArenaBox(-8.5f, 0f, 7.5f, -5.5f, 1.2f, 8.5f, TexId.HAZARD, 0.95f, 0.95f, 0.95f, 0.85f)
        out += ArenaBox(5.5f, 0f, -8.5f, 8.5f, 1.2f, -7.5f, TexId.HAZARD, 0.95f, 0.95f, 0.95f, 0.85f)

        // Urban skyline buildings outside the perimeter
        val skyBlocks = listOf(
            floatArrayOf(-44f, -48f, -26f, 28f, -34f),
            floatArrayOf(-18f, -52f, 4f, 36f, -36f),
            floatArrayOf(12f, -49f, 38f, 26f, -35f),
            floatArrayOf(-40f, 35f, -12f, 30f, 50f),
            floatArrayOf(8f, 35f, 36f, 34f, 52f)
        )
        for (b in skyBlocks) {
            out += ArenaBox(b[0], 0f, b[1], b[2], b[3], b[4], TexId.CONCRETE_WALL, 0.30f, 0.35f, 0.44f, 0.10f, collidable = false)
        }
    }
}
