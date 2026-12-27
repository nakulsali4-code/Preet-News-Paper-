package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BusinessLogic
import com.example.data.LinePhotoGenerator
import com.example.ui.AppUiState
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateBorder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinePhotoSection(
    state: AppUiState,
    onGenerate: (lineName: String, targetBuildingId: String?) -> Unit,
    onClear: () -> Unit,
    onShowToast: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val line = state.activeLine()
    val places = remember(state.db.buildings, state.db.paperEntries, line) {
        val lineEntries = state.db.paperEntries.filter { it.lineName == line }
        val orderIds = BusinessLogic.orderedPlaceIdsForLine(state.db, lineEntries)
        state.db.buildings
            .filter { it.lineName == line }
            .sortedBy { orderIds.indexOf(it.buildingId).let { idx -> if (idx == -1) Int.MAX_VALUE else idx } }
    }

    var targetBuildingId by remember { mutableStateOf<String?>(null) } // null = full line
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "📷 લાઇન લિસ્ટનો ફોટો ($line)",
                color = RoyalNavy,
                style = MaterialTheme.typography.titleMedium
            )

            ExposedDropdownMenuBox(
                expanded = menuExpanded,
                onExpandedChange = { menuExpanded = !menuExpanded }
            ) {
                val label = if (targetBuildingId == null) {
                    "📋 આખી લાઇન"
                } else {
                    places.firstOrNull { it.buildingId == targetBuildingId }?.let { b ->
                        val p = when (b.type) {
                            "society" -> "🏘️ "
                            "shop" -> "🏪 "
                            else -> "🏢 "
                        }
                        "$p${b.buildingName}"
                    } ?: "📋 આખી લાઇન"
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(menuExpanded) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("📋 આખી લાઇન", fontWeight = FontWeight.Bold) },
                        onClick = {
                            targetBuildingId = null
                            menuExpanded = false
                        }
                    )
                    places.forEach { b ->
                        val p = when (b.type) {
                            "society" -> "🏘️ "
                            "shop" -> "🏪 "
                            else -> "🏢 "
                        }
                        DropdownMenuItem(
                            text = { Text("$p${b.buildingName}") },
                            onClick = {
                                targetBuildingId = b.buildingId
                                menuExpanded = false
                            }
                        )
                    }
                }
            }

            Button(
                onClick = { onGenerate(line, targetBuildingId) },
                colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
            ) {
                Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("ફોટો બનાવો", fontWeight = FontWeight.ExtraBold)
            }

            state.generatedPhoto?.let { bitmap ->
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Generated line list photo",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            LinePhotoGenerator.shareBitmap(context, bitmap, state.generatedPhotoTitle.ifBlank { "લાઇન લિસ્ટ" })
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("શેર", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            val fileName = "PREET_${BusinessLogic.todayIso()}_${System.currentTimeMillis() % 10000}"
                            val saved = LinePhotoGenerator.saveBitmapToGallery(context, bitmap, fileName)
                            if (saved) onShowToast("ગેલેરીમાં સેવ થયું ✔", false)
                            else onShowToast("સેવ ન થયું", true)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = "Download", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ડાઉનલોડ", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
