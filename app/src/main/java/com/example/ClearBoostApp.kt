package com.example

import android.app.Application
import com.example.audio.AudioRouteMonitor
import com.example.data.ProfileRepository
import com.example.dsp.AudioDspEngine
import com.example.service.AudioEngineController

class AppContainer(application: Application) {
  val profileRepository = ProfileRepository(application)
  val routeMonitor = AudioRouteMonitor(application)
  val dspEngine = AudioDspEngine()
  val engineController =
    AudioEngineController(
      appContext = application,
      profileRepository = profileRepository,
      routeMonitor = routeMonitor,
      dspEngine = dspEngine,
    )
}

class ClearBoostApp : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
    container.engineController.startObserving()
  }
}
