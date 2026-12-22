package com.kbill.app.data

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

class KBillRepository(private val dbHelper: KBillDbHelper) {

    private fun nowIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
        return sdf.format(Date())
    }

    private fun todayDate(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    private fun addDays(dateStr: String, days: Int): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val d = sdf.parse(dateStr) ?: Date()
            val cal = Calendar.getInstance().apply {
                time = d
                add(Calendar.DAY_OF_MONTH, days)
            }
            sdf.format(cal.time)
        } catch (_: Exception) {
            dateStr
        }
    }

    private fun addOneMonth(dateStr: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val d = sdf.parse(dateStr) ?: Date()
            val cal = Calendar.getInstance().apply {
                time = d
                add(Calendar.MONTH, 1)
            }
            sdf.format(cal.time)
        } catch (_: Exception) {
            dateStr
        }
    }

    private fun yesterdayOrTomorrowDate(daysOffset: Int): String = addDays(todayDate(), daysOffset)

    // region Dashboard
    fun getDashboardMetrics(): DashboardMetrics {
        val db = dbHelper.readableDatabase
        val today = todayDate()
        val monthPrefix = today.take(7)
        val renewalCutoff = addDays(today, 7)

        var totalPendingDues = 0.0
        var activeCustomers = 0
        var inactiveCustomers = 0
        var totalCustomers = 0
        var renewalsCount = 0
        var todayFollowUps = 0

        data class AreaAgg(var count: Int = 0, var active: Int = 0, var dues: Double = 0.0, var col: Double = 0.0)
        val areaMap = linkedMapOf<String, AreaAgg>()

        db.rawQuery(
            """
            SELECT active_yn, COALESCE(balance_amount, 0), COALESCE(due_date, ''),
                   COALESCE(follow_up_date, ''), COALESCE(locality, '')
            FROM customer
            WHERE COALESCE(is_deleted, 0) = 0
            """.trimIndent(),
            null
        ).use { c ->
            while (c.moveToNext()) {
                totalCustomers++
                val active = c.getInt(0) == 1
                val bal = c.getDouble(1)
                val dueDate = c.getString(2) ?: ""
                val followUp = c.getString(3) ?: ""
                val area = (c.getString(4) ?: "").ifBlank { "Unassigned" }
                val agg = areaMap.getOrPut(area) { AreaAgg() }
                agg.count++
                if (active) {
                    activeCustomers++
                    agg.active++
                    if (dueDate.isNotBlank() && dueDate <= renewalCutoff) {
                        renewalsCount++
                    }
                } else {
                    inactiveCustomers++
                }
                if (bal > 0.0) {
                    totalPendingDues += bal
                    agg.dues += bal
                }
                if (followUp.take(10) == today) {
                    todayFollowUps++
                }
            }
        }

        var todayCollection = 0.0
        db.rawQuery(
            "SELECT COALESCE(SUM(paid_amount), 0) FROM payment WHERE substr(COALESCE(record_timestamp, create_timestamp, ''), 1, 10) = ?",
            arrayOf(today)
        ).use { c ->
            if (c.moveToFirst()) todayCollection = c.getDouble(0)
        }

        var monthlyCollection = 0.0
        db.rawQuery(
            "SELECT COALESCE(SUM(paid_amount), 0) FROM payment WHERE substr(COALESCE(record_timestamp, create_timestamp, ''), 1, 7) = ?",
            arrayOf(monthPrefix)
        ).use { c ->
            if (c.moveToFirst()) monthlyCollection = c.getDouble(0)
        }

        db.rawQuery(
            """
            SELECT COALESCE(c.locality, ''), COALESCE(SUM(p.paid_amount), 0)
            FROM payment p
            JOIN customer c ON c._id = p.customer_id
            WHERE COALESCE(c.is_deleted, 0) = 0
              AND substr(COALESCE(p.record_timestamp, p.create_timestamp, ''), 1, 7) = ?
            GROUP BY COALESCE(c.locality, '')
            """.trimIndent(),
            arrayOf(monthPrefix)
        ).use { c ->
            while (c.moveToNext()) {
                val area = (c.getString(0) ?: "").ifBlank { "Unassigned" }
                val agg = areaMap.getOrPut(area) { AreaAgg() }
                agg.col += c.getDouble(1)
            }
        }

        val areaBreakdown = areaMap.entries
            .map { (area, agg) ->
                AreaBreakdown(
                    area = area,
                    customerCount = agg.count,
                    activeCount = agg.active,
                    pendingDues = BillingCalculator.round2(agg.dues),
                    monthlyCollection = BillingCalculator.round2(agg.col)
                )
            }
            .sortedByDescending { it.pendingDues }

        val pendingCustomers = getCustomers(
            query = "",
            filter = CustomerFilter.DUE,
            areaFilter = null
        ).sortedByDescending { it.balanceAmount }

        return DashboardMetrics(
            totalPendingDues = BillingCalculator.round2(totalPendingDues),
            todayCollection = BillingCalculator.round2(todayCollection),
            monthlyCollection = BillingCalculator.round2(monthlyCollection),
            activeCustomers = activeCustomers,
            inactiveCustomers = inactiveCustomers,
            totalCustomers = totalCustomers,
            upcomingOrExpiredRenewals = renewalsCount,
            todayFollowUpsCount = todayFollowUps,
            areaBreakdown = areaBreakdown,
            pendingDueCustomers = pendingCustomers
        )
    }
    // endregion

    // region Plans
    fun getPlans(
        query: String = "",
        filter: PlanFilterState = PlanFilterState()
    ): List<Plan> {
        val db = dbHelper.readableDatabase
        val list = mutableListOf<Plan>()
        val sql = """
            SELECT p._id, p.product_name, COALESCE(p.product_desc, ''), COALESCE(p.gst, 0), p.active_yn,
                   COALESCE((SELECT pr.rate_amount FROM product_rate pr WHERE pr.product_id = p._id ORDER BY pr._id DESC LIMIT 1), 0) AS rate,
                   COALESCE((SELECT COUNT(*) FROM subscription s WHERE s.product_id = p._id AND COALESCE(s.active_yn, 1) = 1), 0) AS sub_count,
                   COALESCE(p.hd_sd, 'SD'),
                   COALESCE(p.pay_fta, 'Pay'),
                   COALESCE(p.is_bouquet, 1),
                   COALESCE(p.is_holiday, 0),
                   COALESCE(p.broadcaster, ''),
                   COALESCE(p.genre, ''),
                   COALESCE(p.product_code, '')
            FROM product p
            ORDER BY p.active_yn DESC, p.product_name COLLATE NOCASE ASC
        """.trimIndent()
        val q = query.trim().lowercase(Locale.US)
        db.rawQuery(sql, null).use { c ->
            while (c.moveToNext()) {
                val chType = (c.getString(7) ?: "SD").ifBlank { "SD" }
                val payType = (c.getString(8) ?: "Pay").ifBlank { "Pay" }
                val isPkg = c.getInt(9) == 1
                val plan = Plan(
                    id = c.getLong(0),
                    name = c.getString(1) ?: "",
                    description = c.getString(2) ?: "",
                    gstPercent = c.getDouble(3),
                    active = c.getInt(4) == 1,
                    rate = c.getDouble(5),
                    subscriberCount = c.getInt(6),
                    channelType = chType,
                    paymentType = payType,
                    isPackage = isPkg,
                    isHoliday = c.getInt(10) == 1,
                    broadcaster = c.getString(11) ?: "",
                    genre = c.getString(12) ?: "",
                    productCode = c.getString(13) ?: ""
                )
                if (filter.channelType != null && !plan.channelType.equals(filter.channelType, ignoreCase = true)) {
                    continue
                }
                if (filter.paymentType != null && !plan.paymentType.equals(filter.paymentType, ignoreCase = true)) {
                    continue
                }
                if (filter.isPackage != null && plan.isPackage != filter.isPackage) {
                    continue
                }
                if (q.isEmpty() ||
                    plan.name.lowercase(Locale.US).contains(q) ||
                    plan.description.lowercase(Locale.US).contains(q) ||
                    plan.broadcaster.lowercase(Locale.US).contains(q) ||
                    plan.genre.lowercase(Locale.US).contains(q)
                ) {
                    list.add(plan)
                }
            }
        }
        return list
    }

    fun upsertPlan(
        id: Long? = null,
        name: String,
        rate: Double,
        gstPercent: Double,
        description: String,
        active: Boolean = true,
        channelType: String = "SD",
        paymentType: String = "Pay",
        isPackage: Boolean = true,
        isHoliday: Boolean = false,
        broadcaster: String = "",
        genre: String = "",
        productCode: String = ""
    ): Long {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Plan name is required" }
        require(rate >= 0.0) { "Rate cannot be negative" }

        val db = dbHelper.writableDatabase
        val ts = nowIso()
        db.beginTransaction()
        try {
            db.rawQuery(
                "SELECT _id FROM product WHERE LOWER(product_name) = LOWER(?) AND _id != ?",
                arrayOf(cleanName, (id ?: -1L).toString())
            ).use { c ->
                if (c.moveToFirst()) {
                    throw IllegalArgumentException("Plan '$cleanName' already exists")
                }
            }
            val planId: Long
            if (id == null || id <= 0L) {
                val cv = ContentValues().apply {
                    put("record_uuid", UUID.randomUUID().toString())
                    put("dirty_yn", 1)
                    put("product_name", cleanName)
                    put("product_desc", description.trim())
                    put("gst", gstPercent)
                    put("active_yn", if (active) 1 else 0)
                    put("hd_sd", channelType.ifBlank { "SD" })
                    put("pay_fta", paymentType.ifBlank { "Pay" })
                    put("is_bouquet", if (isPackage) 1 else 0)
                    put("is_holiday", if (isHoliday) 1 else 0)
                    put("broadcaster", broadcaster.trim())
                    put("genre", genre.trim())
                    put("product_code", productCode.trim())
                    put("create_timestamp", ts)
                    put("upd_timestamp", ts)
                }
                planId = db.insertOrThrow("product", null, cv)
                val rcv = ContentValues().apply {
                    put("record_uuid", UUID.randomUUID().toString())
                    put("dirty_yn", 1)
                    put("product_id", planId)
                    put("frequency_id", 1)
                    put("product_bill_type_id", 1)
                    put("rate_amount", rate)
                    put("start_date", todayDate())
                    put("create_timestamp", ts)
                    put("upd_timestamp", ts)
                }
                db.insertOrThrow("product_rate", null, rcv)
            } else {
                planId = id
                val cv = ContentValues().apply {
                    put("dirty_yn", 1)
                    put("product_name", cleanName)
                    put("product_desc", description.trim())
                    put("gst", gstPercent)
                    put("active_yn", if (active) 1 else 0)
                    put("hd_sd", channelType.ifBlank { "SD" })
                    put("pay_fta", paymentType.ifBlank { "Pay" })
                    put("is_bouquet", if (isPackage) 1 else 0)
                    put("is_holiday", if (isHoliday) 1 else 0)
                    put("broadcaster", broadcaster.trim())
                    put("genre", genre.trim())
                    put("product_code", productCode.trim())
                    put("upd_timestamp", ts)
                }
                db.update("product", cv, "_id = ?", arrayOf(planId.toString()))

                var rateId: Long? = null
                db.rawQuery(
                    "SELECT _id FROM product_rate WHERE product_id = ? ORDER BY _id DESC LIMIT 1",
                    arrayOf(planId.toString())
                ).use { c ->
                    if (c.moveToFirst()) rateId = c.getLong(0)
                }
                if (rateId != null) {
                    val rcv = ContentValues().apply {
                        put("rate_amount", rate)
                        put("dirty_yn", 1)
                        put("upd_timestamp", ts)
                    }
                    db.update("product_rate", rcv, "_id = ?", arrayOf(rateId.toString()))
                } else {
                    val rcv = ContentValues().apply {
                        put("record_uuid", UUID.randomUUID().toString())
                        put("dirty_yn", 1)
                        put("product_id", planId)
                        put("frequency_id", 1)
                        put("product_bill_type_id", 1)
                        put("rate_amount", rate)
                        put("start_date", todayDate())
                        put("create_timestamp", ts)
                        put("upd_timestamp", ts)
                    }
                    db.insertOrThrow("product_rate", null, rcv)
                }
            }
            db.setTransactionSuccessful()
            return planId
        } finally {
            db.endTransaction()
        }
    }

    fun deletePlan(planId: Long) {
        deletePlans(listOf(planId))
    }

    fun deletePlans(planIds: List<Long>) {
        if (planIds.isEmpty()) return
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            for (planId in planIds) {
                db.delete("subscription", "product_id = ?", arrayOf(planId.toString()))
                db.delete("product_rate", "product_id = ?", arrayOf(planId.toString()))
                db.delete("product", "_id = ?", arrayOf(planId.toString()))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun togglePlanHoliday(planId: Long, isHoliday: Boolean) {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("is_holiday", if (isHoliday) 1 else 0)
            put("dirty_yn", 1)
            put("upd_timestamp", nowIso())
        }
        db.update("product", cv, "_id = ?", arrayOf(planId.toString()))
    }
    // endregion

    // region Customers
    fun getCustomers(
        query: String = "",
        filter: CustomerFilter = CustomerFilter.ALL,
        areaFilter: String? = null
    ): List<Customer> {
        val filterState = CustomerFilterState(
            paymentType = when (filter) {
                CustomerFilter.DUE -> PaymentTypeFilter.UNPAID
                CustomerFilter.PAID -> PaymentTypeFilter.PAID
                else -> PaymentTypeFilter.ALL
            },
            customerStatus = when (filter) {
                CustomerFilter.ACTIVE -> CustomerStatusFilter.ACTIVE
                CustomerFilter.INACTIVE -> CustomerStatusFilter.INACTIVE
                else -> CustomerStatusFilter.ALL
            },
            selectedAreas = if (!areaFilter.isNullOrBlank()) setOf(areaFilter) else emptySet()
        )
        return getCustomersFiltered(query = query, filterState = filterState, sort = CustomerSort.NAME_ASC)
    }

    fun getCustomersFiltered(
        query: String = "",
        filterState: CustomerFilterState = CustomerFilterState(),
        sort: CustomerSort = CustomerSort.NAME_ASC,
        includeDeleted: Boolean = false,
        onlyDeleted: Boolean = false
    ): List<Customer> {
        val db = dbHelper.readableDatabase
        val whereDeleted = when {
            onlyDeleted -> "WHERE COALESCE(c.is_deleted, 0) = 1"
            includeDeleted -> ""
            else -> "WHERE COALESCE(c.is_deleted, 0) = 0"
        }
        val sql = """
            SELECT c._id, c.full_name, COALESCE(c.bill_name, c.full_name), COALESCE(c.mobile1, ''),
                   COALESCE(c.locality, ''), COALESCE(c.billing_address, ''),
                   COALESCE(CAST(CAST(c.seq_no AS INTEGER) AS TEXT), ''),
                   COALESCE(c.balance_amount, 0), COALESCE(c.last_bill_date, ''),
                   COALESCE(c.last_bill_amount, 0), COALESCE(c.last_payment_timestamp, ''),
                   COALESCE(c.last_payment_amount, 0), COALESCE(c.last_payment_mode, ''),
                   c.active_yn, COALESCE(c.due_date, ''), COALESCE(c.customer_code, ''),
                   COALESCE(c.remark, ''),
                   COALESCE((SELECT GROUP_CONCAT(h.stb_no, ', ') FROM hardware_detail h WHERE h.c_id = c._id AND COALESCE(h.stb_no, '') != ''), ''),
                   COALESCE((SELECT GROUP_CONCAT(h.card_no, ', ') FROM hardware_detail h WHERE h.c_id = c._id AND COALESCE(h.card_no, '') != ''), ''),
                   COALESCE((SELECT COUNT(*) FROM subscription s WHERE s.customer_id = c._id AND COALESCE(s.active_yn, 1) = 1), 0),
                   COALESCE(c.external_id, ''),
                   COALESCE(c.mobile2, ''),
                   COALESCE(c.follow_up_date, ''),
                   COALESCE(c.follow_up_comments, ''),
                   COALESCE(c.security_deposit, 0),
                   COALESCE(c.gst_no, ''),
                   COALESCE(c.is_deleted, 0),
                   COALESCE(c.deleted_at, ''),
                   COALESCE(c.customer_delivery_charge_in_cur, 0),
                   COALESCE(c.status_date, '')
            FROM customer c
            $whereDeleted
            ORDER BY c.full_name COLLATE NOCASE ASC
        """.trimIndent()

        val today = todayDate()
        val tomorrow = addDays(today, 1)
        val currentMonth = today.take(7)
        val lastMonth = run {
            val cal = Calendar.getInstance()
            cal.add(Calendar.MONTH, -1)
            SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
        }

        val q = query.trim().lowercase(Locale.US)
        val list = mutableListOf<Customer>()
        db.rawQuery(sql, null).use { c ->
            while (c.moveToNext()) {
                val seqVal = c.getString(6) ?: ""
                val cust = Customer(
                    id = c.getLong(0),
                    fullName = c.getString(1) ?: "",
                    billName = c.getString(2) ?: "",
                    mobile = c.getString(3) ?: "",
                    area = c.getString(4) ?: "",
                    address = c.getString(5) ?: "",
                    seqNo = if (seqVal == "0") "" else seqVal,
                    balanceAmount = BillingCalculator.round2(c.getDouble(7)),
                    lastBillDate = c.getString(8) ?: "",
                    lastBillAmount = c.getDouble(9),
                    lastPaymentTimestamp = c.getString(10) ?: "",
                    lastPaymentAmount = c.getDouble(11),
                    lastPaymentMode = c.getString(12) ?: "",
                    active = c.getInt(13) == 1,
                    dueDate = c.getString(14) ?: "",
                    customerCode = c.getString(15) ?: "",
                    remark = c.getString(16) ?: "",
                    stbNumbers = c.getString(17) ?: "",
                    vcNumbers = c.getString(18) ?: "",
                    activePlanCount = c.getInt(19),
                    externalId = c.getString(20) ?: "",
                    mobile2 = c.getString(21) ?: "",
                    followUpDate = c.getString(22) ?: "",
                    followUpComments = c.getString(23) ?: "",
                    securityDeposit = c.getDouble(24),
                    gstNo = c.getString(25) ?: "",
                    isDeleted = c.getInt(26) == 1,
                    deletedAt = c.getString(27) ?: "",
                    extraCharge = c.getDouble(28),
                    statusDate = c.getString(29) ?: ""
                )

                // 1. Payment Type
                val matchPaymentType = when (filterState.paymentType) {
                    PaymentTypeFilter.ALL -> true
                    PaymentTypeFilter.PAID -> cust.balanceAmount == 0.0
                    PaymentTypeFilter.UNPAID -> cust.balanceAmount > 0.0
                    PaymentTypeFilter.ADVANCE -> cust.balanceAmount < 0.0
                }
                if (!matchPaymentType) continue

                // 2. Customer Status
                val matchStatus = when (filterState.customerStatus) {
                    CustomerStatusFilter.ALL -> true
                    CustomerStatusFilter.ACTIVE -> cust.active
                    CustomerStatusFilter.INACTIVE -> !cust.active
                }
                if (!matchStatus) continue

                // 3. Last Billed / Due Date
                val matchDueDate = when (filterState.dueDateFilter) {
                    DueDateFilter.ALL -> true
                    DueDateFilter.CURRENT_MONTH ->
                        cust.lastBillDate.startsWith(currentMonth) || cust.dueDate.startsWith(currentMonth)
                    DueDateFilter.LAST_MONTH ->
                        cust.lastBillDate.startsWith(lastMonth) || cust.dueDate.startsWith(lastMonth)
                    DueDateFilter.CUSTOM_RANGE -> {
                        val target = cust.dueDate.ifBlank { cust.lastBillDate }.take(10)
                        val startOk = filterState.customStartDate.isBlank() || (target.isNotBlank() && target >= filterState.customStartDate)
                        val endOk = filterState.customEndDate.isBlank() || (target.isNotBlank() && target <= filterState.customEndDate)
                        target.isNotBlank() && startOk && endOk
                    }
                }
                if (!matchDueDate) continue

                // 4. Area multi-select
                if (filterState.selectedAreas.isNotEmpty()) {
                    val matchedArea = filterState.selectedAreas.any { sel ->
                        if (sel.equals("Unassigned", ignoreCase = true)) {
                            cust.area.isBlank() || cust.area.equals("Unassigned", ignoreCase = true)
                        } else {
                            sel.equals(cust.area, ignoreCase = true)
                        }
                    }
                    if (!matchedArea) continue
                }

                // 5. Follow Up
                val fuDate = cust.followUpDate.take(10)
                val matchFollowUp = when (filterState.followUpFilter) {
                    FollowUpFilter.ALL -> true
                    FollowUpFilter.TODAY -> fuDate == today
                    FollowUpFilter.TOMORROW -> fuDate == tomorrow
                    FollowUpFilter.THIS_MONTH -> fuDate.startsWith(currentMonth)
                    FollowUpFilter.NOT_SET -> fuDate.isBlank()
                }
                if (!matchFollowUp) continue

                // 6. Payment Mode
                if (filterState.paymentMode != null) {
                    val modeCode = filterState.paymentMode.code.toString()
                    val modeLabel = filterState.paymentMode.label
                    val matchMode = cust.lastPaymentMode == modeCode ||
                        cust.lastPaymentMode.equals(modeLabel, ignoreCase = true)
                    if (!matchMode) continue
                }

                if (q.isNotEmpty()) {
                    val hit = cust.fullName.lowercase(Locale.US).contains(q) ||
                        cust.billName.lowercase(Locale.US).contains(q) ||
                        cust.mobile.lowercase(Locale.US).contains(q) ||
                        cust.mobile2.lowercase(Locale.US).contains(q) ||
                        cust.stbNumbers.lowercase(Locale.US).contains(q) ||
                        cust.vcNumbers.lowercase(Locale.US).contains(q) ||
                        cust.seqNo.lowercase(Locale.US).contains(q) ||
                        cust.customerCode.lowercase(Locale.US).contains(q) ||
                        cust.externalId.lowercase(Locale.US).contains(q) ||
                        cust.area.lowercase(Locale.US).contains(q)
                    if (!hit) continue
                }
                list.add(cust)
            }
        }

        return when (sort) {
            CustomerSort.NAME_ASC -> list.sortedBy { it.fullName.lowercase(Locale.US) }
            CustomerSort.BALANCE_DESC -> list.sortedByDescending { it.balanceAmount }
            CustomerSort.BILLING_NO -> list.sortedWith(
                compareBy<Customer> { it.seqNo.toIntOrNull() ?: Int.MAX_VALUE }
                    .thenBy { it.seqNo }
                    .thenBy { it.fullName.lowercase(Locale.US) }
            )
            CustomerSort.RECENTLY_BILLED -> list.sortedWith(
                compareByDescending<Customer> { it.lastBillDate }
                    .thenBy { it.fullName.lowercase(Locale.US) }
            )
        }
    }

    fun addCustomer(
        fullName: String,
        mobile: String,
        area: String,
        address: String,
        seqNo: String,
        stbNo: String,
        vcNo: String,
        openingBalance: Double,
        remark: String = ""
    ): Long {
        val cleanName = fullName.trim()
        require(cleanName.isNotEmpty()) { "Customer name is required" }

        val db = dbHelper.writableDatabase
        val ts = nowIso()
        val today = todayDate()
        db.beginTransaction()
        try {
            db.rawQuery(
                "SELECT _id FROM customer WHERE LOWER(full_name) = LOWER(?)",
                arrayOf(cleanName)
            ).use { c ->
                if (c.moveToFirst()) {
                    throw IllegalArgumentException("Customer '$cleanName' already exists")
                }
            }
            val seqDouble = seqNo.trim().toDoubleOrNull()
            val cv = ContentValues().apply {
                put("record_uuid", UUID.randomUUID().toString())
                put("dirty_yn", 1)
                put("full_name", cleanName)
                put("bill_name", cleanName)
                put("mobile1", mobile.trim())
                put("locality", area.trim())
                put("billing_address", address.trim())
                put("delivery_address", address.trim())
                if (seqDouble != null) put("seq_no", seqDouble)
                put("balance_amount", BillingCalculator.round2(openingBalance))
                put("active_yn", 1)
                put("due_date", addOneMonth(today))
                put("remark", remark.trim())
                put("create_timestamp", ts)
                put("upd_timestamp", ts)
            }
            val customerId = db.insertOrThrow("customer", null, cv)

            if (area.trim().isNotEmpty()) {
                ensureAreaExistsInternal(db, area.trim())
            }

            if (openingBalance != 0.0) {
                val balCv = ContentValues().apply {
                    put("record_uuid", UUID.randomUUID().toString())
                    put("dirty_yn", 1)
                    put("customer_id", customerId)
                    put("payment_amount", kotlin.math.abs(openingBalance))
                    put("type", if (openingBalance > 0) 1 else 2)
                    put("record_timestamp", ts)
                    put("create_timestamp", ts)
                    put("upd_timestamp", ts)
                    put("date", today)
                    put("comment", "Opening Balance")
                }
                db.insertOrThrow("shop_balance", null, balCv)
            }

            if (stbNo.trim().isNotEmpty() || vcNo.trim().isNotEmpty()) {
                val hwCv = ContentValues().apply {
                    put("record_uuid", UUID.randomUUID().toString())
                    put("dirty_yn", 1)
                    put("c_id", customerId)
                    put("stb_name", "Set-Top Box")
                    put("stb_no", stbNo.trim())
                    put("card_no", vcNo.trim())
                    put("active_yn", 1)
                    put("create_timestamp", ts)
                    put("upd_timestamp", ts)
                }
                db.insertOrThrow("hardware_detail", null, hwCv)
            }

            db.setTransactionSuccessful()
            return customerId
        } finally {
            db.endTransaction()
        }
    }

    fun updateCustomer(
        customerId: Long,
        fullName: String,
        mobile: String,
        area: String,
        address: String,
        seqNo: String,
        dueDate: String,
        remark: String,
        billName: String = fullName
    ) {
        val cleanName = fullName.trim()
        require(cleanName.isNotEmpty()) { "Customer name is required" }

        val db = dbHelper.writableDatabase
        val ts = nowIso()
        db.beginTransaction()
        try {
            db.rawQuery(
                "SELECT _id FROM customer WHERE LOWER(full_name) = LOWER(?) AND _id != ?",
                arrayOf(cleanName, customerId.toString())
            ).use { c ->
                if (c.moveToFirst()) {
                    throw IllegalArgumentException("Customer '$cleanName' already exists")
                }
            }
            val cv = ContentValues().apply {
                put("dirty_yn", 1)
                put("full_name", cleanName)
                put("bill_name", billName.trim().ifBlank { cleanName })
                put("mobile1", mobile.trim())
                put("locality", area.trim())
                put("billing_address", address.trim())
                put("delivery_address", address.trim())
                val seqVal = seqNo.trim().toDoubleOrNull()
                if (seqVal != null) put("seq_no", seqVal) else putNull("seq_no")
                put("due_date", dueDate.trim())
                put("remark", remark.trim())
                put("upd_timestamp", ts)
            }
            db.update("customer", cv, "_id = ?", arrayOf(customerId.toString()))
            if (area.trim().isNotEmpty()) {
                ensureAreaExistsInternal(db, area.trim())
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun updateCustomerFollowUp(customerId: Long, followUpDate: String, followUpComments: String) {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("follow_up_date", followUpDate.trim())
            put("follow_up_comments", followUpComments.trim())
            put("dirty_yn", 1)
            put("upd_timestamp", nowIso())
        }
        db.update("customer", cv, "_id = ?", arrayOf(customerId.toString()))
    }

    fun toggleCustomerActive(
        customerId: Long,
        active: Boolean,
        reason: String = "",
        effectiveDate: String = todayDate()
    ) {
        val db = dbHelper.writableDatabase
        val dateVal = effectiveDate.trim().ifBlank { todayDate() }
        val cleanReason = reason.trim()
        val cv = ContentValues().apply {
            put("active_yn", if (active) 1 else 0)
            put("status_date", dateVal)
            put("dirty_yn", 1)
            put("upd_timestamp", nowIso())
        }
        if (cleanReason.isNotEmpty()) {
            var existingRemark = ""
            db.rawQuery("SELECT COALESCE(remark, '') FROM customer WHERE _id = ?", arrayOf(customerId.toString())).use { c ->
                if (c.moveToFirst()) existingRemark = c.getString(0) ?: ""
            }
            val statusNote = "${if (active) "Activated" else "Deactivated"} ($dateVal): $cleanReason"
            cv.put("remark", if (existingRemark.isBlank()) statusNote else "$existingRemark\n$statusNote")
        }
        db.update("customer", cv, "_id = ?", arrayOf(customerId.toString()))
    }

    fun updateCustomerExtraCharge(customerId: Long, extraCharge: Double) {
        require(extraCharge >= 0.0) { "Extra charge cannot be negative" }
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("customer_delivery_charge_in_cur", BillingCalculator.round2(extraCharge))
            put("dirty_yn", 1)
            put("upd_timestamp", nowIso())
        }
        db.update("customer", cv, "_id = ?", arrayOf(customerId.toString()))
    }

    fun getCustomersForPlan(planId: Long): List<PlanSubscriberRow> {
        val db = dbHelper.readableDatabase
        val settings = getAppSettings()
        val list = mutableListOf<PlanSubscriberRow>()
        val sql = """
            SELECT c._id, c.full_name, COALESCE(c.locality, ''), COALESCE(c.mobile1, ''),
                   COALESCE(s.qty, 1), COALESCE(s.custom_rate, (
                       SELECT pr.rate_amount FROM product_rate pr WHERE pr.product_id = p._id ORDER BY pr._id DESC LIMIT 1
                   ), 0), COALESCE(p.gst, 0), COALESCE(c.balance_amount, 0),
                   COALESCE(s.active_yn, 1)
            FROM subscription s
            JOIN customer c ON c._id = s.customer_id
            JOIN product p ON p._id = s.product_id
            WHERE s.product_id = ? AND COALESCE(c.is_deleted, 0) = 0
            ORDER BY c.full_name COLLATE NOCASE ASC
        """.trimIndent()
        db.rawQuery(sql, arrayOf(planId.toString())).use { c ->
            while (c.moveToNext()) {
                val qty = c.getDouble(4)
                val unitRate = c.getDouble(5)
                val gst = c.getDouble(6)
                val monthly = BillingCalculator.lineTotal(unitRate, qty, gst, settings.autoGstOnBills)
                list.add(
                    PlanSubscriberRow(
                        customerId = c.getLong(0),
                        fullName = c.getString(1) ?: "",
                        area = c.getString(2) ?: "",
                        mobile = c.getString(3) ?: "",
                        qty = qty,
                        monthlyTotal = monthly,
                        balanceAmount = BillingCalculator.round2(c.getDouble(7)),
                        active = c.getInt(8) == 1
                    )
                )
            }
        }
        return list
    }

    fun bulkSubscribeArea(area: String, planId: Long, customRate: Double?, qty: Double): Pair<Int, Int> {
        val cleanArea = area.trim()
        require(cleanArea.isNotEmpty()) { "Select an area" }
        require(qty > 0.0) { "Quantity must be greater than zero" }
        val db = dbHelper.writableDatabase
        val ts = nowIso()
        val today = todayDate()
        var added = 0
        var skipped = 0
        db.beginTransaction()
        try {
            val custIds = mutableListOf<Long>()
            db.rawQuery(
                "SELECT _id FROM customer WHERE LOWER(TRIM(COALESCE(locality, ''))) = LOWER(?) AND COALESCE(active_yn, 1) = 1 AND COALESCE(is_deleted, 0) = 0",
                arrayOf(cleanArea)
            ).use { c ->
                while (c.moveToNext()) custIds.add(c.getLong(0))
            }
            for (cid in custIds) {
                var already = false
                db.rawQuery(
                    "SELECT 1 FROM subscription WHERE customer_id = ? AND product_id = ? AND COALESCE(active_yn, 1) = 1 LIMIT 1",
                    arrayOf(cid.toString(), planId.toString())
                ).use { c -> if (c.moveToFirst()) already = true }
                if (already) {
                    skipped++
                    continue
                }
                val cv = ContentValues().apply {
                    put("record_uuid", UUID.randomUUID().toString())
                    put("dirty_yn", 1)
                    put("customer_id", cid)
                    put("product_id", planId)
                    put("qty", qty)
                    if (customRate != null) put("custom_rate", customRate) else putNull("custom_rate")
                    put("start_date", today)
                    put("active_yn", 1)
                    put("create_timestamp", ts)
                    put("upd_timestamp", ts)
                }
                db.insertOrThrow("subscription", null, cv)
                added++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return added to skipped
    }

    fun getCollectionSummary(): CollectionSummaryData {
        val db = dbHelper.readableDatabase
        val today = todayDate()
        val month = today.take(7)
        var todayTotal = 0.0
        var monthTotal = 0.0
        var totalCollected = 0.0
        val byMode = linkedMapOf<PaymentMode, Double>()
        val byCollector = linkedMapOf<String, Double>()
        val recent = mutableListOf<CollectionPaymentRow>()

        val sql = """
            SELECT p._id, p.customer_id, COALESCE(c.full_name, 'Customer #' || p.customer_id),
                   COALESCE(c.locality, ''), COALESCE(p.paid_amount, 0), COALESCE(p.discount, 0),
                   COALESCE(p.payment_amount, 0), COALESCE(p.mode, 1),
                   COALESCE(p.record_timestamp, ''), COALESCE(p.source_name, 'Owner'),
                   COALESCE(p.comment, '')
            FROM payment p
            LEFT JOIN customer c ON c._id = p.customer_id
            ORDER BY p.record_timestamp DESC, p._id DESC
        """.trimIndent()
        db.rawQuery(sql, null).use { c ->
            while (c.moveToNext()) {
                val paid = c.getDouble(4)
                val disc = c.getDouble(5)
                val total = c.getDouble(6)
                val mode = PaymentMode.fromCode(c.getInt(7))
                val ts = c.getString(8) ?: ""
                val collector = (c.getString(9) ?: "").ifBlank { "Owner" }
                totalCollected += paid
                if (ts.startsWith(today)) todayTotal += paid
                if (ts.startsWith(month)) monthTotal += paid
                byMode[mode] = BillingCalculator.round2((byMode[mode] ?: 0.0) + paid)
                byCollector[collector] = BillingCalculator.round2((byCollector[collector] ?: 0.0) + paid)
                if (recent.size < 100) {
                    recent.add(
                        CollectionPaymentRow(
                            paymentId = c.getLong(0),
                            customerId = c.getLong(1),
                            customerName = c.getString(2) ?: "",
                            area = c.getString(3) ?: "",
                            paidAmount = paid,
                            discount = disc,
                            totalSettled = total,
                            mode = mode,
                            timestamp = ts,
                            collector = collector,
                            comment = c.getString(10) ?: ""
                        )
                    )
                }
            }
        }
        return CollectionSummaryData(
            todayTotal = BillingCalculator.round2(todayTotal),
            monthTotal = BillingCalculator.round2(monthTotal),
            totalCollected = BillingCalculator.round2(totalCollected),
            byMode = byMode,
            byCollector = byCollector,
            recentPayments = recent
        )
    }

    fun softDeleteCustomer(customerId: Long) {
        val db = dbHelper.writableDatabase
        val ts = nowIso()
        val cv = ContentValues().apply {
            put("is_deleted", 1)
            put("deleted_at", ts)
            put("dirty_yn", 1)
            put("upd_timestamp", ts)
        }
        db.update("customer", cv, "_id = ?", arrayOf(customerId.toString()))
    }

    fun getDeletedCustomers(): List<Customer> {
        return getCustomersFiltered(onlyDeleted = true)
    }

    fun restoreCustomer(customerId: Long) {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("is_deleted", 0)
            putNull("deleted_at")
            put("dirty_yn", 1)
            put("upd_timestamp", nowIso())
        }
        db.update("customer", cv, "_id = ?", arrayOf(customerId.toString()))
    }

    fun deleteCustomer(customerId: Long) {
        permanentlyDeleteCustomer(customerId)
    }

    fun permanentlyDeleteCustomer(customerId: Long) {
        val db = dbHelper.writableDatabase
        val idArg = arrayOf(customerId.toString())
        db.beginTransaction()
        try {
            db.delete("subscription", "customer_id = ?", idArg)
            db.delete("hardware_detail", "c_id = ?", idArg)
            db.delete("payment", "customer_id = ?", idArg)
            db.delete("payment_backup", "customer_id = ?", idArg)
            db.delete("shop_balance", "customer_id = ?", idArg)
            db.delete("complaint", "customer_id = ?", idArg)
            db.delete("customer", "_id = ?", idArg)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
    // endregion

    // region Customer Detail
    fun getCustomerDetail(customerId: Long): CustomerDetail? {
        val customer = getCustomers().firstOrNull { it.id == customerId } ?: return null
        val db = dbHelper.readableDatabase

        val subscriptions = mutableListOf<SubscriptionItem>()
        db.rawQuery(
            """
            SELECT s._id, s.customer_id, s.product_id, COALESCE(p.product_name, 'Plan'),
                   COALESCE((SELECT pr.rate_amount FROM product_rate pr WHERE pr.product_id = p._id ORDER BY pr._id DESC LIMIT 1), 0),
                   s.custom_rate, COALESCE(p.gst, 0), COALESCE(s.qty, 1),
                   COALESCE(s.start_date, ''), COALESCE(s.end_date, ''), COALESCE(s.active_yn, 1)
            FROM subscription s
            LEFT JOIN product p ON p._id = s.product_id
            WHERE s.customer_id = ?
            ORDER BY COALESCE(s.active_yn, 1) DESC, s._id DESC
            """.trimIndent(),
            arrayOf(customerId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val customRate = if (c.isNull(5)) null else c.getDouble(5)
                subscriptions.add(
                    SubscriptionItem(
                        id = c.getLong(0),
                        customerId = c.getLong(1),
                        productId = c.getLong(2),
                        planName = c.getString(3) ?: "Plan",
                        planRate = c.getDouble(4),
                        customRate = customRate,
                        gstPercent = c.getDouble(6),
                        qty = c.getDouble(7),
                        startDate = c.getString(8) ?: "",
                        endDate = c.getString(9) ?: "",
                        active = c.getInt(10) == 1
                    )
                )
            }
        }

        val hardware = mutableListOf<HardwareItem>()
        db.rawQuery(
            """
            SELECT _id, c_id, COALESCE(stb_name, ''), COALESCE(stb_no, ''),
                   COALESCE(card_no, ''), COALESCE(mac_address, ''),
                   COALESCE(membership_no, ''), COALESCE(active_yn, 1)
            FROM hardware_detail
            WHERE c_id = ?
            ORDER BY _id DESC
            """.trimIndent(),
            arrayOf(customerId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                hardware.add(
                    HardwareItem(
                        id = c.getLong(0),
                        customerId = c.getLong(1),
                        stbName = c.getString(2) ?: "",
                        stbNo = c.getString(3) ?: "",
                        cardNo = c.getString(4) ?: "",
                        macAddress = c.getString(5) ?: "",
                        membershipNo = c.getString(6) ?: "",
                        active = c.getInt(7) == 1
                    )
                )
            }
        }

        val payments = mutableListOf<PaymentItem>()
        db.rawQuery(
            """
            SELECT _id, customer_id, COALESCE(paid_amount, 0), COALESCE(discount, 0),
                   COALESCE(payment_amount, 0), COALESCE(mode, 1),
                   COALESCE(record_timestamp, create_timestamp, ''), COALESCE(comment, '')
            FROM payment
            WHERE customer_id = ?
            ORDER BY _id DESC
            """.trimIndent(),
            arrayOf(customerId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                payments.add(
                    PaymentItem(
                        id = c.getLong(0),
                        customerId = c.getLong(1),
                        paidAmount = c.getDouble(2),
                        discount = c.getDouble(3),
                        totalSettled = c.getDouble(4),
                        mode = PaymentMode.fromCode(c.getInt(5)),
                        timestamp = c.getString(6) ?: "",
                        comment = c.getString(7) ?: ""
                    )
                )
            }
        }

        val ledger = mutableListOf<LedgerEntry>()
        db.rawQuery(
            """
            SELECT _id, customer_id, COALESCE(payment_amount, 0), COALESCE(type, 1),
                   COALESCE(date, ''), COALESCE(record_timestamp, create_timestamp, ''),
                   COALESCE(comment, '')
            FROM shop_balance
            WHERE customer_id = ?
            ORDER BY _id DESC
            """.trimIndent(),
            arrayOf(customerId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                val type = c.getInt(3)
                val comment = c.getString(6) ?: ""
                ledger.add(
                    LedgerEntry(
                        id = c.getLong(0),
                        customerId = c.getLong(1),
                        amount = c.getDouble(2),
                        isDebitIncreaseDue = type == 1,
                        date = c.getString(4) ?: "",
                        timestamp = c.getString(5) ?: "",
                        title = if (type == 1) (comment.ifBlank { "Bill / Charge" }) else (comment.ifBlank { "Balance Deduction" }),
                        comment = comment,
                        isPayment = false
                    )
                )
            }
        }

        for (p in payments) {
            ledger.add(
                LedgerEntry(
                    id = p.id,
                    customerId = p.customerId,
                    amount = p.totalSettled,
                    isDebitIncreaseDue = false,
                    date = p.timestamp.take(10),
                    timestamp = p.timestamp,
                    title = "Payment (${p.mode.label})",
                    comment = p.comment,
                    isPayment = true,
                    paymentMode = p.mode,
                    discount = p.discount
                )
            )
        }

        val sortedLedger = ledger.sortedByDescending { it.timestamp }

        return CustomerDetail(
            customer = customer,
            subscriptions = subscriptions,
            hardware = hardware,
            ledger = sortedLedger,
            payments = payments
        )
    }

    fun addSubscription(
        customerId: Long,
        productId: Long,
        startDate: String,
        customRate: Double?,
        qty: Double = 1.0
    ): Long {
        require(customRate == null || customRate >= 0.0) { "Custom rate cannot be negative" }
        val db = dbHelper.writableDatabase
        val ts = nowIso()
        val cv = ContentValues().apply {
            put("record_uuid", UUID.randomUUID().toString())
            put("dirty_yn", 1)
            put("customer_id", customerId)
            put("product_id", productId)
            put("qty", if (qty > 0.0) qty else 1.0)
            if (customRate != null) put("custom_rate", customRate) else putNull("custom_rate")
            put("active_yn", 1)
            put("start_date", startDate.ifBlank { todayDate() })
            put("create_timestamp", ts)
            put("upd_timestamp", ts)
        }
        return db.insertOrThrow("subscription", null, cv)
    }

    fun toggleSubscriptionActive(subscriptionId: Long, active: Boolean) {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("active_yn", if (active) 1 else 0)
            if (!active) put("end_date", todayDate()) else putNull("end_date")
            put("dirty_yn", 1)
            put("upd_timestamp", nowIso())
        }
        db.update("subscription", cv, "_id = ?", arrayOf(subscriptionId.toString()))
    }

    fun removeSubscription(subscriptionId: Long) {
        dbHelper.writableDatabase.delete("subscription", "_id = ?", arrayOf(subscriptionId.toString()))
    }

    fun upsertHardware(
        id: Long? = null,
        customerId: Long,
        stbName: String,
        stbNo: String,
        cardNo: String,
        macAddress: String,
        active: Boolean = true
    ): Long {
        val db = dbHelper.writableDatabase
        val ts = nowIso()
        val cv = ContentValues().apply {
            put("dirty_yn", 1)
            put("c_id", customerId)
            put("stb_name", stbName.trim().ifBlank { "Set-Top Box" })
            put("stb_no", stbNo.trim())
            put("card_no", cardNo.trim())
            put("mac_address", macAddress.trim())
            put("active_yn", if (active) 1 else 0)
            put("upd_timestamp", ts)
        }
        return if (id == null || id <= 0L) {
            cv.put("record_uuid", UUID.randomUUID().toString())
            cv.put("create_timestamp", ts)
            db.insertOrThrow("hardware_detail", null, cv)
        } else {
            db.update("hardware_detail", cv, "_id = ?", arrayOf(id.toString()))
            id
        }
    }

    fun deleteHardware(hardwareId: Long) {
        dbHelper.writableDatabase.delete("hardware_detail", "_id = ?", arrayOf(hardwareId.toString()))
    }
    // endregion

    // region Billing & Payments
    fun generateBillForCustomer(customerId: Long): Double {
        val settings = getAppSettings()
        val detail = getCustomerDetail(customerId) ?: throw IllegalStateException("Customer not found")
        val activeSubs = detail.subscriptions.filter { it.active }
        val extraCharge = detail.customer.extraCharge
        if (activeSubs.isEmpty() && extraCharge <= 0.0) {
            throw IllegalStateException("No active plans or extra charges for ${detail.customer.fullName}")
        }
        val subsAmount = activeSubs.sumOf {
            BillingCalculator.lineTotal(it.effectiveUnitRate, it.qty, it.gstPercent, settings.autoGstOnBills)
        }
        val billAmount = BillingCalculator.round2(subsAmount + extraCharge)
        if (billAmount <= 0.0) {
            throw IllegalStateException("Calculated bill amount is zero")
        }

        val db = dbHelper.writableDatabase
        val ts = nowIso()
        val today = todayDate()
        db.beginTransaction()
        try {
            val planNames = buildList {
                if (activeSubs.isNotEmpty()) add(activeSubs.joinToString(", ") { it.planName })
                if (extraCharge > 0.0) add("Extra: ${BillingCalculator.round2(extraCharge)}")
            }.joinToString(" + ")
            val sbCv = ContentValues().apply {
                put("record_uuid", UUID.randomUUID().toString())
                put("dirty_yn", 1)
                put("customer_id", customerId)
                put("payment_amount", billAmount)
                put("type", 1)
                put("record_timestamp", ts)
                put("create_timestamp", ts)
                put("upd_timestamp", ts)
                put("date", today)
                put("comment", "Monthly Bill: $planNames")
            }
            db.insertOrThrow("shop_balance", null, sbCv)

            val newBal = BillingCalculator.round2(detail.customer.balanceAmount + billAmount)
            val custCv = ContentValues().apply {
                put("balance_amount", newBal)
                put("last_bill_date", today)
                put("last_bill_amount", billAmount)
                put("due_date", addOneMonth(today))
                put("unbilled_amount", 0.0)
                put("dirty_yn", 1)
                put("upd_timestamp", ts)
            }
            db.update("customer", custCv, "_id = ?", arrayOf(customerId.toString()))
            db.setTransactionSuccessful()
            return billAmount
        } finally {
            db.endTransaction()
        }
    }

    fun generateMonthlyBillsForAllActive(): Pair<Int, Double> {
        val customers = getCustomers(filter = CustomerFilter.ACTIVE)
        var count = 0
        var total = 0.0
        for (c in customers) {
            if (c.activePlanCount > 0 || c.extraCharge > 0.0) {
                try {
                    val amt = generateBillForCustomer(c.id)
                    count++
                    total += amt
                } catch (_: Exception) {
                }
            }
        }
        return count to BillingCalculator.round2(total)
    }

    fun addOnBill(customerId: Long, amount: Double, reason: String) {
        require(amount > 0.0) { "Amount must be greater than zero" }
        val db = dbHelper.writableDatabase
        val ts = nowIso()
        val today = todayDate()
        db.beginTransaction()
        try {
            val sbCv = ContentValues().apply {
                put("record_uuid", UUID.randomUUID().toString())
                put("dirty_yn", 1)
                put("customer_id", customerId)
                put("payment_amount", BillingCalculator.round2(amount))
                put("type", 1)
                put("record_timestamp", ts)
                put("create_timestamp", ts)
                put("upd_timestamp", ts)
                put("date", today)
                put("comment", reason.trim().ifBlank { "Add-On Charge" })
            }
            db.insertOrThrow("shop_balance", null, sbCv)

            db.execSQL(
                "UPDATE customer SET balance_amount = ROUND(COALESCE(balance_amount, 0) + ?, 2), last_bill_date = ?, last_bill_amount = ?, dirty_yn = 1, upd_timestamp = ? WHERE _id = ?",
                arrayOf(BillingCalculator.round2(amount), today, BillingCalculator.round2(amount), ts, customerId)
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun adjustBalance(customerId: Long, amount: Double, isAddDue: Boolean, note: String) {
        require(amount > 0.0) { "Adjustment amount must be greater than zero" }
        val db = dbHelper.writableDatabase
        val ts = nowIso()
        val today = todayDate()
        val rounded = BillingCalculator.round2(amount)
        db.beginTransaction()
        try {
            val sbCv = ContentValues().apply {
                put("record_uuid", UUID.randomUUID().toString())
                put("dirty_yn", 1)
                put("customer_id", customerId)
                put("payment_amount", rounded)
                put("type", if (isAddDue) 1 else 2)
                put("record_timestamp", ts)
                put("create_timestamp", ts)
                put("upd_timestamp", ts)
                put("date", today)
                put("comment", note.trim().ifBlank { if (isAddDue) "Manual Due Added" else "Manual Discount / Deduction" })
            }
            db.insertOrThrow("shop_balance", null, sbCv)

            val delta = if (isAddDue) rounded else -rounded
            db.execSQL(
                "UPDATE customer SET balance_amount = ROUND(COALESCE(balance_amount, 0) + ?, 2), dirty_yn = 1, upd_timestamp = ? WHERE _id = ?",
                arrayOf(delta, ts, customerId)
            )
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun recalculateBalance(customerId: Long): Double {
        val db = dbHelper.writableDatabase
        var charges = 0.0
        var deductions = 0.0
        var payments = 0.0

        db.rawQuery(
            "SELECT type, COALESCE(SUM(payment_amount), 0) FROM shop_balance WHERE customer_id = ? GROUP BY type",
            arrayOf(customerId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                if (c.getInt(0) == 1) charges += c.getDouble(1) else deductions += c.getDouble(1)
            }
        }
        db.rawQuery(
            "SELECT COALESCE(SUM(payment_amount), 0) FROM payment WHERE customer_id = ?",
            arrayOf(customerId.toString())
        ).use { c ->
            if (c.moveToFirst()) payments = c.getDouble(0)
        }

        val recomputed = BillingCalculator.round2(charges - deductions - payments)
        val cv = ContentValues().apply {
            put("balance_amount", recomputed)
            put("dirty_yn", 1)
            put("upd_timestamp", nowIso())
        }
        db.update("customer", cv, "_id = ?", arrayOf(customerId.toString()))
        return recomputed
    }

    fun deletePayment(paymentId: Long): Double {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            var customerId = -1L
            var totalSettled = 0.0
            var recordUuid = ""
            db.rawQuery(
                "SELECT customer_id, COALESCE(payment_amount, 0), COALESCE(record_uuid, '') FROM payment WHERE _id = ?",
                arrayOf(paymentId.toString())
            ).use { c ->
                if (c.moveToFirst()) {
                    customerId = c.getLong(0)
                    totalSettled = c.getDouble(1)
                    recordUuid = c.getString(2)
                }
            }
            require(customerId > 0L) { "Payment entry not found" }

            db.delete("payment", "_id = ?", arrayOf(paymentId.toString()))
            if (recordUuid.isNotBlank()) {
                db.delete("payment_backup", "record_uuid = ?", arrayOf(recordUuid))
            }

            var currentBal = 0.0
            db.rawQuery(
                "SELECT COALESCE(balance_amount, 0) FROM customer WHERE _id = ?",
                arrayOf(customerId.toString())
            ).use { c ->
                if (c.moveToFirst()) currentBal = c.getDouble(0)
            }
            val newBal = BillingCalculator.round2(currentBal + totalSettled)
            val custCv = ContentValues().apply {
                put("balance_amount", newBal)
                put("dirty_yn", 1)
                put("upd_timestamp", nowIso())
            }
            db.update("customer", custCv, "_id = ?", arrayOf(customerId.toString()))
            db.setTransactionSuccessful()
            return newBal
        } finally {
            db.endTransaction()
        }
    }

    fun deleteLedgerEntry(entryId: Long): Double {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            var customerId = -1L
            var amount = 0.0
            var type = 1
            db.rawQuery(
                "SELECT customer_id, COALESCE(payment_amount, 0), COALESCE(type, 1) FROM shop_balance WHERE _id = ?",
                arrayOf(entryId.toString())
            ).use { c ->
                if (c.moveToFirst()) {
                    customerId = c.getLong(0)
                    amount = c.getDouble(1)
                    type = c.getInt(2)
                }
            }
            require(customerId > 0L) { "Ledger entry not found" }

            db.delete("shop_balance", "_id = ?", arrayOf(entryId.toString()))

            var currentBal = 0.0
            db.rawQuery(
                "SELECT COALESCE(balance_amount, 0) FROM customer WHERE _id = ?",
                arrayOf(customerId.toString())
            ).use { c ->
                if (c.moveToFirst()) currentBal = c.getDouble(0)
            }
            val delta = if (type == 1) -amount else amount
            val newBal = BillingCalculator.round2(currentBal + delta)
            val custCv = ContentValues().apply {
                put("balance_amount", newBal)
                put("dirty_yn", 1)
                put("upd_timestamp", nowIso())
            }
            db.update("customer", custCv, "_id = ?", arrayOf(customerId.toString()))
            db.setTransactionSuccessful()
            return newBal
        } finally {
            db.endTransaction()
        }
    }

    fun collectPayment(
        customerId: Long,
        paidAmount: Double,
        discount: Double = 0.0,
        mode: PaymentMode = PaymentMode.CASH,
        date: String = todayDate(),
        note: String = ""
    ): Double {
        require(paidAmount >= 0.0 && discount >= 0.0 && (paidAmount + discount) > 0.0) {
            "Payment amount must be greater than zero"
        }
        val db = dbHelper.writableDatabase
        val ts = "${date.ifBlank { todayDate() }}T${SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())}"
        val totalSettled = BillingCalculator.round2(paidAmount + discount)

        db.beginTransaction()
        try {
            val cv = ContentValues().apply {
                put("record_uuid", UUID.randomUUID().toString())
                put("dirty_yn", 1)
                put("customer_id", customerId)
                put("paid_amount", BillingCalculator.round2(paidAmount))
                put("discount", BillingCalculator.round2(discount))
                put("payment_amount", totalSettled)
                put("mode", mode.code)
                put("record_timestamp", ts)
                put("create_timestamp", ts)
                put("upd_timestamp", ts)
                put("source_name", "K-Bill")
                put("comment", note.trim())
            }
            db.insertOrThrow("payment", null, cv)
            db.insertOrThrow("payment_backup", null, cv)

            var currentBal = 0.0
            db.rawQuery(
                "SELECT COALESCE(balance_amount, 0) FROM customer WHERE _id = ?",
                arrayOf(customerId.toString())
            ).use { c ->
                if (c.moveToFirst()) currentBal = c.getDouble(0)
            }
            val newBal = BillingCalculator.round2(currentBal - totalSettled)
            val custCv = ContentValues().apply {
                put("balance_amount", newBal)
                put("last_payment_timestamp", ts)
                put("last_payment_amount", BillingCalculator.round2(paidAmount))
                put("last_payment_mode", mode.code.toString())
                put("dirty_yn", 1)
                put("upd_timestamp", ts)
            }
            db.update("customer", custCv, "_id = ?", arrayOf(customerId.toString()))
            db.setTransactionSuccessful()
            return newBal
        } finally {
            db.endTransaction()
        }
    }
    // endregion

    // region Settings, Areas & Business Profile
    private fun getSetting(key: String): String? {
        dbHelper.readableDatabase.rawQuery(
            "SELECT value FROM app_settings WHERE key = ?",
            arrayOf(key)
        ).use { c ->
            return if (c.moveToFirst()) c.getString(0) else null
        }
    }

    private fun setSetting(db: SQLiteDatabase, key: String, value: String) {
        val cv = ContentValues().apply {
            put("key", key)
            put("value", value)
        }
        db.insertWithOnConflict("app_settings", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getBusinessProfile(): BusinessProfile {
        val raw = getSetting("business_profile") ?: return BusinessProfile()
        return try {
            val obj = JSONObject(raw)
            BusinessProfile(
                businessName = obj.optString("businessName", "K-Bill Cable Network"),
                phone = obj.optString("phone", ""),
                address = obj.optString("address", ""),
                gstNo = obj.optString("gstNo", ""),
                upiId = obj.optString("upiId", ""),
                bankName = obj.optString("bankName", ""),
                accountNumber = obj.optString("accountNumber", ""),
                ifscCode = obj.optString("ifscCode", ""),
                accountHolderName = obj.optString("accountHolderName", ""),
                currencySymbol = obj.optString("currencySymbol", "₹").ifBlank { "₹" },
                footerNote = obj.optString("footerNote", "Thank you for your timely payment!")
            )
        } catch (_: Exception) {
            BusinessProfile()
        }
    }

    fun saveBusinessProfile(profile: BusinessProfile) {
        val obj = JSONObject().apply {
            put("businessName", profile.businessName.trim().ifBlank { "K-Bill Cable Network" })
            put("phone", profile.phone.trim())
            put("address", profile.address.trim())
            put("gstNo", profile.gstNo.trim())
            put("upiId", profile.upiId.trim())
            put("bankName", profile.bankName.trim())
            put("accountNumber", profile.accountNumber.trim())
            put("ifscCode", profile.ifscCode.trim())
            put("accountHolderName", profile.accountHolderName.trim())
            put("currencySymbol", profile.currencySymbol.trim().ifBlank { "₹" })
            put("footerNote", profile.footerNote.trim())
        }
        setSetting(dbHelper.writableDatabase, "business_profile", obj.toString())
    }

    fun getAppSettings(): AppSettings {
        val raw = getSetting("app_settings") ?: return AppSettings()
        return try {
            val obj = JSONObject(raw)
            AppSettings(
                defaultBillDay = obj.optInt("defaultBillDay", 1).coerceIn(1, 28),
                autoGstOnBills = obj.optBoolean("autoGstOnBills", true),
                reminderTemplate = obj.optString(
                    "reminderTemplate",
                    "Dear {name}, your Cable TV due is {currency}{due}. Please pay at the earliest. - {business}"
                ),
                appLockEnabled = obj.optBoolean("appLockEnabled", false),
                appLockPin = obj.optString("appLockPin", ""),
                languageCode = obj.optString("languageCode", "en"),
                amoledDarkMode = obj.optBoolean("amoledDarkMode", false)
            )
        } catch (_: Exception) {
            AppSettings()
        }
    }

    fun saveAppSettings(settings: AppSettings) {
        val obj = JSONObject().apply {
            put("defaultBillDay", settings.defaultBillDay.coerceIn(1, 28))
            put("autoGstOnBills", settings.autoGstOnBills)
            put("reminderTemplate", settings.reminderTemplate)
            put("appLockEnabled", settings.appLockEnabled)
            put("appLockPin", settings.appLockPin.trim())
            put("languageCode", settings.languageCode.ifBlank { "en" })
            put("amoledDarkMode", settings.amoledDarkMode)
        }
        setSetting(dbHelper.writableDatabase, "app_settings", obj.toString())
    }

    // region Reports, Expenses, Complaints, Agents
    fun getReportsData(): ReportsData {
        val db = dbHelper.readableDatabase
        val metrics = getDashboardMetrics()
        val monthPrefix = todayDate().take(7)

        var totalExpenses = 0.0
        var monthlyExpenses = 0.0
        db.rawQuery("SELECT COALESCE(amount, 0), COALESCE(date, '') FROM expense", null).use { c ->
            while (c.moveToNext()) {
                val amt = c.getDouble(0)
                val d = c.getString(1) ?: ""
                totalExpenses += amt
                if (d.startsWith(monthPrefix)) monthlyExpenses += amt
            }
        }

        val modeBreakdown = linkedMapOf<PaymentMode, Double>()
        PaymentMode.entries.forEach { modeBreakdown[it] = 0.0 }
        db.rawQuery(
            """
            SELECT COALESCE(mode, 1), COALESCE(SUM(paid_amount), 0)
            FROM payment
            WHERE substr(COALESCE(record_timestamp, create_timestamp, ''), 1, 7) = ?
            GROUP BY COALESCE(mode, 1)
            """.trimIndent(),
            arrayOf(monthPrefix)
        ).use { c ->
            while (c.moveToNext()) {
                val m = PaymentMode.fromCode(c.getInt(0))
                modeBreakdown[m] = BillingCalculator.round2((modeBreakdown[m] ?: 0.0) + c.getDouble(1))
            }
        }

        val recentPayments = mutableListOf<PaymentWithCustomer>()
        db.rawQuery(
            """
            SELECT p._id, p.customer_id, COALESCE(c.full_name, 'Customer'), COALESCE(c.locality, ''),
                   COALESCE(p.paid_amount, 0), COALESCE(p.discount, 0), COALESCE(p.mode, 1),
                   COALESCE(p.record_timestamp, p.create_timestamp, ''), COALESCE(p.comment, '')
            FROM payment p
            LEFT JOIN customer c ON c._id = p.customer_id
            ORDER BY p._id DESC
            LIMIT 50
            """.trimIndent(),
            null
        ).use { c ->
            while (c.moveToNext()) {
                recentPayments.add(
                    PaymentWithCustomer(
                        id = c.getLong(0),
                        customerId = c.getLong(1),
                        customerName = c.getString(2) ?: "Customer",
                        area = c.getString(3) ?: "",
                        paidAmount = c.getDouble(4),
                        discount = c.getDouble(5),
                        mode = PaymentMode.fromCode(c.getInt(6)),
                        timestamp = c.getString(7) ?: "",
                        comment = c.getString(8) ?: ""
                    )
                )
            }
        }

        return ReportsData(
            todayCollection = metrics.todayCollection,
            monthlyCollection = metrics.monthlyCollection,
            totalExpenses = BillingCalculator.round2(totalExpenses),
            monthlyExpenses = BillingCalculator.round2(monthlyExpenses),
            netMonthlyCollection = BillingCalculator.round2(metrics.monthlyCollection - monthlyExpenses),
            totalPendingDues = metrics.totalPendingDues,
            paymentModeBreakdown = modeBreakdown,
            areaBreakdown = metrics.areaBreakdown,
            recentPayments = recentPayments
        )
    }

    fun getExpenses(): List<Expense> {
        val db = dbHelper.readableDatabase
        val list = mutableListOf<Expense>()
        db.rawQuery(
            "SELECT _id, title, COALESCE(category, 'General'), COALESCE(amount, 0), COALESCE(date, ''), COALESCE(note, '') FROM expense ORDER BY date DESC, _id DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    Expense(
                        id = c.getLong(0),
                        title = c.getString(1) ?: "",
                        category = c.getString(2) ?: "General",
                        amount = c.getDouble(3),
                        date = c.getString(4) ?: "",
                        note = c.getString(5) ?: ""
                    )
                )
            }
        }
        return list
    }

    fun upsertExpense(
        id: Long? = null,
        title: String,
        category: String,
        amount: Double,
        date: String,
        note: String
    ): Long {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Expense title is required" }
        require(amount > 0.0) { "Amount must be greater than zero" }
        val db = dbHelper.writableDatabase
        val ts = nowIso()
        return if (id == null || id <= 0L) {
            val cv = ContentValues().apply {
                put("record_uuid", UUID.randomUUID().toString())
                put("dirty_yn", 1)
                put("title", cleanTitle)
                put("category", category.trim().ifBlank { "General" })
                put("amount", BillingCalculator.round2(amount))
                put("date", date.trim().ifBlank { todayDate() })
                put("note", note.trim())
                put("create_timestamp", ts)
                put("upd_timestamp", ts)
            }
            db.insertOrThrow("expense", null, cv)
        } else {
            val cv = ContentValues().apply {
                put("dirty_yn", 1)
                put("title", cleanTitle)
                put("category", category.trim().ifBlank { "General" })
                put("amount", BillingCalculator.round2(amount))
                put("date", date.trim().ifBlank { todayDate() })
                put("note", note.trim())
                put("upd_timestamp", ts)
            }
            db.update("expense", cv, "_id = ?", arrayOf(id.toString()))
            id
        }
    }

    fun deleteExpense(expenseId: Long) {
        dbHelper.writableDatabase.delete("expense", "_id = ?", arrayOf(expenseId.toString()))
    }

    fun getComplaints(customerId: Long? = null): List<Complaint> {
        val db = dbHelper.readableDatabase
        val list = mutableListOf<Complaint>()
        val where = if (customerId != null) "WHERE cp.customer_id = ?" else ""
        val args = if (customerId != null) arrayOf(customerId.toString()) else null
        db.rawQuery(
            """
            SELECT cp._id, cp.customer_id, COALESCE(c.full_name, 'Customer'), COALESCE(c.mobile1, ''),
                   cp.title, COALESCE(cp.description, ''), COALESCE(cp.status, 'Open'), COALESCE(cp.created_at, '')
            FROM complaint cp
            LEFT JOIN customer c ON c._id = cp.customer_id
            $where
            ORDER BY cp._id DESC
            """.trimIndent(),
            args
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    Complaint(
                        id = c.getLong(0),
                        customerId = c.getLong(1),
                        customerName = c.getString(2) ?: "Customer",
                        customerMobile = c.getString(3) ?: "",
                        title = c.getString(4) ?: "",
                        description = c.getString(5) ?: "",
                        status = ComplaintStatus.fromLabel(c.getString(6) ?: "Open"),
                        createdAt = c.getString(7) ?: ""
                    )
                )
            }
        }
        return list
    }

    fun addComplaint(customerId: Long, title: String, description: String): Long {
        val cleanTitle = title.trim()
        require(cleanTitle.isNotEmpty()) { "Complaint title is required" }
        val db = dbHelper.writableDatabase
        val ts = nowIso()
        val cv = ContentValues().apply {
            put("record_uuid", UUID.randomUUID().toString())
            put("dirty_yn", 1)
            put("customer_id", customerId)
            put("title", cleanTitle)
            put("description", description.trim())
            put("status", ComplaintStatus.OPEN.label)
            put("created_at", todayDate())
            put("upd_timestamp", ts)
        }
        return db.insertOrThrow("complaint", null, cv)
    }

    fun updateComplaintStatus(complaintId: Long, status: ComplaintStatus) {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("status", status.label)
            put("dirty_yn", 1)
            put("upd_timestamp", nowIso())
        }
        db.update("complaint", cv, "_id = ?", arrayOf(complaintId.toString()))
    }

    fun deleteComplaint(complaintId: Long) {
        dbHelper.writableDatabase.delete("complaint", "_id = ?", arrayOf(complaintId.toString()))
    }

    fun getAgents(): List<CollectionAgent> {
        val db = dbHelper.readableDatabase
        val list = mutableListOf<CollectionAgent>()
        db.rawQuery(
            "SELECT _id, name, COALESCE(phone, ''), COALESCE(pin, ''), COALESCE(active_yn, 1), COALESCE(permissions_json, '[]') FROM agent ORDER BY name COLLATE NOCASE ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val permSet = mutableSetOf<AgentPermission>()
                try {
                    val arr = JSONArray(c.getString(5) ?: "[]")
                    for (i in 0 until arr.length()) {
                        val key = arr.optString(i)
                        AgentPermission.entries.firstOrNull { it.key == key }?.let { permSet.add(it) }
                    }
                } catch (_: Exception) {}
                list.add(
                    CollectionAgent(
                        id = c.getLong(0),
                        name = c.getString(1) ?: "",
                        phone = c.getString(2) ?: "",
                        pin = c.getString(3) ?: "",
                        active = c.getInt(4) == 1,
                        permissions = permSet
                    )
                )
            }
        }
        return list
    }

    fun upsertAgent(
        id: Long? = null,
        name: String,
        phone: String,
        pin: String,
        active: Boolean,
        permissions: Set<AgentPermission>
    ): Long {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Agent name is required" }
        val db = dbHelper.writableDatabase
        val ts = nowIso()
        val permJson = JSONArray(permissions.map { it.key }).toString()
        return if (id == null || id <= 0L) {
            val cv = ContentValues().apply {
                put("record_uuid", UUID.randomUUID().toString())
                put("dirty_yn", 1)
                put("name", cleanName)
                put("phone", phone.trim())
                put("pin", pin.trim())
                put("active_yn", if (active) 1 else 0)
                put("permissions_json", permJson)
                put("create_timestamp", ts)
                put("upd_timestamp", ts)
            }
            db.insertOrThrow("agent", null, cv)
        } else {
            val cv = ContentValues().apply {
                put("dirty_yn", 1)
                put("name", cleanName)
                put("phone", phone.trim())
                put("pin", pin.trim())
                put("active_yn", if (active) 1 else 0)
                put("permissions_json", permJson)
                put("upd_timestamp", ts)
            }
            db.update("agent", cv, "_id = ?", arrayOf(id.toString()))
            id
        }
    }

    fun deleteAgent(agentId: Long) {
        val db = dbHelper.writableDatabase
        db.delete("agent", "_id = ?", arrayOf(agentId.toString()))
        if (getActiveRole() == "AGENT:$agentId") {
            setActiveRole("OWNER")
        }
    }

    fun getActiveRole(): String = getSetting("active_role") ?: "OWNER"

    fun setActiveRole(roleKey: String) {
        setSetting(dbHelper.writableDatabase, "active_role", roleKey)
    }
    // endregion

    fun getAreas(): List<String> {
        val set = linkedSetOf<String>()
        val raw = getSetting("areas")
        if (!raw.isNullOrBlank()) {
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i).trim()
                    if (v.isNotEmpty()) set.add(v)
                }
            } catch (_: Exception) {}
        }
        dbHelper.readableDatabase.rawQuery(
            "SELECT DISTINCT locality FROM customer WHERE COALESCE(locality, '') != '' ORDER BY locality COLLATE NOCASE ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val v = c.getString(0)?.trim().orEmpty()
                if (v.isNotEmpty()) set.add(v)
            }
        }
        return set.sortedBy { it.lowercase(Locale.US) }
    }

    fun addArea(area: String) {
        val clean = area.trim()
        if (clean.isEmpty()) return
        ensureAreaExistsInternal(dbHelper.writableDatabase, clean)
    }

    fun renameArea(oldName: String, newName: String) {
        val cleanNew = newName.trim()
        if (cleanNew.isEmpty()) return
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val cv = ContentValues().apply { put("locality", cleanNew) }
            db.update("customer", cv, "locality = ?", arrayOf(oldName))
            val current = getAreas().filterNot { it.equals(oldName, ignoreCase = true) }.toMutableList()
            if (current.none { it.equals(cleanNew, ignoreCase = true) }) current.add(cleanNew)
            setSetting(db, "areas", JSONArray(current).toString())
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun deleteArea(area: String) {
        val db = dbHelper.writableDatabase
        var inUseCount = 0
        db.rawQuery(
            "SELECT COUNT(*) FROM customer WHERE LOWER(COALESCE(locality, '')) = LOWER(?)",
            arrayOf(area.trim())
        ).use { c ->
            if (c.moveToFirst()) inUseCount = c.getInt(0)
        }
        if (inUseCount > 0) {
            throw IllegalStateException("Cannot delete '$area': $inUseCount customer(s) assigned to it")
        }
        val current = getAreas().filterNot { it.equals(area, ignoreCase = true) }
        setSetting(db, "areas", JSONArray(current).toString())
    }

    private fun ensureAreaExistsInternal(db: SQLiteDatabase, area: String) {
        val current = mutableListOf<String>()
        db.rawQuery("SELECT value FROM app_settings WHERE key = 'areas'", null).use { c ->
            if (c.moveToFirst()) {
                try {
                    val arr = JSONArray(c.getString(0))
                    for (i in 0 until arr.length()) current.add(arr.optString(i))
                } catch (_: Exception) {}
            }
        }
        if (current.none { it.equals(area, ignoreCase = true) }) {
            current.add(area)
            setSetting(db, "areas", JSONArray(current).toString())
        }
    }
    // endregion

    // region JSON Backup & Restore
    fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("app", "K-Bill")
        root.put("schema_version", 5)
        root.put("exported_at", nowIso())

        val tables = listOf(
            "product", "product_rate", "customer", "subscription",
            "payment", "shop_balance", "hardware_detail",
            "expense", "complaint", "agent", "app_settings"
        )
        val tablesObj = JSONObject()
        val db = dbHelper.readableDatabase
        for (table in tables) {
            val arr = JSONArray()
            db.rawQuery("SELECT * FROM $table", null).use { c ->
                val cols = c.columnCount
                while (c.moveToNext()) {
                    val row = JSONObject()
                    for (i in 0 until cols) {
                        val name = c.getColumnName(i)
                        when (c.getType(i)) {
                            android.database.Cursor.FIELD_TYPE_NULL -> row.put(name, JSONObject.NULL)
                            android.database.Cursor.FIELD_TYPE_INTEGER -> row.put(name, c.getLong(i))
                            android.database.Cursor.FIELD_TYPE_FLOAT -> row.put(name, c.getDouble(i))
                            android.database.Cursor.FIELD_TYPE_BLOB -> {} // skip binary blobs in JSON
                            else -> row.put(name, c.getString(i))
                        }
                    }
                    arr.put(row)
                }
            }
            tablesObj.put(table, arr)
        }
        root.put("tables", tablesObj)
        return root.toString(2)
    }

    fun importBackupJson(jsonString: String) {
        val root = JSONObject(jsonString)
        val tablesObj = root.optJSONObject("tables")
            ?: throw IllegalArgumentException("Invalid backup format: missing 'tables'")

        val orderedTables = listOf(
            "product", "product_rate", "customer", "subscription",
            "payment", "shop_balance", "hardware_detail",
            "expense", "complaint", "agent", "app_settings"
        )
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            // Clear in reverse dependency order
            for (table in orderedTables.reversed()) {
                db.delete(table, null, null)
            }
            db.delete("payment_backup", null, null)

            for (table in orderedTables) {
                val arr = tablesObj.optJSONArray(table) ?: continue
                val validColumns = getTableColumns(db, table)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val cv = ContentValues()
                    val keys = obj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        if (!validColumns.contains(k)) continue
                        if (obj.isNull(k)) {
                            cv.putNull(k)
                        } else {
                            when (val v = obj.get(k)) {
                                is Int -> cv.put(k, v)
                                is Long -> cv.put(k, v)
                                is Double -> cv.put(k, v)
                                is Boolean -> cv.put(k, if (v) 1 else 0)
                                else -> cv.put(k, v.toString())
                            }
                        }
                    }
                    if (cv.size() > 0) {
                        db.insertWithOnConflict(table, null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                    }
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun getTableColumns(db: SQLiteDatabase, table: String): Set<String> {
        val cols = mutableSetOf<String>()
        db.rawQuery("PRAGMA table_info($table)", null).use { c ->
            val nameIdx = c.getColumnIndex("name")
            while (c.moveToNext()) {
                if (nameIdx >= 0) cols.add(c.getString(nameIdx))
            }
        }
        return cols
    }
    // endregion

    // region Spreadsheet Import & CSV Export
    fun importSpreadsheetRows(
        rows: List<Map<String, String>>,
        columnMapping: Map<KBillImportField, String>,
        replaceExisting: Boolean
    ): ImportSummary {
        val db = dbHelper.writableDatabase
        val ts = nowIso()
        val today = todayDate()

        var customersCreated = 0
        var customersUpdated = 0
        var customersSkipped = 0
        var plansCreated = 0
        var subscriptionsCreated = 0
        var hardwareLinked = 0
        var areasCreated = 0

        db.beginTransaction()
        try {
            if (replaceExisting) {
                val tablesToClear = listOf(
                    "complaint", "subscription", "hardware_detail", "payment",
                    "payment_backup", "shop_balance", "customer",
                    "product_rate", "product"
                )
                for (t in tablesToClear) {
                    db.delete(t, null, null)
                }
            }

            // Pre-load caches for fast bulk import
            val planCache = HashMap<String, Long>()
            db.rawQuery("SELECT _id, product_name FROM product", null).use { c ->
                while (c.moveToNext()) {
                    val name = c.getString(1)?.trim()?.lowercase(Locale.US).orEmpty()
                    if (name.isNotEmpty()) planCache[name] = c.getLong(0)
                }
            }

            val areaList = mutableListOf<String>()
            val areaLowerSet = HashSet<String>()
            db.rawQuery("SELECT value FROM app_settings WHERE key = 'areas'", null).use { c ->
                if (c.moveToFirst()) {
                    try {
                        val arr = JSONArray(c.getString(0))
                        for (i in 0 until arr.length()) {
                            val v = arr.optString(i).trim()
                            if (v.isNotEmpty() && areaLowerSet.add(v.lowercase(Locale.US))) {
                                areaList.add(v)
                            }
                        }
                    } catch (_: Exception) {}
                }
            }

            val custByExternalId = HashMap<String, Long>()
            val custByNameLocality = HashMap<Pair<String, String>, Long>()
            val usedFullNamesLower = HashSet<String>()
            if (!replaceExisting) {
                db.rawQuery(
                    "SELECT _id, COALESCE(external_id, ''), full_name, COALESCE(locality, '') FROM customer",
                    null
                ).use { c ->
                    while (c.moveToNext()) {
                        val id = c.getLong(0)
                        val extId = c.getString(1)?.trim().orEmpty()
                        val name = c.getString(2)?.trim().orEmpty()
                        val loc = c.getString(3)?.trim().orEmpty()
                        if (extId.isNotEmpty()) custByExternalId[extId.lowercase(Locale.US)] = id
                        if (name.isNotEmpty()) {
                            usedFullNamesLower.add(name.lowercase(Locale.US))
                            custByNameLocality[name.lowercase(Locale.US) to loc.lowercase(Locale.US)] = id
                        }
                    }
                }
            }

            fun getVal(row: Map<String, String>, field: KBillImportField): String {
                val header = columnMapping[field] ?: return ""
                return row[header]?.trim().orEmpty()
            }

            for (row in rows) {
                val rawName = getVal(row, KBillImportField.CUSTOMER_NAME)
                val rawBillingName = getVal(row, KBillImportField.CUSTOMER_BILLING_NAME)
                val baseName = rawName.ifBlank { rawBillingName }
                if (baseName.isBlank()) {
                    customersSkipped++
                    continue
                }

                val externalId = SpreadsheetParser.cleanQuotedValue(getVal(row, KBillImportField.CUSTOMER_ID))
                val area = getVal(row, KBillImportField.BILLING_AREA)
                val seqStr = SpreadsheetParser.cleanQuotedValue(getVal(row, KBillImportField.BILLING_NUMBER))
                val mobile1 = SpreadsheetParser.cleanQuotedValue(getVal(row, KBillImportField.MOBILE_NUMBER))
                val mobile2 = SpreadsheetParser.cleanQuotedValue(getVal(row, KBillImportField.MOBILE_NUMBER_2))
                val balance = BillingCalculator.round2(
                    getVal(row, KBillImportField.CURRENT_BALANCE).replace(",", "").toDoubleOrNull() ?: 0.0
                )
                val lastBillDate = getVal(row, KBillImportField.LAST_BILLED_ON)
                val lastBillAmount = getVal(row, KBillImportField.LAST_BILL_AMOUNT).replace(",", "").toDoubleOrNull()
                val lastPayAmount = getVal(row, KBillImportField.LAST_PAYMENT_AMOUNT).replace(",", "").toDoubleOrNull()
                val lastPayTime = getVal(row, KBillImportField.LAST_PAYMENT_TIME)
                val followupDate = getVal(row, KBillImportField.FOLLOWUP_DATE)
                val followupComments = getVal(row, KBillImportField.FOLLOWUP_COMMENTS)
                val statusRaw = getVal(row, KBillImportField.CUSTOMER_STATUS).lowercase(Locale.US)
                val isActive = when {
                    statusRaw.isBlank() -> true
                    statusRaw in listOf("active", "1", "true", "yes", "y") -> true
                    statusRaw in listOf("inactive", "0", "false", "no", "n", "disconnected", "suspended") -> false
                    else -> true
                }
                val productDetailsRaw = getVal(row, KBillImportField.PRODUCT_DETAILS)
                val extraCharges = getVal(row, KBillImportField.EXTRA_CHARGES).replace(",", "").toDoubleOrNull()
                val customerCode = SpreadsheetParser.cleanQuotedValue(getVal(row, KBillImportField.CUSTOMER_CODE))
                    .ifBlank { externalId }
                val stbNo = SpreadsheetParser.cleanQuotedValue(getVal(row, KBillImportField.STB_NUMBER))
                val cardNo = SpreadsheetParser.cleanQuotedValue(getVal(row, KBillImportField.CARD_NUMBER))
                val stbName = SpreadsheetParser.cleanQuotedValue(getVal(row, KBillImportField.STB_NAME))
                val membershipNo = SpreadsheetParser.cleanQuotedValue(getVal(row, KBillImportField.MEMBERSHIP_NUMBER))
                val billName = rawBillingName.ifBlank { baseName }
                val address = getVal(row, KBillImportField.ADDRESS)
                val securityDeposit = getVal(row, KBillImportField.SECURITY_DEPOSIT).replace(",", "").toDoubleOrNull() ?: 0.0
                val remark = getVal(row, KBillImportField.REMARK)
                val gstNo = getVal(row, KBillImportField.GST_NUMBER)
                val billingTypeInt = parseBillingType(getVal(row, KBillImportField.BILLING_TYPE))
                val billingIntervalInt = parseBillingInterval(getVal(row, KBillImportField.BILLING_INTERVAL))

                val existingId = if (!replaceExisting) {
                    (if (externalId.isNotEmpty()) custByExternalId[externalId.lowercase(Locale.US)] else null)
                        ?: custByNameLocality[baseName.lowercase(Locale.US) to area.lowercase(Locale.US)]
                } else null

                val customerId: Long
                if (existingId != null) {
                    val cv = ContentValues().apply {
                        put("dirty_yn", 1)
                        if (externalId.isNotEmpty()) put("external_id", externalId)
                        put("bill_name", billName)
                        put("locality", area)
                        val seqDouble = seqStr.toDoubleOrNull()
                        if (seqDouble != null) put("seq_no", seqDouble)
                        if (mobile1.isNotEmpty()) put("mobile1", mobile1)
                        if (mobile2.isNotEmpty()) put("mobile2", mobile2)
                        if (address.isNotEmpty()) {
                            put("billing_address", address)
                            put("delivery_address", address)
                        }
                        put("balance_amount", balance)
                        if (lastBillDate.isNotEmpty()) put("last_bill_date", lastBillDate)
                        if (lastBillAmount != null) put("last_bill_amount", BillingCalculator.round2(lastBillAmount))
                        if (lastPayAmount != null) put("last_payment_amount", BillingCalculator.round2(lastPayAmount))
                        if (lastPayTime.isNotEmpty()) put("last_payment_timestamp", lastPayTime)
                        if (followupDate.isNotEmpty()) put("follow_up_date", followupDate)
                        if (followupComments.isNotEmpty()) put("follow_up_comments", followupComments)
                        if (extraCharges != null) put("customer_delivery_charge_in_cur", extraCharges)
                        if (customerCode.isNotEmpty()) put("customer_code", customerCode)
                        put("security_deposit", BillingCalculator.round2(securityDeposit))
                        if (remark.isNotEmpty()) put("remark", remark)
                        if (gstNo.isNotEmpty()) put("gst_no", gstNo)
                        if (billingTypeInt != null) put("bill_type", billingTypeInt)
                        if (billingIntervalInt != null) put("bill_frequency", billingIntervalInt)
                        put("active_yn", if (isActive) 1 else 0)
                        put("upd_timestamp", ts)
                    }
                    db.update("customer", cv, "_id = ?", arrayOf(existingId.toString()))
                    customerId = existingId
                    customersUpdated++
                } else {
                    // Ensure unique full_name due to UNIQUE (full_name) constraint
                    var uniqueName = baseName
                    if (usedFullNamesLower.contains(uniqueName.lowercase(Locale.US))) {
                        val suffix = externalId.ifBlank { area }.ifBlank { (customersCreated + 1).toString() }
                        uniqueName = "$baseName ($suffix)"
                        var counter = 2
                        while (usedFullNamesLower.contains(uniqueName.lowercase(Locale.US))) {
                            uniqueName = "$baseName ($suffix #$counter)"
                            counter++
                        }
                    }
                    usedFullNamesLower.add(uniqueName.lowercase(Locale.US))

                    val cv = ContentValues().apply {
                        put("record_uuid", UUID.randomUUID().toString())
                        put("dirty_yn", 1)
                        if (externalId.isNotEmpty()) put("external_id", externalId)
                        put("full_name", uniqueName)
                        put("bill_name", billName)
                        put("locality", area)
                        val seqDouble = seqStr.toDoubleOrNull()
                        if (seqDouble != null) put("seq_no", seqDouble)
                        put("mobile1", mobile1)
                        put("mobile2", mobile2)
                        put("billing_address", address)
                        put("delivery_address", address)
                        put("balance_amount", balance)
                        if (lastBillDate.isNotEmpty()) put("last_bill_date", lastBillDate)
                        if (lastBillAmount != null) put("last_bill_amount", BillingCalculator.round2(lastBillAmount))
                        if (lastPayAmount != null) put("last_payment_amount", BillingCalculator.round2(lastPayAmount))
                        if (lastPayTime.isNotEmpty()) put("last_payment_timestamp", lastPayTime)
                        if (followupDate.isNotEmpty()) put("follow_up_date", followupDate)
                        if (followupComments.isNotEmpty()) put("follow_up_comments", followupComments)
                        if (extraCharges != null) put("customer_delivery_charge_in_cur", extraCharges)
                        put("customer_code", customerCode)
                        put("security_deposit", BillingCalculator.round2(securityDeposit))
                        put("remark", remark)
                        put("gst_no", gstNo)
                        if (billingTypeInt != null) put("bill_type", billingTypeInt)
                        if (billingIntervalInt != null) put("bill_frequency", billingIntervalInt)
                        put("active_yn", if (isActive) 1 else 0)
                        put("due_date", addOneMonth(today))
                        put("create_timestamp", ts)
                        put("upd_timestamp", ts)
                    }
                    customerId = db.insertOrThrow("customer", null, cv)
                    if (externalId.isNotEmpty()) custByExternalId[externalId.lowercase(Locale.US)] = customerId
                    custByNameLocality[uniqueName.lowercase(Locale.US) to area.lowercase(Locale.US)] = customerId
                    val baseKey = baseName.lowercase(Locale.US) to area.lowercase(Locale.US)
                    if (!custByNameLocality.containsKey(baseKey)) {
                        custByNameLocality[baseKey] = customerId
                    }
                    customersCreated++

                    if (balance != 0.0) {
                        val balCv = ContentValues().apply {
                            put("record_uuid", UUID.randomUUID().toString())
                            put("dirty_yn", 1)
                            put("customer_id", customerId)
                            put("payment_amount", kotlin.math.abs(balance))
                            put("type", if (balance > 0) 1 else 2)
                            put("record_timestamp", ts)
                            put("create_timestamp", ts)
                            put("upd_timestamp", ts)
                            put("date", today)
                            put("comment", "Imported Opening Balance")
                        }
                        db.insertOrThrow("shop_balance", null, balCv)
                    }
                }

                if (area.isNotEmpty() && areaLowerSet.add(area.lowercase(Locale.US))) {
                    areaList.add(area)
                    areasCreated++
                }

                // Product_Details -> Plan + Subscription (merge duplicate plan names within same row)
                val parsedProducts = SpreadsheetParser.parseProductDetails(productDetailsRaw, lastBillAmount)
                    .groupBy { it.planName.lowercase(Locale.US) }
                    .values
                    .map { group ->
                        val first = group.first()
                        if (group.size == 1) first
                        else first.copy(qty = group.sumOf { it.qty })
                    }
                for (item in parsedProducts) {
                    val planKey = item.planName.lowercase(Locale.US)
                    var planId = planCache[planKey]
                    if (planId == null) {
                        val rate = BillingCalculator.round2(item.rate ?: 0.0)
                        val pCv = ContentValues().apply {
                            put("record_uuid", UUID.randomUUID().toString())
                            put("dirty_yn", 1)
                            put("product_name", item.planName)
                            put("product_desc", "")
                            put("gst", 0.0)
                            put("active_yn", 1)
                            put("is_bouquet", 1)
                            put("create_timestamp", ts)
                            put("upd_timestamp", ts)
                        }
                        planId = db.insertOrThrow("product", null, pCv)
                        val rCv = ContentValues().apply {
                            put("record_uuid", UUID.randomUUID().toString())
                            put("dirty_yn", 1)
                            put("product_id", planId)
                            put("frequency_id", 1)
                            put("product_bill_type_id", 1)
                            put("rate_amount", rate)
                            put("start_date", today)
                            put("create_timestamp", ts)
                            put("upd_timestamp", ts)
                        }
                        db.insertOrThrow("product_rate", null, rCv)
                        planCache[planKey] = planId
                        plansCreated++
                    }

                    var existingSubId: Long? = null
                    if (existingId != null) {
                        db.rawQuery(
                            "SELECT _id FROM subscription WHERE customer_id = ? AND product_id = ? LIMIT 1",
                            arrayOf(customerId.toString(), planId.toString())
                        ).use { c ->
                            if (c.moveToFirst()) existingSubId = c.getLong(0)
                        }
                    }

                    if (existingSubId != null) {
                        val sCv = ContentValues().apply {
                            put("qty", item.qty)
                            if (item.rate != null) put("custom_rate", BillingCalculator.round2(item.rate))
                            put("active_yn", if (isActive) 1 else 0)
                            put("dirty_yn", 1)
                            put("upd_timestamp", ts)
                        }
                        db.update("subscription", sCv, "_id = ?", arrayOf(existingSubId.toString()))
                    } else {
                        val sCv = ContentValues().apply {
                            put("record_uuid", UUID.randomUUID().toString())
                            put("dirty_yn", 1)
                            put("customer_id", customerId)
                            put("product_id", planId)
                            put("qty", item.qty)
                            if (item.rate != null) put("custom_rate", BillingCalculator.round2(item.rate))
                            put("active_yn", if (isActive) 1 else 0)
                            put("start_date", lastBillDate.ifBlank { today })
                            put("create_timestamp", ts)
                            put("upd_timestamp", ts)
                        }
                        db.insertOrThrow("subscription", null, sCv)
                        subscriptionsCreated++
                    }
                }

                // Hardware detail (STB / Card / Model / Membership)
                if (stbNo.isNotEmpty() || cardNo.isNotEmpty() || stbName.isNotEmpty() || membershipNo.isNotEmpty()) {
                    var existingHwId: Long? = null
                    if (existingId != null) {
                        db.rawQuery(
                            "SELECT _id FROM hardware_detail WHERE c_id = ? AND COALESCE(stb_no, '') = ? AND COALESCE(card_no, '') = ? LIMIT 1",
                            arrayOf(customerId.toString(), stbNo, cardNo)
                        ).use { c ->
                            if (c.moveToFirst()) existingHwId = c.getLong(0)
                        }
                    }
                    if (existingHwId != null) {
                        val hwCv = ContentValues().apply {
                            put("stb_name", stbName.ifBlank { "Set-Top Box" })
                            put("membership_no", membershipNo)
                            put("active_yn", if (isActive) 1 else 0)
                            put("dirty_yn", 1)
                            put("upd_timestamp", ts)
                        }
                        db.update("hardware_detail", hwCv, "_id = ?", arrayOf(existingHwId.toString()))
                    } else {
                        val hwCv = ContentValues().apply {
                            put("record_uuid", UUID.randomUUID().toString())
                            put("dirty_yn", 1)
                            put("c_id", customerId)
                            put("stb_name", stbName.ifBlank { "Set-Top Box" })
                            put("membership_no", membershipNo)
                            put("stb_no", stbNo)
                            put("card_no", cardNo)
                            put("active_yn", if (isActive) 1 else 0)
                            put("create_timestamp", ts)
                            put("upd_timestamp", ts)
                        }
                        db.insertOrThrow("hardware_detail", null, hwCv)
                        hardwareLinked++
                    }
                }
            }

            if (areasCreated > 0 || replaceExisting) {
                setSetting(db, "areas", JSONArray(areaList).toString())
            }

            db.setTransactionSuccessful()
            return ImportSummary(
                totalRows = rows.size,
                customersCreated = customersCreated,
                customersUpdated = customersUpdated,
                customersSkipped = customersSkipped,
                plansCreated = plansCreated,
                subscriptionsCreated = subscriptionsCreated,
                hardwareLinked = hardwareLinked,
                areasCreated = areasCreated
            )
        } finally {
            db.endTransaction()
        }
    }

    fun importPaymentHistoryRows(
        rows: List<Map<String, String>>,
        columnMapping: Map<KBillPaymentImportField, String>,
        adjustCustomerBalance: Boolean = false
    ): ImportSummary {
        val db = dbHelper.writableDatabase
        val now = nowIso()

        var customersCreated = 0
        var customersUpdated = 0
        var customersSkipped = 0
        var paymentsImported = 0
        var paymentsSkippedDuplicate = 0
        var areasCreated = 0

        fun cell(row: Map<String, String>, field: KBillPaymentImportField): String {
            val col = columnMapping[field] ?: return ""
            return row[col]?.trim().orEmpty()
        }

        fun normalizeTimestamp(txnTime: String, entryDate: String): String {
            val t = txnTime.trim()
            if (t.isNotEmpty()) {
                return if (t.contains(' ') && !t.contains('T')) {
                    t.replace(' ', 'T').take(19)
                } else {
                    t.take(19)
                }
            }
            val d = entryDate.trim()
            return if (d.isNotEmpty()) "${d.take(10)}T00:00:00" else now
        }

        fun parseMode(raw: String): PaymentMode {
            val u = raw.trim().uppercase(Locale.US)
            return when {
                u.contains("CASH") -> PaymentMode.CASH
                u.contains("BIX42") || u.contains("UPI") || u.contains("ONLINE") || u.contains("GPAY") || u.contains("PHONEPE") -> PaymentMode.UPI
                u.contains("BANK") || u.contains("NEFT") || u.contains("IMPS") -> PaymentMode.BANK
                u.contains("CHEQUE") || u.contains("CHECK") -> PaymentMode.CHEQUE
                u.contains("CARD") -> PaymentMode.UPI
                else -> PaymentMode.CASH
            }
        }

        db.beginTransaction()
        try {
            val existingUuids = HashSet<String>()
            db.rawQuery("SELECT record_uuid FROM payment WHERE record_uuid IS NOT NULL", null).use { c ->
                while (c.moveToNext()) {
                    val u = c.getString(0)?.trim().orEmpty()
                    if (u.isNotEmpty()) existingUuids.add(u)
                }
            }

            val byExternalId = HashMap<String, Long>()
            val byNameArea = HashMap<String, Long>()
            val byNameOnly = HashMap<String, Long>()
            db.rawQuery(
                "SELECT _id, COALESCE(external_id, ''), full_name, COALESCE(locality, '') FROM customer WHERE COALESCE(deleted_yn, 0) = 0",
                null
            ).use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val extId = c.getString(1)?.trim().orEmpty()
                    val name = c.getString(2)?.trim()?.lowercase(Locale.US).orEmpty()
                    val area = c.getString(3)?.trim()?.lowercase(Locale.US).orEmpty()
                    if (extId.isNotEmpty()) byExternalId[extId] = id
                    if (name.isNotEmpty()) {
                        byNameArea["$name|$area"] = id
                        if (!byNameOnly.containsKey(name)) byNameOnly[name] = id
                    }
                }
            }

            val areaList = mutableListOf<String>()
            val areaLowerSet = HashSet<String>()
            db.rawQuery("SELECT value FROM app_settings WHERE key = 'areas'", null).use { c ->
                if (c.moveToFirst()) {
                    try {
                        val arr = JSONArray(c.getString(0))
                        for (i in 0 until arr.length()) {
                            val a = arr.optString(i).trim()
                            if (a.isNotEmpty() && areaLowerSet.add(a.lowercase(Locale.US))) {
                                areaList.add(a)
                            }
                        }
                    } catch (_: Exception) {
                    }
                }
            }

            val matchedCustomerSet = HashSet<Long>()
            val latestPaymentByCustomer = HashMap<Long, Pair<String, Double>>()

            for (row in rows) {
                val receiptNo = cell(row, KBillPaymentImportField.RECEIPT_NO)
                val customerIdExt = cell(row, KBillPaymentImportField.CUSTOMER_ID)
                val customerName = cell(row, KBillPaymentImportField.CUSTOMER_NAME)
                val area = cell(row, KBillPaymentImportField.BILLING_AREA)
                val mobile = cell(row, KBillPaymentImportField.MOBILE_NUMBER).replace(Regex("[^0-9+]"), "")
                val address = cell(row, KBillPaymentImportField.ADDRESS)
                val paidAmt = cell(row, KBillPaymentImportField.PAID_AMOUNT).toDoubleOrNull() ?: 0.0
                val discountAmt = cell(row, KBillPaymentImportField.DISCOUNT).toDoubleOrNull() ?: 0.0
                val totalRaw = cell(row, KBillPaymentImportField.TOTAL_PAYMENT).toDoubleOrNull()
                val totalSettled = BillingCalculator.round2(totalRaw ?: (paidAmt + discountAmt))

                if (totalSettled <= 0.0) {
                    customersSkipped++
                    continue
                }

                val uuid = if (receiptNo.isNotBlank()) "bix42_receipt_$receiptNo" else UUID.randomUUID().toString()
                if (receiptNo.isNotBlank() && uuid in existingUuids) {
                    paymentsSkippedDuplicate++
                    continue
                }

                if (area.isNotEmpty() && areaLowerSet.add(area.lowercase(Locale.US))) {
                    areaList.add(area)
                    areasCreated++
                }

                val nameKey = customerName.lowercase(Locale.US)
                val areaKey = area.lowercase(Locale.US)
                var custId = if (customerIdExt.isNotEmpty()) byExternalId[customerIdExt] else null
                if (custId == null && nameKey.isNotEmpty()) {
                    custId = byNameArea["$nameKey|$areaKey"] ?: byNameOnly[nameKey]
                }

                var newlyCreatedCustomer = false
                if (custId == null) {
                    if (customerName.isBlank()) {
                        customersSkipped++
                        continue
                    }
                    val curBal = cell(row, KBillPaymentImportField.CURRENT_BALANCE).toDoubleOrNull() ?: 0.0
                    val custCv = ContentValues().apply {
                        put("record_uuid", UUID.randomUUID().toString())
                        put("dirty_yn", 1)
                        if (customerIdExt.isNotEmpty()) put("external_id", customerIdExt)
                        put("full_name", customerName)
                        put("bill_name", customerName)
                        put("locality", area)
                        put("mobile1", mobile)
                        put("address", address)
                        put("balance_amount", BillingCalculator.round2(curBal))
                        put("active_yn", 1)
                        put("deleted_yn", 0)
                        put("create_timestamp", now)
                        put("upd_timestamp", now)
                    }
                    custId = db.insertOrThrow("customer", null, custCv)
                    newlyCreatedCustomer = true
                    customersCreated++
                    if (customerIdExt.isNotEmpty()) byExternalId[customerIdExt] = custId
                    byNameArea["$nameKey|$areaKey"] = custId
                    if (!byNameOnly.containsKey(nameKey)) byNameOnly[nameKey] = custId
                } else if (matchedCustomerSet.add(custId)) {
                    customersUpdated++
                }

                val ts = normalizeTimestamp(
                    cell(row, KBillPaymentImportField.TXN_TIME),
                    cell(row, KBillPaymentImportField.ENTRY_DATE)
                )
                val mode = parseMode(cell(row, KBillPaymentImportField.PAYMENT_MODE))
                val collectedBy = cell(row, KBillPaymentImportField.COLLECTED_BY).ifBlank { "Bix42 Import" }
                val rawComment = cell(row, KBillPaymentImportField.PAYMENT_COMMENT)
                val comment = buildString {
                    if (receiptNo.isNotBlank()) append("Receipt #$receiptNo")
                    if (rawComment.isNotBlank()) {
                        if (isNotEmpty()) append(" • ")
                        append(rawComment)
                    }
                }

                val payCv = ContentValues().apply {
                    put("record_uuid", uuid)
                    put("dirty_yn", 1)
                    put("customer_id", custId)
                    put("paid_amount", BillingCalculator.round2(paidAmt))
                    put("discount", BillingCalculator.round2(discountAmt))
                    put("payment_amount", totalSettled)
                    put("mode", mode.code)
                    put("record_timestamp", ts)
                    put("create_timestamp", ts)
                    put("upd_timestamp", now)
                    put("source_name", collectedBy)
                    put("comment", comment)
                }
                db.insertOrThrow("payment", null, payCv)
                db.insertOrThrow("payment_backup", null, payCv)
                existingUuids.add(uuid)
                paymentsImported++

                val prevLatest = latestPaymentByCustomer[custId]
                if (prevLatest == null || ts > prevLatest.first) {
                    latestPaymentByCustomer[custId] = ts to BillingCalculator.round2(paidAmt)
                }

                if (adjustCustomerBalance && !newlyCreatedCustomer) {
                    db.execSQL(
                        "UPDATE customer SET balance_amount = ROUND(COALESCE(balance_amount, 0) - ?, 2), dirty_yn = 1, upd_timestamp = ? WHERE _id = ?",
                        arrayOf(totalSettled, now, custId)
                    )
                }
            }

            for ((custId, latest) in latestPaymentByCustomer) {
                db.execSQL(
                    "UPDATE customer SET last_payment_timestamp = CASE WHEN COALESCE(last_payment_timestamp, '') < ? THEN ? ELSE last_payment_timestamp END, last_payment_amount = CASE WHEN COALESCE(last_payment_timestamp, '') < ? THEN ? ELSE last_payment_amount END WHERE _id = ?",
                    arrayOf(latest.first, latest.first, latest.first, latest.second, custId)
                )
            }

            if (areasCreated > 0) {
                setSetting(db, "areas", JSONArray(areaList).toString())
            }

            db.setTransactionSuccessful()
            return ImportSummary(
                totalRows = rows.size,
                customersCreated = customersCreated,
                customersUpdated = customersUpdated,
                customersSkipped = customersSkipped,
                plansCreated = 0,
                subscriptionsCreated = 0,
                hardwareLinked = 0,
                areasCreated = areasCreated,
                paymentsImported = paymentsImported,
                paymentsSkippedDuplicate = paymentsSkippedDuplicate
            )
        } finally {
            db.endTransaction()
        }
    }

    private fun parseBillingType(raw: String): Int? {
        if (raw.isBlank()) return null
        return raw.toIntOrNull() ?: when (raw.lowercase(Locale.US)) {
            "postpaid" -> 1
            "prepaid" -> 2
            else -> null
        }
    }

    private fun parseBillingInterval(raw: String): Int? {
        if (raw.isBlank()) return null
        return raw.toIntOrNull() ?: when (raw.lowercase(Locale.US)) {
            "monthly" -> 1
            "quarterly" -> 3
            "half-yearly", "halfyearly" -> 6
            "yearly", "annual" -> 12
            else -> null
        }
    }

    fun exportCustomersCsv(): String {
        val db = dbHelper.readableDatabase
        val headers = listOf(
            "Customer_Id", "Customer_Name", "Billing_Area", "Billing_Number",
            "Mobile_Number", "Current_Balance", "Last_Billed_On", "Last_Payment_Amount",
            "Last_Payment_Time", "Followup_Date", "followup_comments", "Customer_Status",
            "Product_Details", "Customer_Code", "Settop_Box_Number", "Card_Number",
            "STB_NAME", "Customer_Billing_Name", "Mobile_Number_2", "Address",
            "Last_Bill_Amount", "Security_Deposit", "Remark", "GST_Number"
        )
        val sb = StringBuilder()
        sb.append(headers.joinToString(",") { SpreadsheetParser.escapeCsv(it) }).append("\n")

        val sql = """
            SELECT COALESCE(c.external_id, ''), c.full_name, COALESCE(c.locality, ''),
                   COALESCE(CAST(CAST(c.seq_no AS INTEGER) AS TEXT), ''),
                   COALESCE(c.mobile1, ''), COALESCE(c.balance_amount, 0),
                   COALESCE(c.last_bill_date, ''), COALESCE(c.last_payment_amount, 0),
                   COALESCE(c.last_payment_timestamp, ''), COALESCE(c.follow_up_date, ''),
                   COALESCE(c.follow_up_comments, ''), c.active_yn,
                   COALESCE((
                       SELECT GROUP_CONCAT(p.product_name || ' - ' || CAST(COALESCE(s.qty, 1) AS INTEGER), ',')
                       FROM subscription s
                       JOIN product p ON p._id = s.product_id
                       WHERE s.customer_id = c._id
                   ), ''),
                   COALESCE(c.customer_code, ''),
                   COALESCE((SELECT h.stb_no FROM hardware_detail h WHERE h.c_id = c._id LIMIT 1), ''),
                   COALESCE((SELECT h.card_no FROM hardware_detail h WHERE h.c_id = c._id LIMIT 1), ''),
                   COALESCE((SELECT h.stb_name FROM hardware_detail h WHERE h.c_id = c._id LIMIT 1), ''),
                   COALESCE(c.bill_name, c.full_name),
                   COALESCE(c.mobile2, ''), COALESCE(c.billing_address, ''),
                   COALESCE(c.last_bill_amount, 0), COALESCE(c.security_deposit, 0),
                   COALESCE(c.remark, ''), COALESCE(c.gst_no, '')
            FROM customer c
            WHERE COALESCE(c.is_deleted, 0) = 0
            ORDER BY c.full_name COLLATE NOCASE ASC
        """.trimIndent()

        db.rawQuery(sql, null).use { c ->
            while (c.moveToNext()) {
                val seqRaw = c.getString(3) ?: ""
                val cols = listOf(
                    c.getString(0) ?: "",
                    c.getString(1) ?: "",
                    c.getString(2) ?: "",
                    if (seqRaw == "0") "" else seqRaw,
                    c.getString(4) ?: "",
                    c.getDouble(5).toString(),
                    c.getString(6) ?: "",
                    c.getDouble(7).let { if (it == 0.0) "" else it.toString() },
                    c.getString(8) ?: "",
                    c.getString(9) ?: "",
                    c.getString(10) ?: "",
                    if (c.getInt(11) == 1) "Active" else "Inactive",
                    c.getString(12) ?: "",
                    c.getString(13) ?: "",
                    c.getString(14) ?: "",
                    c.getString(15) ?: "",
                    c.getString(16) ?: "",
                    c.getString(17) ?: "",
                    c.getString(18) ?: "",
                    c.getString(19) ?: "",
                    c.getDouble(20).let { if (it == 0.0) "" else it.toString() },
                    c.getDouble(21).let { if (it == 0.0) "" else it.toString() },
                    c.getString(22) ?: "",
                    c.getString(23) ?: ""
                )
                sb.append(cols.joinToString(",") { SpreadsheetParser.escapeCsv(it) }).append("\n")
            }
        }
        return sb.toString()
    }
    // endregion

    // region Cloud Sync (Cloudflare Worker + Neon Postgres)
    fun getCloudSyncConfig(): CloudSyncConfig {
        val raw = getSetting("cloud_sync_config") ?: return CloudSyncConfig()
        return try {
            val obj = JSONObject(raw)
            CloudSyncConfig(
                workerUrl = obj.optString("workerUrl", ""),
                authToken = obj.optString("authToken", ""),
                userEmail = obj.optString("userEmail", ""),
                businessName = obj.optString("businessName", ""),
                lastSyncVersion = obj.optLong("lastSyncVersion", 0L),
                lastSyncAt = obj.optString("lastSyncAt", "")
            )
        } catch (_: Exception) {
            CloudSyncConfig()
        }
    }

    fun saveCloudSyncConfig(config: CloudSyncConfig) {
        val obj = JSONObject().apply {
            put("workerUrl", config.workerUrl.trim())
            put("authToken", config.authToken.trim())
            put("userEmail", config.userEmail.trim())
            put("businessName", config.businessName.trim())
            put("lastSyncVersion", config.lastSyncVersion)
            put("lastSyncAt", config.lastSyncAt)
        }
        setSetting(dbHelper.writableDatabase, "cloud_sync_config", obj.toString())
    }

    fun collectDirtyChanges(): List<SyncPushChange> {
        val db = dbHelper.writableDatabase
        val tables = listOf(
            "product",
            "customer",
            "subscription",
            "hardware_detail",
            "payment",
            "shop_balance",
            "expense",
            "complaint"
        )
        val custUuidMap = HashMap<Long, String>()
        db.rawQuery("SELECT _id, COALESCE(record_uuid, '') FROM customer", null).use { c ->
            while (c.moveToNext()) {
                val u = c.getString(1).orEmpty()
                if (u.isNotEmpty()) custUuidMap[c.getLong(0)] = u
            }
        }
        val prodUuidMap = HashMap<Long, String>()
        db.rawQuery("SELECT _id, COALESCE(record_uuid, '') FROM product", null).use { c ->
            while (c.moveToNext()) {
                val u = c.getString(1).orEmpty()
                if (u.isNotEmpty()) prodUuidMap[c.getLong(0)] = u
            }
        }

        val changes = mutableListOf<SyncPushChange>()
        val now = nowIso()
        for (table in tables) {
            val cols = getTableColumns(db, table)
            val hasDirty = "dirty_yn" in cols
            val where = if (hasDirty) "WHERE COALESCE(dirty_yn, 1) = 1" else ""
            db.rawQuery("SELECT * FROM $table $where", null).use { c ->
                while (c.moveToNext()) {
                    val data = JSONObject()
                    var rowId = -1L
                    var uuid = ""
                    var updTs = now
                    var deletedYn = 0
                    for (i in 0 until c.columnCount) {
                        val colName = c.getColumnName(i)
                        when (colName) {
                            "_id" -> rowId = c.getLong(i)
                            "record_uuid" -> uuid = c.getString(i).orEmpty()
                            "upd_timestamp" -> updTs = c.getString(i).orEmpty().ifBlank { now }
                            "deleted_yn", "is_deleted" -> {
                                if (c.getInt(i) == 1) deletedYn = 1
                            }
                        }
                        if (colName != "_id") {
                            when (c.getType(i)) {
                                android.database.Cursor.FIELD_TYPE_NULL -> data.put(colName, JSONObject.NULL)
                                android.database.Cursor.FIELD_TYPE_INTEGER -> data.put(colName, c.getLong(i))
                                android.database.Cursor.FIELD_TYPE_FLOAT -> data.put(colName, c.getDouble(i))
                                android.database.Cursor.FIELD_TYPE_STRING -> data.put(colName, c.getString(i))
                            }
                        }
                    }
                    if (uuid.isBlank() && rowId > 0L && "record_uuid" in cols) {
                        uuid = UUID.randomUUID().toString()
                        db.execSQL("UPDATE $table SET record_uuid = ? WHERE _id = ?", arrayOf(uuid, rowId))
                        data.put("record_uuid", uuid)
                        if (table == "customer") custUuidMap[rowId] = uuid
                        if (table == "product") prodUuidMap[rowId] = uuid
                    } else if (uuid.isBlank() && rowId > 0L) {
                        uuid = "${table}_$rowId"
                    }
                    // Attach portable foreign-key UUIDs for cross-device sync
                    if (data.has("customer_id") && !data.isNull("customer_id")) {
                        custUuidMap[data.optLong("customer_id")]?.let { data.put("customer_uuid", it) }
                    }
                    if (data.has("c_id") && !data.isNull("c_id")) {
                        custUuidMap[data.optLong("c_id")]?.let { data.put("customer_uuid", it) }
                    }
                    if (data.has("product_id") && !data.isNull("product_id")) {
                        prodUuidMap[data.optLong("product_id")]?.let { data.put("product_uuid", it) }
                    }
                    if (uuid.isNotBlank()) {
                        changes.add(SyncPushChange(table, uuid, data, updTs, deletedYn))
                    }
                }
            }
        }
        return changes
    }

    fun markChangesSynced(syncedKeys: List<Pair<String, String>>) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val colsCache = HashMap<String, Set<String>>()
            for ((table, uuid) in syncedKeys) {
                val cols = colsCache.getOrPut(table) { getTableColumns(db, table) }
                if ("dirty_yn" in cols && "record_uuid" in cols) {
                    db.execSQL("UPDATE $table SET dirty_yn = 0 WHERE record_uuid = ?", arrayOf(uuid))
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun applyRemoteChanges(records: List<SyncRemoteRecord>, serverVersion: Long): Int {
        val db = dbHelper.writableDatabase
        var applied = 0
        db.beginTransaction()
        try {
            val colsCache = HashMap<String, Set<String>>()
            val custByUuid = HashMap<String, Long>()
            db.rawQuery("SELECT _id, COALESCE(record_uuid, '') FROM customer", null).use { c ->
                while (c.moveToNext()) {
                    val u = c.getString(1).orEmpty()
                    if (u.isNotEmpty()) custByUuid[u] = c.getLong(0)
                }
            }
            val prodByUuid = HashMap<String, Long>()
            db.rawQuery("SELECT _id, COALESCE(record_uuid, '') FROM product", null).use { c ->
                while (c.moveToNext()) {
                    val u = c.getString(1).orEmpty()
                    if (u.isNotEmpty()) prodByUuid[u] = c.getLong(0)
                }
            }

            // Apply parent tables (product, customer) before child tables
            val ordered = records.sortedBy {
                when (it.tableName) {
                    "product" -> 0
                    "customer" -> 1
                    else -> 2
                }
            }

            for (rec in ordered) {
                val table = rec.tableName
                val cols = colsCache.getOrPut(table) { getTableColumns(db, table) }
                if ("record_uuid" !in cols) continue

                val data = rec.data
                val cv = ContentValues()
                val keys = data.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    if (k == "_id" || k == "customer_uuid" || k == "product_uuid" || k !in cols) continue
                    if (data.isNull(k)) {
                        cv.putNull(k)
                    } else {
                        when (val v = data.get(k)) {
                            is Boolean -> cv.put(k, if (v) 1 else 0)
                            is Int -> cv.put(k, v)
                            is Long -> cv.put(k, v)
                            is Double -> cv.put(k, v)
                            else -> cv.put(k, v.toString())
                        }
                    }
                }
                if (data.has("customer_uuid")) {
                    val cid = custByUuid[data.optString("customer_uuid")]
                    if (cid != null) {
                        if ("customer_id" in cols) cv.put("customer_id", cid)
                        if ("c_id" in cols) cv.put("c_id", cid)
                    }
                }
                if (data.has("product_uuid")) {
                    val pid = prodByUuid[data.optString("product_uuid")]
                    if (pid != null && "product_id" in cols) cv.put("product_id", pid)
                }
                cv.put("record_uuid", rec.recordUuid)
                if ("dirty_yn" in cols) cv.put("dirty_yn", 0)
                if ("deleted_yn" in cols && rec.deletedYn == 1) cv.put("deleted_yn", 1)
                if ("is_deleted" in cols && rec.deletedYn == 1) cv.put("is_deleted", 1)

                var existingId: Long? = null
                db.rawQuery("SELECT _id FROM $table WHERE record_uuid = ?", arrayOf(rec.recordUuid)).use { c ->
                    if (c.moveToFirst()) existingId = c.getLong(0)
                }
                if (existingId != null) {
                    db.update(table, cv, "_id = ?", arrayOf(existingId.toString()))
                } else {
                    val newId = db.insert(table, null, cv)
                    if (newId > 0L) {
                        if (table == "customer") custByUuid[rec.recordUuid] = newId
                        if (table == "product") prodByUuid[rec.recordUuid] = newId
                    }
                }
                applied++
            }

            val cfg = getCloudSyncConfig()
            saveCloudSyncConfig(cfg.copy(lastSyncVersion = serverVersion, lastSyncAt = nowIso()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return applied
    }
    // endregion
}
