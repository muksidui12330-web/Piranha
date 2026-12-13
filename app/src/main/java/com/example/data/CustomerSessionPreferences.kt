package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.customerSessionDataStore by preferencesDataStore(name = "kirana_customer_session")

class CustomerSessionPreferences(private val context: Context) {
    private val customerUidKey = stringPreferencesKey("customer_uid")

    val customerUidFlow: Flow<String?> = context.customerSessionDataStore.data.map { prefs ->
        prefs[customerUidKey]?.takeIf { it.isNotBlank() }
    }

    suspend fun saveCustomerUid(uid: String) {
        if (uid.isBlank()) return
        context.customerSessionDataStore.edit { prefs ->
            prefs[customerUidKey] = uid
        }
    }

    suspend fun clearCustomerUid() {
        context.customerSessionDataStore.edit { prefs ->
            prefs.remove(customerUidKey)
        }
    }
}
