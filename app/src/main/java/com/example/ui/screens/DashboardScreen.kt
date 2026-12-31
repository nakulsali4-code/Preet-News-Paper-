package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConstants
import com.example.data.BusinessLogic
import com.example.data.PaperEntry
import com.example.ui.AppUiState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.PaperBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.RoyalNavyDark
import com.example.ui.theme.RoyalNavyLight
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText
import com.example.ui.theme.lineBadgeColor
import com.example.ui.theme.lineBgColor
import com.example.ui.theme.lineTextColor
import com.example.ui.theme.paperCategoryColor
import com.example.ui.theme.staffBgColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: AppUiState,
    onRefresh: () -> Unit,
    onEditEntry: (PaperEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    suvicharQuote: String = "",
    suvicharCount: Int = 1500,
    onNextSuvichar: () -> Unit = {}
) {
    if (state.currentUser == null) return
    val db = state.db
    val lineTotals = remember(db) { BusinessLogic.lineTotalsAll(db) }
    val grandCounts = remember(lineTotals) {
        (0 until 6).map { idx -> AppConstants.LINES.sumOf { lineTotals[it]?.getOrElse(idx) { 0 } ?: 0 } }
    }
    val grandTotal = grandCounts.sum()
    val activeCustomers = remember(db.customers) {
        db.customers.count { it.status == "Active" }
    }

    var deleteCandidate by remember { mutableStateOf<PaperEntry?>(null) }
    // Category drill-down modal: Pair(category, optional lineFilter)
    var categoryDetailTarget by remember { mutableStateOf<Pair<String, String?>?>(null) }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 0. Full Suvichar card on Home Screen (always readable in full without clicking)
            if (suvicharQuote.isNotBlank()) {
                item(key = "home_suvichar_card") {
                    HomeSuvicharCard(
                        quote = suvicharQuote,
                        totalQuotes = suvicharCount,
                        onNext = onNextSuvichar
                    )
                }
            }

            // 1. Line & Paper Wise Total Table (topmost data card)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.5.dp, RoyalNavy.copy(alpha = 0.25f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(RoyalNavy)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.TableChart,
                                    contentDescription = null,
                                    tint = AmberGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "લાઇન મુજબ ટોટલ પેપર",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "કુલ: $grandTotal",
                                    color = AmberGold,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            Column(modifier = Modifier.width(390.dp)) {
                                // Table header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(RoyalNavyLight),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = BusinessLogic.todayDisplay(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .width(68.dp)
                                            .padding(horizontal = 4.dp, vertical = 8.dp)
                                    )
                                    AppConstants.PAPER_CATEGORIES.forEach { cat ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(paperCategoryColor(cat))
                                                .clickable { categoryDetailTarget = cat to null }
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = cat,
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(52.dp)
                                            .background(RoyalNavyDark)
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Total",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }

                                // Line rows colored according to line name (ગોલ્ડન / સિલ્વર / સોસાયટી)
                                AppConstants.LINES.forEachIndexed { idx, line ->
                                    val counts = lineTotals[line] ?: List(6) { 0 }
                                    val sum = counts.sum()
                                    val rowBg = lineBgColor(line).copy(alpha = 0.55f)
                                    val badgeCol = lineBadgeColor(line)
                                    val labelCol = lineTextColor(line)
                                    if (idx > 0) HorizontalDivider(color = SlateBorder.copy(alpha = 0.6f))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(rowBg),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(68.dp)
                                                .padding(horizontal = 4.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Surface(
                                                color = badgeCol,
                                                shape = RoundedCornerShape(7.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(
                                                    text = AppConstants.LINE_SHORT_GU[line] ?: line,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color.White,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        AppConstants.PAPER_CATEGORIES.forEachIndexed { ci, cat ->
                                            val c = paperCategoryColor(cat)
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .background(c.copy(alpha = 0.1f))
                                                    .clickable { categoryDetailTarget = cat to line }
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = counts[ci].toString(),
                                                    color = c,
                                                    fontSize = 17.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(52.dp)
                                                .background(Color(0xFFDBEAFE).copy(alpha = 0.6f))
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = sum.toString(),
                                                color = RoyalNavy,
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(thickness = 2.dp, color = RoyalNavy)
                                // Grand Total row
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFDBEAFE)),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "કુલ",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = RoyalNavy,
                                        modifier = Modifier
                                            .width(68.dp)
                                            .padding(horizontal = 6.dp, vertical = 9.dp)
                                    )
                                    AppConstants.PAPER_CATEGORIES.forEachIndexed { ci, cat ->
                                        Text(
                                            text = grandCounts[ci].toString(),
                                            color = paperCategoryColor(cat),
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { categoryDetailTarget = cat to null }
                                                .padding(vertical = 9.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(52.dp)
                                            .background(AmberGold)
                                            .padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = grandTotal.toString(),
                                            color = SlateText,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Only two KPI cards: કુલ પેપર & સક્રિય ગ્રાહકો
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DashboardStatCard(
                        title = "કુલ પેપર",
                        value = grandTotal.toString(),
                        icon = Icons.Rounded.Newspaper,
                        accentColor = RoyalNavy,
                        bgColor = Color(0xFFEFF6FF),
                        modifier = Modifier.weight(1f)
                    )
                    DashboardStatCard(
                        title = "સક્રિય ગ્રાહકો",
                        value = activeCustomers.toString(),
                        icon = Icons.Rounded.Group,
                        accentColor = EmeraldGreen,
                        bgColor = Color(0xFFECFDF5),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    // Category drill-down modal sheet
    categoryDetailTarget?.let { (cat, lineFilter) ->
        ModalBottomSheet(onDismissRequest = { categoryDetailTarget = null }) {
            val catColor = paperCategoryColor(cat)
            val scopedEntries = db.paperEntries.filter { e ->
                (lineFilter == null || e.lineName == lineFilter) &&
                    (e.countOf(cat) > 0 || (e.isStopped && cat in e.stopPapers))
            }.sortedByDescending { it.createdAt.ifBlank { it.entryDate } }
            val activeHouses = BusinessLogic.computeActiveHouseMap(
                db.paperEntries.filter { lineFilter == null || it.lineName == lineFilter }
            ).filter { cat in it.papers }
            val titleScope = if (lineFilter == null) "બધી લાઇન" else (AppConstants.LINE_SHORT_GU[lineFilter] ?: lineFilter)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaperBadge(cat)
                        Text(
                            text = "$titleScope · ચાલુ: ${activeHouses.size} · ઇતિહાસ: ${scopedEntries.size}",
                            color = catColor,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
                if (activeHouses.isNotEmpty()) {
                    item {
                        Text(
                            text = "ચાલુ મકાન (${activeHouses.size})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = RoyalNavy,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    activeHouses.forEach { h ->
                        item(key = "cat_active_${h.buildingId}_${h.houseNumber}") {
                            val (cn, cm) = BusinessLogic.customerInfoOf(db, h.buildingId, h.houseNumber)
                            Surface(
                                color = catColor.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, catColor.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${h.buildingName} · ${h.houseNumber}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        if (cn.isNotBlank() || cm.isNotBlank()) {
                                            Text("$cn $cm".trim(), fontSize = 10.sp, color = SlateMuted)
                                        }
                                    }
                                    StatusPill(isStopped = false)
                                }
                            }
                        }
                    }
                }
                item {
                    Text(
                        text = "એન્ટ્રી ઇતિહાસ (${scopedEntries.size})",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = SlateText,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                if (scopedEntries.isEmpty()) {
                    item {
                        Text(
                            text = "આ પેપર માટે કોઈ વિગત નથી.",
                            color = SlateMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                } else {
                    scopedEntries.take(80).forEach { entry ->
                        item(key = "cat_hist_${entry.entryId}") {
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "${entry.buildingName} · ${entry.houseNumber}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                color = staffBgColor(entry.workerName.ifBlank { entry.staffId }),
                                                shape = RoundedCornerShape(5.dp)
                                            ) {
                                                Text(
                                                    text = entry.workerName.ifBlank { entry.staffId },
                                                    color = Color.White,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                            Text(
                                                text = entry.entryDate,
                                                fontSize = 10.sp,
                                                color = SlateMuted
                                            )
                                        }
                                    }
                                    StatusPill(isStopped = entry.isStopped)
                                    IconButton(onClick = {
                                        categoryDetailTarget = null
                                        onEditEntry(entry)
                                    }) {
                                        Icon(
                                            Icons.Rounded.Edit,
                                            contentDescription = "Edit",
                                            tint = Color(0xFFB45309),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = { deleteCandidate = entry }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Delete",
                                            tint = CrimsonRed,
                                            modifier = Modifier.size(18.dp)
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

    deleteCandidate?.let { entry ->
        ConfirmActionDialog(
            title = "એન્ટ્રી કાઢી નાખો?",
            message = "${entry.buildingName} ${entry.houseNumber} (${entry.entryDate}) ની એન્ટ્રી કાઢી નાખવી છે?",
            confirmText = "હા, કાઢી નાખો",
            onDismiss = { deleteCandidate = null },
            onConfirm = { onDeleteEntry(entry.entryId) }
        )
    }
}

@Composable
private fun DashboardStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = accentColor,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    color = SlateText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = value,
                    color = accentColor,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun HomeSuvicharCard(
    quote: String,
    totalQuotes: Int,
    onNext: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_suvichar_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(2.dp, CrimsonRed),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFFFF8C5),
                            Color(0xFFFFFDE7),
                            Color(0xFFFFE082)
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = CrimsonRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "આજનો સુવિચાર",
                        color = Color(0xFF991B1B),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        color = Color(0xFF991B1B).copy(alpha = 0.12f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "$totalQuotes+",
                            color = Color(0xFF991B1B),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("home_suvichar_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "નવો સુવિચાર બતાવો",
                        tint = Color(0xFF991B1B),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Text(
                text = quote,
                color = SlateText,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

