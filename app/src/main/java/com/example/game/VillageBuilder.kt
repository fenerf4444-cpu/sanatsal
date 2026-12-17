package com.example.game

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

enum class VillagePieceKind {
  YELLOW_HOUSE,
  PINK_HOUSE,
  ST_REMY_HOUSE,
  CAFE_HOUSE,
  WINDMILL,
  HAYSTACK,
  CHURCH,
  CYPRESS_GIANT,
  ALMOND_TREE,
  CAFE_TERRACE,
  STONE_WALL,
  AUTUMN_TREE,
  SNOW_PINE,
  OLIVE_TREE,
  STONE_ARCH_BRIDGE,
  STONE_TUNNEL,
  MED_HOUSE,
  SNOW_COTTAGE,
  BOULEVARD_CAFE,
  LAVENDER_BARN,
  PAINTER_EASEL,
  VIOLINIST,
  VILLAGER_PAIR,
  FLOWER_GIRL,
  SHEPHERD,
  CAT,
  DOG,
  COW,
  CHICKEN,
  SHEEP,
  GOAT,
}

data class VillagePlacement(
  val x: Float,
  val z: Float,
  val radius: Float,
  val kind: VillagePieceKind,
  val yaw: Float = 0f,
  val scale: Float = 1f,
)

object VillageBuilder {

  fun buildChapterVillage(key: VillageKey): List<VillagePlacement> {
    fun roadX(z: Float) = TerrainMath.roadOffsetX(z)
    fun roadYaw(z: Float) = atan2(TerrainMath.roadOffsetXDerivative(z), 1f)

    return when (key) {
      VillageKey.STARRY_VALLEY ->
        listOf(
          VillagePlacement(roadX(-48f) - 14.5f, -48f, 5.8f, VillagePieceKind.CHURCH, PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-22f) - 7.8f, -22f, 2.0f, VillagePieceKind.CYPRESS_GIANT, 0f, scale = 1.22f),
          VillagePlacement(roadX(-38f) - 8.8f, -38f, 2.0f, VillagePieceKind.CYPRESS_GIANT, 0.7f, scale = 1.14f),
          VillagePlacement(roadX(-64f) + 9.6f, -64f, 2.0f, VillagePieceKind.CYPRESS_GIANT, 1.8f, scale = 1.18f),
          VillagePlacement(roadX(-34f) + 10.4f, -34f, 3.4f, VillagePieceKind.ST_REMY_HOUSE, -PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-58f) + 12.0f, -58f, 3.4f, VillagePieceKind.ST_REMY_HOUSE, -PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-82f) - 11.8f, -82f, 3.4f, VillagePieceKind.ST_REMY_HOUSE, PI.toFloat() * 0.5f),
          // 360-degree rear valley dwellings & cypresses behind spawn
          VillagePlacement(roadX(24f) + 9.5f, 24f, 2.0f, VillagePieceKind.CYPRESS_GIANT, 2.5f, scale = 1.15f),
          VillagePlacement(roadX(38f) - 12.2f, 38f, 3.4f, VillagePieceKind.ST_REMY_HOUSE, PI.toFloat() * 0.48f),
          VillagePlacement(roadX(58f) + 13.0f, 58f, 5.8f, VillagePieceKind.CHURCH, -PI.toFloat() * 0.5f),
          // Living figures & farm animals in Saint-Remy valley
          VillagePlacement(roadX(-18f) + 5.8f, -18f, 0.55f, VillagePieceKind.PAINTER_EASEL, -2.4f),
          VillagePlacement(roadX(-54f) - 6.2f, -54f, 0.55f, VillagePieceKind.VIOLINIST, 1.2f),
          VillagePlacement(roadX(-28f) + 6.4f, -28f, 0.55f, VillagePieceKind.SHEPHERD, -1.6f),
          VillagePlacement(roadX(-29f) + 7.4f, -29f, 0.55f, VillagePieceKind.SHEEP, -1.2f, scale = 1.05f),
          VillagePlacement(roadX(-31f) + 6.6f, -31f, 0.55f, VillagePieceKind.SHEEP, -2.0f, scale = 0.96f),
          VillagePlacement(roadX(-30f) + 5.8f, -30f, 0.50f, VillagePieceKind.DOG, -1.4f),
          VillagePlacement(roadX(-40f) + 7.2f, -40f, 0.50f, VillagePieceKind.CAT, -0.8f),
          VillagePlacement(roadX(-70f) - 7.8f, -70f, 0.65f, VillagePieceKind.GOAT, 1.1f),
          VillagePlacement(roadX(18f) - 6.8f, 18f, 0.65f, VillagePieceKind.COW, 0.9f),
        )
      VillageKey.ARLES_SUNFLOWERS ->
        listOf(
          VillagePlacement(roadX(-40f) + 11.5f, -40f, 5.2f, VillagePieceKind.YELLOW_HOUSE, -PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-52f) + 12.2f, -52f, 3.6f, VillagePieceKind.PINK_HOUSE, -PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-64f) + 13.8f, -64f, 3.6f, VillagePieceKind.CAFE_HOUSE, -PI.toFloat() * 0.52f),
          VillagePlacement(roadX(-74f) - 14.5f, -74f, 5.6f, VillagePieceKind.CHURCH, PI.toFloat() * 0.45f),
          VillagePlacement(roadX(-86f) - 12.5f, -86f, 3.6f, VillagePieceKind.PINK_HOUSE, PI.toFloat() * 0.48f),
          VillagePlacement(roadX(-96f) + 15.0f, -96f, 3.4f, VillagePieceKind.WINDMILL, -PI.toFloat() * 0.4f),
          VillagePlacement(roadX(-28f) - 9.5f, -28f, 1.5f, VillagePieceKind.CYPRESS_GIANT, 0.2f),
          VillagePlacement(roadX(-46f) - 10.5f, -46f, 1.5f, VillagePieceKind.CYPRESS_GIANT, 1.1f),
          VillagePlacement(roadX(-68f) + 10.8f, -68f, 1.5f, VillagePieceKind.CYPRESS_GIANT, 2.3f),
          VillagePlacement(roadX(-34f) + 10.5f, -34f, 1.9f, VillagePieceKind.HAYSTACK, 0.4f),
          VillagePlacement(roadX(28f) - 11.0f, 28f, 5.0f, VillagePieceKind.YELLOW_HOUSE, PI.toFloat() * 0.5f),
          VillagePlacement(roadX(44f) + 11.8f, 44f, 3.4f, VillagePieceKind.WINDMILL, -PI.toFloat() * 0.45f),
          // Living figures & farm animals inside the Arles Sunflower fields
          VillagePlacement(roadX(-18f) - 6.2f, -18f, 0.55f, VillagePieceKind.VIOLINIST, 1.1f, scale = 1.12f),
          VillagePlacement(roadX(-36f) + 6.4f, -36f, 0.55f, VillagePieceKind.PAINTER_EASEL, -1.9f, scale = 1.10f),
          VillagePlacement(roadX(-58f) - 6.8f, -58f, 0.55f, VillagePieceKind.VILLAGER_PAIR, 0.8f),
          VillagePlacement(roadX(-24f) + 6.0f, -24f, 0.55f, VillagePieceKind.FLOWER_GIRL, -1.6f),
          VillagePlacement(roadX(-25.5f) + 6.8f, -25.5f, 0.50f, VillagePieceKind.CAT, -1.2f),
          VillagePlacement(roadX(-33f) + 7.2f, -33f, 0.50f, VillagePieceKind.CHICKEN, -0.5f),
          VillagePlacement(roadX(-34f) + 7.8f, -34f, 0.50f, VillagePieceKind.CHICKEN, 0.9f, scale = 0.92f),
          VillagePlacement(roadX(-45f) + 6.4f, -45f, 0.55f, VillagePieceKind.DOG, -1.5f),
          VillagePlacement(roadX(-62f) - 8.2f, -62f, 0.70f, VillagePieceKind.COW, 1.3f),
          VillagePlacement(roadX(-80f) + 8.0f, -80f, 0.60f, VillagePieceKind.SHEEP, -1.1f),
          VillagePlacement(roadX(16f) + 6.0f, 16f, 0.55f, VillagePieceKind.VIOLINIST, -1.4f, scale = 1.10f),
          VillagePlacement(roadX(22f) - 6.4f, 22f, 0.55f, VillagePieceKind.GOAT, 1.2f),
        )
      VillageKey.CAFE_STREETS ->
        listOf(
          VillagePlacement(roadX(-24f) + 7.8f, -24f, 4.4f, VillagePieceKind.CAFE_TERRACE, 0f),
          VillagePlacement(roadX(-64f) - 7.8f, -64f, 4.4f, VillagePieceKind.CAFE_TERRACE, PI.toFloat()),
          VillagePlacement(roadX(-20f) - 10.5f, -20f, 3.4f, VillagePieceKind.CAFE_HOUSE, PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-36f) - 10.8f, -36f, 3.4f, VillagePieceKind.CAFE_HOUSE, PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-46f) + 10.8f, -46f, 3.4f, VillagePieceKind.CAFE_HOUSE, -PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-58f) - 11.2f, -58f, 3.4f, VillagePieceKind.BOULEVARD_CAFE, PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-78f) + 11.5f, -78f, 3.4f, VillagePieceKind.ST_REMY_HOUSE, -PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-90f) - 13.5f, -90f, 5.6f, VillagePieceKind.CHURCH, PI.toFloat() * 0.5f),
          VillagePlacement(roadX(26f) - 8.2f, 26f, 4.4f, VillagePieceKind.CAFE_TERRACE, PI.toFloat()),
          VillagePlacement(roadX(42f) + 10.6f, 42f, 3.4f, VillagePieceKind.CAFE_HOUSE, -PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-26f) + 5.6f, -26f, 0.55f, VillagePieceKind.VILLAGER_PAIR, -1.6f),
          VillagePlacement(roadX(-50f) - 5.8f, -50f, 0.55f, VillagePieceKind.VIOLINIST, 1.4f),
          VillagePlacement(roadX(-32f) + 5.8f, -32f, 0.55f, VillagePieceKind.FLOWER_GIRL, -1.5f),
          VillagePlacement(roadX(-22f) + 6.0f, -22f, 0.50f, VillagePieceKind.CAT, -1.8f),
          VillagePlacement(roadX(-38f) - 6.1f, -38f, 0.50f, VillagePieceKind.DOG, 1.2f),
          VillagePlacement(roadX(-70f) + 6.8f, -70f, 0.50f, VillagePieceKind.CHICKEN, -0.7f),
          VillagePlacement(roadX(-82f) - 7.4f, -82f, 0.60f, VillagePieceKind.GOAT, 1.0f),
        )
      VillageKey.RIVERSIDE ->
        listOf(
          // Painted Stone Arch Bridges spanning the river on the right side (+X)
          VillagePlacement(roadX(-44f) + 27.5f, -44f, 0f, VillagePieceKind.STONE_ARCH_BRIDGE, 0.05f, scale = 1.08f),
          VillagePlacement(roadX(-104f) + 28.0f, -104f, 0f, VillagePieceKind.STONE_ARCH_BRIDGE, -0.06f, scale = 1.05f),
          VillagePlacement(roadX(34f) + 27.5f, 34f, 0f, VillagePieceKind.STONE_ARCH_BRIDGE, 0.02f, scale = 1.05f),
          // Riverside cottages & cypresses on left bank + far right bank
          VillagePlacement(roadX(-26f) - 10.8f, -26f, 3.6f, VillagePieceKind.ST_REMY_HOUSE, PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-56f) - 11.5f, -56f, 3.6f, VillagePieceKind.PINK_HOUSE, PI.toFloat() * 0.48f),
          VillagePlacement(roadX(-76f) - 13.0f, -76f, 5.4f, VillagePieceKind.CHURCH, PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-34f) - 8.4f, -34f, 1.8f, VillagePieceKind.CYPRESS_GIANT, 0.4f),
          VillagePlacement(roadX(-68f) + 56.0f, -68f, 3.4f, VillagePieceKind.WINDMILL, -PI.toFloat() * 0.5f),
          VillagePlacement(roadX(24f) - 11.0f, 24f, 3.6f, VillagePieceKind.YELLOW_HOUSE, PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-20f) + 5.8f, -20f, 0.55f, VillagePieceKind.PAINTER_EASEL, -1.6f),
          VillagePlacement(roadX(-42f) - 5.9f, -42f, 0.55f, VillagePieceKind.VILLAGER_PAIR, 1.5f),
          VillagePlacement(roadX(-30f) - 6.0f, -30f, 0.55f, VillagePieceKind.FLOWER_GIRL, 1.3f),
          VillagePlacement(roadX(-48f) - 7.4f, -48f, 0.70f, VillagePieceKind.COW, 1.2f),
          VillagePlacement(roadX(-60f) - 6.8f, -60f, 0.60f, VillagePieceKind.SHEEP, 0.8f),
          VillagePlacement(roadX(-62f) - 6.2f, -62f, 0.50f, VillagePieceKind.DOG, 1.5f),
          VillagePlacement(roadX(-24f) - 6.4f, -24f, 0.50f, VillagePieceKind.CHICKEN, 0.6f),
          VillagePlacement(roadX(-52f) - 6.5f, -52f, 0.50f, VillagePieceKind.CAT, 1.8f),
        )
      VillageKey.ALMOND_COAST -> {
        val list = ArrayList<VillagePlacement>(38)
        for (k in -4 until 9) {
          val pz = -14f - k * 14f
          val rx = roadX(pz)
          list.add(VillagePlacement(rx - 6.6f, pz, 1.0f, VillagePieceKind.ALMOND_TREE, (k * 1.1f), scale = 1.10f))
          if (k % 2 == 0) {
            list.add(VillagePlacement(rx + 6.4f, pz + 4f, 1.0f, VillagePieceKind.ALMOND_TREE, (k * 1.1f + 2.2f), scale = 1.02f))
          }
        }
        list.add(VillagePlacement(roadX(-48f) - 13.0f, -48f, 3.6f, VillagePieceKind.PINK_HOUSE, PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(-86f) - 13.5f, -86f, 3.6f, VillagePieceKind.YELLOW_HOUSE, PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(34f) - 12.8f, 34f, 3.6f, VillagePieceKind.MED_HOUSE, PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(-22f) + 5.8f, -22f, 0.55f, VillagePieceKind.PAINTER_EASEL, -1.4f))
        list.add(VillagePlacement(roadX(-34f) - 6.2f, -34f, 0.55f, VillagePieceKind.FLOWER_GIRL, 1.5f))
        list.add(VillagePlacement(roadX(-60f) - 6.4f, -60f, 0.55f, VillagePieceKind.SHEPHERD, 1.3f))
        list.add(VillagePlacement(roadX(-62f) - 7.5f, -62f, 0.60f, VillagePieceKind.GOAT, 1.0f))
        list.add(VillagePlacement(roadX(-64f) - 7.2f, -64f, 0.60f, VillagePieceKind.SHEEP, 1.7f))
        list.add(VillagePlacement(roadX(-44f) - 6.6f, -44f, 0.50f, VillagePieceKind.CAT, 1.2f))
        list.add(VillagePlacement(roadX(-52f) - 6.4f, -52f, 0.50f, VillagePieceKind.DOG, 0.9f))
        list.add(VillagePlacement(roadX(-74f) - 7.0f, -74f, 0.50f, VillagePieceKind.CHICKEN, 0.5f))
        list
      }
      VillageKey.AUVERS_WHEAT ->
        listOf(
          VillagePlacement(roadX(-45f) - 13.0f, -45f, 3.4f, VillagePieceKind.WINDMILL, PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-84f) + 14.5f, -84f, 3.4f, VillagePieceKind.WINDMILL, -PI.toFloat() * 0.45f),
          VillagePlacement(roadX(-118f) - 15.0f, -118f, 3.4f, VillagePieceKind.WINDMILL, PI.toFloat() * 0.4f),
          VillagePlacement(roadX(-62f) - 12.0f, -62f, 3.5f, VillagePieceKind.ST_REMY_HOUSE, PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-96f) + 13.0f, -96f, 3.5f, VillagePieceKind.CAFE_HOUSE, -PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-30f) + 11.0f, -30f, 1.9f, VillagePieceKind.HAYSTACK, 0.3f),
          VillagePlacement(roadX(-60f) + 13.5f, -60f, 1.9f, VillagePieceKind.HAYSTACK, 1.1f),
          VillagePlacement(roadX(-70f) - 8.5f, -70f, 1.9f, VillagePieceKind.HAYSTACK, 2.0f),
          VillagePlacement(roadX(32f) + 12.0f, 32f, 3.4f, VillagePieceKind.WINDMILL, -PI.toFloat() * 0.4f),
          VillagePlacement(roadX(50f) - 10.5f, 50f, 1.9f, VillagePieceKind.HAYSTACK, 1.5f),
          VillagePlacement(roadX(-24f) - 6.0f, -24f, 0.55f, VillagePieceKind.PAINTER_EASEL, 1.2f),
          VillagePlacement(roadX(-54f) + 6.2f, -54f, 0.55f, VillagePieceKind.VILLAGER_PAIR, -1.5f),
          VillagePlacement(roadX(-36f) - 6.4f, -36f, 0.55f, VillagePieceKind.SHEPHERD, 1.4f),
          VillagePlacement(roadX(-38f) - 7.6f, -38f, 0.70f, VillagePieceKind.COW, 1.0f),
          VillagePlacement(roadX(-40f) - 7.8f, -40f, 0.70f, VillagePieceKind.COW, 1.9f, scale = 0.94f),
          VillagePlacement(roadX(-33f) + 6.6f, -33f, 0.50f, VillagePieceKind.CHICKEN, -1.1f),
          VillagePlacement(roadX(-34f) + 7.2f, -34f, 0.50f, VillagePieceKind.CHICKEN, -0.4f),
          VillagePlacement(roadX(-58f) - 6.8f, -58f, 0.60f, VillagePieceKind.SHEEP, 1.2f),
          VillagePlacement(roadX(-66f) - 6.6f, -66f, 0.50f, VillagePieceKind.DOG, 1.5f),
          VillagePlacement(roadX(-78f) + 6.8f, -78f, 0.60f, VillagePieceKind.GOAT, -1.3f),
          VillagePlacement(roadX(-92f) + 6.4f, -92f, 0.50f, VillagePieceKind.CAT, -1.7f),
        )
      VillageKey.AUTUMN_FOREST -> {
        val list = ArrayList<VillagePlacement>(40)
        for (k in -4 until 10) {
          val tz = -12f - k * 12f
          val rx = roadX(tz)
          list.add(VillagePlacement(rx - 7.8f, tz, 1.3f, VillagePieceKind.AUTUMN_TREE, (k * 0.9f), scale = 1.15f))
          list.add(VillagePlacement(rx + 8.0f, tz - 5f, 1.3f, VillagePieceKind.AUTUMN_TREE, (k * 1.4f + 1.1f), scale = 1.08f))
          if (k % 2 == 0) {
            list.add(VillagePlacement(rx - 16.5f, tz + 3f, 1.4f, VillagePieceKind.AUTUMN_TREE, (k * 1.7f), scale = 1.25f))
            list.add(VillagePlacement(rx + 17.5f, tz - 2f, 1.4f, VillagePieceKind.AUTUMN_TREE, (k * 0.6f), scale = 1.22f))
          }
        }
        list.add(VillagePlacement(roadX(-52f) - 13.5f, -52f, 3.6f, VillagePieceKind.ST_REMY_HOUSE, PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(-92f) + 13.8f, -92f, 3.6f, VillagePieceKind.YELLOW_HOUSE, -PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(-28f) - 5.9f, -28f, 0.55f, VillagePieceKind.VIOLINIST, 1.3f))
        list.add(VillagePlacement(roadX(-40f) + 6.0f, -40f, 0.55f, VillagePieceKind.FLOWER_GIRL, -1.4f))
        list.add(VillagePlacement(roadX(-64f) - 6.2f, -64f, 0.55f, VillagePieceKind.SHEPHERD, 1.2f))
        list.add(VillagePlacement(roadX(-34f) + 6.6f, -34f, 0.50f, VillagePieceKind.DOG, -1.5f))
        list.add(VillagePlacement(roadX(-56f) - 6.8f, -56f, 0.50f, VillagePieceKind.CAT, 1.1f))
        list.add(VillagePlacement(roadX(-68f) - 7.4f, -68f, 0.60f, VillagePieceKind.GOAT, 1.6f))
        list.add(VillagePlacement(roadX(-80f) + 7.2f, -80f, 0.60f, VillagePieceKind.SHEEP, -1.2f))
        list.add(VillagePlacement(roadX(-48f) - 6.6f, -48f, 0.50f, VillagePieceKind.CHICKEN, 0.8f))
        list
      }
      VillageKey.MEDITERRANEAN -> {
        val list = ArrayList<VillagePlacement>(38)
        for (k in -3 until 8) {
          val oz = -16f - k * 16f
          val rx = roadX(oz)
          list.add(VillagePlacement(rx - 7.2f, oz, 1.1f, VillagePieceKind.OLIVE_TREE, k * 1.2f, scale = 1.08f))
          list.add(VillagePlacement(rx - 6.0f, oz + 7f, 0.9f, VillagePieceKind.STONE_WALL, roadYaw(oz + 7f)))
        }
        list.add(VillagePlacement(roadX(-34f) - 12.2f, -34f, 4.2f, VillagePieceKind.MED_HOUSE, PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(-58f) - 12.8f, -58f, 4.2f, VillagePieceKind.MED_HOUSE, PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(-84f) - 13.2f, -84f, 4.2f, VillagePieceKind.MED_HOUSE, PI.toFloat() * 0.48f))
        list.add(VillagePlacement(roadX(28f) - 12.5f, 28f, 4.2f, VillagePieceKind.MED_HOUSE, PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(-46f) + 9.2f, -46f, 1.6f, VillagePieceKind.CYPRESS_GIANT, 0.6f))
        list.add(VillagePlacement(roadX(-22f) + 5.7f, -22f, 0.55f, VillagePieceKind.VILLAGER_PAIR, -1.7f))
        list.add(VillagePlacement(roadX(-30f) + 6.0f, -30f, 0.55f, VillagePieceKind.FLOWER_GIRL, -1.4f))
        list.add(VillagePlacement(roadX(-40f) + 6.8f, -40f, 0.60f, VillagePieceKind.GOAT, -1.1f))
        list.add(VillagePlacement(roadX(-42f) + 7.4f, -42f, 0.60f, VillagePieceKind.GOAT, -1.8f, scale = 0.92f))
        list.add(VillagePlacement(roadX(-52f) - 6.8f, -52f, 0.50f, VillagePieceKind.CAT, 1.4f))
        list.add(VillagePlacement(roadX(-64f) + 6.6f, -64f, 0.50f, VillagePieceKind.DOG, -1.3f))
        list.add(VillagePlacement(roadX(-72f) + 7.2f, -72f, 0.60f, VillagePieceKind.SHEEP, -0.9f))
        list.add(VillagePlacement(roadX(-26f) - 6.4f, -26f, 0.50f, VillagePieceKind.CHICKEN, 0.7f))
        list
      }
      VillageKey.MOUNTAIN_PASS -> {
        val list = ArrayList<VillagePlacement>(36)
        // Drive-through sculpted granite arch tunnels aligned cleanly to the winding mountain road
        list.add(VillagePlacement(roadX(-46f), -46f, 0f, VillagePieceKind.STONE_TUNNEL, roadYaw(-46f)))
        list.add(VillagePlacement(roadX(-112f), -112f, 0f, VillagePieceKind.STONE_TUNNEL, roadYaw(-112f)))
        list.add(VillagePlacement(roadX(38f), 38f, 0f, VillagePieceKind.STONE_TUNNEL, roadYaw(38f)))
        for (k in -3 until 9) {
          val pz = -18f - k * 15f
          val rx = roadX(pz)
          list.add(VillagePlacement(rx - 9.4f, pz, 1.3f, VillagePieceKind.SNOW_PINE, k * 0.7f, scale = 1.16f))
          list.add(VillagePlacement(rx + 9.4f, pz - 6f, 1.3f, VillagePieceKind.SNOW_PINE, k * 1.3f, scale = 1.12f))
        }
        list.add(VillagePlacement(roadX(-76f) - 13.0f, -76f, 4.0f, VillagePieceKind.SNOW_COTTAGE, PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(-28f) - 6.2f, -28f, 0.55f, VillagePieceKind.SHEPHERD, 1.3f))
        list.add(VillagePlacement(roadX(-66f) + 6.2f, -66f, 0.55f, VillagePieceKind.PAINTER_EASEL, -1.6f))
        list.add(VillagePlacement(roadX(-30f) - 7.0f, -30f, 0.60f, VillagePieceKind.GOAT, 1.1f))
        list.add(VillagePlacement(roadX(-32f) - 6.6f, -32f, 0.50f, VillagePieceKind.DOG, 1.5f))
        list.add(VillagePlacement(roadX(-72f) - 7.4f, -72f, 0.60f, VillagePieceKind.SHEEP, 0.9f))
        list.add(VillagePlacement(roadX(-80f) - 6.4f, -80f, 0.50f, VillagePieceKind.CAT, 1.4f))
        list.add(VillagePlacement(roadX(-92f) + 6.8f, -92f, 0.70f, VillagePieceKind.COW, -1.2f))
        list
      }
      VillageKey.MONTMARTRE_MILLS ->
        listOf(
          VillagePlacement(roadX(-22f) - 13.5f, -22f, 3.4f, VillagePieceKind.WINDMILL, PI.toFloat() * 0.42f),
          VillagePlacement(roadX(-46f) + 14.5f, -46f, 3.4f, VillagePieceKind.WINDMILL, -PI.toFloat() * 0.44f, scale = 1.08f),
          VillagePlacement(roadX(-78f) - 14.2f, -78f, 3.4f, VillagePieceKind.WINDMILL, PI.toFloat() * 0.46f, scale = 1.12f),
          VillagePlacement(roadX(28f) + 14.0f, 28f, 3.4f, VillagePieceKind.WINDMILL, -PI.toFloat() * 0.40f),
          VillagePlacement(roadX(-32f) - 10.6f, -32f, 3.6f, VillagePieceKind.CAFE_HOUSE, PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-58f) + 10.8f, -58f, 4.2f, VillagePieceKind.BOULEVARD_CAFE, -PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-92f) + 12.2f, -92f, 3.4f, VillagePieceKind.ST_REMY_HOUSE, -PI.toFloat() * 0.5f),
          VillagePlacement(roadX(44f) - 11.4f, 44f, 3.4f, VillagePieceKind.ST_REMY_HOUSE, PI.toFloat() * 0.5f),
          VillagePlacement(roadX(-24f) + 7.9f, -24f, 4.4f, VillagePieceKind.CAFE_TERRACE, 0f),
          VillagePlacement(roadX(-64f) - 7.9f, -64f, 4.4f, VillagePieceKind.CAFE_TERRACE, PI.toFloat()),
          VillagePlacement(roadX(-36f) + 8.6f, -36f, 2.0f, VillagePieceKind.CYPRESS_GIANT, 0.5f, scale = 1.05f),
          VillagePlacement(roadX(-70f) - 8.6f, -70f, 2.0f, VillagePieceKind.CYPRESS_GIANT, 1.4f, scale = 1.08f),
          VillagePlacement(roadX(-18f) + 5.8f, -18f, 0.55f, VillagePieceKind.PAINTER_EASEL, -2.0f),
          VillagePlacement(roadX(-40f) - 5.9f, -40f, 0.55f, VillagePieceKind.VIOLINIST, 1.3f),
          VillagePlacement(roadX(-52f) + 5.9f, -52f, 0.55f, VillagePieceKind.VILLAGER_PAIR, -1.5f),
          VillagePlacement(roadX(-68f) + 5.9f, -68f, 0.55f, VillagePieceKind.FLOWER_GIRL, -1.4f),
          VillagePlacement(roadX(-26f) + 6.0f, -26f, 0.50f, VillagePieceKind.CAT, -1.3f),
          VillagePlacement(roadX(-44f) - 6.0f, -44f, 0.50f, VillagePieceKind.DOG, 1.4f),
          VillagePlacement(roadX(-82f) - 6.6f, -82f, 0.50f, VillagePieceKind.CHICKEN, 0.8f),
          VillagePlacement(roadX(-96f) + 6.8f, -96f, 0.60f, VillagePieceKind.GOAT, -1.2f),
        )
      VillageKey.LAVENDER -> {
        val list = ArrayList<VillagePlacement>(34)
        for (k in -3 until 8) {
          val lz = -18f - k * 15f
          val rx = roadX(lz)
          list.add(VillagePlacement(rx - 9.2f, lz, 1.3f, VillagePieceKind.OLIVE_TREE, k * 1.1f, scale = 1.05f))
          list.add(VillagePlacement(rx + 10.2f, lz - 5f, 1.6f, VillagePieceKind.CYPRESS_GIANT, k * 0.5f, scale = 1.02f))
        }
        list.add(VillagePlacement(roadX(-48f) - 14.2f, -48f, 4.6f, VillagePieceKind.LAVENDER_BARN, PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(-86f) + 14.5f, -86f, 4.6f, VillagePieceKind.LAVENDER_BARN, -PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(-108f) - 15.0f, -108f, 3.4f, VillagePieceKind.WINDMILL, PI.toFloat() * 0.45f))
        list.add(VillagePlacement(roadX(34f) + 13.8f, 34f, 4.6f, VillagePieceKind.LAVENDER_BARN, -PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(-20f) + 5.8f, -20f, 0.55f, VillagePieceKind.PAINTER_EASEL, -1.9f))
        list.add(VillagePlacement(roadX(-58f) - 6.0f, -58f, 0.55f, VillagePieceKind.VIOLINIST, 1.1f))
        list.add(VillagePlacement(roadX(-34f) + 6.2f, -34f, 0.55f, VillagePieceKind.SHEPHERD, -1.5f))
        list.add(VillagePlacement(roadX(-36f) + 7.2f, -36f, 0.60f, VillagePieceKind.SHEEP, -1.2f))
        list.add(VillagePlacement(roadX(-38f) + 7.6f, -38f, 0.60f, VillagePieceKind.SHEEP, -1.8f, scale = 0.94f))
        list.add(VillagePlacement(roadX(-42f) - 7.4f, -42f, 0.70f, VillagePieceKind.COW, 1.0f))
        list.add(VillagePlacement(roadX(-52f) - 6.8f, -52f, 0.50f, VillagePieceKind.CHICKEN, 0.7f))
        list.add(VillagePlacement(roadX(-70f) + 6.8f, -70f, 0.60f, VillagePieceKind.GOAT, -1.3f))
        list.add(VillagePlacement(roadX(-26f) + 6.2f, -26f, 0.50f, VillagePieceKind.DOG, -1.4f))
        list.add(VillagePlacement(roadX(-64f) - 6.4f, -64f, 0.50f, VillagePieceKind.CAT, 1.5f))
        list
      }
      VillageKey.SNOW_VILLAGE -> {
        val list = ArrayList<VillagePlacement>(40)
        for (k in -4 until 9) {
          val sz = -16f - k * 14f
          val rx = roadX(sz)
          list.add(VillagePlacement(rx - 8.2f, sz, 1.2f, VillagePieceKind.SNOW_PINE, k * 0.8f, scale = 1.12f))
          list.add(VillagePlacement(rx + 8.4f, sz - 5f, 1.2f, VillagePieceKind.SNOW_PINE, k * 1.3f, scale = 1.06f))
        }
        list.add(VillagePlacement(roadX(-34f) - 12.2f, -34f, 4.0f, VillagePieceKind.SNOW_COTTAGE, PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(-52f) + 12.5f, -52f, 4.0f, VillagePieceKind.SNOW_COTTAGE, -PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(-74f) - 12.8f, -74f, 4.0f, VillagePieceKind.SNOW_COTTAGE, PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(-92f) + 14.2f, -92f, 5.6f, VillagePieceKind.CHURCH, -PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(28f) + 12.4f, 28f, 4.0f, VillagePieceKind.SNOW_COTTAGE, -PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(48f) - 12.4f, 48f, 4.0f, VillagePieceKind.SNOW_COTTAGE, PI.toFloat() * 0.5f))
        list.add(VillagePlacement(roadX(-22f) + 5.8f, -22f, 0.55f, VillagePieceKind.VILLAGER_PAIR, -1.4f))
        list.add(VillagePlacement(roadX(-40f) - 6.0f, -40f, 0.55f, VillagePieceKind.SHEPHERD, 1.3f))
        list.add(VillagePlacement(roadX(-42f) - 7.0f, -42f, 0.60f, VillagePieceKind.SHEEP, 1.0f))
        list.add(VillagePlacement(roadX(-46f) + 6.4f, -46f, 0.50f, VillagePieceKind.DOG, -1.5f))
        list.add(VillagePlacement(roadX(-56f) + 6.4f, -56f, 0.50f, VillagePieceKind.CAT, -1.2f))
        list.add(VillagePlacement(roadX(-64f) - 6.8f, -64f, 0.60f, VillagePieceKind.GOAT, 1.2f))
        list.add(VillagePlacement(roadX(-80f) + 7.4f, -80f, 0.70f, VillagePieceKind.COW, -1.1f))
        list.add(VillagePlacement(roadX(-30f) - 6.4f, -30f, 0.50f, VillagePieceKind.CHICKEN, 0.6f))
        list
      }
    }
  }

  /** Van Gogh's iconic Yellow House in Arles with stone plinth, corner pilasters, pitched terracotta roof, shutters & flower boxes */
  fun createYellowHouse(): MeshData {
    val mb = MeshBuilder()
    // Stone masonry plinth & main ochre walls
    mb.addBox(0f, 0.42f, 0f, 7.25f, 0.84f, 7.25f, 0.62f, 0.56f, 0.46f)
    mb.addBox(0f, 3.30f, 0f, 6.95f, 5.10f, 6.95f, 0.96f, 0.78f, 0.21f, topSkewX = 0.08f)
    // Corner plaster trim + mid-floor cornice ledge
    for (sx in floatArrayOf(-3.45f, 3.45f)) {
      for (sz in floatArrayOf(-3.45f, 3.45f)) {
        mb.addBox(sx, 3.25f, sz, 0.28f, 5.3f, 0.28f, 0.88f, 0.71f, 0.25f)
      }
    }
    mb.addBox(0.04f, 3.15f, 0f, 7.15f, 0.22f, 7.15f, 0.84f, 0.64f, 0.22f)
    // Overhanging pitched terracotta roof + red brick chimney
    mb.addGabledRoof(0.04f, 5.80f, 0f, 7.0f, 2.25f, 7.0f, 0.55f, 0.55f, 0.78f, 0.34f, 0.17f, skewX = -0.06f)
    mb.addBox(-1.9f, 7.45f, -1.5f, 0.75f, 1.7f, 0.75f, 0.68f, 0.30f, 0.20f)
    mb.addBox(-1.9f, 8.35f, -1.5f, 0.92f, 0.18f, 0.92f, 0.56f, 0.48f, 0.42f)
    // Emerald front door & warm transom
    mb.addBox(0f, 1.35f, 3.55f, 1.35f, 2.35f, 0.16f, 0.16f, 0.46f, 0.28f)
    mb.addBox(0f, 2.75f, 3.55f, 1.35f, 0.36f, 0.14f, 0.99f, 0.84f, 0.36f)
    // Louvered green shutters, glowing window panes, and Provençal flower boxes
    for (x in floatArrayOf(-2.2f, 0f, 2.2f)) {
      mb.addBox(x, 4.45f, 3.54f, 0.92f, 1.25f, 0.12f, 0.98f, 0.86f, 0.44f)
      mb.addBox(x - 0.60f, 4.45f, 3.56f, 0.30f, 1.28f, 0.14f, 0.16f, 0.50f, 0.30f)
      mb.addBox(x + 0.60f, 4.45f, 3.56f, 0.30f, 1.28f, 0.14f, 0.16f, 0.50f, 0.30f)
      mb.addBox(x, 3.74f, 3.68f, 1.18f, 0.24f, 0.32f, 0.48f, 0.28f, 0.15f)
      mb.addEllipsoid(x - 0.25f, 3.92f, 3.70f, 0.22f, 0.16f, 0.18f, 6, 4, 0.94f, 0.32f, 0.22f)
      mb.addEllipsoid(x + 0.25f, 3.92f, 3.70f, 0.22f, 0.16f, 0.18f, 6, 4, 0.98f, 0.80f, 0.16f)
    }
    for (x in floatArrayOf(-2.2f, 2.2f)) {
      mb.addBox(x, 1.75f, 3.54f, 0.92f, 1.25f, 0.12f, 0.98f, 0.84f, 0.40f)
      mb.addBox(x - 0.60f, 1.75f, 3.56f, 0.30f, 1.28f, 0.14f, 0.16f, 0.50f, 0.30f)
      mb.addBox(x + 0.60f, 1.75f, 3.56f, 0.30f, 1.28f, 0.14f, 0.16f, 0.50f, 0.30f)
    }
    return mb.build()
  }

  /** Painterly Provençal townhouse with stone foundation, timber beams, overhanging tile roof, shutters & chimney */
  fun createTownHouse(r: Float, g: Float, b: Float, litWindows: Boolean): MeshData {
    val mb = MeshBuilder()
    mb.addBox(0f, 0.35f, 0f, 4.45f, 0.70f, 5.45f, 0.56f, 0.52f, 0.46f)
    mb.addBox(0f, 2.15f, 0f, 4.20f, 3.25f, 5.20f, r, g, b, topSkewX = 0.08f)
    // Corner timber posts
    for (sx in floatArrayOf(-2.08f, 2.08f)) {
      for (sz in floatArrayOf(-2.58f, 2.58f)) {
        mb.addBox(sx, 2.15f, sz, 0.20f, 3.35f, 0.20f, 0.40f, 0.26f, 0.16f)
      }
    }
    mb.addGabledRoof(0.04f, 3.74f, 0f, 4.25f, 1.75f, 5.25f, 0.48f, 0.46f, 0.72f, 0.32f, 0.18f, skewX = -0.05f)
    mb.addBox(-1.1f, 4.85f, -1.2f, 0.55f, 1.3f, 0.55f, 0.60f, 0.32f, 0.22f)
    // Wooden arched-feel door + window shutters
    mb.addBox(0f, 1.05f, 2.66f, 0.92f, 1.85f, 0.14f, 0.38f, 0.24f, 0.14f)
    val wr = if (litWindows) 1.0f else 0.26f
    val wg = if (litWindows) 0.84f else 0.36f
    val wb = if (litWindows) 0.28f else 0.52f
    for (wx in floatArrayOf(-1.18f, 1.18f)) {
      mb.addBox(wx, 2.38f, 2.66f, 0.76f, 0.96f, 0.10f, wr, wg, wb)
      mb.addBox(wx - 0.50f, 2.38f, 2.68f, 0.24f, 0.98f, 0.12f, 0.20f, 0.46f, 0.40f)
      mb.addBox(wx + 0.50f, 2.38f, 2.68f, 0.24f, 0.98f, 0.12f, 0.20f, 0.46f, 0.40f)
      mb.addBox(wx, 2.38f, -2.66f, 0.76f, 0.96f, 0.10f, wr, wg, wb)
    }
    return mb.build()
  }

  /** Sun-washed Mediterranean villa with limestone portico, vaulted porch arch, cobalt shutters & clay barrel roof */
  fun createMedHouse(): MeshData {
    val mb = MeshBuilder()
    // Limestone terrace base + sculpted whitewashed villa walls
    mb.addBox(0f, 0.38f, 0f, 6.20f, 0.76f, 6.60f, 0.76f, 0.70f, 0.58f)
    mb.addBox(0f, 2.45f, 0f, 5.80f, 3.80f, 6.15f, 0.96f, 0.93f, 0.86f, topSkewX = 0.06f)
    // Terracotta barrel-tile pitched roof + rustic chimney
    mb.addGabledRoof(0.04f, 4.30f, 0f, 5.85f, 1.85f, 6.20f, 0.56f, 0.52f, 0.80f, 0.35f, 0.18f)
    mb.addBox(1.5f, 5.45f, -1.6f, 0.65f, 1.4f, 0.65f, 0.92f, 0.88f, 0.80f)
    // Portico columns + arched stone doorway
    mb.addCylinder(-1.35f, 1.65f, 3.45f, 0.18f, 0.15f, 2.4f, 8, 0.90f, 0.86f, 0.76f)
    mb.addCylinder(1.35f, 1.65f, 3.45f, 0.18f, 0.15f, 2.4f, 8, 0.90f, 0.86f, 0.76f)
    mb.addArchVault(0f, 2.20f, 3.35f, 0.95f, 1.38f, 0.45f, 8, 0.88f, 0.82f, 0.72f)
    mb.addBox(0f, 1.25f, 3.12f, 1.08f, 2.15f, 0.14f, 0.12f, 0.38f, 0.82f)
    // Cobalt shutters & terracotta flowerpots
    for (wx in floatArrayOf(-1.85f, 1.85f)) {
      mb.addBox(wx, 2.85f, 3.14f, 0.86f, 1.18f, 0.10f, 0.22f, 0.34f, 0.52f)
      mb.addBox(wx - 0.54f, 2.85f, 3.16f, 0.26f, 1.20f, 0.14f, 0.14f, 0.42f, 0.86f)
      mb.addBox(wx + 0.54f, 2.85f, 3.16f, 0.26f, 1.20f, 0.14f, 0.14f, 0.42f, 0.86f)
      mb.addBox(wx, 2.18f, 3.28f, 1.05f, 0.22f, 0.28f, 0.74f, 0.36f, 0.20f)
      mb.addEllipsoid(wx, 2.38f, 3.28f, 0.34f, 0.18f, 0.18f, 6, 4, 0.92f, 0.24f, 0.42f)
    }
    return mb.build()
  }

  /** Cozy snow-capped alpine chalet with river-stone base, cross-timber gable, snow blanket & warm glowing windows */
  fun createSnowCottage(): MeshData {
    val mb = MeshBuilder()
    // Fieldstone base + warm timber walls
    mb.addBox(0f, 0.52f, 0f, 6.0f, 1.04f, 5.8f, 0.44f, 0.46f, 0.52f)
    mb.addBox(0f, 2.32f, 0f, 5.5f, 2.75f, 5.2f, 0.52f, 0.34f, 0.22f, topSkewX = 0.06f)
    // Vertical & diagonal Alpine timber framing
    for (sx in floatArrayOf(-2.72f, 0f, 2.72f)) {
      mb.addBox(sx, 2.32f, 2.64f, 0.22f, 2.78f, 0.14f, 0.30f, 0.19f, 0.12f)
      mb.addBox(sx, 2.32f, -2.64f, 0.22f, 2.78f, 0.14f, 0.30f, 0.19f, 0.12f)
    }
    mb.addBox(0f, 1.15f, 0f, 5.65f, 0.20f, 5.35f, 0.32f, 0.20f, 0.13f)
    // Overhanging chalet gable + thick drifting snow cap
    mb.addGabledRoof(0.04f, 3.62f, 0f, 5.6f, 2.35f, 5.3f, 0.68f, 0.62f, 0.26f, 0.22f, 0.26f)
    mb.addGabledRoof(0.04f, 3.84f, 0f, 5.8f, 2.30f, 5.5f, 0.72f, 0.66f, 0.94f, 0.96f, 1.0f)
    mb.addBox(1.55f, 5.55f, -1.0f, 0.70f, 1.65f, 0.70f, 0.52f, 0.48f, 0.46f)
    mb.addEllipsoid(1.55f, 6.45f, -1.0f, 0.45f, 0.22f, 0.45f, 7, 4, 0.94f, 0.96f, 1.0f)
    // Arched timber doorway & glowing amber windows + snow sills
    mb.addBox(0f, 1.38f, 2.66f, 1.05f, 1.75f, 0.16f, 0.36f, 0.22f, 0.12f)
    for (wx in floatArrayOf(-1.45f, 1.45f)) {
      mb.addBox(wx, 2.25f, 2.66f, 0.96f, 1.06f, 0.12f, 1.0f, 0.85f, 0.32f)
      mb.addBox(wx, 1.66f, 2.75f, 1.14f, 0.18f, 0.22f, 0.92f, 0.95f, 1.0f)
      mb.addBox(wx, 2.25f, -2.66f, 0.96f, 1.06f, 0.12f, 1.0f, 0.85f, 0.32f)
    }
    return mb.build()
  }

  /** Parisian Mansard-roofed boulevard cafe with arched vitrine, striped awning, wrought-iron balconies & dormer roofs */
  fun createBoulevardCafe(): MeshData {
    val mb = MeshBuilder()
    mb.addBox(0f, 3.40f, 0f, 6.4f, 6.80f, 7.6f, 0.34f, 0.38f, 0.50f)
    mb.addBox(0f, 3.05f, 0f, 6.65f, 0.24f, 7.85f, 0.50f, 0.54f, 0.64f)
    // Mansard slate roof + sculpted attic dormers
    mb.addGabledRoof(0f, 6.76f, 0f, 6.45f, 2.15f, 7.65f, 0.35f, 0.35f, 0.16f, 0.20f, 0.34f)
    for (dx in floatArrayOf(-1.6f, 1.6f)) {
      mb.addBox(dx, 7.55f, 2.9f, 0.95f, 1.05f, 0.95f, 0.98f, 0.86f, 0.42f)
    }
    // Warm amber vitrine + arched facade framing & striped crimson canopy
    mb.addBox(0f, 1.45f, 3.86f, 5.4f, 2.25f, 0.14f, 1.0f, 0.78f, 0.28f)
    for (px in floatArrayOf(-2.65f, 0f, 2.65f)) {
      mb.addCylinder(px, 1.45f, 3.92f, 0.15f, 0.13f, 2.4f, 8, 0.20f, 0.22f, 0.30f)
    }
    mb.addBox(0f, 2.86f, 4.42f, 5.85f, 0.24f, 1.50f, 0.88f, 0.22f, 0.24f, topSkewX = 0.0f, topSkewZ = -0.25f)
    // Upper glowing French windows & Juliet balcony rails
    for (wx in floatArrayOf(-1.8f, 0f, 1.8f)) {
      mb.addBox(wx, 5.05f, 3.86f, 1.05f, 1.50f, 0.12f, 1.0f, 0.86f, 0.44f)
      mb.addBox(wx, 4.35f, 4.02f, 1.24f, 0.42f, 0.28f, 0.12f, 0.14f, 0.20f)
    }
    return mb.build()
  }

  /** Warm limestone Provence farmhouse & barn with double wooden archway, tile roof & dormer loft */
  fun createLavenderBarn(): MeshData {
    val mb = MeshBuilder()
    mb.addBox(0f, 0.38f, 0f, 7.45f, 0.76f, 6.45f, 0.68f, 0.62f, 0.52f)
    mb.addBox(0f, 2.40f, 0f, 7.15f, 3.85f, 6.15f, 0.89f, 0.83f, 0.72f, topSkewX = 0.08f)
    mb.addGabledRoof(0.06f, 4.28f, 0f, 7.20f, 2.35f, 6.20f, 0.58f, 0.55f, 0.76f, 0.40f, 0.26f, skewX = -0.05f)
    // Arched stone frame + lavender-painted barn doors
    mb.addArchVault(0f, 2.20f, 3.16f, 1.05f, 1.48f, 0.38f, 8, 0.76f, 0.70f, 0.60f)
    mb.addBox(0f, 1.35f, 3.12f, 2.05f, 2.50f, 0.14f, 0.46f, 0.38f, 0.70f)
    // Timber loft window + glowing lantern beside doorway
    mb.addBox(0f, 3.65f, 3.16f, 0.95f, 0.95f, 0.12f, 0.98f, 0.84f, 0.36f)
    mb.addBox(1.55f, 2.35f, 3.24f, 0.26f, 0.36f, 0.26f, 1.0f, 0.86f, 0.34f)
    return mb.build()
  }

  /** Sculpted curved twin-arch Provençal masonry stone bridge spanning the river channel */
  fun createStoneArchBridge(): MeshData {
    val mb = MeshBuilder()
    // Left & right twin vaulted stone masonry arches (center X = -4.6 & +4.6)
    mb.addArchVault(-4.6f, -0.2f, 0f, 3.35f, 4.75f, 5.15f, 10, 0.62f, 0.58f, 0.50f)
    mb.addArchVault(4.6f, -0.2f, 0f, 3.35f, 4.75f, 5.15f, 10, 0.62f, 0.58f, 0.50f)
    // Heavy stone river piers + sculpted cutwaters
    for (px in floatArrayOf(-9.3f, 0f, 9.3f)) {
      mb.addBox(px, 0.45f, 0f, 2.2f, 4.5f, 5.3f, 0.48f, 0.46f, 0.42f)
      mb.addCylinder(px, 0.45f, 2.85f, 0.95f, 0.72f, 4.2f, 7, 0.45f, 0.43f, 0.40f)
      mb.addCylinder(px, 0.45f, -2.85f, 0.95f, 0.72f, 4.2f, 7, 0.45f, 0.43f, 0.40f)
    }
    // Cobblestone roadbed deck + sculpted stone coping & parapets
    mb.addBox(0f, 2.75f, 0f, 22.0f, 0.52f, 5.2f, 0.64f, 0.59f, 0.52f)
    mb.addBox(0f, 3.42f, 2.45f, 22.0f, 0.90f, 0.44f, 0.58f, 0.54f, 0.48f)
    mb.addBox(0f, 3.42f, -2.45f, 22.0f, 0.90f, 0.44f, 0.58f, 0.54f, 0.48f)
    // Bridge posts & glowing brass oil lanterns
    for (lx in floatArrayOf(-9.0f, 0f, 9.0f)) {
      mb.addBox(lx, 3.72f, 2.45f, 0.62f, 0.48f, 0.62f, 0.52f, 0.48f, 0.44f)
      mb.addBox(lx, 3.72f, -2.45f, 0.62f, 0.48f, 0.62f, 0.52f, 0.48f, 0.44f)
    }
    for (lx in floatArrayOf(-4.8f, 4.8f)) {
      mb.addCylinder(lx, 4.10f, 2.45f, 0.08f, 0.07f, 0.65f, 6, 0.16f, 0.18f, 0.22f)
      mb.addBox(lx, 4.55f, 2.45f, 0.42f, 0.52f, 0.42f, 1.0f, 0.86f, 0.34f)
      mb.addCylinder(lx, 4.10f, -2.45f, 0.08f, 0.07f, 0.65f, 6, 0.16f, 0.18f, 0.22f)
      mb.addBox(lx, 4.55f, -2.45f, 0.42f, 0.52f, 0.42f, 1.0f, 0.86f, 0.34f)
    }
    return mb.build()
  }

  /** Sculpted curved alpine granite mountain tunnel with stone portal vault, mossy boulders & snow drift crown */
  fun createStoneTunnelArch(): MeshData {
    val mb = MeshBuilder()
    // True curved stone arch vault framing the 10.6m road clearance
    mb.addArchVault(0f, 2.2f, 0f, 5.35f, 7.60f, 13.0f, 12, 0.46f, 0.48f, 0.53f)
    // Thick tapered rock piers grounded below road level
    mb.addBox(-6.5f, 1.15f, 0f, 2.4f, 3.2f, 13.0f, 0.42f, 0.44f, 0.49f)
    mb.addBox(6.5f, 1.15f, 0f, 2.4f, 3.2f, 13.0f, 0.42f, 0.44f, 0.49f)
    // Sculpted alpine mountain rock shoulders & snow-dusted summit boulders
    val rockOffsets =
      arrayOf(
        floatArrayOf(-5.2f, 6.2f, -3.5f, 3.8f, 2.4f, 4.5f),
        floatArrayOf(5.2f, 6.1f, -3.2f, 3.8f, 2.3f, 4.5f),
        floatArrayOf(0f, 8.6f, -2.8f, 6.4f, 2.5f, 4.4f),
        floatArrayOf(-4.8f, 6.3f, 3.4f, 3.9f, 2.3f, 4.5f),
        floatArrayOf(4.9f, 6.0f, 3.2f, 3.8f, 2.2f, 4.4f),
        floatArrayOf(0f, 8.5f, 2.8f, 6.2f, 2.4f, 4.4f),
      )
    for (rk in rockOffsets) {
      mb.addEllipsoid(rk[0], rk[1], rk[2], rk[3], rk[4], rk[5], 8, 5, 0.38f, 0.41f, 0.46f)
      mb.addEllipsoid(rk[0], rk[1] + rk[4] * 0.56f, rk[2], rk[3] * 0.78f, rk[4] * 0.48f, rk[5] * 0.78f, 7, 4, 0.88f, 0.92f, 0.98f)
    }
    // Warm amber tunnel guide lanterns inside portal edges
    for (pz in floatArrayOf(-6.2f, 6.2f)) {
      mb.addBox(-5.15f, 3.2f, pz, 0.28f, 0.42f, 0.28f, 1.0f, 0.82f, 0.30f)
      mb.addBox(5.15f, 3.2f, pz, 0.28f, 0.42f, 0.28f, 1.0f, 0.82f, 0.30f)
    }
    return mb.build()
  }

  /** Fiery crimson, burnt-orange, and golden-ochre Autumn forest tree with branching boughs & painterly foliage billows */
  fun createAutumnTree(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinder(0f, 1.75f, 0f, 0.44f, 0.26f, 3.5f, 7, 0.27f, 0.17f, 0.11f)
    mb.addCylinder(-0.55f, 3.65f, 0.3f, 0.20f, 0.10f, 2.0f, 6, 0.27f, 0.17f, 0.11f, topSkewX = -0.55f)
    mb.addCylinder(0.55f, 3.75f, -0.3f, 0.20f, 0.10f, 2.0f, 6, 0.27f, 0.17f, 0.11f, topSkewX = 0.55f)
    mb.addEllipsoid(0f, 5.1f, 0f, 2.45f, 1.85f, 2.30f, 8, 6, 0.88f, 0.34f, 0.12f, tiltZ = 0.12f)
    mb.addEllipsoid(-1.35f, 5.4f, 0.65f, 1.65f, 1.35f, 1.55f, 7, 5, 0.96f, 0.60f, 0.14f, tiltZ = -0.18f)
    mb.addEllipsoid(1.25f, 5.7f, -0.55f, 1.55f, 1.30f, 1.50f, 7, 5, 0.78f, 0.18f, 0.11f, tiltZ = 0.20f)
    mb.addEllipsoid(0.15f, 6.85f, 0.1f, 1.45f, 1.25f, 1.40f, 7, 5, 0.98f, 0.74f, 0.18f)
    return mb.build()
  }

  /** Sculpted alpine pine with billowing evergreen boughs and thick impasto snow cushions */
  fun createSnowPine(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinder(0f, 1.4f, 0f, 0.38f, 0.22f, 2.8f, 6, 0.25f, 0.17f, 0.12f)
    for (tier in 0 until 4) {
      val r = 2.30f - tier * 0.42f
      val y = 2.95f + tier * 1.85f
      for (k in 0 until 3) {
        val a = tier * 0.9f + k * (2f * PI.toFloat() / 3f)
        val bx = cos(a) * r * 0.38f
        val bz = sin(a) * r * 0.38f
        mb.addEllipsoid(bx, y, bz, r * 0.72f, 0.78f, r * 0.72f, 7, 4, 0.11f, 0.30f, 0.22f, tiltZ = -bx * 0.10f)
        mb.addEllipsoid(bx, y + 0.34f, bz, r * 0.60f, 0.50f, r * 0.60f, 6, 4, 0.90f, 0.95f, 1.0f)
      }
    }
    mb.addEllipsoid(0f, 9.75f, 0f, 0.62f, 1.05f, 0.62f, 7, 5, 0.92f, 0.96f, 1.0f)
    return mb.build()
  }

  /** Van Gogh's gnarled Saint-Remy olive tree with twisted split trunk & billowing silver-sage leaves */
  fun createOliveTree(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinder(0f, 1.45f, 0f, 0.46f, 0.28f, 2.9f, 7, 0.34f, 0.25f, 0.17f, topSkewX = 0.24f)
    mb.addCylinder(-0.4f, 3.0f, 0.2f, 0.20f, 0.10f, 1.5f, 6, 0.34f, 0.25f, 0.17f, topSkewX = -0.45f)
    mb.addCylinder(0.5f, 3.1f, -0.2f, 0.20f, 0.10f, 1.5f, 6, 0.34f, 0.25f, 0.17f, topSkewX = 0.45f)
    mb.addEllipsoid(0.15f, 4.15f, 0f, 2.35f, 1.35f, 2.25f, 8, 5, 0.46f, 0.59f, 0.38f, tiltZ = 0.10f)
    mb.addEllipsoid(-1.15f, 4.55f, 0.55f, 1.55f, 1.05f, 1.45f, 7, 5, 0.58f, 0.69f, 0.48f, tiltZ = -0.18f)
    mb.addEllipsoid(1.15f, 4.45f, -0.50f, 1.50f, 1.00f, 1.45f, 7, 5, 0.39f, 0.53f, 0.33f, tiltZ = 0.16f)
    return mb.build()
  }

  /** Auvers-sur-Oise Church with Gothic nave, arched rose doorway, twin side chapels, steep slate roofs & soaring spire */
  fun createChurch(): MeshData {
    val mb = MeshBuilder()
    // Nave body + steep pitched slate roof
    mb.addBox(0f, 2.65f, 0f, 5.4f, 5.3f, 10.2f, 0.38f, 0.44f, 0.58f, topSkewX = 0.10f)
    mb.addGabledRoof(0.05f, 5.26f, 0f, 5.5f, 2.95f, 10.3f, 0.36f, 0.35f, 0.19f, 0.24f, 0.38f, skewX = -0.06f)
    // Side buttresses along nave
    for (bz in floatArrayOf(-3.2f, 0f, 3.2f)) {
      mb.addBox(-2.85f, 1.9f, bz, 0.55f, 3.8f, 0.70f, 0.34f, 0.40f, 0.54f, topScaleX = 0.65f)
      mb.addBox(2.85f, 1.9f, bz, 0.55f, 3.8f, 0.70f, 0.34f, 0.40f, 0.54f, topScaleX = 0.65f)
      mb.addBox(2.74f, 2.8f, bz, 0.12f, 1.65f, 0.80f, 1.0f, 0.84f, 0.34f)
    }
    // Bell tower + octagonal spire
    mb.addBox(0f, 4.8f, 5.6f, 2.6f, 9.6f, 2.6f, 0.38f, 0.45f, 0.60f, topSkewX = 0.08f)
    mb.addCylinder(0.08f, 12.6f, 5.6f, 1.75f, 0.06f, 6.4f, 8, 0.17f, 0.21f, 0.34f, topSkewX = -0.06f)
    // Arched Gothic portal & circular rose window above entrance
    mb.addArchVault(0f, 1.85f, 6.96f, 0.68f, 1.02f, 0.36f, 8, 0.52f, 0.50f, 0.46f)
    mb.addBox(0f, 1.25f, 6.92f, 1.28f, 2.1f, 0.14f, 0.26f, 0.17f, 0.12f)
    mb.addEllipsoid(0f, 4.35f, 6.94f, 0.74f, 0.74f, 0.12f, 10, 5, 1.0f, 0.82f, 0.32f)
    return mb.build()
  }

  /** Sculpted swirling flame-shaped Van Gogh Cypress tree composed of layered vertical foliage lobes */
  fun createGiantCypress(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinder(0f, 1.3f, 0f, 0.45f, 0.30f, 2.6f, 6, 0.24f, 0.16f, 0.09f)
    for (k in 0 until 7) {
      val rad = 1.75f - k * 0.20f
      val y = 2.8f + k * 1.65f
      val sway = if (k % 2 == 0) 0.14f else -0.14f
      val shade = if (k % 2 == 0) 1.05f else 0.90f
      mb.addEllipsoid(sway, y, 0f, rad, 1.95f, rad * 0.94f, 8, 5, 0.10f * shade, 0.25f * shade, 0.17f * shade, tiltZ = -sway * 0.35f)
    }
    mb.addEllipsoid(0.08f, 14.0f, 0f, 0.46f, 1.35f, 0.46f, 6, 5, 0.12f, 0.29f, 0.19f, tiltZ = -0.12f)
    return mb.build()
  }

  /** Sculpted blossoming Almond tree with forked boughs & fluffy pink-white blossom clouds */
  fun createAlmondTree(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinder(0f, 1.5f, 0f, 0.38f, 0.24f, 3.0f, 7, 0.29f, 0.20f, 0.14f)
    for (k in 0 until 5) {
      val a = (k / 5f) * (2f * PI.toFloat())
      val bx = cos(a) * 1.18f
      val bz = sin(a) * 1.18f
      mb.addCylinder(bx * 0.55f, 3.4f, bz * 0.55f, 0.15f, 0.08f, 2.4f, 5, 0.29f, 0.20f, 0.14f, topSkewX = bx * 0.45f)
      mb.addEllipsoid(bx * 1.25f, 4.55f, bz * 1.25f, 1.15f, 0.92f, 1.15f, 7, 5, 0.99f, 0.86f, 0.91f)
      mb.addEllipsoid(bx * 1.45f, 5.20f, bz * 1.45f, 0.85f, 0.72f, 0.85f, 6, 4, 1.0f, 0.93f, 0.96f)
    }
    mb.addEllipsoid(0f, 5.45f, 0f, 1.20f, 0.92f, 1.20f, 7, 5, 1.0f, 0.90f, 0.94f)
    return mb.build()
  }

  /** Café Terrace at Night: warm ochre wall, awning, amber terrace, round bistro tables, curved chairs & warm globes */
  fun createCafeTerrace(): MeshData {
    val mb = MeshBuilder()
    mb.addBox(3.0f, 3.0f, 0f, 6.0f, 6.0f, 9.0f, 0.82f, 0.70f, 0.52f)
    mb.addGabledRoof(3.0f, 6.0f, 0f, 6.0f, 1.75f, 9.0f, 0.35f, 0.35f, 0.36f, 0.26f, 0.24f)
    mb.addBox(-1.45f, 3.75f, 0f, 3.3f, 0.28f, 8.2f, 1.0f, 0.72f, 0.12f, topSkewX = -0.35f)
    mb.addBox(-1.65f, 0.10f, 0f, 3.6f, 0.20f, 8.2f, 0.92f, 0.62f, 0.22f)
    for (k in 0 until 4) {
      val tz = -3.0f + k * 2.0f
      mb.addCylinder(-1.65f, 0.48f, tz, 0.07f, 0.07f, 0.76f, 6, 0.40f, 0.26f, 0.14f)
      mb.addCylinder(-1.65f, 0.88f, tz, 0.48f, 0.48f, 0.07f, 10, 0.95f, 0.92f, 0.84f)
      // Two bistro chairs flanking each table
      mb.addBox(-2.25f, 0.44f, tz, 0.36f, 0.46f, 0.36f, 0.45f, 0.28f, 0.16f)
      mb.addBox(-2.42f, 0.84f, tz, 0.08f, 0.56f, 0.34f, 0.45f, 0.28f, 0.16f)
    }
    for (k in 0 until 3) {
      mb.addBox(-0.04f, 4.65f, -2.8f + k * 2.8f, 0.10f, 1.55f, 1.1f, 1.0f, 0.80f, 0.32f)
    }
    mb.addEllipsoid(-0.25f, 3.35f, 0f, 0.26f, 0.28f, 0.26f, 7, 5, 1.0f, 0.88f, 0.38f)
    return mb.build()
  }

  fun createLampPost(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinder(0f, 1.5f, 0f, 0.12f, 0.07f, 3.0f, 7, 0.12f, 0.14f, 0.20f)
    mb.addCylinder(0f, 0.2f, 0f, 0.24f, 0.14f, 0.4f, 7, 0.14f, 0.16f, 0.22f)
    return mb.build()
  }

  fun createPaintDropGem(): MeshData {
    val mb = MeshBuilder()
    val r = 0.56f
    val top = mb.addVertex(0f, r * 1.25f, 0f, 0f, 1f, 0f, 1f, 1f, 1f, -1f)
    val bot = mb.addVertex(0f, -r * 1.05f, 0f, 0f, -1f, 0f, 1f, 1f, 1f, -1f)
    val segs = 6
    val ring = IntArray(segs + 1)
    for (i in 0..segs) {
      val a = (i.toFloat() / segs) * (2f * PI.toFloat())
      val nx = cos(a)
      val nz = sin(a)
      ring[i] = mb.addVertex(nx * r, 0f, nz * r, nx, 0.15f, nz, 1f, 1f, 1f, -1f)
    }
    for (i in 0 until segs) {
      mb.addTriangle(top, ring[i + 1], ring[i])
      mb.addTriangle(bot, ring[i], ring[i + 1])
    }
    return mb.build()
  }

  fun createStarDrop(): MeshData {
    val mb = MeshBuilder()
    val outer = 0.72f
    val inner = 0.32f
    val thick = 0.24f
    val frontCenter = mb.addVertex(0f, 0f, thick, 0f, 0f, 1f, 1f, 1f, 1f, -1f)
    val backCenter = mb.addVertex(0f, 0f, -thick, 0f, 0f, -1f, 1f, 1f, 1f, -1f)
    val pts = 10
    val ring = IntArray(pts + 1)
    for (i in 0..pts) {
      val a = (i.toFloat() / pts) * (2f * PI.toFloat()) + PI.toFloat() * 0.5f
      val rad = if (i % 2 == 0) outer else inner
      val x = cos(a) * rad
      val y = sin(a) * rad
      ring[i] = mb.addVertex(x, y, 0f, cos(a) * 0.5f, sin(a) * 0.5f, 0f, 1f, 1f, 1f, -1f)
    }
    for (i in 0 until pts) {
      mb.addTriangle(frontCenter, ring[i], ring[i + 1])
      mb.addTriangle(backCenter, ring[i + 1], ring[i])
    }
    return mb.build()
  }

  fun createBeaconRing(): MeshData {
    val mb = MeshBuilder()
    val segs = 28
    val rIn = 0.72f
    val rOut = 0.92f
    val yOff = 0.04f
    val inner = IntArray(segs + 1)
    val outer = IntArray(segs + 1)
    for (i in 0..segs) {
      val a = (i.toFloat() / segs) * (2f * PI.toFloat())
      val ca = cos(a)
      val sa = sin(a)
      inner[i] = mb.addVertex(ca * rIn, yOff, sa * rIn, 0f, 1f, 0f, 1f, 1f, 1f, -1f)
      outer[i] = mb.addVertex(ca * rOut, yOff, sa * rOut, 0f, 1f, 0f, 1f, 1f, 1f, -1f)
    }
    for (i in 0 until segs) {
      mb.addQuad(inner[i], outer[i], outer[i + 1], inner[i + 1])
    }
    return mb.build()
  }

  fun createBeaconShaft(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinder(0f, 11f, 0f, 0.28f, 0.14f, 22f, 10, 1f, 1f, 1f, capTop = false, capBottom = false)
    return mb.build()
  }

  /**
   * 3D roadside Van Gogh painter standing at a wooden tripod easel painting the sunlit meadow
   */
  fun createPainterAtEasel(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinder(-0.42f, 1.05f, -0.78f, 0.045f, 0.04f, 2.15f, 6, 0.46f, 0.29f, 0.14f, topSkewX = 0.28f)
    mb.addCylinder(0.42f, 1.05f, -0.78f, 0.045f, 0.04f, 2.15f, 6, 0.46f, 0.29f, 0.14f, topSkewX = -0.28f)
    mb.addCylinder(0f, 1.02f, -1.16f, 0.04f, 0.038f, 2.12f, 6, 0.42f, 0.26f, 0.12f)
    mb.addBox(0f, 1.15f, -0.80f, 1.04f, 0.08f, 0.14f, 0.52f, 0.34f, 0.16f)
    mb.addBox(0f, 1.62f, -0.82f, 0.96f, 0.78f, 0.06f, 0.94f, 0.90f, 0.78f)
    mb.addBox(0f, 1.76f, -0.78f, 0.84f, 0.34f, 0.02f, 0.24f, 0.56f, 0.90f)
    mb.addBox(0f, 1.44f, -0.78f, 0.84f, 0.30f, 0.02f, 0.96f, 0.78f, 0.16f)

    mb.addCylinder(-0.14f, 0.45f, 0.08f, 0.10f, 0.09f, 0.90f, 8, 0.16f, 0.22f, 0.38f)
    mb.addCylinder(0.14f, 0.45f, 0.08f, 0.10f, 0.09f, 0.90f, 8, 0.16f, 0.22f, 0.38f)
    mb.addCylinder(0f, 1.24f, 0.08f, 0.23f, 0.25f, 0.76f, 10, 0.93f, 0.90f, 0.82f)
    mb.addCylinder(-0.34f, 1.28f, -0.18f, 0.18f, 0.18f, 0.03f, 10, 0.58f, 0.38f, 0.18f)
    mb.addCylinder(0.28f, 1.38f, -0.26f, 0.06f, 0.045f, 0.46f, 7, 0.93f, 0.90f, 0.82f, topSkewX = -0.10f)
    mb.addCylinder(0.18f, 1.50f, -0.46f, 0.015f, 0.01f, 0.28f, 6, 0.96f, 0.76f, 0.18f)
    mb.addEllipsoid(0f, 1.76f, 0.08f, 0.15f, 0.17f, 0.15f, 8, 6, 0.86f, 0.62f, 0.46f)
    mb.addCylinder(0f, 1.91f, 0.08f, 0.31f, 0.30f, 0.03f, 14, 0.94f, 0.78f, 0.28f)
    mb.addCylinder(0f, 1.98f, 0.08f, 0.17f, 0.14f, 0.13f, 12, 0.88f, 0.72f, 0.24f)
    mb.addCylinder(0f, 1.93f, 0.08f, 0.175f, 0.172f, 0.03f, 12, 0.14f, 0.28f, 0.56f)
    return mb.build()
  }

  /**
   * 3D figure in straw sunhat & emerald-green Van Gogh coat playing a walnut violin amid the flowers
   */
  fun createViolinistFigure(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinder(-0.13f, 0.45f, 0f, 0.095f, 0.085f, 0.90f, 8, 0.14f, 0.18f, 0.24f)
    mb.addCylinder(0.13f, 0.45f, 0f, 0.095f, 0.085f, 0.90f, 8, 0.14f, 0.18f, 0.24f)
    mb.addCylinder(0f, 1.24f, 0f, 0.24f, 0.23f, 0.82f, 12, 0.11f, 0.44f, 0.27f)
    mb.addCylinder(0f, 1.56f, -0.04f, 0.10f, 0.09f, 0.14f, 10, 0.95f, 0.93f, 0.88f)
    mb.addCylinder(-0.24f, 1.44f, -0.20f, 0.055f, 0.045f, 0.44f, 8, 0.11f, 0.44f, 0.27f)
    mb.addCylinder(0.24f, 1.40f, -0.22f, 0.055f, 0.045f, 0.42f, 8, 0.11f, 0.44f, 0.27f)
    mb.addBox(-0.18f, 1.56f, -0.32f, 0.18f, 0.05f, 0.46f, 0.48f, 0.22f, 0.09f, topScaleX = 0.82f)
    mb.addBox(-0.12f, 1.58f, -0.64f, 0.035f, 0.03f, 0.26f, 0.22f, 0.12f, 0.06f)
    mb.addBox(0.06f, 1.58f, -0.42f, 0.62f, 0.015f, 0.015f, 0.96f, 0.94f, 0.88f)
    mb.addEllipsoid(0f, 1.76f, 0f, 0.15f, 0.17f, 0.15f, 8, 6, 0.86f, 0.62f, 0.46f)
    mb.addEllipsoid(0f, 1.69f, -0.08f, 0.13f, 0.09f, 0.11f, 7, 5, 0.72f, 0.30f, 0.11f)
    mb.addCylinder(0f, 1.92f, 0f, 0.34f, 0.33f, 0.03f, 14, 0.95f, 0.80f, 0.30f)
    mb.addCylinder(0f, 1.99f, 0f, 0.17f, 0.14f, 0.13f, 12, 0.90f, 0.74f, 0.26f)
    mb.addCylinder(0f, 1.94f, 0f, 0.175f, 0.172f, 0.025f, 12, 0.16f, 0.22f, 0.38f)
    return mb.build()
  }

  /**
   * Pair of 19th-century Provincial villagers strolling & chatting beside the village road
   */
  fun createVillagerPair(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinder(-0.52f, 0.42f, 0f, 0.09f, 0.08f, 0.84f, 7, 0.18f, 0.20f, 0.28f)
    mb.addCylinder(-0.34f, 0.42f, 0f, 0.09f, 0.08f, 0.84f, 7, 0.18f, 0.20f, 0.28f)
    mb.addCylinder(-0.43f, 1.18f, 0f, 0.22f, 0.20f, 0.74f, 10, 0.18f, 0.40f, 0.76f)
    mb.addEllipsoid(-0.43f, 1.66f, 0f, 0.14f, 0.15f, 0.14f, 8, 5, 0.88f, 0.66f, 0.50f)
    mb.addCylinder(-0.43f, 1.80f, 0f, 0.19f, 0.15f, 0.07f, 10, 0.14f, 0.20f, 0.36f)

    mb.addCylinder(0.46f, 0.52f, 0.12f, 0.30f, 0.16f, 1.04f, 10, 0.82f, 0.38f, 0.22f)
    mb.addCylinder(0.46f, 1.24f, 0.12f, 0.17f, 0.19f, 0.48f, 9, 0.96f, 0.92f, 0.82f)
    mb.addEllipsoid(0.46f, 1.60f, 0.12f, 0.13f, 0.14f, 0.13f, 8, 5, 0.88f, 0.66f, 0.50f)
    mb.addCylinder(0.46f, 1.74f, 0.12f, 0.26f, 0.24f, 0.03f, 12, 0.95f, 0.82f, 0.38f)
    mb.addCylinder(0.46f, 1.80f, 0.12f, 0.14f, 0.12f, 0.10f, 10, 0.90f, 0.76f, 0.32f)
    return mb.build()
  }

  /** Provençal flower seller with flowing sky-blue dress, straw sunhat & wicker basket full of sunflowers */
  fun createFlowerGirl(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinder(0f, 0.52f, 0f, 0.34f, 0.17f, 1.04f, 10, 0.24f, 0.48f, 0.82f)
    mb.addCylinder(0f, 1.22f, 0f, 0.18f, 0.19f, 0.48f, 9, 0.96f, 0.92f, 0.80f)
    // Arms holding wicker basket
    mb.addCylinder(-0.20f, 1.20f, -0.16f, 0.055f, 0.045f, 0.38f, 7, 0.90f, 0.70f, 0.54f)
    mb.addCylinder(0.20f, 1.20f, -0.16f, 0.055f, 0.045f, 0.38f, 7, 0.90f, 0.70f, 0.54f)
    mb.addCylinder(0f, 1.06f, -0.34f, 0.24f, 0.19f, 0.28f, 9, 0.70f, 0.48f, 0.22f)
    // Bright Van Gogh flower bouquet inside basket
    mb.addEllipsoid(-0.10f, 1.25f, -0.34f, 0.14f, 0.12f, 0.14f, 6, 4, 0.99f, 0.82f, 0.14f)
    mb.addEllipsoid(0.11f, 1.26f, -0.32f, 0.13f, 0.12f, 0.13f, 6, 4, 0.96f, 0.54f, 0.18f)
    mb.addEllipsoid(0f, 1.29f, -0.40f, 0.14f, 0.12f, 0.14f, 6, 4, 0.92f, 0.28f, 0.34f)
    // Head & wide sunhat
    mb.addEllipsoid(0f, 1.58f, 0f, 0.14f, 0.15f, 0.14f, 8, 5, 0.90f, 0.68f, 0.52f)
    mb.addCylinder(0f, 1.72f, 0f, 0.31f, 0.29f, 0.03f, 12, 0.96f, 0.82f, 0.34f)
    mb.addCylinder(0f, 1.78f, 0f, 0.15f, 0.13f, 0.11f, 10, 0.92f, 0.76f, 0.28f)
    mb.addCylinder(0f, 1.74f, 0f, 0.16f, 0.16f, 0.025f, 10, 0.86f, 0.24f, 0.26f)
    return mb.build()
  }

  /** Village shepherd in warm ochre cloak & felt hat leaning on a carved wooden crook staff */
  fun createShepherd(): MeshData {
    val mb = MeshBuilder()
    mb.addCylinder(-0.13f, 0.44f, 0f, 0.095f, 0.085f, 0.88f, 7, 0.24f, 0.20f, 0.17f)
    mb.addCylinder(0.13f, 0.44f, 0f, 0.095f, 0.085f, 0.88f, 7, 0.24f, 0.20f, 0.17f)
    // Wool cloak & vest
    mb.addCylinder(0f, 1.18f, 0f, 0.26f, 0.22f, 0.82f, 10, 0.64f, 0.48f, 0.26f)
    mb.addCylinder(0f, 1.45f, 0.05f, 0.28f, 0.21f, 0.36f, 10, 0.34f, 0.26f, 0.20f)
    // Wooden shepherd's crook staff on right hand
    mb.addCylinder(0.36f, 1.05f, -0.14f, 0.035f, 0.030f, 2.08f, 6, 0.46f, 0.29f, 0.14f)
    mb.addEllipsoid(0.36f, 2.10f, -0.14f, 0.10f, 0.10f, 0.05f, 7, 4, 0.46f, 0.29f, 0.14f)
    // Head & wide-brimmed felt hat
    mb.addEllipsoid(0f, 1.72f, 0f, 0.15f, 0.16f, 0.15f, 8, 5, 0.86f, 0.63f, 0.46f)
    mb.addCylinder(0f, 1.86f, 0f, 0.29f, 0.27f, 0.03f, 12, 0.24f, 0.22f, 0.20f)
    mb.addCylinder(0f, 1.93f, 0f, 0.16f, 0.13f, 0.13f, 10, 0.26f, 0.24f, 0.22f)
    return mb.build()
  }

  /** Curled ginger tabby farm cat with pointed ears and raised expressive tail */
  fun createCatMesh(): MeshData {
    val mb = MeshBuilder()
    // Warm marmalade body + cream chest
    mb.addEllipsoid(0f, 0.26f, 0.04f, 0.17f, 0.16f, 0.26f, 8, 5, 0.90f, 0.50f, 0.18f, tiltX = 0.25f)
    mb.addEllipsoid(0f, 0.32f, -0.16f, 0.12f, 0.13f, 0.12f, 7, 4, 0.96f, 0.88f, 0.72f)
    // Head, pink nose & pointed ears
    mb.addEllipsoid(0f, 0.49f, -0.20f, 0.13f, 0.12f, 0.13f, 8, 5, 0.92f, 0.54f, 0.20f)
    mb.addEllipsoid(0f, 0.46f, -0.32f, 0.04f, 0.03f, 0.03f, 5, 4, 0.95f, 0.62f, 0.64f)
    mb.addCylinder(-0.08f, 0.62f, -0.19f, 0.048f, 0.006f, 0.12f, 5, 0.92f, 0.54f, 0.20f)
    mb.addCylinder(0.08f, 0.62f, -0.19f, 0.048f, 0.006f, 0.12f, 5, 0.92f, 0.54f, 0.20f)
    // Front paws + curved tail
    mb.addCylinder(-0.08f, 0.12f, -0.16f, 0.04f, 0.035f, 0.24f, 6, 0.96f, 0.90f, 0.78f)
    mb.addCylinder(0.08f, 0.12f, -0.16f, 0.04f, 0.035f, 0.24f, 6, 0.96f, 0.90f, 0.78f)
    mb.addCylinder(0.03f, 0.42f, 0.28f, 0.035f, 0.025f, 0.42f, 6, 0.88f, 0.48f, 0.16f, topSkewX = 0.12f)
    return mb.build()
  }

  /** Friendly Provence sheepdog with golden-tan coat, dark muzzle, floppy ears & wagging tail */
  fun createDogMesh(): MeshData {
    val mb = MeshBuilder()
    // Torso & chest
    mb.addEllipsoid(0f, 0.44f, 0.02f, 0.21f, 0.20f, 0.40f, 8, 5, 0.76f, 0.50f, 0.24f)
    mb.addEllipsoid(0f, 0.46f, -0.26f, 0.18f, 0.21f, 0.18f, 7, 5, 0.92f, 0.84f, 0.68f)
    // Head, snout, floppy ears & red collar
    mb.addCylinder(0f, 0.62f, -0.34f, 0.13f, 0.11f, 0.16f, 8, 0.82f, 0.22f, 0.20f)
    mb.addEllipsoid(0f, 0.76f, -0.38f, 0.16f, 0.15f, 0.17f, 8, 5, 0.78f, 0.52f, 0.25f)
    mb.addEllipsoid(0f, 0.71f, -0.54f, 0.08f, 0.07f, 0.11f, 6, 4, 0.24f, 0.18f, 0.15f)
    mb.addEllipsoid(-0.15f, 0.72f, -0.34f, 0.05f, 0.12f, 0.07f, 6, 4, 0.42f, 0.26f, 0.14f, tiltZ = 0.25f)
    mb.addEllipsoid(0.15f, 0.72f, -0.34f, 0.05f, 0.12f, 0.07f, 6, 4, 0.42f, 0.26f, 0.14f, tiltZ = -0.25f)
    // Four legs & upbeat curved tail
    for (lx in floatArrayOf(-0.12f, 0.12f)) {
      for (lz in floatArrayOf(-0.24f, 0.24f)) {
        mb.addCylinder(lx, 0.19f, lz, 0.055f, 0.045f, 0.38f, 6, 0.74f, 0.48f, 0.24f)
      }
    }
    mb.addCylinder(0f, 0.64f, 0.44f, 0.045f, 0.025f, 0.40f, 6, 0.80f, 0.54f, 0.26f, topSkewX = 0.06f)
    return mb.build()
  }

  /** Grazing spotted cream & chestnut dairy cow with horns, pink muzzle & warm brass bell */
  fun createCowMesh(): MeshData {
    val mb = MeshBuilder()
    // Barrel body + painted chestnut patches
    mb.addEllipsoid(0f, 0.96f, 0.05f, 0.52f, 0.48f, 0.96f, 9, 6, 0.95f, 0.92f, 0.84f)
    mb.addEllipsoid(-0.24f, 1.06f, -0.18f, 0.32f, 0.28f, 0.38f, 7, 4, 0.36f, 0.21f, 0.13f)
    mb.addEllipsoid(0.24f, 0.98f, 0.32f, 0.30f, 0.26f, 0.34f, 7, 4, 0.36f, 0.21f, 0.13f)
    mb.addEllipsoid(0f, 0.54f, 0.36f, 0.18f, 0.12f, 0.18f, 6, 4, 0.94f, 0.68f, 0.68f)
    // Neck, head, pink muzzle, ears, horns & brass cowbell
    mb.addEllipsoid(0f, 1.12f, -0.86f, 0.28f, 0.26f, 0.28f, 7, 5, 0.92f, 0.88f, 0.78f)
    mb.addEllipsoid(0f, 1.16f, -1.16f, 0.23f, 0.22f, 0.28f, 8, 5, 0.38f, 0.22f, 0.14f, tiltX = 0.32f)
    mb.addEllipsoid(0f, 1.02f, -1.36f, 0.17f, 0.13f, 0.13f, 7, 4, 0.95f, 0.68f, 0.68f)
    mb.addCylinder(-0.18f, 1.38f, -1.06f, 0.045f, 0.01f, 0.22f, 6, 0.90f, 0.84f, 0.68f, topSkewX = -0.08f)
    mb.addCylinder(0.18f, 1.38f, -1.06f, 0.045f, 0.01f, 0.22f, 6, 0.90f, 0.84f, 0.68f, topSkewX = 0.08f)
    mb.addCylinder(0f, 0.82f, -0.96f, 0.06f, 0.09f, 0.14f, 7, 0.86f, 0.68f, 0.20f)
    // Four sturdy legs + tail
    for (lx in floatArrayOf(-0.26f, 0.26f)) {
      for (lz in floatArrayOf(-0.56f, 0.56f)) {
        mb.addCylinder(lx, 0.34f, lz, 0.095f, 0.078f, 0.68f, 7, 0.92f, 0.88f, 0.80f)
      }
    }
    mb.addCylinder(0f, 0.82f, 1.00f, 0.04f, 0.025f, 0.62f, 6, 0.38f, 0.22f, 0.14f)
    return mb.build()
  }

  /** Plump Provençal farm hen with warm russet plumage, scarlet comb, yellow beak & upright tail fan */
  fun createChickenMesh(): MeshData {
    val mb = MeshBuilder()
    // Plump egg-shaped hen torso + wing lobes
    mb.addEllipsoid(0f, 0.30f, 0.02f, 0.17f, 0.16f, 0.22f, 8, 5, 0.92f, 0.72f, 0.40f)
    mb.addEllipsoid(-0.14f, 0.31f, 0.04f, 0.06f, 0.10f, 0.15f, 6, 4, 0.80f, 0.52f, 0.24f)
    mb.addEllipsoid(0.14f, 0.31f, 0.04f, 0.06f, 0.10f, 0.15f, 6, 4, 0.80f, 0.52f, 0.24f)
    // Head, comb, wattle & golden beak
    mb.addEllipsoid(0f, 0.49f, -0.15f, 0.09f, 0.09f, 0.09f, 7, 5, 0.95f, 0.84f, 0.60f)
    mb.addEllipsoid(0f, 0.59f, -0.14f, 0.03f, 0.055f, 0.07f, 6, 4, 0.88f, 0.18f, 0.18f)
    mb.addCylinder(0f, 0.48f, -0.27f, 0.032f, 0.005f, 0.08f, 5, 0.98f, 0.74f, 0.16f)
    // Tail fan & two thin legs
    mb.addEllipsoid(0f, 0.44f, 0.23f, 0.07f, 0.14f, 0.09f, 6, 4, 0.68f, 0.34f, 0.16f, tiltX = -0.35f)
    mb.addCylinder(-0.07f, 0.09f, 0f, 0.022f, 0.018f, 0.18f, 5, 0.94f, 0.68f, 0.18f)
    mb.addCylinder(0.07f, 0.09f, 0f, 0.022f, 0.018f, 0.18f, 5, 0.94f, 0.68f, 0.18f)
    return mb.build()
  }

  /** Fluffy cream-wool village sheep sculpted from soft impasto wool ellipsoids */
  fun createSheepMesh(): MeshData {
    val mb = MeshBuilder()
    // Layered cloud-like wool fleece body
    mb.addEllipsoid(0f, 0.62f, 0.04f, 0.34f, 0.30f, 0.46f, 8, 5, 0.96f, 0.94f, 0.88f)
    mb.addEllipsoid(-0.18f, 0.66f, -0.10f, 0.22f, 0.22f, 0.25f, 6, 4, 0.92f, 0.89f, 0.82f)
    mb.addEllipsoid(0.18f, 0.66f, 0.14f, 0.22f, 0.22f, 0.25f, 6, 4, 0.98f, 0.96f, 0.90f)
    mb.addEllipsoid(0f, 0.80f, 0.06f, 0.26f, 0.18f, 0.30f, 6, 4, 0.98f, 0.96f, 0.91f)
    // Dark charcoal head, wool crown & droopy ears
    mb.addEllipsoid(0f, 0.72f, -0.48f, 0.15f, 0.14f, 0.18f, 8, 5, 0.22f, 0.20f, 0.21f, tiltX = 0.22f)
    mb.addEllipsoid(0f, 0.84f, -0.42f, 0.13f, 0.09f, 0.12f, 6, 4, 0.96f, 0.94f, 0.88f)
    mb.addEllipsoid(-0.16f, 0.72f, -0.42f, 0.08f, 0.04f, 0.05f, 5, 4, 0.22f, 0.20f, 0.21f, tiltZ = 0.4f)
    mb.addEllipsoid(0.16f, 0.72f, -0.42f, 0.08f, 0.04f, 0.05f, 5, 4, 0.22f, 0.20f, 0.21f, tiltZ = -0.4f)
    for (lx in floatArrayOf(-0.16f, 0.16f)) {
      for (lz in floatArrayOf(-0.24f, 0.24f)) {
        mb.addCylinder(lx, 0.22f, lz, 0.055f, 0.045f, 0.44f, 6, 0.22f, 0.20f, 0.21f)
      }
    }
    return mb.build()
  }

  /** Lean alpine/Provençal goat with tan-and-cream coat, goatee beard & curved swept horns */
  fun createGoatMesh(): MeshData {
    val mb = MeshBuilder()
    mb.addEllipsoid(0f, 0.58f, 0.02f, 0.22f, 0.22f, 0.44f, 8, 5, 0.84f, 0.76f, 0.64f)
    mb.addEllipsoid(0f, 0.62f, -0.18f, 0.20f, 0.21f, 0.20f, 7, 4, 0.56f, 0.42f, 0.30f)
    // Neck, narrow goat head, chin beard & backward swept horns
    mb.addCylinder(0f, 0.78f, -0.40f, 0.11f, 0.09f, 0.26f, 7, 0.56f, 0.42f, 0.30f)
    mb.addEllipsoid(0f, 0.90f, -0.52f, 0.11f, 0.11f, 0.18f, 7, 5, 0.88f, 0.82f, 0.72f, tiltX = 0.35f)
    mb.addCylinder(0f, 0.77f, -0.60f, 0.045f, 0.01f, 0.14f, 5, 0.46f, 0.38f, 0.30f)
    mb.addCylinder(-0.07f, 1.08f, -0.44f, 0.032f, 0.01f, 0.26f, 6, 0.34f, 0.28f, 0.22f, topSkewX = -0.06f)
    mb.addCylinder(0.07f, 1.08f, -0.44f, 0.032f, 0.01f, 0.26f, 6, 0.34f, 0.28f, 0.22f, topSkewX = 0.06f)
    // Upright short tail & slender legs
    mb.addCylinder(0f, 0.74f, 0.46f, 0.035f, 0.015f, 0.18f, 5, 0.56f, 0.42f, 0.30f)
    for (lx in floatArrayOf(-0.13f, 0.13f)) {
      for (lz in floatArrayOf(-0.26f, 0.26f)) {
        mb.addCylinder(lx, 0.23f, lz, 0.048f, 0.038f, 0.46f, 6, 0.46f, 0.36f, 0.26f)
      }
    }
    return mb.build()
  }

  /**
   * 19th-century painted vintage steam locomotive + coal tender + wooden coaches on rails (+Z tail, -Z nose)
   */
  fun createPaintedTrain(): MeshData {
    val mb = MeshBuilder()
    // Dark iron cowcatcher, chassis & wheels
    mb.addBox(0f, 0.52f, -3.95f, 1.72f, 0.56f, 0.65f, 0.64f, 0.18f, 0.14f, topScaleX = 0.62f)
    mb.addBox(0f, 0.78f, -1.6f, 1.92f, 0.42f, 4.9f, 0.16f, 0.17f, 0.20f)
    for (wz in floatArrayOf(-3.2f, -2.1f, -0.9f, 0.2f)) {
      mb.addCylinderX(0f, 0.52f, wz, 0.50f, 1.98f, 12, 0.18f, 0.18f, 0.22f)
      mb.addCylinderX(0f, 0.52f, wz, 0.24f, 2.04f, 10, 0.82f, 0.64f, 0.20f)
    }
    // Cylindrical black iron boiler (along Z: tilted via multiple bands or stacked smooth boxes/cylinders)
    for (k in 0..8) {
      val bz = -3.4f + k * 0.44f
      mb.addCylinder(0f, 1.62f, bz, 0.78f, 0.78f, 0.48f, 14, 0.15f, 0.16f, 0.20f)
    }
    // Brass headlamp & tall flared smokestack
    mb.addCylinder(0f, 2.28f, -3.28f, 0.24f, 0.24f, 0.30f, 10, 0.98f, 0.84f, 0.26f)
    mb.addCylinder(0f, 2.86f, -3.05f, 0.20f, 0.32f, 1.10f, 12, 0.13f, 0.14f, 0.18f)
    mb.addCylinder(0f, 3.40f, -3.05f, 0.34f, 0.34f, 0.12f, 12, 0.86f, 0.68f, 0.20f)
    // Engineer cab with warm amber lantern glow
    mb.addBox(0f, 2.02f, 0.45f, 2.02f, 1.92f, 1.65f, 0.18f, 0.24f, 0.32f)
    mb.addBox(0f, 3.08f, 0.45f, 2.24f, 0.26f, 1.88f, 0.42f, 0.22f, 0.14f, topScaleX = 0.84f)
    mb.addBox(0f, 2.26f, 0.45f, 2.06f, 0.56f, 0.95f, 0.98f, 0.82f, 0.28f)

    // Coal tender (z = 2.6..5.2)
    mb.addBox(0f, 1.28f, 3.85f, 1.86f, 1.18f, 2.7f, 0.22f, 0.24f, 0.28f)
    mb.addBox(0f, 1.98f, 3.85f, 1.48f, 0.34f, 2.1f, 0.10f, 0.10f, 0.12f, topScaleX = 0.72f)
    for (wz in floatArrayOf(3.0f, 4.7f)) {
      mb.addCylinderX(0f, 0.46f, wz, 0.42f, 1.96f, 10, 0.16f, 0.17f, 0.20f)
    }

    // Two painted wooden vintage passenger coaches trailing behind
    for ((idx, cz) in floatArrayOf(8.2f, 13.4f).withIndex()) {
      val cr = if (idx == 0) 0.24f else 0.72f
      val cg = if (idx == 0) 0.44f else 0.52f
      val cb = if (idx == 0) 0.32f else 0.22f
      mb.addBox(0f, 1.64f, cz, 1.96f, 1.78f, 4.4f, cr, cg, cb)
      mb.addBox(0f, 2.66f, cz, 2.14f, 0.34f, 4.65f, 0.32f, 0.26f, 0.20f, topScaleX = 0.82f)
      for (wz in floatArrayOf(cz - 1.4f, cz + 1.4f)) {
        mb.addCylinderX(0f, 0.44f, wz, 0.40f, 1.96f, 10, 0.16f, 0.17f, 0.20f)
      }
      for (pz in floatArrayOf(cz - 1.3f, cz, cz + 1.3f)) {
        mb.addBox(0f, 1.84f, pz, 2.02f, 0.56f, 0.78f, 0.98f, 0.84f, 0.34f)
      }
    }
    return mb.build()
  }

  /**
   * Swirling Van Gogh cobalt-blue & periwinkle painted smoke curls rising above the steam stack
   */
  fun createTrainSmoke(): MeshData {
    val mb = MeshBuilder()
    val puffs =
      arrayOf(
        floatArrayOf(0.0f, 3.8f, -2.9f, 0.58f, 0.22f, 0.46f, 0.84f),
        floatArrayOf(0.18f, 4.5f, -2.1f, 0.82f, 0.28f, 0.54f, 0.90f),
        floatArrayOf(-0.22f, 5.4f, -1.0f, 1.10f, 0.20f, 0.48f, 0.88f),
        floatArrayOf(0.28f, 6.2f, 0.4f, 1.38f, 0.34f, 0.60f, 0.95f),
        floatArrayOf(-0.18f, 6.8f, 2.1f, 1.56f, 0.42f, 0.66f, 0.96f),
        floatArrayOf(0.32f, 7.2f, 4.0f, 1.44f, 0.50f, 0.70f, 0.96f),
      )
    for (p in puffs) {
      mb.addCylinder(p[0], p[1], p[2], p[3], p[3] * 0.75f, p[3] * 1.15f, 10, p[4], p[5], p[6], topSkewX = p[0] * 0.45f)
    }
    return mb.build()
  }

  /**
   * Sculpted companion Black Cat ("Gece") built with sleek feline S-curve spline body, muscular haunches,
   * slender articulated legs & velvet paws, triangular ears with rose pinna, luminous emerald-gold slit eyes
   * with white catchlights, delicate whiskers, crimson silk collar & brass bell (paws flush at y = 0).
   */
  fun createBlackCatBodyMesh(): MeshData {
    val mb = MeshBuilder()
    val coatR = 0.075f
    val coatG = 0.082f
    val coatB = 0.118f
    val sheenR = 0.155f
    val sheenG = 0.175f
    val sheenB = 0.250f

    // Continuous anatomical feline spine: haunches -> tapered waist -> deep ribcage -> proud chest -> arched neck
    mb.addSculptedTube(
      stations =
        listOf(
          MeshBuilder.TubeStation(0f, 0.225f, 0.245f, 0.068f, 0.072f, coatR, coatG, coatB),
          MeshBuilder.TubeStation(0f, 0.245f, 0.150f, 0.106f, 0.116f, coatR, coatG, coatB),
          MeshBuilder.TubeStation(0f, 0.238f, 0.035f, 0.094f, 0.102f, coatR, coatG, coatB),
          MeshBuilder.TubeStation(0f, 0.255f, -0.075f, 0.108f, 0.118f, sheenR * 0.72f, sheenG * 0.72f, sheenB * 0.74f),
          MeshBuilder.TubeStation(0f, 0.285f, -0.170f, 0.096f, 0.110f, sheenR, sheenG, sheenB),
          MeshBuilder.TubeStation(0f, 0.365f, -0.200f, 0.068f, 0.074f, coatR, coatG, coatB),
          MeshBuilder.TubeStation(0f, 0.425f, -0.215f, 0.058f, 0.064f, coatR, coatG, coatB),
        ),
      ringSegs = 22,
    )

    // Crimson silk collar + shining brass bell at throat
    mb.addSculptedTube(
      stations =
        listOf(
          MeshBuilder.TubeStation(0f, 0.342f, -0.194f, 0.076f, 0.080f, 0.86f, 0.15f, 0.18f),
          MeshBuilder.TubeStation(0f, 0.378f, -0.202f, 0.074f, 0.078f, 0.90f, 0.18f, 0.20f),
        ),
      ringSegs = 18,
    )
    mb.addEllipsoid(0f, 0.328f, -0.278f, 0.028f, 0.028f, 0.028f, 10, 8, 0.98f, 0.82f, 0.24f)

    // Refined anatomical feline cranium, zygomatic cheeks, triangular snout muzzle & rose-pink nose leather
    mb.addEllipsoid(0f, 0.452f, -0.228f, 0.106f, 0.096f, 0.108f, 16, 12, coatR, coatG, coatB)
    mb.addEllipsoid(0f, 0.432f, -0.300f, 0.062f, 0.048f, 0.054f, 12, 8, sheenR * 0.85f, sheenG * 0.85f, sheenB * 0.88f)
    mb.addEllipsoid(-0.028f, 0.416f, -0.332f, 0.028f, 0.023f, 0.026f, 8, 6, sheenR, sheenG, sheenB)
    mb.addEllipsoid(0.028f, 0.416f, -0.332f, 0.028f, 0.023f, 0.026f, 8, 6, sheenR, sheenG, sheenB)
    mb.addEllipsoid(0f, 0.428f, -0.352f, 0.017f, 0.013f, 0.014f, 8, 6, 0.96f, 0.56f, 0.62f)

    // Luminous emerald-gold eyes + sharp vertical slit pupils + crisp corneal catchlight dots
    for (sx in floatArrayOf(-1f, 1f)) {
      mb.addEllipsoid(sx * 0.043f, 0.464f, -0.314f, 0.023f, 0.020f, 0.013f, 10, 8, 0.46f, 0.96f, 0.34f)
      mb.addEllipsoid(sx * 0.043f, 0.464f, -0.324f, 0.007f, 0.015f, 0.007f, 8, 6, 0.02f, 0.02f, 0.04f)
      mb.addEllipsoid(sx * 0.049f, 0.471f, -0.326f, 0.004f, 0.004f, 0.004f, 6, 4, 0.98f, 0.99f, 1.0f)
    }

    // Crisp silver-white cat whiskers fanning out from each muzzle pad
    for (sx in floatArrayOf(-1f, 1f)) {
      for ((idx, wy) in floatArrayOf(0.426f, 0.416f, 0.406f).withIndex()) {
        val dz = (idx - 1) * 0.014f
        mb.addSculptedTube(
          stations =
            listOf(
              MeshBuilder.TubeStation(sx * 0.042f, wy, -0.326f, 0.003f, 0.003f, 0.90f, 0.92f, 0.96f),
              MeshBuilder.TubeStation(sx * 0.142f, wy - 0.012f + idx * 0.005f, -0.305f + dz, 0.0018f, 0.0018f, 0.85f, 0.88f, 0.94f),
            ),
          ringSegs = 6,
        )
      }
    }

    // Alert triangular cat ears + warm inner rose shell
    for (sx in floatArrayOf(-1f, 1f)) {
      mb.addSculptedTube(
        stations =
          listOf(
            MeshBuilder.TubeStation(sx * 0.068f, 0.515f, -0.215f, 0.040f, 0.030f, coatR, coatG, coatB),
            MeshBuilder.TubeStation(sx * 0.078f, 0.585f, -0.218f, 0.022f, 0.016f, coatR, coatG, coatB),
            MeshBuilder.TubeStation(sx * 0.084f, 0.625f, -0.220f, 0.006f, 0.005f, sheenR, sheenG, sheenB),
          ),
        ringSegs = 10,
      )
      mb.addCylinder(sx * 0.074f, 0.562f, -0.232f, 0.022f, 0.004f, 0.082f, 6, 0.72f, 0.42f, 0.46f)
    }

    // Four sleek multi-segment articulated feline legs (shoulder/thigh -> hock -> slender ankle -> velvet paw at y = 0)
    for (sx in floatArrayOf(-1f, 1f)) {
      // Foreleg
      mb.addSculptedTube(
        stations =
          listOf(
            MeshBuilder.TubeStation(sx * 0.074f, 0.240f, -0.135f, 0.040f, 0.044f, coatR, coatG, coatB),
            MeshBuilder.TubeStation(sx * 0.072f, 0.145f, -0.148f, 0.030f, 0.032f, coatR, coatG, coatB),
            MeshBuilder.TubeStation(sx * 0.070f, 0.040f, -0.156f, 0.024f, 0.026f, coatR, coatG, coatB),
            MeshBuilder.TubeStation(sx * 0.070f, 0.016f, -0.175f, 0.028f, 0.020f, sheenR, sheenG, sheenB),
            MeshBuilder.TubeStation(sx * 0.070f, 0.014f, -0.194f, 0.024f, 0.014f, sheenR, sheenG, sheenB),
          ),
        ringSegs = 12,
      )
      // Hindleg with authentic feline angled thigh & hock joint
      mb.addSculptedTube(
        stations =
          listOf(
            MeshBuilder.TubeStation(sx * 0.078f, 0.240f, 0.145f, 0.048f, 0.056f, coatR, coatG, coatB),
            MeshBuilder.TubeStation(sx * 0.076f, 0.140f, 0.185f, 0.032f, 0.038f, coatR, coatG, coatB),
            MeshBuilder.TubeStation(sx * 0.074f, 0.045f, 0.155f, 0.024f, 0.026f, coatR, coatG, coatB),
            MeshBuilder.TubeStation(sx * 0.074f, 0.016f, 0.132f, 0.028f, 0.020f, sheenR, sheenG, sheenB),
            MeshBuilder.TubeStation(sx * 0.074f, 0.014f, 0.114f, 0.024f, 0.014f, sheenR, sheenG, sheenB),
          ),
        ringSegs = 12,
      )
    }
    return mb.build()
  }

  /** Expressive whip-smooth S-curved companion cat tail pivoting cleanly at rump origin (0, 0, 0). */
  fun createBlackCatTailMesh(): MeshData {
    val mb = MeshBuilder()
    val coatR = 0.08f
    val coatG = 0.088f
    val coatB = 0.125f
    val tipR = 0.16f
    val tipG = 0.18f
    val tipB = 0.25f
    mb.addSculptedTube(
      stations =
        listOf(
          MeshBuilder.TubeStation(0f, 0.00f, 0.00f, 0.030f, 0.030f, coatR, coatG, coatB),
          MeshBuilder.TubeStation(0f, 0.06f, 0.06f, 0.027f, 0.027f, coatR, coatG, coatB),
          MeshBuilder.TubeStation(0f, 0.15f, 0.11f, 0.024f, 0.024f, coatR, coatG, coatB),
          MeshBuilder.TubeStation(0f, 0.25f, 0.13f, 0.022f, 0.022f, coatR, coatG, coatB),
          MeshBuilder.TubeStation(0f, 0.34f, 0.12f, 0.020f, 0.020f, tipR, tipG, tipB),
          MeshBuilder.TubeStation(0f, 0.41f, 0.08f, 0.018f, 0.018f, tipR, tipG, tipB),
          MeshBuilder.TubeStation(0f, 0.44f, 0.04f, 0.012f, 0.012f, tipR, tipG, tipB),
        ),
      ringSegs = 12,
    )
    return mb.build()
  }
}
