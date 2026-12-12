# Car Video Player — RonnDu Corp (v1.5.1)

Nativo (Kotlin + Views, sin Compose) para arrancar rápido y pesar poco. Única librería de video: Media3 ExoPlayer.

## Compilar en GitHub Actions (APK + AAB firmados, sin instalar nada)
1. Crea un repositorio **privado** en GitHub y sube TODO el contenido de esta carpeta (incluida la carpeta oculta `.github`).
   Con git: `git init && git add -A && git commit -m "v1.5.1" && git branch -M main && git remote add origin <URL> && git push -u origin main`
2. **Una sola vez — crear la firma:** pestaña *Actions* > *Crear keystore de firma (una sola vez)* > *Run workflow*.
   Al terminar, abre el run y descarga el artefacto `keystore-SECRETO…` (contiene `keystore-info.txt` y `keystore.base64.txt`).
3. En *Settings > Secrets and variables > Actions > New repository secret* crea 4 secretos:
   `KEYSTORE_BASE64` (todo el texto de keystore.base64.txt), `KEYSTORE_PASSWORD`, `KEY_ALIAS` y `KEY_PASSWORD` (los valores de keystore-info.txt).
   **Guarda `release.jks` y las contraseñas en un lugar seguro**: sin la misma clave no podrás actualizar la app ya instalada.
4. Cada `git push` a `main` ejecuta *Compilar Car Video Player*. Al terminar (unos 5-8 min) abre el run > *Artifacts* y descarga
   `CarVideoPlayer-vX.Y.Z` (trae el `.apk` y el `.aab`). Si subes una etiqueta (`git tag v1.5.1 && git push --tags`) también se crea un *Release*.
5. **Instalar en el celular o la radio:** copia el `.apk` y ábrelo (permite "instalar apps de orígenes desconocidos"). El `.aab` NO se instala directo:
   es solo para subir a Google Play (que hoy exige targetSdk 34 o más; esta app usa 29 a propósito para poder leer USB en radios).
6. Si el build falla: abre el paso en rojo del run y envíame las últimas ~40 líneas del log.

## Compilar en Android Studio (alternativa)
Abre la carpeta en Android Studio (Koala o superior), deja sincronizar Gradle y usa Build > Build APK. Sin keystore firma con clave de depuración.
Al abrir la app concede el permiso de archivos.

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
