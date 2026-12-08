package com.example.data.remote

import android.content.Context
import androidx.room.withTransaction
import com.example.data.local.CustomerEntity
import com.example.data.local.DeliveryOrderEntity
import com.example.data.local.DriverEntity
import com.example.data.local.EmployeeEntity
import com.example.data.local.OfficeDatabase
import com.example.data.local.OfficeSettingsEntity
import com.example.data.model.CustomerPermissions
import com.example.data.model.CustomerProfile
import com.example.data.model.DeliveryOrder
import com.example.data.model.DriverPermissions
import com.example.data.model.DriverProfile
import com.example.data.model.EmployeePermissions
import com.example.data.model.EmployeeProfile
import com.example.data.model.OfficeSettings
import com.example.util.DeliveryUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class OfficeRepository(private val db: OfficeDatabase) {

    constructor(context: Context) : this(OfficeDatabase.getInstance(context))

    private val settingsDao = db.settingsDao()
    private val customerDao = db.customerDao()
    private val employeeDao = db.employeeDao()
    private val driverDao = db.driverDao()
    private val orderDao = db.orderDao()

    private fun defaultSettingsEntity(): OfficeSettingsEntity = OfficeSettingsEntity(
        id = 1,
        ownerUser = "admin",
        ownerPinHash = DeliveryUtils.hashPin("8080"),
        ownerPhone = "201274823330",
        baseFare = 10.0,
        perKmFare = 5.0,
        orderSeq = 1L,
        appLogoBase64 = "",
        empDefaultPermsJson = EmployeePermissions().toJson(),
        drvDefaultPermsJson = DriverPermissions().toJson(),
        custDefaultPermsJson = CustomerPermissions().toJson()
    )

    fun observeSettings(): Flow<OfficeSettings> =
        settingsDao.observeSettings().map { entity ->
            entity?.toDomain() ?: defaultSettingsEntity().toDomain()
        }

    fun observeCustomers(): Flow<List<CustomerProfile>> =
        customerDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeEmployees(): Flow<List<EmployeeProfile>> =
        employeeDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeDrivers(): Flow<List<DriverProfile>> =
        driverDao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeOrders(): Flow<List<DeliveryOrder>> =
        orderDao.observeAll().map { list -> list.map { it.toDomain() } }

    suspend fun ensureDefaultSettings() {
        val current = settingsDao.getSettings()
        if (current == null) {
            settingsDao.upsert(defaultSettingsEntity())
        } else if (current.ownerUser == "atef") {
            settingsDao.upsert(current.copy(ownerUser = "admin"))
        }
    }

    suspend fun updateOfficeSettings(
        baseFare: Double? = null,
        perKmFare: Double? = null,
        ownerPhone: String? = null,
        ownerUser: String? = null,
        ownerNewPin: String? = null,
        appLogoBase64: String? = null
    ): Result<Unit> = runCatchingExceptCancellation {
        ensureDefaultSettings()
        val current = settingsDao.getSettings() ?: defaultSettingsEntity()
        val updated = current.copy(
            baseFare = if (baseFare != null && baseFare >= 0.0) baseFare else current.baseFare,
            perKmFare = if (perKmFare != null && perKmFare >= 0.0) perKmFare else current.perKmFare,
            ownerPhone = if (!ownerPhone.isNullOrBlank()) DeliveryUtils.normalizeEgyptianPhone(ownerPhone).take(30) else current.ownerPhone,
            ownerUser = if (!ownerUser.isNullOrBlank()) ownerUser.trim().take(50) else current.ownerUser,
            ownerPinHash = if (!ownerNewPin.isNullOrBlank()) DeliveryUtils.hashPin(ownerNewPin.take(50)) else current.ownerPinHash,
            appLogoBase64 = appLogoBase64?.take(450_000) ?: current.appLogoBase64
        )
        settingsDao.upsert(updated)
    }

    suspend fun saveEmployeeDefaultPerms(perms: EmployeePermissions, applyToAll: Boolean): Result<Unit> =
        runCatchingExceptCancellation {
            ensureDefaultSettings()
            val current = settingsDao.getSettings() ?: defaultSettingsEntity()
            val json = perms.toJson()
            db.withTransaction {
                settingsDao.upsert(current.copy(empDefaultPermsJson = json))
                if (applyToAll) employeeDao.applyDefaultPermsToAll(json)
            }
        }

    suspend fun saveDriverDefaultPerms(perms: DriverPermissions, applyToAll: Boolean): Result<Unit> =
        runCatchingExceptCancellation {
            ensureDefaultSettings()
            val current = settingsDao.getSettings() ?: defaultSettingsEntity()
            val json = perms.toJson()
            db.withTransaction {
                settingsDao.upsert(current.copy(drvDefaultPermsJson = json))
                if (applyToAll) driverDao.applyDefaultPermsToAll(json)
            }
        }

    suspend fun saveCustomerDefaultPerms(perms: CustomerPermissions, applyToAll: Boolean): Result<Unit> =
        runCatchingExceptCancellation {
            ensureDefaultSettings()
            val current = settingsDao.getSettings() ?: defaultSettingsEntity()
            val json = perms.toJson()
            db.withTransaction {
                settingsDao.upsert(current.copy(custDefaultPermsJson = json))
                if (applyToAll) customerDao.applyDefaultPermsToAll(json)
            }
        }

    // --- Customers ---

    suspend fun registerOrAddCustomer(
        name: String,
        phone: String,
        address: String,
        pin: String = "",
        idFrontBase64: String = "",
        idBackBase64: String = ""
    ): Result<CustomerProfile> = runCatchingExceptCancellation {
        val cleanName = name.trim().take(120)
        val normPhone = DeliveryUtils.normalizeEgyptianPhone(phone).take(30)
        require(cleanName.isNotBlank() && DeliveryUtils.isValidEgyptianPhone(normPhone)) {
            "يرجى إدخال الاسم الكامل ورقم هاتف محمول مصري صحيح (01xxxxxxxxx)"
        }
        val existing = customerDao.getByPhone(normPhone)
        val entity = if (existing != null) {
            existing.copy(
                name = cleanName,
                address = address.trim().ifBlank { existing.address }.take(300),
                pinHash = if (pin.isNotBlank()) DeliveryUtils.hashPin(pin) else existing.pinHash,
                idFrontBase64 = idFrontBase64.ifBlank { existing.idFrontBase64 }.take(450_000),
                idBackBase64 = idBackBase64.ifBlank { existing.idBackBase64 }.take(450_000)
            )
        } else {
            CustomerEntity(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                phone = normPhone,
                address = address.trim().take(300),
                pinHash = DeliveryUtils.hashPin(pin),
                idFrontBase64 = idFrontBase64.take(450_000),
                idBackBase64 = idBackBase64.take(450_000),
                activeAccount = true,
                customPermsJson = null,
                createdAt = System.currentTimeMillis()
            )
        }
        customerDao.upsert(entity)
        entity.toDomain()
    }

    suspend fun updateCustomer(
        customerId: String,
        name: String? = null,
        address: String? = null,
        idFrontBase64: String? = null,
        idBackBase64: String? = null,
        activeAccount: Boolean? = null,
        customPerms: CustomerPermissions? = null
    ): Result<Unit> = runCatchingExceptCancellation {
        val existing = customerDao.getById(customerId) ?: error("العميل غير موجود")
        customerDao.upsert(
            existing.copy(
                name = if (!name.isNullOrBlank()) name.trim().take(120) else existing.name,
                address = address?.trim()?.take(300) ?: existing.address,
                idFrontBase64 = idFrontBase64?.take(450_000) ?: existing.idFrontBase64,
                idBackBase64 = idBackBase64?.take(450_000) ?: existing.idBackBase64,
                activeAccount = activeAccount ?: existing.activeAccount,
                customPermsJson = customPerms?.toJson() ?: existing.customPermsJson
            )
        )
    }

    suspend fun deleteCustomer(customerId: String): Result<Unit> = runCatchingExceptCancellation {
        customerDao.deleteById(customerId)
    }

    // --- Employees ---

    suspend fun addOrRegisterEmployee(
        name: String,
        phone: String,
        address: String,
        notes: String,
        pin: String,
        photoBase64: String,
        idFrontBase64: String,
        idBackBase64: String
    ): Result<EmployeeProfile> = runCatchingExceptCancellation {
        val cleanName = name.trim().take(120)
        val normPhone = DeliveryUtils.normalizeEgyptianPhone(phone).take(30)
        require(cleanName.isNotBlank() && DeliveryUtils.isValidEgyptianPhone(normPhone)) {
            "يرجى إدخال اسم الموظف ورقم هاتف محمول مصري صحيح (01xxxxxxxxx)"
        }
        val existingByPhone = employeeDao.getByPhone(normPhone)
        require(existingByPhone == null) {
            "رقم الهاتف مسجل بالفعل لحساب موظف آخر"
        }
        val entity = EmployeeEntity(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            phone = normPhone,
            address = address.trim().take(300),
            notes = notes.trim().take(300),
            pinHash = DeliveryUtils.hashPin(pin),
            photoBase64 = photoBase64.take(350_000),
            idFrontBase64 = idFrontBase64.take(450_000),
            idBackBase64 = idBackBase64.take(450_000),
            activeAccount = true,
            customPermsJson = EmployeePermissions.NONE.toJson(),
            createdAt = System.currentTimeMillis()
        )
        employeeDao.upsert(entity)
        entity.toDomain()
    }

    suspend fun updateEmployee(
        employeeId: String,
        activeAccount: Boolean? = null,
        newPin: String? = null,
        idFrontBase64: String? = null,
        idBackBase64: String? = null,
        customPerms: EmployeePermissions? = null
    ): Result<Unit> = runCatchingExceptCancellation {
        val existing = employeeDao.getById(employeeId) ?: error("الموظف غير موجود")
        employeeDao.upsert(
            existing.copy(
                activeAccount = activeAccount ?: existing.activeAccount,
                pinHash = if (!newPin.isNullOrBlank()) DeliveryUtils.hashPin(newPin) else existing.pinHash,
                idFrontBase64 = idFrontBase64?.take(450_000) ?: existing.idFrontBase64,
                idBackBase64 = idBackBase64?.take(450_000) ?: existing.idBackBase64,
                customPermsJson = customPerms?.toJson() ?: existing.customPermsJson
            )
        )
    }

    suspend fun deleteEmployee(employeeId: String): Result<Unit> = runCatchingExceptCancellation {
        employeeDao.deleteById(employeeId)
    }

    // --- Drivers ---

    suspend fun addOrRegisterDriver(
        name: String,
        phone: String,
        car: String,
        address: String,
        pin: String,
        photoBase64: String,
        idFrontBase64: String,
        idBackBase64: String
    ): Result<DriverProfile> = runCatchingExceptCancellation {
        val cleanName = name.trim().take(120)
        val normPhone = DeliveryUtils.normalizeEgyptianPhone(phone).take(30)
        require(cleanName.isNotBlank() && DeliveryUtils.isValidEgyptianPhone(normPhone)) {
            "يرجى إدخال اسم السائق ورقم هاتف محمول مصري صحيح (01xxxxxxxxx)"
        }
        val existingByPhone = driverDao.getByPhone(normPhone)
        require(existingByPhone == null) {
            "رقم الهاتف مسجل بالفعل لحساب سائق آخر"
        }
        val entity = DriverEntity(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            phone = normPhone,
            car = car.trim().take(100),
            address = address.trim().take(300),
            pinHash = DeliveryUtils.hashPin(pin),
            photoBase64 = photoBase64.take(350_000),
            idFrontBase64 = idFrontBase64.take(450_000),
            idBackBase64 = idBackBase64.take(450_000),
            activeAccount = true,
            customPermsJson = DriverPermissions.NONE.toJson(),
            createdAt = System.currentTimeMillis()
        )
        driverDao.upsert(entity)
        entity.toDomain()
    }

    suspend fun updateDriver(
        driverId: String,
        activeAccount: Boolean? = null,
        newPin: String? = null,
        idFrontBase64: String? = null,
        idBackBase64: String? = null,
        customPerms: DriverPermissions? = null
    ): Result<Unit> = runCatchingExceptCancellation {
        val existing = driverDao.getById(driverId) ?: error("السائق غير موجود")
        driverDao.upsert(
            existing.copy(
                activeAccount = activeAccount ?: existing.activeAccount,
                pinHash = if (!newPin.isNullOrBlank()) DeliveryUtils.hashPin(newPin) else existing.pinHash,
                idFrontBase64 = idFrontBase64?.take(450_000) ?: existing.idFrontBase64,
                idBackBase64 = idBackBase64?.take(450_000) ?: existing.idBackBase64,
                customPermsJson = customPerms?.toJson() ?: existing.customPermsJson
            )
        )
    }

    suspend fun deleteDriver(driverId: String): Result<Unit> = runCatchingExceptCancellation {
        driverDao.deleteById(driverId)
    }

    // --- Orders ---

    suspend fun createOrder(
        source: String,
        customerId: String,
        customerName: String,
        customerPhone: String,
        customerAddress: String,
        employeeId: String,
        driverId: String,
        fromLocation: String,
        toLocation: String,
        pickupCoords: String,
        dropoffCoords: String,
        distanceKm: Double,
        customerOffer: Double,
        notes: String,
        negotiationStatus: String
    ): Result<DeliveryOrder> = runCatchingExceptCancellation {
        ensureDefaultSettings()
        val cleanFrom = fromLocation.trim().take(300)
        val cleanTo = toLocation.trim().take(300)
        require(cleanFrom.isNotBlank() && cleanTo.isNotBlank() && distanceKm > 0.0) {
            "يرجى تحديد نقطتي الانطلاق والوصول والمسافة"
        }

        db.withTransaction {
            val currentSettings = (settingsDao.getSettings() ?: defaultSettingsEntity()).toDomain()
            val seq = currentSettings.orderSeq.coerceAtLeast(1L)
            val fare = DeliveryUtils.calculateFare(distanceKm, currentSettings)
            val finalOffer = if (customerOffer > 0.0) customerOffer else fare.total
            val entity = DeliveryOrderEntity(
                id = UUID.randomUUID().toString(),
                orderNumber = seq,
                source = source,
                customerId = customerId,
                customerName = customerName.trim().ifBlank { "عميل" }.take(120),
                customerPhone = customerPhone.take(30),
                customerAddress = customerAddress.trim().take(300),
                employeeId = employeeId,
                driverId = driverId,
                fromLocation = cleanFrom,
                toLocation = cleanTo,
                pickupCoords = pickupCoords.take(80),
                dropoffCoords = dropoffCoords.take(80),
                distanceKm = DeliveryUtils.round2(distanceKm),
                customerOffer = DeliveryUtils.round2(finalOffer),
                fairPrice = fare.total,
                total = fare.total,
                driverShare = fare.driverShare,
                employeeShare = fare.employeeShare,
                ownerShare = fare.ownerShare,
                notes = notes.trim().take(500),
                negotiationStatus = negotiationStatus.take(100),
                status = "pending",
                createdAt = System.currentTimeMillis()
            )
            orderDao.upsert(entity)
            settingsDao.incrementOrderSeq()
            entity.toDomain()
        }
    }

    suspend fun assignOrderParties(orderId: String, employeeId: String, driverId: String): Result<Unit> =
        runCatchingExceptCancellation {
            val existing = orderDao.getById(orderId) ?: error("الطلب غير موجود")
            if (existing.status == "delivered" || existing.status == "cancelled") {
                error("لا يمكن تعديل طلب مكتمل أو ملغي")
            }
            orderDao.upsert(existing.copy(employeeId = employeeId, driverId = driverId))
        }

    suspend fun updateOrderState(
        orderId: String,
        status: String,
        negotiationStatus: String,
        assignDriverId: String? = null
    ): Result<Unit> = runCatchingExceptCancellation {
        val existing = orderDao.getById(orderId) ?: error("الطلب غير موجود")
        if (existing.status == "delivered" || existing.status == "cancelled") {
            error("لا يمكن تعديل طلب مكتمل أو ملغي")
        }
        orderDao.upsert(
            existing.copy(
                status = status,
                negotiationStatus = negotiationStatus.take(100),
                driverId = assignDriverId ?: existing.driverId
            )
        )
    }

    suspend fun deleteOrder(orderId: String): Result<Unit> = runCatchingExceptCancellation {
        orderDao.deleteById(orderId)
    }

    suspend fun seedDemoData(): Result<Unit> = runCatchingExceptCancellation {
        ensureDefaultSettings()
        db.withTransaction {
            val s = (settingsDao.getSettings() ?: defaultSettingsEntity()).toDomain()
            val empId = UUID.randomUUID().toString()
            val drvId = UUID.randomUUID().toString()
            val custId = UUID.randomUUID().toString()
            val fare = DeliveryUtils.calculateFare(6.0, s)

            employeeDao.upsert(
                EmployeeEntity(
                    id = empId,
                    name = "محمود حسن",
                    phone = "201012345678",
                    address = "القاهرة",
                    notes = "موظف أول",
                    pinHash = "",
                    photoBase64 = "",
                    idFrontBase64 = "",
                    idBackBase64 = "",
                    activeAccount = true,
                    customPermsJson = EmployeePermissions(
                        canCreateOrder = true,
                        canDispatchWa = true,
                        canViewCommission = true,
                        canViewCustomers = true,
                        canCancelOwnOrder = false
                    ).toJson(),
                    createdAt = System.currentTimeMillis()
                )
            )
            driverDao.upsert(
                DriverEntity(
                    id = drvId,
                    name = "إبراهيم سعيد",
                    phone = "201098765432",
                    car = "موتوسيكل",
                    address = "الجيزة",
                    pinHash = "",
                    photoBase64 = "",
                    idFrontBase64 = "",
                    idBackBase64 = "",
                    activeAccount = true,
                    customPermsJson = DriverPermissions(
                        canAcceptOrder = true,
                        canRejectOrder = true,
                        canMarkDelivered = true,
                        canViewEarnings = true,
                        canSeeCustomerPhone = true,
                        canUseWhatsApp = true
                    ).toJson(),
                    createdAt = System.currentTimeMillis()
                )
            )
            customerDao.upsert(
                CustomerEntity(
                    id = custId,
                    name = "أحمد علي",
                    phone = "201112223334",
                    address = "المعادي",
                    pinHash = "",
                    idFrontBase64 = "",
                    idBackBase64 = "",
                    activeAccount = true,
                    customPermsJson = null,
                    createdAt = System.currentTimeMillis()
                )
            )
            orderDao.upsert(
                DeliveryOrderEntity(
                    id = UUID.randomUUID().toString(),
                    orderNumber = s.orderSeq.coerceAtLeast(1L),
                    source = "employee",
                    customerId = custId,
                    customerName = "أحمد علي",
                    customerPhone = "201112223334",
                    customerAddress = "المعادي",
                    employeeId = empId,
                    driverId = drvId,
                    fromLocation = "المعادي",
                    toLocation = "التجمع الخامس",
                    pickupCoords = "29.9602,31.2569",
                    dropoffCoords = "30.0074,31.4913",
                    distanceKm = 6.0,
                    customerOffer = fare.total,
                    fairPrice = fare.total,
                    total = fare.total,
                    driverShare = fare.driverShare,
                    employeeShare = fare.employeeShare,
                    ownerShare = fare.ownerShare,
                    notes = "شحنة تجريبية",
                    negotiationStatus = "قيد المفاوضة",
                    status = "pending",
                    createdAt = System.currentTimeMillis()
                )
            )
            settingsDao.incrementOrderSeq()
        }
    }

    suspend fun wipeAllData(): Result<Unit> = runCatchingExceptCancellation {
        db.withTransaction {
            customerDao.deleteAll()
            employeeDao.deleteAll()
            driverDao.deleteAll()
            orderDao.deleteAll()
            settingsDao.resetOrderSeq()
        }
    }

    fun buildExportJson(
        settings: OfficeSettings,
        customers: List<CustomerProfile>,
        employees: List<EmployeeProfile>,
        drivers: List<DriverProfile>,
        orders: List<DeliveryOrder>
    ): String {
        val root = JSONObject()
        root.put("seq", settings.orderSeq)
        root.put("settings", JSONObject().apply {
            put("ownerUser", settings.ownerUser)
            put("ownerPhone", settings.ownerPhone)
            put("baseFare", settings.baseFare)
            put("perKmFare", settings.perKmFare)
        })
        root.put("customers", JSONArray().apply {
            customers.forEach { c ->
                put(JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("phone", c.phone)
                    put("address", c.address)
                    put("hasNationalId", c.hasNationalId)
                    put("active", c.activeAccount)
                })
            }
        })
        root.put("employees", JSONArray().apply {
            employees.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id)
                    put("name", e.name)
                    put("phone", e.phone)
                    put("address", e.address)
                    put("notes", e.notes)
                    put("hasNationalId", e.hasNationalId)
                    put("active", e.activeAccount)
                })
            }
        })
        root.put("drivers", JSONArray().apply {
            drivers.forEach { d ->
                put(JSONObject().apply {
                    put("id", d.id)
                    put("name", d.name)
                    put("phone", d.phone)
                    put("car", d.car)
                    put("address", d.address)
                    put("hasNationalId", d.hasNationalId)
                    put("active", d.activeAccount)
                })
            }
        })
        root.put("orders", JSONArray().apply {
            orders.forEach { o ->
                put(JSONObject().apply {
                    put("orderNumber", o.orderNumber)
                    put("source", o.source)
                    put("customerName", o.customerName)
                    put("customerPhone", o.customerPhone)
                    put("from", o.fromLocation)
                    put("to", o.toLocation)
                    put("distanceKm", o.distanceKm)
                    put("fairPrice", o.fairPrice)
                    put("customerOffer", o.customerOffer)
                    put("total", o.total)
                    put("driverShare", o.driverShare)
                    put("employeeShare", o.employeeShare)
                    put("ownerShare", o.ownerShare)
                    put("status", o.status)
                    put("negotiationStatus", o.negotiationStatus)
                })
            }
        })
        return root.toString(2)
    }

    private inline fun <T> runCatchingExceptCancellation(block: () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
}
