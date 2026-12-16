package com.scttech.android.kotlin.openfitness.data.backup

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/** Every table, each after those it refers to. A test holds this to the database schema. */
internal val BACKUP_TABLES = listOf(
    "profiles",
    "exercises",
    "workouts",
    "workout_sessions",
    "weight_entries",
    "blood_pressure_entries",
    "programs",
    "program_tests",
    "program_sessions",
    "program_day_skips",
    "badges",
    "scheduled_events",
    "messages",
    "run_plans",
    "run_workouts",
    "run_templates",
    "run_activities",
    "garmin_runs",
    "garmin_skipped",
)

/** Swaps everything in [target] for what [source] holds. Both must be at the same schema version. */
internal fun replaceAll(source: SupportSQLiteDatabase, target: SupportSQLiteDatabase) {
    BACKUP_TABLES.asReversed().forEach { target.execSQL("DELETE FROM `$it`") }
    BACKUP_TABLES.forEach { copyTable(source, target, it) }
}

private fun copyTable(source: SupportSQLiteDatabase, target: SupportSQLiteDatabase, table: String) {
    source.query("SELECT * FROM `$table`").use { cursor ->
        while (cursor.moveToNext()) {
            target.insert(table, SQLiteDatabase.CONFLICT_ABORT, cursor.row())
        }
    }
}

private fun Cursor.row(): ContentValues = ContentValues(columnCount).also { values ->
    repeat(columnCount) { values.put(getColumnName(it), this, it) }
}

private fun ContentValues.put(column: String, cursor: Cursor, index: Int) {
    when (cursor.getType(index)) {
        Cursor.FIELD_TYPE_NULL -> putNull(column)
        Cursor.FIELD_TYPE_INTEGER -> put(column, cursor.getLong(index))
        Cursor.FIELD_TYPE_FLOAT -> put(column, cursor.getDouble(index))
        Cursor.FIELD_TYPE_BLOB -> put(column, cursor.getBlob(index))
        else -> put(column, cursor.getString(index))
    }
}
