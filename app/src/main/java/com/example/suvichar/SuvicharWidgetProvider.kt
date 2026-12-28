package com.example.suvichar

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.AppLanguage
import com.example.data.SuvicharManager

class SuvicharWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val quote = SuvicharManager.getDisplayQuote(context)
        val title = headerFor(SuvicharManager.resolveActiveLanguage(context))
        for (appWidgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(appWidgetId, buildViews(context, title, quote))
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        if (SuvicharManager.isScreenOnEnabled(context)) {
            SuvicharScreenOnService.start(context)
        }
    }

    companion object {
        fun headerFor(lang: AppLanguage): String = when (lang) {
            AppLanguage.GU -> "✨ આજનો સુવિચાર • PREET NEWS PAPER"
            AppLanguage.EN -> "✨ Today's Quote • PREET NEWS PAPER"
            AppLanguage.HI -> "✨ आज का सुविचार • PREET NEWS PAPER"
        }

        fun updateAll(context: Context, quote: String? = null) {
            try {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext)
                val component = ComponentName(appContext, SuvicharWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                if (ids.isEmpty()) return
                val lang = SuvicharManager.resolveActiveLanguage(appContext)
                val text = quote?.takeIf { it.isNotBlank() } ?: SuvicharManager.getDisplayQuote(appContext, lang = lang)
                val views = buildViews(appContext, headerFor(lang), text)
                for (id in ids) {
                    manager.updateAppWidget(id, views)
                }
            } catch (_: Exception) {
                // Ignore widget update failures on restricted launchers
            }
        }

        private fun buildViews(context: Context, title: String, quote: String): RemoteViews {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                context,
                404,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return RemoteViews(context.packageName, R.layout.widget_suvichar).apply {
                setTextViewText(R.id.suvichar_widget_title, title)
                setTextViewText(R.id.suvichar_widget_body, quote)
                setOnClickPendingIntent(R.id.suvichar_widget_root, pending)
            }
        }
    }
}
