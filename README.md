<div align="center">
<h1>Meld + SpotifyLyrics</h1>
<p>Un cliente de música modificado para Android que envía telemetría de reproducción en tiempo real a SpotifyLyrics.</p>
</div>

## 📌 Objetivo del Proyecto

Este proyecto es una modificación basada en la aplicación de código abierto [Meld](https://github.com/FrancescoGrazioso/Meld) (un cliente de música de Android que unifica Spotify y YouTube Music). 

El objetivo principal de este fork es **extraer la telemetría de reproducción** (cuándo se reproduce una canción, cuándo se pausa, los saltos en la línea de tiempo o "seeks", y los cambios de pista) y enviarla en tiempo real a una aplicación web externa llamada [SpotifyLyrics](https://github.com/victorigp/SpotifyLyrics). 

Gracias a esto, el usuario puede estar escuchando música cómodamente en su móvil mientras una pantalla externa, televisión o monitor muestra automáticamente las letras sincronizadas (estilo karaoke) y el videoclip de la canción de fondo.

## ✨ Características de la Modificación

- **Sincronización en Tiempo Real**: Envío de peticiones HTTP en segundo plano al backend cada vez que el estado del reproductor local cambia.
- **Detección de Seeks (Saltos de tiempo)**: Sistema de *debounce* integrado que detecta cuándo el usuario avanza o retrocede la canción, notificando los milisegundos exactos para que el video web salte al mismo segundo.
- **Heartbeat Activo**: Envío periódico (latido) del progreso de la canción para evitar desincronizaciones por latencia.
- **Funcionamiento Transparente**: La capa de comunicación de red se ejecuta de forma asíncrona mediante corrutinas de Kotlin sin afectar el rendimiento ni la interfaz original del reproductor.
- **Letras superpuestas en vídeo o portada**: Opción para mostrar las letras encima del vídeo o la portada (a pantalla completa en horizontal), manteniendo la tipografía, los colores y el efecto karaoke originales. La línea actual se ajusta al mayor tamaño posible sin puntos suspensivos y la línea siguiente se muestra en tamaño normal. El botón de pantalla completa y el icono de Cast permanecen disponibles con las letras activas, y en pantalla completa tocar una línea avanza la canción mientras que tocar fuera muestra u oculta los controles.
- **Navegación con mando en Android TV**: Corrección del foco direccional (D-pad) para evitar que el cursor quede atrapado en la flecha de volver o colapsar en el reproductor (vertical, horizontal y pantalla completa) y en las pantallas de detalle (álbum, artista, playlist, autoplaylist, Spotify y archivos locales). Para que la música siga sonando en segundo plano al pulsar **Home** en la TV, basta con desactivar *Ajustes → Reproductor y sonido → Otros → Detener la música al cerrar la aplicación desde las aplicaciones recientes*.

## 🛠️ Modificaciones Técnicas

Se ha inyectado la clase SpotifyLyricsSyncManager directamente en el motor de reproducción (basado en ExoPlayer). Este manager intercepta:
- Cambios de metadatos (Título, Álbum, Artista, Duración).
- Estado de reproducción (IsPlaying / IsPaused).
- Posición absoluta de la barra de progreso.

Los datos se empaquetan en un JSON y se envían a un endpoint POST /api/meld-sync para ser almacenados ultrarrápidamente en una base de datos Redis.

Además:
- `OverlayLyricsView` (`shared/src/commonMain/kotlin/com/meld/player/OverlayLyricsView.kt`) reutiliza los componentes de letras de Meld para renderizar la línea actual y la siguiente superpuestas sobre el vídeo o la portada, integradas en `PlayerLayout.kt`, `PlayerScreen.kt` y `FullscreenPlayer.kt`.
- Se añadieron grupos de foco (`contentFocusRequester` + `focusGroup`) y redirecciones `focusProperties { down = ... }` en los botones de navegación de `PlayerLayout.kt`, `PlayerScreen.kt`, `FullscreenPlayer.kt`, `AlbumScreen.kt`, `PlaylistScreen.kt`, `AutoPlaylistScreen.kt`, `ArtistScreen.kt`, `SpotifyEntries.kt`, `SpotifyMobile.kt` y `LocalFilesEntries.kt`.

## ⚖️ Licencia y Créditos

Este proyecto se basa íntegramente en el excelente trabajo de [FrancescoGrazioso/Meld](https://github.com/FrancescoGrazioso/Meld).

Hereda y respeta la licencia original **GPL-3.0**, garantizando que el código fuente, incluidas estas modificaciones de telemetría, permanezca libre, abierto y disponible para la comunidad.
