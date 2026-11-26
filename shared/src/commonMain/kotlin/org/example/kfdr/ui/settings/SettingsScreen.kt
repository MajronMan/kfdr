package org.example.kfdr.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import org.example.kfdr.AppModel
import org.example.kfdr.model.RelockAfter
import org.example.kfdr.model.updateSettings
import org.example.kfdr.ui.theme.HRule
import org.example.kfdr.ui.theme.Kfdr
import org.example.kfdr.ui.theme.Lines
import org.example.kfdr.ui.theme.KfdrLogo
import org.example.kfdr.ui.theme.Palette
import org.example.kfdr.ui.theme.SheetHeader
import org.example.kfdr.ui.theme.RuledChoice
import org.example.kfdr.ui.theme.RuledSwitch
import org.example.kfdr.ui.theme.SectionLabel

/** The lock row's behaviour; supplied by the lock feature. */
data class LockToggle(
    val available: Boolean,
    val onRequestEnable: () -> Unit,
)

@Composable
fun SettingsScreen(model: AppModel, lock: LockToggle, onBack: () -> Unit) {
    val store by model.store.collectAsState()
    val settings = store.settings
    val locationDenied = settings.saveLocation && settings.askedForLocation && !model.platform.location.hasPermission()

    Column(Modifier.fillMaxSize().background(Palette.Sheet)) {
        SheetHeader("Settings", onBack)
        Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(30.dp),
        ) {
            Section("Lock") {
                val lockEnabled = lock.available || settings.lockEnabled
                SwitchRow(
                    title = "Lock with device passcode or biometrics",
                    checked = settings.lockEnabled,
                    enabled = lockEnabled,
                    onChange = { on ->
                        if (on) lock.onRequestEnable()
                        else model.update { s, _ -> s.updateSettings { it.copy(lockEnabled = false) } }
                    },
                )
                if (!lock.available) {
                    Nota("Set a screen lock on your phone first.")
                } else if (settings.lockEnabled) {
                    HRule(color = Palette.Rule)
                    Column(Modifier.padding(top = 12.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("Relock after", color = Palette.InkSoft)
                        RuledChoice(
                            options = listOf(
                                RelockAfter.Immediately to "AT ONCE",
                                RelockAfter.OneMinute to "1 MIN",
                                RelockAfter.FiveMinutes to "5 MIN",
                            ),
                            selected = settings.relockAfter,
                            onSelect = { option -> model.update { s, _ -> s.updateSettings { it.copy(relockAfter = option) } } },
                        )
                    }
                }
            }
            Section("Location") {
                SwitchRow(
                    title = "Save location with photos",
                    checked = settings.saveLocation,
                    onChange = { on -> model.update { s, _ -> s.updateSettings { it.copy(saveLocation = on) } } },
                )
                if (locationDenied) {
                    Nota("Location permission was denied, so nothing is saved. Allow it for kfdr in your phone's Settings.")
                }
            }
            Section("About") {
                Text(
                    "kfdr has no internet access. Your items, photos and notes never leave this phone. " +
                        "They aren't included in backups either.",
                    style = Kfdr.type.body,
                )
                Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    KfdrLogo(28.dp)
                    Text(
                        "made by collectif DRRH",
                        style = Kfdr.type.small,
                        modifier = Modifier.padding(start = 10.dp),
                    )
                }
            }
        }
    }
}

/** A lettered heading over a contour rule, the section's content beneath; open, not boxed. */
@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = Kfdr.type.itemName, modifier = Modifier.semantics { heading() })
        HRule(Lines.Contour)
        content()
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            title,
            style = Kfdr.type.body.copy(color = if (enabled) Palette.Ink else Palette.InkSoft),
            modifier = Modifier.weight(1f),
        )
        RuledSwitch(checked, enabled)
    }
}

/** A typed "N.B." under a setting that can't do its job. */
@Composable
private fun Nota(text: String) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("N.B. ") }
            append(text)
        },
        style = Kfdr.type.small.copy(color = Palette.Ink),
        modifier = Modifier.fillMaxWidth(),
    )
}
