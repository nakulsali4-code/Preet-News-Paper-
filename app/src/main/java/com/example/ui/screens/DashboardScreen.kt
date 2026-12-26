package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TableChart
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConstants
import com.example.data.BusinessLogic
import com.example.data.PaperEntry
import com.example.ui.AppTab
import com.example.ui.AppUiState
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.PaperBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberGold
import com.example.ui.theme.AmberSoft
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.RoyalNavyDark
import com.example.ui.theme.RoyalNavyLight
import com.example.ui.theme.SkyBorder
import com.example.ui.theme.SkySoft
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SlateText
import com.example.ui.theme.VioletBorder
import com.example.ui.theme.VioletSoft
import com.example.ui.theme.VioletText
import com.example.ui.theme.paperCategoryColor

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    state: AppUiState,
    onRefresh: () -> Unit,
    onEditEntry: (PaperEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onMarkEntryRemDone: (String) -> Unit,
    onSnoozeEntryRem: (String) -> Unit,
    onMarkEntrySeen: (String) -> Unit,
    onMarkAllFeedSeen: (Set<String>) -> Unit,
    onMarkReminderDone: (String) -> Unit,
    onSnoozeReminder: (String) -> Unit,
    onToggleNakulAccess: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenLineSwitcher: () -> Unit
) {
    val user = state.currentUser ?: return
    val db = state.db
    val lineTotals = remember(db) { BusinessLogic.lineTotalsAll(db) }
    val grandCounts = remember(lineTotals) {
        (0 until 6).map { idx -> AppConstants.LINES.sumOf { lineTotals[it]?.getOrElse(idx) { 0 } ?: 0 } }
    }
    val grandTotal = grandCounts.sum()

    val expandedLines = remember { mutableStateMapOf<String, Boolean>() }
    var deleteCandidate by remember { mutableStateOf<PaperEntry?>(null) }
    // Category drill-down modal: Pair(category, optional lineFilter)
    var categoryDetailTarget by remember { mutableStateOf<Pair<String, String?>?>(null) }

    val todayIso = remember(state.syncVersion) { BusinessLogic.todayIso() }
    val tomorrowIso = remember(state.syncVersion) { BusinessLogic.isoPlusDays(1) }
    val nowHm = remember(state.syncVersion, db.reminders) { BusinessLogic.currentTimeHm() }
    val threeDaysAgoIso = remember(state.syncVersion) { BusinessLogic.isoPlusDays(-3) }

    fun normalizeHm(raw: String): String {
        val parts = raw.trim().split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return "00:00"
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return "%02d:%02d".format(h.coerceIn(0, 23), m.coerceIn(0, 59))
    }

    val dueScheduledReminders = remember(db.reminders, user.id, todayIso, nowHm) {
        db.reminders.filter { r ->
            (r.forStaff == user.id || r.forStaff == "ALL") &&
                r.doneMap[user.id] != true &&
                r.snoozeMap[user.id] != todayIso &&
                (r.date < todayIso || (r.date == todayIso && normalizeHm(r.time) <= nowHm))
        }.sortedBy { "${it.date} ${normalizeHm(it.time)}" }
    }

    val dueEntryReminders = remember(db.paperEntries, todayIso, tomorrowIso, user) {
        db.paperEntries.filter { e ->
            (!user.isOwner || state.selectedOwnerLine == null || e.lineName == state.selectedOwnerLine) &&
                e.createdAt.isNotBlank() &&
                e.entryDate > e.createdAt &&
                !e.remDone &&
                e.entryDate <= tomorrowIso &&
                e.remSnooze != todayIso
        }.sortedBy { it.entryDate }
    }

    val ownerStaffFeed = remember(db.paperEntries, user, state.selectedOwnerLine, threeDaysAgoIso) {
        if (!user.isOwner) emptyList()
        else {
            val l = state.selectedOwnerLine
            db.paperEntries.filter { e ->
                (l == null || e.lineName == l) &&
                    e.staffId.isNotBlank() &&
                    e.staffId != "STAFF01" &&
                    !e.seen &&
                    (e.createdAt.ifBlank { e.entryDate }) >= threeDaysAgoIso
            }.take(30)
        }
    }

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Line & Paper Wise Total Table (topmost card matching v32)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, SlateBorder)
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
                                    text = "કંપની / લાઇન મુજબ પેપર ટોટલ",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall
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

                                // Line rows
                                AppConstants.LINES.forEachIndexed { idx, line ->
                                    val counts = lineTotals[line] ?: List(6) { 0 }
                                    val sum = counts.sum()
                                    if (idx > 0) HorizontalDivider(color = SlateBorder.copy(alpha = 0.5f))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (idx % 2 == 1) Color(0xFFF8FAFC) else Color.White),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = AppConstants.LINE_SHORT_GU[line] ?: line,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = SlateText,
                                            modifier = Modifier
                                                .width(68.dp)
                                                .padding(horizontal = 6.dp, vertical = 8.dp)
                                        )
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

            // 2. Scheduled Owner/Staff Reminders
            if (dueScheduledReminders.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = VioletSoft),
                        border = BorderStroke(2.dp, VioletBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "⏰ રિમાઇન્ડર (${dueScheduledReminders.size})",
                                color = VioletText,
                                style = MaterialTheme.typography.titleMedium
                            )
                            dueScheduledReminders.forEach { rem ->
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = rem.text,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "📅 ${rem.date} · ⏰ ${rem.time.ifBlank { "09:00" }}",
                                                color = SlateMuted,
                                                fontWeight = FontWeight.SemiBold,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Surface(
                                                color = VioletSoft,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "👤 ${AppConstants.STAFF_NAMES_GU[rem.forStaff] ?: rem.forStaff}",
                                                    color = VioletText,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onMarkReminderDone(rem.id) },
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Text("હા, થઈ ગયું", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Button(
                                                onClick = { onSnoozeReminder(rem.id) },
                                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Text("ના, પછી", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Future-dated Paper Entry Reminders
            if (dueEntryReminders.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = AmberSoft),
                        border = BorderStroke(2.dp, AmberGold)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "⏰ પેપર રિમાઇન્ડર (${dueEntryReminders.size})",
                                color = Color(0xFF78350F),
                                style = MaterialTheme.typography.titleMedium
                            )
                            dueEntryReminders.forEach { e ->
                                val diff = BusinessLogic.daysBetween(todayIso, e.entryDate)
                                val whenLabel = when {
                                    diff > 0 -> "કાલે"
                                    diff == 0L -> "આજે"
                                    else -> "${-diff} દિવસ મોડું"
                                }
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "$whenLabel · ${e.buildingName} ${e.houseNumber}",
                                            fontWeight = FontWeight.ExtraBold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = "${e.activeOrStoppedPapers().joinToString(", ")} ${if (e.isStopped) "બંધ કરવાનું" else "ચાલુ કરવાનું"}",
                                            color = if (e.isStopped) CrimsonRed else EmeraldDark,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        if (e.custName.isNotBlank() || e.custMobile.isNotBlank()) {
                                            Text(
                                                text = "${e.custName} ${e.custMobile}".trim(),
                                                color = SlateMuted,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onMarkEntryRemDone(e.entryId) },
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Text("હા, કરી દીધું", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                            Button(
                                                onClick = { onSnoozeEntryRem(e.entryId) },
                                                colors = ButtonDefaults.buttonColors(containerColor = CrimsonRed),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Text("ના, હજી નહીં", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Owner Staff New Entry Feed
            if (ownerStaffFeed.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SkySoft),
                        border = BorderStroke(2.dp, SkyBorder)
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
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = RoyalNavy,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "સ્ટાફની નવી એન્ટ્રી (${ownerStaffFeed.size})",
                                        color = RoyalNavyDark,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                }
                                Button(
                                    onClick = { onMarkAllFeedSeen(ownerStaffFeed.map { it.entryId }.toSet()) },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("બધી જોઈ લીધી", fontSize = 11.sp)
                                }
                            }
                            ownerStaffFeed.forEach { e ->
                                Surface(
                                    color = Color.White,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${e.workerName} · ${e.buildingName} ${e.houseNumber}",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                            Text(
                                                text = "${e.activeOrStoppedPapers().joinToString(", ")} ${e.status} · ${e.entryDate}",
                                                color = if (e.isStopped) CrimsonRed else EmeraldDark,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                        }
                                        IconButton(onClick = { onMarkEntrySeen(e.entryId) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Mark seen",
                                                tint = EmeraldDark
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Expandable Line Accordions (with recent entries history)
            AppConstants.LINES.forEach { line ->
                item(key = "line_acc_$line") {
                    val counts = lineTotals[line] ?: List(6) { 0 }
                    val tot = counts.sum()
                    val isExpanded = expandedLines[line] == true
                    val lineEntries = remember(db.paperEntries, line) {
                        db.paperEntries.filter { it.lineName == line }
                            .sortedByDescending { it.createdAt.ifBlank { it.entryDate } }
                            .take(60)
                    }
                    val activeByBldg = remember(db.paperEntries, line) {
                        BusinessLogic.computeActiveHouseMap(db.paperEntries.filter { it.lineName == line })
                            .groupBy { it.buildingId }
                    }

                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.8f))
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { expandedLines[line] = !isExpanded }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = AppConstants.LINE_SHORT_GU[line] ?: line,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.width(58.dp)
                                )
                                FlowRow(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    AppConstants.PAPER_CATEGORIES.forEachIndexed { idx, cat ->
                                        Text(
                                            text = "$cat ${counts[idx]}",
                                            color = paperCategoryColor(cat),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                Text(
                                    text = tot.toString(),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = RoyalNavy
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = "Expand or collapse",
                                    tint = SlateMuted,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            AnimatedVisibility(visible = isExpanded) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                                ) {
                                    if (lineEntries.isEmpty()) {
                                        Text(
                                            text = "આ લાઇનની વિગત તમારા માટે ઉપલબ્ધ નથી (ફક્ત કુલ આંકડા).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SlateMuted
                                        )
                                    } else {
                                        if (activeByBldg.isNotEmpty()) {
                                            val summary = activeByBldg.entries.joinToString(" · ") { (bid, houses) ->
                                                val nm = db.buildings.firstOrNull { it.buildingId == bid }?.buildingName ?: ""
                                                "$nm: ${houses.size} ઘર"
                                            }
                                            Text(
                                                text = summary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SlateMuted,
                                                modifier = Modifier.padding(bottom = 6.dp)
                                            )
                                        }
                                        lineEntries.forEach { entry ->
                                            HorizontalDivider(color = SlateBorder.copy(alpha = 0.5f))
                                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = "${entry.buildingName} · ${entry.houseNumber}",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp
                                                    )
                                                    Text(
                                                        text = entry.entryDate,
                                                        fontSize = 11.sp,
                                                        color = SlateMuted
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = entry.workerName,
                                                        fontSize = 11.sp,
                                                        color = SlateMuted,
                                                        modifier = Modifier.padding(end = 6.dp)
                                                    )
                                                    StatusPill(isStopped = entry.isStopped)
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    FlowRow(
                                                        modifier = Modifier.weight(1f),
                                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        entry.activeOrStoppedPapers().forEach { PaperBadge(it) }
                                                    }
                                                    IconButton(onClick = { onEditEntry(entry) }) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Edit,
                                                            contentDescription = "Edit",
                                                            tint = Color(0xFFB45309),
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    IconButton(onClick = { deleteCandidate = entry }) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Delete,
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
                }
            }

            // 6. Owner Controls (Switch Line, Nakul Permission, Private Notes)
            if (user.isOwner) {
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenLineSwitcher,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalNavy),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("switch_line_button")
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("લાઇન બદલો", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onToggleNakulAccess,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmberGold,
                                    contentColor = SlateText
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .heightIn(min = 48.dp)
                                    .testTag("nakul_permission_button")
                            ) {
                                Text(
                                    text = "નકુલ પરવાનગી: ${if (db.nakulFullAccess) "ચાલુ" else "બંધ"}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        Button(
                            onClick = onOpenNotes,
                            colors = ButtonDefaults.buttonColors(containerColor = VioletText),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("open_notes_button")
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "અંગત નોંધ અને રિમાઇન્ડર",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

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
                                    modifier = Modifier.padding(start = 10.dp, top = 4.dp, bottom = 4.dp, end = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${entry.buildingName} · ${entry.houseNumber}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(
                                            text = "${entry.entryDate} · ${entry.workerName}",
                                            fontSize = 10.sp,
                                            color = SlateMuted
                                        )
                                    }
                                    StatusPill(isStopped = entry.isStopped)
                                    IconButton(onClick = {
                                        categoryDetailTarget = null
                                        onEditEntry(entry)
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = Color(0xFFB45309), modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { deleteCandidate = entry }) {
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
