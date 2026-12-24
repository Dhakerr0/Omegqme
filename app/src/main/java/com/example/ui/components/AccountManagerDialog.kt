package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.RegionCurrency
import com.example.data.model.UserProfileDoc
import com.example.ui.theme.DsRadius
import com.example.ui.theme.DsSize
import com.example.ui.theme.DsSpace
import com.example.ui.theme.DsStroke

@Composable
fun AccountManagerDialog(
    profile: UserProfileDoc?,
    region: RegionCurrency,
    linkedStoresCount: Int,
    activeThemeName: String,
    onSaveDisplayName: (String) -> Unit,
    onRegionSelected: (RegionCurrency) -> Unit,
    onOpenStore: () -> Unit,
    onManageStores: () -> Unit,
    onClearCache: () -> Unit,
    onDeleteAccountData: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var nameDraft by remember(profile?.displayName) { mutableStateOf(profile?.displayName.orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }

    val accId = profile?.accountId ?: "000000000"
    val accNum = profile?.accountNumber?.let { "#$it" }.orEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.ManageAccounts,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = { Text("Account Manager") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(DsSpace.md),
            ) {
                // Sequential ID summary
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(DsRadius.sm),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            cm?.setPrimaryClip(ClipData.newPlainText("Account ID", accId))
                            Toast.makeText(context, "Copied ID: $accId", Toast.LENGTH_SHORT).show()
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(DsSpace.md),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ACCOUNT ID $accNum",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = accId,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            profile?.equippedTitle?.takeIf { it.isNotBlank() }?.let { title ->
                                Text(
                                    text = "Title: $title • ${profile.aiBoostCredits} AI tickets",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                            profile?.email?.takeIf { it.isNotBlank() }?.let { email ->
                                Text(
                                    text = email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = "Copy Account ID",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Edit Display Name
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it.take(40) },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_name_input"),
                )
                Button(
                    onClick = { onSaveDisplayName(nameDraft) },
                    enabled = nameDraft.isNotBlank() && nameDraft.trim() != (profile?.displayName ?: ""),
                    shape = RoundedCornerShape(DsRadius.sm),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(DsSize.compactButton)
                        .testTag("save_display_name_button"),
                ) {
                    Text("Save Name")
                }

                // Region / Currency
                Column {
                    Text(
                        text = "Currency / Region",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(DsSpace.xs))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RegionCurrency.entries.forEach { curr ->
                            FilterChip(
                                selected = region == curr,
                                onClick = { onRegionSelected(curr) },
                                label = { Text(curr.code, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary,
                                ),
                            )
                        }
                    }
                }

                HairlineDivider()

                // Quick Control Rows
                ManagerActionRow(
                    icon = Icons.Outlined.Palette,
                    title = "Theme & Store ($activeThemeName)",
                    subtitle = "${profile?.coinBalance ?: 0L} coins • ${if (profile?.adFree == true) "Ad-Free active" else "Ads enabled"}",
                    onClick = {
                        onDismiss()
                        onOpenStore()
                    },
                )
                ManagerActionRow(
                    icon = Icons.Rounded.Link,
                    title = "Linked Game Stores ($linkedStoresCount)",
                    subtitle = "Steam, Epic, GOG, Console & Mobile",
                    onClick = {
                        onDismiss()
                        onManageStores()
                    },
                )
                ManagerActionRow(
                    icon = Icons.Outlined.CleaningServices,
                    title = "Clear Offline Cache",
                    subtitle = "Refresh locally cached drops and deals",
                    onClick = onClearCache,
                )

                HairlineDivider()

                // Account Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DsSpace.sm),
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onSignOut()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(DsSize.compactButton),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Sign Out", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = { confirmDelete = true },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(DsSize.compactButton)
                            .testTag("delete_account_data_button"),
                    ) {
                        Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Delete Data", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete Account Data?") },
            text = {
                Text(
                    "This deletes your omegame profile, coin balance, and public player card from Firestore and signs you out.",
                    style = MaterialTheme.typography.bodySmall,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDelete = false
                        onDismiss()
                        onDeleteAccountData()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text("Delete & Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ManagerActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(DsRadius.sm))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(DsStroke.hairline, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(DsRadius.sm))
            .clickable(onClick = onClick)
            .padding(horizontal = DsSpace.md, vertical = DsSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(DsSpace.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
