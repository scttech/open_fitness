package com.scttech.android.kotlin.openfitness.ui.theme

import androidx.annotation.DrawableRes
import com.scttech.android.kotlin.openfitness.R

data class AvatarPreset(val key: String, @DrawableRes val drawableRes: Int)

/** The bundled set of preset avatar images a profile can pick instead of a custom photo. */
object AvatarPresets {
    private val drawables = listOf(
        R.drawable.img_avatar_01,
        R.drawable.img_avatar_02,
        R.drawable.img_avatar_03,
        R.drawable.img_avatar_04,
        R.drawable.img_avatar_05,
        R.drawable.img_avatar_06,
        R.drawable.img_avatar_07,
        R.drawable.img_avatar_08,
        R.drawable.img_avatar_09,
        R.drawable.img_avatar_10,
        R.drawable.img_avatar_11,
        R.drawable.img_avatar_12,
        R.drawable.img_avatar_13,
        R.drawable.img_avatar_14,
        R.drawable.img_avatar_15,
        R.drawable.img_avatar_16,
        R.drawable.img_avatar_17,
        R.drawable.img_avatar_18,
        R.drawable.img_avatar_19,
        R.drawable.img_avatar_20,
        R.drawable.img_avatar_21,
        R.drawable.img_avatar_22,
        R.drawable.img_avatar_23,
        R.drawable.img_avatar_24,
        R.drawable.img_avatar_25,
        R.drawable.img_avatar_26,
        R.drawable.img_avatar_27,
        R.drawable.img_avatar_28,
        R.drawable.img_avatar_29,
        R.drawable.img_avatar_30,
        R.drawable.img_avatar_31,
        R.drawable.img_avatar_32,
        R.drawable.img_avatar_33,
        R.drawable.img_avatar_34,
        R.drawable.img_avatar_35,
        R.drawable.img_avatar_36,
        R.drawable.img_avatar_37,
        R.drawable.img_avatar_38,
        R.drawable.img_avatar_39,
        R.drawable.img_avatar_40,
        R.drawable.img_avatar_41,
    )

    val all: List<AvatarPreset> = drawables.mapIndexed { index, drawable ->
        AvatarPreset(key = "preset_%02d".format(index + 1), drawableRes = drawable)
    }

    fun resourceFor(key: String): Int? = all.firstOrNull { it.key == key }?.drawableRes
}
