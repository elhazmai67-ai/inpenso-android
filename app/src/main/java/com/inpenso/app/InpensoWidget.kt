package com.inpenso.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min

/**
 * Android version of the iOS "iExpense Tracker" widget:
 * monthly spend, budget progress, net cashflow and days left. Tap opens the app.
 */
class InpensoWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateWidget(context, appWidgetManager, id)
    }

    companion object {
        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, InpensoWidget::class.java))
            for (id in ids) updateWidget(context, mgr, id)
        }

        private fun updateWidget(context: Context, mgr: AppWidgetManager, widgetId: Int) {
            Storage.init(context)
            val today = LocalDate.now()
            val code = Storage.loadCurrency()
            val an = computeAnalytics(
                expenses = Storage.loadExpenses(),
                budgets = Storage.loadBudgets(),
                month = today.monthValue,
                year = today.year,
                currencyCode = code,
                categoryName = { "" },
                today = today
            )

            val views = RemoteViews(context.packageName, R.layout.widget_inpenso)
            val budget = an.currentBudget
            val overBudget = budget > 0 && an.totalSpent > budget
            val progress = if (budget > 0) min(1.0, an.totalSpent / budget) else 0.0

            views.setTextViewText(R.id.widget_amount, Fmt.money(an.totalSpent, code))
            views.setTextColor(
                R.id.widget_amount,
                if (overBudget) Color.parseColor("#FF3B30") else context.getColor(R.color.widget_text)
            )

            if (budget > 0) {
                views.setTextViewText(
                    R.id.widget_status,
                    if (overBudget) "Over Budget" else "${(progress * 100).toInt()}% of Budget"
                )
                views.setTextColor(
                    R.id.widget_status,
                    if (overBudget) Color.parseColor("#FF3B30") else Color.parseColor("#34C759")
                )
            } else {
                views.setTextViewText(R.id.widget_status, "This Month")
                views.setTextColor(R.id.widget_status, context.getColor(R.color.widget_secondary))
            }

            if (an.totalIncome > 0) {
                views.setViewVisibility(R.id.widget_net, View.VISIBLE)
                views.setTextViewText(R.id.widget_net, "Net ${Fmt.money(an.netCashflow, code)}")
                views.setTextColor(
                    R.id.widget_net,
                    if (an.netCashflow >= 0) Color.parseColor("#34C759") else Color.parseColor("#FF3B30")
                )
            } else {
                views.setViewVisibility(R.id.widget_net, View.GONE)
            }

            // progress bar (blue / orange / red, same thresholds as the app)
            val pct = (progress * 100).toInt()
            val showBar = budget > 0
            views.setViewVisibility(R.id.widget_progress_blue, if (showBar && progress < 0.75) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.widget_progress_orange, if (showBar && progress >= 0.75 && progress < 0.9) View.VISIBLE else View.GONE)
            views.setViewVisibility(R.id.widget_progress_red, if (showBar && progress >= 0.9) View.VISIBLE else View.GONE)
            views.setProgressBar(R.id.widget_progress_blue, 100, pct, false)
            views.setProgressBar(R.id.widget_progress_orange, 100, pct, false)
            views.setProgressBar(R.id.widget_progress_red, 100, pct, false)

            val footer = if (budget > 0) {
                val remaining = max(0.0, budget - an.totalSpent)
                "${Fmt.money(remaining, code)} left · ${an.daysRemainingInMonth} days"
            } else {
                "No budget set for this month"
            }
            views.setTextViewText(R.id.widget_footer, footer)

            val openApp = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context, 0, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pi)

            val addIntent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_ADD_TRANSACTION
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val addPi = PendingIntent.getActivity(
                context, 1, addIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_add, addPi)

            mgr.updateAppWidget(widgetId, views)
        }
    }
}
