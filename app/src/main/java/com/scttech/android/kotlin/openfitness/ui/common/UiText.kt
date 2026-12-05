package com.scttech.android.kotlin.openfitness.ui.common

import android.content.Context
import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalResources

/**
 * Text that a ViewModel or other non-UI code wants shown, described rather than resolved, so it follows the
 * current language. Arguments may themselves be [UiText]; they are resolved before formatting.
 */
sealed interface UiText {
    /** Text that needs no translation, such as a name the user typed. */
    data class Raw(val value: String) : UiText

    /** A string resource formatted with [args]. */
    class Resource(@param:StringRes val id: Int, vararg args: Any) : UiText {
        val args: List<Any> = args.toList()

        override fun equals(other: Any?) = other is Resource && id == other.id && args == other.args
        override fun hashCode() = 31 * id + args.hashCode()
        override fun toString() = "Resource($id, $args)"
    }

    /** A plurals resource chosen by [count] and formatted with [args], which default to the count itself. */
    class Plural(@param:PluralsRes val id: Int, val count: Int, vararg args: Any) : UiText {
        val args: List<Any> = if (args.isEmpty()) listOf(count) else args.toList()

        override fun equals(other: Any?) = other is Plural && id == other.id && count == other.count && args == other.args
        override fun hashCode() = 31 * (31 * id + count) + args.hashCode()
        override fun toString() = "Plural($id, $count, $args)"
    }

    fun resolve(resources: Resources): String = when (this) {
        is Raw -> value
        is Resource -> resources.getString(id, *args.resolveAll(resources))
        is Plural -> resources.getQuantityString(id, count, *args.resolveAll(resources))
    }

    fun resolve(context: Context): String = resolve(context.resources)
}

private fun List<Any>.resolveAll(resources: Resources): Array<Any> =
    map { if (it is UiText) it.resolve(resources) else it }.toTypedArray()

/** Resolves the text for display, recomposing when the configuration (and so the language) changes. */
@Composable
@ReadOnlyComposable
fun UiText.asString(): String = resolve(LocalResources.current)
