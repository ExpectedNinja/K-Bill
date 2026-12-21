package com.kbill.app.data

data class KBillLocalizedStrings(
    val tabPlan: String,
    val tabCustomer: String,
    val tabSummary: String,
    val tabAction: String,
    val syncNow: String,
    val addCustomer: String,
    val addPlan: String,
    val collectPayment: String,
    val recordPayment: String,
    val generateBills: String,
    val reports: String,
    val expenses: String,
    val recycleBin: String,
    val settings: String,
    val cloudSync: String,
    val todayLabel: String,
    val thisMonthLabel: String,
    val pendingDueLabel: String
)

object KBillStrings {
    private val en = KBillLocalizedStrings(
        tabPlan = "Plan",
        tabCustomer = "Customer",
        tabSummary = "Summary",
        tabAction = "Action",
        syncNow = "Sync Now",
        addCustomer = "Add Customer",
        addPlan = "Add Plan",
        collectPayment = "Collect Payment",
        recordPayment = "Record Payment",
        generateBills = "Generate Bills",
        reports = "Reports & Collection Stats",
        expenses = "Expenses",
        recycleBin = "Recycle Bin",
        settings = "App Lock & Settings",
        cloudSync = "Cloud Sync (Neon Postgres)",
        todayLabel = "Today",
        thisMonthLabel = "This Month",
        pendingDueLabel = "Pending Due"
    )

    private val te = KBillLocalizedStrings(
        tabPlan = "ప్లాన్",
        tabCustomer = "కస్టమర్",
        tabSummary = "సారాంశం",
        tabAction = "చర్యలు",
        syncNow = "సింక్ చేయండి",
        addCustomer = "కస్టమర్ చేర్చండి",
        addPlan = "ప్లాన్ చేర్చండి",
        collectPayment = "పేమెంట్ వసూలు",
        recordPayment = "పేమెంట్ నమోదు",
        generateBills = "బిల్లులు తయారు",
        reports = "రిపోర్టులు & వసూలు",
        expenses = "ఖర్చులు",
        recycleBin = "రీసైకిల్ బిన్",
        settings = "సెట్టింగ్స్ & లాక్",
        cloudSync = "క్లౌడ్ సింక్ (Neon)",
        todayLabel = "ఈ రోజు",
        thisMonthLabel = "ఈ నెల",
        pendingDueLabel = "బకాయి"
    )

    fun forCode(code: String?): KBillLocalizedStrings =
        if (code.equals("te", ignoreCase = true)) te else en
}
