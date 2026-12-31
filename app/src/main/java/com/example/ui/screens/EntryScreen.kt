package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.example.data.WhatsAppTargetStore
import com.example.ui.AppUiState
import com.example.ui.components.DatePickerField
import com.example.ui.components.PaperBadge
import com.example.ui.components.WhatsAppTargetDialog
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
import com.example.ui.theme.paperCategoryColor

private enum class EntryMode { NONE, NEW, TOGGLE, HISTORY, PHOTO }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    onReorderPlaces: (lineName: String, orderedIds: List<String>) -> Unit = { _, _ -> },
    onReorderHouses: (buildingId: String, orderedHouses: List<String>) -> Unit = { _, _ -> },
    canEditLockedWhatsAppGroup: Boolean = false,
    onSaveLockedWhatsAppGroup: ((link: String, label: String) -> Unit)? = null,
    onShowToast: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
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

    // WhatsApp target picker dialog (message itself sends ONLY after saving!)
    var showWhatsAppTargetDialog by remember { mutableStateOf(false) }
    var whatsAppTarget by remember { mutableStateOf(WhatsAppTargetStore.load(context)) }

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

    val linePlacesAll = remember(db.buildings, db.paperEntries, db.customPlaceOrder, activeLine, mode) {
        val lineEntries = db.paperEntries.filter { it.lineName == activeLine }
        val orderIds = BusinessLogic.orderedPlaceIdsForLine(db, lineEntries)
        val canonicalMap = BusinessLogic.canonicalBuildingIdMap(db.buildings)
        val activeCanonicalIds = lineEntries.map { canonicalMap[it.buildingId] ?: it.buildingId }.toSet()
        val deduped = BusinessLogic.dedupeBuildings(db.buildings.filter { it.lineName == activeLine })
            .sortedBy { orderIds.indexOf(it.buildingId).let { idx -> if (idx == -1) Int.MAX_VALUE else idx } }
        if (mode == EntryMode.TOGGLE) {
            deduped.filter { b -> b.buildingId in activeCanonicalIds }
        } else deduped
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

    val availableHousesForToggle = remember(
        db.paperEntries,
        db.customHouseOrder,
        selectedBuildingId,
        selectedWing,
        toggleAction,
        mode,
        currentBuilding
    ) {
        if (mode != EntryMode.TOGGLE || selectedBuildingId.isBlank()) emptyList()
        else {
            val preserveOrder = currentBuilding?.type != "building"
            val states = BusinessLogic.computeHouseStates(
                entries = db.paperEntries.filter { it.buildingId == selectedBuildingId },
                preserveOrder = preserveOrder
            )
            val customList = db.customHouseOrder[selectedBuildingId]
            val orderedStates = if (!customList.isNullOrEmpty()) {
                val orderMap = customList.withIndex().associate { (i, h) -> h to i }
                states.sortedBy { orderMap[it.houseNumber] ?: Int.MAX_VALUE }
            } else states
            orderedStates.filter { st ->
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

    // FULL-SCREEN Entry Hub Page when idle (NOT a small box!)
    if (mode == EntryMode.NONE && editId == null) {
        val lineLabel = AppConstants.LINE_FULL_GU[activeLine] ?: activeLine
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF1F5F9))
                .padding(12.dp)
                .testTag("entry_hub_full_page"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, RoyalNavy.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "એન્ટ્રી મેનૂ",
                            color = RoyalNavy,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = lineLabel,
                            color = SlateMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        color = SkySoft,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RoyalNavy.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = BusinessLogic.todayDisplay(),
                            color = RoyalNavy,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FullPageModeCard(
                    emoji = "📝",
                    title = "નવી એન્ટ્રી",
                    subtitle = "સોસાયટી / બિલ્ડિંગ / દુકાન\nનવું પેપર ચાલુ કરો",
                    containerColor = RoyalNavy,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("entry_mode_new"),
                    onClick = {
                        resetForm()
                        mode = EntryMode.NEW
                    }
                )
                FullPageModeCard(
                    emoji = "🔄",
                    title = "ચાલુ / બંધ",
                    subtitle = "હાલના ગ્રાહકનું પેપર\nબંધ કે ફરી ચાલુ કરો",
                    containerColor = Color(0xFF1E293B),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("entry_mode_toggle"),
                    onClick = {
                        resetForm()
                        toggleAction = "બંધ"
                        mode = EntryMode.TOGGLE
                    }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FullPageModeCard(
                    emoji = "📜",
                    title = "ઇતિહાસ",
                    subtitle = "જૂની એન્ટ્રી જુઓ,\nસુધારો, કાઢો અને ક્રમ બદલો",
                    containerColor = AmberGold,
                    contentColor = SlateText,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("entry_mode_history"),
                    onClick = { mode = EntryMode.HISTORY }
                )
                FullPageModeCard(
                    emoji = "📷",
                    title = "લાઇન ફોટો",
                    subtitle = "બિલ્ડિંગ, સોસાયટી અને\nદુકાનના અલગ ફોટા બનાવો",
                    containerColor = EmeraldGreen,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("entry_mode_photo"),
                    onClick = { mode = EntryMode.PHOTO }
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Compact single-screen Entry Form (New OR Stop/Resume)
        if (mode == EntryMode.NEW || mode == EntryMode.TOGGLE) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 1. Header row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.weight(1f)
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
                                        editId != null -> "સુધારો ($editId)"
                                        mode == EntryMode.TOGGLE -> "ચાલુ / બંધ"
                                        else -> "નવી એન્ટ્રી"
                                    },
                                    color = RoyalNavy,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.5.sp,
                                    maxLines = 1
                                )
                            }
                            Surface(color = SkySoft, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = "કુલ: ${selectedPapers.size}",
                                    color = RoyalNavy,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // 2. Action row: Save + WA target config + Cancel (NO pre-save WhatsApp send button!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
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
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1.6f)
                                    .heightIn(min = 48.dp)
                                    .testTag("entry_save_button")
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("એન્ટ્રી સેવ કરો", fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp, maxLines = 1)
                            }
                            if (canEditLockedWhatsAppGroup) {
                                Surface(
                                    color = Color(0xFFECFDF5),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, EmeraldGreen.copy(alpha = 0.55f))
                                ) {
                                    IconButton(
                                        onClick = { showWhatsAppTargetDialog = true },
                                        modifier = Modifier.testTag("entry_whatsapp_target_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Tune,
                                            contentDescription = "WhatsApp ગ્રુપ લોક કરો (નકુલ)",
                                            tint = EmeraldDark
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    resetForm()
                                    mode = EntryMode.NONE
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier
                                    .weight(0.65f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text("રદ", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1)
                            }
                        }

                        // Clarifying line: WhatsApp opens ONLY after saving and ONLY to the locked group!
                        val waStatus = if (db.lockedWhatsAppGroupLink.isNotBlank()) {
                            "🔒 ${db.lockedWhatsAppGroupLabel.ifBlank { "WhatsApp ગ્રુપ" }}"
                        } else {
                            whatsAppTarget.summaryGu()
                        }
                        Text(
                            text = "સેવ થયા પછી ફક્ત આ જ ગ્રુપમાં ખુલશે · $waStatus",
                            color = EmeraldDark,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )

                        // Toggle mode Stop/Resume row
                        if (mode == EntryMode.TOGGLE) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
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
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("⛔ પેપર બંધ", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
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
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Text("▶️ પેપર ચાલુ", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                                }
                            }
                        }

                        // 3. Date Picker with explicit purpose label
                        val mainDateLabel = when {
                            mode == EntryMode.NEW -> "શરૂ કરવાની તારીખ (નવી એન્ટ્રી)"
                            toggleAction == "બંધ" -> "બંધ કરવાની તારીખ (એક જ તારીખ પૂરતી છે)"
                            else -> "ફરી ચાલુ કરવાની તારીખ"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            DatePickerField(
                                label = mainDateLabel,
                                dateIso = entryDate,
                                onDateSelected = { entryDate = it },
                                modifier = Modifier.weight(1f),
                                testTag = "entry_date_field"
                            )
                            if (mode == EntryMode.TOGGLE && toggleAction == "બંધ" && entryDate.isNotBlank() && resumeDate.isNotBlank()) {
                                IconButton(
                                    onClick = { entryDate = "" },
                                    modifier = Modifier.testTag("entry_clear_stop_date")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "બંધ તારીખ સાફ કરો",
                                        tint = SlateMuted
                                    )
                                }
                            }
                        }
                        if (entryDate > BusinessLogic.todayIso()) {
                            Text(
                                text = "⏰ ભવિષ્યની તારીખ: રિમાઇન્ડર દેખાશે",
                                color = Color(0xFF92400E),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // 4. 3-Type Selector (NEW mode)
                        if (mode == EntryMode.NEW) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("entry_type_$typeKey")
                                    ) {
                                        Text(
                                            text = typeLabel,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        // 5. Place dropdown + Wing/Gali dropdown SIDE-BY-SIDE
                        val showWingSelector = !showNewSocietyForm && !showNewBuildingForm &&
                            currentBuilding != null && currentBuilding.type != "shop"

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            var placeMenuExpanded by remember { mutableStateOf(false) }
                            ExposedDropdownMenuBox(
                                expanded = placeMenuExpanded,
                                onExpandedChange = { placeMenuExpanded = !placeMenuExpanded },
                                modifier = Modifier.weight(if (showWingSelector) 0.58f else 1f)
                            ) {
                                val placeLabel = when {
                                    mode == EntryMode.NEW && entryPlaceType == "society" -> "સોસાયટી *"
                                    mode == EntryMode.NEW && entryPlaceType == "shop" -> "દુકાન *"
                                    mode == EntryMode.NEW -> "બિલ્ડિંગ *"
                                    else -> "સ્થળ *"
                                }
                                val displayName = when {
                                    showNewSocietyForm -> "➕ નવી સોસાયટી"
                                    showNewBuildingForm -> if (newBldgType == "shop") "➕ નવી દુકાન" else "➕ નવું બિલ્ડિંગ"
                                    currentBuilding != null -> {
                                        val pfx = when (currentBuilding.type) {
                                            "society" -> "🏘️ "
                                            "shop" -> "🏪 "
                                            else -> "🏢 "
                                        }
                                        "$pfx${currentBuilding.buildingName}"
                                    }
                                    else -> "-- પસંદ કરો --"
                                }

                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = {},
                                    readOnly = true,
                                    singleLine = true,
                                    label = { Text(placeLabel, fontSize = 11.sp) },
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(placeMenuExpanded) },
                                    shape = RoundedCornerShape(10.dp),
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
                                        val pfx = when (b.type) {
                                            "society" -> "🏘️ "
                                            "shop" -> "🏪 "
                                            else -> "🏢 "
                                        }
                                        DropdownMenuItem(
                                            text = { Text("$pfx${b.buildingName}", fontWeight = FontWeight.Bold) },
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

                            if (showWingSelector) {
                                val bldg = currentBuilding!!
                                val isSociety = bldg.type == "society"
                                var wingExpanded by remember { mutableStateOf(false) }
                                val wings = remember(bldg.buildingId, bldg.wings, db.paperEntries, mode, toggleAction) {
                                    if (mode == EntryMode.TOGGLE) {
                                        val states = BusinessLogic.computeHouseStates(
                                            entries = db.paperEntries.filter { it.buildingId == bldg.buildingId },
                                            preserveOrder = bldg.type != "building"
                                        )
                                        states.filter { st ->
                                            val elig = if (toggleAction == "બંધ") st.active else st.stopped
                                            elig.isNotEmpty()
                                        }
                                            .map { BusinessLogic.wingOfHouse(it.houseNumber) }
                                            .filter { it.isNotBlank() }
                                            .distinct()
                                            .sortedWith(BusinessLogic::compareGroupCodes)
                                    } else {
                                        bldg.wings.distinct().sortedWith(BusinessLogic::compareGroupCodes)
                                    }
                                }
                                ExposedDropdownMenuBox(
                                    expanded = wingExpanded,
                                    onExpandedChange = { wingExpanded = !wingExpanded },
                                    modifier = Modifier.weight(0.42f)
                                ) {
                                    val fieldLabel = if (isSociety) "ગલી નં." else "વિંગ"
                                    val shortVal = if (selectedWing.isBlank()) "બધી" else BusinessLogic.formatGroupLabel(selectedWing, isSociety)
                                    OutlinedTextField(
                                        value = shortVal,
                                        onValueChange = {},
                                        readOnly = true,
                                        singleLine = true,
                                        label = { Text(fieldLabel, fontSize = 11.sp) },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(wingExpanded) },
                                        shape = RoundedCornerShape(10.dp),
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
                                                    text = if (isSociety) "➕ નવી ગલી ઉમેરો" else "➕ નવી વિંગ ઉમેરો",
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
                            }
                        }

                        // Inline New Society Form
                        if (showNewSocietyForm) {
                            Surface(
                                color = AmberSoft,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, AmberGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("નવી સોસાયટી ઉમેરો", fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                                        IconButton(onClick = { showNewSocietyForm = false }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedTextField(
                                            value = newSocietyName,
                                            onValueChange = { newSocietyName = it },
                                            label = { Text("નામ", fontSize = 11.sp) },
                                            singleLine = true,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1.2f)
                                        )
                                        OutlinedTextField(
                                            value = newSocietyGalis,
                                            onValueChange = { newSocietyGalis = it.uppercase() },
                                            label = { Text("ગલી: 1,2,3", fontSize = 11.sp) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .weight(0.9f)
                                                .testTag("entry_new_society_galis")
                                        )
                                    }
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
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, AmberGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (addingShop) "નવી દુકાન ઉમેરો" else "નવું બિલ્ડિંગ ઉમેરો",
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 12.5.sp
                                        )
                                        IconButton(onClick = { showNewBuildingForm = false }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    OutlinedTextField(
                                        value = newBldgName,
                                        onValueChange = { newBldgName = it },
                                        label = { Text(if (addingShop) "દુકાનનું નામ" else "બિલ્ડિંગનું નામ", fontSize = 11.sp) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (!addingShop) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedTextField(
                                                value = newBldgWings,
                                                onValueChange = { newBldgWings = it.uppercase() },
                                                label = { Text("વિંગ: A,B,C", fontSize = 11.sp) },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1.2f)
                                            )
                                            OutlinedTextField(
                                                value = newBldgFloors,
                                                onValueChange = { newBldgFloors = it },
                                                label = { Text("માળ", fontSize = 11.sp) },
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

                        // Inline New Wing/Gali Input
                        if (showNewWingForm && currentBuilding != null) {
                            val isSociety = currentBuilding.type == "society"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newWingInput,
                                    onValueChange = { newWingInput = it.uppercase() },
                                    label = { Text(if (isSociety) "નવી ગલી: 1,2,3" else "નવી વિંગ: A,B", fontSize = 11.sp) },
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
                                        .heightIn(min = 48.dp)
                                        .testTag("entry_new_wing_gali_save")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text("સેવ")
                                }
                            }
                        }

                        val availableCats = allowedPapers ?: AppConstants.PAPER_CATEGORIES

                        // 6. House Number + Paper Category Checkbox Dropdown (with ✓ right tick!)
                        if (mode == EntryMode.TOGGLE) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                var houseMenuExpanded by remember { mutableStateOf(false) }
                                ExposedDropdownMenuBox(
                                    expanded = houseMenuExpanded,
                                    onExpandedChange = { houseMenuExpanded = !houseMenuExpanded },
                                    modifier = Modifier.weight(0.48f)
                                ) {
                                    val stLabel = availableHousesForToggle.firstOrNull { it.houseNumber == pickedHouseForToggle }?.houseNumber
                                        ?: if (availableHousesForToggle.isEmpty()) "કોઈ નથી" else "મકાન *"
                                    OutlinedTextField(
                                        value = stLabel,
                                        onValueChange = {},
                                        readOnly = true,
                                        singleLine = true,
                                        label = { Text("મકાન *", fontSize = 11.sp) },
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(houseMenuExpanded) },
                                        shape = RoundedCornerShape(10.dp),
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
                                PaperCategoryCheckboxDropdown(
                                    availableCategories = availableCats,
                                    selectedPapers = selectedPapers,
                                    enabled = availableCats.isNotEmpty(),
                                    onToggle = { cat ->
                                        if (cat in selectedPapers) selectedPapers.remove(cat)
                                        else selectedPapers.add(cat)
                                    },
                                    modifier = Modifier.weight(0.52f)
                                )
                            }
                            if (toggleAction == "બંધ") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    DatePickerField(
                                        label = "ફરી ચાલુ કરવાની તારીખ (મરજિયાત — જરૂરી નથી)",
                                        dateIso = resumeDate,
                                        onDateSelected = { resumeDate = it },
                                        modifier = Modifier.weight(1f),
                                        testTag = "entry_resume_date_field"
                                    )
                                    if (resumeDate.isNotBlank()) {
                                        IconButton(
                                            onClick = { resumeDate = "" },
                                            modifier = Modifier.testTag("entry_clear_resume_date")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "ફરી ચાલુ તારીખ સાફ કરો",
                                                tint = SlateMuted
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (entryPlaceType != "shop") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                val houseHint = if (entryPlaceType == "building") "806, 805" else "101, 102"
                                OutlinedTextField(
                                    value = houseInput,
                                    onValueChange = { houseInput = it.uppercase() },
                                    label = { Text("મકાન નં. *", fontSize = 11.sp) },
                                    placeholder = { Text(houseHint, fontSize = 11.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(0.48f)
                                        .testTag("entry_house_input")
                                )
                                PaperCategoryCheckboxDropdown(
                                    availableCategories = availableCats,
                                    selectedPapers = selectedPapers,
                                    enabled = true,
                                    onToggle = { cat ->
                                        if (cat in selectedPapers) selectedPapers.remove(cat)
                                        else selectedPapers.add(cat)
                                    },
                                    modifier = Modifier.weight(0.52f)
                                )
                            }
                        } else {
                            // Shop mode: full-width Paper Category Checkbox Dropdown
                            PaperCategoryCheckboxDropdown(
                                availableCategories = availableCats,
                                selectedPapers = selectedPapers,
                                enabled = true,
                                onToggle = { cat ->
                                    if (cat in selectedPapers) selectedPapers.remove(cat)
                                    else selectedPapers.add(cat)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Show selected papers preview badges clearly (GJ black, S red)
                        if (selectedPapers.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 2.dp)
                            ) {
                                Text(
                                    text = "પસંદ:",
                                    color = SlateMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.align(Alignment.CenterVertically)
                                )
                                AppConstants.PAPER_CATEGORIES
                                    .filter { it in selectedPapers }
                                    .forEach { cat ->
                                        PaperBadge(cat)
                                    }
                            }
                        }

                        // 7. Customer Name & Mobile Number AT THE VERY BOTTOM
                        if (mode == EntryMode.NEW) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (entryPlaceType != "shop") {
                                    OutlinedTextField(
                                        value = custName,
                                        onValueChange = { custName = it },
                                        label = { Text("ગ્રાહકનું નામ", fontSize = 11.sp) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("entry_cust_name_input")
                                    )
                                }
                                OutlinedTextField(
                                    value = custMobile,
                                    onValueChange = { custMobile = it },
                                    label = { Text("મોબાઇલ નંબર", fontSize = 11.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("entry_cust_mobile_input")
                                )
                            }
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
                    onReorderPlaces = onReorderPlaces,
                    onReorderHouses = onReorderHouses,
                    canEditLockedWhatsAppGroup = canEditLockedWhatsAppGroup,
                    onSaveLockedWhatsAppGroup = onSaveLockedWhatsAppGroup,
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
                    onReorderPlaces = onReorderPlaces,
                    onShowToast = onShowToast
                )
            }
        }

        item { Spacer(modifier = Modifier.height(6.dp)) }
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaperCategoryCheckboxDropdown(
    availableCategories: List<String>,
    selectedPapers: List<String>,
    enabled: Boolean,
    onToggle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedOrdered = AppConstants.PAPER_CATEGORIES.filter { it in selectedPapers }
    val summaryText = when {
        !enabled -> "પહેલા મકાન પસંદ કરો"
        selectedOrdered.isEmpty() -> "પસંદ કરો"
        else -> selectedOrdered.joinToString(", ")
    }

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = summaryText,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            label = { Text("પેપર કેટેગરી *", fontSize = 11.sp) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded && enabled) },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .testTag("entry_paper_category_dropdown")
        )
        ExposedDropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false }
        ) {
            availableCategories.forEach { cat ->
                val isChecked = cat in selectedPapers
                val catColor = paperCategoryColor(cat)
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = null,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = catColor,
                                    uncheckedColor = catColor.copy(alpha = 0.7f),
                                    checkmarkColor = Color.White
                                )
                            )
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(catColor)
                            )
                            Text(
                                text = cat,
                                color = catColor,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }
                    },
                    onClick = { onToggle(cat) },
                    modifier = Modifier.testTag("paper_dropdown_item_$cat")
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = {
                    Text(
                        text = "✓ થઈ ગયું (${selectedOrdered.size} પસંદ)",
                        color = EmeraldDark,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                onClick = { expanded = false },
                modifier = Modifier.testTag("paper_dropdown_done")
            )
        }
    }
}

@Composable
private fun FullPageModeCard(
    emoji: String,
    title: String,
    subtitle: String,
    containerColor: Color,
    contentColor: Color = Color.White,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = emoji, fontSize = 44.sp)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = contentColor.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )
        }
    }
}
