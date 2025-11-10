package com.example.stepwake

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * BootReceiver handles the BOOT_COMPLETED broadcast.
 * 
 * When the device restarts, Android sends a BOOT_COMPLETED broadcast.
 * This receiver catches that broadcast and reschedules any alarms that were
 * previously set but are still in the future.
 * 
 * Flow:
 * 1. Device is powered off
 * 2. Device is powered back on
 * 3. Android system sends BOOT_COMPLETED broadcast
 * 4. BootReceiver.onReceive() is called
 * 5. We check if there's a scheduled alarm in SharedPreferences
 * 6. If yes and it's in the future, we reschedule it
 */
class BootReceiver : BroadcastReceiver() {
    
    /**
     * Called when device finishes booting
     * @param context Android context
     * @param intent Should have action Intent.ACTION_BOOT_COMPLETED
     */
    override fun onReceive(context: Context, intent: Intent) {
        // Only handle boot completed broadcasts
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        // Retrieve saved alarm data from SharedPreferences
        val prefs = context.getSharedPreferences("stepwake_prefs", Context.MODE_PRIVATE)
        val scheduledTime = prefs.getLong("scheduled_time", 0L)
        val stepGoal = prefs.getInt("step_goal", 8)
        
        // If scheduled time is in the past or not set, there's nothing to reschedule
        if (scheduledTime <= System.currentTimeMillis()) {
            return
        }

        // Get the system AlarmManager service
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        // Create an intent for AlarmReceiver (same as MainActivity does)
        val alarmIntent = Intent(context, AlarmReceiver::class.java)
        alarmIntent.putExtra("stepGoal", stepGoal)
        
        // Create a PendingIntent to broadcast
        val pending = PendingIntent.getBroadcast(
            context,
            1001,  // Request code - must match MainActivity
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or getImmutableFlag()
        )

        // Reschedule the alarm using the saved trigger time
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            // Android 6.0+: setExactAndAllowWhileIdle for more precision
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, scheduledTime, pending)
        } else {
            // Older Android versions
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, scheduledTime, pending)
        }
    }

    /**
     * Returns the appropriate PendingIntent flag based on Android version
     * Android 6.0+ requires FLAG_IMMUTABLE for security
     */
    private fun getImmutableFlag(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_IMMUTABLE
        } else {
            0
        }
    }
}
