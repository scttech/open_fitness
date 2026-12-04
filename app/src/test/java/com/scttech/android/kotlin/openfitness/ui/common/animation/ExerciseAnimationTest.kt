package com.scttech.android.kotlin.openfitness.ui.common.animation

import com.scttech.android.kotlin.openfitness.domain.model.ModelGender
import com.scttech.android.kotlin.openfitness.domain.template.StarterExercises
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class ExerciseAnimationTest {

    /** The JSON chunk of a bundled GLB: 12-byte header, then a chunk of [length, type, data]. */
    private fun glbJson(asset: String = EXERCISE_ANIMATION_ASSET): JsonObject {
        val bytes = File("src/main/assets/$asset").readBytes()
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val length = buffer.getInt(12)
        return Json.parseToJsonElement(String(bytes, 20, length, Charsets.UTF_8)).jsonObject
    }

    private fun JsonObject.names(key: String): List<String> =
        getValue(key).jsonArray.map { it.jsonObject.getValue("name").jsonPrimitive.content }

    private fun clipNames(asset: String): Set<String> = glbJson(asset).names("animations").toSet()

    private val assets = ModelGender.entries.map { it.animationAsset }

    @Test
    fun everyMappedClipExistsInEveryBundledFile() {
        assets.forEach { asset ->
            val clips = clipNames(asset)
            val missing = StarterExercises.ANIMATIONS.filterValues { it !in clips }
            assertTrue("Exercises mapped to clips $asset does not contain: $missing", missing.isEmpty())
        }
    }

    @Test
    fun bothBodiesShareTheSameClipsAndSkeleton() {
        val (male, female) = ModelGender.MALE.animationAsset to ModelGender.FEMALE.animationAsset
        assertEquals(clipNames(male), clipNames(female))
        fun jointNames(asset: String): List<String> {
            val json = glbJson(asset)
            val nodes = json.getValue("nodes").jsonArray
            val joints = json.getValue("skins").jsonArray[0].jsonObject.getValue("joints").jsonArray
            return joints.map { nodes[it.jsonPrimitive.content.toInt()].jsonObject.getValue("name").jsonPrimitive.content }
        }
        assertEquals(jointNames(male), jointNames(female))
    }

    @Test
    fun everyMappedExerciseIsInTheStarterLibrary() {
        val names = StarterExercises.all().map { it.name }.toSet()
        val unknown = StarterExercises.ANIMATIONS.keys - names
        assertTrue("Animations mapped to exercises that do not exist: $unknown", unknown.isEmpty())
    }

    @Test
    fun starterExercisesCarryTheirClip() {
        val byName = StarterExercises.all().filter { it.name == "Goblet Squat" }
        assertEquals(2, byName.size)
        assertTrue(byName.all { it.animationName == "GobletSquat" })
        assertEquals("Pushup", StarterExercises.all().first { it.name == "Push-Up" }.animationName)
    }

    @Test
    fun propsFollowTheEquipmentInTheClipName() {
        assertEquals(setOf(AnimationProp.KETTLEBELL), propsFor("Kbswing"))
        assertEquals(setOf(AnimationProp.KETTLEBELL), propsFor("GobletSquat"))
        assertEquals(setOf(AnimationProp.KETTLEBELL), propsFor("KettlebellHalo"))
        assertEquals(setOf(AnimationProp.MACE), propsFor("Mace10to2"))
        assertEquals(setOf(AnimationProp.PULLUP_BAR), propsFor("Chinup"))
        assertEquals(setOf(AnimationProp.PULLUP_BAR), propsFor("HangingLegRaise"))
        assertEquals(emptySet<AnimationProp>(), propsFor("Pushup"))
    }

    @Test
    fun everyGlbHasAMeshForEveryProp() {
        assets.forEach { asset ->
            val meshes = glbJson(asset).names("meshes")
            AnimationProp.entries.flatMap { it.meshNames }.forEach { assertTrue("$it missing from $asset", it in meshes) }
        }
    }

    @Test
    fun newerClipsShowTheirProps() {
        assertEquals(setOf(AnimationProp.DUMBBELLS, AnimationProp.INCLINE_BENCH), propsFor("InclineDumbbellPress"))
        assertEquals(setOf(AnimationProp.BARBELL, AnimationProp.INCLINE_BENCH), propsFor("InclineBarbellBenchPress"))
        assertEquals(setOf(AnimationProp.BENCH), propsFor("InclinePushUp"))
        assertEquals(setOf(AnimationProp.BENCH), propsFor("StepUp"))
        assertEquals(setOf(AnimationProp.DUMBBELLS, AnimationProp.BENCH), propsFor("SingleArmDumbbellRow"))
        assertEquals(setOf(AnimationProp.DUMBBELLS, AnimationProp.BENCH), propsFor("ConcentrationCurl"))
        assertEquals(setOf(AnimationProp.DUMBBELLS), propsFor("FarmersCarry"))
        assertEquals(setOf(AnimationProp.BARBELL), propsFor("Thruster"))
        listOf("LatPulldown", "RowErg", "SeatedCableRow", "TBarRow", "PecDeckFly", "TricepPushdown", "WallPushUp")
            .forEach { assertEquals(it, emptySet<AnimationProp>(), propsFor(it)) }
    }

    @Test
    fun grapplingClipsShowTheDummy() {
        listOf("DummyGuardPass", "DummyArmbarDrill", "DummyFiremansCarry", "DummyBearHugSquat")
            .forEach { assertEquals(it, setOf(AnimationProp.GRAPPLING_DUMMY), propsFor(it)) }
        assertEquals(emptySet<AnimationProp>(), propsFor("LegPummeling"))
    }

    @Test
    fun everyGrapplingDummyExerciseHasAClip() {
        val unmapped = StarterExercises.all().filter { it.name.startsWith("Dummy ") && it.animationName == null }.map { it.name }
        assertTrue("Dummy exercises without a clip: $unmapped", unmapped.isEmpty())
    }

    @Test
    fun barbellDumbbellAndBenchClipsShowTheirProps() {
        assertEquals(setOf(AnimationProp.BARBELL), propsFor("Deadlift"))
        assertEquals(setOf(AnimationProp.BARBELL), propsFor("BarbellCurl"))
        assertEquals(setOf(AnimationProp.BARBELL, AnimationProp.BENCH), propsFor("SkullCrusher"))
        assertEquals(setOf(AnimationProp.BARBELL, AnimationProp.BENCH), propsFor("BarbellBenchPress"))
        assertEquals(setOf(AnimationProp.BARBELL, AnimationProp.BENCH), propsFor("CloseGripBenchPress"))
        assertEquals(setOf(AnimationProp.DUMBBELLS, AnimationProp.BENCH), propsFor("DumbbellBenchPress"))
        assertEquals(setOf(AnimationProp.DUMBBELLS, AnimationProp.BENCH), propsFor("DumbbellFly"))
        assertEquals(setOf(AnimationProp.DUMBBELLS), propsFor("LateralRaise"))
        assertEquals(setOf(AnimationProp.MACE), propsFor("MaceGoodMorning"))
        assertEquals(setOf(AnimationProp.BARBELL), propsFor("GoodMorning"))
    }

    @Test
    fun everyGlbSplitsSkinFromClothes() {
        assets.forEach { asset ->
            val materials = glbJson(asset).names("materials")
            assertTrue("Skin missing from $asset", "Skin" in materials)
            assertTrue("ClothesHairEyes missing from $asset", "ClothesHairEyes" in materials)
        }
    }

    @Test
    fun loopSkipsTheLeadInAndNeverReachesTheSeamFrame() {
        val duration = 2f
        assertEquals(CLIP_LEAD_IN_SECONDS, loopTime(0f, duration), 1e-6f)
        val period = duration - CLIP_LEAD_IN_SECONDS
        assertEquals(CLIP_LEAD_IN_SECONDS, loopTime(period, duration), 1e-4f)
        assertTrue(loopTime(period - 0.001f, duration) < duration)
        assertEquals(CLIP_LEAD_IN_SECONDS + 0.5f, loopTime(3 * period + 0.5f, duration), 1e-3f)
    }

    @Test
    fun aDegenerateClipDoesNotDivideByZero() {
        assertEquals(0f, loopTime(5f, CLIP_LEAD_IN_SECONDS), 0f)
    }
}
