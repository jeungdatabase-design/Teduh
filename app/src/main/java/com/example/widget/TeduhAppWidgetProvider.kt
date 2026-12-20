package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.TeduhDatabase
import com.example.util.MarkdownUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Home screen AppWidget displaying up to 3 top notes (pinned first, then latest updated)
 * with a one-tap "+" button to compose a new note directly inside Teduh.
 */
class TeduhAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        fun refreshAll(context: Context) {
            val appCtx = context.applicationContext
            val manager = AppWidgetManager.getInstance(appCtx)
            val ids = manager.getAppWidgetIds(ComponentName(appCtx, TeduhAppWidgetProvider::class.java))
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { updateWidgets(appCtx, manager, ids) }
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val notes = TeduhDatabase.getInstance(context).teduhDao()
                .getAllNotes()
                .map { it.toDomain() }
                .filter { !it.isTrashed }
                .sortedWith(
                    compareByDescending<com.example.data.Note> { it.pinned }
                        .thenByDescending { it.updated }
                )
                .take(3)

            val dateCtx = MarkdownUtils.DateContext()
            val rowIds = intArrayOf(R.id.widget_row_1, R.id.widget_row_2, R.id.widget_row_3)
            val titleIds = intArrayOf(R.id.widget_title_1, R.id.widget_title_2, R.id.widget_title_3)
            val timeIds = intArrayOf(R.id.widget_time_1, R.id.widget_time_2, R.id.widget_time_3)

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_teduh)

                val openAppPi = PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_header_title, openAppPi)

                val newNotePi = PendingIntent.getActivity(
                    context,
                    1,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        putExtra(MainActivity.EXTRA_ACTION_NEW_NOTE, true)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_add_button, newNotePi)

                if (notes.isEmpty()) {
                    views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                    rowIds.forEach { views.setViewVisibility(it, View.GONE) }
                } else {
                    views.setViewVisibility(R.id.widget_empty, View.GONE)
                    for (i in 0 until 3) {
                        if (i < notes.size) {
                            val note = notes[i]
                            val prefix = when {
                                note.pinned -> "📌 "
                                note.isLocked -> "🔒 "
                                else -> ""
                            }
                            views.setViewVisibility(rowIds[i], View.VISIBLE)
                            views.setTextViewText(titleIds[i], prefix + MarkdownUtils.cardTitle(note))
                            views.setTextViewText(timeIds[i], dateCtx.listTime(note.updated))

                            val notePi = PendingIntent.getActivity(
                                context,
                                100 + i + widgetId * 10,
                                Intent(context, MainActivity::class.java).apply {
                                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                    putExtra(MainActivity.EXTRA_OPEN_NOTE_ID, note.id)
                                },
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                            views.setOnClickPendingIntent(rowIds[i], notePi)
                        } else {
                            views.setViewVisibility(rowIds[i], View.GONE)
                        }
                    }
                }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
