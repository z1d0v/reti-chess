package com.reti.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.reti.app.data.RetiGameStore
import com.reti.app.platform.AndroidHapticsController
import com.reti.app.platform.AndroidKeyValueStorage
import com.reti.app.platform.AndroidMaiaModelRunner
import com.reti.app.platform.AndroidSoundPlayer
import com.reti.app.ui.RetiGameController

/**
 * Thin Android lifecycle owner that retains [RetiGameController] across configuration changes
 * and wires the Android platform implementations (SharedPreferences, SoundPool, Vibrator, ONNX Runtime).
 */
class RetiViewModel(application: Application) : AndroidViewModel(application) {

    val controller = RetiGameController(
        scope = viewModelScope,
        store = RetiGameStore(AndroidKeyValueStorage(application)),
        soundEngine = AndroidSoundPlayer(application),
        haptics = AndroidHapticsController(application),
        maiaModelRunner = AndroidMaiaModelRunner(application),
    )

    override fun onCleared() {
        controller.dispose()
        super.onCleared()
    }
}
