package com.sova.shellclock

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context

// Администратор устройства нужен только для блокировки экрана по команде ИИ.
// Права запрашиваются явно и всегда отзываются пользователем в системных настройках.
class DeviceAdminReceiverCompat : DeviceAdminReceiver() {
    companion object {
        const val ADMIN_ACTION = "com.sova.shellclock.LOCK_SCREEN_PERMISSION"

        fun component(context: Context): ComponentName = ComponentName(context, DeviceAdminReceiverCompat::class.java)

        fun isActive(context: Context): Boolean {
            val manager = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            return manager.isAdminActive(component(context))
        }
    }
}
