package com.spintraining.data.local

import androidx.room.Room
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

actual fun getDatabaseBuilder(): SpinTrainingDatabase {
    val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
        NSDocumentDirectory,
        NSUserDomainMask,
        null,
        true,
        null
    )
    val path = requireNotNull(documentDirectory?.path)
    val dbFile = "$path/spin_training.db"

    return Room.databaseBuilder<SpinTrainingDatabase>(
        name = dbFile
    ).build()
}