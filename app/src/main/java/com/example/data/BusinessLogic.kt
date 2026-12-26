package com.example.data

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
    private val wingHouseRegex = Regex("^([A-Z]+)[-\\s]*(\\d+)")
    private val wingPrefixRegex = Regex("^([A-Z]+)-")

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

    /**
     * Exact v13 wing+floor descending house comparator:
     * A-1102, A-802, A-701, A-501, then B-1001, ...
     */
    fun compareHouseNumbers(a: String, b: String): Int {
        fun parse(s: String): Pair<String, Int> {
            val upper = s.trim().uppercase(Locale.US)
            val m = wingHouseRegex.find(upper)
            return if (m != null) {
                Pair(m.groupValues[1], m.groupValues[2].toIntOrNull() ?: -1)
            } else {
                Pair(upper, -1)
            }
        }
        val (wa, na) = parse(a)
        val (wb, nb) = parse(b)
        if (wa != wb) return wa.compareTo(wb)
        return if (na != nb) nb.compareTo(na) else a.compareTo(b)
    }

    fun wingOfHouse(houseNumber: String): String {
        val m = wingPrefixRegex.find(houseNumber.trim().uppercase(Locale.US))
        return m?.groupValues?.get(1) ?: ""
    }

    fun computeActiveHouseMap(entries: List<PaperEntry>, asOfDate: String = todayIso()): List<ActiveHousePapers> {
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

        return map.values.mapNotNull { acc ->
            val active = AppConstants.PAPER_CATEGORIES.filter { acc.state[it] == true }
            if (active.isEmpty()) null
            else ActiveHousePapers(
                buildingId = acc.last.buildingId,
                buildingName = acc.last.buildingName,
                houseNumber = acc.last.houseNumber,
                lastEntry = acc.last,
                papers = active
            )
        }.sortedWith { a, b -> compareHouseNumbers(a.houseNumber, b.houseNumber) }
    }

    fun computeHouseStates(entries: List<PaperEntry>, asOfDate: String = todayIso()): List<HousePaperState> {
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

        return stateMap.entries.map { (house, st) ->
            HousePaperState(
                houseNumber = house,
                active = AppConstants.PAPER_CATEGORIES.filter { st[it] == true },
                stopped = AppConstants.PAPER_CATEGORIES.filter { st[it] == false }
            )
        }.sortedWith { a, b -> compareHouseNumbers(a.houseNumber, b.houseNumber) }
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
        val entries = db.paperEntries.filter { it.buildingId == buildingId }
        val activeMap = computeActiveHouseMap(entries).associateBy { it.houseNumber }
        val houses = (entries.map { it.houseNumber } + db.monthlyBills.filter { it.buildingId == buildingId }.map { it.houseNumber })
            .distinct()
            .filter { wingFilter.isBlank() || wingOfHouse(it) == wingFilter.uppercase() }
            .sortedWith(::compareHouseNumbers)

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

    fun formatEntryWhatsAppText(e: PaperEntry): String {
        val papers = e.activeOrStoppedPapers().joinToString(", ")
        return "📰 ${e.lineName} · ${e.workerName}\n${e.buildingName} ${e.houseNumber} · $papers ${e.status} · ${e.entryDate}"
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
