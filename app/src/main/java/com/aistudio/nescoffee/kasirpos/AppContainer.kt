package com.aistudio.nescoffee.kasirpos

import android.content.Context
import com.aistudio.nescoffee.kasirpos.data.db.NescaffeeDatabase
import com.aistudio.nescoffee.kasirpos.data.repository.PosRepository
import com.aistudio.nescoffee.kasirpos.data.settings.SettingsRepository

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val database: NescaffeeDatabase = NescaffeeDatabase.getInstance(appContext)
    val posRepository: PosRepository = PosRepository(database)
    val settingsRepository: SettingsRepository = SettingsRepository(appContext)
}
