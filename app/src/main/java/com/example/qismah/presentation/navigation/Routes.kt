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

    fun groupDetails(groupId: String): String = "$GROUP_DETAILS/$groupId"

    fun addExpense(groupId: String): String = "$ADD_EXPENSE/$groupId"

    fun editExpense(groupId: String, expenseId: String): String =
        "$EDIT_EXPENSE/$groupId/$expenseId"
}
