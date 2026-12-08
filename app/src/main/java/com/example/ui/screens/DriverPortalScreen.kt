package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.model.OfficeSettings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GradientCard
import com.example.ui.components.IdCardPhotoPickerSection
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
fun DriverPortalScreen(
    loggedInDriver: DriverProfile?,
    drivers: List<DriverProfile>,
    settings: OfficeSettings,
    orders: List<DeliveryOrder>,
    onBackToGateway: () -> Unit,
    onRegisterDriver: (
        name: String,
        phone: String,
        car: String,
        address: String,
        pin: String,
        photoBase64: String,
        idFrontBase64: String,
        idBackBase64: String
    ) -> Unit,
    onLoginDriver: (phoneOrId: String, pin: String) -> Unit,
    onLogoutDriver: () -> Unit,
    onAcceptOrder: (DeliveryOrder) -> Unit,
    onRejectOrder: (DeliveryOrder) -> Unit,
    onDeliverOrder: (DeliveryOrder) -> Unit
) {
    BackHandler {
        if (loggedInDriver != null) onLogoutDriver() else onBackToGateway()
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
            title = "بوابة السائقين المستقلة",
            subtitle = if (loggedInDriver != null) "كابتن: ${loggedInDriver.name}" else "تسجيل حساب سائق بالبطاقة والوسيلة أو تسجيل الدخول",
            logoBase64 = settings.appLogoBase64,
            onBack = { if (loggedInDriver != null) onLogoutDriver() else onBackToGateway() },
            showLogout = loggedInDriver != null,
            onLogout = onLogoutDriver
        )

        if (loggedInDriver == null) {
            var authTab by remember { mutableIntStateOf(0) }
            TabRow(selectedTabIndex = authTab, containerColor = DeepCardAlt, contentColor = AmberWarn) {
                Tab(selected = authTab == 0, onClick = { authTab = 0 }, text = { Text("دخول سائق") })
                Tab(selected = authTab == 1, onClick = { authTab = 1 }, text = { Text("تسجيل سائق جديد") })
            }

            if (authTab == 0) {
                var phoneOrSelection by remember { mutableStateOf("") }
                var pin by remember { mutableStateOf("") }
                var dropdownOpen by remember { mutableStateOf(false) }
                val activeDrivers = remember(drivers) { drivers.filter { it.activeAccount } }

                GradientCard {
                    Text("🔑 تسجيل دخول السائق", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OfficeTextField(
                            value = phoneOrSelection,
                            onValueChange = { phoneOrSelection = it },
                            label = "رقم الهاتف المحمول",
                            placeholder = "01xxxxxxxxx",
                            keyboardType = KeyboardType.Phone,
                            testTag = "drv_login_phone"
                        )
                        if (activeDrivers.isNotEmpty()) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { dropdownOpen = true },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                ) {
                                    Text("أو اختر من السائقين المسجلين (${activeDrivers.size})")
                                }
                                DropdownMenu(expanded = dropdownOpen, onDismissRequest = { dropdownOpen = false }) {
                                    activeDrivers.forEach { drv ->
                                        DropdownMenuItem(
                                            text = { Text("${drv.name} (${drv.phone})") },
                                            onClick = {
                                                phoneOrSelection = drv.phone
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
                            testTag = "drv_login_pin"
                        )
                        Button(
                            onClick = { onLoginDriver(phoneOrSelection, pin) },
                            colors = ButtonDefaults.buttonColors(containerColor = AmberWarn),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("drv_login_button")
                        ) {
                            Text("دخول إلى بوابة السائق", color = MaterialTheme.colorScheme.background, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                var name by remember { mutableStateOf("") }
                var phone by remember { mutableStateOf("") }
                var car by remember { mutableStateOf("") }
                var address by remember { mutableStateOf("") }
                var pin by remember { mutableStateOf("") }
                var photoBase64 by remember { mutableStateOf("") }
                var idFront by remember { mutableStateOf("") }
                var idBack by remember { mutableStateOf("") }

                GradientCard {
                    Text("📝 تسجيل سائق جديد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OfficeTextField(value = name, onValueChange = { name = it }, label = "الاسم الكامل للسائق", testTag = "drv_reg_name")
                        OfficeTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = "رقم الهاتف المحمول",
                            placeholder = "01xxxxxxxxx",
                            keyboardType = KeyboardType.Phone,
                            testTag = "drv_reg_phone"
                        )
                        OfficeTextField(value = car, onValueChange = { car = it }, label = "نوع الوسيلة / السيارة", placeholder = "مثال: موتوسيكل / سيارة ملاكي")
                        OfficeTextField(value = address, onValueChange = { address = it }, label = "العنوان بالتفصيل")
                        OfficeTextField(value = pin, onValueChange = { pin = it }, label = "رمز الدخول (اختياري)", isPassword = true)
                        PhotoPickerButton(label = "الصورة الشخصية", hasPhoto = photoBase64.isNotBlank()) { photoBase64 = it }
                        IdCardPhotoPickerSection(
                            frontBase64 = idFront,
                            backBase64 = idBack,
                            onFrontPicked = { idFront = it },
                            onBackPicked = { idBack = it }
                        )
                        Button(
                            onClick = { onRegisterDriver(name, phone, car, address, pin, photoBase64, idFront, idBack) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("drv_register_button")
                        ) {
                            Text("تسجيل السائق والدخول", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            return@Column
        }

        val driver = loggedInDriver
        val perms = remember(driver, settings) { driver.resolvedPerms(settings.resolvedDrvDefaults()) }
        val myOrders = remember(orders, driver.id) {
            orders.filter { it.driverId == driver.id || (it.source == "employee" && it.driverId.isBlank() && it.status == "pending") }
        }
        val totalEarnings = remember(myOrders, driver.id) {
            myOrders.filter { it.driverId == driver.id && it.status != "cancelled" && it.status != "rejected" }
                .sumOf { it.driverShare }
        }

        var showIdDialog by remember { mutableStateOf(false) }
        if (showIdDialog) {
            NationalIdPreviewDialog(
                personName = driver.name,
                phone = driver.phone,
                frontBase64 = driver.idFrontBase64,
                backBase64 = driver.idBackBase64,
                onDismiss = { showIdDialog = false }
            )
        }

        GradientCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    UserAvatar(photoBase64 = driver.photoBase64, fallbackLogoBase64 = settings.appLogoBase64, size = 60.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("أهلاً بك يا كابتن ${driver.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("الوسيلة: ${driver.car.ifBlank { "-" }} | ${driver.phone}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                }
                if (perms.canViewEarnings) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("حصتك (50%)", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text("${DeliveryUtils.formatMoney(totalEarnings)} ج.م", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = EmeraldOk)
                    }
                }
            }
            if (driver.hasNationalId) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { showIdDialog = true }, modifier = Modifier.heightIn(min = 42.dp)) {
                    Text("عرض البطاقة الشخصية المرفقة ✓")
                }
            }
        }

        if (!perms.hasAnyPermission()) {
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
            Text("رحلاتك والطلبات المتاحة (${myOrders.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            if (myOrders.isEmpty()) {
                EmptyStateCard(Icons.Default.TwoWheeler, "لا توجد رحلات متاحة حالياً", "ستظهر الطلبات المعينة لك أو المفتوحة للسائقين هنا")
            } else {
            myOrders.forEach { o ->
                GradientCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("#${o.orderNumber} - ${o.customerName}", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                        StatusPill(text = DeliveryUtils.statusArabicLabel(o.status), color = SkyPrimary)
                    }
                    if (perms.canSeeCustomerPhone && o.customerPhone.isNotBlank()) {
                        Text("📞 ${o.customerPhone}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    Text("${o.fromLocation} ⟵ ${o.toLocation}", style = MaterialTheme.typography.bodySmall)
                    Text("المسافة: ${o.distanceKm} كم", style = MaterialTheme.typography.bodySmall, color = SkyPrimary)

                    if (perms.canViewEarnings) {
                        Row(modifier = Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("الأجرة: ${DeliveryUtils.formatMoney(o.total)} ج.م", style = MaterialTheme.typography.bodySmall)
                            Text("حصتك (50%): ${DeliveryUtils.formatMoney(o.driverShare)} ج.م", color = EmeraldOk, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Text("الحالة: ${o.negotiationStatus}", style = MaterialTheme.typography.labelSmall, color = AmberWarn)

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (perms.canAcceptOrder && o.status == "pending") {
                            Button(
                                onClick = { onAcceptOrder(o) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) { Text("موافقة") }
                        }
                        if (perms.canRejectOrder && o.status == "pending") {
                            Button(
                                onClick = { onRejectOrder(o) },
                                colors = ButtonDefaults.buttonColors(containerColor = CoralBad),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) { Text("رفض") }
                        }
                        if (perms.canMarkDelivered && o.status == "accepted" && o.driverId == driver.id) {
                            Button(
                                onClick = { onDeliverOrder(o) },
                                colors = ButtonDefaults.buttonColors(containerColor = IndigoAccent),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
                            ) { Text("✅ تم التسليم") }
                        }
                        if (perms.canUseWhatsApp) {
                            OutlinedButton(
                                onClick = {
                                    DeliveryUtils.openWhatsApp(context, settings.ownerPhone, DeliveryUtils.buildOrderDispatchMessage(o, "owner"))
                                },
                                modifier = Modifier.heightIn(min = 44.dp)
                            ) { Text("💬 للمالك") }
                        }
                    }
                }
            }
        }
        }
    }
}
