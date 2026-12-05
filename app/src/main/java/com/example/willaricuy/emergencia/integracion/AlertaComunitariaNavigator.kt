package com.example.willaricuy.emergencia.integracion

import android.content.Context
import com.example.willaricuy.emergencia.Alerta

interface AlertaComunitariaNavigator {
    fun abrirMapaRadar(contexto: Context, alerta: Alerta): Boolean
}

class AlertaComunitariaNavigatorPendiente : AlertaComunitariaNavigator {
    override fun abrirMapaRadar(contexto: Context, alerta: Alerta): Boolean = false
}
