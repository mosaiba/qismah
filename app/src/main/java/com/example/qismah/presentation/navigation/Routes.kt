package com.example.qismah.presentation.navigation

/**
 * وجهات التطبيق (String routes — تُستخدم في NavHost بـ Phase 4).
 * المسارات ذات معاملات تُبنى عبر الدوال المساعدة لضمان الاتساق.
 */
object Routes {
    const val LOGIN = "login"
    const val SIGNUP = "signup"
    const val GROUPS = "groups"
    const val FRIENDS = "friends"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
    const val EDIT_PROFILE = "edit_profile"
    const val CREATE_GROUP = "create_group"
    const val GROUP_DETAILS = "group_details"
    const val ADD_EXPENSE = "add_expense"
    const val EDIT_EXPENSE = "edit_expense"

    const val ARG_GROUP_ID = "groupId"
    const val ARG_EXPENSE_ID = "expenseId"
    const val ARG_TAB = "tab"

    /** GroupDetails tab indices (must match the TabRow order). */
    const val GROUP_TAB_CHAT = 4

    fun groupDetails(groupId: String, tab: Int = 0): String =
        "$GROUP_DETAILS/$groupId?$ARG_TAB=$tab"

    fun addExpense(groupId: String): String = "$ADD_EXPENSE/$groupId"

    fun editExpense(groupId: String, expenseId: String): String =
        "$EDIT_EXPENSE/$groupId/$expenseId"
}
