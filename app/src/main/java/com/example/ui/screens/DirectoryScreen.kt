package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Building
import com.example.data.BusinessLogic
import com.example.data.Society
import com.example.ui.AppUiState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SkySoft
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted

@Composable
fun DirectoryScreen(
    state: AppUiState,
    onSaveWings: (buildingId: String, wingsRaw: String) -> Unit,
    onDeleteBuilding: (String) -> Unit,
    onDeleteSociety: (String) -> Unit
) {
    val db = state.db
    val line = state.activeLine()
    var showSocieties by remember { mutableStateOf(false) }
    var deleteBuildingTarget by remember { mutableStateOf<Building?>(null) }
    var deleteSocietyTarget by remember { mutableStateOf<Society?>(null) }

    val lineBuildings = remember(db.buildings, db.paperEntries, db.customPlaceOrder, line) {
        val lineEntries = db.paperEntries.filter { it.lineName == line }
        val orderIds = BusinessLogic.orderedPlaceIdsForLine(db, lineEntries)
        BusinessLogic.dedupeBuildings(db.buildings.filter { it.lineName == line })
            .sortedBy { orderIds.indexOf(it.buildingId).let { idx -> if (idx == -1) Int.MAX_VALUE else idx } }
    }
    val lineSocieties = remember(db.societies, line) {
        db.societies
            .filter { it.lineName.isBlank() || it.lineName == line }
            .distinctBy { it.societyName.trim().lowercase() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showSocieties = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (!showSocieties) RoyalNavy else Color.White,
                        contentColor = if (!showSocieties) Color.White else RoyalNavy
                    ),
                    border = if (!showSocieties) null else BorderStroke(1.dp, SlateBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("બિલ્ડિંગ (${lineBuildings.size})", fontWeight = FontWeight.ExtraBold)
                }
                Button(
                    onClick = { showSocieties = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (showSocieties) RoyalNavy else Color.White,
                        contentColor = if (showSocieties) Color.White else RoyalNavy
                    ),
                    border = if (showSocieties) null else BorderStroke(1.dp, SlateBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("સોસાયટી (${lineSocieties.size})", fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        if (!showSocieties) {
            if (lineBuildings.isEmpty()) {
                item {
                    Text("આ લાઇનમાં કોઈ બિલ્ડિંગ નથી.", color = SlateMuted, modifier = Modifier.padding(16.dp))
                }
            } else {
                items(lineBuildings, key = { it.buildingId }) { b ->
                    val isSociety = b.type == "society"
                    var wingsDraft by remember(b.buildingId, b.wings) {
                        mutableStateOf(b.wings.joinToString(",") { BusinessLogic.formatGroupEditableValue(it, isSociety) })
                    }
                    val activeCount = remember(db.paperEntries, b.buildingId) {
                        BusinessLogic.computeActiveHouseMap(db.paperEntries.filter { it.buildingId == b.buildingId }).size
                    }
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, SlateBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    val prefix = when (b.type) {
                                        "society" -> "🏘️ "
                                        "shop" -> "🏪 "
                                        else -> "🏢 "
                                    }
                                    Text("$prefix${b.buildingName}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(color = SkySoft, shape = RoundedCornerShape(6.dp)) {
                                            Text(b.lineName, fontSize = 10.sp, color = RoyalNavy, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                        Text("ચાલુ ઘર: $activeCount", fontSize = 11.sp, color = EmeraldDark, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (b.buildingId != "88d53f44") {
                                    IconButton(onClick = { deleteBuildingTarget = b }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CrimsonRed)
                                    }
                                }
                            }
                            if (b.type != "shop") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = wingsDraft,
                                        onValueChange = { wingsDraft = it.uppercase() },
                                        label = { Text(if (isSociety) "ગલી નંબર: 1,2,3" else "વિંગ A,B,C") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = { onSaveWings(b.buildingId, wingsDraft) },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.heightIn(min = 50.dp)
                                    ) {
                                        Text(if (isSociety) "ગલી સેવ" else "વિંગ સેવ", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (lineSocieties.isEmpty()) {
                item {
                    Text("હજુ કોઈ સોસાયટી ઉમેરેલ નથી.", color = SlateMuted, modifier = Modifier.padding(16.dp))
                }
            } else {
                items(lineSocieties, key = { it.societyId }) { s ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, SlateBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("🏘️ ${s.societyName}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                if (s.area.isNotBlank()) {
                                    Text(s.area, style = MaterialTheme.typography.bodySmall, color = SlateMuted)
                                }
                            }
                            IconButton(onClick = { deleteSocietyTarget = s }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CrimsonRed)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    deleteBuildingTarget?.let { b ->
        ConfirmActionDialog(
            title = "બિલ્ડિંગ કાઢી નાખો?",
            message = "${b.buildingName} કાઢી નાખવું છે?",
            confirmText = "હા, કાઢો",
            onDismiss = { deleteBuildingTarget = null },
            onConfirm = { onDeleteBuilding(b.buildingId) }
        )
    }

    deleteSocietyTarget?.let { s ->
        ConfirmActionDialog(
            title = "સોસાયટી કાઢી નાખો?",
            message = "${s.societyName} કાઢી નાખવી છે?",
            confirmText = "હા, કાઢો",
            onDismiss = { deleteSocietyTarget = null },
            onConfirm = { onDeleteSociety(s.societyId) }
        )
    }
}
