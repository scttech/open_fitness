package com.scttech.android.kotlin.openfitness.data.local

import android.content.Context
import android.util.Log
import java.io.File

private const val TAG = "FileCleanup"

// Failing to tidy up is no reason to stop what the user asked for, but it should leave a trace.

/** Deletes this file, if it is there. */
fun File.deleteOrLog() {
    if (!delete() && exists()) Log.w(TAG, "Could not delete $name")
}

/** Deletes this folder and everything in it, if it is there. */
fun File.deleteTreeOrLog() {
    if (!deleteRecursively()) Log.w(TAG, "Could not delete all of $name")
}

/** This folder, created if need be. */
fun File.asDirectory(): File = apply {
    if (!mkdirs() && !isDirectory) Log.w(TAG, "Could not create $name")
}

fun Context.deleteDatabaseOrLog(name: String) {
    if (!deleteDatabase(name) && getDatabasePath(name).exists()) Log.w(TAG, "Could not delete $name")
}
