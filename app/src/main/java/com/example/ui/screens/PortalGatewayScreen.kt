package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForwardIos
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.OfficeSettings
import com.example.ui.components.GradientCard
import com.example.ui.components.OfficeLogoAvatar
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.DeepCard
import com.example.ui.theme.DeepCardAlt
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.TextMuted

@Composable
fun PortalGatewayScreen(
    settings: OfficeSettings,
    customerCount: Int,
    employeeCount: Int,
    driverCount: Int,
    orderCount: Int,
    onOpenCustomerPortal: () -> Unit,
    onOpenEmployeePortal: () -> Unit,
    onOpenDriverPortal: () -> Unit,
    onOpenOwnerPortal: () -> Unit,
    onSeedDemo: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GradientCard(modifier = Modifier.widthIn(max = 880.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OfficeLogoAvatar(logoBase64 = settings.appLogoBase64, size = 88.dp)
                Text(
                    text = stringResource(R.string.office_full_title),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.office_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(2.dp))
                StatusPill(
                    text = "اختر البوابة المستقلة للتسجيل أو الدخول",
                    color = SkyPrimary,
                    backgroundColor = SkyPrimary.copy(alpha = 0.14f)
                )
            }
        }

        Column(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PortalEntryCard(
                title = "بوابة العملاء",
                subtitle = "صفحة مستقلة لتسجيل بيانات العميل والبطاقة الشخصية وطلب التوصيل ومتابعة الطلبات ($customerCount مسجل)",
                icon = Icons.Default.ShoppingBag,
                accent = EmeraldOk,
                testTag = "portal_card_customer",
                onClick = onOpenCustomerPortal
            )
            PortalEntryCard(
                title = "بوابة الموظفين",
                subtitle = "صفحة مستقلة لتسجيل الموظفين بالهاتف والبطاقة الشخصية أو الدخول لإدارة الطلبات ($employeeCount مسجل)",
                icon = Icons.Default.Badge,
                accent = SkyPrimary,
                testTag = "portal_card_employee",
                onClick = onOpenEmployeePortal
            )
            PortalEntryCard(
                title = "بوابة السائقين",
                subtitle = "صفحة مستقلة لتسجيل السائقين بالهاتف والبطاقة الشخصية والوسيلة أو الدخول للرحلات ($driverCount مسجل)",
                icon = Icons.Default.TwoWheeler,
                accent = AmberWarn,
                testTag = "portal_card_driver",
                onClick = onOpenDriverPortal
            )
            PortalEntryCard(
                title = "بوابة الإدارة العامة (المالك)",
                subtitle = "تسجيل دخول المدير العام للتحكم في العملاء والموظفين والسائقين والطلبات ($orderCount طلب)",
                icon = Icons.Default.AdminPanelSettings,
                accent = IndigoAccent,
                testTag = "portal_card_owner",
                onClick = onOpenOwnerPortal
            )
        }

        OutlinedButton(
            onClick = onSeedDemo,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("seed_demo_button")
        ) {
            Text("✨ تعبئة بيانات تجريبية سريعة", color = AmberWarn, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PortalEntryCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(listOf(DeepCard, DeepCardAlt)))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.16f))
                .border(1.5.dp, accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(28.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accent)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForwardIos,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
    }
}
