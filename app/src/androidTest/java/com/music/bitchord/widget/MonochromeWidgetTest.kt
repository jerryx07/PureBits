package com.music.bitchord.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.music.bitchord.R
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class MonochromeWidgetTest {
    @Test fun widgetDisplaysGrayscaleArtAndRebindsPlaybackState() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val component = ComponentName(context, MediaWidgetMonochrome::class.java)
        assertTrue(AppWidgetManager.getInstance(context).installedProviders.any { it.provider == component })

        val file = File.createTempFile("widget-cover", ".png", context.cacheDir)
        try {
            val original = Bitmap.createBitmap(80, 48, Bitmap.Config.ARGB_8888)
            original.eraseColor(Color.RED)
            Canvas(original).drawRect(40f, 0f, 80f, 48f, Paint().apply { color = Color.GREEN })
            file.outputStream().use { original.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val url = Uri.fromFile(file).toString()
            val cover = requireNotNull(MediaWidgetArt.monochrome(context, url, 48))
            val left = cover.getPixel(12, 24)
            val right = cover.getPixel(36, 24)
            for (color in listOf(left, right)) {
                assertEquals(255, Color.alpha(color))
                assertEquals(Color.red(color), Color.green(color))
                assertEquals(Color.green(color), Color.blue(color))
            }
            assertTrue(Color.red(right) > Color.red(left))
            assertEquals(0, Color.alpha(cover.getPixel(0, 0)))
            assertSame(cover, MediaWidgetArt.peekMonochrome(url, 48))
            val colored = requireNotNull(MediaWidgetArt.circle(context, url, 48, url)).getPixel(12, 24)
            assertTrue(Color.red(colored) > Color.green(colored))

            val snapshot = MediaWidgetSnapshot("test", "Sparkle", "RADWIMPS", url, true, true, true)
            instrumentation.runOnMainSync {
                val widget = MediaWidget.transportViews(context, snapshot, R.layout.widget_media_monochrome, true, cover)
                    .apply(context, FrameLayout(context))
                assertEquals("Sparkle", widget.findViewById<TextView>(R.id.widget_title).text.toString())
                assertEquals("RADWIMPS", widget.findViewById<TextView>(R.id.widget_artist).text.toString())
                val toggle = widget.findViewById<ImageView>(R.id.widget_toggle)
                assertEquals(context.getString(R.string.widget_pause), toggle.contentDescription)
                for (id in listOf(R.id.widget_root, R.id.widget_previous, R.id.widget_toggle, R.id.widget_next)) {
                    assertTrue(widget.findViewById<View>(id).hasOnClickListeners())
                }
                MediaWidget.transportViews(context, MediaWidgetSnapshot.EMPTY, R.layout.widget_media_monochrome, true, null)
                    .reapply(context, widget)
                assertEquals(context.getString(R.string.widget_play), toggle.contentDescription)
                assertEquals(View.GONE, widget.findViewById<TextView>(R.id.widget_artist).visibility)
            }
        } finally {
            file.delete()
        }
        Unit
    }
}
