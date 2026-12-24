package com.auraflow

import android.content.Context
import com.auraflow.data.ai.AiRepository
import com.auraflow.data.auth.AuthRepository
import com.auraflow.data.local.AuraFlowDatabase
import com.auraflow.data.preferences.UserPreferencesRepository
import com.auraflow.data.repository.AuraRepository

/** Manual dependency injection container (no Hilt annotation processing required). */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val preferences: UserPreferencesRepository by lazy { UserPreferencesRepository(appContext) }
    val database: AuraFlowDatabase by lazy { AuraFlowDatabase.getInstance(appContext) }
    val auraRepository: AuraRepository by lazy { AuraRepository(database, preferences) }
    val authRepository: AuthRepository by lazy { AuthRepository(appContext, preferences) }
    val aiRepository: AiRepository by lazy { AiRepository() }
}
