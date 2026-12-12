# Car Video Player — historial de versiones
Creador y propietario: RonnDu Corp. Cada actualización sube la versión (versionName/versionCode en app/build.gradle.kts)
y añade una línea en Changelog.kt (se muestra en Ajustes > Acerca de).

## 1.5.3 (versionCode 10)
- Corrige el único error de compilación reportado por GitHub Actions: PageSettings.kt línea 139 (stateBg se llamaba sin el contexto).

## 1.5.2 (versionCode 9)
- Corrige el fallo de GitHub Actions en el paso del SDK de Android (la acción setup-android ya no funciona con el runner actual): ahora se usa el SDK preinstalado y solo se aceptan las licencias.

## 1.5.1 (versionCode 8)
- GitHub Actions: compila APK y AAB firmados en cada subida (y en cada etiqueta vX.Y.Z crea un Release).
- Workflow "Crear keystore de firma" para generar la clave una sola vez, sin instalar nada.
- Firma configurada por variables de entorno (sin claves dentro del código); .gitignore incluido.

## 1.5.0 (versionCode 7)
- Buscador: botón X para borrar; ignora tildes, ñ y mayúsculas; varias palabras en cualquier orden.
- Temas nuevos: Rojo, Azul, Amarillo, Verde, Naranja, Morado, Rosa, Cian, Dorado, Blanco y AMOLED, todos "color y negro" con degradado; selector en cuadrícula.
- Videos por fila: Lista, Automático o de 1 a 8 por fila (tarjetas 16:9 proporcionales y miniaturas más nítidas con pocas columnas). Botón en Biblioteca, Carpetas, Favoritos y Ajustes.
- Orden: atajos de un toque (Últimos añadidos, Últimos modificados, Nombre A→Z / Z→A, Más grandes / pequeños), explicación del resultado, nombres sin tildes y en orden natural (Cap 2 antes que Cap 10).

## 1.4.0 (versionCode 6)
- Orden: nombre, última modificación, fecha de añadido, tamaño, último visto y carpeta, en ascendente o descendente.
- El botón Orden está en Biblioteca, Carpetas y Favoritos, y hay un orden predeterminado en Ajustes › Apariencia.
- Biblioteca: vista "Todos" (en orden) o "Por carpetas" (tarjetas de carpeta con portada en cuadrícula; al tocar una se abren sus videos, con botón ▶ en cada carpeta).
- Atrás sube de carpeta / vuelve a la lista de carpetas.
- Nota: "fecha de añadido" es la fecha en que la app vio el video por primera vez (Android no guarda otra).

## 1.3.0 (versionCode 5)
- Reproductor: controles en una barra inferior fina (el video queda despejado); botón de favorito en la barra superior.
- Carpetas: videos en cuadrícula con miniaturas; botón ▶ en cada carpeta/unidad y "Reproducir toda la carpeta" / "Aleatorio" siempre visibles.
- Favoritos: corazón en cada tarjeta y nueva pestaña Favoritos.
- Menú lateral angosto (iconos con texto) y cuadrícula con columnas dinámicas.
- Acerca de: el historial de versiones se muestra solo al tocar "Historial de versiones".

## 1.2.1 (versionCode 4)
- Corrige "Sin acceso" en memoria interna y USB: la app ahora usa el modo clásico de almacenamiento (targetSdk 29), el que sí permite listar carpetas en radios Android.
- Permiso en dos pasos (lectura + acceso a todos los archivos si hace falta) y comprobación real de lectura.
- Diagnóstico muestra existe/dir/leer/elementos por unidad.

## 1.2.0 (versionCode 3)
- USB/pendrives: detección con StorageManager, /proc/mounts y rutas típicas de radios (/storage, /mnt/usb_storage, /mnt/media_rw...).
- Carpetas: explorador real del sistema de archivos (carpetas y subcarpetas de cada unidad), reproducir carpeta completa desde disco.
- Ajustes > Exploración > Diagnóstico de almacenamiento (permiso, unidades y montajes).
- Iconos vectoriales propios en toda la app (se acabaron los símbolos rotos).
- Tipografía Inter incluida (licencia OFL) y jerarquía de textos.
- Logo en la cabecera del menú lateral; tarjetas estilo póster con formato y progreso; fila "Continuar viendo".

## 1.1.0 (versionCode 2)
- Nuevo nombre: Car Video Player; nuevo logo e icono.
- Temas con degradado (Medianoche, Atardecer, Esmeralda, Neón, Racing, Grafito) en Ajustes > Apariencia.
- Acerca de: logo, versión, creador/propietario RonnDu Corp e historial de versiones.

## 1.0.0 (versionCode 1)
- Primera versión: biblioteca, escaneo interno/USB, carpetas y exclusiones, listas, reproductor, ajustes.
