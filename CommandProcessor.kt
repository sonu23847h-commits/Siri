package com.example.voiceassistant

/**
 * Very small rule-based NLU. Takes lowercase recognized speech and
 * returns a Command describing what to do. This is intentionally simple
 * (keyword + regex matching) so it's easy to extend — swap this class out
 * for a real NLU engine (or an LLM call) later without touching the rest
 * of the app.
 */
sealed class Command {
    data class Call(val name: String) : Command()
    data class Text(val name: String, val message: String) : Command()
    data class OpenApp(val appName: String) : Command()
    data class SetAlarm(val hour: Int, val minute: Int) : Command()
    data class SetTimer(val seconds: Int) : Command()
    data class WebSearch(val query: String) : Command()
    object Unknown : Command()
}

object CommandProcessor {

    fun parse(rawText: String): Command {
        val text = rawText.trim().lowercase()

        // "call John" / "phone John" / "dial John"
        Regex("(?:call|phone|dial)\\s+(.+)").find(text)?.let {
            return Command.Call(it.groupValues[1].trim())
        }

        // "text John saying I'm on my way" / "send a message to John I'm late"
        Regex("(?:text|message|send (?:a )?(?:text|message) to)\\s+([a-z ]+?)\\s+(?:saying|that|to say)\\s+(.+)")
            .find(text)?.let {
                return Command.Text(it.groupValues[1].trim(), it.groupValues[2].trim())
            }

        // "open camera" / "launch spotify" / "start whatsapp"
        Regex("(?:open|launch|start)\\s+(.+)").find(text)?.let {
            return Command.OpenApp(it.groupValues[1].trim())
        }

        // "set an alarm for 7 30" / "set alarm for 7:30 am" / "wake me up at 6"
        Regex("(?:set (?:an |a )?alarm for|wake me up at)\\s+(\\d{1,2})(?::| )?(\\d{2})?\\s*(am|pm)?")
            .find(text)?.let {
                var hour = it.groupValues[1].toInt()
                val minute = it.groupValues[2].toIntOrNull() ?: 0
                val meridiem = it.groupValues[3]
                if (meridiem == "pm" && hour < 12) hour += 12
                if (meridiem == "am" && hour == 12) hour = 0
                return Command.SetAlarm(hour, minute)
            }

        // "set a timer for 5 minutes" / "timer for 30 seconds"
        Regex("(?:set (?:a )?timer for|timer for)\\s+(\\d+)\\s*(minute|minutes|second|seconds|min|sec)")
            .find(text)?.let {
                val amount = it.groupValues[1].toInt()
                val unit = it.groupValues[2]
                val seconds = if (unit.startsWith("min")) amount * 60 else amount
                return Command.SetTimer(seconds)
            }

        // "search for best pizza near me" / "search best pizza"
        Regex("(?:search(?: for)?|google)\\s+(.+)").find(text)?.let {
            return Command.WebSearch(it.groupValues[1].trim())
        }

        return Command.Unknown
    }
}
