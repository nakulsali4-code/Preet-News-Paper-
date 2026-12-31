package com.example.data

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ActiveHousePapers(
    val buildingId: String,
    val buildingName: String,
    val houseNumber: String,
    val lastEntry: PaperEntry,
    val papers: List<String>
)

data class HousePaperState(
    val houseNumber: String,
    val active: List<String>,
    val stopped: List<String>
)

data class PaymentRow(
    val houseNumber: String,
    val customerName: String,
    val customerMobile: String,
    val activePapers: List<String>,
    val monthPending: List<Pair<String, Double>>,
    val totalPending: Double
)

data class LedgerMonthRow(
    val month: String,
    val bill: MonthlyBill?,
    val previousBalance: Double,
    val paperCost: Double,
    val serviceCharge: Double,
    val totalBill: Double,
    val paid: Double,
    val currentBalance: Double,
    val statusLabel: String
)

object BusinessLogic {
    private val isoDateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val wingHouseRegex = Regex("^(?:([A-Z]+\\d*)-|([A-Z]+)[-\\s]*|(\\d+)-)\\s*(\\d+)")
    private val wingPrefixRegex = Regex("^([A-Z]+\\d*|\\d+)-")
    private val galiPrefixRegex = Regex("(?:^|(?<=[,;\\s]))(?:ગલી|GALI|LANE|STREET)\\s*-?\\s*(?=\\d)", RegexOption.IGNORE_CASE)
    private val galiCodeNumRegex = Regex("^G(\\d+[A-Z]?)$")
    private val alphaNumSplitRegex = Regex("^([A-Z]*)(\\d*)(.*)$")

    fun todayIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun todayDisplay(): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        return sdf.format(Date())
    }

    fun currentTimeHm(): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.US)
        return sdf.format(Date())
    }

    fun currentMonthIso(): String = todayIso().take(7)

    fun isoPlusDays(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, days)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    fun recentMonths(count: Int = 6): List<String> {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return buildList {
            for (i in (count - 1) downTo 0) {
                val c = cal.clone() as Calendar
                c.add(Calendar.MONTH, -i)
                add(sdf.format(c.time))
            }
        }
    }

    fun monthLabel(ym: String): String {
        if (ym.length < 7) return ym
        val mIdx = ym.substring(5, 7).toIntOrNull()?.minus(1) ?: return ym
        val base = AppConstants.MONTH_LABELS.getOrNull(mIdx) ?: return ym
        val thisYear = currentMonthIso().take(4)
        return if (ym.take(4) != thisYear) "$base ${ym.substring(2, 4)}" else base
    }

    fun daysInMonth(year: Int, month1Based: Int): Int {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month1Based - 1)
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun dayNameForDate(year: Int, month1Based: Int, day: Int): String {
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(Calendar.YEAR, year)
        cal.set(Calendar.MONTH, month1Based - 1)
        cal.set(Calendar.DAY_OF_MONTH, day)
        // Calendar.SUNDAY == 1 ... SATURDAY == 7
        return AppConstants.DAY_NAMES[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
    }

    fun daysBetween(fromIso: String, toIso: String): Long {
        if (!isoDateRegex.matches(fromIso) || !isoDateRegex.matches(toIso)) return 0L
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val d1 = sdf.parse(fromIso)?.time ?: return 0L
            val d2 = sdf.parse(toIso)?.time ?: return 0L
            ((d2 - d1) / 86_400_000L)
        } catch (_: Exception) {
            0L
        }
    }

    fun compareGroupCodes(a: String, b: String): Int {
        val ua = a.trim().uppercase(Locale.US)
        val ub = b.trim().uppercase(Locale.US)
        if (ua == ub) return 0
        val ma = alphaNumSplitRegex.matchEntire(ua)
        val mb = alphaNumSplitRegex.matchEntire(ub)
        if (ma != null && mb != null) {
            val (pa, naStr, ra) = ma.destructured
            val (pb, nbStr, rb) = mb.destructured
            if (pa != pb) return pa.compareTo(pb)
            val na = naStr.toIntOrNull()
            val nb = nbStr.toIntOrNull()
            if (na != null && nb != null && na != nb) return na.compareTo(nb)
            if (naStr != nbStr) return naStr.compareTo(nbStr)
            if (ra != rb) return ra.compareTo(rb)
        }
        return ua.compareTo(ub)
    }

    /**
     * Wing / Gali + floor descending house comparator:
     * A-1102, A-802, A-701, then B-1001; or G1-105, G1-101, then G2-102, ..., G10-101.
     */
    fun compareHouseNumbers(a: String, b: String): Int {
        fun parse(s: String): Pair<String, Int> {
            val upper = s.trim().uppercase(Locale.US)
            val m = wingHouseRegex.find(upper)
            return if (m != null) {
                val grp = m.groupValues[1].ifEmpty { m.groupValues[2] }.ifEmpty { m.groupValues[3] }
                Pair(grp, m.groupValues[4].toIntOrNull() ?: -1)
            } else {
                Pair(upper, -1)
            }
        }
        val (wa, na) = parse(a)
        val (wb, nb) = parse(b)
        if (wa != wb) return compareGroupCodes(wa, wb)
        return if (na != nb) nb.compareTo(na) else a.compareTo(b)
    }

    fun wingOfHouse(houseNumber: String): String {
        val m = wingPrefixRegex.find(houseNumber.trim().uppercase(Locale.US))
        return m?.groupValues?.get(1) ?: ""
    }

    /**
     * Normalizes a single wing/gali token. For societies, numeric entries like "1" or "ગલી 1"
     * become "G1" so saved house numbers ("G1-101") remain unambiguous in Google Sheets.
     */
    fun normalizeGroupCode(raw: String, isSociety: Boolean): String {
        val cleaned = raw.trim()
            .replace(galiPrefixRegex, "G")
            .uppercase(Locale.US)
            .replace(Regex("\\s+"), "")
            .trim('-')
        if (cleaned.isEmpty()) return ""
        return if (isSociety && cleaned.first().isDigit()) "G$cleaned" else cleaned
    }

    /**
     * Parses comma/space separated wings or society lane numbers (e.g. "1, 2, 3" or "ગલી 1, ગલી 2").
     */
    fun parseGroupList(raw: String, isSociety: Boolean): List<String> {
        val pre = raw.replace(galiPrefixRegex, "G")
        return pre.split(Regex("[,;\\s]+"))
            .map { normalizeGroupCode(it, isSociety) }
            .filter { it.isNotBlank() }
            .distinct()
    }

    /**
     * Human-readable Gujarati label for a wing or society gali code.
     */
    fun formatGroupLabel(code: String, isSociety: Boolean): String {
        val clean = code.trim().uppercase(Locale.US)
        if (clean.isEmpty()) return if (isSociety) "ગલી વગર" else "વિંગ વગર"
        return if (isSociety) {
            val m = galiCodeNumRegex.matchEntire(clean)
            if (m != null) "ગલી ${m.groupValues[1]}" else "ગલી $clean"
        } else {
            "વિંગ $clean"
        }
    }

    /**
     * Editable compact value shown in Directory text fields (e.g. "G1" -> "1" for societies).
     */
    fun formatGroupEditableValue(code: String, isSociety: Boolean): String {
        val clean = code.trim().uppercase(Locale.US)
        if (!isSociety) return clean
        val m = galiCodeNumRegex.matchEntire(clean)
        return m?.groupValues?.get(1) ?: clean
    }

    /**
     * Strips the selected wing/gali prefix from user house input while preserving digits.
     */
    fun stripGroupPrefix(houseRaw: String, selectedGroup: String): String {
        val item = houseRaw.trim().uppercase(Locale.US)
        val grp = selectedGroup.trim().uppercase(Locale.US)
        if (grp.isEmpty()) return item
        val exactPrefix = Regex("^${Regex.escape(grp)}[-\\s]+")
        if (exactPrefix.containsMatchIn(item)) {
            return item.replace(exactPrefix, "").trim()
        }
        val exactCompact = Regex("^${Regex.escape(grp)}(?=\\d)")
        if (grp.all { it.isLetter() } && exactCompact.containsMatchIn(item)) {
            return item.replace(exactCompact, "").trim()
        }
        return item
    }

    fun preserveOrderBuildingIds(db: AppDatabase): Set<String> =
        db.buildings.filter { it.type != "building" }.map { it.buildingId }.toSet()

    fun normalizePlaceKey(lineName: String, type: String, name: String): String {
        val cleanName = name.trim().replace(Regex("\\s+"), " ").lowercase(Locale.US)
        val cleanLine = lineName.trim().lowercase(Locale.US)
        val cleanType = type.trim().lowercase(Locale.US).ifEmpty { "building" }
        return "$cleanLine|$cleanType|$cleanName"
    }

    /**
     * Deduplicates buildings/societies/shops with the same (lineName, type, normalized name)
     * so no place ever appears twice in dropdowns, History, Directory, or Line Photo.
     */
    fun dedupeBuildings(buildings: List<Building>): List<Building> {
        val seen = LinkedHashMap<String, Building>()
        for (b in buildings) {
            val key = normalizePlaceKey(b.lineName, b.type, b.buildingName)
            val existing = seen[key]
            if (existing == null) {
                seen[key] = b
            } else if (existing.wings.isEmpty() && b.wings.isNotEmpty()) {
                seen[key] = existing.copy(wings = b.wings)
            }
        }
        return seen.values.toList()
    }

    /**
     * Maps every buildingId (including duplicate IDs for the same place name) to its canonical buildingId.
     */
    fun canonicalBuildingIdMap(buildings: List<Building>): Map<String, String> {
        val firstIdByKey = LinkedHashMap<String, String>()
        val result = LinkedHashMap<String, String>()
        for (b in buildings) {
            val key = normalizePlaceKey(b.lineName, b.type, b.buildingName)
            val canonical = firstIdByKey.getOrPut(key) { b.buildingId }
            result[b.buildingId] = canonical
        }
        return result
    }

    /**
     * Returns place IDs ordered by exact first entry order (oldest-to-newest replay),
     * followed by any places that have no entries yet in their insertion order.
     */
    fun orderedPlaceIdsForLine(db: AppDatabase, lineEntries: List<PaperEntry>): List<String> {
        val fromEntries = lineEntries.asReversed().map { it.buildingId }.distinct()
        val fromBuildings = db.buildings.map { it.buildingId }
        val base = (fromEntries + fromBuildings.filter { it !in fromEntries }).distinct()
        val custom = db.customPlaceOrder
        if (custom.isEmpty()) return base
        val indexMap = custom.withIndex().associate { it.value to it.index }
        return base.sortedBy { indexMap[it] ?: Int.MAX_VALUE }
    }

    fun applyCustomHouseOrder(
        items: List<ActiveHousePapers>,
        buildingId: String,
        customHouseOrder: Map<String, List<String>>,
        preserveDefaultOrder: Boolean
    ): List<ActiveHousePapers> {
        val custom = customHouseOrder[buildingId]
        val base = if (preserveDefaultOrder) items else items.sortedWith { a, b -> compareHouseNumbers(a.houseNumber, b.houseNumber) }
        if (custom.isNullOrEmpty()) return base
        val indexMap = custom.withIndex().associate { it.value to it.index }
        return base.sortedBy { indexMap[it.houseNumber] ?: (Int.MAX_VALUE - 1) }
    }

    fun computeActiveHouseMap(
        entries: List<PaperEntry>,
        asOfDate: String = todayIso(),
        preserveOrderBuildingIds: Set<String> = emptySet(),
        customHouseOrder: Map<String, List<String>> = emptyMap()
    ): List<ActiveHousePapers> {
        val indexed = entries.mapIndexed { idx, e -> idx to e }
            .filter { it.second.entryDate.isNotEmpty() && it.second.entryDate <= asOfDate }
            .sortedWith { a, b ->
                val dc = a.second.entryDate.compareTo(b.second.entryDate)
                if (dc != 0) dc else b.first.compareTo(a.first) // earlier index is newer (unshift semantics)
            }

        data class Acc(var last: PaperEntry, val state: MutableMap<String, Boolean>)
        val map = LinkedHashMap<String, Acc>()
        for ((_, e) in indexed) {
            val key = "${e.buildingId}|${e.houseNumber}"
            val acc = map.getOrPut(key) { Acc(e, mutableMapOf()) }
            acc.last = e
            e.activeOrStoppedPapers().forEach { paper ->
                acc.state[paper] = !e.isStopped
            }
        }

        val activeList = map.values.mapNotNull { acc ->
            val active = AppConstants.PAPER_CATEGORIES.filter { acc.state[it] == true }
            if (active.isEmpty()) null
            else ActiveHousePapers(
                buildingId = acc.last.buildingId,
                buildingName = acc.last.buildingName,
                houseNumber = acc.last.houseNumber,
                lastEntry = acc.last,
                papers = active
            )
        }
        if (preserveOrderBuildingIds.isEmpty() && customHouseOrder.isEmpty()) {
            return activeList.sortedWith { a, b -> compareHouseNumbers(a.houseNumber, b.houseNumber) }
        }
        // Keep exact place order (first seen), apply saved custom house order or default per place type
        val ordered = mutableListOf<ActiveHousePapers>()
        val byBuilding = activeList.groupBy { it.buildingId }
        for ((bid, items) in byBuilding) {
            ordered.addAll(
                applyCustomHouseOrder(
                    items = items,
                    buildingId = bid,
                    customHouseOrder = customHouseOrder,
                    preserveDefaultOrder = bid in preserveOrderBuildingIds
                )
            )
        }
        return ordered
    }

    fun computeHouseStates(
        entries: List<PaperEntry>,
        asOfDate: String = todayIso(),
        preserveOrder: Boolean = false
    ): List<HousePaperState> {
        val indexed = entries.mapIndexed { idx, e -> idx to e }
            .filter { it.second.entryDate.isNotEmpty() && it.second.entryDate <= asOfDate }
            .sortedWith { a, b ->
                val dc = a.second.entryDate.compareTo(b.second.entryDate)
                if (dc != 0) dc else b.first.compareTo(a.first)
            }

        val stateMap = LinkedHashMap<String, MutableMap<String, Boolean>>()
        for ((_, e) in indexed) {
            val st = stateMap.getOrPut(e.houseNumber) { mutableMapOf() }
            e.activeOrStoppedPapers().forEach { paper ->
                st[paper] = !e.isStopped
            }
        }

        val list = stateMap.entries.map { (house, st) ->
            HousePaperState(
                houseNumber = house,
                active = AppConstants.PAPER_CATEGORIES.filter { st[it] == true },
                stopped = AppConstants.PAPER_CATEGORIES.filter { st[it] == false }
            )
        }
        return if (preserveOrder) list else list.sortedWith { a, b -> compareHouseNumbers(a.houseNumber, b.houseNumber) }
    }

    fun lineTotalsAll(db: AppDatabase): Map<String, List<Int>> {
        val out = LinkedHashMap<String, List<Int>>()
        AppConstants.LINES.forEach { line ->
            val lineEntries = db.paperEntries.filter { it.lineName == line }
            if (lineEntries.isNotEmpty()) {
                val active = computeActiveHouseMap(lineEntries)
                out[line] = AppConstants.PAPER_CATEGORIES.map { cat ->
                    active.count { cat in it.papers }
                }
            } else {
                out[line] = db.lineTotals[line] ?: List(6) { 0 }
            }
        }
        return out
    }

    fun customerInfoOf(db: AppDatabase, buildingId: String, houseNumber: String): Pair<String, String> {
        val c = db.customers.firstOrNull { it.buildingId == buildingId && it.houseNumber == houseNumber }
        val e = db.paperEntries.firstOrNull {
            it.buildingId == buildingId && it.houseNumber == houseNumber && (it.custName.isNotEmpty() || it.custMobile.isNotEmpty())
        }
        val name = (c?.name?.takeIf { it.isNotBlank() } ?: e?.custName).orEmpty()
        val mobile = (c?.mobile?.takeIf { it.isNotBlank() } ?: e?.custMobile).orEmpty()
        return name to mobile
    }

    /**
     * Auto service charge for a single rate in the current month: max(0, monthlyMax - fullMonthCost)
     */
    fun computeAutoServiceCharge(rate: PaperRate, year: Int? = null, month1Based: Int? = null): Double {
        if (rate.monthlyMax <= 0.0) return 0.0
        val cal = Calendar.getInstance()
        val y = year ?: cal.get(Calendar.YEAR)
        val m = month1Based ?: (cal.get(Calendar.MONTH) + 1)
        val nd = daysInMonth(y, m)
        var full = 0.0
        for (d in 1..nd) {
            full += rate.rateFor(dayNameForDate(y, m, d))
        }
        return max(0.0, rate.monthlyMax - full)
    }

    /**
     * Exact v29 monthly bill generator:
     * Day-by-day status replay; totalBill = activeDayPaperCost + autoServiceCharge
     */
    fun generateMonthlyBillsForMonth(db: AppDatabase, monthIso: String): Pair<List<MonthlyBill>, Int> {
        val year = monthIso.substring(0, 4).toIntOrNull() ?: return db.monthlyBills to 0
        val month = monthIso.substring(5, 7).toIntOrNull() ?: return db.monthlyBills to 0
        val nd = daysInMonth(year, month)
        val lastDayIso = "%04d-%02d-%02d".format(year, month, nd)

        val sorted = db.paperEntries.mapIndexed { idx, e -> idx to e }
            .filter { it.second.entryDate.isNotEmpty() && it.second.entryDate <= lastDayIso }
            .sortedWith { a, b ->
                val dc = a.second.entryDate.compareTo(b.second.entryDate)
                if (dc != 0) dc else b.first.compareTo(a.first)
            }
            .map { it.second }

        if (sorted.isEmpty()) return db.monthlyBills to 0

        data class Group(val buildingId: String, val buildingName: String, val houseNumber: String, val events: MutableList<PaperEntry>)
        val groups = LinkedHashMap<String, Group>()
        for (e in sorted) {
            val k = "${e.buildingId}__${e.houseNumber}"
            groups.getOrPut(k) { Group(e.buildingId, e.buildingName, e.houseNumber, mutableListOf()) }.events.add(e)
        }

        val ratesByCat = db.paperRates.associateBy { it.category }
        val keptOld = db.monthlyBills.filter { it.billingMonth != monthIso }.toMutableList()
        var createdCount = 0

        for (g in groups.values) {
            val state = mutableMapOf<String, Int>()
            val active = mutableSetOf<String>()
            val fullMonthCost = AppConstants.PAPER_CATEGORIES.associateWith { 0.0 }.toMutableMap()
            val deliveredCost = AppConstants.PAPER_CATEGORIES.associateWith { 0.0 }.toMutableMap()
            var p = 0

            for (d in 1..nd) {
                val ds = "%04d-%02d-%02d".format(year, month, d)
                while (p < g.events.size && g.events[p].entryDate <= ds) {
                    val e = g.events[p++]
                    if (e.isStopped) {
                        e.stopPapers.forEach { state[it] = 0 }
                    } else {
                        AppConstants.PAPER_CATEGORIES.forEach { cat ->
                            val cnt = e.countOf(cat)
                            if (cnt > 0) state[cat] = cnt
                        }
                    }
                }
                val dn = dayNameForDate(year, month, d)
                AppConstants.PAPER_CATEGORIES.forEach { cat ->
                    val r = ratesByCat[cat]?.rateFor(dn) ?: 0.0
                    fullMonthCost[cat] = (fullMonthCost[cat] ?: 0.0) + r
                    val qty = state[cat] ?: 0
                    if (qty > 0) {
                        active.add(cat)
                        deliveredCost[cat] = (deliveredCost[cat] ?: 0.0) + (qty * r)
                    }
                }
            }

            if (active.isEmpty()) continue
            var customerTotal = 0.0
            var serviceChargeTotal = 0.0
            val amounts = mutableMapOf<String, Double>()

            AppConstants.PAPER_CATEGORIES.forEach { cat ->
                if (cat !in active) {
                    amounts[cat] = 0.0
                } else {
                    val ro = ratesByCat[cat]
                    val kul = ro?.monthlyMax ?: 0.0
                    val cost = deliveredCost[cat] ?: 0.0
                    amounts[cat] = cost
                    customerTotal += cost
                    val full = fullMonthCost[cat] ?: 0.0
                    serviceChargeTotal += if (kul > 0.0) max(0.0, kul - full) else (ro?.serviceCharge ?: 0.0)
                }
            }

            keptOld.add(
                MonthlyBill(
                    billId = AppConstants.generateId(),
                    billingMonth = monthIso,
                    buildingId = g.buildingId,
                    buildingName = g.buildingName,
                    houseNumber = g.houseNumber,
                    amounts = amounts,
                    serviceCharge = serviceChargeTotal,
                    customerTotal = customerTotal,
                    totalBill = customerTotal + serviceChargeTotal
                )
            )
            createdCount++
        }

        return keptOld to createdCount
    }

    fun computePaymentRows(db: AppDatabase, buildingId: String, wingFilter: String): List<PaymentRow> {
        if (buildingId.isBlank()) return emptyList()
        val isBuilding = (db.buildings.firstOrNull { it.buildingId == buildingId }?.type ?: "building") == "building"
        val preserveIds = if (isBuilding) emptySet() else setOf(buildingId)
        val entries = db.paperEntries.filter { it.buildingId == buildingId }
        val activeMap = computeActiveHouseMap(entries, preserveOrderBuildingIds = preserveIds).associateBy { it.houseNumber }
        val entryOrder = entries.asReversed().map { it.houseNumber }
        val rawHouses = (entryOrder + db.monthlyBills.filter { it.buildingId == buildingId }.map { it.houseNumber })
            .distinct()
            .filter { wingFilter.isBlank() || wingOfHouse(it) == wingFilter.uppercase() }
        val houses = if (isBuilding) rawHouses.sortedWith(::compareHouseNumbers) else rawHouses

        return houses.mapNotNull { h ->
            val bills = db.monthlyBills
                .filter { it.buildingId == buildingId && it.houseNumber == h }
                .sortedBy { it.billingMonth }
            var paid = db.customerPayments
                .filter { it.buildingId == buildingId && it.houseNumber == h }
                .sumOf { it.totalAmount }
            val monthPending = mutableListOf<Pair<String, Double>>()
            for (b in bills) {
                val use = min(paid, b.totalBill)
                paid -= use
                val left = b.totalBill - use
                if (left > 0.0) monthPending.add(b.billingMonth to left)
            }
            val totalPending = monthPending.sumOf { it.second }
            val activePapers = activeMap[h]?.papers.orEmpty()
            if (totalPending <= 0.0 && activePapers.isEmpty()) return@mapNotNull null

            val (cName, cMob) = customerInfoOf(db, buildingId, h)
            PaymentRow(
                houseNumber = h,
                customerName = cName,
                customerMobile = cMob,
                activePapers = activePapers,
                monthPending = monthPending,
                totalPending = totalPending
            )
        }
    }

    fun computeHouseLedger(db: AppDatabase, buildingId: String, houseNumber: String): List<LedgerMonthRow> {
        val bills = db.monthlyBills.filter { it.buildingId == buildingId && it.houseNumber == houseNumber }
        val pays = db.customerPayments.filter { it.buildingId == buildingId && it.houseNumber == houseNumber }
        val months = (bills.map { it.billingMonth } + pays.map { it.paymentDate.take(7) })
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()

        var running = 0.0
        return months.map { m ->
            val bill = bills.firstOrNull { it.billingMonth == m }
            val paid = pays.filter { it.paymentDate.take(7) == m }.sumOf { it.totalAmount }
            val billAmt = bill?.totalBill ?: 0.0
            val prev = running
            running = prev + billAmt - paid
            val status = when {
                running <= 0.0 -> "ભરાઈ ગયું"
                paid > 0.0 -> "અડધું"
                else -> "બાકી"
            }
            LedgerMonthRow(
                month = m,
                bill = bill,
                previousBalance = prev,
                paperCost = bill?.customerTotal ?: 0.0,
                serviceCharge = bill?.serviceCharge ?: 0.0,
                totalBill = billAmt,
                paid = paid,
                currentBalance = running,
                statusLabel = status
            )
        }
    }

    fun formatEntryWhatsAppText(e: PaperEntry, buildingType: String = "building"): String {
        val isSociety = buildingType == "society"
        val placeLabel = when (buildingType) {
            "society" -> "સોસાયટી"
            "shop" -> "દુકાન"
            else -> "બિલ્ડિંગ"
        }
        val papers = e.activeOrStoppedPapers().joinToString(", ")
        val grp = wingOfHouse(e.houseNumber)
        val displayHouse = if (isSociety && grp.isNotEmpty()) {
            "${formatGroupLabel(grp, true)} - ${stripGroupPrefix(e.houseNumber, grp)}"
        } else e.houseNumber
        val dateLabel = if (e.isStopped) "બંધ કરવાની તારીખ" else "શરૂ કરવાની તારીખ"
        return buildString {
            appendLine("$placeLabel: ${e.buildingName}")
            if (buildingType != "shop" && displayHouse.isNotBlank()) {
                appendLine("મકાન નં.: $displayHouse")
            }
            if (papers.isNotBlank()) {
                appendLine("પેપર: $papers")
            }
            append("$dateLabel: ${e.entryDate}")
        }
    }

    fun formatBatchWhatsAppText(
        buildingName: String,
        buildingType: String,
        houses: List<String>,
        papers: List<String>,
        isStop: Boolean,
        entryDate: String,
        resumeDate: String?
    ): String {
        val isSociety = buildingType == "society"
        val placeLabel = when (buildingType) {
            "society" -> "સોસાયટી"
            "shop" -> "દુકાન"
            else -> "બિલ્ડિંગ"
        }
        val formattedHouses = houses.joinToString(", ") { h ->
            val grp = wingOfHouse(h)
            if (isSociety && grp.isNotEmpty()) {
                "${formatGroupLabel(grp, true)} - ${stripGroupPrefix(h, grp)}"
            } else h
        }
        val paperStr = papers.joinToString(", ")
        return buildString {
            appendLine("$placeLabel: $buildingName")
            if (buildingType != "shop" && formattedHouses.isNotBlank()) {
                appendLine("મકાન નં.: $formattedHouses")
            }
            appendLine("પેપર: $paperStr")
            if (isStop) {
                if (entryDate.isNotBlank()) {
                    append("બંધ કરવાની તારીખ: $entryDate")
                    if (!resumeDate.isNullOrBlank()) {
                        append("\nશરૂ કરવાની તારીખ: $resumeDate")
                    }
                } else if (!resumeDate.isNullOrBlank()) {
                    append("શરૂ કરવાની તારીખ: $resumeDate")
                }
            } else {
                append("શરૂ કરવાની તારીખ: $entryDate")
            }
        }
    }

    /**
     * Opens WhatsApp directly with the message pre-filled (NO manual clipboard copy required!).
     * Strictly requires a Nakul-locked single group — refuses to open WhatsApp if no group is locked.
     * Arms the one-shot auto-select helper so ONLY that exact locked group is selected inside WhatsApp.
     */
    fun openWhatsAppDirectText(
        context: Context,
        text: String,
        lockedGroupLink: String = "",
        lockedGroupLabel: String = ""
    ): Boolean {
        val localTarget = WhatsAppTargetStore.load(context)
        val effectiveGroupLink = when {
            WhatsAppTargetStore.isValidGroupLink(lockedGroupLink) -> lockedGroupLink.trim()
            WhatsAppTargetStore.isValidGroupLink(localTarget.groupLink) -> localTarget.groupLink.trim()
            else -> ""
        }
        val effectiveGroupLabel = when {
            lockedGroupLabel.isNotBlank() -> lockedGroupLabel.trim()
            localTarget.label.isNotBlank() -> localTarget.label.trim()
            else -> ""
        }
        if (effectiveGroupLink.isEmpty() || effectiveGroupLabel.isEmpty()) {
            Toast.makeText(
                context,
                "પહેલા નકુલ દ્વારા WhatsApp ગ્રુપ અને તેનું સાચું નામ લોક કરવું જરૂરી છે",
                Toast.LENGTH_LONG
            ).show()
            return false
        }
        if (com.example.whatsapp.WhatsAppAutoSelectState.isServiceEnabled(context)) {
            com.example.whatsapp.WhatsAppAutoSelectState.arm(effectiveGroupLabel)
        } else {
            com.example.whatsapp.WhatsAppAutoSelectState.disarm()
        }
        val packages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in packages) {
            try {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    setPackage(pkg)
                    putExtra(Intent.EXTRA_TEXT, text)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                return true
            } catch (_: ActivityNotFoundException) {
                // Try next WhatsApp package
            }
        }
        com.example.whatsapp.WhatsAppAutoSelectState.disarm()
        Toast.makeText(context, "WhatsApp આ ફોનમાં મળ્યું નથી", Toast.LENGTH_LONG).show()
        return false
    }

    /**
     * Opens the single locked WhatsApp group invite link directly.
     */
    fun openLockedWhatsAppGroup(
        context: Context,
        lockedGroupLink: String = "",
        lockedGroupLabel: String = ""
    ) {
        val localTarget = WhatsAppTargetStore.load(context)
        val effectiveGroupLink = when {
            WhatsAppTargetStore.isValidGroupLink(lockedGroupLink) -> lockedGroupLink.trim()
            WhatsAppTargetStore.isValidGroupLink(localTarget.groupLink) -> localTarget.groupLink.trim()
            else -> ""
        }
        val effectiveGroupLabel = when {
            lockedGroupLabel.isNotBlank() -> lockedGroupLabel.trim()
            localTarget.label.isNotBlank() -> localTarget.label.trim()
            else -> "WhatsApp ગ્રુપ"
        }
        if (effectiveGroupLink.isEmpty()) {
            Toast.makeText(
                context,
                "પહેલા નકુલ દ્વારા Settings → WhatsApp માં ગ્રુપ લિંક લોક કરવું જરૂરી છે",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val uri = Uri.parse(effectiveGroupLink)
        val packages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in packages) {
            try {
                val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                    setPackage(pkg)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
                // Try next WhatsApp package
            }
        }
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            Toast.makeText(context, "'$effectiveGroupLabel' ગ્રુપ ખુલી શક્યું નથી", Toast.LENGTH_LONG).show()
        }
    }

    fun openWhatsAppWithText(
        context: Context,
        text: String,
        lockedGroupLink: String = "",
        lockedGroupLabel: String = ""
    ) {
        openWhatsAppDirectText(context, text, lockedGroupLink, lockedGroupLabel)
    }

    fun formatRupees(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            "₹${amount.roundToInt()}"
        } else {
            "₹${"%.1f".format(Locale.US, amount)}"
        }
    }

    fun formatNumberCompact(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            amount.roundToInt().toString()
        } else {
            "%.1f".format(Locale.US, amount)
        }
    }
}
