package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomerPermissions
import com.example.data.model.CustomerProfile
import com.example.data.model.DeliveryOrder
import com.example.data.model.DriverPermissions
import com.example.data.model.DriverProfile
import com.example.data.model.EmployeePermissions
import com.example.data.model.EmployeeProfile
import com.example.data.model.MapPickMode
import com.example.data.model.MapRouteState
import com.example.data.model.OfficeSettings
import com.example.data.model.OwnerTab
import com.example.data.remote.NominatimPlace
import com.example.ui.components.GradientCard
import com.example.ui.components.NationalIdPreviewDialog
import com.example.ui.components.OfficeLogoAvatar
import com.example.ui.components.OfficeTextField
import com.example.ui.components.PermissionEditDialog
import com.example.ui.components.PermissionModalTarget
import com.example.ui.components.StandalonePortalTopBar
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BorderLine
import com.example.ui.theme.CoralBad
import com.example.ui.theme.DeepCardAlt
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SoftSlate
import com.example.ui.theme.TextMuted
import com.example.util.DeliveryUtils

data class NationalIdPreviewTarget(
    val name: String,
    val phone: String,
    val frontBase64: String,
    val backBase64: String
)

@Composable
fun OwnerDashboardScreen(
    isAuthenticated: Boolean,
    settings: OfficeSettings,
    customers: List<CustomerProfile>,
    employees: List<EmployeeProfile>,
    drivers: List<DriverProfile>,
    orders: List<DeliveryOrder>,
    selectedTab: OwnerTab,
    mapState: MapRouteState,
    searchSuggestions: Pair<MapPickMode, List<NominatimPlace>>?,
    onBackToGateway: () -> Unit,
    onLoginOwner: (username: String, pin: String) -> Unit,
    onLogoutOwner: () -> Unit,
    onSelectTab: (OwnerTab) -> Unit,
    onMapModeChange: (MapPickMode) -> Unit,
    onFromTextChange: (String) -> Unit,
    onToTextChange: (String) -> Unit,
    onSearchPlace: (MapPickMode) -> Unit,
    onSelectSuggestion: (MapPickMode, NominatimPlace) -> Unit,
    onDismissSuggestions: () -> Unit,
    onMapTap: (Double, Double) -> Unit,
    onGpsCoords: (Double, Double) -> Unit,
    onManualDistanceChange: (Double) -> Unit,
    onShowMessage: (String) -> Unit,
    onAddCustomer: (String, String, String, String, String, () -> Unit) -> Unit,
    onDeleteCustomer: (String) -> Unit,
    onAddEmployee: (String, String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onToggleEmployeeActive: (EmployeeProfile) -> Unit,
    onDeleteEmployee: (String) -> Unit,
    onAddDriver: (String, String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onToggleDriverActive: (DriverProfile) -> Unit,
    onDeleteDriver: (String) -> Unit,
    onAddOrderAsOwner: (String, String, String, Double, () -> Unit) -> Unit,
    onAssignOrderParties: (String, String, String) -> Unit,
    onUpdateOrderStatus: (String, String, String) -> Unit,
    onDeleteOrder: (String) -> Unit,
    onSaveEmployeeDefaults: (EmployeePermissions, Boolean) -> Unit,
    onSaveDriverDefaults: (DriverPermissions, Boolean) -> Unit,
    onSaveCustomerDefaults: (CustomerPermissions, Boolean) -> Unit,
    onSaveIndividualEmployeePerms: (String, Boolean, String, EmployeePermissions) -> Unit,
    onSaveIndividualDriverPerms: (String, Boolean, String, DriverPermissions) -> Unit,
    onSaveIndividualCustomerPerms: (String, Boolean, CustomerPermissions) -> Unit,
    onUpdateLogo: (String) -> Unit,
    onSaveSettings: (Double, Double, String, String, String) -> Unit,
    onBuildExportJson: () -> String,
    onSeedDemo: () -> Unit,
    onWipeAllData: () -> Unit
) {
    BackHandler {
        if (isAuthenticated) onLogoutOwner() else onBackToGateway()
    }

    if (!isAuthenticated) {
        var username by remember { mutableStateOf("") }
        var pin by remember { mutableStateOf("") }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
                StandalonePortalTopBar(
                    title = "بوابة الإدارة العامة",
                    subtitle = "تسجيل دخول المدير العام (المالك)",
                    logoBase64 = settings.appLogoBase64,
                    onBack = onBackToGateway
                )
            }
            GradientCard(modifier = Modifier.widthIn(max = 560.dp)) {
                Text("🔐 تسجيل دخول المالك", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                OfficeTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = "اسم المستخدم (Admin)",
                    placeholder = "admin",
                    testTag = "owner_user_input"
                )
                Spacer(Modifier.height(10.dp))
                OfficeTextField(
                    value = pin,
                    onValueChange = { pin = it },
                    label = "كلمة المرور (Password)",
                    placeholder = "8080",
                    isPassword = true,
                    testTag = "owner_pin_input"
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { onLoginOwner(username, pin) },
                    colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("owner_login_button")
                ) {
                    Text("دخول الإدارة", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    var permissionModalTarget by remember { mutableStateOf<PermissionModalTarget?>(null) }
    var idPreviewTarget by remember { mutableStateOf<NationalIdPreviewTarget?>(null) }

    if (permissionModalTarget != null) {
        PermissionEditDialog(
            target = permissionModalTarget!!,
            onDismiss = { permissionModalTarget = null },
            onSaveEmployee = onSaveIndividualEmployeePerms,
            onSaveDriver = onSaveIndividualDriverPerms,
            onSaveCustomer = onSaveIndividualCustomerPerms
        )
    }

    if (idPreviewTarget != null) {
        val target = idPreviewTarget!!
        NationalIdPreviewDialog(
            personName = target.name,
            phone = target.phone,
            frontBase64 = target.frontBase64,
            backBase64 = target.backBase64,
            onDismiss = { idPreviewTarget = null }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp

        Column(modifier = Modifier.fillMaxSize()) {
            GradientCard(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        OfficeLogoAvatar(logoBase64 = settings.appLogoBase64, size = 44.dp)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("إدارة عامة - مكتب عاطف وهبة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("تحكم شامل بالطلبات والعمولات والصلاحيات والبطاقات", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                    Button(
                        onClick = onLogoutOwner,
                        colors = ButtonDefaults.buttonColors(containerColor = CoralBad),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 44.dp).testTag("owner_logout_button")
                    ) {
                        Text("خروج")
                    }
                }
            }

            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    NavigationRail(
                        containerColor = DeepCardAlt,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        OwnerTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = selectedTab == tab,
                                onClick = { onSelectTab(tab) },
                                icon = { Icon(ownerTabIcon(tab), contentDescription = tab.title) },
                                label = { Text(tab.title, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = SkyPrimary,
                                    selectedTextColor = SkyPrimary,
                                    indicatorColor = SkyPrimary.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        OwnerTabContent(
                            selectedTab = selectedTab,
                            settings = settings,
                            customers = customers,
                            employees = employees,
                            drivers = drivers,
                            orders = orders,
                            mapState = mapState,
                            searchSuggestions = searchSuggestions,
                            onSelectTab = onSelectTab,
                            onMapModeChange = onMapModeChange,
                            onFromTextChange = onFromTextChange,
                            onToTextChange = onToTextChange,
                            onSearchPlace = onSearchPlace,
                            onSelectSuggestion = onSelectSuggestion,
                            onDismissSuggestions = onDismissSuggestions,
                            onMapTap = onMapTap,
                            onGpsCoords = onGpsCoords,
                            onManualDistanceChange = onManualDistanceChange,
                            onShowMessage = onShowMessage,
                            onAddCustomer = onAddCustomer,
                            onDeleteCustomer = onDeleteCustomer,
                            onAddEmployee = onAddEmployee,
                            onToggleEmployeeActive = onToggleEmployeeActive,
                            onDeleteEmployee = onDeleteEmployee,
                            onAddDriver = onAddDriver,
                            onToggleDriverActive = onToggleDriverActive,
                            onDeleteDriver = onDeleteDriver,
                            onAddOrderAsOwner = onAddOrderAsOwner,
                            onAssignOrderParties = onAssignOrderParties,
                            onUpdateOrderStatus = onUpdateOrderStatus,
                            onDeleteOrder = onDeleteOrder,
                            onSaveEmployeeDefaults = onSaveEmployeeDefaults,
                            onSaveDriverDefaults = onSaveDriverDefaults,
                            onSaveCustomerDefaults = onSaveCustomerDefaults,
                            onOpenPermissionModal = { permissionModalTarget = it },
                            onOpenIdPreview = { idPreviewTarget = it },
                            onUpdateLogo = onUpdateLogo,
                            onSaveSettings = onSaveSettings,
                            onBuildExportJson = onBuildExportJson,
                            onSeedDemo = onSeedDemo,
                            onWipeAllData = onWipeAllData
                        )
                    }
                }
            } else {
                ScrollableTabRow(
                    selectedTabIndex = OwnerTab.entries.indexOf(selectedTab),
                    containerColor = DeepCardAlt,
                    contentColor = SkyPrimary,
                    edgePadding = 8.dp
                ) {
                    OwnerTab.entries.forEach { tab ->
                        Tab(
                            selected = selectedTab == tab,
                            onClick = { onSelectTab(tab) },
                            text = { Text(tab.title, fontWeight = if (selectedTab == tab) FontWeight.Bold else FontWeight.Normal) },
                            icon = { Icon(ownerTabIcon(tab), contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("owner_tab_${tab.name.lowercase()}")
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    OwnerTabContent(
                        selectedTab = selectedTab,
                        settings = settings,
                        customers = customers,
                        employees = employees,
                        drivers = drivers,
                        orders = orders,
                        mapState = mapState,
                        searchSuggestions = searchSuggestions,
                        onSelectTab = onSelectTab,
                        onMapModeChange = onMapModeChange,
                        onFromTextChange = onFromTextChange,
                        onToTextChange = onToTextChange,
                        onSearchPlace = onSearchPlace,
                        onSelectSuggestion = onSelectSuggestion,
                        onDismissSuggestions = onDismissSuggestions,
                        onMapTap = onMapTap,
                        onGpsCoords = onGpsCoords,
                        onManualDistanceChange = onManualDistanceChange,
                        onShowMessage = onShowMessage,
                        onAddCustomer = onAddCustomer,
                        onDeleteCustomer = onDeleteCustomer,
                        onAddEmployee = onAddEmployee,
                        onToggleEmployeeActive = onToggleEmployeeActive,
                        onDeleteEmployee = onDeleteEmployee,
                        onAddDriver = onAddDriver,
                        onToggleDriverActive = onToggleDriverActive,
                        onDeleteDriver = onDeleteDriver,
                        onAddOrderAsOwner = onAddOrderAsOwner,
                        onAssignOrderParties = onAssignOrderParties,
                        onUpdateOrderStatus = onUpdateOrderStatus,
                        onDeleteOrder = onDeleteOrder,
                        onSaveEmployeeDefaults = onSaveEmployeeDefaults,
                        onSaveDriverDefaults = onSaveDriverDefaults,
                        onSaveCustomerDefaults = onSaveCustomerDefaults,
                        onOpenPermissionModal = { permissionModalTarget = it },
                        onOpenIdPreview = { idPreviewTarget = it },
                        onUpdateLogo = onUpdateLogo,
                        onSaveSettings = onSaveSettings,
                        onBuildExportJson = onBuildExportJson,
                        onSeedDemo = onSeedDemo,
                        onWipeAllData = onWipeAllData
                    )
                }
            }
        }
    }
}

private fun ownerTabIcon(tab: OwnerTab): ImageVector = when (tab) {
    OwnerTab.DASHBOARD -> Icons.Default.Dashboard
    OwnerTab.CUSTOMERS -> Icons.Default.Group
    OwnerTab.EMPLOYEES -> Icons.Default.Badge
    OwnerTab.DRIVERS -> Icons.Default.TwoWheeler
    OwnerTab.ORDERS -> Icons.Default.LocalShipping
    OwnerTab.PERMISSIONS -> Icons.Default.Security
    OwnerTab.SETTINGS -> Icons.Default.Settings
}

@Composable
private fun OwnerTabContent(
    selectedTab: OwnerTab,
    settings: OfficeSettings,
    customers: List<CustomerProfile>,
    employees: List<EmployeeProfile>,
    drivers: List<DriverProfile>,
    orders: List<DeliveryOrder>,
    mapState: MapRouteState,
    searchSuggestions: Pair<MapPickMode, List<NominatimPlace>>?,
    onSelectTab: (OwnerTab) -> Unit,
    onMapModeChange: (MapPickMode) -> Unit,
    onFromTextChange: (String) -> Unit,
    onToTextChange: (String) -> Unit,
    onSearchPlace: (MapPickMode) -> Unit,
    onSelectSuggestion: (MapPickMode, NominatimPlace) -> Unit,
    onDismissSuggestions: () -> Unit,
    onMapTap: (Double, Double) -> Unit,
    onGpsCoords: (Double, Double) -> Unit,
    onManualDistanceChange: (Double) -> Unit,
    onShowMessage: (String) -> Unit,
    onAddCustomer: (String, String, String, String, String, () -> Unit) -> Unit,
    onDeleteCustomer: (String) -> Unit,
    onAddEmployee: (String, String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onToggleEmployeeActive: (EmployeeProfile) -> Unit,
    onDeleteEmployee: (String) -> Unit,
    onAddDriver: (String, String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onToggleDriverActive: (DriverProfile) -> Unit,
    onDeleteDriver: (String) -> Unit,
    onAddOrderAsOwner: (String, String, String, Double, () -> Unit) -> Unit,
    onAssignOrderParties: (String, String, String) -> Unit,
    onUpdateOrderStatus: (String, String, String) -> Unit,
    onDeleteOrder: (String) -> Unit,
    onSaveEmployeeDefaults: (EmployeePermissions, Boolean) -> Unit,
    onSaveDriverDefaults: (DriverPermissions, Boolean) -> Unit,
    onSaveCustomerDefaults: (CustomerPermissions, Boolean) -> Unit,
    onOpenPermissionModal: (PermissionModalTarget) -> Unit,
    onOpenIdPreview: (NationalIdPreviewTarget) -> Unit,
    onUpdateLogo: (String) -> Unit,
    onSaveSettings: (Double, Double, String, String, String) -> Unit,
    onBuildExportJson: () -> String,
    onSeedDemo: () -> Unit,
    onWipeAllData: () -> Unit
) {
    when (selectedTab) {
        OwnerTab.DASHBOARD -> DashboardOverviewTab(
            customers = customers,
            drivers = drivers,
            orders = orders,
            onSelectTab = onSelectTab,
            onShowMessage = onShowMessage
        )
        OwnerTab.CUSTOMERS -> CustomersManagementTab(
            settings = settings,
            customers = customers,
            orders = orders,
            onAddCustomer = onAddCustomer,
            onDeleteCustomer = onDeleteCustomer,
            onOpenPermissionModal = onOpenPermissionModal,
            onOpenIdPreview = onOpenIdPreview
        )
        OwnerTab.EMPLOYEES -> EmployeesManagementTab(
            settings = settings,
            employees = employees,
            onAddEmployee = onAddEmployee,
            onToggleEmployeeActive = onToggleEmployeeActive,
            onDeleteEmployee = onDeleteEmployee,
            onOpenPermissionModal = onOpenPermissionModal,
            onOpenIdPreview = onOpenIdPreview
        )
        OwnerTab.DRIVERS -> DriversManagementTab(
            settings = settings,
            drivers = drivers,
            onAddDriver = onAddDriver,
            onToggleDriverActive = onToggleDriverActive,
            onDeleteDriver = onDeleteDriver,
            onOpenPermissionModal = onOpenPermissionModal,
            onOpenIdPreview = onOpenIdPreview
        )
        OwnerTab.ORDERS -> OrdersManagementTab(
            settings = settings,
            employees = employees,
            drivers = drivers,
            orders = orders,
            mapState = mapState,
            searchSuggestions = searchSuggestions,
            onMapModeChange = onMapModeChange,
            onFromTextChange = onFromTextChange,
            onToTextChange = onToTextChange,
            onSearchPlace = onSearchPlace,
            onSelectSuggestion = onSelectSuggestion,
            onDismissSuggestions = onDismissSuggestions,
            onMapTap = onMapTap,
            onGpsCoords = onGpsCoords,
            onManualDistanceChange = onManualDistanceChange,
            onShowMessage = onShowMessage,
            onAddOrder = onAddOrderAsOwner,
            onAssignParties = onAssignOrderParties,
            onUpdateOrderStatus = onUpdateOrderStatus,
            onDeleteOrder = onDeleteOrder
        )
        OwnerTab.PERMISSIONS -> PermissionsManagementTab(
            settings = settings,
            customers = customers,
            employees = employees,
            drivers = drivers,
            onSaveEmployeeDefaults = onSaveEmployeeDefaults,
            onSaveDriverDefaults = onSaveDriverDefaults,
            onSaveCustomerDefaults = onSaveCustomerDefaults,
            onOpenPermissionModal = onOpenPermissionModal
        )
        OwnerTab.SETTINGS -> SettingsAndLogoTab(
            settings = settings,
            onUpdateLogo = onUpdateLogo,
            onSaveSettings = onSaveSettings,
            onBuildExportJson = onBuildExportJson,
            onSeedDemo = onSeedDemo,
            onWipeAllData = onWipeAllData,
            onShowMessage = onShowMessage
        )
    }
}

@Composable
private fun DashboardOverviewTab(
    customers: List<CustomerProfile>,
    drivers: List<DriverProfile>,
    orders: List<DeliveryOrder>,
    onSelectTab: (OwnerTab) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val validOrders = remember(orders) { orders.filter { it.status != "cancelled" && it.status != "rejected" } }
    val driverTotals = remember(validOrders) { validOrders.sumOf { it.driverShare } }
    val employeeTotals = remember(validOrders) { validOrders.sumOf { it.employeeShare } }
    val ownerTotals = remember(validOrders) { validOrders.sumOf { it.ownerShare } }
    val activeDrivers = remember(drivers) { drivers.filter { it.activeAccount } }

    var showBroadcastDialog by remember { mutableStateOf(false) }

    if (showBroadcastDialog) {
        AlertDialog(
            onDismissRequest = { showBroadcastDialog = false },
            title = { Text("إرسال طلب متاح للسائقين عبر واتساب") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("اختر السائق النشط لإرسال إشعار الطلب إليه عبر واتساب:", style = MaterialTheme.typography.bodySmall)
                    val broadcastMsg = "🚨 *إشعار رحلة متاحة من مكتب عاطف وهبة*\nيوجد طلب توصيل جديد قيد التجهيز، يرجى التواصل أو قبول الطلب من بوابة السائقين."
                    activeDrivers.forEach { d ->
                        Button(
                            onClick = { DeliveryUtils.openWhatsApp(context, d.phone, broadcastMsg) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("🛵 ${d.name} (${d.car.ifBlank { "عادي" }})") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBroadcastDialog = false }) { Text("إغلاق") } }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiStatCard(label = "الطلبات النشطة", value = validOrders.size.toString(), accent = SkyPrimary, modifier = Modifier.weight(1f))
            KpiStatCard(label = "العملاء المسجلون", value = customers.size.toString(), accent = IndigoAccent, modifier = Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiStatCard(label = "حصة السائقين (50%)", value = "${DeliveryUtils.formatMoney(driverTotals)} ج", accent = EmeraldOk, modifier = Modifier.weight(1f))
            KpiStatCard(label = "حصة الموظفين (25%)", value = "${DeliveryUtils.formatMoney(employeeTotals)} ج", accent = AmberWarn, modifier = Modifier.weight(1f))
        }
        KpiStatCard(label = "صافي أرباح المالك والإدارة (25%)", value = "${DeliveryUtils.formatMoney(ownerTotals)} ج.م", accent = SkyPrimary, modifier = Modifier.fillMaxWidth())

        GradientCard {
            Text("⚡ إجراءات سريعة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    if (activeDrivers.isEmpty()) {
                        onShowMessage("لا يوجد سائقون نشطون لإرسال الطلب لهم")
                    } else if (activeDrivers.size == 1) {
                        val msg = "🚨 *إشعار رحلة متاحة من مكتب عاطف وهبة*\nيوجد طلب توصيل جديد، يرجى الدخول لقبول الطلب."
                        DeliveryUtils.openWhatsApp(context, activeDrivers.first().phone, msg)
                    } else {
                        showBroadcastDialog = true
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
            ) {
                Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("📢 إرسال طلب سريع لجميع السائقين النشطين (${activeDrivers.size})", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onSelectTab(OwnerTab.ORDERS) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("إدارة الطلبات") }
                OutlinedButton(onClick = { onSelectTab(OwnerTab.PERMISSIONS) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("الصلاحيات") }
                OutlinedButton(onClick = { onSelectTab(OwnerTab.SETTINGS) }, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("الشعار") }
            }
        }
    }
}

@Composable
private fun KpiStatCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(SoftSlate)
            .border(1.dp, BorderLine, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextMuted)
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = accent)
    }
}
