package com.iamlay.folio

import android.app.Application
import com.iamlay.folio.core.localization.FolioLanguageManager
import com.iamlay.folio.core.motion.HapticManager
import com.iamlay.folio.core.motion.MotionManager
import com.iamlay.folio.core.motion.ThermalPrinterAudioEngine
import com.iamlay.folio.core.storage.FolioCardRepository
import com.iamlay.folio.core.storage.FolioDatabase
import com.iamlay.folio.core.storage.FolioPreferences
import com.iamlay.folio.core.store.FolioStoreManager
import com.iamlay.folio.core.theme.FolioAppearanceManager

class FolioApplication : Application() {
    lateinit var repository: FolioCardRepository
        private set

    override fun onCreate() {
        super.onCreate()
        FolioPreferences.init(this)
        FolioLanguageManager.init(this)
        FolioAppearanceManager.init(this)
        HapticManager.init(this)
        MotionManager.init(this)
        ThermalPrinterAudioEngine.init(this)
        FolioStoreManager.init(this)

        val db = FolioDatabase.getInstance(this)
        repository = FolioCardRepository(this, db.cardDao())
    }
}
