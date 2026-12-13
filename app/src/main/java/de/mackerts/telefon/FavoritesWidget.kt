package de.mackerts.telefon

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews

/** Home screen widget: the first four favourites, tap to call. */
class FavoritesWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        Thread { runCatching { update(context) }; pending.finish() }.start()
    }

    companion object {
        private val SLOTS = listOf(
            Triple(R.id.slot0, R.id.img0, R.id.name0), Triple(R.id.slot1, R.id.img1, R.id.name1),
            Triple(R.id.slot2, R.id.img2, R.id.name2), Triple(R.id.slot3, R.id.img3, R.id.name3),
        )

        /** Rebuilds all widgets. Call off the main thread. */
        fun update(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, FavoritesWidget::class.java))
            if (ids.isEmpty()) return
            val favs = ContactRepo.all(ctx, starredOnly = true).take(4)
            val views = RemoteViews(ctx.packageName, R.layout.widget_favorites)
            SLOTS.forEachIndexed { i, (slot, img, name) ->
                val c = favs.getOrNull(i)
                if (c == null) { views.setViewVisibility(slot, View.INVISIBLE); return@forEachIndexed }
                views.setViewVisibility(slot, View.VISIBLE)
                views.setImageViewBitmap(img, avatarBitmap(ctx, c.name, c.photoUri ?: c.thumbUri, 156))
                views.setTextViewText(name, c.name.substringBefore(' '))
                val number = ContactRepo.numbers(ctx, c.id).firstOrNull()?.number
                val pi = if (number != null) PendingIntent.getBroadcast(
                    ctx, 900 + i,
                    Intent(ctx, CallActionReceiver::class.java).setAction(CallActionReceiver.ACTION_CALL)
                        .putExtra(CallActionReceiver.EXTRA_NUMBER, number),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ) else PendingIntent.getActivity(
                    ctx, 900 + i, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
                )
                views.setOnClickPendingIntent(slot, pi)
            }
            mgr.updateAppWidget(ids, views)
        }
    }
}
