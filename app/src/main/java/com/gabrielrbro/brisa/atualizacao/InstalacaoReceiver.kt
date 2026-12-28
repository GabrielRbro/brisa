package com.gabrielrbro.brisa.atualizacao

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller

/** Recebe do Android o andamento da instalação. */
class InstalacaoReceiver : BroadcastReceiver() {
    override fun onReceive(contexto: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirmar = intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                if (confirmar == null) {
                    Atualizador.falhou("O Android não abriu a confirmação. Baixe pelo navegador.")
                } else {
                    contexto.startActivity(confirmar.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
            PackageInstaller.STATUS_SUCCESS -> Unit // o Android já encerra e troca o app
            PackageInstaller.STATUS_FAILURE_ABORTED -> Atualizador.cancelou()
            else -> Atualizador.falhou("O Android recusou a instalação. Baixe pelo navegador.")
        }
    }
}
