package com.example.stepwake

import android.app.*
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.media.MediaPlayer
import android.net.Uri
import android.media.RingtoneManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat

/**
 * StepForegroundService is the core service that runs when an alarm triggers.
 * 
 * Responsibilities:
 * 1. Display a persistent notification (foreground service requirement)
 * 2. Play alarm sound in a loop
 * 3. Vibrate the device
 * 4. Listen to the device's step sensor
 * 5. Count steps toward the goal
 * 6. Stop alarm and service when goal is reached
 * 
 * Two modes:
 * - REAL MODE: Reads steps from device hardware sensor
 * - SIMULATE MODE: Steps increment automatically (for testing/debugging)
 * 
 * Flow:
 * 1. AlarmReceiver starts this service with stepGoal and simulate flag
 * 2. onCreate() initializes sensor manager
 * 3. onStartCommand() starts alarm sound, vibration, and step listening
 * 4. Step sensor triggers onSensorChanged() for each step
 * 5. We calculate steps since alarm started
 * 6. Notification updates with remaining steps
 * 7. When steps >= stepGoal, alarm stops and service ends
 */
class StepForegroundService : Service(), SensorEventListener {

    private val TAG = "StepForegroundService"
    
    // Sensor-related properties
    private lateinit var sensorManager: SensorManager
    private var stepSensor: Sensor? = null

    // Step counting properties
    private var baseline: Float = -1f  // Initial step count from sensor (used as reference)
    private var currentStepsSinceStart: Int = 0  // Steps counted since alarm started
    
    // Alarm configuration
    private var stepGoal: Int = 8  // Target number of steps to dismiss alarm
    private var simulate: Boolean = false  // Whether to use simulation mode
    private var simulatedSteps = 0  // Current step count in simulation mode
    
    // Alarm sound and vibration
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    
    // Simulation timer
    private var simulateHandler: Handler? = null

    /**
     * Called when service is created (once)
     */
    override fun onCreate() {
        super.onCreate()
        // Get the system sensor manager to access step counter
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        // Get the step counter sensor (may be null on some devices)
        stepSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    }

    /**
     * Called each time the service is started
     * This is where we initialize the alarm
     */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Extract configuration from the intent
        stepGoal = intent?.getIntExtra("stepGoal", 8) ?: 8
        simulate = intent?.getBooleanExtra("simulate", false) ?: false

        // Create and display persistent notification (required for foreground service)
        startForegroundServiceWithNotification("Initializing...", stepGoal)

        // Start playing alarm sound and vibrating
        startAlarmSoundAndVibrate()

        // Start listening to steps (either from sensor or simulation)
        if (simulate) {
            startSimulation()  // Auto-increment steps for testing
        } else {
            registerStepSensor()  // Listen to device step sensor
        }

        return START_NOT_STICKY  // Don't restart if service is killed
    }

    /**
     * Plays the alarm sound in a loop and vibrates the device
     */
    private fun startAlarmSoundAndVibrate() {
        try {
            // Get the default alarm sound (or notification sound as fallback)
            val uri: Uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            
            // Create and start the media player
            mediaPlayer = MediaPlayer.create(this, uri)
            mediaPlayer?.isLooping = true  // Loop the sound continuously
            mediaPlayer?.start()
            
            Log.d(TAG, "Alarm sound started")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play alarm sound: ${e.message}")
        }

        // Create vibrator and start vibration pattern
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        try {
            // Vibrate in pattern: wait 0ms, vibrate 500ms, wait 500ms, repeat
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // Android 8.0+: Use VibrationEffect
                val effect = VibrationEffect.createWaveform(longArrayOf(0, 500, 500), 0)
                vibrator?.vibrate(effect)
            } else {
                // Older Android versions
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 500, 500), 0)
            }
            
            Log.d(TAG, "Vibration started")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to vibrate: ${e.message}")
        }
    }

    /**
     * Starts simulation mode where steps auto-increment
     * Useful for testing without a hardware step sensor
     */
    private fun startSimulation() {
        // Create a background thread for simulation
        val thread = HandlerThread("simulate-thread")
        thread.start()
        simulateHandler = Handler(thread.looper)
        
        // Post a runnable that increments steps every 1 second
        simulateHandler?.postDelayed(object : Runnable {
            override fun run() {
                simulatedSteps++  // Increment step count
                onSimulatedStep(simulatedSteps.toFloat())  // Process the simulated step
                
                // If goal not reached, schedule next step
                if (!isGoalReached()) {
                    simulateHandler?.postDelayed(this, 1000L)  // Wait 1 second
                }
            }
        }, 1000L)  // Start first step after 1 second
        
        Log.d(TAG, "Step simulation started (1 step per second)")
    }

    /**
     * Called when a step is detected in simulation mode
     */
    private fun onSimulatedStep(value: Float) {
        // Initialize baseline on first step
        if (baseline < 0f) baseline = 0f
        
        // Calculate steps since alarm started
        val stepsSinceStart = value - baseline
        currentStepsSinceStart = stepsSinceStart.toInt()
        
        // Update notification with new step count
        updateNotification(currentStepsSinceStart)
        
        // Check if we've reached the goal
        if (isGoalReached()) {
            stopSelf()  // Stop the service (alarm ends)
        }
    }

    /**
     * Register to listen to the device's step sensor
     */
    private fun registerStepSensor() {
        stepSensor?.let {
            // Register this service as a listener for step sensor events
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
            Log.d(TAG, "Step sensor registered")
        } ?: run {
            // Sensor not available on this device
            Log.w(TAG, "Step sensor not available — use simulate mode for testing")
        }
    }

    /**
     * Called when the service is destroyed
     * Clean up all resources
     */
    override fun onDestroy() {
        super.onDestroy()
        
        // Stop simulation if running
        simulateHandler?.removeCallbacksAndMessages(null)
        
        // Stop listening to sensor
        sensorManager.unregisterListener(this)
        
        // Stop and release audio
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            Log.d(TAG, "Alarm sound stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping sound: ${e.message}")
        }
        
        // Stop vibration
        try {
            vibrator?.cancel()
            Log.d(TAG, "Vibration stopped")
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping vibration: ${e.message}")
        }
        
        // Clear the scheduled alarm from SharedPreferences
        // (so it won't be rescheduled after device reboot)
        try {
            val prefs = getSharedPreferences("stepwake_prefs", Context.MODE_PRIVATE)
            prefs.edit().remove("scheduled_time").remove("step_goal").apply()
            Log.d(TAG, "Alarm preferences cleared")
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing preferences: ${e.message}")
        }
    }

    /**
     * Not used - service doesn't support binding
     */
    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * Called when step sensor detects a step
     * This is the main step counting logic
     */
    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        
        // Get the current step count from the sensor
        val value = event.values[0]
        
        // Initialize baseline (reference point) on first step
        if (baseline < 0f) {
            baseline = value
            Log.d(TAG, "Baseline step count: $baseline")
        }
        
        // Calculate steps since alarm started (current - baseline)
        val stepsSinceStart = value - baseline
        currentStepsSinceStart = stepsSinceStart.toInt()
        
        // Update notification with new step count
        updateNotification(currentStepsSinceStart)
        
        // Log progress
        Log.d(TAG, "Steps: $currentStepsSinceStart / $stepGoal")
        
        // Check if we've reached the goal
        if (isGoalReached()) {
            Log.d(TAG, "Goal reached! Stopping alarm...")
            stopSelf()  // Stop the service (alarm ends)
        }
    }

    /**
     * Called when sensor accuracy changes (usually ignored)
     */
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    /**
     * Create and display the persistent foreground notification
     */
    private fun startForegroundServiceWithNotification(initialText: String, goal: Int) {
        // Create notification channel (required for Android 8.0+)
        val channelId = createNotificationChannel()
        
        // Create an intent that opens MainActivity when notification is tapped
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 
            0, 
            notificationIntent, 
            getPendingIntentFlags()
        )

        // Build the notification
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("StepWake — Alarm active")
            .setContentText("Walk $goal steps to stop the alarm")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentIntent(pendingIntent)
            .setOngoing(true)  // Ongoing notification (can't be dismissed by user)
            .build()

        // Start as foreground service with notification
        startForeground(101, notification)
    }

    /**
     * Update the notification with current step count
     */
    private fun updateNotification(stepsDone: Int) {
        val channelId = "stepwake_channel"
        
        // Calculate remaining steps
        val remaining = stepGoal - stepsDone
        
        // Build notification text
        val text = if (remaining > 0) {
            "$remaining steps remaining"
        } else {
            "Goal reached!"
        }
        
        // Build the updated notification
        val notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("StepWake — Alarm active")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setOngoing(true)
            .build()
        
        // Update the notification
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(101, notification)
    }

    /**
     * Check if the step goal has been reached
     */
    private fun isGoalReached(): Boolean {
        // In real mode, don't report goal reached until we have sensor data
        if (baseline < 0f && !simulate) return false
        
        // Return true if current steps >= goal
        return currentStepsSinceStart >= stepGoal
    }

    /**
     * Create notification channel (required for Android 8.0+)
     */
    private fun createNotificationChannel(): String {
        val channelId = "stepwake_channel"
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Create the channel with importance HIGH (shows as heads-up notification)
            val channel = NotificationChannel(
                channelId, 
                "StepWake alarms", 
                NotificationManager.IMPORTANCE_HIGH
            )
            channel.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            
            // Register the channel with the system
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
        
        return channelId
    }

    /**
     * Get the appropriate PendingIntent flag based on Android version
     * Android 6.0+ requires FLAG_IMMUTABLE for security
     */
    private fun getPendingIntentFlags(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_IMMUTABLE
        } else {
            0
        }
    }
}
