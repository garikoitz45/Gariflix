GARIFLIX ANDROID TV - PROYECTO CORREGIDO

Abrir en Android Studio:
1. Extraer este ZIP.
2. Abrir la carpeta android-tv (la que contiene settings.gradle.kts).
3. Esperar a que Gradle sincronice y descargue las dependencias.
4. Compilar desde Build > Build APK(s), o ejecutar ./gradlew :app:assembleDebug.

Cambios realizados en esta revisión:
- Se activa Jetpack Compose y se añaden sus dependencias requeridas por el código existente.
- Se añade OkHttp, utilizado por la capa de red.
- Se define BuildConfig.DEFAULT_API como cadena vacía para que el servidor se configure desde Ajustes.
- Se añade mpv-android como reproductor externo seleccionable usando el paquete is.xyz.mpv.
- El manifiesto inicia explícitamente com.garyflix.tv.MainActivity, que es la aplicación Compose real.
- Se añade categoría LEANBACK_LAUNCHER y banner para Android TV.
- Se elimina la Activity de demostración antigua que reproducía vídeos de muestra.
- Se retira de la interfaz y del cliente Android el conversor/importador Kodi, que queda descartado.
- Se elimina local.properties porque contenía una ruta SDK específica de otro equipo.

Estado y límites:
- ExoPlayer/Media3 sigue siendo el reproductor interno predeterminado.
- VLC, mpv-android, VMP Player y Ace Stream se pueden seleccionar como reproductores externos; la aplicación elegida debe estar instalada.
- La preferencia de audio existente prioriza es-ES, es-419 y es; no se fuerza inglés como alternativa.
- La compilación no se pudo ejecutar en este entorno porque no hay acceso de red para descargar Gradle desde services.gradle.org. Por tanto, este ZIP requiere sincronización y compilación en Android Studio antes de considerarse verificado.
