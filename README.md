<div align="center">
<h1>Meld (Fork personalizado)</h1>
<p>Fork de Meld con mejoras en letras, selector de vídeo de YouTube, navegación para Android TV y sincronización con SpotifyLyrics.</p>
</div>

## 📌 Objetivo del Proyecto

Este repositorio es una modificación personal basada en [Meld](https://github.com/FrancescoGrazioso/Meld) (un cliente de música de código abierto que unifica Spotify y YouTube Music).

Añade varias mejoras centradas en el uso en Android y Smart TV: letras superpuestas y ajustables al vuelo, cambio y recuerdo del vídeo de YouTube por canción, navegación con mando direccional y sincronización externa opcional con [SpotifyLyrics](https://github.com/victorigp/SpotifyLyrics).

## ✨ Mejoras Añadidas

### 1. Letras superpuestas en vídeo o portada
- Opción en los ajustes de letras para mostrar la letra encima del vídeo o la portada en lugar de al lado (a pantalla completa en modo horizontal).
- Mantiene la tipografía, los colores y el efecto karaoke originales de Meld.
- Muestra la línea actual al mayor tamaño posible sin puntos suspensivos y la línea siguiente en tamaño normal.
- El botón de pantalla completa y el icono de Cast permanecen disponibles con las letras activas.
- En pantalla completa, tocar una línea avanza la canción a ese punto y tocar fuera muestra u oculta los controles.

### 2. Ajuste rápido del desfase de la letra (`-50` / `+50 ms`)
- Con las letras activadas (tanto si el vídeo está activo como si no), aparecen botones **`-`** y **`+`** junto al botón de pantalla completa en vertical, horizontal y tablet, y en la barra inferior de controles en pantalla completa.
- Cada pulsación retrasa o adelanta la letra **50 ms** y guarda el cambio automáticamente.
- Muestra un indicador flotante (`+50` en verde o `-50` en rojo) que sube y se desvanece, sincronizado en todo momento con el editor existente *Desfase de la letra*.

### 3. Selector y recuerdo del vídeo de YouTube
- Cuando el modo vídeo está activo, aparece un botón a la derecha de **Repetir** (vertical, horizontal, tablet y pantalla completa) con icono de pantalla de vídeo y flecha girada.
- **Pulsación normal**: busca y carga el siguiente vídeo de YouTube para la canción actual manteniendo la posición de reproducción, y recuerda el vídeo elegido para la próxima vez que se abra esa canción.
- **Pulsación larga** (táctil o manteniendo **OK** en el mando de TV): borra la selección guardada y restaura el vídeo inicial junto con su mapa de sincronización de letras.

### 4. Navegación con mando en Android TV
- Corrección del foco direccional (D-pad) para evitar que quede atrapado en la flecha de volver o colapsar en el reproductor (vertical, horizontal y pantalla completa) y en las pantallas de detalle (álbum, artista, playlist, autoplaylist, colecciones de Spotify y archivos locales).
- **Login manual de Spotify (`sp_dc`)** para facilitar el inicio de sesión cuando la autenticación automática falla en Android TV.
- **Nota de segundo plano en TV**: para que la música siga sonando al pulsar **Home** (como ocurre al usar Cast), basta con desactivar *Ajustes → Reproductor y sonido → Otros → Detener la música al cerrar la aplicación desde las aplicaciones recientes*.

### 5. Sincronización en tiempo real con SpotifyLyrics
- Envío asíncrono en segundo plano del estado de reproducción (metadatos, play/pause, saltos de tiempo con *debounce* y *heartbeat* periódico) a la aplicación web externa [SpotifyLyrics](https://github.com/victorigp/SpotifyLyrics) mediante `POST /api/meld-sync`.
- Funciona sin afectar al rendimiento ni a la interfaz del reproductor.

## 🛠️ Modificaciones Técnicas

- **`OverlayLyricsView`** (`shared/src/commonMain/kotlin/com/meld/player/OverlayLyricsView.kt`): reutiliza los componentes de letras de Meld para renderizar la línea actual y la siguiente superpuestas sobre el vídeo o la portada, integradas en `PlayerLayout.kt`, `PlayerScreen.kt` y `FullscreenPlayer.kt`.
- **`VideoOverlayActionBar`** (`shared/src/commonMain/kotlin/com/meld/player/VideoOverlayLyricsOffsetControls.kt`): añade los botones `-` / `+` de `±50 ms` con animación flotante reutilizando `PlayerViewModel.setLyricsOffset(...)` en `PlayerLayout.kt`, `PlayerScreen.kt` y `FullscreenPlayer.kt`.
- **`MusicVideoOverrides`** (`shared/src/commonMain/kotlin/com/meld/player/MusicVideoOverrides.kt`): persiste el `videoId` elegido por canción en `Settings.shared.meldMusicVideoOverridesJson` (sin modificar la base de datos Room) y guarda los candidatos y el vídeo inicial en sesión. Integrado en `MusicVideoResolver.kt`, `AndroidVideoModeController.kt`, `PlayerConnectedButtonGroup.kt`, `PlayerControls.kt`, `PlayerSession.kt`, `PlaybackController.kt`, `PlaybackControllerPlayerSession.kt`, `PlayerViewModel.kt`, `AndroidPlaybackController.kt`, `PlayerConnection.kt` y `MusicService.kt`.
- **Foco para Android TV**: grupos de foco (`contentFocusRequester` + `focusGroup`) y redirecciones `focusProperties { down = ... }` en `PlayerLayout.kt`, `PlayerScreen.kt`, `FullscreenPlayer.kt`, `AlbumScreen.kt`, `PlaylistScreen.kt`, `AutoPlaylistScreen.kt`, `ArtistScreen.kt`, `SpotifyEntries.kt`, `SpotifyMobile.kt` y `LocalFilesEntries.kt`.
- **SpotifyLyrics y login manual**: `SpotifyLyricsSyncManager` (`androidApp/src/main/kotlin/com/meld/android/spotifylyrics/`), `SpotifyLyricsSyncPage.kt` y `ManualSpDcLoginDialog.kt` integrados en `MusicService.kt` y `SpotifyLoginScreen.kt`.

## ⚖️ Licencia y Créditos

Este proyecto se basa íntegramente en el trabajo de [FrancescoGrazioso/Meld](https://github.com/FrancescoGrazioso/Meld) y hereda la licencia original **GPL-3.0**, manteniendo libres y abiertas todas sus modificaciones.
