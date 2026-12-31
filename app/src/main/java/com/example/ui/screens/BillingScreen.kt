package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConstants
import com.example.data.BusinessLogic
import com.example.ui.AppUiState
import com.example.ui.components.DatePickerField
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText
import com.example.ui.theme.paperCategoryColor

private enum class BillingSubTab(val label: String) {
    BILLS("માસિક બિલ"),
    PAYMENTS("પેમેન્ટ એન્ટ્રી"),
    LEDGER("ગ્રાહક લેજર")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillingScreen(
    state: AppUiState,
    onGenerateBills: (monthIso: String) -> Unit,
    onSavePayments: (buildingId: String, date: String, amountsByHouse: Map<String, Double>) -> Unit
) {
    // Initially show only the 3 sub-buttons; table/form opens only after user taps one
    var subTab by remember { mutableStateOf<BillingSubTab?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Sub-tab selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BillingSubTab.entries.forEach { tab ->
                    val selected = subTab == tab
                    Button(
                        onClick = { subTab = if (selected) null else tab },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selected) RoyalNavy else Color.White,
                            contentColor = if (selected) Color.White else SlateText
                        ),
                        border = if (selected) null else BorderStroke(1.5.dp, SlateBorder),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("billing_subtab_${tab.name.lowercase()}")
                    ) {
                        Text(tab.label, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                    }
                }
            }
        }

        when (subTab) {
            null -> Unit
            BillingSubTab.PAYMENTS -> item {
                PaymentsBatchSection(state = state, onSavePayments = onSavePayments)
            }

            BillingSubTab.BILLS -> item {
                MonthlyBillsTreeSection(state = state, onGenerateBills = onGenerateBills)
            }

            BillingSubTab.LEDGER -> item {
                LedgerTreeSection(state = state)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaymentsBatchSection(
    state: AppUiState,
    onSavePayments: (buildingId: String, date: String, amountsByHouse: Map<String, Double>) -> Unit
) {
    val db = state.db
    val availableLines = remember(state.currentUser, state.selectedOwnerLine, state.db.nakulFullAccess) {
        val user = state.currentUser
        if (state.canSwitchLines()) {
            listOf(state.selectedOwnerLine ?: AppConstants.LINE_SOCIETY)
        } else {
            listOf(user?.line ?: AppConstants.LINE_GOLDEN)
        }
    }

    var payDate by remember { mutableStateOf(BusinessLogic.todayIso()) }
    val payTime = remember { BusinessLogic.currentTimeHm() }
    var selectedLine by remember(availableLines) { mutableStateOf(availableLines.first()) }
    var selectedBuildingId by remember { mutableStateOf("") }
    var selectedWing by remember { mutableStateOf("") }
    val receiveInputs = remember { mutableStateMapOf<String, String>() }

    val lineBuildings = remember(db.buildings, db.paperEntries, selectedLine) {
        val lineEntries = db.paperEntries.filter { it.lineName == selectedLine }
        val orderIds = BusinessLogic.orderedPlaceIdsForLine(db, lineEntries)
        db.buildings.filter { b ->
            b.lineName == selectedLine && lineEntries.any { it.buildingId == b.buildingId }
        }.sortedBy { orderIds.indexOf(it.buildingId).let { idx -> if (idx == -1) Int.MAX_VALUE else idx } }
    }

    LaunchedEffect(lineBuildings) {
        if (selectedBuildingId.isBlank() || lineBuildings.none { it.buildingId == selectedBuildingId }) {
            selectedBuildingId = lineBuildings.firstOrNull()?.buildingId.orEmpty()
            selectedWing = ""
        }
    }

    val selectedIsSociety = lineBuildings.firstOrNull { it.buildingId == selectedBuildingId }?.type == "society"

    val wings = remember(db.paperEntries, selectedBuildingId) {
        db.paperEntries.filter { it.buildingId == selectedBuildingId }
            .map { BusinessLogic.wingOfHouse(it.houseNumber) }
            .filter { it.isNotBlank() }
            .distinct()
            .sortedWith(BusinessLogic::compareGroupCodes)
    }

    val paymentRows = remember(db, selectedBuildingId, selectedWing) {
        BusinessLogic.computePaymentRows(db, selectedBuildingId, selectedWing)
    }

    val pendingMonths = remember(paymentRows) {
        paymentRows.flatMap { r -> r.monthPending.map { it.first } }.distinct().sorted()
    }

    val totalPendingSum = paymentRows.sumOf { it.totalPending }
    val totalReceivedInput = paymentRows.sumOf { receiveInputs[it.houseNumber]?.toDoubleOrNull() ?: 0.0 }
    val totalRemaining = totalPendingSum - totalReceivedInput

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("💰 પેમેન્ટ ($selectedLine)", color = RoyalNavy, style = MaterialTheme.typography.titleMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DatePickerField(
                    label = "પેમેન્ટની તારીખ",
                    dateIso = payDate,
                    onDateSelected = { payDate = it },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = payTime,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("સમય") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.width(100.dp)
                )
            }

            // Building selector
            var bldgExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = bldgExpanded,
                onExpandedChange = { bldgExpanded = !bldgExpanded }
            ) {
                val bLabel = lineBuildings.firstOrNull { it.buildingId == selectedBuildingId }?.buildingName
                    ?: "-- એન્ટ્રી વાળું બિલ્ડિંગ નથી --"
                OutlinedTextField(
                    value = bLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("બિલ્ડિંગ") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(bldgExpanded) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = bldgExpanded,
                    onDismissRequest = { bldgExpanded = false }
                ) {
                    lineBuildings.forEach { b ->
                        DropdownMenuItem(
                            text = { Text(b.buildingName, fontWeight = FontWeight.Bold) },
                            onClick = {
                                selectedBuildingId = b.buildingId
                                selectedWing = ""
                                receiveInputs.clear()
                                bldgExpanded = false
                            }
                        )
                    }
                }
            }

            if (wings.isNotEmpty()) {
                var wingExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = wingExpanded,
                    onExpandedChange = { wingExpanded = !wingExpanded }
                ) {
                    val allLabel = if (selectedIsSociety) "બધી ગલી" else "બધી વિંગ"
                    OutlinedTextField(
                        value = if (selectedWing.isBlank()) "-- $allLabel --" else BusinessLogic.formatGroupLabel(selectedWing, selectedIsSociety),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (selectedIsSociety) "ગલી નંબર" else "વિંગ") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(wingExpanded) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = wingExpanded,
                        onDismissRequest = { wingExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(allLabel) },
                            onClick = {
                                selectedWing = ""
                                wingExpanded = false
                            }
                        )
                        wings.forEach { w ->
                            DropdownMenuItem(
                                text = { Text(BusinessLogic.formatGroupLabel(w, selectedIsSociety), fontWeight = FontWeight.Bold) },
                                onClick = {
                                    selectedWing = w
                                    wingExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            if (paymentRows.isEmpty()) {
                Text(
                    text = "આ પસંદગીમાં કોઈ મકાન નથી.",
                    color = SlateMuted,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    Column {
                        // Header
                        Row(
                            modifier = Modifier
                                .background(Color(0xFFF1F5F9))
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("મકાન", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(132.dp).padding(horizontal = 6.dp))
                            pendingMonths.forEach { m ->
                                Text(BusinessLogic.monthLabel(m), fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(64.dp))
                            }
                            Text("બાકી", fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(68.dp))
                            Text("જમા રકમ", fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(96.dp))
                            Text("બાકી રહે", fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.width(68.dp))
                        }
                        paymentRows.forEach { row ->
                            val inputVal = receiveInputs[row.houseNumber].orEmpty()
                            val received = inputVal.toDoubleOrNull() ?: 0.0
                            val remaining = row.totalPending - received
                            HorizontalDivider(color = SlateBorder.copy(alpha = 0.5f))
                            Row(
                                modifier = Modifier.padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.width(132.dp).padding(horizontal = 6.dp)) {
                                    Text(
                                        text = "${row.houseNumber} (${row.activePapers.joinToString(", ").ifEmpty { "બંધ" }})",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    if (row.customerName.isNotBlank() || row.customerMobile.isNotBlank()) {
                                        Text(
                                            text = listOfNotNull(row.customerName.takeIf { it.isNotBlank() }, row.customerMobile.takeIf { it.isNotBlank() }).joinToString(" · "),
                                            fontSize = 10.sp,
                                            color = SlateMuted
                                        )
                                    }
                                }
                                pendingMonths.forEach { m ->
                                    val amt = row.monthPending.firstOrNull { it.first == m }?.second
                                    Text(
                                        text = if (amt != null) BusinessLogic.formatNumberCompact(amt) else "-",
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.width(64.dp)
                                    )
                                }
                                Text(
                                    text = BusinessLogic.formatNumberCompact(row.totalPending),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(68.dp)
                                )
                                OutlinedTextField(
                                    value = inputVal,
                                    onValueChange = { receiveInputs[row.houseNumber] = it },
                                    singleLine = true,
                                    placeholder = { Text("₹", fontSize = 12.sp) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .width(96.dp)
                                        .padding(horizontal = 4.dp)
                                )
                                Text(
                                    text = BusinessLogic.formatNumberCompact(remaining),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (remaining > 0.0) CrimsonRed else EmeraldDark,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(68.dp)
                                )
                            }
                        }

                        // Totals Row
                        Row(
                            modifier = Modifier
                                .background(AmberSoft)
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("કુલ", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(132.dp).padding(horizontal = 6.dp))
                            pendingMonths.forEach { m ->
                                val ms = paymentRows.sumOf { r -> r.monthPending.firstOrNull { it.first == m }?.second ?: 0.0 }
                                Text(BusinessLogic.formatNumberCompact(ms), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.width(64.dp))
                            }
                            Text(BusinessLogic.formatNumberCompact(totalPendingSum), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.width(68.dp))
                            Text(BusinessLogic.formatNumberCompact(totalReceivedInput), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = EmeraldDark, textAlign = TextAlign.Center, modifier = Modifier.width(96.dp))
                            Text(BusinessLogic.formatNumberCompact(totalRemaining), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, modifier = Modifier.width(68.dp))
                        }
                    }
                }

                Button(
                    onClick = {
                        val map = receiveInputs.mapValues { (_, v) -> v.toDoubleOrNull() ?: 0.0 }
                        onSavePayments(selectedBuildingId, payDate, map)
                        receiveInputs.clear()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("save_all_payments_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("બધા પેમેન્ટ સેવ કરો", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun MonthlyBillsTreeSection(
    state: AppUiState,
    onGenerateBills: (monthIso: String) -> Unit
) {
    var monthInput by remember { mutableStateOf(BusinessLogic.currentMonthIso()) }
    val db = state.db
    val lines = remember(state.currentUser) {
        if (state.currentUser?.isOwner == true) AppConstants.LINES
        else listOf(state.currentUser?.line ?: AppConstants.LINE_SOCIETY)
    }
    val expandedKeys = remember { mutableStateMapOf<String, Boolean>() }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, SlateBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("માસિક બિલ જનરેટર", color = RoyalNavy, style = MaterialTheme.typography.titleMedium)
                Text(
                    "દૈનિક પેપર એન્ટ્રી + વાર મુજબના દર + કુલ બિલ - બંધ દિવસ મુજબ ઓટો ગણતરી",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = monthInput,
                        onValueChange = { monthInput = it },
                        label = { Text("મહિનો (YYYY-MM)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onGenerateBills(monthInput.trim()) },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("generate_bills_button")
                    ) {
                        Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("બિલ બનાવો", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        // Collapsible Tree: Line -> Building -> Wing
        lines.forEach { line ->
            val lineEntries = db.paperEntries.filter { it.lineName == line }
            val orderIds = BusinessLogic.orderedPlaceIdsForLine(db, lineEntries)
            val places = db.buildings
                .filter { it.lineName == line }
                .sortedBy { orderIds.indexOf(it.buildingId).let { idx -> if (idx == -1) Int.MAX_VALUE else idx } }
            val lineBalance = places.sumOf { b ->
                val houses = (db.monthlyBills.filter { it.buildingId == b.buildingId }.map { it.houseNumber } +
                    db.customerPayments.filter { it.buildingId == b.buildingId }.map { it.houseNumber }).distinct()
                houses.sumOf { h -> BusinessLogic.computeHouseLedger(db, b.buildingId, h).lastOrNull()?.currentBalance?.coerceAtLeast(0.0) ?: 0.0 }
            }
            val lKey = "bill_L_$line"
            val lOpen = expandedKeys[lKey] == true
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedKeys[lKey] = !lOpen }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${AppConstants.LINE_FULL_GU[line] ?: line} · બાકી ${BusinessLogic.formatRupees(lineBalance)}",
                            color = RoyalNavy,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                        Icon(if (lOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = "Expand", tint = SlateMuted)
                    }
                    AnimatedVisibility(visible = lOpen) {
                        Column(
                            modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            places.forEach { b ->
                                val bBills = db.monthlyBills.filter { it.buildingId == b.buildingId }
                                if (bBills.isEmpty()) return@forEach
                                val rawHouses = bBills.map { it.houseNumber }.distinct()
                                val houses = if (b.type == "building") {
                                    rawHouses.sortedWith(BusinessLogic::compareHouseNumbers)
                                } else {
                                    val entryOrder = db.paperEntries.filter { it.buildingId == b.buildingId }.asReversed().map { it.houseNumber }
                                    (entryOrder.filter { it in rawHouses } + rawHouses.filter { it !in entryOrder }).distinct()
                                }
                                val bKey = "bill_B_${b.buildingId}"
                                val bOpen = expandedKeys[bKey] == true
                                val bTotal = bBills.sumOf { it.totalBill }
                                Surface(
                                    color = Color(0xFFF8FAFC),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.6f))
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { expandedKeys[bKey] = !bOpen }
                                                .padding(horizontal = 10.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("${b.buildingName} · ${BusinessLogic.formatRupees(bTotal)}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Icon(if (bOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = "Expand", modifier = Modifier.size(18.dp))
                                        }
                                        AnimatedVisibility(visible = bOpen) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                // Bill column header row
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(Color(0xFFE2E8F0), RoundedCornerShape(6.dp))
                                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("મકાન / મહિનો", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1f))
                                                    Text("પેપર", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(66.dp), textAlign = TextAlign.End)
                                                    Text("સર્વિસ", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = EmeraldDark, modifier = Modifier.width(50.dp), textAlign = TextAlign.End)
                                                    Text("કુલ", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = RoyalNavy, modifier = Modifier.width(54.dp), textAlign = TextAlign.End)
                                                }
                                                houses.forEach { h ->
                                                    val hBills = bBills.filter { it.houseNumber == h }.sortedByDescending { it.billingMonth }
                                                    val (cn, cm) = BusinessLogic.customerInfoOf(db, b.buildingId, h)
                                                    hBills.forEachIndexed { idx, bill ->
                                                        Surface(
                                                            color = Color.White,
                                                            shape = RoundedCornerShape(8.dp),
                                                            border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.6f))
                                                        ) {
                                                            Column(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    Column(modifier = Modifier.weight(1f)) {
                                                                        if (idx == 0) {
                                                                            Text(h, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                                                                            if (cn.isNotBlank() || cm.isNotBlank()) {
                                                                                Text("$cn $cm".trim(), fontSize = 10.sp, color = SlateMuted)
                                                                            }
                                                                        }
                                                                        Text(
                                                                            text = BusinessLogic.monthLabel(bill.billingMonth),
                                                                            fontSize = 10.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = RoyalNavy
                                                                        )
                                                                    }
                                                                    Column(
                                                                        modifier = Modifier.width(66.dp),
                                                                        horizontalAlignment = Alignment.End
                                                                    ) {
                                                                        AppConstants.PAPER_CATEGORIES.filter { bill.amountOf(it) > 0.0 }.forEach { cat ->
                                                                            Text(
                                                                                text = "$cat ${BusinessLogic.formatNumberCompact(bill.amountOf(cat))}",
                                                                                color = paperCategoryColor(cat),
                                                                                fontSize = 10.sp,
                                                                                fontWeight = FontWeight.Bold
                                                                            )
                                                                        }
                                                                        Text(
                                                                            text = BusinessLogic.formatRupees(bill.customerTotal),
                                                                            fontSize = 10.sp,
                                                                            fontWeight = FontWeight.SemiBold,
                                                                            color = SlateMuted
                                                                        )
                                                                    }
                                                                    Surface(
                                                                        color = Color(0xFFECFDF5),
                                                                        shape = RoundedCornerShape(6.dp),
                                                                        border = BorderStroke(1.dp, EmeraldDark.copy(alpha = 0.3f)),
                                                                        modifier = Modifier
                                                                            .width(50.dp)
                                                                            .padding(start = 3.dp)
                                                                    ) {
                                                                        Text(
                                                                            text = BusinessLogic.formatRupees(bill.serviceCharge),
                                                                            fontSize = 10.sp,
                                                                            fontWeight = FontWeight.ExtraBold,
                                                                            color = EmeraldDark,
                                                                            textAlign = TextAlign.Center,
                                                                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 3.dp)
                                                                        )
                                                                    }
                                                                    Text(
                                                                        text = BusinessLogic.formatRupees(bill.totalBill),
                                                                        fontSize = 12.sp,
                                                                        fontWeight = FontWeight.ExtraBold,
                                                                        color = RoyalNavy,
                                                                        modifier = Modifier.width(54.dp),
                                                                        textAlign = TextAlign.End
                                                                    )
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
                }
            }
        }
    }
}

@Composable
private fun LedgerTreeSection(state: AppUiState) {
    val db = state.db
    val lines = remember(state.currentUser) {
        if (state.currentUser?.isOwner == true) AppConstants.LINES
        else listOf(state.currentUser?.line ?: AppConstants.LINE_SOCIETY)
    }
    val expandedKeys = remember { mutableStateMapOf<String, Boolean>() }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        lines.forEach { line ->
            val lineEntries = db.paperEntries.filter { it.lineName == line }
            val orderIds = BusinessLogic.orderedPlaceIdsForLine(db, lineEntries)
            val places = db.buildings
                .filter { it.lineName == line }
                .sortedBy { orderIds.indexOf(it.buildingId).let { idx -> if (idx == -1) Int.MAX_VALUE else idx } }
            val lineBalance = places.sumOf { b ->
                val houses = (db.monthlyBills.filter { it.buildingId == b.buildingId }.map { it.houseNumber } +
                    db.customerPayments.filter { it.buildingId == b.buildingId }.map { it.houseNumber }).distinct()
                houses.sumOf { h -> BusinessLogic.computeHouseLedger(db, b.buildingId, h).lastOrNull()?.currentBalance?.coerceAtLeast(0.0) ?: 0.0 }
            }
            val lKey = "led_L_$line"
            val lOpen = expandedKeys[lKey] == true
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { expandedKeys[lKey] = !lOpen }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${AppConstants.LINE_FULL_GU[line] ?: line} · બાકી ${BusinessLogic.formatRupees(lineBalance)}",
                            color = RoyalNavy,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp
                        )
                        Icon(if (lOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = "Expand", tint = SlateMuted)
                    }
                    AnimatedVisibility(visible = lOpen) {
                        Column(
                            modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            places.forEach { b ->
                                val rawHouses = (db.monthlyBills.filter { it.buildingId == b.buildingId }.map { it.houseNumber } +
                                    db.customerPayments.filter { it.buildingId == b.buildingId }.map { it.houseNumber })
                                    .distinct()
                                val houses = if (b.type == "building") {
                                    rawHouses.sortedWith(BusinessLogic::compareHouseNumbers)
                                } else {
                                    val entryOrder = db.paperEntries.filter { it.buildingId == b.buildingId }.asReversed().map { it.houseNumber }
                                    (entryOrder.filter { it in rawHouses } + rawHouses.filter { it !in entryOrder }).distinct()
                                }
                                if (houses.isEmpty()) return@forEach
                                val bBal = houses.sumOf { h ->
                                    BusinessLogic.computeHouseLedger(db, b.buildingId, h).lastOrNull()?.currentBalance?.coerceAtLeast(0.0) ?: 0.0
                                }
                                val bKey = "led_B_${b.buildingId}"
                                val bOpen = expandedKeys[bKey] == true
                                Surface(
                                    color = Color(0xFFF8FAFC),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.6f))
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { expandedKeys[bKey] = !bOpen }
                                                .padding(horizontal = 10.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("${b.buildingName} · બાકી ${BusinessLogic.formatRupees(bBal)}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Icon(if (bOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = "Expand", modifier = Modifier.size(18.dp))
                                        }
                                        AnimatedVisibility(visible = bOpen) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState())
                                                    .padding(6.dp)
                                            ) {
                                                Row(modifier = Modifier.background(Color(0xFFE2E8F0)).padding(vertical = 4.dp)) {
                                                    Text("મકાન", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(86.dp).padding(horizontal = 4.dp))
                                                    Text("મહિનો", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(48.dp))
                                                    Text("અગાઉ", fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(50.dp))
                                                    Text("પેપર", fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(50.dp))
                                                    Text("સર્વિસ", fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(50.dp))
                                                    Text("ભરેલ", fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(52.dp))
                                                    Text("બાકી", fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.width(64.dp).padding(end = 4.dp))
                                                }
                                                houses.forEach { h ->
                                                    val rows = BusinessLogic.computeHouseLedger(db, b.buildingId, h).reversed()
                                                    val (cn, _) = BusinessLogic.customerInfoOf(db, b.buildingId, h)
                                                    rows.forEachIndexed { idx, r ->
                                                        HorizontalDivider(color = SlateBorder.copy(alpha = 0.4f))
                                                        Row(modifier = Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                                            Column(modifier = Modifier.width(86.dp).padding(horizontal = 4.dp)) {
                                                                if (idx == 0) {
                                                                    Text(h, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                                                                    if (cn.isNotBlank()) Text(cn, fontSize = 9.sp, color = SlateMuted)
                                                                }
                                                            }
                                                            Text(BusinessLogic.monthLabel(r.month), fontSize = 10.sp, modifier = Modifier.width(48.dp))
                                                            Text(BusinessLogic.formatRupees(r.previousBalance), fontSize = 10.sp, textAlign = TextAlign.End, modifier = Modifier.width(50.dp))
                                                            Text(BusinessLogic.formatRupees(r.paperCost), fontSize = 10.sp, textAlign = TextAlign.End, modifier = Modifier.width(50.dp))
                                                            Text(BusinessLogic.formatRupees(r.serviceCharge), fontSize = 10.sp, textAlign = TextAlign.End, modifier = Modifier.width(50.dp))
                                                            Text(BusinessLogic.formatRupees(r.paid), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = EmeraldDark, textAlign = TextAlign.End, modifier = Modifier.width(52.dp))
                                                            Column(modifier = Modifier.width(64.dp).padding(end = 4.dp), horizontalAlignment = Alignment.End) {
                                                                Text(
                                                                    BusinessLogic.formatRupees(r.currentBalance),
                                                                    fontSize = 11.sp,
                                                                    fontWeight = FontWeight.ExtraBold,
                                                                    color = if (r.currentBalance > 0.0) CrimsonRed else EmeraldDark
                                                                )
                                                                Text(r.statusLabel, fontSize = 9.sp, color = SlateMuted)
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
            }
        }
    }
}
