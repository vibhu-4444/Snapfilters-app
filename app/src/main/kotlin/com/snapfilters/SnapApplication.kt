package com.snapfilters

import android.app.Application
import android.content.Context
import com.snapfilters.core.common.filter.FilterEngine
import com.snapfilters.core.database.SnapDatabase
import com.snapfilters.core.database.SnapDatabaseFactory
import com.snapfilters.feature.editor.export.ImageExporter
import com.snapfilters.feature.filters.engine.FilterEngineImpl
import com.snapfilters.feature.filters.repository.LutRepository
import com.snapfilters.feature.sharing.coordinator.ShareCoordinator
import java.io.File

/**
 * Application-scoped dependency container preserving strict ADR-001 module isolation.
 */
class SnapContainer(context: Context) {
    private val appContext = context.applicationContext

    val shareCacheDir: File by lazy {
        File(appContext.cacheDir, "share").apply { mkdirs() }
    }

    val database: SnapDatabase by lazy {
        SnapDatabaseFactory.getInstance(appContext)
    }

    val lutRepository: LutRepository by lazy {
        LutRepository(File(appContext.filesDir, "luts"))
    }

    val filterEngine: FilterEngine by lazy {
        FilterEngineImpl(lutRepository)
    }

    val imageExporter: ImageExporter by lazy {
        ImageExporter(appContext, filterEngine, database.photoDao())
    }

    val shareCoordinator: ShareCoordinator by lazy {
        ShareCoordinator(appContext)
    }
}

class SnapApplication : Application() {
    lateinit var container: SnapContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = SnapContainer(this)
    }
}
