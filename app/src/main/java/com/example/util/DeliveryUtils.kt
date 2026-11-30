package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.data.model.DeliveryOrder
import com.example.data.model.FareBreakdown
import com.example.data.model.OfficeSettings
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object DeliveryUtils {

    fun normalizeEgyptianPhone(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return when {
            Regex("^20\\d{10}$").matches(digits) -> digits
            Regex("^01\\d{9}$").matches(digits) -> "20" + digits.drop(1)
            else -> digits
        }
    }

    fun isValidEgyptianPhone(normalizedOrRaw: String): Boolean {
        val norm = normalizeEgyptianPhone(normalizedOrRaw)
        return Regex("^20\\d{10}$").matches(norm)
    }

    fun hashPin(rawPin: String): String {
        if (rawPin.isBlank()) return ""
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(rawPin.trim().toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(enteredPin: String, storedHash: String): Boolean {
        if (storedHash.isBlank()) return true
        if (enteredPin.isBlank()) return false
        val enteredBytes = hashPin(enteredPin).toByteArray(Charsets.UTF_8)
        val storedBytes = storedHash.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(enteredBytes, storedBytes)
    }

    fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0

    fun calculateFare(distanceKm: Double, settings: OfficeSettings): FareBreakdown {
        val km = max(0.0, distanceKm)
        val total = round2(settings.baseFare + (settings.perKmFare * km))
        return FareBreakdown(
            total = total,
            driverShare = round2(total * 0.50),
            employeeShare = round2(total * 0.25),
            ownerShare = round2(total * 0.25)
        )
    }

    fun formatMoney(amount: Double): String {
        val fmt = NumberFormat.getNumberInstance(Locale.forLanguageTag("ar-EG")).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }
        return fmt.format(round2(amount))
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return r * 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
    }

    fun buildWhatsAppUri(phone: String, message: String): Uri {
        val norm = normalizeEgyptianPhone(phone)
        return Uri.parse("https://wa.me/$norm?text=${Uri.encode(message)}")
    }

    fun openWhatsApp(context: Context, phone: String, message: String) {
        val norm = normalizeEgyptianPhone(phone)
        if (norm.isBlank()) return
        val intent = Intent(Intent.ACTION_VIEW, buildWhatsAppUri(norm, message)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun buildOwnerOnlyCustomerMessage(o: DeliveryOrder): String = buildString {
        append("🛍️ *طلب توصيل جديد من عميل (#${o.orderNumber})*\n")
        append("👤 العميل: ${o.customerName}\n")
        append("📞 الهاتف: ${o.customerPhone}\n")
        if (o.customerAddress.isNotBlank()) append("🏠 العنوان: ${o.customerAddress}\n")
        append("🟢 من: ${o.fromLocation}\n")
        if (o.pickupCoords.isNotBlank()) append("📍 خريطة الانطلاق: https://maps.google.com/?q=${o.pickupCoords}\n")
        append("🔴 إلى: ${o.toLocation}\n")
        if (o.dropoffCoords.isNotBlank()) append("📍 خريطة الوصول: https://maps.google.com/?q=${o.dropoffCoords}\n")
        append("🛣️ المسافة: ${round2(o.distanceKm)} كم\n")
        append("💰 السعر العادل: ${formatMoney(o.fairPrice)} ج.م\n")
        if (o.customerOffer > 0 && o.customerOffer != o.fairPrice) {
            append("💵 عرض العميل: ${formatMoney(o.customerOffer)} ج.م\n")
        }
        if (o.notes.isNotBlank()) append("📝 ملاحظات: ${o.notes}\n")
    }

    fun buildOrderDispatchMessage(o: DeliveryOrder, targetRole: String): String = buildString {
        append("🚗 *طلب توصيل مكتب عاطف وهبة (#${o.orderNumber})*\n")
        append("👤 العميل: ${o.customerName}")
        if (o.customerPhone.isNotBlank()) append(" (${o.customerPhone})")
        append("\n")
        append("🟢 من: ${o.fromLocation}\n")
        if (o.pickupCoords.isNotBlank()) append("📍 خريطة الانطلاق: https://maps.google.com/?q=${o.pickupCoords}\n")
        append("🔴 إلى: ${o.toLocation}\n")
        if (o.dropoffCoords.isNotBlank()) append("📍 خريطة الوصول: https://maps.google.com/?q=${o.dropoffCoords}\n")
        append("🛣️ المسافة: ${round2(o.distanceKm)} كم\n")
        append("💰 الأجرة الإجمالية: ${formatMoney(o.total)} ج.م\n")
        if (targetRole == "driver") {
            append("💵 حصة السائق (50%): ${formatMoney(o.driverShare)} ج.م\n")
        } else {
            append("📊 التوزيع: سائق ${formatMoney(o.driverShare)} | موظف ${formatMoney(o.employeeShare)} | مالك ${formatMoney(o.ownerShare)}\n")
        }
        append("📌 الحالة: ${o.negotiationStatus}")
    }

    fun statusArabicLabel(status: String): String = when (status) {
        "delivered" -> "تم التسليم"
        "accepted" -> "مقبول"
        "rejected" -> "مرفوض"
        "cancelled" -> "ملغي"
        else -> "قيد الانتظار"
    }

    fun decodeBase64Bitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val clean = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun uriToResizedBase64(context: Context, uri: Uri, maxDim: Int = 240): String? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val original = BitmapFactory.decodeStream(stream) ?: return null
                val ratio = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
                val targetW = max(1, (original.width * ratio).roundToInt())
                val targetH = max(1, (original.height * ratio).roundToInt())
                val scaled = Bitmap.createScaledBitmap(original, targetW, targetH, true)
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                if (scaled != original) scaled.recycle()
                original.recycle()
                Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun shareJsonText(context: Context, json: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_SUBJECT, "atef_wahba_system_data.json")
            putExtra(Intent.EXTRA_TEXT, json)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "تصدير بيانات المكتب JSON"))
        }
    }
}
