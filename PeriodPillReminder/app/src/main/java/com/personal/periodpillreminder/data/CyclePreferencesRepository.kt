package com.personal.periodpillreminder.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.cycleDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "period_pill_reminder_prefs"
)

class CyclePreferencesRepository(private val context: Context) {

    private object Keys {
        val ANCHOR_DATE_EPOCH_DAY = longPreferencesKey("anchor_date_epoch_day")
    }

    val anchorDateFlow: Flow<LocalDate?> = context.cycleDataStore.data.map { prefs ->
        prefs[Keys.ANCHOR_DATE_EPOCH_DAY]?.let { LocalDate.ofEpochDay(it) }
    }

    suspend fun saveAnchorDate(date: LocalDate) {
        context.cycleDataStore.edit { prefs ->
            prefs[Keys.ANCHOR_DATE_EPOCH_DAY] = date.toEpochDay()
        }
    }

    suspend fun getAnchorDateOnce(): LocalDate? {
        return anchorDateFlow.first()
    }
}
