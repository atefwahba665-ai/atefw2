package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.OfficeDatabase
import com.example.data.model.ActivePortalSession
import com.example.data.model.CustomerProfile
import com.example.data.model.DeliveryOrder
import com.example.data.model.DriverProfile
import com.example.data.model.EmployeeProfile
import com.example.data.model.OfficeSettings
import com.example.data.model.UiState
import com.example.data.remote.OfficeRepository
import com.example.data.remote.RoutingRepository
import com.example.ui.screens.CustomerPortalScreen
import com.example.ui.screens.DriverPortalScreen
import com.example.ui.screens.EmployeePortalScreen
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.screens.PortalGatewayScreen
import com.example.ui.theme.AtefWahbaTheme
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.viewmodel.OfficeViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AtefWahbaTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
private fun AppNavigation() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val viewModel: OfficeViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val db = OfficeDatabase.getInstance(context.applicationContext)
                OfficeViewModel(
                    repository = OfficeRepository(db),
                    routingRepository = RoutingRepository()
                )
            }
        }
    )

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbar.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val customersState by viewModel.customersState.collectAsStateWithLifecycle()
    val employeesState by viewModel.employeesState.collectAsStateWithLifecycle()
    val driversState by viewModel.driversState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()

    val session by viewModel.session.collectAsStateWithLifecycle()
    val ownerTab by viewModel.ownerTab.collectAsStateWithLifecycle()
    val mapState by viewModel.mapState.collectAsStateWithLifecycle()
    val searchSuggestions by viewModel.searchSuggestions.collectAsStateWithLifecycle()
    val lastCustomerOrder by viewModel.lastCreatedCustomerOrder.collectAsStateWithLifecycle()
    val lastEmployeeOrder by viewModel.lastEmployeeOrder.collectAsStateWithLifecycle()

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val firstError = listOf(settingsState, customersState, employeesState, driversState, ordersState)
                .filterIsInstance<UiState.Error>()
                .firstOrNull()

            val allLoaded = settingsState is UiState.Success &&
                customersState is UiState.Success &&
                employeesState is UiState.Success &&
                driversState is UiState.Success &&
                ordersState is UiState.Success

            when {
                firstError != null -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("تعذر تحميل قاعدة بيانات المكتب", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(firstError.message, style = MaterialTheme.typography.bodySmall, color = TextMuted, textAlign = TextAlign.Center)
                    }
                }

                !allLoaded -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = SkyPrimary)
                        Spacer(Modifier.height(12.dp))
                        Text("جاري تجهيز بوابات المكتب...", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                    }
                }

                else -> {
                    val settings = (settingsState as UiState.Success<OfficeSettings>).data
                    val customers = (customersState as UiState.Success<List<CustomerProfile>>).data
                    val employees = (employeesState as UiState.Success<List<EmployeeProfile>>).data
                    val drivers = (driversState as UiState.Success<List<DriverProfile>>).data
                    val orders = (ordersState as UiState.Success<List<DeliveryOrder>>).data

                    when (val active = session) {
                        ActivePortalSession.Gateway -> PortalGatewayScreen(
                            settings = settings,
                            customerCount = customers.size,
                            employeeCount = employees.size,
                            driverCount = drivers.size,
                            orderCount = orders.size,
                            onOpenCustomerPortal = viewModel::openCustomerPortal,
                            onOpenEmployeePortal = viewModel::openEmployeePortal,
                            onOpenDriverPortal = viewModel::openDriverPortal,
                            onOpenOwnerPortal = viewModel::openOwnerPortal,
                            onSeedDemo = viewModel::seedDemoData
                        )

                        is ActivePortalSession.CustomerPage -> {
                            val activeCust = active.customerId?.let { id ->
                                customers.find { it.id == id && it.activeAccount }
                            }
                            CustomerPortalScreen(
                                loggedInCustomer = activeCust,
                                settings = settings,
                                orders = orders,
                                mapState = mapState,
                                searchSuggestions = searchSuggestions,
                                lastCreatedOrder = lastCustomerOrder,
                                onBackToGateway = viewModel::backToGateway,
                                onRegisterCustomer = viewModel::registerCustomerStandalone,
                                onLoginCustomer = viewModel::loginCustomerByPhone,
                                onLogoutCustomer = viewModel::logoutCustomerAccount,
                                onUpdateCustomerIdPhotos = viewModel::updateCustomerNationalId,
                                onMapModeChange = viewModel::setMapMode,
                                onFromTextChange = viewModel::updateFromText,
                                onToTextChange = viewModel::updateToText,
                                onSearchPlace = viewModel::searchPlace,
                                onSelectSuggestion = viewModel::selectSearchPlace,
                                onDismissSuggestions = viewModel::dismissSearchSuggestions,
                                onMapTap = viewModel::onMapTapped,
                                onGpsCoords = viewModel::setPointFromGps,
                                onManualDistanceChange = viewModel::updateManualDistance,
                                onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                onSubmitOrder = viewModel::submitCustomerOrder
                            )
                        }

                        is ActivePortalSession.EmployeePage -> {
                            val activeEmp = active.employeeId?.let { id ->
                                employees.find { it.id == id && it.activeAccount }
                            }
                            EmployeePortalScreen(
                                loggedInEmployee = activeEmp,
                                employees = employees,
                                settings = settings,
                                drivers = drivers,
                                orders = orders,
                                mapState = mapState,
                                searchSuggestions = searchSuggestions,
                                lastDispatchedOrder = lastEmployeeOrder,
                                onBackToGateway = viewModel::backToGateway,
                                onRegisterEmployee = viewModel::registerEmployeeStandalone,
                                onLoginEmployee = viewModel::loginEmployeeByPhoneOrId,
                                onLogoutEmployee = viewModel::logoutEmployeeAccount,
                                onMapModeChange = viewModel::setMapMode,
                                onFromTextChange = viewModel::updateFromText,
                                onToTextChange = viewModel::updateToText,
                                onSearchPlace = viewModel::searchPlace,
                                onSelectSuggestion = viewModel::selectSearchPlace,
                                onDismissSuggestions = viewModel::dismissSearchSuggestions,
                                onMapTap = viewModel::onMapTapped,
                                onGpsCoords = viewModel::setPointFromGps,
                                onManualDistanceChange = viewModel::updateManualDistance,
                                onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                onSubmitOrder = { cName, cPhone, drvId, offer ->
                                    activeEmp?.let { viewModel.submitEmployeeOrder(it, cName, cPhone, drvId, offer) }
                                },
                                onCancelOwnOrder = { order ->
                                    activeEmp?.let { viewModel.cancelOrderAsEmployee(it, order) }
                                }
                            )
                        }

                        is ActivePortalSession.DriverPage -> {
                            val activeDrv = active.driverId?.let { id ->
                                drivers.find { it.id == id && it.activeAccount }
                            }
                            DriverPortalScreen(
                                loggedInDriver = activeDrv,
                                drivers = drivers,
                                settings = settings,
                                orders = orders,
                                onBackToGateway = viewModel::backToGateway,
                                onRegisterDriver = viewModel::registerDriverStandalone,
                                onLoginDriver = viewModel::loginDriverByPhoneOrId,
                                onLogoutDriver = viewModel::logoutDriverAccount,
                                onAcceptOrder = { order -> activeDrv?.let { viewModel.acceptOrderAsDriver(it, order) } },
                                onRejectOrder = { order -> activeDrv?.let { viewModel.rejectOrderAsDriver(it, order) } },
                                onDeliverOrder = { order -> activeDrv?.let { viewModel.deliverOrderAsDriver(it, order) } }
                            )
                        }

                        is ActivePortalSession.OwnerPage -> OwnerDashboardScreen(
                            isAuthenticated = active.authenticated,
                            settings = settings,
                            customers = customers,
                            employees = employees,
                            drivers = drivers,
                            orders = orders,
                            selectedTab = ownerTab,
                            mapState = mapState,
                            searchSuggestions = searchSuggestions,
                            onBackToGateway = viewModel::backToGateway,
                            onLoginOwner = viewModel::loginOwner,
                            onLogoutOwner = viewModel::logoutOwnerAccount,
                            onSelectTab = viewModel::selectOwnerTab,
                            onMapModeChange = viewModel::setMapMode,
                            onFromTextChange = viewModel::updateFromText,
                            onToTextChange = viewModel::updateToText,
                            onSearchPlace = viewModel::searchPlace,
                            onSelectSuggestion = viewModel::selectSearchPlace,
                            onDismissSuggestions = viewModel::dismissSearchSuggestions,
                            onMapTap = viewModel::onMapTapped,
                            onGpsCoords = viewModel::setPointFromGps,
                            onManualDistanceChange = viewModel::updateManualDistance,
                            onShowMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            onAddCustomer = viewModel::addCustomerManual,
                            onDeleteCustomer = viewModel::deleteCustomer,
                            onAddEmployee = viewModel::addEmployee,
                            onToggleEmployeeActive = viewModel::toggleEmployeeActive,
                            onDeleteEmployee = viewModel::deleteEmployee,
                            onAddDriver = viewModel::addDriver,
                            onToggleDriverActive = viewModel::toggleDriverActive,
                            onDeleteDriver = viewModel::deleteDriver,
                            onAddOrderAsOwner = viewModel::addOrderAsOwner,
                            onAssignOrderParties = viewModel::assignOrderParties,
                            onUpdateOrderStatus = viewModel::updateOrderStatusAsOwner,
                            onDeleteOrder = viewModel::deleteOrder,
                            onSaveEmployeeDefaults = viewModel::saveEmployeeDefaults,
                            onSaveDriverDefaults = viewModel::saveDriverDefaults,
                            onSaveCustomerDefaults = viewModel::saveCustomerDefaults,
                            onSaveIndividualEmployeePerms = viewModel::saveIndividualEmployeePerms,
                            onSaveIndividualDriverPerms = viewModel::saveIndividualDriverPerms,
                            onSaveIndividualCustomerPerms = viewModel::saveIndividualCustomerPerms,
                            onUpdateLogo = viewModel::updateAppLogo,
                            onSaveSettings = viewModel::saveSettings,
                            onBuildExportJson = viewModel::buildExportJson,
                            onSeedDemo = viewModel::seedDemoData,
                            onWipeAllData = viewModel::wipeAllData
                        )
                    }
                }
            }
        }
    }
}
