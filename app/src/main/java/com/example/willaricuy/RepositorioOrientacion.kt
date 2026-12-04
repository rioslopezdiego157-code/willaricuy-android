package com.example.willaricuy

// Objeto Singleton que almacena los datos locales (sin necesidad de internet)
object RepositorioOrientacion {

    // Tipos estáticos e inferidos
    const val NUMERO_LINEA_100: String = "100"
    const val URL_CHAT_100: String = "https://chat100.aurora.gob.pe/"
    const val URL_MIMP: String = "https://www.gob.pe/mimp"

    val listaCentros: List<CentroAyuda> = listOf(
        CentroAyuda(1, "CEM Comisaría Lima Cercado", "Atención integral legal y psicológica.", "Lima Cercado", "Jr. Monzón 130, Cercado de Lima", "014197260", true, "Referencia: A 2 cuadras de Plaza San Martín, frente al parque."),
        CentroAyuda(2, "CEM San Juan de Lurigancho", "Asesoría gratuita y patrocinio legal.", "San Juan de Lurigancho", "Av. Próceres de la Independencia 1540", "014582100", true, "Referencia: Altura Estación Los Postes del Metro, portón azul."),
        CentroAyuda(3, "CEM Miraflores", "Orientación psicológica y social.", "Miraflores", "Calle Tarata 269, Piso 2", "016177272", false, "Referencia: A media cuadra del Parque Kennedy, edificio municipal."),
        CentroAyuda(4, "CEM Comisaría Villa El Salvador", "Atención de denuncias urgentes.", "Villa El Salvador", "Av. Revolución s/n Sector 2", "012873411", true, "Referencia: Cruce con Av. César Vallejo, al lado de la posta."),
        CentroAyuda(5, "CEM Los Olivos", "Apoyo emocional y defensa legal.", "Los Olivos", "Av. Carlos Izaguirre 813", "015218890", false, "Referencia: Frente a la Municipalidad de Los Olivos.")
    )

    val listaProfesionales: List<ProfesionalAyuda> = listOf(
        ProfesionalAyuda(10, "Dra. Elena Mendoza", "Abogada Penalista (Defensa Pública)", "MINJUSDH", "1884", true),
        ProfesionalAyuda(11, "Lic. CarlosHuamán", "Psicólogo Clínico de Emergencia", "Línea 100 - MIMP", "100", true),
        ProfesionalAyuda(12, "Lic. Rosa Quispe", "Trabajadora Social y Acogida", "CEM Lima", "014197260", true),
        ProfesionalAyuda(13, "Dra. Valeria Torres", "Asesora de Medidas de Protección", "Consultorio Jurídico Popular", "013114400", true)
    )

    val listaArticulos: List<ArticuloGuia> = listOf(
        // INFORMACIÓN
        ArticuloGuia(20, "¿Qué es la violencia familiar?", "Es cualquier acción u omisión que cause daño físico, psicológico, sexual o económico dentro del entorno familiar o de pareja.", "INFO"),
        ArticuloGuia(21, "Tipos de violencia reconocidos", "1. Física (golpes, empujones)\n2. Psicológica (insultos, humillación, control)\n3. Sexual (acoso o actos sin consentimiento)\n4. Económica (retención de dinero o documentos).", "INFO"),
        // GUÍA DE DENUNCIA
        ArticuloGuia(30, "Paso 1: Ponte a salvo y pide ayuda", "Aléjate del agresor si estás en peligro inmediato. Llama gratis al 100 (MIMP) o al 105 (Policía Nacional).", "DENUNCIA", 1),
        ArticuloGuia(31, "Paso 2: Acude a denunciar (No necesitas abogado)", "Puedes denunciar en cualquier Comisaría, Fiscalía de Familia o Centro Emergencia Mujer (CEM). No es obligatorio tener DNI físico ni huellas visibles.", "DENUNCIA", 2),
        ArticuloGuia(32, "Paso 3: Solicita Medidas de Protección", "El juzgado debe dictar medidas en un plazo máximo de 24 a 72 horas (alejamiento del agresor, ronda policial, retiro del hogar).", "DENUNCIA", 3),
        // PREGUNTAS FRECUENTES
        ArticuloGuia(40, "¿Cuánto cuesta denunciar o pedir ayuda?", "Es 100% GRATUITO en todas las comisarías, CEM, Línea 100 y Defensa Pública.", "FAQ"),
        ArticuloGuia(41, "¿Qué hago si no tengo mi DNI a la mano?", "Igual deben recibir tu denuncia. La Policía o el CEM verifican tu identidad en el sistema RENIEC.", "FAQ"),
        ArticuloGuia(42, "¿La Línea 100 funciona las 24 horas?", "Sí, atiende los 7 días de la semana en español, quechua y aimara desde cualquier celular o teléfono fijo.", "FAQ")
    )

    // Uso de FOR y CONDICIONALES ANIDADOS para filtrar centros por distrito
    fun filtrarCentrosPorDistrito(distritoSeleccionado: String, solo24Horas: Boolean): List<CentroAyuda> {
        val resultado = mutableListOf<CentroAyuda>()
        // Bucle FOR
        for (centro in listaCentros) {
            val coincideDistrito: Boolean = distritoSeleccionado == "Todos" || centro.distrito.equals(distritoSeleccionado, ignoreCase = true)
            // Condicional anidado + Operadores lógicos (&&, !)
            if (coincideDistrito) {
                if (!solo24Horas || centro.horario24Horas) {
                    resultado.add(centro)
                }
            }
        }
        return resultado
    }

    // Uso de WHILE para contar recursos disponibles por tipo
    fun contarArticulosPorTipo(tipo: String): Int {
        var indice = 0
        var contador = 0
        while (indice < listaArticulos.size) {
            if (listaArticulos[indice].tipoSeccion == tipo) {
                contador++ // Operador unario de incremento
            }
            indice++
        }
        return contador
    }

    // Uso de DO-WHILE y CAST SEGURO (toIntOrNull) para validar entradas
    fun generarRespuestaChat(mensajeUsuario: String): String {
        val texto = mensajeUsuario.lowercase().trim()
        val numeroDetectado: Int? = texto.toIntOrNull() // Safe cast / conversión segura

        // Estructura WHEN
        return when {
            numeroDetectado == 1 || texto.contains("peligro") || texto.contains("emergencia") || texto.contains("golpe") ->
                "🚨 Si estás en peligro ahora mismo, llama gratis al 100 o al 105. También puedes pulsar el botón 'Llamar a Línea 100' arriba."
            numeroDetectado == 2 || texto.contains("denuncia") || texto.contains("comisaria") ->
                "📋 Para denunciar no necesitas abogado ni DNI físico. Ve a la comisaría más cercana o a un CEM. Revisa la sección 'Guía de Denuncia' para ver los 3 pasos."
            numeroDetectado == 3 || texto.contains("centro") || texto.contains("distrito") || texto.contains("donde") ->
                "📍 Tenemos Centros Emergencia Mujer (CEM) en Lima Cercado, SJL, Miraflores, VES y Los Olivos. Entra a 'Centros por Distrito' para ver direcciones sin usar GPS."
            numeroDetectado == 4 || texto.contains("psicologo") || texto.contains("abogado") ->
                "👩‍⚕️ Puedes recibir apoyo psicológico y legal gratuito en el 'Directorio Profesional' o escribiendo al Chat 100 del MIMP."
            else -> {
                // Demostración de DO-WHILE buscando palabras clave de respaldo
                val palabrasClave = listOf("ayuda", "miedo", "orientacion")
                var i = 0
                var encontrada = false
                do {
                    if (texto.contains(palabrasClave[i])) {
                        encontrada = true
                    }
                    i++
                } while (i < palabrasClave.size && !encontrada)

                if (encontrada) {
                    "Estoy aquí para orientarte de forma confidencial. Escribe un número:\n1. Peligro urgente\n2. Cómo denunciar\n3. Centros cercanos\n4. Apoyo legal/psicológico"
                } else {
                    "No entendí bien tu consulta, pero no estás sola. Elige una opción:\n1️⃣ Emergencia\n2️⃣ Guía de denuncia\n3️⃣ Centros por distrito\n4️⃣ Directorio profesional"
                }
            }
        }
    }
}