package com.uv.picnexa.features.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.uv.picnexa.core.design.PicnexaTopBar
import com.uv.picnexa.core.theme.brandGold

@Composable
fun GestureCustomizationScreen(
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var swipeRightAction by remember { mutableStateOf("Next Photo") }
    var swipeLeftAction by remember { mutableStateOf("Move to Trash") }
    var swipeUpAction by remember { mutableStateOf("Add to Favorites") }
    var swipeDownAction by remember { mutableStateOf("Hide Photo") }

    var sensitivity by remember { mutableFloatStateOf(0.7f) }
    var hapticFeedbackEnabled by remember { mutableStateOf(true) }
    var accidentalProtectionEnabled by remember { mutableStateOf(true) }

    val actionOptions = listOf("Next Photo", "Move to Trash", "Add to Favorites", "Hide Photo", "Share", "Do Nothing")

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            PicnexaTopBar(
                title = "Gesture Preferences"
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            // Interactive Preview Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Swipe,
                            contentDescription = null,
                            tint = brandGold(),
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Interactive Gesture Preview",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Swipe in any direction to test actions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action mappings
            Text(
                text = "SWIPE ACTIONS",
                style = MaterialTheme.typography.labelSmall,
                color = brandGold(),
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            GestureOptionRow("Swipe Right", swipeRightAction, actionOptions) { swipeRightAction = it }
            GestureOptionRow("Swipe Left", swipeLeftAction, actionOptions) { swipeLeftAction = it }
            GestureOptionRow("Swipe Up", swipeUpAction, actionOptions) { swipeUpAction = it }
            GestureOptionRow("Swipe Down", swipeDownAction, actionOptions) { swipeDownAction = it }

            Spacer(modifier = Modifier.height(24.dp))

            // Sensitivity Slider
            Text(
                text = "GESTURE SENSITIVITY",
                style = MaterialTheme.typography.labelSmall,
                color = brandGold(),
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Slider(
                value = sensitivity,
                onValueChange = { sensitivity = it },
                colors = SliderDefaults.colors(thumbColor = brandGold(), activeTrackColor = brandGold()),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Toggles
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "Haptic Feedback", style = MaterialTheme.typography.titleMedium)
                    Text(text = "Vibrate on gesture completion", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = hapticFeedbackEnabled,
                    onCheckedChange = { hapticFeedbackEnabled = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = brandGold())
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "Accidental Swipe Protection", style = MaterialTheme.typography.titleMedium)
                    Text(text = "Require confirmed drag distance", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = accidentalProtectionEnabled,
                    onCheckedChange = { accidentalProtectionEnabled = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = brandGold())
                )
            }
        }
    }
}

@Composable
fun GestureOptionRow(
    label: String,
    currentSelection: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)

        Box {
            TextButton(onClick = { expanded = true }) {
                Text(text = currentSelection, color = brandGold(), fontWeight = FontWeight.Bold)
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onSelect(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}
