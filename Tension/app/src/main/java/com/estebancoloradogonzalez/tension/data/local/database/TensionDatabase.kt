package com.estebancoloradogonzalez.tension.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.estebancoloradogonzalez.tension.data.local.dao.AlertDao
import com.estebancoloradogonzalez.tension.data.local.dao.CardioDao
import com.estebancoloradogonzalez.tension.data.local.dao.DailyRoutineOverrideDao
import com.estebancoloradogonzalez.tension.data.local.dao.DaySkipDao
import com.estebancoloradogonzalez.tension.data.local.dao.EquipmentTypeDao
import com.estebancoloradogonzalez.tension.data.local.dao.ExerciseDao
import com.estebancoloradogonzalez.tension.data.local.dao.ExerciseOneRmDao
import com.estebancoloradogonzalez.tension.data.local.dao.ExerciseProgressionDao
import com.estebancoloradogonzalez.tension.data.local.dao.ExerciseSetDao
import com.estebancoloradogonzalez.tension.data.local.dao.MuscleZoneDao
import com.estebancoloradogonzalez.tension.data.local.dao.PlanAssignmentDao
import com.estebancoloradogonzalez.tension.data.local.dao.ProfileDao
import com.estebancoloradogonzalez.tension.data.local.dao.RotationStateDao
import com.estebancoloradogonzalez.tension.data.local.dao.RoutineCurrentVersionDao
import com.estebancoloradogonzalez.tension.data.local.dao.RoutineDao
import com.estebancoloradogonzalez.tension.data.local.dao.RoutineVersionDao
import com.estebancoloradogonzalez.tension.data.local.dao.SessionDao
import com.estebancoloradogonzalez.tension.data.local.dao.SessionExerciseDao
import com.estebancoloradogonzalez.tension.data.local.dao.SessionExerciseProgressionDao
import com.estebancoloradogonzalez.tension.data.local.dao.SessionWithdrawalDao
import com.estebancoloradogonzalez.tension.data.local.dao.TreeStateDao
import com.estebancoloradogonzalez.tension.data.local.dao.WeekDayDao
import com.estebancoloradogonzalez.tension.data.local.dao.WeightRecordDao
import com.estebancoloradogonzalez.tension.data.local.entity.AlertEntity
import com.estebancoloradogonzalez.tension.data.local.entity.CardioCountdownEntity
import com.estebancoloradogonzalez.tension.data.local.entity.CardioWeekEntity
import com.estebancoloradogonzalez.tension.data.local.entity.CardioWeekRoutineEntity
import com.estebancoloradogonzalez.tension.data.local.entity.DailyRoutineOverrideEntity
import com.estebancoloradogonzalez.tension.data.local.entity.DaySkipEntity
import com.estebancoloradogonzalez.tension.data.local.entity.EquipmentTypeEntity
import com.estebancoloradogonzalez.tension.data.local.entity.ExerciseEntity
import com.estebancoloradogonzalez.tension.data.local.entity.ExerciseEquipmentEntity
import com.estebancoloradogonzalez.tension.data.local.entity.ExerciseMuscleZoneEntity
import com.estebancoloradogonzalez.tension.data.local.entity.ExerciseOneRmEntity
import com.estebancoloradogonzalez.tension.data.local.entity.ExerciseProgressionEntity
import com.estebancoloradogonzalez.tension.data.local.entity.ExerciseSetEntity
import com.estebancoloradogonzalez.tension.data.local.entity.MuscleZoneEntity
import com.estebancoloradogonzalez.tension.data.local.entity.PlanAssignmentEntity
import com.estebancoloradogonzalez.tension.data.local.entity.PlanCardioEntity
import com.estebancoloradogonzalez.tension.data.local.entity.ProfileEntity
import com.estebancoloradogonzalez.tension.data.local.entity.RotationStateEntity
import com.estebancoloradogonzalez.tension.data.local.entity.RoutineCurrentVersionEntity
import com.estebancoloradogonzalez.tension.data.local.entity.RoutineEntity
import com.estebancoloradogonzalez.tension.data.local.entity.RoutineVersionEntity
import com.estebancoloradogonzalez.tension.data.local.entity.SessionCardioEntity
import com.estebancoloradogonzalez.tension.data.local.entity.SessionEntity
import com.estebancoloradogonzalez.tension.data.local.entity.SessionExerciseEntity
import com.estebancoloradogonzalez.tension.data.local.entity.SessionExerciseProgressionEntity
import com.estebancoloradogonzalez.tension.data.local.entity.SessionWithdrawalEntity
import com.estebancoloradogonzalez.tension.data.local.entity.TreeStateEntity
import com.estebancoloradogonzalez.tension.data.local.entity.WeekDayEntity
import com.estebancoloradogonzalez.tension.data.local.entity.WeightRecordEntity

@Database(
    entities = [
        ProfileEntity::class,
        WeightRecordEntity::class,
        RotationStateEntity::class,
        RoutineEntity::class,
        RoutineVersionEntity::class,
        RoutineCurrentVersionEntity::class,
        WeekDayEntity::class,
        DailyRoutineOverrideEntity::class,
        DaySkipEntity::class,
        MuscleZoneEntity::class,
        EquipmentTypeEntity::class,
        ExerciseEntity::class,
        ExerciseMuscleZoneEntity::class,
        ExerciseEquipmentEntity::class,
        PlanAssignmentEntity::class,
        SessionEntity::class,
        SessionExerciseEntity::class,
        ExerciseProgressionEntity::class,
        SessionExerciseProgressionEntity::class,
        SessionWithdrawalEntity::class,
        ExerciseSetEntity::class,
        AlertEntity::class,
        TreeStateEntity::class,
        ExerciseOneRmEntity::class,
        PlanCardioEntity::class,
        SessionCardioEntity::class,
        CardioCountdownEntity::class,
        CardioWeekEntity::class,
        CardioWeekRoutineEntity::class,
    ],
    version = 34,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class TensionDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun weightRecordDao(): WeightRecordDao
    abstract fun rotationStateDao(): RotationStateDao
    abstract fun routineDao(): RoutineDao
    abstract fun routineVersionDao(): RoutineVersionDao
    abstract fun routineCurrentVersionDao(): RoutineCurrentVersionDao
    abstract fun weekDayDao(): WeekDayDao
    abstract fun dailyRoutineOverrideDao(): DailyRoutineOverrideDao
    abstract fun daySkipDao(): DaySkipDao
    abstract fun muscleZoneDao(): MuscleZoneDao
    abstract fun equipmentTypeDao(): EquipmentTypeDao
    abstract fun exerciseDao(): ExerciseDao
    abstract fun planAssignmentDao(): PlanAssignmentDao
    abstract fun sessionDao(): SessionDao
    abstract fun sessionExerciseDao(): SessionExerciseDao
    abstract fun exerciseProgressionDao(): ExerciseProgressionDao
    abstract fun sessionExerciseProgressionDao(): SessionExerciseProgressionDao
    abstract fun sessionWithdrawalDao(): SessionWithdrawalDao
    abstract fun exerciseSetDao(): ExerciseSetDao
    abstract fun alertDao(): AlertDao
    abstract fun treeStateDao(): TreeStateDao
    abstract fun exerciseOneRmDao(): ExerciseOneRmDao
    abstract fun cardioDao(): CardioDao
}
