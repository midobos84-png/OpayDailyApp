package com.opay.daily

import android.app.Application
import com.opay.daily.data.AppDatabase
import com.opay.daily.data.AppRepository

class OpayApplication : Application() {
    val database by lazy { AppDatabase.get(this) }
    val repository by lazy { AppRepository(database.dao()) }
}
