package com.bioasiste.app

import android.app.Application
import com.bioasiste.app.data.local.BioAsisteDatabase

/**
 * Clase principal de la aplicación BioAsiste.
 * Inicializa configuraciones globales, contenedor de inyección y políticas de seguridad.
 */
class BioAsisteApp : Application() {

    val database: BioAsisteDatabase by lazy {
        BioAsisteDatabase.getDatabase(this)
    }

    override fun onCreate() {
        super.onCreate()
    }
}
