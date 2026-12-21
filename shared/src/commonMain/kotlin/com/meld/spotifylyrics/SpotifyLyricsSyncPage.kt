/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.meld.spotifylyrics

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.information
import com.metrolist.shared.generated.resources.settings
import com.metrolist.shared.generated.resources.spotifylyrics_sync_enable
import com.metrolist.shared.generated.resources.spotifylyrics_sync_enable_desc
import com.metrolist.shared.generated.resources.spotifylyrics_sync_id
import com.metrolist.shared.generated.resources.spotifylyrics_sync_id_empty_warning
import com.metrolist.shared.generated.resources.spotifylyrics_sync_id_hint
import com.metrolist.shared.generated.resources.spotifylyrics_sync_integration
import com.metrolist.shared.generated.resources.spotifylyrics_sync_status_active
import com.metrolist.shared.generated.resources.spotifylyrics_sync_status_inactive
import com.metrolist.shared.generated.resources.spotifylyrics_sync_url
import com.metrolist.shared.generated.resources.spotifylyrics_sync_url_desc
import com.metrolist.shared.generated.resources.spotifylyrics_sync_url_hint
import com.metrolist.shared.settings.Settings
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.settings.SettingsPageId
import com.metrolist.shared.ui.settings.SettingsTone
import com.metrolist.shared.ui.settings.SettingsUiRegistryBuilder
import com.metrolist.shared.ui.settings.integrationStatus
import com.metrolist.shared.ui.settings.settingsPageSubtitle
import org.jetbrains.compose.resources.stringResource

/**
 * Registers the SpotifyLyrics Sync settings page in Integrations.
 */
@Composable
internal fun SettingsUiRegistryBuilder.spotifyLyricsSyncPage(): SettingsPageId {
    val settings = Settings.shared
    var editingSyncId by remember(settings.spotifyLyricsSyncId) { mutableStateOf(settings.spotifyLyricsSyncId) }
    var editingSyncUrl by remember(settings.spotifyLyricsSyncUrl) { mutableStateOf(settings.spotifyLyricsSyncUrl) }
    val showIdWarning = settings.enableSpotifyLyricsSync && editingSyncId.isBlank()

    page(
        id = SettingsPageId.SPOTIFY_LYRICS_SYNC,
        title = stringResource(Res.string.spotifylyrics_sync_integration),
        subtitle =
            settingsPageSubtitle(
                stringResource(Res.string.spotifylyrics_sync_enable_desc),
                integrationStatus(settings.enableSpotifyLyricsSync, editingSyncId.takeIf { it.isNotBlank() }),
            ),
        icon = MetrolistIcons.Outlined.Lyrics,
        tone = SettingsTone.GREEN,
    ) {
        group("spotifyLyricsSyncOptions", stringResource(Res.string.settings)) {
            mainSwitch(
                id = "spotifyLyricsSyncEnabled",
                title = stringResource(Res.string.spotifylyrics_sync_enable),
                description = stringResource(Res.string.spotifylyrics_sync_enable_desc),
                checked = settings.enableSpotifyLyricsSync,
            ) { enabled ->
                if (enabled && editingSyncId.isBlank()) {
                    return@mainSwitch
                }
                settings.enableSpotifyLyricsSync = enabled
            }
        }
        group("spotifyLyricsSyncIdGroup", stringResource(Res.string.spotifylyrics_sync_id)) {
            custom("spotifyLyricsSyncIdField", stringResource(Res.string.spotifylyrics_sync_id)) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    OutlinedTextField(
                        value = editingSyncId,
                        onValueChange = { value ->
                            editingSyncId = value
                            settings.spotifyLyricsSyncId = value
                        },
                        label = { Text(stringResource(Res.string.spotifylyrics_sync_id_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (showIdWarning) {
                        Text(
                            text = stringResource(Res.string.spotifylyrics_sync_id_empty_warning),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
        group("spotifyLyricsSyncUrlGroup", stringResource(Res.string.spotifylyrics_sync_url)) {
            custom(
                "spotifyLyricsSyncUrlField",
                stringResource(Res.string.spotifylyrics_sync_url),
                description = stringResource(Res.string.spotifylyrics_sync_url_desc),
            ) {
                OutlinedTextField(
                    value = editingSyncUrl,
                    onValueChange = { value ->
                        editingSyncUrl = value
                        settings.spotifyLyricsSyncUrl = value
                    },
                    label = { Text(stringResource(Res.string.spotifylyrics_sync_url_hint)) },
                    supportingText = { Text(stringResource(Res.string.spotifylyrics_sync_url_desc)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
        group("spotifyLyricsSyncStatusGroup", stringResource(Res.string.information)) {
            val active = settings.enableSpotifyLyricsSync && editingSyncId.isNotBlank()
            action(
                id = "spotifyLyricsSyncStatus",
                title =
                    stringResource(
                        if (active) {
                            Res.string.spotifylyrics_sync_status_active
                        } else {
                            Res.string.spotifylyrics_sync_status_inactive
                        },
                    ),
                description =
                    if (active) {
                        "Sync ID: $editingSyncId"
                    } else {
                        stringResource(Res.string.spotifylyrics_sync_enable_desc)
                    },
                enabled = false,
            ) {}
        }
    }
    return SettingsPageId.SPOTIFY_LYRICS_SYNC
}
