package com.iamlay.folio.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import com.iamlay.folio.MainActivity
import com.iamlay.folio.R
import com.iamlay.folio.core.models.TicketDateFormatters
import com.iamlay.folio.core.storage.FolioWidgetSnapshot
import com.iamlay.folio.core.storage.FolioWidgetStore

class FolioGiftCardWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateAll(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val snapshot = FolioWidgetStore.load(context) ?: FolioWidgetSnapshot.placeholder()
            val primaryBalance = snapshot.giftCardBalances.firstOrNull()?.formattedTotal ?: "¥0"
            val secondaryBalance = snapshot.giftCardBalances.drop(1)
                .take(2)
                .joinToString(" · ") { "+ ${it.formattedTotal}" }

            val intent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse("folio://deck?category=giftCard")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                1001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            ids.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_gift_card)
                views.setOnClickPendingIntent(R.id.widget_gift_root, pendingIntent)
                views.setTextViewText(R.id.widget_gift_primary_balance, primaryBalance)
                if (secondaryBalance.isNotBlank()) {
                    views.setViewVisibility(R.id.widget_gift_secondary_balance, View.VISIBLE)
                    views.setTextViewText(R.id.widget_gift_secondary_balance, secondaryBalance)
                } else {
                    views.setViewVisibility(R.id.widget_gift_secondary_balance, View.GONE)
                }
                views.setTextViewText(
                    R.id.widget_gift_count,
                    "${snapshot.activeGiftCardCount} 张待兑换"
                )

                val c1 = snapshot.featuredGiftCards.getOrNull(0)
                if (c1 != null) {
                    views.setViewVisibility(R.id.widget_gift_card_1, View.VISIBLE)
                    views.setTextViewText(R.id.widget_gift_card_1_region, c1.regionLabel.ifBlank { c1.brandName })
                    views.setTextViewText(R.id.widget_gift_card_1_code, c1.maskedCode)
                    views.setTextViewText(R.id.widget_gift_card_1_amount, c1.formattedRemaining)
                } else {
                    views.setViewVisibility(R.id.widget_gift_card_1, View.GONE)
                }

                val c2 = snapshot.featuredGiftCards.getOrNull(1)
                if (c2 != null) {
                    views.setViewVisibility(R.id.widget_gift_card_2, View.VISIBLE)
                    views.setTextViewText(R.id.widget_gift_card_2_region, c2.regionLabel.ifBlank { c2.brandName })
                    views.setTextViewText(R.id.widget_gift_card_2_code, c2.maskedCode)
                    views.setTextViewText(R.id.widget_gift_card_2_amount, c2.formattedRemaining)
                } else {
                    views.setViewVisibility(R.id.widget_gift_card_2, View.GONE)
                }

                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}

class FolioTrainTicketWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateAll(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val snapshot = FolioWidgetStore.load(context) ?: FolioWidgetSnapshot.placeholder()
            val ticket = snapshot.featuredTickets.firstOrNull()
                ?: FolioWidgetSnapshot.placeholder().featuredTickets.first()

            val intent = Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                data = Uri.parse("folio://deck?category=trainTicket")
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                1002,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            ids.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_train_ticket)
                views.setOnClickPendingIntent(R.id.widget_train_root, pendingIntent)

                views.setInt(
                    R.id.widget_train_root,
                    "setBackgroundResource",
                    if (ticket.isSunsetTheme) R.drawable.widget_train_sunset_bg else R.drawable.widget_train_blue_bg
                )

                views.setTextViewText(R.id.widget_train_serial, ticket.orderNumber.ifBlank { "E829401" })
                views.setTextViewText(R.id.widget_train_badge, "${ticket.departureStation} 售")
                views.setTextViewText(R.id.widget_train_dep, ticket.departureStation)
                views.setTextViewText(R.id.widget_train_arr, ticket.arrivalStation)
                views.setTextViewText(R.id.widget_train_number, "${ticket.trainNumber}次")
                views.setTextViewText(
                    R.id.widget_train_datetime,
                    TicketDateFormatters.ticketDateTime(ticket.departureTimeEpochMillis)
                )
                views.setTextViewText(
                    R.id.widget_train_seat,
                    listOf(ticket.seatSummary, ticket.seatClass).filter { it.isNotBlank() }.joinToString(" · ")
                )
                views.setTextViewText(
                    R.id.widget_train_footer,
                    "已收藏 ${snapshot.totalTicketCount} 张 · ${snapshot.postmarkCount} 枚邮戳"
                )
                views.setTextViewText(R.id.widget_train_price, ticket.formattedPrice)

                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
