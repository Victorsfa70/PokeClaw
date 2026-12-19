// Copyright 2026 PokeClaw (agents.io). All rights reserved.
// Licensed under the Apache License, Version 2.0.

package io.agents.pokeclaw.agent

import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import io.agents.pokeclaw.utils.XLog

/**
 * Tier 1: Deterministic task parser.
 * Matches user input against regex patterns to resolve tasks that can be
 * handled with a direct Android intent — zero LLM calls.
 *
 * Tier 1 deterministic parser with regex patterns.
 * Handles ~30% of tasks with 0 LLM calls, < 1 second.
 */
object TaskParser {

    private const val TAG = "TaskParser"

    data class ParseResult(
        val action: String,
        val intent: Intent?,
        val toolName: String? = null,
        val toolParams: Map<String, Any>? = null,
        val description: String = ""
    )

    /**
     * Try to parse a task into a direct action.
     * Returns null if no pattern matches (falls through to Tier 2).
     */
    fun parse(task: String, installedPackages: List<String> = emptyList()): ParseResult? {
        val lower = task.lowercase().trim()

        return matchCall(lower, task)
            ?: matchSms(lower, task)
            ?: matchSendMessage(lower, task)
            ?: matchAlarm(lower, task)
            ?: matchTimer(lower, task)
            ?: matchScreenshot(lower)
            ?: matchBackHome(lower)
            ?: matchOpenUrl(lower, task)
            ?: matchOpenSettings(lower)
            ?: matchOpenApp(lower, task, installedPackages)
    }

    // ==================== Pattern Matchers ====================

    private val CALL_PATTERN = Regex(
        """(?:call|phone|ring|dial|ligar|ligue|liga|telefonar|telefone|chamar|chame|faça\s+uma\s+ligação\s+para|fazer\s+uma\s+ligação\s+para|打電話|打畀|致電)\s+(.+)""", RegexOption.IGNORE_CASE
    )

    private fun matchCall(lower: String, original: String): ParseResult? {
        val match = CALL_PATTERN.find(lower) ?: return null
        val target = match.groupValues[1].trim()
        // Check if target looks like a phone number
        val numberMatch = Regex("""[\d\s\-+()]{7,}""").find(target)
        return if (numberMatch != null) {
            val number = numberMatch.value.replace(Regex("""[\s\-()]"""), "")
            ParseResult(
                action = "call",
                intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")),
                description = "Ligando para $number"
            )
        } else {
            // Contact name — fall through to agent loop which can open Phone,
            // search for the contact, and dial. "call" is in looksLikeTask
            // so agent loop will get screen context.
            null
        }
    }

    private val SEND_MESSAGE_PATTERN = Regex(
        """(?:send|message|text|enviar|envie|manda|mande|mandar)\s+(.+?)\s+(?:to|para|pra)\s+(.+?)(?:\s+(?:on|no|na|pelo|pela)\s+([\p{L}\p{N} ._-]+))?$""",
        RegexOption.IGNORE_CASE
    )

    private fun matchSendMessage(lower: String, original: String): ParseResult? {
        if (lower.contains("email")) return null
        val match = SEND_MESSAGE_PATTERN.find(original.trim()) ?: return null
        val message = match.groupValues[1].trim().trim('"', '\'')
        val contact = match.groupValues[2].trim().trim('"', '\'')
        val app = canonicalMessagingApp(match.groupValues.getOrNull(3))

        if (message.isBlank() || contact.isBlank()) return null
        if (contact.contains("@")) return null

        val messageLower = message.lowercase().trim()
        if (messageLower in setOf("mensagem", "uma mensagem", "texto", "um texto", "uma mensagem de texto")) return null
        val contextual = setOf("that", "this", "it", "them", "above", "summary", "token", "isso", "aquilo", "acima", "resumo")
        val messageTokens = messageLower.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (messageTokens.any { it in contextual }) return null

        return ParseResult(
            action = "send_message",
            intent = null,
            toolName = "send_message",
            toolParams = mapOf(
                "contact" to contact,
                "message" to message,
                "app" to app,
            ),
            description = "Enviando '$message' para $contact pelo $app"
        )
    }

    private fun canonicalMessagingApp(raw: String?): String {
        val value = raw?.trim().orEmpty()
        if (value.isBlank()) return "WhatsApp"
        return when (value.lowercase()) {
            "wa", "whatsapp", "whats app" -> "WhatsApp"
            "telegram", "tg" -> "Telegram"
            "sms", "message", "messages", "mensagens", "android messages", "google messages" -> "Messages"
            else -> value
        }
    }

    private val SMS_PATTERN = Regex(
        """(?:sms|text|message|mensagem\s+de\s+texto|enviar\s+sms|envie\s+sms|manda(?:r)?\s+sms|mande\s+sms|send.*(?:sms|text)|發短訊|發信息)\s+(?:(?:to|para|pra)\s+)?(.+)""", RegexOption.IGNORE_CASE
    )

    private fun matchSms(lower: String, original: String): ParseResult? {
        val match = SMS_PATTERN.find(lower) ?: return null
        val target = match.groupValues[1].trim()
        val numberMatch = Regex("""[\d\s\-+()]{7,}""").find(target)
        return if (numberMatch != null) {
            val number = numberMatch.value.replace(Regex("""[\s\-()]"""), "")
            ParseResult(
                action = "sms",
                intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")),
                description = "Abrindo SMS para $number"
            )
        } else null
    }

    private val ALARM_PATTERN = Regex(
        """(?:(?:set|create|definir|defina|criar|crie|colocar|coloque)\s+)?(?:an?\s+|um\s+)?(?:alarm|alarme|despertador|鬧鐘|叫醒|wake\s*(?:me\s*)?up)\s*(?:(?:at|for|às?|as|para|em)\s*(?:as?\s+)?)?(\d{1,2})[:\s]?(\d{2})?\s*(am|pm)?""",
        RegexOption.IGNORE_CASE
    )

    private fun matchAlarm(lower: String, original: String): ParseResult? {
        val match = ALARM_PATTERN.find(lower) ?: return null
        var hour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = match.groupValues[2].toIntOrNull() ?: 0
        val ampm = match.groupValues[3].lowercase()
        if (ampm == "pm" && hour < 12) hour += 12
        if (ampm == "am" && hour == 12) hour = 0

        return ParseResult(
            action = "alarm",
            intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            },
            description = "Definindo alarme para ${String.format("%02d:%02d", hour, minute)}"
        )
    }

    private val TIMER_PATTERN = Regex(
        """(?:(?:set|start|definir|defina|iniciar|inicie|criar|crie|colocar|coloque)\s+)?(?:um\s+)?(?:timer|temporizador|cronômetro|cronometro|contagem\s+regressiva|countdown|計時)\s*(?:(?:for|de|por|para)\s*)?(\d+)\s*(seconds?|secs?|minutes?|mins?|hours?|hrs?|segundos?|minutos?|horas?|s|m|h)""",
        RegexOption.IGNORE_CASE
    )

    private fun matchTimer(lower: String, original: String): ParseResult? {
        val match = TIMER_PATTERN.find(lower) ?: return null
        val amount = match.groupValues[1].toIntOrNull() ?: return null
        val unit = match.groupValues[2].lowercase()
        val seconds = when {
            unit.startsWith("h") -> amount * 3600
            unit.startsWith("m") -> amount * 60
            else -> amount
        }

        return ParseResult(
            action = "timer",
            intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            },
            description = "Definindo temporizador de $amount ${match.groupValues[2]}"
        )
    }

    private fun matchScreenshot(lower: String): ParseResult? {
        if (!lower.contains("screenshot") && !lower.contains("screencap") &&
            !lower.contains("captura de tela") && !lower.contains("capturar tela") &&
            !lower.contains("tirar print") && !lower.contains("tira print") && !lower.contains("tirar um print") && !lower.contains("capturar a tela") && !lower.contains("print da tela") && lower != "print" &&
            !lower.contains("截圖") && !lower.contains("影相")) return null
        return ParseResult(
            action = "screenshot",
            intent = null,
            toolName = "take_screenshot",
            toolParams = emptyMap(),
            description = "Capturando a tela"
        )
    }

    private fun matchBackHome(lower: String): ParseResult? {
        return when {
            lower == "go back" || lower == "back" || lower == "voltar" || lower == "volte" || lower == "retornar" || lower == "返回" ->
                ParseResult("back", null, "system_key", mapOf("key" to "back"), "Voltando")
            lower == "go home" || lower == "home" || lower == "início" || lower == "inicio" || lower == "tela inicial" || lower == "ir para o início" || lower == "ir para a tela inicial" || lower == "voltar para a tela inicial" || lower == "voltar para tela inicial" || lower == "返回主頁" ->
                ParseResult("home", null, "system_key", mapOf("key" to "home"), "Indo para a tela inicial")
            else -> null
        }
    }

    private val URL_PATTERN = Regex(
        """(?:open|go\s*to|visit|navigate\s*to|abrir|abra|abre|acesse|visite|navegue\s+para|打開)\s+(https?://\S+)""", RegexOption.IGNORE_CASE
    )

    private fun matchOpenUrl(lower: String, original: String): ParseResult? {
        val match = URL_PATTERN.find(original) ?: return null
        val url = match.groupValues[1].trim()
        return ParseResult(
            action = "open_url",
            intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)),
            description = "Abrindo $url"
        )
    }

    private val SETTINGS_KEYWORDS = mapOf(
        "wifi" to "android.settings.WIFI_SETTINGS",
        "wi-fi" to "android.settings.WIFI_SETTINGS",
        "bluetooth" to "android.settings.BLUETOOTH_SETTINGS",
        "display" to "android.settings.DISPLAY_SETTINGS",
        "tela" to "android.settings.DISPLAY_SETTINGS",
        "brightness" to "android.settings.DISPLAY_SETTINGS",
        "brilho" to "android.settings.DISPLAY_SETTINGS",
        "sound" to "android.settings.SOUND_SETTINGS",
        "som" to "android.settings.SOUND_SETTINGS",
        "volume" to "android.settings.SOUND_SETTINGS",
        "battery" to "android.intent.action.POWER_USAGE_SUMMARY",
        "bateria" to "android.intent.action.POWER_USAGE_SUMMARY",
        "storage" to "android.settings.INTERNAL_STORAGE_SETTINGS",
        "armazenamento" to "android.settings.INTERNAL_STORAGE_SETTINGS",
        "location" to "android.settings.LOCATION_SOURCE_SETTINGS",
        "localização" to "android.settings.LOCATION_SOURCE_SETTINGS",
        "localizacao" to "android.settings.LOCATION_SOURCE_SETTINGS",
        "airplane" to "android.settings.AIRPLANE_MODE_SETTINGS",
        "modo avião" to "android.settings.AIRPLANE_MODE_SETTINGS",
        "modo aviao" to "android.settings.AIRPLANE_MODE_SETTINGS",
        "notification" to "android.settings.APP_NOTIFICATION_SETTINGS",
        "notificação" to "android.settings.APP_NOTIFICATION_SETTINGS",
        "notificações" to "android.settings.APP_NOTIFICATION_SETTINGS",
        "accessibility" to "android.settings.ACCESSIBILITY_SETTINGS",
        "acessibilidade" to "android.settings.ACCESSIBILITY_SETTINGS",
    )

    private fun matchOpenSettings(lower: String): ParseResult? {
        if (!lower.contains("settings") && !lower.contains("configuração") && !lower.contains("configuracao") && !lower.contains("configurações") && !lower.contains("configuracoes") && !lower.contains("設定")) return null

        // Check for specific settings keywords
        for ((keyword, action) in SETTINGS_KEYWORDS) {
            if (lower.contains(keyword)) {
                return ParseResult(
                    action = "open_settings",
                    intent = Intent(action),
                    description = "Abrindo configurações de $keyword"
                )
            }
        }

        // Generic "open settings"
        if (lower.matches(Regex(".*(?:open|go to|abrir|abra|abre|ir para|vá para|va para|打開)\\s*(?:(?:the|as?|os?)\\s*)?(?:settings|configurações|configuracoes|configuração|configuracao).*"))) {
            return ParseResult(
                action = "open_settings",
                intent = Intent(android.provider.Settings.ACTION_SETTINGS),
                description = "Abrindo Configurações"
            )
        }

        return null
    }

    private val OPEN_APP_PATTERN = Regex(
        """(?:open|launch|start|abrir|abra|abre|iniciar|inicie|打開|開)\s+(?:(?:the|o|a|um|uma)\s+)?(?:(?:app|aplicativo)\s+)?(.+?)(?:\s+(?:app|aplicativo))?$""", RegexOption.IGNORE_CASE
    )

    private fun matchOpenApp(lower: String, original: String, installedPackages: List<String>): ParseResult? {
        val match = OPEN_APP_PATTERN.find(lower) ?: return null
        val appName = match.groupValues[1].trim()

        // Don't match if the task has more complexity (e.g., "open YouTube and search for cats")
        if (lower.contains(" and ") || lower.contains(" then ") || lower.contains(" e ") || lower.contains(" depois ") || lower.contains(" em seguida ") || lower.contains("，然後")) return null

        return ParseResult(
            action = "open_app",
            intent = null,
            toolName = "open_app",
            toolParams = mapOf("app_name" to appName),
            description = "Abrindo $appName"
        )
    }
}
