// navigation/NavRoutes.kt
package com.example.cpms.navigation

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Dashboard : Screen("dashboard")
    object StaffDashboard : Screen("staff_dashboard")
    object ProjectDetails : Screen("project_details")
    object Notify : Screen("notify")
    object Profile : Screen("profile")
    object Settings : Screen("settings")

    object Welcome : Screen("welcome")
    object CompanySetup : Screen("company_setup")
    object JoinCompany : Screen("join_company")

    object ChatList : Screen("chat_list")
    object ChatRoom : Screen("chat_room/{chatId}") {
        fun createRoute(chatId: String) = "chat_room/$chatId"
    }

    object TaskDetail : Screen("task_detail/{companyId}/{projectId}/{taskId}") {
        fun createRoute(companyId: String, projectId: String, taskId: String) = "task_detail/$companyId/$projectId/$taskId"
    }

    object CompanySettings : Screen("company_settings")
}