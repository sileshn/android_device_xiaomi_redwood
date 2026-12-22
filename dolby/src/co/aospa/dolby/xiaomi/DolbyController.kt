/*
 * Copyright (C) 2023-24 Paranoid Android
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package co.aospa.dolby.xiaomi

import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioManager.AudioPlaybackCallback
import android.media.AudioPlaybackConfiguration
import android.os.Handler
import android.util.Log
import androidx.preference.PreferenceManager
import co.aospa.dolby.xiaomi.DolbyConstants.Companion.dlog
import co.aospa.dolby.xiaomi.DolbyConstants.DsParam
import co.aospa.dolby.xiaomi.apps.AppProfileStore
import co.aospa.dolby.xiaomi.apps.AppProfileSwitcher
import co.aospa.dolby.xiaomi.R

internal class DolbyController private constructor(
    private val context: Context
) {
    private var dolbyEffect: DolbyAudioEffect? = createEffect()
    private val audioManager = context.getSystemService(AudioManager::class.java)!!
    private val handler = Handler(context.mainLooper)
    private val stereoWideningSupported =
        context.getResources().getBoolean(R.bool.dolby_stereo_widening_supported)
    private val prefs = PreferenceManager.getDefaultSharedPreferences(context)

    // Per-app profiles: the profile of the app in the foreground, if it has one.
    // It overrides the user's profile without being persisted.
    val appProfiles = AppProfileStore(context)
    private var appProfile: Int? = null
    private val appProfileSwitcher = AppProfileSwitcher { packageName ->
        applyAppProfile(packageName?.let { appProfiles.get(it) })
    }

    // Restore current profile on every media session
    private val playbackCallback = object : AudioPlaybackCallback() {
        override fun onPlaybackConfigChanged(configs: List<AudioPlaybackConfiguration>) {
            val isPlaying = configs.any {
                it.playerState == AudioPlaybackConfiguration.PLAYER_STATE_STARTED
            }
            dlog(TAG, "onPlaybackConfigChanged: isPlaying=$isPlaying")
            if (isPlaying)
                setCurrentProfile()
        }
    }

    // Restore current profile on audio device change
    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<AudioDeviceInfo>) {
            dlog(TAG, "onAudioDevicesAdded")
            setCurrentProfile()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<AudioDeviceInfo>) {
            dlog(TAG, "onAudioDevicesRemoved")
            setCurrentProfile()
        }
    }

    private var registerCallbacks = false
        set(value) {
            if (field == value) return
            field = value
            dlog(TAG, "setRegisterCallbacks($value)")
            if (value) {
                audioManager.registerAudioPlaybackCallback(playbackCallback, handler)
                audioManager.registerAudioDeviceCallback(audioDeviceCallback, handler)
            } else {
                audioManager.unregisterAudioPlaybackCallback(playbackCallback)
                audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)
            }
        }

    var dsOn: Boolean
        get() =
            ((dolbyEffect ?: checkEffect())?.dsOn ?: false).also {
                dlog(TAG, "getDsOn: $it")
            }
        set(value) {
            dlog(TAG, "setDsOn: $value")
            val effect = checkEffect() ?: return
            effect.dsOn = value
            registerCallbacks = value
            updateAppProfileSwitcher()
            if (value)
                setCurrentProfile()
        }

    var profile: Int
        get() =
            ((dolbyEffect ?: checkEffect())?.profile ?: -1).also {
                dlog(TAG, "getProfile: $it")
            }
        set(value) {
            dlog(TAG, "setProfile: $value")
            val effect = checkEffect() ?: return
            effect.profile = value
        }

    init {
        dlog(TAG, "initialized")
    }

    fun onBootCompleted() {
        dlog(TAG, "onBootCompleted")
        if (checkEffect() == null) {
            Log.e(TAG, "Dolby effect unavailable on boot, skipping restore")
            return
        }

        // Restore our main settings
        dsOn = prefs.getBoolean(DolbyConstants.PREF_ENABLE, true)

        context.resources.getStringArray(R.array.dolby_profile_values)
                .map { it.toInt() }
                .forEach { profile ->
                    // Reset dolby first to prevent it from loading bad settings
                    checkEffect()?.resetProfileSpecificSettings(profile)
                    // Now restore our profile-specific settings
                    restoreSettings(profile)
                }

        // Finally restore the current profile.
        setCurrentProfile()
    }

    private fun restoreSettings(profile: Int) {
        dlog(TAG, "restoreSettings(profile=$profile)")
        val prefs = context.getSharedPreferences("profile_$profile", Context.MODE_PRIVATE)
        setPreset(
            prefs.getString(DolbyConstants.PREF_PRESET, getPreset(profile))!!,
            profile
        )
        setIeqPreset(
            prefs.getString(
                DolbyConstants.PREF_IEQ,
                getIeqPreset(profile).toString()
            )!!.toInt(),
            profile
        )
        setHeadphoneVirtEnabled(
            prefs.getBoolean(DolbyConstants.PREF_HP_VIRTUALIZER, getHeadphoneVirtEnabled(profile)),
            profile
        )
        setSpeakerVirtEnabled(
            prefs.getBoolean(DolbyConstants.PREF_SPK_VIRTUALIZER, getSpeakerVirtEnabled(profile)),
            profile
        )
        setStereoWideningAmount(
            prefs.getString(
                DolbyConstants.PREF_STEREO,
                getStereoWideningAmount(profile).toString()
            )!!.toInt(),
            profile
        )
        setDialogueEnhancerAmount(
            prefs.getString(
                DolbyConstants.PREF_DIALOGUE,
                getDialogueEnhancerAmount(profile).toString()
            )!!.toInt(),
            profile
        )
        setBassEnhancerEnabled(
            prefs.getBoolean(DolbyConstants.PREF_BASS, getBassEnhancerEnabled(profile)),
            profile
        )
        setVolumeLevelerEnabled(
            prefs.getBoolean(DolbyConstants.PREF_VOLUME, getVolumeLevelerEnabled(profile)),
            profile
        )
    }

    private fun createEffect(): DolbyAudioEffect? =
        try {
            DolbyAudioEffect(EFFECT_PRIORITY, audioSession = 0)
        } catch (e: RuntimeException) {
            Log.e(TAG, "Failed to create DolbyAudioEffect", e)
            null
        }

    private fun checkEffect(): DolbyAudioEffect? {
        val effect = dolbyEffect
        if (effect == null || !effect.hasControl()) {
            if (effect != null) {
                Log.w(TAG, "lost control, recreating effect")
                effect.release()
            }
            dolbyEffect = createEffect()
        }
        return dolbyEffect
    }

    // The profile the user picked, as opposed to one applied for the foreground app
    val userProfile: Int
        get() = prefs.getString(DolbyConstants.PREF_PROFILE, "0" /*dynamic*/)!!.toInt()

    private fun setCurrentProfile() {
        dlog(TAG, "setCurrentProfile: appProfile=$appProfile")
        profile = appProfile ?: userProfile
    }

    fun setProfileAndPersist(profile: Int) {
        dlog(TAG, "setProfileAndPersist: $profile")
        prefs.edit()
            .putString(DolbyConstants.PREF_PROFILE, profile.toString())
            .apply()
        appProfile = null
        this.profile = profile
    }

    val appProfilesEnabled: Boolean
        get() = prefs.getBoolean(DolbyConstants.PREF_APP_PROFILES, false)

    fun setAppProfilesEnabled(enabled: Boolean) {
        dlog(TAG, "setAppProfilesEnabled: $enabled")
        prefs.edit()
            .putBoolean(DolbyConstants.PREF_APP_PROFILES, enabled)
            .apply()
        updateAppProfileSwitcher()
    }

    // Listen for foreground app changes only while dolby and per-app profiles are both on
    private fun updateAppProfileSwitcher() {
        val listen = registerCallbacks && appProfilesEnabled
        appProfileSwitcher.listening = listen
        if (!listen) applyAppProfile(null)
    }

    private fun applyAppProfile(profile: Int?) {
        if (appProfile == profile) return
        dlog(TAG, "applyAppProfile: $profile")
        appProfile = profile
        if (registerCallbacks) {
            setCurrentProfile()
            profileListeners.forEach { it() }
        }
    }

    // Lets the UI follow profile changes made for the foreground app
    private val profileListeners = mutableSetOf<() -> Unit>()

    fun addProfileListener(listener: () -> Unit) = profileListeners.add(listener)

    fun removeProfileListener(listener: () -> Unit) = profileListeners.remove(listener)

    fun setDsOnAndPersist(dsOn: Boolean) {
        this.dsOn = dsOn
        prefs.edit()
            .putBoolean(DolbyConstants.PREF_ENABLE, dsOn)
            .apply()
    }

    fun getProfileName(): String? {
        val profile = (dolbyEffect ?: checkEffect())?.profile?.toString() ?: return null
        val profiles = context.resources.getStringArray(R.array.dolby_profile_values)
        val profileIndex = profiles.indexOf(profile)
        dlog(TAG, "getProfileName: profile=$profile index=$profileIndex")
        return if (profileIndex == -1) null else context.resources.getStringArray(
            R.array.dolby_profile_entries
        )[profileIndex]
    }

    fun resetProfileSpecificSettings() {
        dlog(TAG, "resetProfileSpecificSettings")
        val effect = checkEffect() ?: return
        effect.resetProfileSpecificSettings()
        context.deleteSharedPreferences("profile_${effect.profile}")
    }

    fun getPreset(profile: Int = this.profile): String {
        val effect = dolbyEffect ?: checkEffect() ?: return ""
        val gains = effect.getDapParameter(DsParam.GEQ_BAND_GAINS, profile)
        return gains.joinToString(separator = ",").also {
            dlog(TAG, "getPreset: $it")
        }
    }

    fun setPreset(value: String, profile: Int = this.profile) {
        dlog(TAG, "setPreset: $value")
        val effect = checkEffect() ?: return
        val gains = value.split(",")
                .map { it.toInt() }
                .toIntArray()
        effect.setDapParameter(DsParam.GEQ_BAND_GAINS, gains, profile)
    }

    fun getPresetName(): String {
        val presets = context.resources.getStringArray(R.array.dolby_preset_values)
        val presetIndex = presets.indexOf(getPreset())
        return if (presetIndex == -1) {
            "Custom"
        } else {
            context.resources.getStringArray(
                R.array.dolby_preset_entries
            )[presetIndex]
        }
    }

    fun getHeadphoneVirtEnabled(profile: Int = this.profile) =
        ((dolbyEffect ?: checkEffect())?.getDapParameterBool(DsParam.HEADPHONE_VIRTUALIZER, profile) ?: false).also {
            dlog(TAG, "getHeadphoneVirtEnabled: $it")
        }

    fun setHeadphoneVirtEnabled(value: Boolean, profile: Int = this.profile) {
        dlog(TAG, "setHeadphoneVirtEnabled: $value")
        val effect = checkEffect() ?: return
        effect.setDapParameter(DsParam.HEADPHONE_VIRTUALIZER, value, profile)
    }

    fun getSpeakerVirtEnabled(profile: Int = this.profile) =
        ((dolbyEffect ?: checkEffect())?.getDapParameterBool(DsParam.SPEAKER_VIRTUALIZER, profile) ?: false).also {
            dlog(TAG, "getSpeakerVirtEnabled: $it")
        }

    fun setSpeakerVirtEnabled(value: Boolean, profile: Int = this.profile) {
        dlog(TAG, "setSpeakerVirtEnabled: $value")
        val effect = checkEffect() ?: return
        effect.setDapParameter(DsParam.SPEAKER_VIRTUALIZER, value, profile)
    }

    fun getBassEnhancerEnabled(profile: Int = this.profile) =
        ((dolbyEffect ?: checkEffect())?.getDapParameterBool(DsParam.BASS_ENHANCER_ENABLE, profile) ?: false).also {
            dlog(TAG, "getBassEnhancerEnabled: $it")
        }

    fun setBassEnhancerEnabled(value: Boolean, profile: Int = this.profile) {
        dlog(TAG, "setBassEnhancerEnabled: $value")
        val effect = checkEffect() ?: return
        effect.setDapParameter(DsParam.BASS_ENHANCER_ENABLE, value, profile)
    }

    fun getVolumeLevelerEnabled(profile: Int = this.profile) =
        ((dolbyEffect ?: checkEffect())?.getDapParameterBool(DsParam.VOLUME_LEVELER_ENABLE, profile) ?: false).also {
            dlog(TAG, "getVolumeLevelerEnabled: $it")
        }

    fun setVolumeLevelerEnabled(value: Boolean, profile: Int = this.profile) {
        dlog(TAG, "setVolumeLevelerEnabled: $value")
        val effect = checkEffect() ?: return
        effect.setDapParameter(DsParam.VOLUME_LEVELER_ENABLE, value, profile)
    }

    fun getStereoWideningAmount(profile: Int = this.profile) =
        if (!stereoWideningSupported) {
            0
        } else {
            ((dolbyEffect ?: checkEffect())?.getDapParameterInt(DsParam.STEREO_WIDENING_AMOUNT, profile) ?: 0).also {
                dlog(TAG, "getStereoWideningAmount: $it")
            }
        }

    fun setStereoWideningAmount(value: Int, profile: Int = this.profile) {
        if (!stereoWideningSupported) return
        dlog(TAG, "setStereoWideningAmount: $value")
        val effect = checkEffect() ?: return
        effect.setDapParameter(DsParam.STEREO_WIDENING_AMOUNT, value, profile)
    }

    fun getDialogueEnhancerAmount(profile: Int = this.profile): Int {
        val effect = dolbyEffect ?: checkEffect() ?: return 0
        val enabled = effect.getDapParameterBool(DsParam.DIALOGUE_ENHANCER_ENABLE, profile)
        val amount = if (enabled) {
            effect.getDapParameterInt(DsParam.DIALOGUE_ENHANCER_AMOUNT, profile)
        } else 0
        dlog(TAG, "getDialogueEnhancerAmount: enabled=$enabled amount=$amount")
        return amount
    }

    fun setDialogueEnhancerAmount(value: Int, profile: Int = this.profile) {
        dlog(TAG, "setDialogueEnhancerAmount: $value")
        val effect = checkEffect() ?: return
        effect.setDapParameter(DsParam.DIALOGUE_ENHANCER_ENABLE, (value > 0), profile)
        effect.setDapParameter(DsParam.DIALOGUE_ENHANCER_AMOUNT, value, profile)
    }

    fun getIeqPreset(profile: Int = this.profile) =
        ((dolbyEffect ?: checkEffect())?.getDapParameterInt(DsParam.IEQ_PRESET, profile) ?: 0).also {
            dlog(TAG, "getIeqPreset: $it")
        }

    fun setIeqPreset(value: Int, profile: Int = this.profile) {
        dlog(TAG, "setIeqPreset: $value")
        val effect = checkEffect() ?: return
        effect.setDapParameter(DsParam.IEQ_PRESET, value, profile)
    }

    companion object {
        private const val TAG = "DolbyController"
        private const val EFFECT_PRIORITY = 100

        @Volatile
        private var instance: DolbyController? = null

        fun getInstance(context: Context) =
            instance ?: synchronized(this) {
                instance ?: DolbyController(context).also { instance = it }
            }
    }
}
