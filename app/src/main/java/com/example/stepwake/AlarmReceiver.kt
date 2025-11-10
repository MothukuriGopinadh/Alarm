package com.example.stepwake

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * AlarmReceiver is a BroadcastReceiver that triggers when the alarm time arrives.
 * 
 * When AlarmManager fires the scheduled alarm, this receiver is called.
 * It then starts the StepForegroundService with the step goal from the alarm.
 * 
 * Flow:
 * 1. User schedules alarm via MainActivity
 * 2. AlarmManager waits until alarm time
 * 3. AlarmManager sends broadcast to AlarmReceiver
 * 4. AlarmReceiver.onReceive() is called
 * 5. This method starts StepForegroundService
 * 6. Service plays alarm sound and counts steps
 */
class AlarmReceiver : BroadcastReceiver() {
    
    /**
     * Called when the alarm broadcast is received from AlarmManager
     * @param context Android context
     * @param intent Contains extra data (stepGoal passed from MainActivity)
     */
    override fun onReceive(context: Context, intent: Intent) {
        // Extract the step goal from the alarm intent
        // Default to 8 steps if not found
        val stepGoal = intent.getIntExtra("stepGoal", 8)
        
        // Create a new intent to start the foreground service
        val serviceIntent = Intent(context, StepForegroundService::class.java)
        
        // Pass the step goal to the service
        serviceIntent.putExtra("stepGoal", stepGoal)
        
        // Tell the service we're in normal mode (not simulation)
        serviceIntent.putExtra("simulate", false)
        
        // Start the service (use startForegroundService for Android 8.0+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(serviceIntent)
        } else {
            context.startService(serviceIntent)
        }
    }
}
