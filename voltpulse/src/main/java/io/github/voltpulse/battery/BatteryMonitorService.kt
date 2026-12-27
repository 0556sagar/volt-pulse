package io.github.voltpulse.battery

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.work.WorkerFactory
import com.github.topjohnwu.libsu.Libsu
import com.github.topjohnwu.libsu.SuResult

class BatteryMonitorService : Service() {

    private val TAG = "BatteryMonitorService"

    override fun onCreate() {
        super.onCreate()
        Log.i(TAG, "BatteryMonitorService created")
        // Initialize root access here
        val rootResult = Libsu.checkRoot()
        Log.i(TAG, "Root check result: ${rootResult.isSuccess} / ${rootResult.message}")
    }

    override fun onStartCommand(intent: Intent, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder {
        return null
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.i(TAG, "BatteryMonitorService destroyed")
    }
}