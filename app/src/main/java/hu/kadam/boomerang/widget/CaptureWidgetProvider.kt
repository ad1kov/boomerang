package hu.kadam.boomerang.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.SizeF
import android.widget.RemoteViews
import hu.kadam.boomerang.R
import hu.kadam.boomerang.ui.CaptureActivity

/**
 * A one-button widget: tapping it opens the capture box, just like the Quick Settings tile.
 * On Android 12+ it switches to an icon-only layout when resized to a single cell.
 */
class CaptureWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val views = views(context)
        appWidgetIds.forEach { manager.updateAppWidget(it, views) }
    }

    private fun views(context: Context): RemoteViews {
        val openCapture = PendingIntent.getActivity(
            context,
            REQUEST_CODE,
            Intent(context, CaptureActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        fun build(layout: Int) = RemoteViews(context.packageName, layout).apply {
            setOnClickPendingIntent(android.R.id.background, openCapture)
        }

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // The launcher picks the largest layout that fits the widget's current size.
            RemoteViews(
                mapOf(
                    SizeF(40f, 40f) to build(R.layout.widget_capture_small),
                    SizeF(110f, 40f) to build(R.layout.widget_capture),
                ),
            )
        } else {
            build(R.layout.widget_capture)
        }
    }

    private companion object {
        const val REQUEST_CODE = 2
    }
}
