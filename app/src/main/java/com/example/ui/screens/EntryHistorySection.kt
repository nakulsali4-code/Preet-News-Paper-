package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BusinessLogic
import com.example.data.PaperEntry
import com.example.data.WhatsAppTargetStore
import com.example.ui.AppUiState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.HoldProgressBanner
import com.example.ui.components.PaperBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.UnlockedReorderBar
import com.example.ui.components.WhatsAppSendDialog
import com.example.ui.components.WhatsAppTargetDialog
import com.example.ui.components.holdToDragReorder
import com.example.ui.components.rememberHoldDragReorderState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText
import com.example.ui.theme.staffBgColor

private val historyWingBgPalette = listOf(
    Color(0xFFDBEAFE), // Soft Blue
    Color(0xFFDCFCE7), // Soft Green
    Color(0xFFFEF3C7), // Soft Amber
    Color(0xFFFCE7F3), // Soft Pink
    Color(0xFFEDE9FE), // Soft Violet
    Color(0xFFCFFAFE), // Soft Cyan
    Color(0xFFFFEDD5), // Soft Orange
    Color(0xFFECFCCB), // Soft Lime
)

private val historyWingAccentPalette = listOf(
    Color(0xFF1E40AF),
    Color(0xFF166534),
    Color(0xFF92400E),
    Color(0xFF9D174D),
    Color(0xFF5B21B6),
    Color(0xFF155E75),
    Color(0xFF9A3412),
    Color(0xFF3F6212),
)

private enum class HistoryFilter { ALL, NEW, TOGGLE }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EntryHistorySection(
    state: AppUiState,
    onEditEntry: (PaperEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onDeleteHouse: (buildingId: String, houseNumber: String) -> Unit,
    onReorderPlaces: (lineName: String, orderedIds: List<String>) -> Unit = { _, _ -> },
    onReorderHouses: (buildingId: String, orderedHouses: List<String>) -> Unit = { _, _ -> },
    canEditLockedWhatsAppGroup: Boolean = false,
    onSaveLockedWhatsAppGroup: ((link: String, label: String) -> Unit)? = null,
    onShowToast: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val db = state.db
    val line = state.activeLine()

    var searchQuery by remember { mutableStateOf("") }
    var historyFilter by remember { mutableStateOf(HistoryFilter.ALL) }
    val expandedBuildings = remember { mutableStateMapOf<String, Boolean>() }
    val expandedWings = remember { mutableStateMapOf<String, Boolean>() }

    var houseHistoryTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var deleteHouseCandidate by remember { mutableStateOf<Pair<String, String>?>(null) }
    var deleteEntryCandidate by remember { mutableStateOf<PaperEntry?>(null) }
    var showWhatsAppTargetDialog by remember { mutableStateOf(false) }
    var pendingWhatsAppText by remember { mutableStateOf<String?>(null) }
    var whatsAppTarget by remember { mutableStateOf(WhatsAppTargetStore.load(context)) }

    val placeDragState = rememberHoldDragReorderState()

    val canonicalIdMap = remember(db.buildings) { BusinessLogic.canonicalBuildingIdMap(db.buildings) }

    fun matchesFilter(e: PaperEntry): Boolean = when (historyFilter) {
        HistoryFilter.ALL -> true
        HistoryFilter.NEW -> !e.isStopped && e.remark != "TOGGLE"
        HistoryFilter.TOGGLE -> e.isStopped || e.remark == "TOGGLE"
    }

    // Deduplicated buildings / societies / shops on this line respecting customPlaceOrder and active filter
    val buildingsWithEntries = remember(db.buildings, db.paperEntries, db.customPlaceOrder, line, searchQuery, historyFilter, canonicalIdMap) {
        val q = searchQuery.trim().lowercase()
        val lineEntries = db.paperEntries.filter { it.lineName == line }
        val orderIds = BusinessLogic.orderedPlaceIdsForLine(db, lineEntries)
        val entriesByCanonical = lineEntries.groupBy { canonicalIdMap[it.buildingId] ?: it.buildingId }
        BusinessLogic.dedupeBuildings(db.buildings.filter { it.lineName == line })
            .filter { b ->
                val bEntries = entriesByCanonical[b.buildingId].orEmpty().filter(::matchesFilter)
                if (bEntries.isEmpty()) return@filter false
                if (q.isEmpty()) true
                else {
                    b.buildingName.lowercase().contains(q) || bEntries.any { e ->
                        "${e.houseNumber} ${e.workerName} ${e.custName} ${e.entryDate}".lowercase().contains(q)
                    }
                }
            }
            .sortedBy { orderIds.indexOf(it.buildingId).let { idx -> if (idx == -1) Int.MAX_VALUE else idx } }
    }

    val buildingMap = remember(buildingsWithEntries) {
        buildingsWithEntries.associateBy { it.buildingId }
    }
    val orderedBuildingIds = remember(buildingsWithEntries) {
        buildingsWithEntries.map { it.buildingId }.toMutableStateList()
    }
    val canReorderPlaces = searchQuery.isBlank() && orderedBuildingIds.size > 1

    fun swapPlaces(from: Int, to: Int) {
        if (from !in orderedBuildingIds.indices || to !in orderedBuildingIds.indices || from == to) return
        val moved = orderedBuildingIds.removeAt(from)
        orderedBuildingIds.add(to, moved)
    }

    fun commitPlaceOrder() {
        if (searchQuery.isBlank()) {
            onReorderPlaces(line, orderedBuildingIds.toList())
            onShowToast("ક્રમ સેવ થયો ✓ (લાઇન ફોટોમાં પણ અપડેટ થશે)", false)
        }
    }

    fun sendWhatsApp(text: String) {
        pendingWhatsAppText = text
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Search bar + Share Today WhatsApp button + Target Picker
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, SlateBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("શોધો (બિલ્ડિંગ, સોસાયટી, મકાન)", fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val today = BusinessLogic.todayIso()
                            val todays = db.paperEntries.filter {
                                (it.createdAt.ifBlank { it.entryDate }) == today && it.lineName == line
                            }
                            if (todays.isEmpty()) {
                                onShowToast("આજની કોઈ એન્ટ્રી નથી", true)
                            } else {
                                val text = todays.joinToString("\n\n") { entry ->
                                    val bType = db.buildings.firstOrNull { it.buildingId == entry.buildingId }?.type ?: "building"
                                    BusinessLogic.formatEntryWhatsAppText(entry, bType)
                                }
                                sendWhatsApp(text)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("history_whatsapp_today_button")
                    ) {
                        Icon(Icons.Rounded.Send, contentDescription = "WhatsApp today", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("આજની", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    if (canEditLockedWhatsAppGroup) {
                        Surface(
                            color = Color(0xFFECFDF5),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.55f))
                        ) {
                            IconButton(
                                onClick = { showWhatsAppTargetDialog = true },
                                modifier = Modifier.testTag("history_whatsapp_target_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "WhatsApp ગ્રુપ લોક કરો (નકુલ)",
                                    tint = EmeraldDark
                                )
                            }
                        }
                    }
                }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = {
                                historyFilter = if (historyFilter == HistoryFilter.NEW) HistoryFilter.ALL else HistoryFilter.NEW
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (historyFilter == HistoryFilter.NEW) RoyalNavy else Color(0xFFF1F5F9),
                                contentColor = if (historyFilter == HistoryFilter.NEW) Color.White else SlateText
                            ),
                            border = if (historyFilter == HistoryFilter.NEW) null else BorderStroke(1.dp, SlateBorder),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("history_filter_new_button")
                        ) {
                            Text("📝 નવા પેપરની એન્ટ્રી", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                historyFilter = if (historyFilter == HistoryFilter.TOGGLE) HistoryFilter.ALL else HistoryFilter.TOGGLE
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (historyFilter == HistoryFilter.TOGGLE) CrimsonRed else Color(0xFFF1F5F9),
                                contentColor = if (historyFilter == HistoryFilter.TOGGLE) Color.White else SlateText
                            ),
                            border = if (historyFilter == HistoryFilter.TOGGLE) null else BorderStroke(1.dp, SlateBorder),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("history_filter_toggle_button")
                        ) {
                            Text("🔄 ચાલુ / બંધ", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "↕ ક્રમ બદલવા 3 સેકન્ડ દબાવી રાખો",
                            color = Color(0xFFB45309),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "WA: ${whatsAppTarget.summaryGu()}",
                            color = EmeraldDark,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
            }
        }

        // Building / Society / Shop names list — hold 3s to drag & reorder
        if (orderedBuildingIds.isEmpty()) {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Text(
                    text = "આ લાઇનમાં કોઈ બિલ્ડિંગ કે સોસાયટીની એન્ટ્રી નથી.",
                    color = SlateMuted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            orderedBuildingIds.forEachIndexed { bIdx, bId ->
                val building = buildingMap[bId] ?: return@forEachIndexed
                val rawBEntries = remember(db.paperEntries, building.buildingId, canonicalIdMap) {
                    db.paperEntries.filter { (canonicalIdMap[it.buildingId] ?: it.buildingId) == building.buildingId }
                }
                val bEntries = remember(rawBEntries, historyFilter) {
                    rawBEntries
                        .filter(::matchesFilter)
                        .sortedByDescending { it.createdAt.ifBlank { it.entryDate } }
                }
                val preserveOrder = building.type != "building"
                val activeHouses = remember(rawBEntries, preserveOrder, db.customHouseOrder) {
                    BusinessLogic.computeActiveHouseMap(
                        entries = rawBEntries,
                        preserveOrderBuildingIds = if (preserveOrder) setOf(building.buildingId) else emptySet(),
                        customHouseOrder = db.customHouseOrder
                    )
                }
                val q = searchQuery.trim().lowercase()
                val filteredEntries = remember(bEntries, q) {
                    if (q.isEmpty() || building.buildingName.lowercase().contains(q)) bEntries
                    else bEntries.filter {
                        "${it.houseNumber} ${it.workerName} ${it.custName} ${it.entryDate}".lowercase().contains(q)
                    }
                }
                val isOpen = expandedBuildings[building.buildingId] == true || q.isNotEmpty()
                val isHoldingPlace = placeDragState.holdingKey == building.buildingId
                val isDraggingPlace = placeDragState.draggingKey == building.buildingId
                val isUnlockedPlace = placeDragState.unlockedKey == building.buildingId
                val prefix = when (building.type) {
                    "society" -> "🏘️ "
                    "shop" -> "🏪 "
                    else -> "🏢 "
                }

                // Per-building house order state (persists across wings cleanly)
                val buildingHouseOrder = remember(activeHouses) {
                    activeHouses.map { it.houseNumber }.toMutableStateList()
                }
                val houseByNo = remember(activeHouses) {
                    activeHouses.associateBy { it.houseNumber }
                }
                val houseDragState = rememberHoldDragReorderState()

                fun swapHousesInBuilding(houseA: String, houseB: String) {
                    val idxA = buildingHouseOrder.indexOf(houseA)
                    val idxB = buildingHouseOrder.indexOf(houseB)
                    if (idxA == -1 || idxB == -1 || idxA == idxB) return
                    val tmp = buildingHouseOrder[idxA]
                    buildingHouseOrder[idxA] = buildingHouseOrder[idxB]
                    buildingHouseOrder[idxB] = tmp
                }

                fun commitHouseOrder() {
                    onReorderHouses(building.buildingId, buildingHouseOrder.toList())
                    onShowToast("મકાનનો ક્રમ સેવ થયો ✓ (લાઇન ફોટોમાં પણ અપડેટ થશે)", false)
                }

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(
                        width = if (isDraggingPlace || isUnlockedPlace || isHoldingPlace) 2.dp else 1.2.dp,
                        color = when {
                            isDraggingPlace || isUnlockedPlace || isHoldingPlace -> AmberGold
                            isOpen -> RoyalNavy
                            else -> SlateBorder
                        }
                    ),
                    modifier = Modifier.holdToDragReorder(
                        key = building.buildingId,
                        index = bIdx,
                        itemCount = orderedBuildingIds.size,
                        state = placeDragState,
                        enabled = canReorderPlaces && !isOpen,
                        onMove = ::swapPlaces,
                        onCommit = ::commitPlaceOrder
                    )
                ) {
                    Column {
                        HoldProgressBanner(
                            visible = isHoldingPlace,
                            progress = placeDragState.holdProgress
                        )
                        if (isUnlockedPlace && canReorderPlaces) {
                            UnlockedReorderBar(
                                canMoveUp = bIdx > 0,
                                canMoveDown = bIdx < orderedBuildingIds.lastIndex,
                                onMoveUp = {
                                    swapPlaces(bIdx, bIdx - 1)
                                    commitPlaceOrder()
                                },
                                onMoveDown = {
                                    swapPlaces(bIdx, bIdx + 1)
                                    commitPlaceOrder()
                                },
                                onDone = { placeDragState.clearUnlock() },
                                tagPrefix = "reorder_place_${building.buildingId}"
                            )
                        }

                        // Building / Society clickable header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    when {
                                        isDraggingPlace || isUnlockedPlace -> Color(0xFFFEF3C7)
                                        isOpen -> Color(0xFFEFF6FF)
                                        else -> Color.White
                                    }
                                )
                                .clickable { expandedBuildings[building.buildingId] = !isOpen }
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (canReorderPlaces && !isOpen) {
                                Icon(
                                    imageVector = Icons.Rounded.DragIndicator,
                                    contentDescription = "3 સેકન્ડ દબાવીને ક્રમ બદલો",
                                    tint = if (isDraggingPlace || isUnlockedPlace) AmberGold else SlateMuted.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .size(20.dp)
                                        .padding(end = 4.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$prefix${building.buildingName}",
                                    color = RoyalNavy,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "ચાલુ ઘર: ${activeHouses.size} · કુલ એન્ટ્રી: ${bEntries.size}",
                                    color = SlateMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Icon(
                                imageVector = if (isOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = "Open building",
                                tint = RoyalNavy,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        // Expanded content: Active houses (by wing with distinct bg tint + 3s drag reorder) + Entry history
                        AnimatedVisibility(visible = isOpen) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (activeHouses.isNotEmpty()) {
                                    Text(
                                        text = "ચાલુ પેપર (${activeHouses.size} ઘર) · 3 સેકન્ડ દબાવી ખસેડો",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.5.sp,
                                        color = EmeraldDark
                                    )
                                    val isSociety = building.type == "society"
                                    val isShop = building.type == "shop"
                                    val hasCustomHouseOrder = !db.customHouseOrder[building.buildingId].isNullOrEmpty()
                                    val orderedActive = buildingHouseOrder.mapNotNull { houseByNo[it] }
                                    val grouped = orderedActive.groupBy { BusinessLogic.wingOfHouse(it.houseNumber) }
                                    val byWing = if (isSociety || isShop || hasCustomHouseOrder) {
                                        grouped
                                    } else {
                                        grouped.toSortedMap(BusinessLogic::compareGroupCodes)
                                    }
                                    var wingColorIdx = 0
                                    byWing.forEach { (wing, wHouses) ->
                                        val wBg = historyWingBgPalette[wingColorIdx % historyWingBgPalette.size]
                                        val wAccent = historyWingAccentPalette[wingColorIdx % historyWingAccentPalette.size]
                                        wingColorIdx++

                                        val wKey = "${building.buildingId}|$wing"
                                        val wOpen = expandedWings[wKey] ?: (byWing.size == 1 || q.isNotEmpty())
                                        val wHouseNumbers = wHouses.map { it.houseNumber }

                                        Surface(
                                            color = wBg,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.2.dp, wAccent.copy(alpha = 0.4f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { expandedWings[wKey] = !wOpen }
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    val grpText = when {
                                                        isShop -> "દુકાન"
                                                        wing.isEmpty() -> "બધા ઘર"
                                                        isSociety -> BusinessLogic.formatGroupLabel(wing, true)
                                                        else -> "WING $wing"
                                                    }
                                                    Text(
                                                        text = "$grpText · ${wHouses.size} ઘર",
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.sp,
                                                        color = wAccent
                                                    )
                                                    Icon(
                                                        imageVector = if (wOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                        contentDescription = "Expand wing",
                                                        tint = wAccent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                AnimatedVisibility(visible = wOpen) {
                                                    Column {
                                                        wHouses.forEachIndexed { hIdx, h ->
                                                            val hDragKey = "${building.buildingId}|${h.houseNumber}"
                                                            val isHoldingH = houseDragState.holdingKey == hDragKey
                                                            val isDraggingH = houseDragState.draggingKey == hDragKey
                                                            val isUnlockedH = houseDragState.unlockedKey == hDragKey
                                                            val (cn, cm) = BusinessLogic.customerInfoOf(db, h.buildingId, h.houseNumber)

                                                            Column(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .background(
                                                                        if (isDraggingH || isUnlockedH || isHoldingH) {
                                                                            Color(0xFFFEF3C7)
                                                                        } else if (hIdx % 2 == 0) {
                                                                            wBg
                                                                        } else {
                                                                            wBg.copy(alpha = 0.55f)
                                                                        }
                                                                    )
                                                                    .holdToDragReorder(
                                                                        key = hDragKey,
                                                                        index = hIdx,
                                                                        itemCount = wHouseNumbers.size,
                                                                        state = houseDragState,
                                                                        enabled = wHouseNumbers.size > 1,
                                                                        onMove = { from, to ->
                                                                            if (from in wHouseNumbers.indices && to in wHouseNumbers.indices) {
                                                                                swapHousesInBuilding(wHouseNumbers[from], wHouseNumbers[to])
                                                                            }
                                                                        },
                                                                        onCommit = ::commitHouseOrder
                                                                    )
                                                            ) {
                                                                HorizontalDivider(color = wAccent.copy(alpha = 0.25f))
                                                                HoldProgressBanner(
                                                                    visible = isHoldingH,
                                                                    progress = houseDragState.holdProgress
                                                                )
                                                                if (isUnlockedH && wHouseNumbers.size > 1) {
                                                                    UnlockedReorderBar(
                                                                        canMoveUp = hIdx > 0,
                                                                        canMoveDown = hIdx < wHouseNumbers.lastIndex,
                                                                        onMoveUp = {
                                                                            swapHousesInBuilding(wHouseNumbers[hIdx], wHouseNumbers[hIdx - 1])
                                                                            commitHouseOrder()
                                                                        },
                                                                        onMoveDown = {
                                                                            swapHousesInBuilding(wHouseNumbers[hIdx], wHouseNumbers[hIdx + 1])
                                                                            commitHouseOrder()
                                                                        },
                                                                        onDone = { houseDragState.clearUnlock() },
                                                                        tagPrefix = "reorder_house_${h.buildingId}_${h.houseNumber}"
                                                                    )
                                                                }
                                                                Row(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .padding(start = 2.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    IconButton(onClick = { houseHistoryTarget = h.buildingId to h.houseNumber }) {
                                                                        Icon(Icons.Rounded.History, contentDescription = "History", tint = RoyalNavy, modifier = Modifier.size(18.dp))
                                                                    }
                                                                    Column(modifier = Modifier.weight(1f)) {
                                                                        Text(
                                                                            text = h.houseNumber,
                                                                            fontWeight = FontWeight.ExtraBold,
                                                                            fontSize = 13.sp,
                                                                            color = SlateText
                                                                        )
                                                                        if (cn.isNotBlank() || cm.isNotBlank()) {
                                                                            Text(
                                                                                text = listOfNotNull(cn.takeIf { it.isNotBlank() }, cm.takeIf { it.isNotBlank() }).joinToString(" · "),
                                                                                fontSize = 10.sp,
                                                                                color = SlateMuted
                                                                            )
                                                                        }
                                                                        FlowRow(
                                                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                                                            modifier = Modifier.padding(top = 2.dp)
                                                                        ) {
                                                                            h.papers.forEach { PaperBadge(it) }
                                                                        }
                                                                    }
                                                                    IconButton(onClick = { sendWhatsApp(BusinessLogic.formatEntryWhatsAppText(h.lastEntry, building.type)) }) {
                                                                        Icon(Icons.Rounded.Send, contentDescription = "WhatsApp", tint = EmeraldDark, modifier = Modifier.size(18.dp))
                                                                    }
                                                                    IconButton(onClick = { onEditEntry(h.lastEntry) }) {
                                                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = Color(0xFFB45309), modifier = Modifier.size(18.dp))
                                                                    }
                                                                    IconButton(onClick = { deleteHouseCandidate = h.buildingId to h.houseNumber }) {
                                                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CrimsonRed, modifier = Modifier.size(18.dp))
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Entry History inside this Building/Society with Edit, Delete & WhatsApp
                                HorizontalDivider(color = SlateBorder)
                                Text(
                                    text = "📜 એન્ટ્રી ઇતિહાસ (${filteredEntries.size})",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    color = RoyalNavy
                                )
                                filteredEntries.take(60).forEach { e ->
                                    Surface(
                                        color = Color(0xFFF8FAFC),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.5f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(start = 10.dp, top = 6.dp, bottom = 4.dp, end = 2.dp)) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(end = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = e.houseNumber,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 12.sp
                                                    )
                                                    Surface(
                                                        color = staffBgColor(e.workerName.ifBlank { e.staffId }),
                                                        shape = RoundedCornerShape(5.dp)
                                                    ) {
                                                        Text(
                                                            text = e.workerName.ifBlank { e.staffId },
                                                            color = Color.White,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            fontSize = 9.sp,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = e.entryDate,
                                                    color = SlateMuted,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                StatusPill(isStopped = e.isStopped)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                FlowRow(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    e.activeOrStoppedPapers().forEach { PaperBadge(it) }
                                                }
                                                IconButton(onClick = { onEditEntry(e) }) {
                                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = Color(0xFFB45309), modifier = Modifier.size(18.dp))
                                                }
                                                IconButton(onClick = { deleteEntryCandidate = e }) {
                                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CrimsonRed, modifier = Modifier.size(18.dp))
                                                }
                                                IconButton(onClick = { sendWhatsApp(BusinessLogic.formatEntryWhatsAppText(e, building.type)) }) {
                                                    Icon(Icons.Rounded.Send, contentDescription = "WhatsApp", tint = EmeraldGreen, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // House History Modal Sheet
    houseHistoryTarget?.let { (bid, house) ->
        ModalBottomSheet(onDismissRequest = { houseHistoryTarget = null }) {
            val hEntries = db.paperEntries
                .filter { it.buildingId == bid && it.houseNumber == house }
                .sortedByDescending { it.createdAt.ifBlank { it.entryDate } }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "📜 $house · ઇતિહાસ (${hEntries.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = RoyalNavy
                )
                if (hEntries.isEmpty()) {
                    Text("કોઈ એન્ટ્રી નથી", color = SlateMuted)
                } else {
                    hEntries.forEach { e ->
                        HorizontalDivider(color = SlateBorder.copy(alpha = 0.5f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(e.entryDate, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Surface(
                                        color = staffBgColor(e.workerName.ifBlank { e.staffId }),
                                        shape = RoundedCornerShape(5.dp)
                                    ) {
                                        Text(
                                            text = e.workerName.ifBlank { e.staffId },
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 9.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                    modifier = Modifier.padding(top = 3.dp)
                                ) {
                                    StatusPill(isStopped = e.isStopped)
                                    e.activeOrStoppedPapers().forEach { PaperBadge(it) }
                                }
                            }
                            IconButton(onClick = {
                                val bType = db.buildings.firstOrNull { it.buildingId == e.buildingId }?.type ?: "building"
                                sendWhatsApp(BusinessLogic.formatEntryWhatsAppText(e, bType))
                            }) {
                                Icon(Icons.Rounded.Send, contentDescription = "WhatsApp", tint = EmeraldGreen)
                            }
                            IconButton(onClick = {
                                houseHistoryTarget = null
                                onEditEntry(e)
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = Color(0xFFB45309))
                            }
                            IconButton(onClick = { deleteEntryCandidate = e }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = CrimsonRed)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    pendingWhatsAppText?.let { msgText ->
        WhatsAppSendDialog(
            title = "WhatsApp પર મોકલો?",
            previewText = msgText,
            confirmLabel = "WhatsApp પર મોકલો",
            isPhoto = false,
            lockedGroupLink = db.lockedWhatsAppGroupLink,
            lockedGroupLabel = db.lockedWhatsAppGroupLabel,
            onSendDirect = {
                pendingWhatsAppText = null
                BusinessLogic.openWhatsAppDirectText(
                    context = context,
                    text = msgText,
                    lockedGroupLink = db.lockedWhatsAppGroupLink,
                    lockedGroupLabel = db.lockedWhatsAppGroupLabel
                )
            },
            onOpenLockedGroup = {
                BusinessLogic.openLockedWhatsAppGroup(
                    context = context,
                    lockedGroupLink = db.lockedWhatsAppGroupLink,
                    lockedGroupLabel = db.lockedWhatsAppGroupLabel
                )
            },
            onDismiss = { pendingWhatsAppText = null }
        )
    }

    if (showWhatsAppTargetDialog && canEditLockedWhatsAppGroup) {
        WhatsAppTargetDialog(
            initialGroupLink = db.lockedWhatsAppGroupLink,
            initialGroupLabel = db.lockedWhatsAppGroupLabel,
            onDismiss = { showWhatsAppTargetDialog = false },
            onSaved = { updated ->
                whatsAppTarget = updated
                showWhatsAppTargetDialog = false
            },
            onSaveLockedGroup = onSaveLockedWhatsAppGroup,
            onShowToast = onShowToast
        )
    }

    deleteHouseCandidate?.let { (bid, house) ->
        ConfirmActionDialog(
            title = "મકાન $house કાઢી નાખો?",
            message = "આ મકાનની બધી એન્ટ્રી અને ગ્રાહક વિગત કાઢી નાખવી છે?",
            confirmText = "હા, કાઢો",
            onDismiss = { deleteHouseCandidate = null },
            onConfirm = { onDeleteHouse(bid, house) }
        )
    }

    deleteEntryCandidate?.let { e ->
        ConfirmActionDialog(
            title = "એન્ટ્રી કાઢી નાખો?",
            message = "${e.buildingName} ${e.houseNumber} (${e.entryDate}) ની એન્ટ્રી કાઢવી છે?",
            confirmText = "હા, કાઢો",
            onDismiss = { deleteEntryCandidate = null },
            onConfirm = { onDeleteEntry(e.entryId) }
        )
    }
}
