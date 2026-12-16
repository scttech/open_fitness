package com.scttech.android.kotlin.openfitness.ui.common.animation

/** The equipment in the animation file; [meshNames] are the GLB's mesh names, one entry per piece (a dumbbell pair is two). */
enum class AnimationProp(val meshNames: List<String>) {
    KETTLEBELL(listOf("Kettlebell")),
    MACE(listOf("Mace")),
    PULLUP_BAR(listOf("PullupBar")),
    BARBELL(listOf("Barbell")),
    DUMBBELLS(listOf("Dumbbell.L", "Dumbbell.R")),
    BENCH(listOf("Bench")),
    INCLINE_BENCH(listOf("InclineBench")),

    /** The grappling dummy is jointed: a mesh per limb, each on its own bone, so it bends with the drill. */
    GRAPPLING_DUMMY(
        listOf(
            "Dummy", "Dm_Torso", "Dm_Head", "Dm_ArmL", "Dm_ForearmL", "Dm_ArmR", "Dm_ForearmR",
            "Dm_ThighL", "Dm_ShinL", "Dm_ThighR", "Dm_ShinR",
        ),
    ),
}

private val DUMBBELL_CLIPS = setOf(
    "arnoldpress", "hammercurl", "frontraise", "lateralraise", "reardeltfly", "concentrationcurl",
    "overheadtricepextension", "devilspress", "manmaker", "farmerscarry", "walkinglunge",
)
private val BARBELL_CLIPS = setOf(
    "backsquat", "frontsquat", "deadlift", "sumodeadlift", "romaniandeadlift", "bentoverrow", "pendlayrow",
    "goodmorning", "overheadpress", "uprightrow", "skullcrusher", "thruster", "cleanandpress",
)
private val BENCH_CLIPS = setOf(
    "dumbbellfly", "skullcrusher", "concentrationcurl", "singlearmdumbbellrow", "stepup", "bulgariansplitsquat",
    "sittostand", "inclinepushup", "declinepushup",
)

private fun String.containsAny(vararg parts: String) = parts.any { it in this }

private fun isInclineBench(name: String) = name.startsWith("inclinedumbbell") || name.startsWith("inclinebarbell")

/** When each prop shows, by the clip's lower-case name. */
private val PROP_RULES: Map<AnimationProp, (String) -> Boolean> = mapOf(
    AnimationProp.KETTLEBELL to { name -> name.containsAny("kettlebell", "kbswing", "goblet") },
    AnimationProp.MACE to { name -> "mace" in name },
    AnimationProp.GRAPPLING_DUMMY to { name -> name.startsWith("dummy") },
    AnimationProp.PULLUP_BAR to { name -> name.containsAny("pullup", "chinup", "hangingleg") },
    AnimationProp.BARBELL to { name -> name.containsAny("barbell", "closegrip") || name in BARBELL_CLIPS },
    AnimationProp.DUMBBELLS to { name -> "dumbbell" in name || name in DUMBBELL_CLIPS },
    AnimationProp.INCLINE_BENCH to ::isInclineBench,
    AnimationProp.BENCH to { name -> ("benchpress" in name && !isInclineBench(name)) || name in BENCH_CLIPS },
)

/**
 * The GLB holds every prop at once and animates each from its own bone, so a clip shows only the
 * props it uses by hiding the rest. Clip names carry the equipment, which keeps this mostly free of a
 * second table to maintain: add a clip named `MaceFoo` and the mace appears (`DummyFoo` brings the grappling dummy). Barbell and dumbbell clips
 * that do not say so in their name are listed above. Machine clips (`LatPulldown`, `RowErg`, …) use no props:
 * the machine is not modelled.
 */
fun propsFor(animationName: String): Set<AnimationProp> {
    val name = animationName.lowercase()
    return PROP_RULES.filterValues { shows -> shows(name) }.keys
}

/**
 * Seconds to skip at the start of every clip. The exporter writes frame/fps, so frame 1 sits at 1/30 s
 * and nothing happens before it - looping from 0 would stall for a frame at each seam.
 */
internal const val CLIP_LEAD_IN_SECONDS = 1f / 30f

/**
 * Maps a running clock onto a clip so it loops without repeating the seam frame. Each clip's last
 * frame is the same pose as its first (the source checks the loop is seamless), so the loop covers
 * [CLIP_LEAD_IN_SECONDS] up to, but not including, the final frame.
 */
internal fun loopTime(elapsedSeconds: Float, clipDurationSeconds: Float): Float {
    val period = clipDurationSeconds - CLIP_LEAD_IN_SECONDS
    if (period <= 0f) return 0f
    return CLIP_LEAD_IN_SECONDS + (elapsedSeconds % period)
}
