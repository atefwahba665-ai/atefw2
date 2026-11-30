package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import com.example.data.model.CustomerProfile
import com.example.data.model.DeliveryOrder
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
import com.example.ui.components.StandalonePortalTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderLine
import com.example.ui.theme.CoralBad
import com.example.ui.theme.DeepCardAlt
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.TextMuted
import com.example.util.DeliveryUtils

@Composable
fun CustomerPortalScreen(
    loggedInCustomer: CustomerProfile?,
    settings: OfficeSettings,
    orders: List<DeliveryOrder>,
    mapState: MapRouteState,
    searchSuggestions: Pair<MapPickMode, List<NominatimPlace>>?,
    lastCreatedOrder: DeliveryOrder?,
    onBackToGateway: () -> Unit,
    onRegisterCustomer: (name: String, phone: String, address: String, pin: String, idFront: String, idBack: String) -> Unit,
    onLoginCustomer: (phone: String, pin: String) -> Unit,
    onLogoutCustomer: () -> Unit,
    onUpdateCustomerIdPhotos: (customerId: String, idFront: String, idBack: String) -> Unit,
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
    onSubmitOrder: (customer: CustomerProfile, mFrom: String, mTo: String, mDist: Double, offer: Double, notes: String) -> Unit
) {
    BackHandler {
        if (loggedInCustomer != null) onLogoutCustomer() else onBackToGateway()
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
            title = "بوابة العملاء المستقلة",
            subtitle = if (loggedInCustomer != null) "مرحباً ${loggedInCustomer.name}" else "التسجيل بالبيانات والبطاقة الشخصية وطلب التوصيل",
            logoBase64 = settings.appLogoBase64,
            onBack = { if (loggedInCustomer != null) onLogoutCustomer() else onBackToGateway() },
            showLogout = loggedInCustomer != null,
            onLogout = onLogoutCustomer
        )

        if (loggedInCustomer == null) {
            var authTab by remember { mutableIntStateOf(0) }
            TabRow(selectedTabIndex = authTab, containerColor = DeepCardAlt, contentColor = EmeraldOk) {
                Tab(selected = authTab == 0, onClick = { authTab = 0 }, text = { Text("تسجيل عميل جديد") })
                Tab(selected = authTab == 1, onClick = { authTab = 1 }, text = { Text("دخول عميل مسجل") })
            }

            if (authTab == 0) {
                var regName by remember { mutableStateOf("") }
                var regPhone by remember { mutableStateOf("") }
                var regAddress by remember { mutableStateOf("") }
                var regPin by remember { mutableStateOf("") }
                var idFront by remember { mutableStateOf("") }
                var idBack by remember { mutableStateOf("") }

                GradientCard {
                    Text("📝 تسجيل حساب عميل جديد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OfficeTextField(
                            value = regName,
                            onValueChange = { regName = it },
                            label = "الاسم الكامل للعميل",
                            testTag = "cust_reg_name"
                        )
                        OfficeTextField(
                            value = regPhone,
                            onValueChange = { regPhone = it },
                            label = "رقم الهاتف المحمول",
                            placeholder = "01xxxxxxxxx",
                            keyboardType = KeyboardType.Phone,
                            testTag = "cust_reg_phone"
                        )
                        OfficeTextField(
                            value = regAddress,
                            onValueChange = { regAddress = it },
                            label = "العنوان بالتفصيل",
                            testTag = "cust_reg_address"
                        )
                        OfficeTextField(
                            value = regPin,
                            onValueChange = { regPin = it },
                            label = "رمز دخول شخصي (اختياري)",
                            isPassword = true,
                            testTag = "cust_reg_pin"
                        )
                        IdCardPhotoPickerSection(
                            frontBase64 = idFront,
                            backBase64 = idBack,
                            onFrontPicked = { idFront = it },
                            onBackPicked = { idBack = it }
                        )
                        Button(
                            onClick = { onRegisterCustomer(regName, regPhone, regAddress, regPin, idFront, idBack) },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("cust_register_button")
                        ) {
                            Text("تسجيل بيانات العميل والدخول", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                var loginPhone by remember { mutableStateOf("") }
                var loginPin by remember { mutableStateOf("") }

                GradientCard {
                    Text("🔑 دخول العميل برقم المحمول", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OfficeTextField(
                            value = loginPhone,
                            onValueChange = { loginPhone = it },
                            label = "رقم الهاتف المحمول",
                            placeholder = "01xxxxxxxxx",
                            keyboardType = KeyboardType.Phone,
                            testTag = "cust_login_phone"
                        )
                        OfficeTextField(
                            value = loginPin,
                            onValueChange = { loginPin = it },
                            label = "رمز الدخول (إن وُجد)",
                            isPassword = true,
                            testTag = "cust_login_pin"
                        )
                        Button(
                            onClick = { onLoginCustomer(loginPhone, loginPin) },
                            colors = ButtonDefaults.buttonColors(containerColor = SkyPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("cust_login_button")
                        ) {
                            Text("دخول إلى حسابي", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            val cp = remember(loggedInCustomer, settings) {
                loggedInCustomer.resolvedPerms(settings.resolvedCustDefaults())
            }
            var showIdDialog by remember { mutableStateOf(false) }
            if (showIdDialog) {
                NationalIdPreviewDialog(
                    personName = loggedInCustomer.name,
                    phone = loggedInCustomer.phone,
                    frontBase64 = loggedInCustomer.idFrontBase64,
                    backBase64 = loggedInCustomer.idBackBase64,
                    onDismiss = { showIdDialog = false }
                )
            }

            GradientCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(loggedInCustomer.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("📞 ${loggedInCustomer.phone}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        if (loggedInCustomer.address.isNotBlank()) {
                            Text("🏠 ${loggedInCustomer.address}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                    }
                    StatusPill(
                        text = if (loggedInCustomer.hasNationalId) "البطاقة موثقة ✓" else "البطاقة ناقصة",
                        color = if (loggedInCustomer.hasNationalId) EmeraldOk else CoralBad
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (loggedInCustomer.hasNationalId) {
                        OutlinedButton(
                            onClick = { showIdDialog = true },
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("عرض البطاقة")
                        }
                    }
                }
                if (!loggedInCustomer.hasNationalId) {
                    Spacer(Modifier.height(8.dp))
                    IdCardPhotoPickerSection(
                        frontBase64 = loggedInCustomer.idFrontBase64,
                        backBase64 = loggedInCustomer.idBackBase64,
                        onFrontPicked = { f -> onUpdateCustomerIdPhotos(loggedInCustomer.id, f, loggedInCustomer.idBackBase64) },
                        onBackPicked = { b -> onUpdateCustomerIdPhotos(loggedInCustomer.id, loggedInCustomer.idFrontBase64, b) }
                    )
                }
            }

            if (!cp.canPlaceOrder || !loggedInCustomer.activeAccount) {
                GradientCard(borderColor = CoralBad) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = CoralBad)
                        Spacer(Modifier.width(8.dp))
                        Text("تم إيقاف صلاحية إرسال الطلبات لهذا الحساب من الإدارة.", color = CoralBad, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                var manualFrom by remember { mutableStateOf("") }
                var manualTo by remember { mutableStateOf("") }
                var manualDist by remember { mutableStateOf("0") }
                var offer by remember { mutableStateOf("") }
                var notes by remember { mutableStateOf("") }

                GradientCard {
                    Text("📦 طلب توصيل جديد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (cp.canUseMap) {
                            InteractiveMapPicker(
                                mapState = mapState,
                                settings = settings,
                                searchSuggestions = searchSuggestions,
                                showCommissionSplit = false,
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
                        } else {
                            OfficeTextField(value = manualFrom, onValueChange = { manualFrom = it }, label = "من (منطقة الانطلاق)")
                            OfficeTextField(value = manualTo, onValueChange = { manualTo = it }, label = "إلى (منطقة الوصول)")
                            OfficeTextField(value = manualDist, onValueChange = { manualDist = it }, label = "المسافة (كم)", keyboardType = KeyboardType.Decimal)
                        }

                        if (cp.canNegotiatePrice) {
                            OfficeTextField(
                                value = offer,
                                onValueChange = { offer = it },
                                label = "عرض السعر المقترح منك (اختياري - جنيه)",
                                keyboardType = KeyboardType.Decimal
                            )
                        }
                        OfficeTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = "ملاحظات إضافية للطلب"
                        )
                        Button(
                            onClick = {
                                onSubmitOrder(
                                    loggedInCustomer,
                                    manualFrom,
                                    manualTo,
                                    manualDist.toDoubleOrNull() ?: 0.0,
                                    offer.toDoubleOrNull() ?: 0.0,
                                    notes
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_customer_order_button")
                        ) {
                            Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("إرسال الطلب للمالك واتساب", fontWeight = FontWeight.Bold)
                        }

                        if (lastCreatedOrder != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = EmeraldOk.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth().border(1.dp, EmeraldOk, RoundedCornerShape(14.dp))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldOk)
                                        Spacer(Modifier.width(8.dp))
                                        Text("تم تسجيل طلبك #${lastCreatedOrder.orderNumber} بنجاح", color = EmeraldOk, fontWeight = FontWeight.Bold)
                                    }
                                    Button(
                                        onClick = {
                                            DeliveryUtils.openWhatsApp(
                                                context,
                                                settings.ownerPhone,
                                                DeliveryUtils.buildOwnerOnlyCustomerMessage(lastCreatedOrder)
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                    ) { Text("📲 فتح واتساب المالك الآن", fontWeight = FontWeight.Bold) }
                                }
                            }
                        }
                    }
                }
            }

            if (cp.canViewHistory) {
                val myOrders = remember(orders, loggedInCustomer) {
                    orders.filter { it.customerId == loggedInCustomer.id || it.customerPhone == loggedInCustomer.phone }
                }
                Text("طلباتي السابقة (${myOrders.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (myOrders.isEmpty()) {
                    EmptyStateCard(Icons.Default.LocalShipping, "لا توجد طلبات مسجلة بعد", "ستظهر جميع طلبات التوصيل الخاصة بك هنا")
                } else {
                    GradientCard {
                        myOrders.forEach { o ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("#${o.orderNumber}: ${o.fromLocation} ⟵ ${o.toLocation}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                                    Text("${o.negotiationStatus} (${DeliveryUtils.statusArabicLabel(o.status)})", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                Text("${DeliveryUtils.formatMoney(o.total)} ج.م", color = EmeraldOk, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
                            }
                            HorizontalDivider(color = BorderLine.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        }
    }
}
