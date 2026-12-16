package com.scttech.android.kotlin.openfitness.di

import com.scttech.android.kotlin.openfitness.data.repository.BadgeRepository
import com.scttech.android.kotlin.openfitness.data.repository.BadgeRepositoryImpl
import com.scttech.android.kotlin.openfitness.data.repository.BloodPressureRepository
import com.scttech.android.kotlin.openfitness.data.repository.BloodPressureRepositoryImpl
import com.scttech.android.kotlin.openfitness.data.repository.ExerciseRepository
import com.scttech.android.kotlin.openfitness.data.repository.ExerciseRepositoryImpl
import com.scttech.android.kotlin.openfitness.data.repository.MessageRepository
import com.scttech.android.kotlin.openfitness.data.repository.MessageRepositoryImpl
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepository
import com.scttech.android.kotlin.openfitness.data.repository.ProfileRepositoryImpl
import com.scttech.android.kotlin.openfitness.data.repository.ProgramRepository
import com.scttech.android.kotlin.openfitness.data.repository.ProgramRepositoryImpl
import com.scttech.android.kotlin.openfitness.data.repository.ProgramSessionRepository
import com.scttech.android.kotlin.openfitness.data.repository.ProgramSessionRepositoryImpl
import com.scttech.android.kotlin.openfitness.data.repository.RunActivityRepository
import com.scttech.android.kotlin.openfitness.data.repository.RunActivityRepositoryImpl
import com.scttech.android.kotlin.openfitness.data.repository.RunPlanRepository
import com.scttech.android.kotlin.openfitness.data.repository.RunPlanRepositoryImpl
import com.scttech.android.kotlin.openfitness.data.repository.RunTemplateRepository
import com.scttech.android.kotlin.openfitness.data.repository.RunTemplateRepositoryImpl
import com.scttech.android.kotlin.openfitness.data.repository.ScheduleRepository
import com.scttech.android.kotlin.openfitness.data.repository.ScheduleRepositoryImpl
import com.scttech.android.kotlin.openfitness.data.repository.SessionRepository
import com.scttech.android.kotlin.openfitness.data.repository.SessionRepositoryImpl
import com.scttech.android.kotlin.openfitness.data.repository.WeightRepository
import com.scttech.android.kotlin.openfitness.data.repository.WeightRepositoryImpl
import com.scttech.android.kotlin.openfitness.data.repository.WorkoutRepository
import com.scttech.android.kotlin.openfitness.data.repository.WorkoutRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindProfileRepository(impl: ProfileRepositoryImpl): ProfileRepository

    @Binds
    abstract fun bindWorkoutRepository(impl: WorkoutRepositoryImpl): WorkoutRepository

    @Binds
    abstract fun bindSessionRepository(impl: SessionRepositoryImpl): SessionRepository

    @Binds
    abstract fun bindWeightRepository(impl: WeightRepositoryImpl): WeightRepository

    @Binds
    abstract fun bindBloodPressureRepository(impl: BloodPressureRepositoryImpl): BloodPressureRepository

    @Binds
    abstract fun bindExerciseRepository(impl: ExerciseRepositoryImpl): ExerciseRepository

    @Binds
    abstract fun bindProgramRepository(impl: ProgramRepositoryImpl): ProgramRepository

    @Binds
    abstract fun bindProgramSessionRepository(impl: ProgramSessionRepositoryImpl): ProgramSessionRepository

    @Binds
    abstract fun bindBadgeRepository(impl: BadgeRepositoryImpl): BadgeRepository

    @Binds
    abstract fun bindScheduleRepository(impl: ScheduleRepositoryImpl): ScheduleRepository

    @Binds
    abstract fun bindMessageRepository(impl: MessageRepositoryImpl): MessageRepository

    @Binds
    abstract fun bindRunPlanRepository(impl: RunPlanRepositoryImpl): RunPlanRepository

    @Binds
    abstract fun bindRunTemplateRepository(impl: RunTemplateRepositoryImpl): RunTemplateRepository

    @Binds
    abstract fun bindRunActivityRepository(impl: RunActivityRepositoryImpl): RunActivityRepository
}
