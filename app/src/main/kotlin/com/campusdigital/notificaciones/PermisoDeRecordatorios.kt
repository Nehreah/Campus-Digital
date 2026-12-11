package com.campusdigital.notificaciones

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/** Pide permiso al guardar el primer recordatorio futuro, sin repetir un rechazo. */
@Composable
internal fun solicitarPermisoDeRecordatorios(): () -> Unit {
    val contexto = LocalContext.current
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    return {
        if (puedeSolicitar(contexto)) {
            lanzador.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

private fun puedeSolicitar(contexto: Context): Boolean {
    if (Build.VERSION.SDK_INT < 33) return false
    if (contexto.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
        return false
    }
    val preferencias = contexto.getSharedPreferences("recordatorios", Context.MODE_PRIVATE)
    if (preferencias.getBoolean("permiso_solicitado", false)) return false
    preferencias.edit().putBoolean("permiso_solicitado", true).apply()
    return true
}
