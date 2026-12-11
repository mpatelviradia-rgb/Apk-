package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.SecureKeyStore
import com.example.data.remote.AgnesBackendClient
import com.example.data.remote.AgnesDirectClient
import com.example.data.repository.SmartFlirtRepository

class SmartFlirtApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val secureKeyStore: SecureKeyStore by lazy { SecureKeyStore(this) }
    val backendClient: AgnesBackendClient by lazy { AgnesBackendClient() }
    val directClient: AgnesDirectClient by lazy { AgnesDirectClient() }
    val repository: SmartFlirtRepository by lazy {
        SmartFlirtRepository(
            context = this,
            appDao = database.appDao(),
            secureKeyStore = secureKeyStore,
            backendClient = backendClient,
            directClient = directClient,
        )
    }
}
