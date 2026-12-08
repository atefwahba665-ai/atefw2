package com.example.data.model

import org.json.JSONObject

data class EmployeePermissions(
    val canCreateOrder: Boolean = false,
    val canDispatchWa: Boolean = false,
    val canViewCommission: Boolean = false,
    val canViewCustomers: Boolean = false,
    val canCancelOwnOrder: Boolean = false
) {
    fun hasAnyPermission(): Boolean =
        canCreateOrder || canDispatchWa || canViewCommission || canViewCustomers || canCancelOwnOrder

    fun toJson(): String = JSONObject().apply {
        put("canCreateOrder", canCreateOrder)
        put("canDispatchWa", canDispatchWa)
        put("canViewCommission", canViewCommission)
        put("canViewCustomers", canViewCustomers)
        put("canCancelOwnOrder", canCancelOwnOrder)
    }.toString()

    companion object {
        val NONE = EmployeePermissions()

        fun fromJson(json: String?, fallback: EmployeePermissions = EmployeePermissions()): EmployeePermissions {
            if (json.isNullOrBlank()) return fallback
            return runCatching {
                val o = JSONObject(json)
                EmployeePermissions(
                    canCreateOrder = o.optBoolean("canCreateOrder", fallback.canCreateOrder),
                    canDispatchWa = o.optBoolean("canDispatchWa", fallback.canDispatchWa),
                    canViewCommission = o.optBoolean("canViewCommission", fallback.canViewCommission),
                    canViewCustomers = o.optBoolean("canViewCustomers", fallback.canViewCustomers),
                    canCancelOwnOrder = o.optBoolean("canCancelOwnOrder", fallback.canCancelOwnOrder)
                )
            }.getOrDefault(fallback)
        }
    }
}

data class DriverPermissions(
    val canAcceptOrder: Boolean = false,
    val canRejectOrder: Boolean = false,
    val canMarkDelivered: Boolean = false,
    val canViewEarnings: Boolean = false,
    val canSeeCustomerPhone: Boolean = false,
    val canUseWhatsApp: Boolean = false
) {
    fun hasAnyPermission(): Boolean =
        canAcceptOrder || canRejectOrder || canMarkDelivered || canViewEarnings || canSeeCustomerPhone || canUseWhatsApp

    fun toJson(): String = JSONObject().apply {
        put("canAcceptOrder", canAcceptOrder)
        put("canRejectOrder", canRejectOrder)
        put("canMarkDelivered", canMarkDelivered)
        put("canViewEarnings", canViewEarnings)
        put("canSeeCustomerPhone", canSeeCustomerPhone)
        put("canUseWhatsApp", canUseWhatsApp)
    }.toString()

    companion object {
        val NONE = DriverPermissions()

        fun fromJson(json: String?, fallback: DriverPermissions = DriverPermissions()): DriverPermissions {
            if (json.isNullOrBlank()) return fallback
            return runCatching {
                val o = JSONObject(json)
                DriverPermissions(
                    canAcceptOrder = o.optBoolean("canAcceptOrder", fallback.canAcceptOrder),
                    canRejectOrder = o.optBoolean("canRejectOrder", fallback.canRejectOrder),
                    canMarkDelivered = o.optBoolean("canMarkDelivered", fallback.canMarkDelivered),
                    canViewEarnings = o.optBoolean("canViewEarnings", fallback.canViewEarnings),
                    canSeeCustomerPhone = o.optBoolean("canSeeCustomerPhone", fallback.canSeeCustomerPhone),
                    canUseWhatsApp = o.optBoolean("canUseWhatsApp", fallback.canUseWhatsApp)
                )
            }.getOrDefault(fallback)
        }
    }
}

data class CustomerPermissions(
    val canPlaceOrder: Boolean = true,
    val canNegotiatePrice: Boolean = true,
    val canUseMap: Boolean = true,
    val canViewHistory: Boolean = true
) {
    fun toJson(): String = JSONObject().apply {
        put("canPlaceOrder", canPlaceOrder)
        put("canNegotiatePrice", canNegotiatePrice)
        put("canUseMap", canUseMap)
        put("canViewHistory", canViewHistory)
    }.toString()

    companion object {
        fun fromJson(json: String?, fallback: CustomerPermissions = CustomerPermissions()): CustomerPermissions {
            if (json.isNullOrBlank()) return fallback
            return runCatching {
                val o = JSONObject(json)
                CustomerPermissions(
                    canPlaceOrder = o.optBoolean("canPlaceOrder", fallback.canPlaceOrder),
                    canNegotiatePrice = o.optBoolean("canNegotiatePrice", fallback.canNegotiatePrice),
                    canUseMap = o.optBoolean("canUseMap", fallback.canUseMap),
                    canViewHistory = o.optBoolean("canViewHistory", fallback.canViewHistory)
                )
            }.getOrDefault(fallback)
        }
    }
}

data class OfficeSettings(
    val ownerUser: String = "admin",
    val ownerPinHash: String = "",
    val ownerPhone: String = "201274823330",
    val baseFare: Double = 10.0,
    val perKmFare: Double = 5.0,
    val orderSeq: Long = 1L,
    val appLogoBase64: String = "",
    val empDefaultPerms: EmployeePermissions = EmployeePermissions(),
    val drvDefaultPerms: DriverPermissions = DriverPermissions(),
    val custDefaultPerms: CustomerPermissions = CustomerPermissions()
) {
    fun resolvedEmpDefaults(): EmployeePermissions = empDefaultPerms
    fun resolvedDrvDefaults(): DriverPermissions = drvDefaultPerms
    fun resolvedCustDefaults(): CustomerPermissions = custDefaultPerms
}

data class CustomerProfile(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val pinHash: String = "",
    val idFrontBase64: String = "",
    val idBackBase64: String = "",
    val activeAccount: Boolean = true,
    val customPerms: CustomerPermissions? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun resolvedPerms(defaults: CustomerPermissions): CustomerPermissions = customPerms ?: defaults
    val hasNationalId: Boolean get() = idFrontBase64.isNotBlank() || idBackBase64.isNotBlank()
}

data class EmployeeProfile(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val notes: String = "",
    val pinHash: String = "",
    val photoBase64: String = "",
    val idFrontBase64: String = "",
    val idBackBase64: String = "",
    val activeAccount: Boolean = true,
    val customPerms: EmployeePermissions? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun resolvedPerms(defaults: EmployeePermissions): EmployeePermissions = customPerms ?: defaults
    val hasNationalId: Boolean get() = idFrontBase64.isNotBlank() || idBackBase64.isNotBlank()
}

data class DriverProfile(
    val id: String = "",
    val name: String = "",
    val phone: String = "",
    val car: String = "",
    val address: String = "",
    val pinHash: String = "",
    val photoBase64: String = "",
    val idFrontBase64: String = "",
    val idBackBase64: String = "",
    val activeAccount: Boolean = true,
    val customPerms: DriverPermissions? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun resolvedPerms(defaults: DriverPermissions): DriverPermissions = customPerms ?: defaults
    val hasNationalId: Boolean get() = idFrontBase64.isNotBlank() || idBackBase64.isNotBlank()
}

data class DeliveryOrder(
    val id: String = "",
    val orderNumber: Long = 1L,
    val source: String = "customer",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerAddress: String = "",
    val employeeId: String = "",
    val driverId: String = "",
    val fromLocation: String = "",
    val toLocation: String = "",
    val pickupCoords: String = "",
    val dropoffCoords: String = "",
    val distanceKm: Double = 0.0,
    val customerOffer: Double = 0.0,
    val fairPrice: Double = 0.0,
    val total: Double = 0.0,
    val driverShare: Double = 0.0,
    val employeeShare: Double = 0.0,
    val ownerShare: Double = 0.0,
    val notes: String = "",
    val negotiationStatus: String = "طلب عميل جديد",
    val status: String = "pending",
    val createdAt: Long = System.currentTimeMillis()
)

data class FareBreakdown(
    val total: Double,
    val driverShare: Double,
    val employeeShare: Double,
    val ownerShare: Double
)

enum class OwnerTab(val title: String) {
    DASHBOARD("المؤشرات"),
    CUSTOMERS("العملاء"),
    EMPLOYEES("الموظفون"),
    DRIVERS("السائقون"),
    ORDERS("الطلبات"),
    PERMISSIONS("الصلاحيات"),
    SETTINGS("الإعدادات")
}

sealed interface ActivePortalSession {
    data object Gateway : ActivePortalSession
    data class CustomerPage(val customerId: String? = null) : ActivePortalSession
    data class EmployeePage(val employeeId: String? = null) : ActivePortalSession
    data class DriverPage(val driverId: String? = null) : ActivePortalSession
    data class OwnerPage(val authenticated: Boolean = false) : ActivePortalSession
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class MapPoint(
    val lat: Double,
    val lng: Double,
    val label: String
)

enum class MapPickMode {
    PICKUP,
    DROPOFF
}

data class MapRouteState(
    val mode: MapPickMode = MapPickMode.PICKUP,
    val pickup: MapPoint? = null,
    val dropoff: MapPoint? = null,
    val fromText: String = "",
    val toText: String = "",
    val distanceKm: Double = 0.0,
    val durationMin: Int = 0,
    val routeGeometryCoords: List<Pair<Double, Double>> = emptyList(),
    val statusMessage: String = "حدد نقطة الانطلاق (من) ثم الوصول (إلى) على الخريطة أو بالبحث.",
    val isLoading: Boolean = false
)
