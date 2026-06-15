package com.example.data.util

import android.util.Base64
import com.example.data.model.VPNServer
import org.json.JSONObject
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

object ConfigParser {

    /**
     * Decode base64 subscription content or direct link
     */
    fun parseSubscription(content: String): List<VPNServer> {
        val decoded = try {
            val sanitized = content.trim().replace("\r\n", "\n").replace("\r", "\n")
            if (sanitized.startsWith("vless://") || sanitized.startsWith("vmess://") || sanitized.startsWith("ss://") || sanitized.startsWith("trojan://")) {
                sanitized
            } else {
                // Try to decode subscription base64 list
                val cleanBase64 = sanitized.replace("\\s".toRegex(), "")
                val decodedBytes = Base64.decode(cleanBase64, Base64.DEFAULT)
                String(decodedBytes, StandardCharsets.UTF_8)
            }
        } catch (e: Exception) {
            content
        }

        val servers = mutableListOf<VPNServer>()
        val lines = decoded.split("\n")
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            try {
                val server = parseSingleConfig(trimmed)
                if (server != null) {
                    servers.add(server)
                }
            } catch (e: Exception) {
                // Skip failed ones
            }
        }
        return servers
    }

    /**
     * Parse single configuration link: vless:// or vmess:// or trojan://
     */
    fun parseSingleConfig(config: String): VPNServer? {
        val trimmed = config.trim()
        return when {
            trimmed.startsWith("vless://") -> parseVless(trimmed)
            trimmed.startsWith("vmess://") -> parseVmess(trimmed)
            trimmed.startsWith("trojan://") -> parseTrojan(trimmed)
            else -> null
        }
    }

    private fun parseVless(link: String): VPNServer? {
        // vless://uuid@host:port?param=val#remarks
        try {
            val uriStr = link.substring(8) // remove vless://
            val hashIndex = uriStr.lastIndexOf('#')
            val rawRemarks = if (hashIndex != -1) uriStr.substring(hashIndex + 1) else ""
            val name = try {
                URLDecoder.decode(rawRemarks, "UTF-8")
            } catch (e: Exception) {
                if (rawRemarks.isNotEmpty()) rawRemarks else "VLESS Server"
            }

            val mainPart = if (hashIndex != -1) uriStr.substring(0, hashIndex) else uriStr
            val atIndex = mainPart.indexOf('@')
            if (atIndex == -1) return null
            val uuid = mainPart.substring(0, atIndex)

            val rest = mainPart.substring(atIndex + 1)
            val questionIndex = rest.indexOf('?')
            val connectionPart = if (questionIndex != -1) rest.substring(0, questionIndex) else rest

            val colonIndex = connectionPart.lastIndexOf(':')
            if (colonIndex == -1) return null
            val address = connectionPart.substring(0, colonIndex).trim()
            val portStr = connectionPart.substring(colonIndex + 1).trim()
            val port = portStr.toIntOrNull() ?: 443

            return VPNServer(
                name = name.ifEmpty { "VLESS @ $address" },
                type = "VLESS",
                address = address,
                port = port,
                uuid = uuid,
                rawConfig = link,
                isAddedManually = false
            )
        } catch (e: Exception) {
            return null
        }
    }

    private fun parseVmess(link: String): VPNServer? {
        // vmess://[base64_encoded_json]
        try {
            val base64Part = link.substring(8).trim()
            val decodedBytes = Base64.decode(base64Part, Base64.DEFAULT)
            val jsonStr = String(decodedBytes, StandardCharsets.UTF_8)
            val json = JSONObject(jsonStr)

            val address = json.optString("add", "")
            val port = json.optInt("port", 443)
            val uuid = json.optString("id", "")
            val name = json.optString("ps", "VMESS Server")

            if (address.isEmpty() || uuid.isEmpty()) return null

            return VPNServer(
                name = name,
                type = "VMESS",
                address = address,
                port = port,
                uuid = uuid,
                rawConfig = link,
                isAddedManually = false
            )
        } catch (e: Exception) {
            return null
        }
    }

    private fun parseTrojan(link: String): VPNServer? {
        // trojan://password@host:port?param=val#remarks
        try {
            val uriStr = link.substring(10) // remove trojan://
            val hashIndex = uriStr.lastIndexOf('#')
            val rawRemarks = if (hashIndex != -1) uriStr.substring(hashIndex + 1) else ""
            val name = try {
                URLDecoder.decode(rawRemarks, "UTF-8")
            } catch (e: Exception) {
                if (rawRemarks.isNotEmpty()) rawRemarks else "Trojan Server"
            }

            val mainPart = if (hashIndex != -1) uriStr.substring(0, hashIndex) else uriStr
            val atIndex = mainPart.indexOf('@')
            if (atIndex == -1) return null
            val password = mainPart.substring(0, atIndex)

            val rest = mainPart.substring(atIndex + 1)
            val questionIndex = rest.indexOf('?')
            val connectionPart = if (questionIndex != -1) rest.substring(0, questionIndex) else rest

            val colonIndex = connectionPart.lastIndexOf(':')
            if (colonIndex == -1) return null
            val address = connectionPart.substring(0, colonIndex).trim()
            val portStr = connectionPart.substring(colonIndex + 1).trim()
            val port = portStr.toIntOrNull() ?: 443

            return VPNServer(
                name = name.ifEmpty { "Trojan @ $address" },
                type = "TROJAN",
                address = address,
                port = port,
                uuid = password,
                rawConfig = link,
                isAddedManually = false
            )
        } catch (e: Exception) {
            return null
        }
    }
}
