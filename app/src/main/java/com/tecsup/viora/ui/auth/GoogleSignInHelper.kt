package com.tecsup.viora.ui.auth

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.tecsup.viora.R

object GoogleSignInHelper {

    fun createClient(context: Context): GoogleSignInClient {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(context.getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        return GoogleSignIn.getClient(context, options)
    }

    fun launchSignIn(
        context: Context,
        onReady: (Intent) -> Unit
    ) {
        val client = createClient(context)
        client.signOut().addOnCompleteListener {
            onReady(client.signInIntent)
        }
    }

    fun handleSignInResult(
        data: Intent?,
        onToken: (String) -> Unit,
        onError: (String) -> Unit,
        onCancelled: () -> Unit = {}
    ) {
        if (data == null) {
            onCancelled()
            return
        }

        try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(data)
                .getResult(ApiException::class.java)
            val token = account.idToken
            if (token != null) {
                onToken(token)
            } else {
                onError(
                    "No se obtuvo token de Google. Registra la huella SHA-1 de debug en Firebase Console " +
                        "(Configuración del proyecto > Tus apps > Android) y vuelve a descargar google-services.json."
                )
            }
        } catch (e: ApiException) {
            when (e.statusCode) {
                12501 -> onCancelled()
                10 -> onError(
                    "Google Sign-In no está configurado. Agrega la huella SHA-1 de tu app en Firebase Console " +
                        "y habilita el proveedor Google en Authentication."
                )
                7 -> onError("Sin conexión. Revisa tu internet e inténtalo de nuevo.")
                else -> onError("Error al iniciar sesión con Google (${e.statusCode}): ${e.localizedMessage}")
            }
        }
    }
}
