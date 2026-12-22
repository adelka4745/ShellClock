package com.sova.shellclock

import android.Manifest
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.content.ContextCompat

// Исполнение команд ИИ на устройстве: приложения, камера, фонарик, громкость, медиа, питание.
// Обычное приложение без root не может выключить телефон, поэтому команды питания ведут
// в системный экран или объясняют ограничение — никогда не имитируют успех.

sealed interface DeviceResult {
    data class Done(val message: String) : DeviceResult
    data class NeedPermission(val permission: String, val message: String) : DeviceResult
    data class Unavailable(val message: String) : DeviceResult
}

private fun audioManager(context: Context): AudioManager =
    context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

// Перевод для кода вне Compose: tr() — composable, а здесь нужен обычный вызов
fun trStatic(context: Context, ruText: String): String {
    val lang = resolveAppLanguage(
        context.getSharedPreferences("shellclock_prefs", Context.MODE_PRIVATE).getString("app_language", "ru")
    )
    return translationsFor(lang)[ruText] ?: ruText
}

class DeviceAgent(private val context: Context) {

    private var torchOn = false

    fun flashlight(action: AiDeviceAction): DeviceResult {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val cameraId = manager.cameraIdList.firstOrNull() ?: return DeviceResult.Unavailable(trStatic(context, "Фонарик недоступен"))
        val target = when (action) {
            AiDeviceAction.FLASHLIGHT_ON -> true
            AiDeviceAction.FLASHLIGHT_OFF -> false
            else -> !torchOn
        }
        return try {
            manager.setTorchMode(cameraId, target)
            torchOn = target
            DeviceResult.Done(trStatic(context, if (target) "Фонарик включён" else "Фонарик выключен"))
        } catch (e: Exception) {
            DeviceResult.Unavailable(trStatic(context, "Не удалось переключить фонарик"))
        }
    }

    fun volume(action: AiDeviceAction): DeviceResult {
        val audio = audioManager(context)
        return try {
            when (action) {
                AiDeviceAction.VOLUME_MUTE -> {
                    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI)
                    DeviceResult.Done(trStatic(context, "Звук выключен"))
                }
                AiDeviceAction.VOLUME_UP -> {
                    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
                    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                    DeviceResult.Done(trStatic(context, "Громкость увеличена"))
                }
                else -> {
                    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_UNMUTE, 0)
                    audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                    DeviceResult.Done(trStatic(context, "Громкость уменьшена"))
                }
            }
        } catch (e: Exception) {
            DeviceResult.Unavailable(trStatic(context, "Не удалось изменить громкость"))
        }
    }

    // Кнопки медиа уходят в AudioManager: работают, когда играет музыка в другом приложении
    fun mediaKey(action: AiDeviceAction): DeviceResult {
        val keyCode = when (action) {
            AiDeviceAction.NEXT_TRACK -> KeyEvent.KEYCODE_MEDIA_NEXT
            AiDeviceAction.PREV_TRACK -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        }
        val audio = audioManager(context)
        return try {
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            DeviceResult.Done(trStatic(context, "Готово"))
        } catch (e: Exception) {
            DeviceResult.Unavailable(trStatic(context, "Плеер не отвечает"))
        }
    }

    fun camera(video: Boolean): DeviceResult {
        val failure = trStatic(context, "Не найдено приложение камеры")
        // Открываем полноценное приложение камеры, а не одноразовый съёмщик фото/видео
        val fullIntent = Intent(
            if (video) MediaStore.INTENT_ACTION_VIDEO_CAMERA else MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA
        )
        if (fullIntent.resolveActivity(context.packageManager) != null) return launch(fullIntent, failure)
        val fallback = Intent(if (video) MediaStore.ACTION_VIDEO_CAPTURE else MediaStore.ACTION_IMAGE_CAPTURE)
        if (fallback.resolveActivity(context.packageManager) != null) return launch(fallback, failure)
        return DeviceResult.Unavailable(failure)
    }

    fun openApp(intent: AiIntent.OpenApp): DeviceResult {
        val byPackage = intent.packageHint?.let { hint ->
            context.packageManager.getLaunchIntentForPackage(hint)
        }
        if (byPackage != null) return start(byPackage, trStatic(context, "Открываю: ") + intent.query)

        // Пакета нет — ищем среди установленных приложений по названию
        val found = findLaunchableApp(intent.query)
        if (found != null) return start(found.first, trStatic(context, "Открываю: ") + found.second)

        // Совсем не нашли — открываем магазин по запросу, чтобы пользователь не остался в тупике
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=" + Uri.encode(intent.query)))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(market)
            DeviceResult.Unavailable(trStatic(context, "Приложение не установлено — открыл магазин"))
        } catch (e: Exception) {
            DeviceResult.Unavailable(trStatic(context, "Приложение не найдено: ") + intent.query)
        }
    }

    // Возвращает intent запуска и человекочитаемое имя найденного приложения
    private fun findLaunchableApp(query: String): Pair<Intent, String>? {
        val packageManager = context.packageManager
        val needle = query.lowercase().replace(" ", "")
        val apps = packageManager.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0
        )
        val best = apps
            .map { it.activityInfo.packageName to it.loadLabel(packageManager).toString() }
            .filter { it.first != context.packageName }
            .map { (pkg, label) ->
                val haystacks = listOf(label.lowercase(), pkg.lowercase())
                val score = when {
                    haystacks.any { it == needle } -> 3
                    haystacks.any { it.startsWith(needle) } -> 2
                    haystacks.any { it.contains(needle) } -> 1
                    else -> 0
                }
                Triple(pkg, label, score)
            }
            .filter { it.third > 0 }
            .maxByOrNull { it.third }
            ?: return null
        val intent = packageManager.getLaunchIntentForPackage(best.first) ?: return null
        return intent to best.second
    }

    fun openSettings(target: String): DeviceResult {
        val intent = when (target) {
            "wifi" -> Intent(Settings.ACTION_WIFI_SETTINGS)
            "bluetooth" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
            "airplane" -> Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS)
            "dnd" -> Intent("android.settings.ZEN_MODE_SETTINGS")
            else -> Intent(Settings.ACTION_SETTINGS)
        }
        return launch(intent, trStatic(context, "Не удалось открыть настройки"))
    }

    fun powerMenu(): DeviceResult {
        // Без root/ADB обычное приложение не выключает телефон и не вызывает меню питания
        // (доступно только системным подписью). Честно объясняем это вместо имитации успеха.
        return DeviceResult.Unavailable(
            trStatic(context, "Обычное приложение не может выключить телефон без системных прав. Откройте меню питания долгим нажатием кнопки питания.")
        )
    }

    fun lockScreen(): DeviceResult {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as android.app.admin.DevicePolicyManager
        if (dpm.isAdminActive(DeviceAdminReceiverCompat.component(context))) {
            return try {
                dpm.lockNow()
                DeviceResult.Done(trStatic(context, "Экран заблокирован"))
            } catch (e: Exception) {
                DeviceResult.Unavailable(trStatic(context, "Не удалось заблокировать экран"))
            }
        }
        return DeviceResult.NeedPermission(
            DeviceAdminReceiverCompat.ADMIN_ACTION,
            trStatic(context, "Чтобы блокировать экран, разрешите ShellClock права администратора устройства")
        )
    }

    fun screenshot(): DeviceResult = DeviceResult.Unavailable(
        trStatic(context, "Снимок экрана делает только сама система: зажмите «Питание» и «Громкость вниз».")
    )

    fun rotate(): DeviceResult = DeviceResult.Unavailable(
        trStatic(context, "Ориентацию на Android 12+ можно включить только в системных настройках.")
    )

    fun openNotificationsOrCopy(text: String): DeviceResult {
        val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        manager.setPrimaryClip(ClipData.newPlainText("ShellClock", text))
        return DeviceResult.Done(trStatic(context, "Скопировано в буфер"))
    }

    fun notificationPolicy(): NotificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private fun launch(intent: Intent, failure: String): DeviceResult = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        DeviceResult.Done(trStatic(context, "Открываю..."))
    } catch (e: Exception) {
        DeviceResult.Unavailable(failure)
    }

    private fun start(intent: Intent, message: String): DeviceResult = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        DeviceResult.Done(message)
    } catch (e: Exception) {
        DeviceResult.Unavailable(trStatic(context, "Не удалось запустить приложение"))
    }

    companion object {
        // Единая точка входа для UI: возвращает результат словами
        fun execute(context: Context, agent: DeviceAgent, intent: AiIntent): DeviceResult? = when (intent) {
            is AiIntent.OpenApp -> agent.openApp(intent)
            is AiIntent.DeviceAction -> when (intent.action) {
                AiDeviceAction.FLASHLIGHT_ON, AiDeviceAction.FLASHLIGHT_OFF, AiDeviceAction.FLASHLIGHT_TOGGLE ->
                    agent.flashlight(intent.action)
                AiDeviceAction.VOLUME_UP, AiDeviceAction.VOLUME_DOWN, AiDeviceAction.VOLUME_MUTE ->
                    agent.volume(intent.action)
                AiDeviceAction.PLAY_PAUSE, AiDeviceAction.NEXT_TRACK, AiDeviceAction.PREV_TRACK ->
                    agent.mediaKey(intent.action)
                AiDeviceAction.OPEN_CAMERA_PHOTO -> agent.camera(video = false)
                AiDeviceAction.OPEN_CAMERA_VIDEO -> agent.camera(video = true)
                AiDeviceAction.SCREENSHOT -> agent.screenshot()
                AiDeviceAction.ROTATE_SCREEN -> agent.rotate()
                AiDeviceAction.OPEN_WIFI -> agent.openSettings("wifi")
                AiDeviceAction.OPEN_BLUETOOTH -> agent.openSettings("bluetooth")
                AiDeviceAction.OPEN_AIRPLANE -> agent.openSettings("airplane")
                AiDeviceAction.OPEN_SETTINGS, AiDeviceAction.DND_ON, AiDeviceAction.DND_OFF -> agent.openSettings("dnd")
                AiDeviceAction.POWER_MENU -> agent.powerMenu()
                AiDeviceAction.LOCK_SCREEN -> agent.lockScreen()
            }
            else -> null
        }

        fun hasCameraPermission(context: Context): Boolean =
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }
}
