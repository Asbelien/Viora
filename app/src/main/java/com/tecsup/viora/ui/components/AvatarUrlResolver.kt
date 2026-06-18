package com.tecsup.viora.ui.components

import java.net.URLEncoder

object AvatarUrlResolver {
    fun resolve(photoUrl: String?, name: String, email: String): String {
        photoUrl?.takeIf { it.isNotBlank() }?.let { return it }
        val displayName = name.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").ifBlank { "Usuario" }
        val encoded = URLEncoder.encode(displayName, Charsets.UTF_8.name())
        return "https://ui-avatars.com/api/?name=$encoded&background=B4E61F&color=121212&size=256&bold=true"
    }
}
