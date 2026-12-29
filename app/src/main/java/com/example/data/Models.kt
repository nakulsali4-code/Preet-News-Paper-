package com.example.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

object AppConstants {
    const val APP_VERSION = "v32"
    const val SYNC_URL =
        "https://script.google.com/macros/s/AKfycbx55gGNIvr4xBPpk4d2QvEqymGoESKTerSZIr_8P3DB18T9ENo703E8tThMQZcD8B3F/exec"

    const val LINE_SOCIETY = "SOCIETY LINE"
    const val LINE_SILVER = "SILVER LINE"
    const val LINE_GOLDEN = "GOLDEN LINE"

    val LINES = listOf(LINE_SOCIETY, LINE_SILVER, LINE_GOLDEN)
    val PAPER_CATEGORIES = listOf("GJ", "DB", "S", "TIMES", "ET", "MITR")
    val DAY_NAMES = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    val DAY_LABELS_SHORT = listOf("સોમ", "મંગળ", "બુધ", "ગુરુ", "શુક્ર", "શનિ", "રવિ")
    val WEEK_DAYS_ORDERED = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    val MONTH_LABELS = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")

    val LINE_SHORT_GU = mapOf(
        LINE_SOCIETY to "સોસાયટી",
        LINE_SILVER to "સિલ્વર",
        LINE_GOLDEN to "ગોલ્ડન"
    )

    val LINE_FULL_GU = mapOf(
        LINE_SOCIETY to "સોસાયટી લાઇન",
        LINE_SILVER to "સિલ્વર લાઇન",
        LINE_GOLDEN to "ગોલ્ડન લાઇન"
    )

    val STAFF_NAMES_GU = mapOf(
        "STAFF01" to "સંદીપ",
        "STAFF02" to "પંકજ",
        "STAFF03" to "નકુલ",
        "ALL" to "બધા"
    )

    val STAFF_ACCOUNTS = listOf(
        UserAccount("STAFF01", "SANDIP (માલિક)", "owner", LINE_GOLDEN),
        UserAccount("STAFF02", "PANKAJ", "worker", LINE_SILVER),
        UserAccount("STAFF03", "NAKUL", "worker", LINE_SOCIETY)
    )

    fun generateId(): String = UUID.randomUUID().toString().replace("-", "").take(8)
}

data class UserAccount(
    val id: String,
    val name: String,
    val role: String,
    val line: String?
) {
    val isOwner: Boolean get() = role == "owner"
}

data class Worker(
    val staffId: String,
    val workerName: String,
    val role: String = "Worker",
    val lineName: String,
    val mobile: String = "",
    val email: String = "",
    val extra: Map<String, Any?> = emptyMap()
)

data class Society(
    val societyId: String,
    val societyName: String,
    val area: String = "",
    val totalBuildings: Int = 0,
    val lineName: String = "",
    val wings: List<String> = emptyList()
)

data class Building(
    val buildingId: String,
    val societyName: String = "",
    val buildingName: String,
    val lineName: String,
    val type: String = "building", // "building", "shop", "society"
    val totalFloors: Int = 1,
    val wings: List<String> = emptyList(),
    val remark: String = ""
)

data class Customer(
    val customerId: String,
    val buildingId: String,
    val buildingName: String,
    val houseNumber: String,
    val name: String = "",
    val mobile: String = "",
    val startDate: String = "",
    val stopDate: String = "",
    val status: String = "Active",
    val remark: String = ""
)

data class PaperStatusRecord(
    val statusId: String,
    val buildingId: String,
    val buildingName: String,
    val houseNumber: String,
    val paperCategory: String,
    val action: String,
    val stopDate: String = "",
    val resumeDate: String = "",
    val reason: String = ""
)

data class PaperEntry(
    val entryId: String,
    val entryDate: String,
    val staffId: String = "",
    val workerName: String = "",
    val lineName: String = "",
    val buildingId: String = "",
    val buildingName: String = "",
    val houseNumber: String = "",
    val counts: Map<String, Int> = emptyMap(),
    val totalPapers: Int = 0,
    val status: String = "ચાલુ", // "ચાલુ" or "બંધ"
    val stopPapers: List<String> = emptyList(),
    val papersList: List<String> = emptyList(),
    val custName: String = "",
    val custMobile: String = "",
    val remark: String = "",
    val createdAt: String = "",
    val remDone: Boolean = false,
    val remBy: String = "",
    val remSnooze: String = "",
    val seen: Boolean = false
) {
    val isStopped: Boolean get() = status == "બંધ"

    fun countOf(category: String): Int = counts[category] ?: 0

    fun activeOrStoppedPapers(): List<String> {
        return if (isStopped) {
            stopPapers
        } else {
            if (papersList.isNotEmpty()) papersList
            else AppConstants.PAPER_CATEGORIES.filter { countOf(it) > 0 }
        }
    }
}

data class PaperRate(
    val category: String,
    val rates: Map<String, Double> = emptyMap(),
    val monthlyMax: Double = 0.0,
    val serviceCharge: Double = 0.0
) {
    fun rateFor(dayName: String): Double = rates[dayName] ?: 0.0
}

data class MonthlyBill(
    val billId: String,
    val billingMonth: String,
    val buildingId: String,
    val buildingName: String,
    val houseNumber: String,
    val amounts: Map<String, Double> = emptyMap(),
    val serviceCharge: Double = 0.0,
    val customerTotal: Double = 0.0,
    val totalBill: Double = 0.0
) {
    fun amountOf(category: String): Double = amounts[category] ?: 0.0
}

data class CustomerPayment(
    val paymentId: String,
    val paymentDate: String,
    val paymentTime: String = "",
    val buildingId: String,
    val buildingName: String,
    val houseNumber: String,
    val lineName: String = "",
    val totalAmount: Double = 0.0,
    val paymentMode: String = "રોકડા",
    val receivedBy: String = "",
    val remark: String = ""
)

data class PaymentAllocation(
    val allocationId: String,
    val paymentId: String,
    val billingMonth: String,
    val paperCategory: String = "ALL",
    val amount: Double = 0.0
)

data class PersonalAccount(
    val transactionId: String,
    val date: String,
    val type: String,
    val category: String,
    val description: String = "",
    val amount: Double = 0.0
)

data class ReminderItem(
    val id: String,
    val date: String,
    val time: String = "09:00",
    val text: String,
    val forStaff: String = "STAFF01",
    val doneMap: Map<String, Boolean> = emptyMap(),
    val snoozeMap: Map<String, String> = emptyMap()
)

data class AppDatabase(
    val workers: List<Worker> = defaultWorkers(),
    val societies: List<Society> = emptyList(),
    val buildings: List<Building> = defaultBuildings(),
    val customers: List<Customer> = emptyList(),
    val paperStatus: List<PaperStatusRecord> = emptyList(),
    val paperEntries: List<PaperEntry> = emptyList(),
    val paperRates: List<PaperRate> = defaultRates(),
    val monthlyBills: List<MonthlyBill> = emptyList(),
    val customerPayments: List<CustomerPayment> = emptyList(),
    val paymentAllocations: List<PaymentAllocation> = emptyList(),
    val personalAccounts: List<PersonalAccount> = emptyList(),
    val reminders: List<ReminderItem> = emptyList(),
    val ownerNotes: String = "",
    val nakulFullAccess: Boolean = false,
    val lockedWhatsAppGroupLink: String = "",
    val lockedWhatsAppGroupLabel: String = "",
    val customPlaceOrder: List<String> = emptyList(),
    val customHouseOrder: Map<String, List<String>> = emptyMap(),
    val lineTotals: Map<String, List<Int>> = emptyMap(),
    val rawExtra: Map<String, Any?> = emptyMap()
) {
    companion object {
        fun defaultWorkers() = listOf(
            Worker("STAFF01", "SANDIP", "Owner + Admin", AppConstants.LINE_GOLDEN),
            Worker("STAFF02", "PANKAJ", "Worker", AppConstants.LINE_SILVER),
            Worker("STAFF03", "NAKUL", "Worker + Admin", AppConstants.LINE_SOCIETY)
        )

        fun defaultBuildings() = listOf(
            Building(
                buildingId = "88d53f44",
                buildingName = "Heney Height",
                lineName = AppConstants.LINE_SOCIETY,
                totalFloors = 10,
                remark = "Default"
            )
        )

        fun defaultRates() = listOf(
            PaperRate("GJ", mapOf("Monday" to 5.0, "Tuesday" to 5.0, "Wednesday" to 6.0, "Thursday" to 5.0, "Friday" to 5.0, "Saturday" to 5.0, "Sunday" to 6.0), 190.0, 0.0),
            PaperRate("DB", AppConstants.WEEK_DAYS_ORDERED.associateWith { 5.0 }, 180.0, 0.0),
            PaperRate("S", AppConstants.WEEK_DAYS_ORDERED.associateWith { 5.0 }, 180.0, 0.0),
            PaperRate("TIMES", AppConstants.WEEK_DAYS_ORDERED.associateWith { 5.0 }, 180.0, 0.0),
            PaperRate("ET", mapOf("Monday" to 5.0, "Tuesday" to 5.0, "Wednesday" to 5.0, "Thursday" to 5.0, "Friday" to 5.0, "Saturday" to 5.0, "Sunday" to 10.0), 200.0, 0.0),
            PaperRate("MITR", AppConstants.WEEK_DAYS_ORDERED.associateWith { 5.0 }, 180.0, 0.0)
        )
    }
}

object DbJsonCodec {
    private fun JSONObject.str(key: String, default: String = ""): String {
        if (!has(key) || isNull(key)) return default
        return opt(key)?.toString() ?: default
    }

    private fun JSONObject.dbl(key: String, default: Double = 0.0): Double {
        if (!has(key) || isNull(key)) return default
        return when (val v = opt(key)) {
            is Number -> v.toDouble()
            is String -> v.toDoubleOrNull() ?: default
            else -> default
        }
    }

    private fun JSONObject.intVal(key: String, default: Int = 0): Int {
        if (!has(key) || isNull(key)) return default
        return when (val v = opt(key)) {
            is Number -> v.toInt()
            is String -> v.toDoubleOrNull()?.toInt() ?: default
            else -> default
        }
    }

    private fun JSONObject.strList(key: String): List<String> {
        val arr = optJSONArray(key) ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optString(i).trim()
                if (item.isNotEmpty()) add(item)
            }
        }
    }

    private fun List<String>.toJsonArray(): JSONArray {
        val arr = JSONArray()
        forEach { arr.put(it) }
        return arr
    }

    fun fromJson(obj: JSONObject): AppDatabase {
        val workers = obj.optJSONArray("workers")?.let { arr ->
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        Worker(
                            staffId = o.str("staffId"),
                            workerName = o.str("workerName"),
                            role = o.str("role", "Worker"),
                            lineName = o.str("lineName"),
                            mobile = o.str("mobile"),
                            email = o.str("email")
                        )
                    )
                }
            }
        }.orEmpty().ifEmpty { AppDatabase.defaultWorkers() }

        val societies = obj.optJSONArray("societies")?.let { arr ->
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        Society(
                            societyId = o.str("societyId", AppConstants.generateId()),
                            societyName = o.str("societyName"),
                            area = o.str("area"),
                            totalBuildings = o.intVal("totalBuildings", 0),
                            lineName = o.str("lineName"),
                            wings = o.strList("wings")
                        )
                    )
                }
            }
        }.orEmpty()

        val buildings = obj.optJSONArray("buildings")?.let { arr ->
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        Building(
                            buildingId = o.str("buildingId", AppConstants.generateId()),
                            societyName = o.str("societyName"),
                            buildingName = o.str("buildingName"),
                            lineName = o.str("lineName"),
                            type = o.str("type", "building").ifBlank { "building" },
                            totalFloors = o.intVal("totalFloors", 1),
                            wings = o.strList("wings"),
                            remark = o.str("remark")
                        )
                    )
                }
            }
        }.orEmpty()

        val customers = obj.optJSONArray("customers")?.let { arr ->
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        Customer(
                            customerId = o.str("customerId", AppConstants.generateId()),
                            buildingId = o.str("buildingId"),
                            buildingName = o.str("buildingName"),
                            houseNumber = o.str("houseNumber"),
                            name = o.str("name"),
                            mobile = o.str("mobile"),
                            startDate = o.str("startDate"),
                            stopDate = o.str("stopDate"),
                            status = o.str("status", "Active"),
                            remark = o.str("remark")
                        )
                    )
                }
            }
        }.orEmpty()

        val paperStatus = obj.optJSONArray("paperStatus")?.let { arr ->
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        PaperStatusRecord(
                            statusId = o.str("statusId", AppConstants.generateId()),
                            buildingId = o.str("buildingId"),
                            buildingName = o.str("buildingName"),
                            houseNumber = o.str("houseNumber"),
                            paperCategory = o.str("paperCategory"),
                            action = o.str("action"),
                            stopDate = o.str("stopDate"),
                            resumeDate = o.str("resumeDate"),
                            reason = o.str("reason")
                        )
                    )
                }
            }
        }.orEmpty()

        val paperEntries = obj.optJSONArray("paperEntries")?.let { arr ->
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val counts = AppConstants.PAPER_CATEGORIES.associateWith { cat -> o.intVal(cat, 0) }
                    add(
                        PaperEntry(
                            entryId = o.str("entryId", AppConstants.generateId()),
                            entryDate = o.str("entryDate"),
                            staffId = o.str("staffId"),
                            workerName = o.str("workerName"),
                            lineName = o.str("lineName"),
                            buildingId = o.str("buildingId"),
                            buildingName = o.str("buildingName"),
                            houseNumber = o.str("houseNumber"),
                            counts = counts,
                            totalPapers = o.intVal("totalPapers", counts.values.sum()),
                            status = o.str("status", "ચાલુ").ifBlank { "ચાલુ" },
                            stopPapers = o.strList("stopPapers"),
                            papersList = o.strList("papersList"),
                            custName = o.str("custName"),
                            custMobile = o.str("custMobile"),
                            remark = o.str("remark"),
                            createdAt = o.str("createdAt"),
                            remDone = o.optBoolean("remDone", false),
                            remBy = o.str("remBy"),
                            remSnooze = o.str("remSnooze"),
                            seen = o.optBoolean("seen", false)
                        )
                    )
                }
            }
        }.orEmpty()

        val paperRates = obj.optJSONArray("paperRates")?.let { arr ->
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val dayRates = AppConstants.WEEK_DAYS_ORDERED.associateWith { d -> o.dbl(d, 0.0) }
                    add(
                        PaperRate(
                            category = o.str("category"),
                            rates = dayRates,
                            monthlyMax = o.dbl("monthlyMax", 0.0),
                            serviceCharge = o.dbl("serviceCharge", 0.0)
                        )
                    )
                }
            }
        }.orEmpty().ifEmpty { AppDatabase.defaultRates() }

        val monthlyBills = obj.optJSONArray("monthlyBills")?.let { arr ->
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val amounts = mapOf(
                        "GJ" to o.dbl("GJAmount"),
                        "DB" to o.dbl("DBAmount"),
                        "S" to o.dbl("SAmount"),
                        "TIMES" to o.dbl("TIMESAmount"),
                        "ET" to o.dbl("ETAmount"),
                        "MITR" to o.dbl("MITRAmount")
                    )
                    add(
                        MonthlyBill(
                            billId = o.str("billId", AppConstants.generateId()),
                            billingMonth = o.str("billingMonth"),
                            buildingId = o.str("buildingId"),
                            buildingName = o.str("buildingName"),
                            houseNumber = o.str("houseNumber"),
                            amounts = amounts,
                            serviceCharge = o.dbl("serviceCharge"),
                            customerTotal = o.dbl("customerTotal"),
                            totalBill = o.dbl("totalBill")
                        )
                    )
                }
            }
        }.orEmpty()

        val customerPayments = obj.optJSONArray("customerPayments")?.let { arr ->
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        CustomerPayment(
                            paymentId = o.str("paymentId", AppConstants.generateId()),
                            paymentDate = o.str("paymentDate"),
                            paymentTime = o.str("paymentTime"),
                            buildingId = o.str("buildingId"),
                            buildingName = o.str("buildingName"),
                            houseNumber = o.str("houseNumber"),
                            lineName = o.str("lineName"),
                            totalAmount = o.dbl("totalAmount"),
                            paymentMode = o.str("paymentMode", "રોકડા"),
                            receivedBy = o.str("receivedBy"),
                            remark = o.str("remark")
                        )
                    )
                }
            }
        }.orEmpty()

        val paymentAllocations = obj.optJSONArray("paymentAllocations")?.let { arr ->
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        PaymentAllocation(
                            allocationId = o.str("allocationId", AppConstants.generateId()),
                            paymentId = o.str("paymentId"),
                            billingMonth = o.str("billingMonth"),
                            paperCategory = o.str("paperCategory", "ALL"),
                            amount = o.dbl("amount")
                        )
                    )
                }
            }
        }.orEmpty()

        val personalAccounts = obj.optJSONArray("personalAccounts")?.let { arr ->
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        PersonalAccount(
                            transactionId = o.str("transactionId", AppConstants.generateId()),
                            date = o.str("date"),
                            type = o.str("type", "Expense"),
                            category = o.str("category"),
                            description = o.str("description"),
                            amount = o.dbl("amount")
                        )
                    )
                }
            }
        }.orEmpty()

        val reminders = mutableListOf<ReminderItem>()
        obj.optJSONArray("reminders")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val doneMap = mutableMapOf<String, Boolean>()
                o.optJSONObject("doneMap")?.let { dm ->
                    dm.keys().forEach { k -> doneMap[k] = dm.optBoolean(k, false) }
                }
                val snoozeMap = mutableMapOf<String, String>()
                o.optJSONObject("snoozeMap")?.let { sm ->
                    sm.keys().forEach { k -> snoozeMap[k] = sm.optString(k, "") }
                }
                reminders.add(
                    ReminderItem(
                        id = o.str("id", AppConstants.generateId()),
                        date = o.str("date"),
                        time = o.str("time", "09:00").ifBlank { "09:00" },
                        text = o.str("text"),
                        forStaff = o.str("forStaff", "STAFF01").ifBlank { "STAFF01" },
                        doneMap = doneMap,
                        snoozeMap = snoozeMap
                    )
                )
            }
        }
        // Migrate legacy ownerReminders if present
        obj.optJSONArray("ownerReminders")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.str("id", AppConstants.generateId())
                if (reminders.none { it.id == id }) {
                    val done = o.optBoolean("done", false)
                    reminders.add(
                        ReminderItem(
                            id = id,
                            date = o.str("date"),
                            time = "09:00",
                            text = o.str("text"),
                            forStaff = "STAFF01",
                            doneMap = if (done) mapOf("STAFF01" to true) else emptyMap()
                        )
                    )
                }
            }
        }

        val lineTotals = mutableMapOf<String, List<Int>>()
        obj.optJSONObject("lineTotals")?.let { lt ->
            lt.keys().forEach { line ->
                val arr = lt.optJSONArray(line)
                if (arr != null) {
                    lineTotals[line] = (0 until 6).map { idx -> arr.optInt(idx, 0) }
                }
            }
        }

        val customPlaceOrder = obj.strList("customPlaceOrder")
        val customHouseOrder = mutableMapOf<String, List<String>>()
        obj.optJSONObject("customHouseOrder")?.let { ch ->
            ch.keys().forEach { bid ->
                val list = ch.strList(bid)
                if (list.isNotEmpty()) customHouseOrder[bid] = list
            }
        }

        val knownKeys = setOf(
            "workers", "societies", "buildings", "customers", "paperStatus",
            "paperEntries", "paperRates", "monthlyBills", "customerPayments",
            "paymentAllocations", "personalAccounts", "reminders", "ownerReminders",
            "ownerNotes", "nakulFullAccess", "lockedWhatsAppGroupLink", "lockedWhatsAppGroupLabel",
            "customPlaceOrder", "customHouseOrder",
            "lineTotals", "activeStaffId"
        )
        val extra = mutableMapOf<String, Any?>()
        obj.keys().forEach { k ->
            if (k !in knownKeys) {
                extra[k] = obj.opt(k)
            }
        }

        return AppDatabase(
            workers = workers,
            societies = societies,
            buildings = buildings,
            customers = customers,
            paperStatus = paperStatus,
            paperEntries = paperEntries,
            paperRates = paperRates,
            monthlyBills = monthlyBills,
            customerPayments = customerPayments,
            paymentAllocations = paymentAllocations,
            personalAccounts = personalAccounts,
            reminders = reminders,
            ownerNotes = obj.str("ownerNotes"),
            nakulFullAccess = obj.optBoolean("nakulFullAccess", false),
            lockedWhatsAppGroupLink = obj.str("lockedWhatsAppGroupLink"),
            lockedWhatsAppGroupLabel = obj.str("lockedWhatsAppGroupLabel"),
            customPlaceOrder = customPlaceOrder,
            customHouseOrder = customHouseOrder,
            lineTotals = lineTotals,
            rawExtra = extra
        )
    }

    fun toJson(db: AppDatabase): JSONObject {
        val root = JSONObject()
        db.rawExtra.forEach { (k, v) -> root.put(k, v) }

        root.put("workers", JSONArray().apply {
            db.workers.forEach { w ->
                put(JSONObject().apply {
                    put("staffId", w.staffId)
                    put("workerName", w.workerName)
                    put("role", w.role)
                    put("lineName", w.lineName)
                    if (w.mobile.isNotEmpty()) put("mobile", w.mobile)
                    if (w.email.isNotEmpty()) put("email", w.email)
                })
            }
        })

        root.put("societies", JSONArray().apply {
            db.societies.forEach { s ->
                put(JSONObject().apply {
                    put("societyId", s.societyId)
                    put("societyName", s.societyName)
                    put("area", s.area)
                    put("totalBuildings", s.totalBuildings)
                    if (s.lineName.isNotEmpty()) put("lineName", s.lineName)
                    if (s.wings.isNotEmpty()) put("wings", s.wings.toJsonArray())
                })
            }
        })

        root.put("buildings", JSONArray().apply {
            db.buildings.forEach { b ->
                put(JSONObject().apply {
                    put("buildingId", b.buildingId)
                    put("societyName", b.societyName)
                    put("buildingName", b.buildingName)
                    put("lineName", b.lineName)
                    put("type", b.type)
                    put("totalFloors", b.totalFloors)
                    put("wings", b.wings.toJsonArray())
                    put("remark", b.remark)
                })
            }
        })

        root.put("customers", JSONArray().apply {
            db.customers.forEach { c ->
                put(JSONObject().apply {
                    put("customerId", c.customerId)
                    put("buildingId", c.buildingId)
                    put("buildingName", c.buildingName)
                    put("houseNumber", c.houseNumber)
                    put("name", c.name)
                    put("mobile", c.mobile)
                    put("startDate", c.startDate)
                    put("stopDate", c.stopDate)
                    put("status", c.status)
                    put("remark", c.remark)
                })
            }
        })

        root.put("paperStatus", JSONArray().apply {
            db.paperStatus.forEach { s ->
                put(JSONObject().apply {
                    put("statusId", s.statusId)
                    put("buildingId", s.buildingId)
                    put("buildingName", s.buildingName)
                    put("houseNumber", s.houseNumber)
                    put("paperCategory", s.paperCategory)
                    put("action", s.action)
                    put("stopDate", s.stopDate)
                    put("resumeDate", s.resumeDate)
                    put("reason", s.reason)
                })
            }
        })

        root.put("paperEntries", JSONArray().apply {
            db.paperEntries.forEach { e ->
                put(JSONObject().apply {
                    put("entryId", e.entryId)
                    put("entryDate", e.entryDate)
                    put("staffId", e.staffId)
                    put("workerName", e.workerName)
                    put("lineName", e.lineName)
                    put("buildingId", e.buildingId)
                    put("buildingName", e.buildingName)
                    put("houseNumber", e.houseNumber)
                    AppConstants.PAPER_CATEGORIES.forEach { cat ->
                        put(cat, e.countOf(cat))
                    }
                    put("totalPapers", e.totalPapers)
                    put("status", e.status)
                    put("stopPapers", e.stopPapers.toJsonArray())
                    put("papersList", e.papersList.toJsonArray())
                    if (e.custName.isNotEmpty()) put("custName", e.custName)
                    if (e.custMobile.isNotEmpty()) put("custMobile", e.custMobile)
                    put("remark", e.remark)
                    if (e.createdAt.isNotEmpty()) put("createdAt", e.createdAt)
                    if (e.remDone) put("remDone", true)
                    if (e.remBy.isNotEmpty()) put("remBy", e.remBy)
                    if (e.remSnooze.isNotEmpty()) put("remSnooze", e.remSnooze)
                    if (e.seen) put("seen", true)
                })
            }
        })

        root.put("paperRates", JSONArray().apply {
            db.paperRates.forEach { r ->
                put(JSONObject().apply {
                    put("category", r.category)
                    AppConstants.WEEK_DAYS_ORDERED.forEach { d ->
                        put(d, r.rateFor(d))
                    }
                    put("monthlyMax", r.monthlyMax)
                    put("serviceCharge", r.serviceCharge)
                })
            }
        })

        root.put("monthlyBills", JSONArray().apply {
            db.monthlyBills.forEach { b ->
                put(JSONObject().apply {
                    put("billId", b.billId)
                    put("billingMonth", b.billingMonth)
                    put("buildingId", b.buildingId)
                    put("buildingName", b.buildingName)
                    put("houseNumber", b.houseNumber)
                    put("GJAmount", b.amountOf("GJ"))
                    put("DBAmount", b.amountOf("DB"))
                    put("SAmount", b.amountOf("S"))
                    put("TIMESAmount", b.amountOf("TIMES"))
                    put("ETAmount", b.amountOf("ET"))
                    put("MITRAmount", b.amountOf("MITR"))
                    put("serviceCharge", b.serviceCharge)
                    put("customerTotal", b.customerTotal)
                    put("totalBill", b.totalBill)
                })
            }
        })

        root.put("customerPayments", JSONArray().apply {
            db.customerPayments.forEach { p ->
                put(JSONObject().apply {
                    put("paymentId", p.paymentId)
                    put("paymentDate", p.paymentDate)
                    if (p.paymentTime.isNotEmpty()) put("paymentTime", p.paymentTime)
                    put("buildingId", p.buildingId)
                    put("buildingName", p.buildingName)
                    put("houseNumber", p.houseNumber)
                    if (p.lineName.isNotEmpty()) put("lineName", p.lineName)
                    put("totalAmount", p.totalAmount)
                    put("paymentMode", p.paymentMode)
                    if (p.receivedBy.isNotEmpty()) put("receivedBy", p.receivedBy)
                    put("remark", p.remark)
                })
            }
        })

        root.put("paymentAllocations", JSONArray().apply {
            db.paymentAllocations.forEach { a ->
                put(JSONObject().apply {
                    put("allocationId", a.allocationId)
                    put("paymentId", a.paymentId)
                    put("billingMonth", a.billingMonth)
                    put("paperCategory", a.paperCategory)
                    put("amount", a.amount)
                })
            }
        })

        root.put("personalAccounts", JSONArray().apply {
            db.personalAccounts.forEach { a ->
                put(JSONObject().apply {
                    put("transactionId", a.transactionId)
                    put("date", a.date)
                    put("type", a.type)
                    put("category", a.category)
                    put("description", a.description)
                    put("amount", a.amount)
                })
            }
        })

        root.put("reminders", JSONArray().apply {
            db.reminders.forEach { r ->
                put(JSONObject().apply {
                    put("id", r.id)
                    put("date", r.date)
                    put("time", r.time)
                    put("text", r.text)
                    put("forStaff", r.forStaff)
                    put("doneMap", JSONObject().apply { r.doneMap.forEach { (k, v) -> put(k, v) } })
                    put("snoozeMap", JSONObject().apply { r.snoozeMap.forEach { (k, v) -> put(k, v) } })
                })
            }
        })

        root.put("ownerReminders", JSONArray())
        root.put("ownerNotes", db.ownerNotes)
        root.put("nakulFullAccess", db.nakulFullAccess)
        if (db.lockedWhatsAppGroupLink.isNotBlank()) {
            root.put("lockedWhatsAppGroupLink", db.lockedWhatsAppGroupLink)
            root.put("lockedWhatsAppGroupLabel", db.lockedWhatsAppGroupLabel)
        }
        if (db.customPlaceOrder.isNotEmpty()) {
            root.put("customPlaceOrder", db.customPlaceOrder.toJsonArray())
        }
        if (db.customHouseOrder.isNotEmpty()) {
            root.put("customHouseOrder", JSONObject().apply {
                db.customHouseOrder.forEach { (bid, houses) ->
                    put(bid, houses.toJsonArray())
                }
            })
        }
        return root
    }
}
