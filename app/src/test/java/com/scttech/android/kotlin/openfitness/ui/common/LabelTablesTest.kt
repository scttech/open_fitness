package com.scttech.android.kotlin.openfitness.ui.common

import com.scttech.android.kotlin.openfitness.domain.model.Badge
import com.scttech.android.kotlin.openfitness.domain.model.ExerciseCategory
import com.scttech.android.kotlin.openfitness.domain.model.ExerciseEquipment
import com.scttech.android.kotlin.openfitness.domain.model.TemplateCategory
import com.scttech.android.kotlin.openfitness.domain.running.RunType
import com.scttech.android.kotlin.openfitness.ui.running.labelRes
import org.junit.Test

/** Labels looked up in tables are not checked by the compiler, so every value is looked up here. */
class LabelTablesTest {

    @Test
    fun everyValueHasItsText() {
        Badge.entries.forEach {
            it.labelRes
            it.descriptionRes
        }
        TemplateCategory.entries.forEach {
            it.labelRes
            it.descriptionRes
        }
        ExerciseEquipment.entries.forEach { it.labelRes }
        ExerciseCategory.entries.forEach { it.labelRes }
        RunType.entries.forEach { it.labelRes }
    }
}
