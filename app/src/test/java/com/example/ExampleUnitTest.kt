package com.example

import com.example.data.model.OfficeSettings
import com.example.util.DeliveryUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun normalizeEgyptianPhone_formatsLocalAndInternational() {
        assertEquals("201274823330", DeliveryUtils.normalizeEgyptianPhone("01274823330"))
        assertEquals("201012345678", DeliveryUtils.normalizeEgyptianPhone("+20 101-234-5678"))
        assertTrue(DeliveryUtils.isValidEgyptianPhone("01012345678"))
        assertFalse(DeliveryUtils.isValidEgyptianPhone("12345"))
    }

    @Test
    fun calculateFare_splits50Driver25Employee25Owner() {
        val breakdown = DeliveryUtils.calculateFare(10.0, OfficeSettings(baseFare = 10.0, perKmFare = 5.0))
        assertEquals(60.0, breakdown.total, 0.01)
        assertEquals(30.0, breakdown.driverShare, 0.01)
        assertEquals(15.0, breakdown.employeeShare, 0.01)
        assertEquals(15.0, breakdown.ownerShare, 0.01)
    }

    @Test
    fun haversineKm_returnsReasonableCairoDistance() {
        val km = DeliveryUtils.haversineKm(30.0444, 31.2357, 29.9602, 31.2569)
        assertTrue(km in 8.0..12.0)
    }

    @Test
    fun hashAndVerifyPin_validatesCorrectlyAndRejectsMismatch() {
        val hash = DeliveryUtils.hashPin("8080")
        assertTrue(hash.isNotBlank())
        assertTrue(hash != "8080")
        assertTrue(DeliveryUtils.verifyPin("8080", hash))
        assertFalse(DeliveryUtils.verifyPin("1234", hash))
        assertFalse(DeliveryUtils.verifyPin("", hash))
        assertEquals("", DeliveryUtils.hashPin("   "))
    }

    @Test
    fun staffDefaultPermissions_startWithNoPermissionsUntilOwnerGrants() {
        val empDefaults = com.example.data.model.EmployeePermissions()
        val drvDefaults = com.example.data.model.DriverPermissions()
        assertFalse(empDefaults.hasAnyPermission())
        assertFalse(drvDefaults.hasAnyPermission())
        assertFalse(com.example.data.model.EmployeePermissions.NONE.hasAnyPermission())
        assertFalse(com.example.data.model.DriverPermissions.NONE.hasAnyPermission())
        assertEquals("admin", OfficeSettings().ownerUser)
    }
}
