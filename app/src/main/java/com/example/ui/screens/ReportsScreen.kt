package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppConstants
import com.example.data.BusinessLogic
import com.example.ui.AppUiState
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.paperCategoryColor
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportsScreen(state: AppUiState) {
    val db = state.db
    val canMoney = state.canAccessBilling()
    val lineTotals = remember(db) { BusinessLogic.lineTotalsAll(db) }
    val todayPapers = remember(db.paperEntries) {
        val today = BusinessLogic.todayIso()
        db.paperEntries.filter { it.entryDate == today }.sumOf { it.totalPapers }
    }
    val activeCustomers = remember(db.customers) {
        db.customers.count { it.status == "Active" }
    }
    val totalBillAmt = remember(db.monthlyBills) { db.monthlyBills.sumOf { it.totalBill } }
    val totalPaidAmt = remember(db.customerPayments) { db.customerPayments.sumOf { it.totalAmount } }
    val outstanding = (totalBillAmt - totalPaidAmt).coerceAtLeast(0.0)

    var focusCategory by remember { mutableStateOf<String?>(null) }
    var barTip by remember { mutableStateOf("") }
    var billTip by remember { mutableStateOf("") }
    var pendingTip by remember { mutableStateOf("") }

    val catTotals = remember(lineTotals) {
        AppConstants.PAPER_CATEGORIES.mapIndexed { idx, _ ->
            AppConstants.LINES.sumOf { lineTotals[it]?.getOrElse(idx) { 0 } ?: 0 }
        }
    }
    val catGrandTotal = catTotals.sum()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // KPI 2x2 Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    KpiCard("આજના કુલ પેપર", todayPapers.toString(), RoyalNavy, Modifier.weight(1f))
                    KpiCard("સક્રિય ગ્રાહકો", activeCustomers.toString(), EmeraldGreen, Modifier.weight(1f))
                }
                if (canMoney) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KpiCard("માસિક બિલિંગ", BusinessLogic.formatRupees(totalBillAmt), Color(0xFFD97706), Modifier.weight(1f))
                        KpiCard("કુલ બાકી લેણું", BusinessLogic.formatRupees(outstanding), CrimsonRed, Modifier.weight(1f))
                    }
                }
            }
        }

        // Chart 1: Line-wise Active Papers Grouped Bar Chart
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("📰 લાઇન મુજબ ચાલુ પેપર", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    if (barTip.isNotBlank()) {
                        Text(barTip, color = RoyalNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val maxVal = (lineTotals.values.flatten().maxOrNull() ?: 1).coerceAtLeast(1)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .pointerInput(lineTotals, focusCategory) {
                                detectTapGestures { offset ->
                                    val gw = (size.width - 24f) / 3f
                                    val groupIdx = ((offset.x - 12f) / gw).toInt().coerceIn(0, 2)
                                    val innerX = offset.x - (12f + groupIdx * gw + 8f)
                                    val bw = (gw - 16f) / 6f
                                    val catIdx = (innerX / bw).toInt().coerceIn(0, 5)
                                    val cat = AppConstants.PAPER_CATEGORIES[catIdx]
                                    focusCategory = if (focusCategory == cat) null else cat
                                    barTip = if (focusCategory != null) {
                                        "$cat → " + AppConstants.LINES.joinToString(" · ") { l ->
                                            "${AppConstants.LINE_SHORT_GU[l]}: ${lineTotals[l]?.getOrElse(catIdx) { 0 } ?: 0}"
                                        }
                                    } else ""
                                }
                            }
                    ) {
                        val w = size.width
                        val h = size.height
                        val bottomY = h - 26f
                        val topY = 20f
                        val chartH = bottomY - topY

                        // Grid lines
                        for (i in 1..3) {
                            val y = topY + chartH * i / 4f
                            drawLine(Color(0xFFE2E8F0), Offset(8f, y), Offset(w - 8f, y), strokeWidth = 1f)
                        }
                        drawLine(Color(0xFF64748B), Offset(8f, bottomY), Offset(w - 8f, bottomY), strokeWidth = 2f)

                        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            textSize = 24f
                            typeface = Typeface.DEFAULT_BOLD
                            color = android.graphics.Color.parseColor("#334155")
                            textAlign = Paint.Align.CENTER
                        }
                        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            textSize = 22f
                            typeface = Typeface.DEFAULT_BOLD
                            color = android.graphics.Color.parseColor("#0F172A")
                            textAlign = Paint.Align.CENTER
                        }

                        val gw = (w - 24f) / 3f
                        AppConstants.LINES.forEachIndexed { gi, line ->
                            val vals = lineTotals[line] ?: List(6) { 0 }
                            val bw = (gw - 16f) / 6f
                            vals.forEachIndexed { ci, v ->
                                val cat = AppConstants.PAPER_CATEGORIES[ci]
                                val alpha = if (focusCategory == null || focusCategory == cat) 1f else 0.18f
                                val bh = chartH * (v.toFloat() / maxVal.toFloat())
                                val bx = 12f + gi * gw + 8f + ci * bw
                                drawRect(
                                    color = paperCategoryColor(cat).copy(alpha = alpha),
                                    topLeft = Offset(bx, bottomY - bh),
                                    size = Size((bw - 4f).coerceAtLeast(2f), bh)
                                )
                                if (focusCategory == null || focusCategory == cat) {
                                    drawContext.canvas.nativeCanvas.drawText(
                                        v.toString(),
                                        bx + (bw - 4f) / 2f,
                                        bottomY - bh - 6f,
                                        valuePaint
                                    )
                                }
                            }
                            drawContext.canvas.nativeCanvas.drawText(
                                AppConstants.LINE_SHORT_GU[line] ?: line,
                                12f + gi * gw + gw / 2f,
                                h - 4f,
                                labelPaint
                            )
                        }
                    }
                }
            }
        }

        // Chart 2: Donut Chart (Paper Category Share)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("🍩 પેપર કેટેગરી", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(modifier = Modifier.size(140.dp), contentAlignment = Alignment.Center) {
                            val totalSafe = catGrandTotal.coerceAtLeast(1).toFloat()
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(catTotals, focusCategory) {
                                        detectTapGestures { offset ->
                                            val cx = size.width / 2f
                                            val cy = size.height / 2f
                                            val dist = hypot(offset.x - cx, offset.y - cy)
                                            if (dist < min(size.width, size.height) * 0.25f) {
                                                focusCategory = null
                                                barTip = ""
                                                return@detectTapGestures
                                            }
                                            var angle = (atan2(offset.y - cy, offset.x - cx) * 180f / PI.toFloat() + 90f)
                                            if (angle < 0f) angle += 360f
                                            var acc = 0f
                                            catTotals.forEachIndexed { idx, v ->
                                                val sweep = 360f * v / totalSafe
                                                if (angle in acc..(acc + sweep)) {
                                                    val cat = AppConstants.PAPER_CATEGORIES[idx]
                                                    focusCategory = if (focusCategory == cat) null else cat
                                                    barTip = if (focusCategory != null) "$cat · કુલ: $v" else ""
                                                }
                                                acc += sweep
                                            }
                                        }
                                    }
                            ) {
                                var startAngle = -90f
                                val strokeWidth = 28.dp.toPx()
                                if (catGrandTotal == 0) {
                                    drawCircle(
                                        color = Color(0xFFE2E8F0),
                                        style = Stroke(width = strokeWidth)
                                    )
                                } else {
                                    catTotals.forEachIndexed { idx, v ->
                                        val cat = AppConstants.PAPER_CATEGORIES[idx]
                                        val sweep = 360f * v / totalSafe
                                        val alpha = if (focusCategory == null || focusCategory == cat) 1f else 0.2f
                                        drawArc(
                                            color = paperCategoryColor(cat).copy(alpha = alpha),
                                            startAngle = startAngle,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            style = Stroke(width = strokeWidth)
                                        )
                                        startAngle += sweep
                                    }
                                }
                            }
                            val centerCount = focusCategory?.let { fc ->
                                val idx = AppConstants.PAPER_CATEGORIES.indexOf(fc)
                                catTotals.getOrElse(idx) { 0 }
                            } ?: catGrandTotal
                            Text(
                                text = centerCount.toString(),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = focusCategory?.let { paperCategoryColor(it) } ?: RoyalNavy
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            AppConstants.PAPER_CATEGORIES.forEachIndexed { idx, cat ->
                                val isActive = focusCategory == null || focusCategory == cat
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            focusCategory = if (focusCategory == cat) null else cat
                                            barTip = if (focusCategory != null) "$cat · કુલ: ${catTotals[idx]}" else ""
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(paperCategoryColor(cat).copy(alpha = if (isActive) 1f else 0.25f))
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "$cat  ${catTotals[idx]}",
                                        color = paperCategoryColor(cat).copy(alpha = if (isActive) 1f else 0.35f),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Chart 3: Monthly Bill vs Paid (billing permission required)
        if (canMoney) {
            item {
                val months = remember { BusinessLogic.recentMonths(6) }
                val bills = remember(db.monthlyBills, months) {
                    months.map { m -> db.monthlyBills.filter { it.billingMonth == m }.sumOf { it.totalBill } }
                }
                val paids = remember(db.customerPayments, months) {
                    months.map { m -> db.customerPayments.filter { it.paymentDate.take(7) == m }.sumOf { it.totalAmount } }
                }
                val maxAmt = (bills + paids).maxOrNull()?.coerceAtLeast(1.0) ?: 1.0

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("💰 મહિના પ્રમાણે બિલ / જમા", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            Text("■ બિલ   ■ જમા", fontSize = 11.sp, color = RoyalNavy, fontWeight = FontWeight.Bold)
                        }
                        if (billTip.isNotBlank()) {
                            Text(billTip, color = RoyalNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .pointerInput(bills, paids) {
                                    detectTapGestures { offset ->
                                        val gw = (size.width - 20f) / 6f
                                        val idx = ((offset.x - 10f) / gw).toInt().coerceIn(0, 5)
                                        billTip = "${BusinessLogic.monthLabel(months[idx])} · બિલ: ${BusinessLogic.formatRupees(bills[idx])} · જમા: ${BusinessLogic.formatRupees(paids[idx])}"
                                    }
                                }
                        ) {
                            val w = size.width
                            val h = size.height
                            val bottomY = h - 24f
                            val chartH = bottomY - 16f
                            val gw = (w - 20f) / 6f
                            drawLine(Color(0xFF64748B), Offset(10f, bottomY), Offset(w - 10f, bottomY), 2f)

                            val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                textSize = 22f
                                typeface = Typeface.DEFAULT_BOLD
                                color = android.graphics.Color.parseColor("#334155")
                                textAlign = Paint.Align.CENTER
                            }
                            months.forEachIndexed { i, m ->
                                val bx = 10f + i * gw
                                val bw = (gw - 12f) / 2f
                                val hBill = (chartH * bills[i] / maxAmt).toFloat()
                                val hPaid = (chartH * paids[i] / maxAmt).toFloat()
                                drawRect(RoyalNavy, Offset(bx + 4f, bottomY - hBill), Size(bw - 2f, hBill))
                                drawRect(EmeraldGreen, Offset(bx + 4f + bw, bottomY - hPaid), Size(bw - 2f, hPaid))
                                drawContext.canvas.nativeCanvas.drawText(
                                    BusinessLogic.monthLabel(m),
                                    bx + gw / 2f,
                                    h - 4f,
                                    lblPaint
                                )
                            }
                        }
                    }
                }
            }

            // Chart 4: Top Pending Buildings Horizontal Bar Chart
            item {
                val pendingRows = remember(db.buildings, db.monthlyBills, db.customerPayments) {
                    db.buildings.map { b ->
                        val due = db.monthlyBills.filter { it.buildingId == b.buildingId }.sumOf { it.totalBill } -
                            db.customerPayments.filter { it.buildingId == b.buildingId }.sumOf { it.totalAmount }
                        b.buildingName to due
                    }.filter { it.second > 0.0 }
                        .sortedByDescending { it.second }
                        .take(5)
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("⏳ સૌથી વધુ બાકી (બિલ્ડિંગ)", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                        if (pendingTip.isNotBlank()) {
                            Text(pendingTip, color = CrimsonRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        if (pendingRows.isEmpty()) {
                            Text("કોઈ બાકી નથી ✔", color = EmeraldGreen, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        } else {
                            val maxDue = pendingRows.maxOf { it.second }.coerceAtLeast(1.0)
                            pendingRows.forEach { (name, due) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { pendingTip = "$name: ${BusinessLogic.formatRupees(due)} બાકી" }
                                        .padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = name.take(14),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(105.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(18.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFFF1F5F9))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(fraction = min(1f, (due / maxDue).toFloat()))
                                                .height(18.dp)
                                                .background(CrimsonRed)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = BusinessLogic.formatRupees(due),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CrimsonRed
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun KpiCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = title, color = SlateMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, color = color, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
    }
}
