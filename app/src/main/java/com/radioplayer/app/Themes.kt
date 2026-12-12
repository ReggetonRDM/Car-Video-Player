package com.radioplayer.app

/** Temas con degradado: fondo (arriba→abajo) y acento (izquierda→derecha). */
class Theme(val name: String, val bgTop: Int, val bgBottom: Int, val accent: Int, val accent2: Int)

object Themes {
    val all = listOf(
        Theme("Medianoche", 0xFF050A18.toInt(), 0xFF0B2A5B.toInt(), 0xFF2F9BFF.toInt(), 0xFF00D4FF.toInt()),
        Theme("Atardecer", 0xFF120A05.toInt(), 0xFF3A1A0A.toInt(), 0xFFE8B44C.toInt(), 0xFFFF6B35.toInt()),
        Theme("Esmeralda", 0xFF04120E.toInt(), 0xFF0A3A2C.toInt(), 0xFF3DDC97.toInt(), 0xFF00B8A9.toInt()),
        Theme("Neón", 0xFF0D0716.toInt(), 0xFF2A0F4D.toInt(), 0xFFB892FF.toInt(), 0xFFFF5CA8.toInt()),
        Theme("Racing", 0xFF140607.toInt(), 0xFF3D0C12.toInt(), 0xFFFF5A5F.toInt(), 0xFFFF9A3C.toInt()),
        Theme("Grafito", 0xFF0B0D12.toInt(), 0xFF1E232E.toInt(), 0xFFFFFFFF.toInt(), 0xFF9AA4B8.toInt()),
        // --- "color y negro": fondo negro que se tiñe del color, botones con degradado del mismo color ---
        Theme("Rojo y negro", 0xFF000000.toInt(), 0xFF4A0505.toInt(), 0xFFFF1744.toInt(), 0xFFFF5252.toInt()),
        Theme("Azul y negro", 0xFF000000.toInt(), 0xFF0B1F4D.toInt(), 0xFF2979FF.toInt(), 0xFF00B0FF.toInt()),
        Theme("Amarillo y negro", 0xFF000000.toInt(), 0xFF3A3000.toInt(), 0xFFFFD600.toInt(), 0xFFFFAB00.toInt()),
        Theme("Verde y negro", 0xFF000000.toInt(), 0xFF003D1F.toInt(), 0xFF00E676.toInt(), 0xFF76FF03.toInt()),
        Theme("Naranja y negro", 0xFF000000.toInt(), 0xFF4A2000.toInt(), 0xFFFF9100.toInt(), 0xFFFF3D00.toInt()),
        Theme("Morado y negro", 0xFF000000.toInt(), 0xFF2D0A4E.toInt(), 0xFFD500F9.toInt(), 0xFF7C4DFF.toInt()),
        Theme("Rosa y negro", 0xFF000000.toInt(), 0xFF4A0A2B.toInt(), 0xFFFF4081.toInt(), 0xFFF50057.toInt()),
        Theme("Cian y negro", 0xFF000000.toInt(), 0xFF003A40.toInt(), 0xFF18FFFF.toInt(), 0xFF00B8D4.toInt()),
        Theme("Dorado y negro", 0xFF000000.toInt(), 0xFF2E2208.toInt(), 0xFFFFD700.toInt(), 0xFFC99A1D.toInt()),
        Theme("Blanco y negro", 0xFF000000.toInt(), 0xFF1A1A1A.toInt(), 0xFFFFFFFF.toInt(), 0xFFBDBDBD.toInt()),
        Theme("AMOLED", 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFF2979FF.toInt(), 0xFF00E5FF.toInt())
    )
    @JvmStatic var cur: Theme = all[0]
}

/** Historial de versiones: añade una entrada nueva en cada actualización. */
object Changelog {
    val entries = listOf(
        "1.5.3" to "Corrige error de compilación en Ajustes (selector de temas)",
        "1.5.2" to "Corrige la compilación en GitHub Actions (instalación del SDK de Android)",
        "1.5.1" to "Compilación automática en GitHub Actions (APK y AAB firmados) y guía de publicación",
        "1.5.0" to "Buscador con botón X y sin distinguir tildes · 11 temas nuevos \"color y negro\" · elegir videos por fila (lista, auto, 1 a 8) · atajos de orden (últimos añadidos/modificados, A-Z, tamaño) y orden natural sin tildes",
        "1.4.0" to "Orden por nombre, modificación, fecha de añadido, tamaño, último visto o carpeta (ascendente/descendente) en Biblioteca, Carpetas y Favoritos · Biblioteca con vista Todos o Por carpetas en cuadrícula",
        "1.3.0" to "Controles del reproductor abajo y más finos · carpetas en cuadrícula con botón ▶ por carpeta · favoritos (♥) y pestaña Favoritos · menú lateral angosto · historial plegable en Acerca de",
        "1.2.1" to "Corrige el acceso a pendrives y memoria (modo de almacenamiento compatible con radios) · permiso en 2 pasos · diagnóstico ampliado",
        "1.2.0" to "Detección de USB/SD reforzada y explorador real de carpetas · iconos vectoriales propios · tipografía Inter · logo en la cabecera · tarjetas póster y Continuar viendo · diagnóstico de almacenamiento",
        "1.1.0" to "Nuevo nombre Car Video Player · logo · temas con degradado · Acerca de con versión y propietario",
        "1.0.0" to "Primera versión: biblioteca, escaneo USB, carpetas, exclusiones, listas y reproductor"
    )
}
