# Car Video Player — RonnDu Corp (v1.5.0)

Nativo (Kotlin + Views, sin Compose) para arrancar rápido y pesar poco. Única librería de video: Media3 ExoPlayer.

## Compilar
1. Abre la carpeta en Android Studio (Koala o superior) y deja que sincronice Gradle.
2. Conecta la radio por ADB (o genera el APK: Build > Build APK).
3. Al abrir la app concede "Acceso a todos los archivos" (Android 11+) o el permiso de almacenamiento.

## Qué incluye
- Biblioteca con búsqueda, orden, cuadrícula/lista y miniaturas perezosas (se pueden apagar).
- Escaneo paralelo de memoria interna y pendrives/SD (/storage, /mnt/media_rw, usb…), con caché: abre al instante.
- Carpetas y subcarpetas, carpetas adicionales y exclusión de carpetas (incluye subcarpetas).
- Reproducir una carpeta entera (con subcarpetas), guardarla como lista.
- Listas de reproducción: crear, renombrar, reordenar, quitar, añadir carpeta.
- Reproductor: anterior/siguiente, ±N segundos (doble toque o botones), barra de progreso, velocidad,
  aleatorio, repetir, ajuste de imagen, cola, reanudar posición, teclas multimedia y D-pad del volante.
- Ajustes con pestañas: Exploración, Reproducción, Apariencia, Datos, Acerca de.

## Nota
Esta versión se escribió sin poder compilar en el entorno de creación; si Android Studio marca algún error, pásamelo y lo corrijo.

## Créditos
Tipografía: Inter (SIL Open Font License 1.1).
