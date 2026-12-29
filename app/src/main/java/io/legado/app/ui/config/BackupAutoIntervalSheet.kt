package io.legado.app.ui.config

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.legado.app.R
import io.legado.app.ui.design.components.NgSettingsTrailing
import io.legado.app.ui.design.components.compose.NgBottomDrawerSurface
import io.legado.app.ui.design.components.compose.NgCompactSettingsDivider
import io.legado.app.ui.design.components.compose.NgCompactSettingsGroup
import io.legado.app.ui.design.components.compose.NgCompactSettingsItem
import io.legado.app.ui.design.components.compose.NgFormField
import io.legado.app.ui.design.theme.NgTheme

private val AUTO_BACKUP_INTERVAL_OPTIONS = listOf(1, 3, 5, 10, 15, 30)

/** WebDAV 自动备份周期选择：内置 1/3/5/10/15/30 天，并支持自定义天数。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BackupAutoIntervalSheet(
    currentDays: Int,
    onSelected: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var customInput by remember { mutableStateOf("") }
    val customDays = customInput.toIntOrNull()?.takeIf { it > 0 }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        shape = RectangleShape,
        dragHandle = null,
    ) {
        NgBottomDrawerSurface(Modifier.fillMaxWidth()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Text(
                    text = stringResource(R.string.auto_backup_interval),
                    color = Color(NgTheme.colors.onSurface),
                    fontSize = 22.sp,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
                NgCompactSettingsGroup {
                    AUTO_BACKUP_INTERVAL_OPTIONS.forEachIndexed { index, days ->
                        NgCompactSettingsItem(
                            title = stringResource(R.string.auto_backup_interval_summary, days),
                            trailing = NgSettingsTrailing.VALUE,
                            onClick = {
                                onSelected(days)
                                onDismiss()
                            },
                        )
                        if (index < AUTO_BACKUP_INTERVAL_OPTIONS.lastIndex) {
                            NgCompactSettingsDivider()
                        }
                    }
                }
                NgFormField(
                    label = stringResource(R.string.auto_backup_interval_custom),
                    value = customInput,
                    onValueChange = { customInput = it.filter(Char::isDigit).take(3) },
                    placeholder = "1 - 365",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = if (customDays == null && customInput.isNotEmpty()) {
                        "1 - 365"
                    } else {
                        null
                    },
                    isError = customInput.isNotEmpty() && customDays == null,
                    modifier = Modifier.padding(top = 16.dp),
                )
                if (customDays != null) {
                    NgCompactSettingsGroup(modifier = Modifier.padding(top = 12.dp)) {
                        NgCompactSettingsItem(
                            title = stringResource(R.string.auto_backup_interval_summary, customDays),
                            trailing = NgSettingsTrailing.VALUE,
                            onClick = {
                                onSelected(customDays)
                                onDismiss()
                            },
                        )
                    }
                }
            }
        }
    }
}
