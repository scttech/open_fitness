package com.scttech.android.kotlin.openfitness.di

import android.content.Context
import androidx.room.Room
import com.scttech.android.kotlin.openfitness.data.local.OpenFitnessDatabase
import com.scttech.android.kotlin.openfitness.data.local.dao.BadgeDao
import com.scttech.android.kotlin.openfitness.data.local.dao.BloodPressureEntryDao
import com.scttech.android.kotlin.openfitness.data.local.dao.ExerciseDao
import com.scttech.android.kotlin.openfitness.data.local.dao.MessageDao
import com.scttech.android.kotlin.openfitness.data.local.dao.ProfileDao
import com.scttech.android.kotlin.openfitness.data.local.dao.ProgramDao
import com.scttech.android.kotlin.openfitness.data.local.dao.ProgramSessionDao
import com.scttech.android.kotlin.openfitness.data.local.dao.ProgramTestDao
import com.scttech.android.kotlin.openfitness.data.local.dao.RunActivityDao
import com.scttech.android.kotlin.openfitness.data.local.dao.RunPlanDao
import com.scttech.android.kotlin.openfitness.data.local.dao.RunTemplateDao
import com.scttech.android.kotlin.openfitness.data.local.dao.ScheduleDao
import com.scttech.android.kotlin.openfitness.data.local.dao.WeightEntryDao
import com.scttech.android.kotlin.openfitness.data.local.dao.WorkoutDao
import com.scttech.android.kotlin.openfitness.data.local.dao.WorkoutSessionDao
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_10_11
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_11_12
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_12_13
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_13_14
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_14_15
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_15_16
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_16_17
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_17_18
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_18_19
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_19_20
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_20_21
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_1_2
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_2_3
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_3_4
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_4_5
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_5_6
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_6_7
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_7_8
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_8_9
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_9_10
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import com.scttech.android.kotlin.openfitness.data.local.migration.MIGRATION_21_22

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): OpenFitnessDatabase =
        Room.databaseBuilder(context, OpenFitnessDatabase::class.java, OpenFitnessDatabase.DATABASE_NAME)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17, MIGRATION_17_18, MIGRATION_18_19, MIGRATION_19_20, MIGRATION_20_21, MIGRATION_21_22)
            .build()

    @Provides
    fun provideProfileDao(database: OpenFitnessDatabase): ProfileDao = database.profileDao()

    @Provides
    fun provideWorkoutDao(database: OpenFitnessDatabase): WorkoutDao = database.workoutDao()

    @Provides
    fun provideWorkoutSessionDao(database: OpenFitnessDatabase): WorkoutSessionDao = database.workoutSessionDao()

    @Provides
    fun provideWeightEntryDao(database: OpenFitnessDatabase): WeightEntryDao = database.weightEntryDao()

    @Provides
    fun provideBloodPressureEntryDao(database: OpenFitnessDatabase): BloodPressureEntryDao = database.bloodPressureEntryDao()

    @Provides
    fun provideExerciseDao(database: OpenFitnessDatabase): ExerciseDao = database.exerciseDao()

    @Provides
    fun provideProgramDao(database: OpenFitnessDatabase): ProgramDao = database.programDao()

    @Provides
    fun provideProgramTestDao(database: OpenFitnessDatabase): ProgramTestDao = database.programTestDao()

    @Provides
    fun provideProgramSessionDao(database: OpenFitnessDatabase): ProgramSessionDao = database.programSessionDao()

    @Provides
    fun provideBadgeDao(database: OpenFitnessDatabase): BadgeDao = database.badgeDao()

    @Provides
    fun provideScheduleDao(database: OpenFitnessDatabase): ScheduleDao = database.scheduleDao()

    @Provides
    fun provideMessageDao(database: OpenFitnessDatabase): MessageDao = database.messageDao()

    @Provides
    fun provideRunPlanDao(database: OpenFitnessDatabase): RunPlanDao = database.runPlanDao()

    @Provides
    fun provideRunTemplateDao(database: OpenFitnessDatabase): RunTemplateDao = database.runTemplateDao()

    @Provides
    fun provideRunActivityDao(database: OpenFitnessDatabase): RunActivityDao = database.runActivityDao()
}
