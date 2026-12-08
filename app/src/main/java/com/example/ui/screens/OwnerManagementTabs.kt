package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomerProfile
import com.example.data.model.DeliveryOrder
import com.example.data.model.DriverProfile
import com.example.data.model.EmployeeProfile
import com.example.data.model.MapPickMode
import com.example.data.model.MapRouteState
import com.example.data.model.OfficeSettings
import com.example.data.remote.NominatimPlace
import com.example.ui.components.AccordionSection
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientCard
import com.example.ui.components.IdCardPhotoPickerSection
import com.example.ui.components.InteractiveMapPicker
import com.example.ui.components.OfficeTextField
import com.example.ui.components.PermissionModalTarget
import com.example.ui.components.PhotoPickerButton
import com.example.ui.components.SearchBarRow
import com.example.ui.components.StatusPill
import com.example.ui.components.UserAvatar
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralBad
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.TextMuted
import com.example.util.DeliveryUtils

@Composable
fun CustomersManagementTab(
    settings: OfficeSettings,
    customers: List<CustomerProfile>,
    orders: List<DeliveryOrder>,
    onAddCustomer: (String, String, String, String, String, () -> Unit) -> Unit,
    onDeleteCustomer: (String) -> Unit,
    onOpenPermissionModal: (PermissionModalTarget) -> Unit,
    onOpenIdPreview: (NationalIdPreviewTarget) -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var idFront by remember { mutableStateOf("") }
    var idBack by remember { mutableStateOf("") }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    if (pendingDeleteId != null) {
        ConfirmDeleteDialog(
            title = "حذف عميل",
            message = "هل تريد حذف هذا العميل نهائياً؟",
            onConfirm = { onDeleteCustomer(pendingDeleteId!!); pendingDeleteId = null },
            onDismiss = { pendingDeleteId = null }
        )
    }

    val filtered = remember(customers, search) {
        val q = search.trim().lowercase()
        customers.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.phone.contains(q) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AccordionSection(title = "➕ إضافة عميل جديد") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OfficeTextField(value = name, onValueChange = { name = it }, label = "اسم العميل")
                OfficeTextField(value = phone, onValueChange = { phone = it }, label = "رقم الهاتف المحمول", placeholder = "01xxxxxxxxx", keyboardType = KeyboardType.Phone)
                OfficeTextField(value = address, onValueChange = { address = it }, label = "العنوان")
                IdCardPhotoPickerSection(
                    frontBase64 = idFront,
                    backBase64 = idBack,
                    onFrontPicked = { idFront = it },
                    onBackPicked = { idBack = it }
                )
                Button(
                    onClick = {
                        onAddCustomer(name, phone, address, idFront, idBack) {
                            name = ""; phone = ""; address = ""; idFront = ""; idBack = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("حفظ العميل", fontWeight = FontWeight.Bold) }
            }
        }

        SearchBarRow(query = search, onQueryChange = { search = it }, placeholder = "ابحث عن عميل بالاسم أو الهاتف...")

        if (filtered.isEmpty()) {
            EmptyStateCard(Icons.Default.Group, "لا يوجد عملاء مطابقون", "أضف عميلاً جديداً أو استقبل تسجيلات العملاء")
        } else {
            filtered.forEach { c ->
                val count = orders.count { it.customerId == c.id || it.customerPhone == c.phone }
                GradientCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("📞 ${c.phone} | الطلبات: $count", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            if (c.address.isNotBlank()) Text("🏠 ${c.address}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            StatusPill(text = if (c.activeAccount) "مسموح" else "محظور", color = if (c.activeAccount) EmeraldOk else CoralBad)
                            StatusPill(text = if (c.hasNationalId) "بطاقة ✓" else "بدون بطاقة", color = if (c.hasNationalId) SkyPrimary else TextMuted)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (c.hasNationalId) {
                            OutlinedButton(
                                onClick = { onOpenIdPreview(NationalIdPreviewTarget(c.name, c.phone, c.idFrontBase64, c.idBackBase64)) },
                                modifier = Modifier.heightIn(min = 44.dp)
                            ) { Text("البطاقة") }
                        }
                        OutlinedButton(
                            onClick = {
                                onOpenPermissionModal(
                                    PermissionModalTarget.Customer(
                                        id = c.id,
                                        name = c.name,
                                        active = c.activeAccount,
                                        current = c.resolvedPerms(settings.resolvedCustDefaults()),
                                        roleDefault = settings.resolvedCustDefaults()
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("الصلاحيات")
                        }
                        Button(
                            onClick = { DeliveryUtils.openWhatsApp(context, c.phone, "مرحباً ${c.name}، معك مكتب عاطف وهبة.") },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) { Text("واتساب") }
                        IconButton(onClick = { pendingDeleteId = c.id }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف العميل", tint = CoralBad)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmployeesManagementTab(
    settings: OfficeSettings,
    employees: List<EmployeeProfile>,
    onAddEmployee: (String, String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onToggleEmployeeActive: (EmployeeProfile) -> Unit,
    onDeleteEmployee: (String) -> Unit,
    onOpenPermissionModal: (PermissionModalTarget) -> Unit,
    onOpenIdPreview: (NationalIdPreviewTarget) -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf("") }
    var idFront by remember { mutableStateOf("") }
    var idBack by remember { mutableStateOf("") }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    if (pendingDeleteId != null) {
        ConfirmDeleteDialog(
            title = "حذف موظف",
            message = "هل تريد حذف حساب هذا الموظف نهائياً؟",
            onConfirm = { onDeleteEmployee(pendingDeleteId!!); pendingDeleteId = null },
            onDismiss = { pendingDeleteId = null }
        )
    }

    val filtered = remember(employees, search) {
        val q = search.trim().lowercase()
        employees.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.phone.contains(q) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AccordionSection(title = "➕ إضافة موظف جديد") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OfficeTextField(value = name, onValueChange = { name = it }, label = "اسم الموظف")
                OfficeTextField(value = phone, onValueChange = { phone = it }, label = "رقم الهاتف المحمول", placeholder = "01xxxxxxxxx", keyboardType = KeyboardType.Phone)
                OfficeTextField(value = address, onValueChange = { address = it }, label = "العنوان")
                OfficeTextField(value = notes, onValueChange = { notes = it }, label = "ملاحظات")
                OfficeTextField(value = pin, onValueChange = { pin = it }, label = "رمز دخول خاص (اختياري)", isPassword = true)
                PhotoPickerButton(label = "صورة الموظف", hasPhoto = photoBase64.isNotBlank()) { photoBase64 = it }
                IdCardPhotoPickerSection(
                    frontBase64 = idFront,
                    backBase64 = idBack,
                    onFrontPicked = { idFront = it },
                    onBackPicked = { idBack = it }
                )
                Button(
                    onClick = {
                        onAddEmployee(name, phone, address, notes, pin, photoBase64, idFront, idBack) {
                            name = ""; phone = ""; address = ""; notes = ""; pin = ""; photoBase64 = ""; idFront = ""; idBack = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("حفظ الموظف", fontWeight = FontWeight.Bold) }
            }
        }

        SearchBarRow(query = search, onQueryChange = { search = it }, placeholder = "ابحث عن موظف...")

        if (filtered.isEmpty()) {
            EmptyStateCard(Icons.Default.Badge, "لا يوجد موظفون", "أضف موظفين لإدارة الطلبات والعمولات")
        } else {
            filtered.forEach { emp ->
                GradientCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(photoBase64 = emp.photoBase64, fallbackLogoBase64 = settings.appLogoBase64, size = 48.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(emp.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("📞 ${emp.phone}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            if (emp.notes.isNotBlank()) Text(emp.notes, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val hasPerms = emp.resolvedPerms(settings.resolvedEmpDefaults()).hasAnyPermission()
                            StatusPill(text = if (emp.activeAccount) "نشط" else "موقوف", color = if (emp.activeAccount) EmeraldOk else CoralBad)
                            StatusPill(text = if (hasPerms) "بصلاحيات ✓" else "بدون صلاحيات", color = if (hasPerms) SkyPrimary else AmberWarn)
                            StatusPill(text = if (emp.hasNationalId) "بطاقة ✓" else "بدون بطاقة", color = if (emp.hasNationalId) IndigoAccent else TextMuted)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (emp.hasNationalId) {
                            OutlinedButton(
                                onClick = { onOpenIdPreview(NationalIdPreviewTarget(emp.name, emp.phone, emp.idFrontBase64, emp.idBackBase64)) },
                                modifier = Modifier.heightIn(min = 44.dp)
                            ) { Text("البطاقة") }
                        }
                        OutlinedButton(onClick = { onToggleEmployeeActive(emp) }, modifier = Modifier.heightIn(min = 44.dp)) {
                            Text(if (emp.activeAccount) "إيقاف" else "تفعيل")
                        }
                        OutlinedButton(
                            onClick = {
                                onOpenPermissionModal(
                                    PermissionModalTarget.Employee(
                                        id = emp.id,
                                        name = emp.name,
                                        active = emp.activeAccount,
                                        current = emp.resolvedPerms(settings.resolvedEmpDefaults()),
                                        roleDefault = settings.resolvedEmpDefaults()
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                        ) { Text("الصلاحيات") }
                        Button(
                            onClick = { DeliveryUtils.openWhatsApp(context, emp.phone, "مرحباً ${emp.name}، إدارة مكتب عاطف وهبة.") },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) { Text("واتساب") }
                        IconButton(onClick = { pendingDeleteId = emp.id }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف الموظف", tint = CoralBad)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DriversManagementTab(
    settings: OfficeSettings,
    drivers: List<DriverProfile>,
    onAddDriver: (String, String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onToggleDriverActive: (DriverProfile) -> Unit,
    onDeleteDriver: (String) -> Unit,
    onOpenPermissionModal: (PermissionModalTarget) -> Unit,
    onOpenIdPreview: (NationalIdPreviewTarget) -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var car by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf("") }
    var idFront by remember { mutableStateOf("") }
    var idBack by remember { mutableStateOf("") }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    if (pendingDeleteId != null) {
        ConfirmDeleteDialog(
            title = "حذف سائق",
            message = "هل تريد حذف حساب هذا السائق نهائياً؟",
            onConfirm = { onDeleteDriver(pendingDeleteId!!); pendingDeleteId = null },
            onDismiss = { pendingDeleteId = null }
        )
    }

    val filtered = remember(drivers, search) {
        val q = search.trim().lowercase()
        drivers.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.phone.contains(q) || it.car.lowercase().contains(q) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AccordionSection(title = "➕ إضافة سائق جديد") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OfficeTextField(value = name, onValueChange = { name = it }, label = "اسم السائق")
                OfficeTextField(value = phone, onValueChange = { phone = it }, label = "رقم الهاتف المحمول", placeholder = "01xxxxxxxxx", keyboardType = KeyboardType.Phone)
                OfficeTextField(value = car, onValueChange = { car = it }, label = "الوسيلة / السيارة", placeholder = "مثال: موتوسيكل / سيارة ملاكي")
                OfficeTextField(value = address, onValueChange = { address = it }, label = "العنوان")
                OfficeTextField(value = pin, onValueChange = { pin = it }, label = "رمز دخول خاص (اختياري)", isPassword = true)
                PhotoPickerButton(label = "صورة السائق", hasPhoto = photoBase64.isNotBlank()) { photoBase64 = it }
                IdCardPhotoPickerSection(
                    frontBase64 = idFront,
                    backBase64 = idBack,
                    onFrontPicked = { idFront = it },
                    onBackPicked = { idBack = it }
                )
                Button(
                    onClick = {
                        onAddDriver(name, phone, car, address, pin, photoBase64, idFront, idBack) {
                            name = ""; phone = ""; car = ""; address = ""; pin = ""; photoBase64 = ""; idFront = ""; idBack = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("حفظ السائق", fontWeight = FontWeight.Bold) }
            }
        }

        SearchBarRow(query = search, onQueryChange = { search = it }, placeholder = "ابحث عن سائق بالاسم أو الوسيلة...")

        if (filtered.isEmpty()) {
            EmptyStateCard(Icons.Default.TwoWheeler, "لا يوجد سائقون", "أضف سائقين لتعيين الرحلات لهم")
        } else {
            filtered.forEach { drv ->
                GradientCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        UserAvatar(photoBase64 = drv.photoBase64, fallbackLogoBase64 = settings.appLogoBase64, size = 48.dp)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(drv.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("📞 ${drv.phone} | 🚗 ${drv.car.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val hasPerms = drv.resolvedPerms(settings.resolvedDrvDefaults()).hasAnyPermission()
                            StatusPill(text = if (drv.activeAccount) "نشط" else "موقوف", color = if (drv.activeAccount) EmeraldOk else CoralBad)
                            StatusPill(text = if (hasPerms) "بصلاحيات ✓" else "بدون صلاحيات", color = if (hasPerms) SkyPrimary else AmberWarn)
                            StatusPill(text = if (drv.hasNationalId) "بطاقة ✓" else "بدون بطاقة", color = if (drv.hasNationalId) IndigoAccent else TextMuted)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (drv.hasNationalId) {
                            OutlinedButton(
                                onClick = { onOpenIdPreview(NationalIdPreviewTarget(drv.name, drv.phone, drv.idFrontBase64, drv.idBackBase64)) },
                                modifier = Modifier.heightIn(min = 44.dp)
                            ) { Text("البطاقة") }
                        }
                        OutlinedButton(onClick = { onToggleDriverActive(drv) }, modifier = Modifier.heightIn(min = 44.dp)) {
                            Text(if (drv.activeAccount) "إيقاف" else "تفعيل")
                        }
                        OutlinedButton(
                            onClick = {
                                onOpenPermissionModal(
                                    PermissionModalTarget.Driver(
                                        id = drv.id,
                                        name = drv.name,
                                        active = drv.activeAccount,
                                        current = drv.resolvedPerms(settings.resolvedDrvDefaults()),
                                        roleDefault = settings.resolvedDrvDefaults()
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                        ) { Text("الصلاحيات") }
                        Button(
                            onClick = { DeliveryUtils.openWhatsApp(context, drv.phone, "مرحباً كابتن ${drv.name}، إدارة مكتب عاطف وهبة.") },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) { Text("واتساب") }
                        IconButton(onClick = { pendingDeleteId = drv.id }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف السائق", tint = CoralBad)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrdersManagementTab(
    settings: OfficeSettings,
    employees: List<EmployeeProfile>,
    drivers: List<DriverProfile>,
    orders: List<DeliveryOrder>,
    mapState: MapRouteState,
    searchSuggestions: Pair<MapPickMode, List<NominatimPlace>>?,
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
    onAddOrder: (employeeId: String, driverId: String, customerName: String, offer: Double, onDone: () -> Unit) -> Unit,
    onAssignParties: (orderId: String, employeeId: String, driverId: String) -> Unit,
    onUpdateOrderStatus: (orderId: String, status: String, negotiationStatus: String) -> Unit,
    onDeleteOrder: (String) -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var selectedEmpId by remember { mutableStateOf("") }
    var selectedDrvId by remember { mutableStateOf("") }
    var custName by remember { mutableStateOf("") }
    var offer by remember { mutableStateOf("") }
    var empMenuOpen by remember { mutableStateOf(false) }
    var drvMenuOpen by remember { mutableStateOf(false) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    if (pendingDeleteId != null) {
        ConfirmDeleteDialog(
            title = "حذف طلب",
            message = "هل تريد حذف هذا الطلب نهائياً؟",
            onConfirm = { onDeleteOrder(pendingDeleteId!!); pendingDeleteId = null },
            onDismiss = { pendingDeleteId = null }
        )
    }

    val activeEmps = remember(employees) { employees.filter { it.activeAccount } }
    val activeDrvs = remember(drivers) { drivers.filter { it.activeAccount } }
    val filteredOrders = remember(orders, search) {
        val q = search.trim().lowercase()
        orders.filter {
            q.isEmpty() ||
                it.customerName.lowercase().contains(q) ||
                it.fromLocation.lowercase().contains(q) ||
                it.toLocation.lowercase().contains(q) ||
                "#${it.orderNumber}".contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AccordionSection(title = "➕ إنشاء طلب توصيل من الإدارة") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OfficeTextField(value = custName, onValueChange = { custName = it }, label = "اسم العميل")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(onClick = { empMenuOpen = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text(activeEmps.find { it.id == selectedEmpId }?.name ?: "بدون موظف", maxLines = 1)
                        }
                        DropdownMenu(expanded = empMenuOpen, onDismissRequest = { empMenuOpen = false }) {
                            DropdownMenuItem(text = { Text("بدون موظف") }, onClick = { selectedEmpId = ""; empMenuOpen = false })
                            activeEmps.forEach { e ->
                                DropdownMenuItem(text = { Text(e.name) }, onClick = { selectedEmpId = e.id; empMenuOpen = false })
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        OutlinedButton(onClick = { drvMenuOpen = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text(activeDrvs.find { it.id == selectedDrvId }?.name ?: "متاح للجميع", maxLines = 1)
                        }
                        DropdownMenu(expanded = drvMenuOpen, onDismissRequest = { drvMenuOpen = false }) {
                            DropdownMenuItem(text = { Text("متاح للجميع") }, onClick = { selectedDrvId = ""; drvMenuOpen = false })
                            activeDrvs.forEach { d ->
                                DropdownMenuItem(text = { Text(d.name) }, onClick = { selectedDrvId = d.id; drvMenuOpen = false })
                            }
                        }
                    }
                }

                InteractiveMapPicker(
                    mapState = mapState,
                    settings = settings,
                    searchSuggestions = searchSuggestions,
                    showCommissionSplit = true,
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

                OfficeTextField(value = offer, onValueChange = { offer = it }, label = "عرض السعر / المفاوضة (جنيه)", keyboardType = KeyboardType.Decimal)
                Button(
                    onClick = {
                        onAddOrder(selectedEmpId, selectedDrvId, custName, offer.toDoubleOrNull() ?: 0.0) {
                            custName = ""; offer = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("🚀 نشر الطلب", fontWeight = FontWeight.Bold) }
            }
        }

        SearchBarRow(query = search, onQueryChange = { search = it }, placeholder = "ابحث برقم الطلب أو اسم العميل أو الوجهة...")

        if (filteredOrders.isEmpty()) {
            EmptyStateCard(Icons.Default.LocalShipping, "لا توجد طلبات مسجلة", "أنشئ طلباً من الإدارة أو استقبل طلبات العملاء")
        } else {
            filteredOrders.forEach { o ->
                val isTerminal = o.status == "delivered" || o.status == "cancelled"
                val assignedEmp = employees.find { it.id == o.employeeId }
                val assignedDrv = drivers.find { it.id == o.driverId }
                val sourceLabel = when (o.source) {
                    "customer" -> "عميل"
                    "employee" -> "موظف"
                    else -> "إدارة"
                }

                var inlineEmpOpen by remember(o.id) { mutableStateOf(false) }
                var inlineDrvOpen by remember(o.id) { mutableStateOf(false) }

                GradientCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("#${o.orderNumber} - ${o.customerName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(text = sourceLabel, color = IndigoAccent)
                            StatusPill(text = DeliveryUtils.statusArabicLabel(o.status), color = if (isTerminal) EmeraldOk else SkyPrimary)
                        }
                    }
                    if (o.customerPhone.isNotBlank()) Text("📞 ${o.customerPhone}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    Text("${o.fromLocation} ⟵ ${o.toLocation} (${o.distanceKm} كم)", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "الإجمالي: ${DeliveryUtils.formatMoney(o.total)} ج | سائق: ${DeliveryUtils.formatMoney(o.driverShare)} | موظف: ${DeliveryUtils.formatMoney(o.employeeShare)} | مالك: ${DeliveryUtils.formatMoney(o.ownerShare)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldOk
                    )
                    if (o.notes.isNotBlank()) Text("📝 ${o.notes}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text("التفاوض: ${o.negotiationStatus}", style = MaterialTheme.typography.labelSmall, color = AmberWarn)

                    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(onClick = { inlineEmpOpen = true }, enabled = !isTerminal, modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp)) {
                                Text("موظف: ${assignedEmp?.name ?: "-"}", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                            DropdownMenu(expanded = inlineEmpOpen, onDismissRequest = { inlineEmpOpen = false }) {
                                DropdownMenuItem(text = { Text("بدون") }, onClick = { onAssignParties(o.id, "", o.driverId); inlineEmpOpen = false })
                                activeEmps.forEach { e ->
                                    DropdownMenuItem(text = { Text(e.name) }, onClick = { onAssignParties(o.id, e.id, o.driverId); inlineEmpOpen = false })
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(onClick = { inlineDrvOpen = true }, enabled = !isTerminal, modifier = Modifier.fillMaxWidth().heightIn(min = 40.dp)) {
                                Text("سائق: ${assignedDrv?.name ?: "الكل"}", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                            DropdownMenu(expanded = inlineDrvOpen, onDismissRequest = { inlineDrvOpen = false }) {
                                DropdownMenuItem(text = { Text("متاح للكل") }, onClick = { onAssignParties(o.id, o.employeeId, ""); inlineDrvOpen = false })
                                activeDrvs.forEach { d ->
                                    DropdownMenuItem(text = { Text(d.name) }, onClick = { onAssignParties(o.id, o.employeeId, d.id); inlineDrvOpen = false })
                                }
                            }
                        }
                    }

                    if (isTerminal) {
                        Spacer(Modifier.height(6.dp))
                        StatusPill(text = "حالة نهائية مقفلة 🔒", color = TextMuted)
                    } else {
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { onUpdateOrderStatus(o.id, "accepted", "تم قبول السعر") },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                                modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                            ) { Text("قبول", style = MaterialTheme.typography.labelSmall) }
                            Button(
                                onClick = { onUpdateOrderStatus(o.id, "rejected", "تم رفض السعر") },
                                colors = ButtonDefaults.buttonColors(containerColor = AmberWarn),
                                modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                            ) { Text("رفض", color = MaterialTheme.colorScheme.background, style = MaterialTheme.typography.labelSmall) }
                            Button(
                                onClick = { onUpdateOrderStatus(o.id, "delivered", "تم التسليم") },
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                                modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                            ) { Text("تسليم", style = MaterialTheme.typography.labelSmall) }
                            Button(
                                onClick = { onUpdateOrderStatus(o.id, "cancelled", "ملغي من الإدارة") },
                                colors = ButtonDefaults.buttonColors(containerColor = CoralBad),
                                modifier = Modifier.weight(1f).heightIn(min = 40.dp)
                            ) { Text("إلغاء", style = MaterialTheme.typography.labelSmall) }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { DeliveryUtils.openWhatsApp(context, settings.ownerPhone, DeliveryUtils.buildOrderDispatchMessage(o, "owner")) },
                            modifier = Modifier.weight(1f).heightIn(min = 42.dp)
                        ) { Text("📲 للمالك", style = MaterialTheme.typography.labelSmall) }
                        if (assignedDrv != null) {
                            OutlinedButton(
                                onClick = { DeliveryUtils.openWhatsApp(context, assignedDrv.phone, DeliveryUtils.buildOrderDispatchMessage(o, "driver")) },
                                modifier = Modifier.weight(1f).heightIn(min = 42.dp)
                            ) { Text("🛵 للسائق", style = MaterialTheme.typography.labelSmall) }
                        }
                        IconButton(onClick = { pendingDeleteId = o.id }) {
                            Icon(Icons.Default.Delete, contentDescription = "حذف الطلب", tint = CoralBad)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = {
            Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = CoralBad)) { Text("حذف نهائي") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("إلغاء") } }
    )
}
