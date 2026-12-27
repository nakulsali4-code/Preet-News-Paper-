package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Save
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConstants
import com.example.data.Building
import com.example.data.BusinessLogic
import com.example.data.PaperEntry
import com.example.ui.AppUiState
import com.example.ui.components.DatePickerField
import com.example.ui.components.PaperToggleChip
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SkySoft
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText

private enum class EntryMode { NONE, NEW, TOGGLE, HISTORY, PHOTO }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryScreen(
    state: AppUiState,
    onAddSociety: (name: String, line: String, galisRaw: String) -> Building?,
    onAddBuilding: (name: String, line: String, type: String, wingsRaw: String, floors: Int) -> Building?,
    onAddWings: (buildingId: String, wingsRaw: String) -> Unit,
    onSaveEntries: (
        editId: String?,
        entryDate: String,
        lineName: String,
        buildingId: String,
        wing: String,
        rawHouseInput: String,
        selectedPapers: List<String>,
        isStop: Boolean,
        resumeDate: String?,
        custName: String,
        custMobile: String
    ) -> Boolean,
    onStartEdit: (PaperEntry) -> Unit,
    onClearEdit: () -> Unit,
    onDeleteEntry: (String) -> Unit,
    onDeleteHouse: (buildingId: String, houseNumber: String) -> Unit,
    onGeneratePhoto: (lineName: String, targetBuildingId: String?) -> Unit,
    onClearPhoto: () -> Unit,
    onShowToast: (String, Boolean) -> Unit
) {
    val db = state.db
    val activeLine = state.activeLine()

    var mode by remember { mutableStateOf(EntryMode.NONE) }
    var entryPlaceType by remember { mutableStateOf("building") } // "society", "building", "shop"
    var editId by remember { mutableStateOf<String?>(null) }
    var entryDate by remember { mutableStateOf(BusinessLogic.todayIso()) }
    var toggleAction by remember { mutableStateOf("બંધ") } // "બંધ" or "resume"
    var resumeDate by remember { mutableStateOf("") }
    var selectedBuildingId by remember { mutableStateOf("") }
    var selectedWing by remember { mutableStateOf("") }
    var houseInput by remember { mutableStateOf("") }
    var pickedHouseForToggle by remember { mutableStateOf("") }
    var custName by remember { mutableStateOf("") }
    var custMobile by remember { mutableStateOf("") }
    val selectedPapers = remember { mutableStateListOf<String>() }

    // Inline add forms
    var showNewSocietyForm by remember { mutableStateOf(false) }
    var newSocietyName by remember { mutableStateOf("") }
    var newSocietyGalis by remember { mutableStateOf("") }
    var showNewBuildingForm by remember { mutableStateOf(false) }
    var newBldgName by remember { mutableStateOf("") }
    var newBldgType by remember { mutableStateOf("building") }
    var newBldgWings by remember { mutableStateOf("") }
    var newBldgFloors by remember { mutableStateOf("10") }
    var showNewWingForm by remember { mutableStateOf(false) }
    var newWingInput by remember { mutableStateOf("") }

    // Load editing entry when triggered from Dashboard/History
    LaunchedEffect(state.editingEntry) {
        val e = state.editingEntry ?: return@LaunchedEffect
        mode = if (e.isStopped) EntryMode.TOGGLE else EntryMode.NEW
        editId = e.entryId
        entryDate = e.entryDate
        toggleAction = if (e.isStopped) "બંધ" else "resume"
        resumeDate = ""
        selectedBuildingId = e.buildingId
        entryPlaceType = db.buildings.firstOrNull { it.buildingId == e.buildingId }?.type ?: "building"
        selectedWing = ""
        houseInput = e.houseNumber
        pickedHouseForToggle = e.houseNumber
        val (cName, cMob) = BusinessLogic.customerInfoOf(db, e.buildingId, e.houseNumber)
        custName = cName
        custMobile = cMob
        selectedPapers.clear()
        selectedPapers.addAll(e.activeOrStoppedPapers())
        showNewSocietyForm = false
        showNewBuildingForm = false
        showNewWingForm = false
    }

    val linePlacesAll = remember(db.buildings, db.paperEntries, activeLine, mode) {
        val all = db.buildings.filter { it.lineName == activeLine }
        if (mode == EntryMode.TOGGLE) {
            val lineEntries = db.paperEntries.filter { it.lineName == activeLine }
            val orderIds = BusinessLogic.orderedPlaceIdsForLine(db, lineEntries)
            all.filter { b -> lineEntries.any { it.buildingId == b.buildingId } }
                .sortedBy { orderIds.indexOf(it.buildingId).let { idx -> if (idx == -1) Int.MAX_VALUE else idx } }
        } else all // Preserve exact insertion order
    }

    val linePlaces = remember(linePlacesAll, mode, entryPlaceType) {
        if (mode == EntryMode.NEW) linePlacesAll.filter { it.type == entryPlaceType }
        else linePlacesAll
    }

    LaunchedEffect(linePlaces, mode, entryPlaceType) {
        if (selectedBuildingId.isBlank() || linePlaces.none { it.buildingId == selectedBuildingId }) {
            selectedBuildingId = linePlaces.firstOrNull()?.buildingId.orEmpty()
        }
    }

    val currentBuilding = remember(linePlaces, selectedBuildingId) {
        linePlaces.firstOrNull { it.buildingId == selectedBuildingId }
    }

    val availableHousesForToggle = remember(db.paperEntries, selectedBuildingId, selectedWing, toggleAction, mode, currentBuilding) {
        if (mode != EntryMode.TOGGLE || selectedBuildingId.isBlank()) emptyList()
        else {
            val preserveOrder = currentBuilding?.type != "building"
            BusinessLogic.computeHouseStates(
                entries = db.paperEntries.filter { it.buildingId == selectedBuildingId },
                preserveOrder = preserveOrder
            )
                .filter { st ->
                    val eligible = if (toggleAction == "બંધ") st.active else st.stopped
                    eligible.isNotEmpty() && (selectedWing.isBlank() || BusinessLogic.wingOfHouse(st.houseNumber) == selectedWing.uppercase())
                }
        }
    }

    val allowedPapers = remember(availableHousesForToggle, pickedHouseForToggle, toggleAction, mode) {
        if (mode != EntryMode.TOGGLE) null
        else {
            val st = availableHousesForToggle.firstOrNull { it.houseNumber == pickedHouseForToggle }
            if (st == null) emptyList()
            else if (toggleAction == "બંધ") st.active else st.stopped
        }
    }

    fun resetForm() {
        editId = null
        onClearEdit()
        entryDate = BusinessLogic.todayIso()
        resumeDate = ""
        houseInput = ""
        pickedHouseForToggle = ""
        custName = ""
        custMobile = ""
        selectedPapers.clear()
        showNewSocietyForm = false
        showNewBuildingForm = false
        showNewWingForm = false
    }

    BackHandler(enabled = mode != EntryMode.NONE || editId != null) {
        resetForm()
        mode = EntryMode.NONE
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Show 4-button mode box ONLY when idle so selected mode uses the full screen
        if (mode == EntryMode.NONE && editId == null) {
        item {
            val isIdle = true
            val btnMinHeight = 72.dp
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(2.dp, RoyalNavy.copy(alpha = 0.25f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(if (isIdle) 14.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isIdle) 12.dp else 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (isIdle) 10.dp else 8.dp)
                    ) {
                        ModeButton(
                            text = "📝 નવી એન્ટ્રી",
                            selected = mode == EntryMode.NEW,
                            containerColor = RoyalNavy,
                            minHeight = btnMinHeight,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("entry_mode_new"),
                            onClick = {
                                if (mode == EntryMode.NEW && editId == null) {
                                    mode = EntryMode.NONE
                                } else {
                                    resetForm()
                                    mode = EntryMode.NEW
                                }
                            }
                        )
                        ModeButton(
                            text = "🔄 ચાલુ / બંધ",
                            selected = mode == EntryMode.TOGGLE,
                            containerColor = Color(0xFF1E293B),
                            minHeight = btnMinHeight,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("entry_mode_toggle"),
                            onClick = {
                                if (mode == EntryMode.TOGGLE && editId == null) {
                                    mode = EntryMode.NONE
                                } else {
                                    resetForm()
                                    toggleAction = "બંધ"
                                    mode = EntryMode.TOGGLE
                                }
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (isIdle) 10.dp else 8.dp)
                    ) {
                        ModeButton(
                            text = "📜 ઇતિહાસ",
                            selected = mode == EntryMode.HISTORY,
                            containerColor = AmberGold,
                            contentColor = SlateText,
                            minHeight = btnMinHeight,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("entry_mode_history"),
                            onClick = {
                                mode = if (mode == EntryMode.HISTORY) EntryMode.NONE else EntryMode.HISTORY
                            }
                        )
                        ModeButton(
                            text = "📷 લાઇન ફોટો",
                            selected = mode == EntryMode.PHOTO,
                            containerColor = EmeraldGreen,
                            minHeight = btnMinHeight,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("entry_mode_photo"),
                            onClick = {
                                mode = if (mode == EntryMode.PHOTO) EntryMode.NONE else EntryMode.PHOTO
                            }
                        )
                    }
                }
            }
        }
        }


        // Entry Form (New OR Stop/Resume)
        if (mode == EntryMode.NEW || mode == EntryMode.TOGGLE) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Form header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        resetForm()
                                        mode = EntryMode.NONE
                                    },
                                    modifier = Modifier.testTag("entry_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "પાછા જાઓ",
                                        tint = RoyalNavy
                                    )
                                }
                                Text(
                                    text = when {
                                        editId != null -> "એન્ટ્રી સુધારો ($editId)"
                                        mode == EntryMode.TOGGLE -> "પેપર ચાલુ / બંધ"
                                        else -> "નવી પેપર એન્ટ્રી"
                                    },
                                    color = RoyalNavy,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Surface(
                                color = SkySoft,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "કુલ: ${selectedPapers.size}",
                                    color = RoyalNavy,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        // Prominent Save / Reset buttons at the top (matching v29)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val isStop = mode == EntryMode.TOGGLE && toggleAction == "બંધ"
                                    val isShopNew = mode == EntryMode.NEW && entryPlaceType == "shop"
                                    val finalHouse = when {
                                        mode == EntryMode.TOGGLE -> pickedHouseForToggle
                                        isShopNew -> currentBuilding?.buildingName.orEmpty()
                                        else -> houseInput
                                    }
                                    val ok = onSaveEntries(
                                        editId,
                                        entryDate,
                                        activeLine,
                                        selectedBuildingId,
                                        if (mode == EntryMode.TOGGLE || isShopNew) "" else selectedWing,
                                        finalHouse,
                                        selectedPapers.toList(),
                                        isStop,
                                        if (isStop && resumeDate.isNotBlank()) resumeDate else null,
                                        custName,
                                        custMobile
                                    )
                                    if (ok) {
                                        resetForm()
                                        mode = EntryMode.NONE
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .heightIn(min = 50.dp)
                                    .testTag("entry_save_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("એન્ટ્રી સેવ કરો", fontWeight = FontWeight.ExtraBold)
                            }
                            OutlinedButton(
                                onClick = {
                                    resetForm()
                                    mode = EntryMode.NONE
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(0.7f)
                                    .heightIn(min = 50.dp)
                            ) {
                                Text("રદ", fontWeight = FontWeight.Bold)
                            }
                        }

                        // Toggle mode selector (Stop vs Resume)
                        if (mode == EntryMode.TOGGLE) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        toggleAction = "બંધ"
                                        pickedHouseForToggle = ""
                                        selectedPapers.clear()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (toggleAction == "બંધ") CrimsonRed else Color(0xFFE2E8F0),
                                        contentColor = if (toggleAction == "બંધ") Color.White else SlateText
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("⛔ પેપર બંધ", fontWeight = FontWeight.ExtraBold)
                                }
                                Button(
                                    onClick = {
                                        toggleAction = "resume"
                                        pickedHouseForToggle = ""
                                        selectedPapers.clear()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (toggleAction == "resume") EmeraldDark else Color(0xFFE2E8F0),
                                        contentColor = if (toggleAction == "resume") Color.White else SlateText
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("▶️ પેપર ચાલુ", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }

                        // Date picker + future date reminder hint
                        DatePickerField(
                            label = "તારીખ (Entry Date) *",
                            dateIso = entryDate,
                            onDateSelected = { entryDate = it },
                            testTag = "entry_date_field"
                        )
                        if (entryDate > BusinessLogic.todayIso()) {
                            Text(
                                text = "⏰ ભવિષ્યની તારીખ: એ તારીખ પહેલાં લાઇનના સ્ટાફને રિમાઇન્ડર દેખાશે.",
                                color = Color(0xFF92400E),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // 3-type selector in NEW mode: Society / Building / Shop on every line
                        if (mode == EntryMode.NEW) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    Triple("society", "🏘️ સોસાયટી", Color(0xFFD97706)),
                                    Triple("building", "🏢 બિલ્ડિંગ", RoyalNavy),
                                    Triple("shop", "🏪 દુકાન", EmeraldDark)
                                ).forEach { (typeKey, typeLabel, activeColor) ->
                                    val isSelected = entryPlaceType == typeKey
                                    Button(
                                        onClick = {
                                            entryPlaceType = typeKey
                                            newBldgType = if (typeKey == "shop") "shop" else "building"
                                            selectedBuildingId = ""
                                            selectedWing = ""
                                            houseInput = ""
                                            showNewSocietyForm = false
                                            showNewBuildingForm = false
                                            showNewWingForm = false
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isSelected) activeColor else Color(0xFFF1F5F9),
                                            contentColor = if (isSelected) Color.White else SlateText
                                        ),
                                        border = if (isSelected) BorderStroke(2.dp, AmberGold) else BorderStroke(1.dp, SlateBorder),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("entry_type_$typeKey")
                                    ) {
                                        Text(
                                            text = typeLabel,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // Building / Society / Shop Dropdown
                        var placeMenuExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = placeMenuExpanded,
                            onExpandedChange = { placeMenuExpanded = !placeMenuExpanded }
                        ) {
                            val placeLabel = when {
                                mode == EntryMode.NEW && entryPlaceType == "society" -> "સોસાયટી *"
                                mode == EntryMode.NEW && entryPlaceType == "shop" -> "દુકાનનું નામ *"
                                mode == EntryMode.NEW -> "બિલ્ડિંગ *"
                                else -> "સોસાયટી / બિલ્ડિંગ / દુકાન *"
                            }
                            val displayName = when {
                                showNewSocietyForm -> "➕ નવી સોસાયટી ઉમેરો"
                                showNewBuildingForm -> if (newBldgType == "shop") "➕ નવી દુકાન ઉમેરો" else "➕ નવું બિલ્ડિંગ ઉમેરો"
                                currentBuilding != null -> {
                                    val prefix = when (currentBuilding.type) {
                                        "society" -> "🏘️ "
                                        "shop" -> "🏪 "
                                        else -> "🏢 "
                                    }
                                    "$prefix${currentBuilding.buildingName}"
                                }
                                else -> when {
                                    mode == EntryMode.NEW && entryPlaceType == "society" -> "-- સોસાયટી પસંદ કરો --"
                                    mode == EntryMode.NEW && entryPlaceType == "shop" -> "-- દુકાન પસંદ કરો --"
                                    else -> "-- પસંદ કરો --"
                                }
                            }

                            OutlinedTextField(
                                value = displayName,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(placeLabel) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(placeMenuExpanded) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                                    .testTag("entry_building_dropdown")
                            )
                            ExposedDropdownMenu(
                                expanded = placeMenuExpanded,
                                onDismissRequest = { placeMenuExpanded = false }
                            ) {
                                linePlaces.forEach { b ->
                                    val prefix = when (b.type) {
                                        "society" -> "🏘️ "
                                        "shop" -> "🏪 "
                                        else -> "🏢 "
                                    }
                                    DropdownMenuItem(
                                        text = { Text("$prefix${b.buildingName}", fontWeight = FontWeight.Bold) },
                                        onClick = {
                                            selectedBuildingId = b.buildingId
                                            selectedWing = ""
                                            pickedHouseForToggle = ""
                                            showNewSocietyForm = false
                                            showNewBuildingForm = false
                                            showNewWingForm = false
                                            placeMenuExpanded = false
                                        }
                                    )
                                }
                                if (mode == EntryMode.NEW) {
                                    if (linePlaces.isNotEmpty()) HorizontalDivider()
                                    when (entryPlaceType) {
                                        "society" -> DropdownMenuItem(
                                            text = { Text("➕ નવી સોસાયટી ઉમેરો", fontWeight = FontWeight.ExtraBold, color = RoyalNavy) },
                                            onClick = {
                                                showNewSocietyForm = true
                                                showNewBuildingForm = false
                                                showNewWingForm = false
                                                placeMenuExpanded = false
                                            }
                                        )
                                        "shop" -> DropdownMenuItem(
                                            text = { Text("➕ નવી દુકાન ઉમેરો", fontWeight = FontWeight.ExtraBold, color = EmeraldDark) },
                                            onClick = {
                                                newBldgType = "shop"
                                                showNewBuildingForm = true
                                                showNewSocietyForm = false
                                                showNewWingForm = false
                                                placeMenuExpanded = false
                                            }
                                        )
                                        else -> DropdownMenuItem(
                                            text = { Text("➕ નવું બિલ્ડિંગ ઉમેરો", fontWeight = FontWeight.ExtraBold, color = RoyalNavy) },
                                            onClick = {
                                                newBldgType = "building"
                                                showNewBuildingForm = true
                                                showNewSocietyForm = false
                                                showNewWingForm = false
                                                placeMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Inline New Society Form
                        if (showNewSocietyForm) {
                            Surface(
                                color = AmberSoft,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AmberGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("નવી સોસાયટી ઉમેરો", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                        OutlinedButton(
                                            onClick = { showNewSocietyForm = false },
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Close", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    OutlinedTextField(
                                        value = newSocietyName,
                                        onValueChange = { newSocietyName = it },
                                        label = { Text("સોસાયટીનું નામ") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = newSocietyGalis,
                                        onValueChange = { newSocietyGalis = it.uppercase() },
                                        label = { Text("ગલી નંબર: 1, 2, 3 (હોય તો)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("entry_new_society_galis")
                                    )
                                    Button(
                                        onClick = {
                                            val added = onAddSociety(newSocietyName, activeLine, newSocietyGalis)
                                            if (added != null) {
                                                selectedBuildingId = added.buildingId
                                                selectedWing = ""
                                                newSocietyName = ""
                                                newSocietyGalis = ""
                                                showNewSocietyForm = false
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text("સોસાયટી સેવ કરો", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // Inline New Building / Shop Form
                        if (showNewBuildingForm) {
                            val addingShop = newBldgType == "shop"
                            Surface(
                                color = AmberSoft,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AmberGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (addingShop) "નવી દુકાન ઉમેરો" else "નવું બિલ્ડિંગ ઉમેરો",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp
                                        )
                                        OutlinedButton(
                                            onClick = { showNewBuildingForm = false },
                                            contentPadding = PaddingValues(horizontal = 8.dp),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Close", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    OutlinedTextField(
                                        value = newBldgName,
                                        onValueChange = { newBldgName = it },
                                        label = { Text(if (addingShop) "દુકાનનું નામ" else "બિલ્ડિંગનું નામ") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (!addingShop) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedTextField(
                                                value = newBldgWings,
                                                onValueChange = { newBldgWings = it.uppercase() },
                                                label = { Text("વિંગ: A,B,C") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1.2f)
                                            )
                                            OutlinedTextField(
                                                value = newBldgFloors,
                                                onValueChange = { newBldgFloors = it },
                                                label = { Text("કુલ માળ") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(0.8f)
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            val added = onAddBuilding(
                                                newBldgName,
                                                activeLine,
                                                if (addingShop) "shop" else "building",
                                                if (addingShop) "" else newBldgWings,
                                                if (addingShop) 1 else (newBldgFloors.toIntOrNull() ?: 1)
                                            )
                                            if (added != null) {
                                                selectedBuildingId = added.buildingId
                                                selectedWing = ""
                                                newBldgName = ""
                                                newBldgWings = ""
                                                showNewBuildingForm = false
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (addingShop) EmeraldDark else RoyalNavy
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text(
                                            text = if (addingShop) "દુકાન સેવ કરો" else "બિલ્ડિંગ સેવ કરો",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // Wing / Gali dropdown (hidden while adding a new building/society, and hidden for shops)
                        if (!showNewSocietyForm && !showNewBuildingForm && currentBuilding != null && currentBuilding.type != "shop") {
                            val isSociety = currentBuilding.type == "society"
                            var wingExpanded by remember { mutableStateOf(false) }
                            val wings = remember(currentBuilding.wings) {
                                currentBuilding.wings.sortedWith(BusinessLogic::compareGroupCodes)
                            }
                            ExposedDropdownMenuBox(
                                expanded = wingExpanded,
                                onExpandedChange = { wingExpanded = !wingExpanded }
                            ) {
                                val emptyPrompt = if (isSociety) "-- ગલી નંબર (હોય તો) --" else "-- વિંગ (હોય તો) --"
                                val fieldLabel = if (isSociety) "ગલી નંબર" else "વિંગ (Wing)"
                                OutlinedTextField(
                                    value = if (selectedWing.isBlank()) emptyPrompt else BusinessLogic.formatGroupLabel(selectedWing, isSociety),
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text(fieldLabel) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(wingExpanded) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                        .testTag("entry_wing_gali_dropdown")
                                )
                                ExposedDropdownMenu(
                                    expanded = wingExpanded,
                                    onDismissRequest = { wingExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (isSociety) "બધી / ગલી વગર" else "બધી / વિંગ વગર") },
                                        onClick = {
                                            selectedWing = ""
                                            pickedHouseForToggle = ""
                                            houseInput = ""
                                            selectedPapers.clear()
                                            showNewWingForm = false
                                            wingExpanded = false
                                        }
                                    )
                                    wings.forEach { w ->
                                        DropdownMenuItem(
                                            text = { Text(BusinessLogic.formatGroupLabel(w, isSociety), fontWeight = FontWeight.Bold) },
                                            onClick = {
                                                selectedWing = w
                                                pickedHouseForToggle = ""
                                                houseInput = ""
                                                selectedPapers.clear()
                                                showNewWingForm = false
                                                wingExpanded = false
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isSociety) "➕ નવી ગલી નંબર ઉમેરો" else "➕ નવી વિંગ ઉમેરો",
                                                color = RoyalNavy,
                                                fontWeight = FontWeight.Bold
                                            )
                                        },
                                        onClick = {
                                            showNewWingForm = true
                                            wingExpanded = false
                                        }
                                    )
                                }
                            }

                            if (showNewWingForm) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = newWingInput,
                                        onValueChange = { newWingInput = it.uppercase() },
                                        label = { Text(if (isSociety) "નવી ગલી નંબર: 1, 2, 3" else "નવી વિંગ: A, B") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("entry_new_wing_gali_input")
                                    )
                                    Button(
                                        onClick = {
                                            onAddWings(currentBuilding.buildingId, newWingInput)
                                            val firstAdded = BusinessLogic.parseGroupList(newWingInput, isSociety = isSociety).firstOrNull().orEmpty()
                                            if (firstAdded.isNotBlank()) selectedWing = firstAdded
                                            newWingInput = ""
                                            showNewWingForm = false
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy),
                                        modifier = Modifier
                                            .heightIn(min = 50.dp)
                                            .testTag("entry_new_wing_gali_save")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text("સેવ")
                                    }
                                }
                            }
                        }

                        // House picker (for TOGGLE mode) OR multi-house text input (for NEW mode)
                        if (mode == EntryMode.TOGGLE) {
                            var houseMenuExpanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = houseMenuExpanded,
                                onExpandedChange = { houseMenuExpanded = !houseMenuExpanded }
                            ) {
                                val stLabel = availableHousesForToggle.firstOrNull { it.houseNumber == pickedHouseForToggle }?.let { st ->
                                    val plist = if (toggleAction == "બંધ") st.active else st.stopped
                                    "${st.houseNumber} (${plist.joinToString(", ")})"
                                } ?: if (availableHousesForToggle.isEmpty()) "-- કોઈ મકાન નથી --" else "-- મકાન પસંદ કરો --"

                                OutlinedTextField(
                                    value = stLabel,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("મકાન પસંદ કરો *") },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(houseMenuExpanded) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                )
                                ExposedDropdownMenu(
                                    expanded = houseMenuExpanded,
                                    onDismissRequest = { houseMenuExpanded = false }
                                ) {
                                    availableHousesForToggle.forEach { st ->
                                        val plist = if (toggleAction == "બંધ") st.active else st.stopped
                                        DropdownMenuItem(
                                            text = { Text("${st.houseNumber} (${plist.joinToString(", ")})", fontWeight = FontWeight.Bold) },
                                            onClick = {
                                                pickedHouseForToggle = st.houseNumber
                                                selectedPapers.clear()
                                                selectedPapers.addAll(plist)
                                                houseMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            if (toggleAction == "બંધ") {
                                DatePickerField(
                                    label = "ફરી ચાલુ થવાની તારીખ (થોડા દિવસ માટે બંધ હોય તો)",
                                    dateIso = resumeDate,
                                    onDateSelected = { resumeDate = it }
                                )
                            }
                        } else {
                            if (entryPlaceType != "shop") {
                                val houseLabel = when {
                                    entryPlaceType == "society" && selectedWing.isNotBlank() ->
                                        "મકાન નંબર (${BusinessLogic.formatGroupLabel(selectedWing, true)}: દા.ત. 101, 102) *"
                                    entryPlaceType == "society" ->
                                        "મકાન નંબર (જે ક્રમમાં લખશો એ જ ક્રમમાં) *"
                                    else ->
                                        "મકાન નંબર (એકથી વધુ: 804, 805, 806) *"
                                }
                                OutlinedTextField(
                                    value = houseInput,
                                    onValueChange = { houseInput = it.uppercase() },
                                    label = { Text(houseLabel) },
                                    supportingText = {
                                        Text(
                                            text = if (entryPlaceType == "building") {
                                                "ઉતરતા ક્રમમાં સેવ થશે (દા.ત. 806, 805, 804)"
                                            } else {
                                                "જે ક્રમમાં એન્ટ્રી કરશો એ જ ક્રમમાં સેવ થશે"
                                            },
                                            fontSize = 11.sp
                                        )
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("entry_house_input")
                                )
                                OutlinedTextField(
                                    value = custName,
                                    onValueChange = { custName = it },
                                    label = { Text("ગ્રાહકનું નામ (ફરજિયાત નથી)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            OutlinedTextField(
                                value = custMobile,
                                onValueChange = { custMobile = it },
                                label = { Text("મોબાઇલ નંબર (ફરજિયાત નથી)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // 6 Color-Coded Paper Category Toggle Chips
                        val chipCats = allowedPapers ?: AppConstants.PAPER_CATEGORIES
                        if (chipCats.isNotEmpty()) {
                            Text(
                                text = "અખબાર પસંદ કરો",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                chipCats.chunked(3).forEach { rowCats ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowCats.forEach { cat ->
                                            val isSelected = cat in selectedPapers
                                            PaperToggleChip(
                                                category = cat,
                                                selected = isSelected,
                                                onClick = {
                                                    if (isSelected) selectedPapers.remove(cat)
                                                    else selectedPapers.add(cat)
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        repeat(3 - rowCats.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        } else if (mode == EntryMode.TOGGLE) {
                            Text(
                                text = "પહેલા ઉપરથી મકાન પસંદ કરો.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted
                            )
                        }
                    }
                }
            }
        }

        // History Section
        if (mode == EntryMode.HISTORY) {
            item {
                OutlinedButton(
                    onClick = { mode = EntryMode.NONE },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("entry_history_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "પાછા જાઓ",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("પાછા", fontWeight = FontWeight.Bold)
                }
            }
            item {
                EntryHistorySection(
                    state = state,
                    onEditEntry = onStartEdit,
                    onDeleteEntry = onDeleteEntry,
                    onDeleteHouse = onDeleteHouse,
                    onShowToast = onShowToast
                )
            }
        }

        // Photo Generator Section
        if (mode == EntryMode.PHOTO) {
            item {
                OutlinedButton(
                    onClick = { mode = EntryMode.NONE },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("entry_photo_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "પાછા જાઓ",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("પાછા", fontWeight = FontWeight.Bold)
                }
            }
            item {
                LinePhotoSection(
                    state = state,
                    onGenerate = onGeneratePhoto,
                    onClear = onClearPhoto,
                    onShowToast = onShowToast
                )
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun ModeButton(
    text: String,
    selected: Boolean,
    containerColor: Color,
    contentColor: Color = Color.White,
    minHeight: androidx.compose.ui.unit.Dp = 50.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        border = if (selected) BorderStroke(3.dp, AmberGold) else null,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        modifier = modifier.heightIn(min = minHeight)
    ) {
        Text(
            text = text,
            fontSize = if (minHeight >= 60.dp) 15.sp else 13.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}
