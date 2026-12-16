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
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import com.scttech.android.kotlin.openfitness.data.local.migration.ALL_MIGRATIONS

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): OpenFitnessDatabase =
        Room.databaseBuilder(context, OpenFitnessDatabase::class.java, OpenFitnessDatabase.DATABASE_NAME)
            .addMigrations(*ALL_MIGRATIONS)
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
