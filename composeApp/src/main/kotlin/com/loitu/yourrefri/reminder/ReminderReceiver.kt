package com.loitu.yourrefri.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.loitu.yourrefri.feature.notice.logic.DailyNotice
import com.loitu.yourrefri.feature.notice.logic.MealPreferenceMode
import com.loitu.yourrefri.feature.notice.logic.MealReminderConfig
import com.loitu.yourrefri.feature.notice.logic.parseMealReminderConfig
import com.loitu.yourrefri.feature.notice.logic.planDailyNotice
import com.loitu.yourrefri.feature.pantry.data.PantryRepositoryImpl
import com.loitu.yourrefri.feature.pantry.data.ShelfTable
import com.loitu.yourrefri.feature.pantry.logic.customIngredientsOf
import com.loitu.yourrefri.shared.db.DriverFactory
import com.loitu.yourrefri.shared.db.createDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

class ReminderReceiver : BroadcastReceiver() {
    @OptIn(ExperimentalTime::class)
    override fun onReceive(context: Context, intent: Intent?) {
        val test = intent?.action == ReminderIntents.ACTION_TEST
        val mealSlot = intent?.getStringExtra(ReminderScheduler.EXTRA_MEAL_SLOT)
        // Nút "thử ngay" chạy cả khi nhắc hằng ngày đang tắt; không đụng mốc last_sent.
        // Nhắc Trưa/Tối có riêng cấu hình, nên không bị chặn bởi công tắc đi chợ cuối tuần.
        if (!test && mealSlot == null && !ReminderScheduler.enabled(context)) return
        val pending = goAsync()
        Thread {
            var driver: app.cash.sqldelight.db.SqlDriver? = null
            try {
                val prefs = context.getSharedPreferences("daily_reminder", 0)
                val tz = TimeZone.currentSystemDefault()
                val today = Clock.System.now().toLocalDateTime(tz).date
                val openedDriver = DriverFactory(context.applicationContext).create()
                driver = openedDriver
                val db = createDatabase(openedDriver)
                val repository = PantryRepositoryImpl(db, Clock.System, tz, Dispatchers.IO)
                val base = ShelfTable.parse(context.assets.open("shelf_table.json").bufferedReader().use { it.readText() })
                val overrides = runBlocking { repository.observeShelfOverrides().first() }
                val pantry = runBlocking { repository.observe().first() }
                val customIngredients = customIngredientsOf(pantry, base.mapTo(mutableSetOf()) { it.id })
                val ingredients = (base + customIngredients).map { it.copy(userShelfDays = overrides[it.id]) }
                val entry = ReminderPicture.entryFor(today.dayOfYear)
                val notice = if (mealSlot != null) {
                    mealNoticeFor(context, mealSlot, today, entry)
                } else {
                    val planned = planDailyNotice(
                        pantry, ingredients,
                        today, prefs.getString("last_sent", null)?.let(LocalDate::parse),
                        weekendDay = ReminderScheduler.weekendDay(context),
                        weekdayEnabled = ReminderScheduler.weekdayEnabled(context),
                    )
                    planned ?: if (test) DailyNotice(today, emptyList(), "Gợi ý bữa cơm: ${entry.titleVi}", "Món gợi ý hôm nay: ${entry.titleVi}. Bấm để xem công thức và nấu ngay nhé!") else null
                }
                val manager = context.getSystemService(NotificationManager::class.java)
                val legacy = if (Build.VERSION.SDK_INT >= 26) manager.getNotificationChannel(ReminderChannel.LEGACY_ID) else null
                val legacyImportance = legacy?.importance
                if (notice != null && ReminderChannel.shouldNotify(legacyImportance) && (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)) {
                    if (Build.VERSION.SDK_INT >= 26) {
                        // Tạo kênh mới trước, xóa kênh cũ sau: nếu bị gián đoạn giữa chừng thì kênh cũ vẫn còn và lần sau cho kết quả giống hệt.
                        val channel = NotificationChannel(ReminderChannel.ID, ReminderChannel.NAME, ReminderChannel.importanceFor(legacyImportance))
                        if (legacy != null) {
                            // Giữ âm thanh và rung người dùng đã chỉnh; legacy.sound == null nghĩa là đã chọn "Không có âm".
                            if (legacy.sound == null || legacyImportance != NotificationManager.IMPORTANCE_DEFAULT) {
                                channel.setSound(legacy.sound, legacy.audioAttributes)
                            }
                        }
                        channel.enableVibration(ReminderChannel.shouldVibrate(legacyImportance, legacy?.shouldVibrate() ?: true))
                        manager.createNotificationChannel(channel)
                        manager.deleteNotificationChannel(ReminderChannel.LEGACY_ID)
                    }
                    deliverDailyReminder(
                        // Nhắc bữa ăn không ghi mốc last_sent, để nhắc đi chợ cuối tuần vẫn gửi được trong ngày.
                        isTest = test || mealSlot != null,
                        post = {
                            ReminderNotifier.post(
                                context, notice.title, notice.body, entry.recipeId,
                                ReminderNotifier.loadPicture(context, entry.assetPath),
                            )
                        },
                        markSent = { prefs.edit().putString("last_sent", today.toString()).commit() },
                    )
                }
            } catch (e: Exception) {
                // A later scheduled reminder can retry if local data is temporarily unavailable.
                android.util.Log.w("ReminderReceiver", "Không gửi được nhắc: ${e.javaClass.simpleName} ${e.message}", e)
            } finally {
                completeReminderWork(
                    closeDriver = { driver?.close() },
                    scheduleNext = { ReminderScheduler.schedule(context) },
                    finish = { pending.finish() },
                )
            }
        }.start()
    }
}

/** Nội dung nhắc Trưa/Tối theo chế độ đã chọn; null nếu bữa đó đang tắt. */
private fun mealNoticeFor(context: Context, mealSlot: String, today: LocalDate, entry: ReminderPicture.Entry): DailyNotice? {
    val config: MealReminderConfig = parseMealReminderConfig(
        context.getSharedPreferences("meal_reminder_config", 0).getString("config", null),
    )
    val isLunch = mealSlot == ReminderScheduler.SLOT_LUNCH
    val slotEnabled = when (mealSlot) {
        ReminderScheduler.SLOT_LUNCH -> config.lunchEnabled
        ReminderScheduler.SLOT_DINNER -> config.dinnerEnabled
        else -> false
    }
    if (!slotEnabled) return null
    val mode = if (isLunch) config.lunchMode else config.dinnerMode
    return when (mode) {
        MealPreferenceMode.COOK_AT_HOME -> DailyNotice(
            today, emptyList(),
            if (isLunch) "Chuẩn bị bữa trưa nhé" else "Chuẩn bị bữa tối nhé",
            "Gợi ý hôm nay: ${entry.titleVi}. Mở app xem công thức nhé!",
        )
        MealPreferenceMode.EAT_OUT -> DailyNotice(
            today, emptyList(),
            if (isLunch) "Bữa trưa ra ngoài ăn nhé" else "Bữa tối ra ngoài ăn nhé",
            "Mở app xem gợi ý 3 quán ngon gần nhà nhé!",
        )
    }
}

class ReminderRescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) { ReminderScheduler.schedule(context) }
}
