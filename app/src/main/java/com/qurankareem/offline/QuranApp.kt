package com.qurankareem.offline

import android.app.Application
import com.qurankareem.offline.data.CatalogRepository
import com.qurankareem.offline.data.CatalogStore
import com.qurankareem.offline.data.Repo
import com.qurankareem.offline.data.SettingsStore
import com.qurankareem.offline.download.DownloadEngine
import com.qurankareem.offline.playback.PlayerController
import com.qurankareem.offline.update.UpdateManager

class QuranApp : Application() {
    lateinit var repo: Repo
        private set
    lateinit var settings: SettingsStore
        private set
    lateinit var catalogRepo: CatalogRepository
        private set
    lateinit var downloads: DownloadEngine
        private set
    lateinit var player: PlayerController
        private set
    lateinit var updates: UpdateManager
        private set

    override fun onCreate() {
        super.onCreate()
        repo = Repo(this)
        settings = SettingsStore(this)
        catalogRepo = CatalogRepository(CatalogStore(this), settings)
        downloads = DownloadEngine(this, repo, settings)
        player = PlayerController(this, repo, settings)
        updates = UpdateManager(this, settings)
        downloads.recover()
        player.connect()
        updates.checkIfStale()
    }
}
