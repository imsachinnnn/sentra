package com.sentra.ui.viewmodels

import android.app.Application
import android.content.Intent
import com.sentra.service.EmergencyProtocolService
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sentra.data.Contact
import com.sentra.data.PreferencesManager
import com.sentra.data.SentraDatabase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SentraViewModel(application: Application) : AndroidViewModel(application) {
    private val contactDao = SentraDatabase.getDatabase(application).contactDao()
    private val prefs = PreferencesManager(application)

    val contacts = contactDao.getAllContacts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isStealthMode = prefs.isStealthMode
    val isOnboardingCompleted = prefs.isOnboardingCompleted

    fun saveContact(name: String, phone: String, isMaster: Boolean) {
        viewModelScope.launch {
            if (isMaster) contactDao.clearMasterContact()
            contactDao.insert(Contact(name = name, phoneNumber = phone, isMasterContact = isMaster))
        }
    }

    fun deleteContact(contact: Contact) {
        viewModelScope.launch {
            contactDao.delete(contact)
        }
    }

    fun toggleStealthMode(enabled: Boolean) {
        prefs.setStealthMode(enabled)
    }

    fun completeOnboarding() {
        prefs.setOnboardingCompleted(true)
    }

    fun stopEmergency() {
        val intent = Intent(getApplication(), EmergencyProtocolService::class.java).apply {
            action = EmergencyProtocolService.ACTION_STOP
        }
        getApplication<Application>().startService(intent)
    }
}
