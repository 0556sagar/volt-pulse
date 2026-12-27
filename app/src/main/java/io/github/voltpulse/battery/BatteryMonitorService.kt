package io.github.voltpulse.battery

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import com.topjohnwu.superuser.Shell

class BatteryMonitorService : Service() {

    private val tag = "BatteryMonitorService"

    override fun onCreate() {
        super.onCreate()
        Log.i(tag, "BatteryMonitorService created")
        val isRoot = try {
            Shell.getShell().isRoot
        } catch (e: Exception) {
            false
        }
        Log.i(tag, "Root check result: $isRoot")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.i(tag, "BatteryMonitorService destroyed")
    }
}
