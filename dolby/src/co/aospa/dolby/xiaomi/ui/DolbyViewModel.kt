/*
 * Copyright (C) 2026 sileshn
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import co.aospa.dolby.xiaomi.DolbyConstants
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.dlog
import co.aospa.dolby.xiaomi.DolbyController
import co.aospa.dolby.xiaomi.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

data class DolbyUiState(
    val dsOn: Boolean = false,
    val profile: Int = 0,
    val isOnSpeaker: Boolean = true,
    val ieq: Int = 0,
    val dialogue: Int = 0,
    val bass: Boolean = false,
    val volumeLeveler: Boolean = false,
    val speakerVirt: Boolean = false,
    val headphoneVirt: Boolean = false,
    val stereoWidening: Int = 0,
    val appProfilesEnabled: Boolean = false,
    val appProfiles: Map<String, Int> = emptyMap(),
) {
    // Profile specific settings can be changed only for a known profile
    val settingsEnabled get() = dsOn && profile != -1
}

data class LaunchableApp(
    val packageName: String,
    val label: String,
)

class DolbyViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context get() = getApplication<Application>()
    private val controller = DolbyController.getInstance(application)
    private val audioManager = application.getSystemService(AudioManager::class.java)!!
    private val handler = Handler(Looper.getMainLooper())

    val stereoWideningSupported =
        application.resources.getBoolean(R.bool.dolby_stereo_widening_supported)

    private val _state = MutableStateFlow(DolbyUiState())
    val state = _state.asStateFlow()

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<AudioDeviceInfo>) =
            updateOutput()

        override fun onAudioDevicesRemoved(removedDevices: Array<AudioDeviceInfo>) =
            updateOutput()
    }

    private val profileListener: () -> Unit = { refresh() }

    init {
        audioManager.registerAudioDeviceCallback(audioDeviceCallback, handler)
        controller.addProfileListener(profileListener)
        refresh()
    }

    override fun onCleared() {
        audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)
        controller.removeProfileListener(profileListener)
    }

    // Reads everything back from the effect
    fun refresh() {
        val dsOn = controller.dsOn
        val profile = controller.profile
        dlog(TAG, "refresh: dsOn=$dsOn profile=$profile")
        _state.value = readProfileSettings(
            DolbyUiState(
                dsOn = dsOn,
                profile = profile,
                isOnSpeaker = isOnSpeaker(),
                appProfilesEnabled = controller.appProfilesEnabled,
                appProfiles = controller.appProfiles.getAll(),
            )
        )
    }

    private fun readProfileSettings(state: DolbyUiState): DolbyUiState {
        if (!state.settingsEnabled) return state
        val profile = state.profile
        return state.copy(
            ieq = controller.getIeqPreset(profile),
            dialogue = controller.getDialogueEnhancerAmount(profile),
            bass = controller.getBassEnhancerEnabled(profile),
            volumeLeveler = controller.getVolumeLevelerEnabled(profile),
            speakerVirt = controller.getSpeakerVirtEnabled(profile),
            headphoneVirt = controller.getHeadphoneVirtEnabled(profile),
            stereoWidening = controller.getStereoWideningAmount(profile),
        )
    }

    private fun isOnSpeaker(): Boolean =
        audioManager.getDevicesForAttributes(ATTRIBUTES_MEDIA).firstOrNull()
            ?.let { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER } ?: true

    private fun updateOutput() {
        val onSpeaker = isOnSpeaker()
        dlog(TAG, "updateOutput: isOnSpeaker=$onSpeaker")
        _state.update { it.copy(isOnSpeaker = onSpeaker) }
    }

    fun setDsOn(on: Boolean) {
        controller.setDsOnAndPersist(on)
        refresh()
    }

    fun setProfile(profile: Int) {
        if (profile == _state.value.profile) return
        controller.setProfileAndPersist(profile)
        _state.update { readProfileSettings(it.copy(profile = profile)) }
    }

    fun resetProfile() {
        controller.resetProfileSpecificSettings()
        refresh()
    }

    // The profile the user picked, which apps without their own profile return to
    val userProfile: Int
        get() = controller.userProfile

    // Profile specific settings are saved per profile, so they can be restored on boot.
    // List preferences were saved as strings, keep it that way.
    private fun persist(key: String, value: Any) {
        val prefs = context.getSharedPreferences(
            "profile_${_state.value.profile}", Context.MODE_PRIVATE
        )
        prefs.edit().apply {
            when (value) {
                is Boolean -> putBoolean(key, value)
                else -> putString(key, value.toString())
            }
        }.apply()
    }

    fun setIeq(value: Int) {
        controller.setIeqPreset(value)
        persist(DolbyConstants.PREF_IEQ, value)
        _state.update { it.copy(ieq = value) }
    }

    fun setDialogue(value: Int) {
        controller.setDialogueEnhancerAmount(value)
        persist(DolbyConstants.PREF_DIALOGUE, value)
        _state.update { it.copy(dialogue = value) }
    }

    fun setBass(value: Boolean) {
        controller.setBassEnhancerEnabled(value)
        persist(DolbyConstants.PREF_BASS, value)
        _state.update { it.copy(bass = value) }
    }

    fun setVolumeLeveler(value: Boolean) {
        controller.setVolumeLevelerEnabled(value)
        persist(DolbyConstants.PREF_VOLUME, value)
        _state.update { it.copy(volumeLeveler = value) }
    }

    fun setSpeakerVirt(value: Boolean) {
        controller.setSpeakerVirtEnabled(value)
        persist(DolbyConstants.PREF_SPK_VIRTUALIZER, value)
        _state.update { it.copy(speakerVirt = value) }
    }

    fun setHeadphoneVirt(value: Boolean) {
        controller.setHeadphoneVirtEnabled(value)
        persist(DolbyConstants.PREF_HP_VIRTUALIZER, value)
        _state.update { it.copy(headphoneVirt = value) }
    }

    fun setStereoWidening(value: Int) {
        controller.setStereoWideningAmount(value)
        persist(DolbyConstants.PREF_STEREO, value)
        _state.update { it.copy(stereoWidening = value) }
    }

    fun setAppProfilesEnabled(enabled: Boolean) {
        controller.setAppProfilesEnabled(enabled)
        _state.update { it.copy(appProfilesEnabled = enabled) }
    }

    fun setAppProfile(packageName: String, profile: Int) {
        controller.appProfiles.set(packageName, profile)
        _state.update { it.copy(appProfiles = controller.appProfiles.getAll()) }
    }

    fun removeAppProfile(packageName: String) {
        controller.appProfiles.remove(packageName)
        _state.update { it.copy(appProfiles = controller.appProfiles.getAll()) }
    }

    suspend fun loadLaunchableApps(): List<LaunchableApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo.applicationInfo }
            .distinctBy { it.packageName }
            .filter { it.packageName != context.packageName }
            .map { LaunchableApp(it.packageName, it.loadLabel(pm).toString()) }
            .sortedBy { it.label.lowercase() }
    }

    fun appLabel(packageName: String): String =
        runCatching {
            val pm = context.packageManager
            pm.getApplicationInfo(packageName, 0).loadLabel(pm).toString()
        }.getOrDefault(packageName)

    private companion object {
        const val TAG = "DolbyViewModel"
        val ATTRIBUTES_MEDIA: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .build()
    }
}
