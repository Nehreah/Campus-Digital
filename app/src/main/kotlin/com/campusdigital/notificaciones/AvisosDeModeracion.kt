package com.campusdigital.notificaciones

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.campusdigital.feature.asuntos.AvisosModeracion
import com.campusdigital.platform.notifications.AlarmaModeracion

@Composable
fun recordarAvisosDeModeracion(): AvisosModeracion {
    val contexto = LocalContext.current
    val permiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    return remember(contexto, permiso) {
        val alarma = AlarmaModeracion(contexto)
        object : AvisosModeracion {
            override fun programar(vence: Long) = alarma.programar(vence)
            override fun cancelar() = alarma.cancelar()
            override fun vencer(vence: Long) = alarma.vencer(vence)
            override fun vigente(vence: Long) = alarma.vigente(vence)
            override fun estado() = alarma.estado()
            override fun solicitarNotificaciones() {
                if (Build.VERSION.SDK_INT >= 33 && contexto.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                    permiso.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else abrirAjustes(contexto, Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, contexto.packageName))
            }
            override fun configurarExactitud() {
                if (Build.VERSION.SDK_INT >= 31 && !alarma.exactaDisponible()) {
                    abrirAjustes(contexto, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${contexto.packageName}")))
                }
            }
        }
    }
}

private fun abrirAjustes(contexto: Context, intent: Intent) {
    runCatching { contexto.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
