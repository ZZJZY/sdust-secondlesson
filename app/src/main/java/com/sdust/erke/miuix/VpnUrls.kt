package com.sdust.erke.miuix

import java.net.URL
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * webVPN（网瑞达）地址改写：把直连 URL 变成
 * https://webvpn.sdust.edu.cn/<http|https>/<keyHex><AES-128-CFB(host) hex>/<path>。
 * 编码参数与网页端一致：key = iv = "wrdvpnisthebest!"，无填充。
 */
object VpnUrls {
    private const val KEY = "wrdvpnisthebest!"
    private const val KEY_HEX = "77726476706e69737468656265737421"
    private const val PORTAL = "https://webvpn.sdust.edu.cn"

    fun rewrite(url: String): String {
        if (url.isEmpty() || url.contains("webvpn.sdust.edu.cn")) return url
        val u = try {
            URL(url)
        } catch (_: Exception) {
            return url
        }
        val scheme = u.protocol.lowercase()
        if (scheme != "http" && scheme != "https") return url
        val host = u.host
        if (host.isNullOrEmpty()) return url
        val port = if (u.port != -1 && u.port != u.defaultPort) ":$u.port" else ""
        val file = u.file.takeIf { it.isNotEmpty() } ?: "/"
        return "$PORTAL/$scheme/$KEY_HEX${encrypt(host + port)}$file"
    }

    private fun encrypt(text: String): String {
        val key = KEY.toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance("AES/CFB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(key))
        return cipher.doFinal(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { (it.toInt() and 0xFF).toString(16).padStart(2, '0') }
    }
}
