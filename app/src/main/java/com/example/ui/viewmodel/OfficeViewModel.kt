package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ActivePortalSession
import com.example.data.model.CustomerPermissions
import com.example.data.model.CustomerProfile
import com.example.data.model.DeliveryOrder
import com.example.data.model.DriverPermissions
import com.example.data.model.DriverProfile
import com.example.data.model.EmployeePermissions
import com.example.data.model.EmployeeProfile
import com.example.data.model.MapPickMode
import com.example.data.model.MapPoint
import com.example.data.model.MapRouteState
import com.example.data.model.OfficeSettings
import com.example.data.model.OwnerTab
import com.example.data.model.UiState
import com.example.data.remote.NominatimPlace
import com.example.data.remote.OfficeRepository
import com.example.data.remote.RoutingRepository
import com.example.util.DeliveryUtils
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class OfficeViewModel(
    private val repository: OfficeRepository,
    private val routingRepository: RoutingRepository
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(tagLabel: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(UiState.Error(error.localizedMessage ?: "تعذر تحميل البيانات ($tagLabel)"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val settingsState: StateFlow<UiState<OfficeSettings>> =
        repository.observeSettings().toUiStateFlow("settings")

    val customersState: StateFlow<UiState<List<CustomerProfile>>> =
        repository.observeCustomers().toUiStateFlow("customers")

    val employeesState: StateFlow<UiState<List<EmployeeProfile>>> =
        repository.observeEmployees().toUiStateFlow("employees")

    val driversState: StateFlow<UiState<List<DriverProfile>>> =
        repository.observeDrivers().toUiStateFlow("drivers")

    val ordersState: StateFlow<UiState<List<DeliveryOrder>>> =
        repository.observeOrders().toUiStateFlow("orders")

    private val _session = MutableStateFlow<ActivePortalSession>(ActivePortalSession.Gateway)
    val session: StateFlow<ActivePortalSession> = _session.asStateFlow()

    private val _ownerTab = MutableStateFlow(OwnerTab.DASHBOARD)
    val ownerTab: StateFlow<OwnerTab> = _ownerTab.asStateFlow()

    private val _mapState = MutableStateFlow(MapRouteState())
    val mapState: StateFlow<MapRouteState> = _mapState.asStateFlow()

    private val _searchSuggestions = MutableStateFlow<Pair<MapPickMode, List<NominatimPlace>>?>(null)
    val searchSuggestions: StateFlow<Pair<MapPickMode, List<NominatimPlace>>?> = _searchSuggestions.asStateFlow()

    private val _lastCreatedCustomerOrder = MutableStateFlow<DeliveryOrder?>(null)
    val lastCreatedCustomerOrder: StateFlow<DeliveryOrder?> = _lastCreatedCustomerOrder.asStateFlow()

    private val _lastEmployeeOrder = MutableStateFlow<DeliveryOrder?>(null)
    val lastEmployeeOrder: StateFlow<DeliveryOrder?> = _lastEmployeeOrder.asStateFlow()

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbar: SharedFlow<String> = _snackbar.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultSettings()
        }
    }

    private fun currentSettings(): OfficeSettings =
        (settingsState.value as? UiState.Success)?.data ?: OfficeSettings(ownerPinHash = DeliveryUtils.hashPin("8080"))

    private fun currentCustomers(): List<CustomerProfile> =
        (customersState.value as? UiState.Success)?.data ?: emptyList()

    private fun currentEmployees(): List<EmployeeProfile> =
        (employeesState.value as? UiState.Success)?.data ?: emptyList()

    private fun currentDrivers(): List<DriverProfile> =
        (driversState.value as? UiState.Success)?.data ?: emptyList()

    private fun notify(msg: String) {
        _snackbar.tryEmit(msg)
    }

    // --- Standalone Portal Navigation ---

    fun openCustomerPortal() {
        _lastCreatedCustomerOrder.value = null
        _session.value = ActivePortalSession.CustomerPage(customerId = null)
    }

    fun openEmployeePortal() {
        _lastEmployeeOrder.value = null
        _session.value = ActivePortalSession.EmployeePage(employeeId = null)
    }

    fun openDriverPortal() {
        _session.value = ActivePortalSession.DriverPage(driverId = null)
    }

    fun openOwnerPortal() {
        _session.value = ActivePortalSession.OwnerPage(authenticated = false)
    }

    fun selectOwnerTab(tab: OwnerTab) {
        _ownerTab.value = tab
    }

    fun backToGateway() {
        _session.value = ActivePortalSession.Gateway
        _lastCreatedCustomerOrder.value = null
        _lastEmployeeOrder.value = null
    }

    // --- Authentication & Standalone Registration ---

    fun loginOwner(username: String, pin: String) {
        val s = currentSettings()
        val storedHash = s.ownerPinHash.ifBlank { DeliveryUtils.hashPin("8080") }
        if (username.trim().equals(s.ownerUser, ignoreCase = false) && DeliveryUtils.verifyPin(pin, storedHash)) {
            _session.value = ActivePortalSession.OwnerPage(authenticated = true)
            _ownerTab.value = OwnerTab.DASHBOARD
        } else {
            notify("اسم المستخدم أو كلمة المرور غير صحيحة")
        }
    }

    fun logoutOwnerAccount() {
        _session.value = ActivePortalSession.OwnerPage(authenticated = false)
    }

    fun registerCustomerStandalone(
        name: String,
        rawPhone: String,
        address: String,
        pin: String,
        idFrontBase64: String,
        idBackBase64: String
    ) {
        val normPhone = DeliveryUtils.normalizeEgyptianPhone(rawPhone)
        if (name.isBlank() || !DeliveryUtils.isValidEgyptianPhone(normPhone)) {
            notify("يرجى إدخال الاسم ورقم هاتف محمول مصري صحيح (01xxxxxxxxx)")
            return
        }
        if (idFrontBase64.isBlank()) {
            notify("يرجى إرفاق صورة البطاقة الشخصية (الوجه الأمامي على الأقل)")
            return
        }
        viewModelScope.launch {
            repository.registerOrAddCustomer(
                name = name,
                phone = normPhone,
                address = address,
                pin = pin,
                idFrontBase64 = idFrontBase64,
                idBackBase64 = idBackBase64
            ).onSuccess { cust ->
                if (!cust.activeAccount) {
                    notify("تم تحديث البيانات لكن الحساب موقوف من الإدارة")
                } else {
                    _session.value = ActivePortalSession.CustomerPage(customerId = cust.id)
                    notify("تم تسجيل حساب العميل بنجاح ✓")
                }
            }.onFailure {
                notify(it.localizedMessage ?: "تعذر تسجيل العميل")
            }
        }
    }

    fun loginCustomerByPhone(rawPhone: String, pin: String) {
        val normPhone = DeliveryUtils.normalizeEgyptianPhone(rawPhone)
        if (!DeliveryUtils.isValidEgyptianPhone(normPhone)) {
            notify("أدخل رقم هاتف محمول مصري صحيح (01xxxxxxxxx)")
            return
        }
        val cust = currentCustomers().find { it.phone == normPhone }
        if (cust == null) {
            notify("هذا الرقم غير مسجل، يرجى التسجيل أولاً")
            return
        }
        if (!cust.activeAccount) {
            notify("عذراً، هذا الحساب موقوف حالياً من الإدارة")
            return
        }
        if (!DeliveryUtils.verifyPin(pin, cust.pinHash)) {
            notify("رمز الدخول غير صحيح")
            return
        }
        _session.value = ActivePortalSession.CustomerPage(customerId = cust.id)
        notify("أهلاً بك يا ${cust.name}")
    }

    fun logoutCustomerAccount() {
        _lastCreatedCustomerOrder.value = null
        _session.value = ActivePortalSession.CustomerPage(customerId = null)
    }

    fun registerEmployeeStandalone(
        name: String,
        rawPhone: String,
        address: String,
        notes: String,
        pin: String,
        photoBase64: String,
        idFrontBase64: String,
        idBackBase64: String
    ) {
        val normPhone = DeliveryUtils.normalizeEgyptianPhone(rawPhone)
        if (name.isBlank() || !DeliveryUtils.isValidEgyptianPhone(normPhone)) {
            notify("يرجى إدخال اسم الموظف ورقم هاتف محمول مصري صحيح (01xxxxxxxxx)")
            return
        }
        if (idFrontBase64.isBlank()) {
            notify("يرجى إرفاق صورة البطاقة الشخصية (الوجه الأمامي)")
            return
        }
        viewModelScope.launch {
            repository.addOrRegisterEmployee(
                name = name,
                phone = normPhone,
                address = address,
                notes = notes,
                pin = pin,
                photoBase64 = photoBase64,
                idFrontBase64 = idFrontBase64,
                idBackBase64 = idBackBase64
            ).onSuccess { emp ->
                _lastEmployeeOrder.value = null
                _session.value = ActivePortalSession.EmployeePage(employeeId = emp.id)
                notify("تم تسجيل حساب الموظف بنجاح ✓")
            }.onFailure {
                notify(it.localizedMessage ?: "تعذر تسجيل الموظف")
            }
        }
    }

    fun loginEmployeeByPhoneOrId(phoneOrId: String, enteredPin: String) {
        val norm = DeliveryUtils.normalizeEgyptianPhone(phoneOrId)
        val emp = currentEmployees().find { it.id == phoneOrId || it.phone == norm }
        if (emp == null) {
            notify("لم يتم العثور على حساب موظف مطابق")
            return
        }
        if (!emp.activeAccount) {
            notify("هذا الحساب موقوف حالياً من الإدارة")
            return
        }
        if (!DeliveryUtils.verifyPin(enteredPin, emp.pinHash)) {
            notify("رمز الدخول غير صحيح")
            return
        }
        _lastEmployeeOrder.value = null
        _session.value = ActivePortalSession.EmployeePage(employeeId = emp.id)
    }

    fun logoutEmployeeAccount() {
        _lastEmployeeOrder.value = null
        _session.value = ActivePortalSession.EmployeePage(employeeId = null)
    }

    fun registerDriverStandalone(
        name: String,
        rawPhone: String,
        car: String,
        address: String,
        pin: String,
        photoBase64: String,
        idFrontBase64: String,
        idBackBase64: String
    ) {
        val normPhone = DeliveryUtils.normalizeEgyptianPhone(rawPhone)
        if (name.isBlank() || !DeliveryUtils.isValidEgyptianPhone(normPhone)) {
            notify("يرجى إدخال اسم السائق ورقم هاتف محمول مصري صحيح (01xxxxxxxxx)")
            return
        }
        if (idFrontBase64.isBlank()) {
            notify("يرجى إرفاق صورة البطاقة الشخصية (الوجه الأمامي)")
            return
        }
        viewModelScope.launch {
            repository.addOrRegisterDriver(
                name = name,
                phone = normPhone,
                car = car,
                address = address,
                pin = pin,
                photoBase64 = photoBase64,
                idFrontBase64 = idFrontBase64,
                idBackBase64 = idBackBase64
            ).onSuccess { drv ->
                _session.value = ActivePortalSession.DriverPage(driverId = drv.id)
                notify("تم تسجيل حساب السائق بنجاح ✓")
            }.onFailure {
                notify(it.localizedMessage ?: "تعذر تسجيل السائق")
            }
        }
    }

    fun loginDriverByPhoneOrId(phoneOrId: String, enteredPin: String) {
        val norm = DeliveryUtils.normalizeEgyptianPhone(phoneOrId)
        val drv = currentDrivers().find { it.id == phoneOrId || it.phone == norm }
        if (drv == null) {
            notify("لم يتم العثور على حساب سائق مطابق")
            return
        }
        if (!drv.activeAccount) {
            notify("هذا الحساب موقوف حالياً من الإدارة")
            return
        }
        if (!DeliveryUtils.verifyPin(enteredPin, drv.pinHash)) {
            notify("رمز الدخول غير صحيح")
            return
        }
        _session.value = ActivePortalSession.DriverPage(driverId = drv.id)
    }

    fun logoutDriverAccount() {
        _session.value = ActivePortalSession.DriverPage(driverId = null)
    }

    // --- Interactive Map & Routing ---

    fun setMapMode(mode: MapPickMode) {
        _mapState.update { it.copy(mode = mode) }
    }

    fun updateFromText(text: String) {
        _mapState.update { it.copy(fromText = text) }
    }

    fun updateToText(text: String) {
        _mapState.update { it.copy(toText = text) }
    }

    fun updateManualDistance(distKm: Double) {
        _mapState.update { it.copy(distanceKm = distKm.coerceAtLeast(0.0)) }
    }

    fun onMapTapped(lat: Double, lng: Double) {
        val currentMode = _mapState.value.mode
        val coordLabel = "${"%.4f".format(lat)}, ${"%.4f".format(lng)}"
        setPoint(currentMode, lat, lng, coordLabel, switchToDropoffIfEmpty = true)
        viewModelScope.launch {
            val placeName = routingRepository.reverseGeocode(lat, lng)
            if (!placeName.isNullOrBlank()) {
                _mapState.update { state ->
                    if (currentMode == MapPickMode.PICKUP) {
                        state.copy(
                            pickup = state.pickup?.copy(label = placeName),
                            fromText = placeName
                        )
                    } else {
                        state.copy(
                            dropoff = state.dropoff?.copy(label = placeName),
                            toText = placeName
                        )
                    }
                }
            }
        }
    }

    fun setPointFromGps(lat: Double, lng: Double) {
        setPoint(MapPickMode.PICKUP, lat, lng, "موقعي الحالي (GPS)", switchToDropoffIfEmpty = true)
        _mapState.update { it.copy(statusMessage = "تم تحديد موقعك، حدد الآن نقطة الوصول.") }
        viewModelScope.launch {
            val placeName = routingRepository.reverseGeocode(lat, lng)
            if (!placeName.isNullOrBlank()) {
                _mapState.update { state ->
                    state.copy(
                        pickup = state.pickup?.copy(label = placeName),
                        fromText = placeName
                    )
                }
            }
        }
    }

    fun searchPlace(mode: MapPickMode) {
        val query = if (mode == MapPickMode.PICKUP) _mapState.value.fromText else _mapState.value.toText
        if (query.isBlank()) {
            notify("اكتب اسم المنطقة للبحث")
            return
        }
        viewModelScope.launch {
            _mapState.update { it.copy(isLoading = true, statusMessage = "جاري البحث عن الموقع...") }
            routingRepository.searchPlaces(query)
                .onSuccess { places ->
                    if (places.isEmpty()) {
                        _mapState.update {
                            it.copy(
                                isLoading = false,
                                statusMessage = "لم يتم العثور على الموقع، جرب الضغط على الخريطة."
                            )
                        }
                    } else if (places.size == 1) {
                        selectSearchPlace(mode, places.first())
                    } else {
                        _searchSuggestions.value = mode to places
                        _mapState.update {
                            it.copy(isLoading = false, statusMessage = "اختر الموقع من نتائج البحث")
                        }
                    }
                }
                .onFailure {
                    _mapState.update {
                        it.copy(isLoading = false, statusMessage = "تعذر البحث، اضغط على الخريطة مباشرة.")
                    }
                }
        }
    }

    fun selectSearchPlace(mode: MapPickMode, place: NominatimPlace) {
        _searchSuggestions.value = null
        val lat = place.lat.toDoubleOrNull() ?: return
        val lng = place.lon.toDoubleOrNull() ?: return
        val shortName = place.displayName.split(",").take(3).joinToString("،").trim()
        setPoint(mode, lat, lng, shortName, switchToDropoffIfEmpty = true)
    }

    fun dismissSearchSuggestions() {
        _searchSuggestions.value = null
    }

    private fun setPoint(
        mode: MapPickMode,
        lat: Double,
        lng: Double,
        label: String,
        switchToDropoffIfEmpty: Boolean
    ) {
        val pt = MapPoint(lat, lng, label)
        _mapState.update { state ->
            val nextPickup = if (mode == MapPickMode.PICKUP) pt else state.pickup
            val nextDropoff = if (mode == MapPickMode.DROPOFF) pt else state.dropoff
            val nextMode = if (switchToDropoffIfEmpty && mode == MapPickMode.PICKUP && nextDropoff == null) {
                MapPickMode.DROPOFF
            } else {
                state.mode
            }
            state.copy(
                pickup = nextPickup,
                dropoff = nextDropoff,
                fromText = if (mode == MapPickMode.PICKUP) label else state.fromText,
                toText = if (mode == MapPickMode.DROPOFF) label else state.toText,
                mode = nextMode,
                isLoading = false,
                statusMessage = if (mode == MapPickMode.PICKUP) "تم تحديد الانطلاق: $label" else "تم تحديد الوصول: $label"
            )
        }
        val current = _mapState.value
        if (current.pickup != null && current.dropoff != null) {
            calculateExactRoute(current.pickup, current.dropoff)
        }
    }

    private fun calculateExactRoute(pickup: MapPoint, dropoff: MapPoint) {
        viewModelScope.launch {
            _mapState.update { it.copy(isLoading = true, statusMessage = "جاري حساب المسافة الفعلية...") }
            val result = routingRepository.calculateRoute(
                pickup.lat, pickup.lng,
                dropoff.lat, dropoff.lng
            )
            _mapState.update {
                it.copy(
                    distanceKm = result.distanceKm,
                    durationMin = result.durationMinutes,
                    routeGeometryCoords = result.polylineLatLng,
                    isLoading = false,
                    statusMessage = if (result.isEstimated) {
                        "المسافة التقديرية: ${result.distanceKm} كم (${result.durationMinutes} دقيقة)"
                    } else {
                        "المسافة الفعلية: ${result.distanceKm} كم (${result.durationMinutes} دقيقة)"
                    }
                )
            }
        }
    }

    // --- Customer Order Submission ---

    fun submitCustomerOrder(
        customer: CustomerProfile,
        manualFrom: String,
        manualTo: String,
        manualDist: Double,
        offerAmount: Double,
        notes: String
    ) {
        val settings = currentSettings()
        val cp = customer.resolvedPerms(settings.resolvedCustDefaults())
        if (!customer.activeAccount || !cp.canPlaceOrder) {
            notify("عذراً، غير مسموح لهذا الحساب بإرسال طلبات جديدة")
            return
        }

        val map = _mapState.value
        val fromLoc = if (cp.canUseMap) map.fromText.trim() else manualFrom.trim()
        val toLoc = if (cp.canUseMap) map.toText.trim() else manualTo.trim()
        val dist = if (cp.canUseMap) map.distanceKm else manualDist
        val pickupCoords = if (cp.canUseMap && map.pickup != null) "${map.pickup.lat},${map.pickup.lng}" else ""
        val dropoffCoords = if (cp.canUseMap && map.dropoff != null) "${map.dropoff.lat},${map.dropoff.lng}" else ""

        if (fromLoc.isBlank() || toLoc.isBlank() || dist <= 0.0) {
            notify("يرجى تحديد نقطتي الانطلاق والوصول والمسافة")
            return
        }

        val finalOffer = if (cp.canNegotiatePrice) offerAmount else 0.0
        viewModelScope.launch {
            repository.createOrder(
                source = "customer",
                customerId = customer.id,
                customerName = customer.name,
                customerPhone = customer.phone,
                customerAddress = customer.address,
                employeeId = "",
                driverId = "",
                fromLocation = fromLoc,
                toLocation = toLoc,
                pickupCoords = pickupCoords,
                dropoffCoords = dropoffCoords,
                distanceKm = dist,
                customerOffer = finalOffer,
                notes = notes,
                negotiationStatus = "طلب عميل جديد"
            ).onSuccess { order ->
                _lastCreatedCustomerOrder.value = order
                notify("تم تسجيل طلبك رقم #${order.orderNumber} بنجاح")
            }.onFailure {
                notify(it.localizedMessage ?: "فشل تسجيل الطلب")
            }
        }
    }

    fun updateCustomerNationalId(customerId: String, idFrontBase64: String, idBackBase64: String) {
        viewModelScope.launch {
            repository.updateCustomer(
                customerId = customerId,
                idFrontBase64 = idFrontBase64,
                idBackBase64 = idBackBase64
            ).onSuccess { notify("تم تحديث صور البطاقة الشخصية بنجاح") }
        }
    }

    // --- Employee Order Submission ---

    fun submitEmployeeOrder(
        employee: EmployeeProfile,
        customerName: String,
        rawCustomerPhone: String,
        selectedDriverId: String,
        offerAmount: Double
    ) {
        val settings = currentSettings()
        val ep = employee.resolvedPerms(settings.resolvedEmpDefaults())
        if (!ep.canCreateOrder) {
            notify("ليست لديك صلاحية إنشاء طلبات")
            return
        }
        val map = _mapState.value
        val fromLoc = map.fromText.trim()
        val toLoc = map.toText.trim()
        val dist = map.distanceKm
        if (fromLoc.isBlank() || toLoc.isBlank() || dist <= 0.0) {
            notify("يرجى تحديد نقطتي الانطلاق والوصول والمسافة")
            return
        }
        val custName = customerName.trim().ifBlank { "عميل" }
        val custPhone = DeliveryUtils.normalizeEgyptianPhone(rawCustomerPhone)
        val pickupCoords = map.pickup?.let { "${it.lat},${it.lng}" } ?: ""
        val dropoffCoords = map.dropoff?.let { "${it.lat},${it.lng}" } ?: ""

        viewModelScope.launch {
            repository.createOrder(
                source = "employee",
                customerId = "",
                customerName = custName,
                customerPhone = custPhone,
                customerAddress = "",
                employeeId = employee.id,
                driverId = selectedDriverId,
                fromLocation = fromLoc,
                toLocation = toLoc,
                pickupCoords = pickupCoords,
                dropoffCoords = dropoffCoords,
                distanceKm = dist,
                customerOffer = offerAmount,
                notes = "",
                negotiationStatus = "بانتظار السائق"
            ).onSuccess { order ->
                _lastEmployeeOrder.value = order
                notify("تم حفظ الطلب #${order.orderNumber} بنجاح")
            }.onFailure {
                notify(it.localizedMessage ?: "فشل حفظ الطلب")
            }
        }
    }

    fun cancelOrderAsEmployee(employee: EmployeeProfile, order: DeliveryOrder) {
        val ep = employee.resolvedPerms(currentSettings().resolvedEmpDefaults())
        if (!ep.canCancelOwnOrder || order.employeeId != employee.id || order.status != "pending") return
        viewModelScope.launch {
            repository.updateOrderState(
                orderId = order.id,
                status = "cancelled",
                negotiationStatus = "ملغي من الموظف"
            ).onSuccess { notify("تم إلغاء الطلب #${order.orderNumber}") }
        }
    }

    // --- Driver Actions ---

    fun acceptOrderAsDriver(driver: DriverProfile, order: DeliveryOrder) {
        val dp = driver.resolvedPerms(currentSettings().resolvedDrvDefaults())
        if (!dp.canAcceptOrder) return
        val assignedId = order.driverId.ifBlank { driver.id }
        viewModelScope.launch {
            repository.updateOrderState(
                orderId = order.id,
                status = "accepted",
                negotiationStatus = "تم قبول السعر",
                assignDriverId = assignedId
            ).onSuccess { notify("تم قبول الطلب #${order.orderNumber}") }
        }
    }

    fun rejectOrderAsDriver(driver: DriverProfile, order: DeliveryOrder) {
        val dp = driver.resolvedPerms(currentSettings().resolvedDrvDefaults())
        if (!dp.canRejectOrder) return
        viewModelScope.launch {
            repository.updateOrderState(
                orderId = order.id,
                status = "rejected",
                negotiationStatus = "تم رفض السعر"
            ).onSuccess { notify("تم رفض الطلب #${order.orderNumber}") }
        }
    }

    fun deliverOrderAsDriver(driver: DriverProfile, order: DeliveryOrder) {
        val dp = driver.resolvedPerms(currentSettings().resolvedDrvDefaults())
        if (!dp.canMarkDelivered || order.driverId != driver.id) return
        viewModelScope.launch {
            repository.updateOrderState(
                orderId = order.id,
                status = "delivered",
                negotiationStatus = "تم التسليم"
            ).onSuccess { notify("تم تسليم الطلب #${order.orderNumber}") }
        }
    }

    // --- Owner CRUD Operations ---

    fun addCustomerManual(
        name: String,
        rawPhone: String,
        address: String,
        idFrontBase64: String,
        idBackBase64: String,
        onDone: () -> Unit
    ) {
        val norm = DeliveryUtils.normalizeEgyptianPhone(rawPhone)
        if (name.isBlank() || !DeliveryUtils.isValidEgyptianPhone(norm)) {
            notify("أدخل اسم العميل ورقم هاتف مصري صحيح")
            return
        }
        viewModelScope.launch {
            repository.registerOrAddCustomer(name, norm, address, "", idFrontBase64, idBackBase64)
                .onSuccess {
                    notify("تم حفظ العميل بنجاح")
                    onDone()
                }
                .onFailure { notify(it.localizedMessage ?: "فشل حفظ العميل") }
        }
    }

    fun deleteCustomer(customerId: String) {
        viewModelScope.launch {
            repository.deleteCustomer(customerId).onSuccess { notify("تم حذف العميل") }
        }
    }

    fun addEmployee(
        name: String,
        rawPhone: String,
        address: String,
        notes: String,
        pin: String,
        photoBase64: String,
        idFrontBase64: String,
        idBackBase64: String,
        onDone: () -> Unit
    ) {
        val norm = DeliveryUtils.normalizeEgyptianPhone(rawPhone)
        if (name.isBlank() || !DeliveryUtils.isValidEgyptianPhone(norm)) {
            notify("أدخل الاسم ورقم هاتف محمول مصري صحيح")
            return
        }
        viewModelScope.launch {
            repository.addOrRegisterEmployee(name, norm, address, notes, pin, photoBase64, idFrontBase64, idBackBase64)
                .onSuccess {
                    notify("تم إضافة الموظف بنجاح")
                    onDone()
                }
                .onFailure { notify(it.localizedMessage ?: "فشل إضافة الموظف") }
        }
    }

    fun toggleEmployeeActive(employee: EmployeeProfile) {
        viewModelScope.launch {
            repository.updateEmployee(employeeId = employee.id, activeAccount = !employee.activeAccount)
        }
    }

    fun deleteEmployee(employeeId: String) {
        viewModelScope.launch {
            repository.deleteEmployee(employeeId).onSuccess { notify("تم حذف الموظف") }
        }
    }

    fun addDriver(
        name: String,
        rawPhone: String,
        car: String,
        address: String,
        pin: String,
        photoBase64: String,
        idFrontBase64: String,
        idBackBase64: String,
        onDone: () -> Unit
    ) {
        val norm = DeliveryUtils.normalizeEgyptianPhone(rawPhone)
        if (name.isBlank() || !DeliveryUtils.isValidEgyptianPhone(norm)) {
            notify("أدخل الاسم ورقم هاتف محمول مصري صحيح")
            return
        }
        viewModelScope.launch {
            repository.addOrRegisterDriver(name, norm, car, address, pin, photoBase64, idFrontBase64, idBackBase64)
                .onSuccess {
                    notify("تم إضافة السائق بنجاح")
                    onDone()
                }
                .onFailure { notify(it.localizedMessage ?: "فشل إضافة السائق") }
        }
    }

    fun toggleDriverActive(driver: DriverProfile) {
        viewModelScope.launch {
            repository.updateDriver(driverId = driver.id, activeAccount = !driver.activeAccount)
        }
    }

    fun deleteDriver(driverId: String) {
        viewModelScope.launch {
            repository.deleteDriver(driverId).onSuccess { notify("تم حذف السائق") }
        }
    }

    fun addOrderAsOwner(
        employeeId: String,
        driverId: String,
        customerName: String,
        offerAmount: Double,
        onDone: () -> Unit
    ) {
        val map = _mapState.value
        val fromLoc = map.fromText.trim()
        val toLoc = map.toText.trim()
        val dist = map.distanceKm
        if (fromLoc.isBlank() || toLoc.isBlank() || dist <= 0.0) {
            notify("يرجى تحديد الانطلاق والوصول والمسافة")
            return
        }
        viewModelScope.launch {
            repository.createOrder(
                source = "owner",
                customerId = "",
                customerName = customerName.trim().ifBlank { "عميل" },
                customerPhone = "",
                customerAddress = "",
                employeeId = employeeId,
                driverId = driverId,
                fromLocation = fromLoc,
                toLocation = toLoc,
                pickupCoords = map.pickup?.let { "${it.lat},${it.lng}" } ?: "",
                dropoffCoords = map.dropoff?.let { "${it.lat},${it.lng}" } ?: "",
                distanceKm = dist,
                customerOffer = offerAmount,
                notes = "",
                negotiationStatus = "قيد المفاوضة"
            ).onSuccess {
                notify("تم نشر الطلب رقم #${it.orderNumber}")
                onDone()
            }.onFailure { notify(it.localizedMessage ?: "فشل إنشاء الطلب") }
        }
    }

    fun assignOrderParties(orderId: String, employeeId: String, driverId: String) {
        viewModelScope.launch {
            repository.assignOrderParties(orderId, employeeId, driverId)
                .onSuccess { notify("تم التعيين بنجاح") }
                .onFailure { notify(it.localizedMessage ?: "تعذر التعيين") }
        }
    }

    fun updateOrderStatusAsOwner(orderId: String, status: String, negotiationStatus: String) {
        viewModelScope.launch {
            repository.updateOrderState(orderId, status, negotiationStatus)
                .onSuccess { notify("تم تحديث حالة الطلب") }
                .onFailure { notify("لا يمكن تعديل طلب مكتمل أو ملغي") }
        }
    }

    fun deleteOrder(orderId: String) {
        viewModelScope.launch {
            repository.deleteOrder(orderId).onSuccess { notify("تم حذف الطلب") }
        }
    }

    // --- Permissions Management ---

    fun saveEmployeeDefaults(perms: EmployeePermissions, applyAll: Boolean) {
        viewModelScope.launch {
            repository.saveEmployeeDefaultPerms(perms, applyAll).onSuccess {
                notify(if (applyAll) "تم حفظ وتطبيق الصلاحيات على جميع الموظفين" else "تم حفظ الصلاحيات الافتراضية")
            }
        }
    }

    fun saveDriverDefaults(perms: DriverPermissions, applyAll: Boolean) {
        viewModelScope.launch {
            repository.saveDriverDefaultPerms(perms, applyAll).onSuccess {
                notify(if (applyAll) "تم حفظ وتطبيق الصلاحيات على جميع السائقين" else "تم حفظ الصلاحيات الافتراضية")
            }
        }
    }

    fun saveCustomerDefaults(perms: CustomerPermissions, applyAll: Boolean) {
        viewModelScope.launch {
            repository.saveCustomerDefaultPerms(perms, applyAll).onSuccess {
                notify(if (applyAll) "تم حفظ وتطبيق الصلاحيات على جميع العملاء" else "تم حفظ الصلاحيات الافتراضية")
            }
        }
    }

    fun saveIndividualEmployeePerms(id: String, active: Boolean, newPin: String, perms: EmployeePermissions) {
        viewModelScope.launch {
            repository.updateEmployee(id, activeAccount = active, newPin = newPin.ifBlank { null }, customPerms = perms)
                .onSuccess { notify("تم حفظ صلاحيات الموظف بنجاح") }
        }
    }

    fun saveIndividualDriverPerms(id: String, active: Boolean, newPin: String, perms: DriverPermissions) {
        viewModelScope.launch {
            repository.updateDriver(id, activeAccount = active, newPin = newPin.ifBlank { null }, customPerms = perms)
                .onSuccess { notify("تم حفظ صلاحيات السائق بنجاح") }
        }
    }

    fun saveIndividualCustomerPerms(id: String, active: Boolean, perms: CustomerPermissions) {
        viewModelScope.launch {
            repository.updateCustomer(id, activeAccount = active, customPerms = perms)
                .onSuccess { notify("تم حفظ صلاحيات العميل بنجاح") }
        }
    }

    // --- Settings, Logo, Seed, Export, Wipe ---

    fun saveSettings(baseFare: Double, perKmFare: Double, ownerPhone: String, newUser: String, newPin: String) {
        viewModelScope.launch {
            repository.updateOfficeSettings(
                baseFare = baseFare,
                perKmFare = perKmFare,
                ownerPhone = ownerPhone,
                ownerUser = newUser.ifBlank { null },
                ownerNewPin = newPin.ifBlank { null }
            ).onSuccess { notify("تم حفظ الإعدادات بنجاح") }
        }
    }

    fun updateAppLogo(base64: String) {
        viewModelScope.launch {
            repository.updateOfficeSettings(appLogoBase64 = base64).onSuccess {
                notify(if (base64.isBlank()) "تم استعادة الشعار الافتراضي" else "تم تغيير شعار التطبيق بنجاح!")
            }
        }
    }

    fun seedDemoData() {
        viewModelScope.launch {
            repository.seedDemoData()
                .onSuccess { notify("تمت التعبئة التجريبية بنجاح") }
                .onFailure { notify(it.localizedMessage ?: "فشلت التعبئة التجريبية") }
        }
    }

    fun wipeAllData() {
        viewModelScope.launch {
            repository.wipeAllData().onSuccess { notify("تم مسح جميع البيانات بنجاح") }
        }
    }

    fun buildExportJson(): String = repository.buildExportJson(
        currentSettings(),
        currentCustomers(),
        currentEmployees(),
        currentDrivers(),
        (ordersState.value as? UiState.Success)?.data ?: emptyList()
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
