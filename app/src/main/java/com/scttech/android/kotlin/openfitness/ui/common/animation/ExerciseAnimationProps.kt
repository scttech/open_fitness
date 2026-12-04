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

/**
 * The GLB holds every prop at once and animates each from its own bone, so a clip shows only the
 * props it uses by hiding the rest. Clip names carry the equipment, which keeps this mostly free of a
 * second table to maintain: add a clip named `MaceFoo` and the mace appears (`DummyFoo` brings the grappling dummy). Barbell and dumbbell clips
 * that do not say so in their name are listed above. Machine clips (`LatPulldown`, `RowErg`, …) use no props:
 * the machine is not modelled.
 */
fun propsFor(animationName: String): Set<AnimationProp> = buildSet {
    val name = animationName.lowercase()
    if ("kettlebell" in name || "kbswing" in name || "goblet" in name) add(AnimationProp.KETTLEBELL)
    if ("mace" in name) add(AnimationProp.MACE)
    if (name.startsWith("dummy")) add(AnimationProp.GRAPPLING_DUMMY)
    if ("pullup" in name || "chinup" in name || "hangingleg" in name) add(AnimationProp.PULLUP_BAR)
    if ("barbell" in name || "closegrip" in name || name in BARBELL_CLIPS) add(AnimationProp.BARBELL)
    if ("dumbbell" in name || name in DUMBBELL_CLIPS) add(AnimationProp.DUMBBELLS)
    val incline = name.startsWith("inclinedumbbell") || name.startsWith("inclinebarbell")
    if (incline) add(AnimationProp.INCLINE_BENCH)
    if (("benchpress" in name && !incline) || name in BENCH_CLIPS) add(AnimationProp.BENCH)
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
