package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BusinessLogic
import com.example.data.GeneratedLinePhoto
import com.example.data.LinePhotoGenerator
import com.example.ui.AppUiState
import com.example.ui.components.WhatsAppSendDialog
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinePhotoSection(
    state: AppUiState,
    onGenerate: (lineName: String, targetBuildingId: String?) -> Unit,
    onClear: () -> Unit,
    onReorderPlaces: (lineName: String, orderedIds: List<String>) -> Unit = { _, _ -> },
    onShowToast: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val line = state.activeLine()
    val places = remember(state.db.buildings, state.db.paperEntries, state.db.customPlaceOrder, line) {
        val lineEntries = state.db.paperEntries.filter { it.lineName == line }
        val orderIds = BusinessLogic.orderedPlaceIdsForLine(state.db, lineEntries)
        BusinessLogic.dedupeBuildings(state.db.buildings.filter { it.lineName == line })
            .sortedBy { orderIds.indexOf(it.buildingId).let { idx -> if (idx == -1) Int.MAX_VALUE else idx } }
    }

    var targetBuildingId by remember { mutableStateOf<String?>(null) } // null = full line (separate photos)
    var menuExpanded by remember { mutableStateOf(false) }
    var pendingSharePhotos by remember { mutableStateOf<Pair<String, List<GeneratedLinePhoto>>?>(null) }
    var waitingForFreshPhoto by remember { mutableStateOf(false) }
    val photosNow = state.generatedPhotos

    androidx.compose.runtime.LaunchedEffect(photosNow) {
        if (waitingForFreshPhoto && photosNow.isNotEmpty()) {
            waitingForFreshPhoto = false
            val title = if (photosNow.size == 1) photosNow.first().title else "$line - ${photosNow.size} ફોટા"
            pendingSharePhotos = title to photosNow
        }
    }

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
                    "📋 આખી લાઇન (અલગ-અલગ ફોટા)"
                } else {
                    places.firstOrNull { it.buildingId == targetBuildingId }?.let { b ->
                        val p = when (b.type) {
                            "society" -> "🏘️ "
                            "shop" -> "🏪 "
                            else -> "🏢 "
                        }
                        "$p${b.buildingName}"
                    } ?: "📋 આખી લાઇન (અલગ-અલગ ફોટા)"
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
                        text = { Text("📋 આખી લાઇન (બિલ્ડિંગ/સોસાયટી અલગ ફોટા)", fontWeight = FontWeight.Bold) },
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
                onClick = {
                    waitingForFreshPhoto = true
                    onGenerate(line, targetBuildingId)
                },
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

            val photos = state.generatedPhotos
            if (photos.size > 1) {
                Text(
                    text = "કુલ ${photos.size} અલગ-અલગ ફોટા તૈયાર થયા છે",
                    color = EmeraldDark,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 12.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            pendingSharePhotos = "$line - ${photos.size} ફોટા" to photos
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share all", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("બધા શેર કરો", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            var okCount = 0
                            val stamp = System.currentTimeMillis() % 10000
                            photos.forEachIndexed { i, p ->
                                val fileName = "PREET_${BusinessLogic.todayIso()}_${stamp}_${i + 1}"
                                if (LinePhotoGenerator.saveBitmapToGallery(context, p.bitmap, fileName)) {
                                    okCount++
                                }
                            }
                            if (okCount == photos.size) onShowToast("બધા $okCount ફોટા ગેલેરીમાં સેવ થયા ✔", false)
                            else onShowToast("$okCount/${photos.size} ફોટા સેવ થયા", true)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = "Download all", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("બધા ડાઉનલોડ", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            photos.forEachIndexed { idx, photo ->
                if (idx > 0) HorizontalDivider(color = SlateBorder)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            color = Color(0xFFEFF6FF),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, RoyalNavy.copy(alpha = 0.3f)),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Text(
                                text = photo.title,
                                color = RoyalNavy,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (photos.size > 1) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${idx + 1}/${photos.size}",
                                    color = SlateMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = {
                                        val ids = photos.map { it.id }.toMutableList()
                                        val moved = ids.removeAt(idx)
                                        ids.add(idx - 1, moved)
                                        onReorderPlaces(line, ids)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                        contentDescription = "ઉપર ખસેડો",
                                        tint = if (idx > 0) RoyalNavy else SlateMuted.copy(alpha = 0.35f)
                                    )
                                }
                                IconButton(
                                    enabled = idx < photos.lastIndex,
                                    onClick = {
                                        val ids = photos.map { it.id }.toMutableList()
                                        val moved = ids.removeAt(idx)
                                        ids.add(idx + 1, moved)
                                        onReorderPlaces(line, ids)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "નીચે ખસેડો",
                                        tint = if (idx < photos.lastIndex) RoyalNavy else SlateMuted.copy(alpha = 0.35f)
                                    )
                                }
                            }
                        }
                    }

                    Image(
                        bitmap = photo.bitmap.asImageBitmap(),
                        contentDescription = "Generated photo ${photo.title}",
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
                                pendingSharePhotos = photo.title to listOf(photo)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("WhatsApp", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                val fileName = "PREET_${BusinessLogic.todayIso()}_${idx + 1}_${System.currentTimeMillis() % 10000}"
                                val saved = LinePhotoGenerator.saveBitmapToGallery(context, photo.bitmap, fileName)
                                if (saved) onShowToast("${photo.title} ગેલેરીમાં સેવ થયું ✔", false)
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

    pendingSharePhotos?.let { (shareTitle, shareList) ->
        WhatsAppSendDialog(
            title = "WhatsApp પર ફોટો મોકલો?",
            previewText = if (shareList.size == 1) {
                "📷 ${shareList.first().title}"
            } else {
                "📷 $shareTitle\n" + shareList.joinToString("\n") { "• ${it.title}" }
            },
            confirmLabel = if (shareList.size == 1) "WhatsApp પર ફોટો મોકલો" else "બધા ફોટા WhatsApp પર મોકલો",
            isPhoto = true,
            lockedGroupLink = state.db.lockedWhatsAppGroupLink,
            lockedGroupLabel = state.db.lockedWhatsAppGroupLabel,
            onSendDirect = {
                pendingSharePhotos = null
                LinePhotoGenerator.shareToWhatsApp(
                    context = context,
                    photos = shareList,
                    title = shareTitle,
                    lockedGroupLink = state.db.lockedWhatsAppGroupLink,
                    lockedGroupLabel = state.db.lockedWhatsAppGroupLabel
                )
            },
            onOpenLockedGroup = {
                BusinessLogic.openLockedWhatsAppGroup(
                    context = context,
                    lockedGroupLink = state.db.lockedWhatsAppGroupLink,
                    lockedGroupLabel = state.db.lockedWhatsAppGroupLabel
                )
            },
            onDismiss = { pendingSharePhotos = null }
        )
    }
}
