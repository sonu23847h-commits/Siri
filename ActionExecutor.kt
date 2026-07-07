package com.example.voiceassistant

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.telephony.SmsManager
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Executes Commands produced by CommandProcessor.
 * Each function checks the permission it needs before acting; MainActivity
 * is responsible for having already requested those permissions.
 */
class ActionExecutor(private val context: Context) {

    fun execute(command: Command): String {
        return when (command) {
            is Command.Call -> makeCall(command.name)
            is Command.Text -> sendText(command.name, command.message)
            is Command.OpenApp -> openApp(command.appName)
            is Command.SetAlarm -> setAlarm(command.hour, command.minute)
            is Command.SetTimer -> setTimer(command.seconds)
            is Command.WebSearch -> webSearch(command.query)
            Command.Unknown -> "Sorry, I didn't understand that command."
        }
    }

    private fun hasPermission(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    // --- Calls ---
    private fun makeCall(contactName: String): String {
        if (!hasPermission(Manifest.permission.CALL_PHONE)) {
            return "I need Phone permission to make calls."
        }
        val number = lookupContactNumber(contactName)
            ?: return "I couldn't find a contact named $contactName."

        val intent = Intent(Intent.ACTION_CALL).apply {
            data = Uri.parse("tel:$number")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
        return "Calling $contactName..."
    }

    // --- SMS ---
    private fun sendText(contactName: String, message: String): String {
        if (!hasPermission(Manifest.permission.SEND_SMS)) {
            return "I need SMS permission to send texts."
        }
        val number = lookupContactNumber(contactName)
            ?: return "I couldn't find a contact named $contactName."

        return try {
            val smsManager = SmsManager.getDefault()
            smsManager.sendTextMessage(number, null, message, null, null)
            "Texted $contactName: \"$message\""
        } catch (e: Exception) {
            "Failed to send text: ${e.message}"
        }
    }

    // --- Contacts lookup ---
    private fun lookupContactNumber(name: String): String? {
        if (!hasPermission(Manifest.permission.READ_CONTACTS)) return null

        val resolver = context.contentResolver
        val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
        )
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
        val selectionArgs = arrayOf("%$name%")

        resolver.query(uri, projection, selection, selectionArgs, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val numberIndex = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                return cursor.getString(numberIndex)
            }
        }
        return null
    }

    // --- Open apps ---
    private fun openApp(appName: String): String {
        val pm = context.packageManager
        val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)

        val match = installedApps.find {
            pm.getApplicationLabel(it).toString().contains(appName, ignoreCase = true)
        }

        return if (match != null) {
            val launchIntent = pm.getLaunchIntentForPackage(match.packageName)
            if (launchIntent != null) {
                context.startActivity(launchIntent)
                "Opening ${pm.getApplicationLabel(match)}"
            } else {
                "Found $appName but couldn't launch it."
            }
        } else {
            "I couldn't find an app called $appName."
        }
    }

    // --- Alarms (uses system Clock app, no special permission needed) ---
    private fun setAlarm(hour: Int, minute: Int): String {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            "Alarm set for %02d:%02d".format(hour, minute)
        } else {
            "No clock app found to set the alarm."
        }
    }

    // --- Timers ---
    private fun setTimer(seconds: Int): String {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            "Timer set for $seconds seconds"
        } else {
            "No clock app found to set the timer."
        }
    }

    // --- Web search ---
    private fun webSearch(query: String): String {
        val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra("query", query)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
            "Searching for $query"
        } else {
            // fallback to a browser search
            val browserIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
            ).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK }
            context.startActivity(browserIntent)
            "Searching the web for $query"
        }
    }
}
