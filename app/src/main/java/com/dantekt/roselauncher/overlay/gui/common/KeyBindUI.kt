package com.dantekt.roselauncher.overlay.gui.common

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dantekt.roselauncher.game.KeyBindManager
import com.dantekt.roselauncher.game.Module






@Composable
fun KeyBindRow(
    module: Module,
    modifier: Modifier = Modifier,
    label: String = "KeyBind",
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    bindTextColor: Color = MaterialTheme.colorScheme.primary,
    listeningText: String = "Press key...",
    noneText: String = "NONE"
) {
    val listening = KeyBindManager.listeningModule == module
    val bindLabel = when {
        listening -> listeningText
        module.keyBind == 0 -> noneText
        else -> KeyBindManager.keyName(module.keyBind)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = labelColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )

        if (!listening && module.keyBind != 0) {
            IconButton(
                onClick = { KeyBindManager.clearBind(module) },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear bind",
                    tint = labelColor.copy(alpha = 0.7f),
                    modifier = Modifier.size(14.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.size(24.dp))
        }

        Box(
            modifier = Modifier
                .border(
                    width = 1.dp,
                    color = if (listening) MaterialTheme.colorScheme.error else bindTextColor.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(6.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    if (listening) {
                        KeyBindManager.cancelListening()
                    } else {
                        KeyBindManager.startListening(module)
                    }
                }
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = bindLabel,
                color = if (listening) MaterialTheme.colorScheme.error else bindTextColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
