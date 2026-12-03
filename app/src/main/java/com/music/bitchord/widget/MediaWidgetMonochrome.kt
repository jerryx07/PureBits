package com.music.bitchord.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import com.music.bitchord.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class MediaWidgetMonochrome : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        val app = context.applicationContext
        scope.launch {
            try {
                update(app, manager, ids)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        internal fun refresh(context: Context) {
            scope.launch {
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(ComponentName(context, MediaWidgetMonochrome::class.java))
                if (ids.isNotEmpty()) update(context, manager, ids)
            }
        }

        private suspend fun update(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val snapshot = MediaWidgetSnapshot.load(context)
            val url = snapshot.artworkUrl
            val size = context.resources.getDimensionPixelSize(R.dimen.widget_monochrome_art)
            val cached = url?.let { MediaWidgetArt.peekMonochrome(it, size) }

            // Re-read playback state when publishing. An earlier fetch can finish
            // after the next track starts or after the listener presses pause.
            suspend fun publish(art: Bitmap?) = withContext(Dispatchers.Main.immediate) {
                val current = MediaWidgetSnapshot.load(context)
                if (current.artworkUrl == url) {
                    val views = MediaWidget.transportViews(context, current, R.layout.widget_media_monochrome, true, art)
                    runCatching { manager.updateAppWidget(ids, views) }
                }
            }

            publish(cached)
            if (cached == null && url != null) {
                val art = withTimeoutOrNull(7_000L) { MediaWidgetArt.monochrome(context, url, size) }
                if (art != null) publish(art)
            }
        }
    }
}
