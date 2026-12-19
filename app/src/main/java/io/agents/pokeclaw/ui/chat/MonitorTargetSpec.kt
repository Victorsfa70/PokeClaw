// Copyright 2026 PokeClaw (agents.io). All rights reserved.
// Licensed under the Apache License, Version 2.0.

package io.agents.pokeclaw.ui.chat

data class MonitorTargetSpec(
    val label: String,
    val app: String,
    val tone: String = "Casual",
) {
    val displayLabel: String
        get() = "$label · $app"

    companion object {
        val supportedApps = listOf("WhatsApp", "Telegram", "Messages", "LINE", "WeChat")
    }
}

object MonitorTargetParser {
    fun fromTaskText(text: String): MonitorTargetSpec? {
        val app = extractApp(text)
        val label = extractLabel(text)
        if (label.isEmpty()) {
            return null
        }
        return MonitorTargetSpec(label = label, app = app)
    }

    private fun extractApp(text: String): String {
        val lower = text.lowercase()
        return when {
            Regex("""\btelegram\b""").containsMatchIn(lower) -> "Telegram"
            Regex("""\bwe\s*chat\b""").containsMatchIn(lower) -> "WeChat"
            Regex("""\bline\b""").containsMatchIn(lower) -> "LINE"
            Regex("""\b(mensagens?|messages|google messages|sms)\b""").containsMatchIn(lower) -> "Messages"
            else -> "WhatsApp"
        }
    }

    private fun extractLabel(text: String): String {
        var cleaned = text
        val removeWords = listOf(
            "resposta automática", "resposta automatica", "auto-reply", "auto reply", "autoreply",
            "no google messages", "nas mensagens", "no messages", "on google messages",
            "pelo whatsapp", "pela whatsapp", "no whatsapp", "na whatsapp", "via whatsapp", "on whatsapp",
            "pelo telegram", "no telegram", "via telegram", "on telegram",
            "pelo wechat", "no wechat", "via wechat", "on wechat",
            "pelo line", "no line", "via line", "on line",
            "por sms", "via sms", "on sms",
            "monitoring", "monitoramento", "monitor", "monitorar", "monitore", "monitora",
            "acompanhar", "acompanhe", "acompanha", "vigiar", "vigie", "vigia",
            "watching", "watch", "messages", "message", "mensagens", "mensagem",
            "please", "can you", "help me", "start", "enable", "begin",
            "minhas", "minha", "meus", "meu"
        )
        for (word in removeWords.sortedByDescending { it.length }) {
            cleaned = cleaned.replace(Regex("""\b${Regex.escape(word)}\b""", RegexOption.IGNORE_CASE), " ")
        }
        return cleaned
            .replace(Regex("[,;:]+"), " ")
            .replace(Regex("\\s+"), " ")
            .replace(Regex("""(?i)^\s*(?:(?:para|pra|from|for|de|do|da|ao|aos|minhas|minha|meus|meu|a|o|as|os|um|uma)\s+)+"""), "")
            .trim(' ', '.', '!', '?', ':', ';')
    }
}
