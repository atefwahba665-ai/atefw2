package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.DeliveryOrder
import com.example.data.model.DriverProfile
import com.example.data.model.EmployeeProfile
import com.example.data.model.MapPickMode
import com.example.data.model.MapRouteState
import com.example.data.model.OfficeSettings
import com.example.data.remote.NominatimPlace
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientCard
import com.example.ui.components.IdCardPhotoPickerSection
import com.example.ui.components.InteractiveMapPicker
import com.example.ui.components.NationalIdPreviewDialog
import com.example.ui.components.OfficeTextField
import com.example.ui.components.PhotoPickerButton
import com.example.ui.components.StandalonePortalTopBar
import com.example.ui.components.StatusPill
import com.example.ui.components.UserAvatar
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralBad
import com.example.ui.theme.DeepCardAlt
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.TextMuted
import com.example.util.DeliveryUtils

@Composable
fun EmployeePortalScreen(
    loggedInEmployee: EmployeeProfile?,
    employees: List<EmployeeProfile>,
    settings: OfficeSettings,
    drivers: List<DriverProfile>,
    orders: List<DeliveryOrder>,
    mapState: MapRouteState,
    searchSuggestions: Pair<MapPickMode, List<NominatimPlace>>?,
    lastDispatchedOrder: DeliveryOrder?,
    onBackToGateway: () -> Unit,
    onRegisterEmployee: (
        name: String,
        phone: String,
        address: String,
        notes: String,
        pin: String,
        photoBase64: String,
        idFrontBase64: String,
        idBackBase64: String
    ) -> Unit,
    onLoginEmployee: (phoneOrId: String, pin: String) -> Unit,
    onLogoutEmployee: () -> Unit,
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
    onSubmitOrder: (custName: String, custPhone: String, driverId: String, offer: Double) -> Unit,
    onCancelOwnOrder: (DeliveryOrder) -> Unit
) {
    BackHandler {
        if (loggedInEmployee != null) onLogoutEmployee() else onBackToGateway()
    }

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        StandalonePortalTopBar(
            title = "بوابة الموظفين المستقلة",
            subtitle = if (loggedInEmployee != null) "موظف: ${loggedInEmployee.name}" else "تسجيل حساب موظف بالبطاقة الشخصية أو تسجيل الدخول",
            logoBase64 = settings.appLogoBase64,
            onBack = { if (loggedInEmployee != null) onLogoutEmployee() else onBackToGateway() },
            showLogout = loggedInEmployee != null,
            onLogout = onLogoutEmployee
        )

        if (loggedInEmployee == null) {
            var authTab by remember { mutableIntStateOf(0) }
            TabRow(selectedTabIndex = authTab, containerColor = DeepCardAlt, contentColor = SkyPrimary) {
                Tab(selected = authTab == 0, onClick = { authTab = 0 }, text = { Text("دخول موظف") })
                Tab(selected = authTab == 1, onClick = { authTab = 1 }, text = { Text("تسجيل موظف جديد") })
            }

            if (authTab == 0) {
                var phoneOrSelection by remember { mutableStateOf("") }
                var pin by remember { mutableStateOf("") }
                var dropdownOpen by remember { mutableStateOf(false) }
                val activeEmployees = remember(employees) { employees.filter { it.activeAccount } }

                GradientCard {
                    Text("🔑 تسجيل دخول الموظف", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OfficeTextField(
                            value = phoneOrSelection,
                            onValueChange = { phoneOrSelection = it },
                            label = "رقم الهاتف المحمول",
                            placeholder = "01xxxxxxxxx",
                            keyboardType = KeyboardType.Phone,
                            testTag = "emp_login_phone"
                        )
                        if (activeEmployees.isNotEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { dropdownOpen = true },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("أو اختر من الموظفين المسجلين (${activeEmployees.size})")
                                }
                                DropdownMenu(expanded = dropdownOpen, onDismissRequest = { dropdownOpen = false }) {
                                    activeEmployees.forEach { emp ->
                                        DropdownMenuItem(
                                            text = { Text("${emp.name} (${emp.phone})") },
                                            onClick = {
                                                phoneOrSelection = emp.phone
                                                dropdownOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        OfficeTextField(
                            value = pin,
                            onValueChange = { pin = it },
                            label = "رمز الدخول (إن وُجد)",
                            isPassword = true,
                            testTag = "emp_login_pin"
                        )
                        Button(
                            onClick = { onLoginEmployee(phoneOrSelection, pin) },
                            colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("emp_login_button")
                        ) {
                            Text("دخول إلى بوابة الموظف", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                var name by remember { mutableStateOf("") }
                var phone by remember { mutableStateOf("") }
                var address by remember { mutableStateOf("") }
                var notes by remember { mutableStateOf("") }
                var pin by remember { mutableStateOf("") }
                var photoBase64 by remember { mutableStateOf("") }
                var idFront by remember { mutableStateOf("") }
                var idBack by remember { mutableStateOf("") }

                GradientCard {
                    Text("📝 تسجيل موظف جديد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OfficeTextField(value = name, onValueChange = { name = it }, label = "الاسم الكامل للموظف", testTag = "emp_reg_name")
                        OfficeTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = "رقم الهاتف المحمول",
                            placeholder = "01xxxxxxxxx",
                            keyboardType = KeyboardType.Phone,
                            testTag = "emp_reg_phone"
                        )
                        OfficeTextField(value = address, onValueChange = { address = it }, label = "العنوان بالتفصيل")
                        OfficeTextField(value = notes, onValueChange = { notes = it }, label = "ملاحظات / التخصص")
                        OfficeTextField(value = pin, onValueChange = { pin = it }, label = "رمز الدخول (اختياري)", isPassword = true)
                        PhotoPickerButton(label = "الصورة الشخصية", hasPhoto = photoBase64.isNotBlank()) { photoBase64 = it }
                        IdCardPhotoPickerSection(
                            frontBase64 = idFront,
                            backBase64 = idBack,
                            onFrontPicked = { idFront = it },
                            onBackPicked = { idBack = it }
                        )
                        Button(
                            onClick = { onRegisterEmployee(name, phone, address, notes, pin, photoBase64, idFront, idBack) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("emp_register_button")
                        ) {
                            Text("تسجيل الموظف والدخول", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            return@Column
        }

        val employee = loggedInEmployee
        val perms = remember(employee, settings) { employee.resolvedPerms(settings.resolvedEmpDefaults()) }
        val activeDrivers = remember(drivers) { drivers.filter { it.activeAccount } }
        val myOrders = remember(orders, employee.id) { orders.filter { it.employeeId == employee.id } }
        val totalCommission = remember(myOrders) {
            myOrders.filter { it.status != "cancelled" && it.status != "rejected" }.sumOf { it.employeeShare }
        }

        var showIdDialog by remember { mutableStateOf(false) }
        if (showIdDialog) {
            NationalIdPreviewDialog(
                personName = employee.name,
                phone = employee.phone,
                frontBase64 = employee.idFrontBase64,
                backBase64 = employee.idBackBase64,
                onDismiss = { showIdDialog = false }
            )
        }

        var custName by remember { mutableStateOf("") }
        var custPhone by remember { mutableStateOf("") }
        var selectedDriverId by remember { mutableStateOf("") }
        var driverDropdownOpen by remember { mutableStateOf(false) }
        var offerText by remember { mutableStateOf("") }

        GradientCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    UserAvatar(photoBase64 = employee.photoBase64, fallbackLogoBase64 = settings.appLogoBase64, size = 60.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("أهلاً بك يا ${employee.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("الهاتف: ${employee.phone}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        if (employee.address.isNotBlank()) {
                            Text("العنوان: ${employee.address}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                    }
                }
                if (perms.canViewCommission) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("إجمالي عمولتك (25%)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text("${DeliveryUtils.formatMoney(totalCommission)} ج.م", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = EmeraldOk)
                    }
                }
            }
            if (employee.hasNationalId) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { showIdDialog = true }, modifier = Modifier.heightIn(min = 42.dp)) {
                    Text("عرض البطاقة الشخصية المرفقة ✓")
                }
            }
        }

        if (perms.canCreateOrder) {
            GradientCard {
                Text("➕ تسجيل طلب توصيل جديد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                OfficeTextField(value = custName, onValueChange = { custName = it }, label = "اسم العميل", testTag = "emp_cust_name")
                Spacer(Modifier.height(8.dp))
                OfficeTextField(value = custPhone, onValueChange = { custPhone = it }, label = "هاتف العميل", keyboardType = KeyboardType.Phone, testTag = "emp_cust_phone")
                Spacer(Modifier.height(8.dp))

                Box(modifier = Modifier.fillMaxWidth()) {
                    val selectedDrvName = activeDrivers.find { it.id == selectedDriverId }?.let { "${it.name} (${it.car.ifBlank { "عادي" }})" }
                        ?: "إتاحة لجميع السائقين النشطين"
                    OutlinedButton(
                        onClick = { driverDropdownOpen = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Text("السائق: $selectedDrvName", modifier = Modifier.weight(1f))
                    }
                    DropdownMenu(expanded = driverDropdownOpen, onDismissRequest = { driverDropdownOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("إتاحة لجميع السائقين النشطين") },
                            onClick = { selectedDriverId = ""; driverDropdownOpen = false }
                        )
                        activeDrivers.forEach { d ->
                            DropdownMenuItem(
                                text = { Text("${d.name} (${d.car.ifBlank { "عادي" }})") },
                                onClick = { selectedDriverId = d.id; driverDropdownOpen = false }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                InteractiveMapPicker(
                    mapState = mapState,
                    settings = settings,
                    searchSuggestions = searchSuggestions,
                    showCommissionSplit = perms.canViewCommission,
                    onModeChange = onMapModeChange,
                    onFromTextChange = onFromTextChange,
                    onToTextChange = onToTextChange,
                    onSearchPlace = onSearchPlace,
                    onSelectSuggestion = onSelectSuggestion,
                    onDismissSuggestions = onDismissSuggestions,
                    onMapTap = onMapTap,
                    onGpsCoords = onGpsCoords,
                    onManualDistanceChange = onManualDistanceChange,
                    onPermissionDeniedMessage = onShowMessage
                )

                Spacer(Modifier.height(10.dp))
                OfficeTextField(
                    value = offerText,
                    onValueChange = { offerText = it },
                    label = "عرض السعر / المفاوضة (جنيه)",
                    placeholder = "اختياري",
                    keyboardType = KeyboardType.Decimal
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { onSubmitOrder(custName, custPhone, selectedDriverId, offerText.toDoubleOrNull() ?: 0.0) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("emp_submit_order_button")
                ) {
                    Text("🚀 تسجيل الطلب", fontWeight = FontWeight.Bold)
                }

                if (lastDispatchedOrder != null) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = EmeraldOk.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth().border(1.dp, EmeraldOk, RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("✅ تم حفظ الطلب #${lastDispatchedOrder.orderNumber} بنجاح", color = EmeraldOk, fontWeight = FontWeight.Bold)
                            if (perms.canDispatchWa) {
                                Button(
                                    onClick = {
                                        DeliveryUtils.openWhatsApp(
                                            context,
                                            settings.ownerPhone,
                                            DeliveryUtils.buildOrderDispatchMessage(lastDispatchedOrder, "owner")
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberWarn),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("📲 إرسال للمالك واتساب", color = MaterialTheme.colorScheme.background, fontWeight = FontWeight.Bold)
                                }
                                val targetDrivers = if (lastDispatchedOrder.driverId.isNotBlank()) {
                                    activeDrivers.filter { it.id == lastDispatchedOrder.driverId }
                                } else {
                                    activeDrivers
                                }
                                targetDrivers.forEach { d ->
                                    Button(
                                        onClick = {
                                            DeliveryUtils.openWhatsApp(
                                                context,
                                                d.phone,
                                                DeliveryUtils.buildOrderDispatchMessage(lastDispatchedOrder, "driver")
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("🛵 إرسال للسائق (${d.name})")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (!perms.hasAnyPermission()) {
            GradientCard(borderColor = AmberWarn) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = AmberWarn)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "حسابك مسجل بدون صلاحيات حالياً — يتم تفعيل الصلاحيات من خلال المالك فقط.",
                        color = AmberWarn,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            GradientCard(borderColor = AmberWarn) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = AmberWarn)
                    Spacer(Modifier.width(8.dp))
                    Text("صلاحية إنشاء الطلبات غير مفعلة لحسابك من الإدارة.", color = AmberWarn, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (perms.hasAnyPermission()) {
            Text("طلبات التوصيل الخاصة بك (${myOrders.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (!perms.hasAnyPermission()) {
            // Waiting for Owner to grant permissions
        } else if (myOrders.isEmpty()) {
            EmptyStateCard(Icons.Default.LocalShipping, "لا توجد طلبات مسجلة عبرك", "ستظهر جميع طلبات التوصيل التي تسجلها هنا")
        } else {
            myOrders.forEach { o ->
                val drv = drivers.find { it.id == o.driverId }
                GradientCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("#${o.orderNumber} - ${o.customerName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        StatusPill(text = DeliveryUtils.statusArabicLabel(o.status), color = SkyPrimary)
                    }
                    if (perms.canViewCustomers && o.customerPhone.isNotBlank()) {
                        Text("📞 ${o.customerPhone}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    Text("السائق: ${drv?.name ?: "متاح للسائقين"}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    Text("${o.fromLocation} ⟵ ${o.toLocation} (${o.distanceKm} كم)", style = MaterialTheme.typography.bodySmall)
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("الإجمالي: ${DeliveryUtils.formatMoney(o.total)} ج.م", style = MaterialTheme.typography.bodySmall)
                        if (perms.canViewCommission) {
                            Text("حصتك (25%): ${DeliveryUtils.formatMoney(o.employeeShare)} ج.م", color = EmeraldOk, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text("الحالة: ${o.negotiationStatus}", style = MaterialTheme.typography.labelSmall, color = AmberWarn)

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (perms.canDispatchWa) {
                            Button(
                                onClick = {
                                    DeliveryUtils.openWhatsApp(context, settings.ownerPhone, DeliveryUtils.buildOrderDispatchMessage(o, "owner"))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AmberWarn),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) { Text("📲 للمالك", color = MaterialTheme.colorScheme.background, style = MaterialTheme.typography.labelMedium) }
                            if (drv != null) {
                                OutlinedButton(
                                    onClick = {
                                        DeliveryUtils.openWhatsApp(context, drv.phone, DeliveryUtils.buildOrderDispatchMessage(o, "driver"))
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                                ) { Text("🛵 للسائق", style = MaterialTheme.typography.labelMedium) }
                            }
                        }
                        if (perms.canCancelOwnOrder && o.status == "pending") {
                            Button(
                                onClick = { onCancelOwnOrder(o) },
                                colors = ButtonDefaults.buttonColors(containerColor = CoralBad),
                                modifier = Modifier.heightIn(min = 44.dp)
                            ) { Text("إلغاء", style = MaterialTheme.typography.labelMedium) }
                        }
                    }
                }
            }
        }
    }
}
