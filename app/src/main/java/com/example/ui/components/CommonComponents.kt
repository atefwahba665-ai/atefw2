package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.model.CustomerPermissions
import com.example.data.model.DriverPermissions
import com.example.data.model.EmployeePermissions
import com.example.ui.theme.BorderLine
import com.example.ui.theme.CoralBad
import com.example.ui.theme.DeepCard
import com.example.ui.theme.DeepCardAlt
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.InputBg
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SoftSlate
import com.example.ui.theme.TextMuted
import com.example.util.DeliveryUtils

@Composable
fun OfficeLogoAvatar(
    logoBase64: String,
    size: Dp = 56.dp,
    borderColor: Color = SkyPrimary
) {
    val bmp = remember(logoBase64) { DeliveryUtils.decodeBase64Bitmap(logoBase64) }
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = stringResource(R.string.logo_content_desc),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(2.5.dp, borderColor, CircleShape)
        )
    } else {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_art_1795360201460),
            contentDescription = stringResource(R.string.logo_content_desc),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(2.5.dp, borderColor, CircleShape)
        )
    }
}

@Composable
fun UserAvatar(
    photoBase64: String,
    fallbackLogoBase64: String,
    size: Dp = 46.dp
) {
    val bmp = remember(photoBase64) { DeliveryUtils.decodeBase64Bitmap(photoBase64) }
    if (bmp != null) {
        Image(
            bitmap = bmp.asImageBitmap(),
            contentDescription = stringResource(R.string.avatar_content_desc),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(2.dp, SkyPrimary, CircleShape)
        )
    } else {
        OfficeLogoAvatar(logoBase64 = fallbackLogoBase64, size = size, borderColor = SkyPrimary)
    }
}

@Composable
fun StandalonePortalTopBar(
    title: String,
    subtitle: String,
    logoBase64: String,
    onBack: () -> Unit,
    showLogout: Boolean = false,
    onLogout: () -> Unit = {}
) {
    GradientCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("portal_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back_content_desc),
                        tint = SkyPrimary
                    )
                }
                OfficeLogoAvatar(logoBase64 = logoBase64, size = 44.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }
            if (showLogout) {
                Button(
                    onClick = onLogout,
                    colors = ButtonDefaults.buttonColors(containerColor = CoralBad),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 44.dp).testTag("portal_logout_button")
                ) {
                    Text("خروج")
                }
            }
        }
    }
}

@Composable
fun GradientCard(
    modifier: Modifier = Modifier,
    borderColor: Color = BorderLine,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(DeepCard, DeepCardAlt)))
            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun StatusPill(
    text: String,
    color: Color = TextMuted,
    backgroundColor: Color = SoftSlate
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = backgroundColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun OfficeTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    testTag: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {},
    isPassword: Boolean = false,
    singleLine: Boolean = true,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.bodySmall) },
        placeholder = if (placeholder.isNotBlank()) {
            { Text(placeholder, style = MaterialTheme.typography.bodySmall, color = TextMuted) }
        } else null,
        singleLine = singleLine,
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions(onAny = { onImeAction() }),
        trailingIcon = trailingIcon,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = InputBg,
            unfocusedContainerColor = InputBg,
            focusedBorderColor = SkyPrimary,
            unfocusedBorderColor = BorderLine,
            focusedTextColor = MaterialTheme.colorScheme.onSurface,
            unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            focusedLabelColor = SkyPrimary,
            unfocusedLabelColor = TextMuted
        ),
        modifier = modifier
            .fillMaxWidth()
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
    )
}

@Composable
fun AccordionSection(
    title: String,
    initiallyExpanded: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SoftSlate)
                .border(1.dp, BorderLine, RoundedCornerShape(14.dp))
                .clickable { expanded = !expanded }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Icon(
                imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        AnimatedVisibility(visible = expanded) {
            GradientCard(
                modifier = Modifier.padding(top = 10.dp),
                content = content
            )
        }
    }
}

@Composable
fun SearchBarRow(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    onSearch: () -> Unit = {},
    testTag: String = ""
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text(placeholder, style = MaterialTheme.typography.bodySmall, color = TextMuted) },
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = SkyPrimary) },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "مسح البحث", tint = TextMuted)
                    }
                }
            } else null,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch() }),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = InputBg,
                unfocusedContainerColor = InputBg,
                focusedBorderColor = SkyPrimary,
                unfocusedBorderColor = BorderLine
            ),
            modifier = Modifier
                .weight(1f)
                .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
        )
    }
}

@Composable
fun PhotoPickerButton(
    label: String,
    hasPhoto: Boolean,
    maxDim: Int = 240,
    testTag: String = "",
    onImagePickedBase64: (String) -> Unit
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val base64 = DeliveryUtils.uriToResizedBase64(context, uri, maxDim)
            if (base64 != null) onImagePickedBase64(base64)
        }
    }
    OutlinedButton(
        onClick = {
            launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
    ) {
        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(if (hasPhoto) "$label ✓" else label)
    }
}

@Composable
fun IdCardPhotoPickerSection(
    frontBase64: String,
    backBase64: String,
    onFrontPicked: (String) -> Unit,
    onBackPicked: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = InputBg,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderLine, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Badge, contentDescription = null, tint = SkyPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("صور البطاقة الشخصية (وجه وظهر)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PhotoPickerButton(
                        label = "وجه البطاقة",
                        hasPhoto = frontBase64.isNotBlank(),
                        maxDim = 640,
                        testTag = "pick_id_front_button",
                        onImagePickedBase64 = onFrontPicked
                    )
                    val frontBmp = remember(frontBase64) { DeliveryUtils.decodeBase64Bitmap(frontBase64) }
                    if (frontBmp != null) {
                        Image(
                            bitmap = frontBmp.asImageBitmap(),
                            contentDescription = stringResource(R.string.id_card_front_desc),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(88.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, EmeraldOk, RoundedCornerShape(10.dp))
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PhotoPickerButton(
                        label = "ظهر البطاقة",
                        hasPhoto = backBase64.isNotBlank(),
                        maxDim = 640,
                        testTag = "pick_id_back_button",
                        onImagePickedBase64 = onBackPicked
                    )
                    val backBmp = remember(backBase64) { DeliveryUtils.decodeBase64Bitmap(backBase64) }
                    if (backBmp != null) {
                        Image(
                            bitmap = backBmp.asImageBitmap(),
                            contentDescription = stringResource(R.string.id_card_back_desc),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(88.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, EmeraldOk, RoundedCornerShape(10.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NationalIdPreviewDialog(
    personName: String,
    phone: String,
    frontBase64: String,
    backBase64: String,
    onDismiss: () -> Unit
) {
    val frontBmp = remember(frontBase64) { DeliveryUtils.decodeBase64Bitmap(frontBase64) }
    val backBmp = remember(backBase64) { DeliveryUtils.decodeBase64Bitmap(backBase64) }

    Dialog(onDismissRequest = onDismiss) {
        GradientCard(borderColor = SkyPrimary, modifier = Modifier.heightIn(max = 620.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("البطاقة الشخصية: $personName", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("📞 $phone", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق")
                }
            }
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("الوجه الأمامي للبطاقة:", style = MaterialTheme.typography.labelMedium, color = SkyPrimary)
                if (frontBmp != null) {
                    Image(
                        bitmap = frontBmp.asImageBitmap(),
                        contentDescription = stringResource(R.string.id_card_front_desc),
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, BorderLine, RoundedCornerShape(12.dp))
                    )
                } else {
                    Text("لم يتم إرفاق صورة الوجه الأمامي", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }

                Text("الوجه الخلفي للبطاقة:", style = MaterialTheme.typography.labelMedium, color = SkyPrimary)
                if (backBmp != null) {
                    Image(
                        bitmap = backBmp.asImageBitmap(),
                        contentDescription = stringResource(R.string.id_card_back_desc),
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, BorderLine, RoundedCornerShape(12.dp))
                    )
                } else {
                    Text("لم يتم إرفاق صورة الوجه الخلفي", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }
            }
        }
    }
}

@Composable
fun PermissionCheckRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    highlightBorder: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(InputBg)
            .border(1.dp, if (highlightBorder) SkyPrimary else BorderLine, RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlightBorder) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = SkyPrimary)
        )
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    GradientCard(
        modifier = Modifier.padding(vertical = 6.dp),
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(SoftSlate),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = SkyPrimary, modifier = Modifier.size(28.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
    }
}

sealed interface PermissionModalTarget {
    data class Employee(
        val id: String,
        val name: String,
        val active: Boolean,
        val current: EmployeePermissions,
        val roleDefault: EmployeePermissions
    ) : PermissionModalTarget

    data class Driver(
        val id: String,
        val name: String,
        val active: Boolean,
        val current: DriverPermissions,
        val roleDefault: DriverPermissions
    ) : PermissionModalTarget

    data class Customer(
        val id: String,
        val name: String,
        val active: Boolean,
        val current: CustomerPermissions,
        val roleDefault: CustomerPermissions
    ) : PermissionModalTarget
}

@Composable
fun PermissionEditDialog(
    target: PermissionModalTarget,
    onDismiss: () -> Unit,
    onSaveEmployee: (id: String, active: Boolean, newPin: String, perms: EmployeePermissions) -> Unit,
    onSaveDriver: (id: String, active: Boolean, newPin: String, perms: DriverPermissions) -> Unit,
    onSaveCustomer: (id: String, active: Boolean, perms: CustomerPermissions) -> Unit
) {
    var active by remember(target) {
        mutableStateOf(
            when (target) {
                is PermissionModalTarget.Employee -> target.active
                is PermissionModalTarget.Driver -> target.active
                is PermissionModalTarget.Customer -> target.active
            }
        )
    }
    var newPin by remember(target) { mutableStateOf("") }
    var empPerms by remember(target) {
        mutableStateOf((target as? PermissionModalTarget.Employee)?.current ?: EmployeePermissions())
    }
    var drvPerms by remember(target) {
        mutableStateOf((target as? PermissionModalTarget.Driver)?.current ?: DriverPermissions())
    }
    var custPerms by remember(target) {
        mutableStateOf((target as? PermissionModalTarget.Customer)?.current ?: CustomerPermissions())
    }

    val title = when (target) {
        is PermissionModalTarget.Employee -> "صلاحيات (موظف): ${target.name}"
        is PermissionModalTarget.Driver -> "صلاحيات (سائق): ${target.name}"
        is PermissionModalTarget.Customer -> "صلاحيات (عميل): ${target.name}"
    }

    Dialog(onDismissRequest = onDismiss) {
        GradientCard(
            borderColor = SkyPrimary,
            modifier = Modifier.heightIn(max = 600.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = SkyPrimary)
                    Spacer(Modifier.width(8.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق")
                }
            }

            Spacer(Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PermissionCheckRow(
                    label = "تفعيل الحساب (السماح بالدخول والعمل)",
                    checked = active,
                    onCheckedChange = { active = it },
                    highlightBorder = true
                )

                if (target !is PermissionModalTarget.Customer) {
                    OfficeTextField(
                        value = newPin,
                        onValueChange = { newPin = it },
                        label = "تعيين رمز دخول جديد (اختياري)",
                        placeholder = "اتركه فارغاً للإبقاء على الحالي",
                        isPassword = true
                    )
                }

                when (target) {
                    is PermissionModalTarget.Employee -> {
                        PermissionCheckRow("إنشاء طلبات توصيل جديدة", empPerms.canCreateOrder, { empPerms = empPerms.copy(canCreateOrder = it) })
                        PermissionCheckRow("إرسال الطلبات عبر واتساب للمالك والسائقين", empPerms.canDispatchWa, { empPerms = empPerms.copy(canDispatchWa = it) })
                        PermissionCheckRow("الاطلاع على العمولات والأرباح (25%)", empPerms.canViewCommission, { empPerms = empPerms.copy(canViewCommission = it) })
                        PermissionCheckRow("رؤية أرقام هواتف العملاء", empPerms.canViewCustomers, { empPerms = empPerms.copy(canViewCustomers = it) })
                        PermissionCheckRow("إلغاء طلباته قيد الانتظار", empPerms.canCancelOwnOrder, { empPerms = empPerms.copy(canCancelOwnOrder = it) })
                    }
                    is PermissionModalTarget.Driver -> {
                        PermissionCheckRow("الموافقة وقبول الطلبات المتاحة", drvPerms.canAcceptOrder, { drvPerms = drvPerms.copy(canAcceptOrder = it) })
                        PermissionCheckRow("رفض الطلبات", drvPerms.canRejectOrder, { drvPerms = drvPerms.copy(canRejectOrder = it) })
                        PermissionCheckRow("تغيير حالة الطلب إلى (تم التسليم)", drvPerms.canMarkDelivered, { drvPerms = drvPerms.copy(canMarkDelivered = it) })
                        PermissionCheckRow("رؤية الأجرة الإجمالية وحصته (50%)", drvPerms.canViewEarnings, { drvPerms = drvPerms.copy(canViewEarnings = it) })
                        PermissionCheckRow("رؤية رقم هاتف العميل", drvPerms.canSeeCustomerPhone, { drvPerms = drvPerms.copy(canSeeCustomerPhone = it) })
                        PermissionCheckRow("مراسلة المالك والعميل عبر واتساب", drvPerms.canUseWhatsApp, { drvPerms = drvPerms.copy(canUseWhatsApp = it) })
                    }
                    is PermissionModalTarget.Customer -> {
                        PermissionCheckRow("السماح بإرسال طلبات توصيل جديدة", custPerms.canPlaceOrder, { custPerms = custPerms.copy(canPlaceOrder = it) })
                        PermissionCheckRow("اقتراح سعر ومفاوضة الأجرة", custPerms.canNegotiatePrice, { custPerms = custPerms.copy(canNegotiatePrice = it) })
                        PermissionCheckRow("استخدام الخريطة التفاعلية و GPS", custPerms.canUseMap, { custPerms = custPerms.copy(canUseMap = it) })
                        PermissionCheckRow("الاستعلام عن طلباته السابقة برقم الهاتف", custPerms.canViewHistory, { custPerms = custPerms.copy(canViewHistory = it) })
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        when (target) {
                            is PermissionModalTarget.Employee -> onSaveEmployee(target.id, active, newPin, empPerms)
                            is PermissionModalTarget.Driver -> onSaveDriver(target.id, active, newPin, drvPerms)
                            is PermissionModalTarget.Customer -> onSaveCustomer(target.id, active, custPerms)
                        }
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldOk),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("حفظ الصلاحيات", fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = {
                        when (target) {
                            is PermissionModalTarget.Employee -> empPerms = target.roleDefault
                            is PermissionModalTarget.Driver -> drvPerms = target.roleDefault
                            is PermissionModalTarget.Customer -> custPerms = target.roleDefault
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("افتراضي الفئة")
                }
            }
        }
    }
}
