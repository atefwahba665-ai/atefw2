package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import com.example.data.model.CustomerPermissions
import com.example.data.model.CustomerProfile
import com.example.data.model.DriverPermissions
import com.example.data.model.DriverProfile
import com.example.data.model.EmployeePermissions
import com.example.data.model.EmployeeProfile
import com.example.data.model.OfficeSettings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientCard
import com.example.ui.components.OfficeLogoAvatar
import com.example.ui.components.OfficeTextField
import com.example.ui.components.PermissionCheckRow
import com.example.ui.components.PermissionModalTarget
import com.example.ui.components.PhotoPickerButton
import com.example.ui.components.SearchBarRow
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.CoralBad
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.TextMuted
import com.example.util.DeliveryUtils

private enum class RoleFilter(val label: String) {
    ALL("الكل"),
    EMPLOYEE("الموظفون"),
    DRIVER("السائقون"),
    CUSTOMER("العملاء")
}

@Composable
fun PermissionsManagementTab(
    settings: OfficeSettings,
    customers: List<CustomerProfile>,
    employees: List<EmployeeProfile>,
    drivers: List<DriverProfile>,
    onSaveEmployeeDefaults: (EmployeePermissions, Boolean) -> Unit,
    onSaveDriverDefaults: (DriverPermissions, Boolean) -> Unit,
    onSaveCustomerDefaults: (CustomerPermissions, Boolean) -> Unit,
    onOpenPermissionModal: (PermissionModalTarget) -> Unit
) {
    var empDefaults by remember(settings.empDefaultPerms) { mutableStateOf(settings.resolvedEmpDefaults()) }
    var drvDefaults by remember(settings.drvDefaultPerms) { mutableStateOf(settings.resolvedDrvDefaults()) }
    var custDefaults by remember(settings.custDefaultPerms) { mutableStateOf(settings.resolvedCustDefaults()) }

    var roleFilter by remember { mutableStateOf(RoleFilter.ALL) }
    var search by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Default Employee Permissions
        GradientCard {
            Text("👔 الصلاحيات الافتراضية للموظفين", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PermissionCheckRow("إنشاء طلبات توصيل جديدة", empDefaults.canCreateOrder, { empDefaults = empDefaults.copy(canCreateOrder = it) })
                PermissionCheckRow("إرسال الطلبات عبر واتساب", empDefaults.canDispatchWa, { empDefaults = empDefaults.copy(canDispatchWa = it) })
                PermissionCheckRow("الاطلاع على العمولات (25%)", empDefaults.canViewCommission, { empDefaults = empDefaults.copy(canViewCommission = it) })
                PermissionCheckRow("رؤية أرقام هواتف العملاء", empDefaults.canViewCustomers, { empDefaults = empDefaults.copy(canViewCustomers = it) })
                PermissionCheckRow("إلغاء طلباته قيد الانتظار", empDefaults.canCancelOwnOrder, { empDefaults = empDefaults.copy(canCancelOwnOrder = it) })
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onSaveEmployeeDefaults(empDefaults, false) },
                    colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                ) { Text("حفظ الافتراضي") }
                Button(
                    onClick = { onSaveEmployeeDefaults(empDefaults, true) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                ) { Text("تطبيق على الجميع") }
            }
        }

        // Default Driver Permissions
        GradientCard {
            Text("🛵 الصلاحيات الافتراضية للسائقين", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PermissionCheckRow("الموافقة وقبول الطلبات", drvDefaults.canAcceptOrder, { drvDefaults = drvDefaults.copy(canAcceptOrder = it) })
                PermissionCheckRow("رفض الطلبات", drvDefaults.canRejectOrder, { drvDefaults = drvDefaults.copy(canRejectOrder = it) })
                PermissionCheckRow("تأكيد التسليم", drvDefaults.canMarkDelivered, { drvDefaults = drvDefaults.copy(canMarkDelivered = it) })
                PermissionCheckRow("رؤية الأجرة والحصة (50%)", drvDefaults.canViewEarnings, { drvDefaults = drvDefaults.copy(canViewEarnings = it) })
                PermissionCheckRow("رؤية رقم هاتف العميل", drvDefaults.canSeeCustomerPhone, { drvDefaults = drvDefaults.copy(canSeeCustomerPhone = it) })
                PermissionCheckRow("مراسلة واتساب", drvDefaults.canUseWhatsApp, { drvDefaults = drvDefaults.copy(canUseWhatsApp = it) })
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onSaveDriverDefaults(drvDefaults, false) },
                    colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                ) { Text("حفظ الافتراضي") }
                Button(
                    onClick = { onSaveDriverDefaults(drvDefaults, true) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                ) { Text("تطبيق على الجميع") }
            }
        }

        // Default Customer Permissions
        GradientCard {
            Text("👤 الصلاحيات الافتراضية للعملاء", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                PermissionCheckRow("إرسال طلبات توصيل جديدة", custDefaults.canPlaceOrder, { custDefaults = custDefaults.copy(canPlaceOrder = it) })
                PermissionCheckRow("مفاوضة واقتراح السعر", custDefaults.canNegotiatePrice, { custDefaults = custDefaults.copy(canNegotiatePrice = it) })
                PermissionCheckRow("استخدام الخريطة التفاعلية و GPS", custDefaults.canUseMap, { custDefaults = custDefaults.copy(canUseMap = it) })
                PermissionCheckRow("الاستعلام عن الطلبات السابقة", custDefaults.canViewHistory, { custDefaults = custDefaults.copy(canViewHistory = it) })
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onSaveCustomerDefaults(custDefaults, false) },
                    colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                ) { Text("حفظ الافتراضي") }
                Button(
                    onClick = { onSaveCustomerDefaults(custDefaults, true) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                    modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                ) { Text("تطبيق على الجميع") }
            }
        }

        // Individual Account Permissions
        Text("🔐 صلاحيات الحسابات الفردية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            RoleFilter.entries.forEach { rf ->
                FilterChip(
                    selected = roleFilter == rf,
                    onClick = { roleFilter = rf },
                    label = { Text(rf.label, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        SearchBarRow(query = search, onQueryChange = { search = it }, placeholder = "ابحث عن مستخدم لتعديل صلاحياته...")

        val q = search.trim().lowercase()
        val matchedEmps = if (roleFilter == RoleFilter.ALL || roleFilter == RoleFilter.EMPLOYEE) {
            employees.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.phone.contains(q) }
        } else emptyList()
        val matchedDrvs = if (roleFilter == RoleFilter.ALL || roleFilter == RoleFilter.DRIVER) {
            drivers.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.phone.contains(q) }
        } else emptyList()
        val matchedCusts = if (roleFilter == RoleFilter.ALL || roleFilter == RoleFilter.CUSTOMER) {
            customers.filter { q.isEmpty() || it.name.lowercase().contains(q) || it.phone.contains(q) }
        } else emptyList()

        if (matchedEmps.isEmpty() && matchedDrvs.isEmpty() && matchedCusts.isEmpty()) {
            EmptyStateCard(Icons.Default.Security, "لا توجد حسابات مطابقة", "أضف موظفين أو سائقين أو عملاء أولاً")
        } else {
            matchedEmps.forEach { e ->
                IndividualPermRow(
                    name = e.name,
                    roleLabel = "موظف",
                    phone = e.phone,
                    active = e.activeAccount,
                    onEdit = {
                        onOpenPermissionModal(
                            PermissionModalTarget.Employee(
                                id = e.id,
                                name = e.name,
                                active = e.activeAccount,
                                current = e.resolvedPerms(settings.resolvedEmpDefaults()),
                                roleDefault = settings.resolvedEmpDefaults()
                            )
                        )
                    }
                )
            }
            matchedDrvs.forEach { d ->
                IndividualPermRow(
                    name = d.name,
                    roleLabel = "سائق",
                    phone = d.phone,
                    active = d.activeAccount,
                    onEdit = {
                        onOpenPermissionModal(
                            PermissionModalTarget.Driver(
                                id = d.id,
                                name = d.name,
                                active = d.activeAccount,
                                current = d.resolvedPerms(settings.resolvedDrvDefaults()),
                                roleDefault = settings.resolvedDrvDefaults()
                            )
                        )
                    }
                )
            }
            matchedCusts.forEach { c ->
                IndividualPermRow(
                    name = c.name,
                    roleLabel = "عميل",
                    phone = c.phone,
                    active = c.activeAccount,
                    onEdit = {
                        onOpenPermissionModal(
                            PermissionModalTarget.Customer(
                                id = c.id,
                                name = c.name,
                                active = c.activeAccount,
                                current = c.resolvedPerms(settings.resolvedCustDefaults()),
                                roleDefault = settings.resolvedCustDefaults()
                            )
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun IndividualPermRow(
    name: String,
    roleLabel: String,
    phone: String,
    active: Boolean,
    onEdit: () -> Unit
) {
    GradientCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    StatusPill(text = roleLabel, color = IndigoAccent)
                }
                Text("📞 $phone", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(text = if (active) "نشط" else "موقوف", color = if (active) EmeraldOk else CoralBad)
                Button(
                    onClick = onEdit,
                    colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                    modifier = Modifier.heightIn(min = 42.dp)
                ) { Text("تعديل") }
            }
        }
    }
}

@Composable
fun SettingsAndLogoTab(
    settings: OfficeSettings,
    onUpdateLogo: (String) -> Unit,
    onSaveSettings: (Double, Double, String, String, String) -> Unit,
    onBuildExportJson: () -> String,
    onSeedDemo: () -> Unit,
    onWipeAllData: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var baseFare by remember(settings.baseFare) { mutableStateOf(settings.baseFare.toString()) }
    var perKmFare by remember(settings.perKmFare) { mutableStateOf(settings.perKmFare.toString()) }
    var ownerPhone by remember(settings.ownerPhone) { mutableStateOf(settings.ownerPhone) }
    var newOwnerUser by remember(settings.ownerUser) { mutableStateOf(settings.ownerUser) }
    var newOwnerPin by remember { mutableStateOf("") }
    var showWipeDialog by remember { mutableStateOf(false) }

    if (showWipeDialog) {
        AlertDialog(
            onDismissRequest = { showWipeDialog = false },
            title = { Text("تأكيد مسح البيانات", fontWeight = FontWeight.Bold, color = CoralBad) },
            text = { Text("سيتم حذف جميع العملاء والموظفين والسائقين والطلبات نهائياً وإعادة تسلسل الطلبات إلى #1. هل أنت متأكد؟") },
            confirmButton = {
                Button(
                    onClick = { onWipeAllData(); showWipeDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralBad)
                ) { Text("نعم، امسح الكل") }
            },
            dismissButton = {
                TextButton(onClick = { showWipeDialog = false }) { Text("إلغاء") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GradientCard {
            Text("🖼️ شعار التطبيق والمكتب", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                OfficeLogoAvatar(logoBase64 = settings.appLogoBase64, size = 72.dp)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    PhotoPickerButton(
                        label = "تغيير صورة الشعار",
                        hasPhoto = settings.appLogoBase64.isNotBlank(),
                        onImagePickedBase64 = onUpdateLogo
                    )
                    OutlinedButton(
                        onClick = { onUpdateLogo("") },
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) { Text("استعادة الشعار الافتراضي") }
                }
            }
        }

        GradientCard {
            Text("⚙️ التسعير وبيانات الإدارة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OfficeTextField(value = baseFare, onValueChange = { baseFare = it }, label = "فتح العداد (جنيه)", keyboardType = KeyboardType.Decimal)
                OfficeTextField(value = perKmFare, onValueChange = { perKmFare = it }, label = "سعر الكيلومتر (جنيه/كم)", keyboardType = KeyboardType.Decimal)
                OfficeTextField(value = ownerPhone, onValueChange = { ownerPhone = it }, label = "رقم واتساب المالك", keyboardType = KeyboardType.Phone)
                OfficeTextField(value = newOwnerUser, onValueChange = { newOwnerUser = it }, label = "اسم مستخدم الإدارة")
                OfficeTextField(value = newOwnerPin, onValueChange = { newOwnerPin = it }, label = "كلمة مرور جديدة (اختياري)", isPassword = true)
                Button(
                    onClick = {
                        val b = baseFare.toDoubleOrNull()
                        val k = perKmFare.toDoubleOrNull()
                        if (b == null || k == null || b < 0 || k < 0) {
                            onShowMessage("يرجى إدخال قيم تسعير صحيحة")
                        } else {
                            onSaveSettings(b, k, ownerPhone, newOwnerUser, newOwnerPin)
                            newOwnerPin = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("حفظ الإعدادات", fontWeight = FontWeight.Bold) }
            }
        }

        GradientCard {
            Text("🗄️ النسخ الاحتياطي وإدارة البيانات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { DeliveryUtils.shareJsonText(context, onBuildExportJson()) },
                    colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("📤 تصدير بيانات المكتب JSON") }
                OutlinedButton(
                    onClick = onSeedDemo,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("✨ تعبئة بيانات تجريبية", color = AmberWarn) }
                Button(
                    onClick = { showWipeDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralBad),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) { Text("🗑️ مسح جميع البيانات") }
            }
        }
    }
}
