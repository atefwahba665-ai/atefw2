package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.OfficeSettings
import com.example.util.DeliveryUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("مكتب عاطف وهبة", appName)
  }

  @Test
  fun `phone normalization and fare split match office formula`() {
    assertEquals("201274823330", DeliveryUtils.normalizeEgyptianPhone("01274823330"))
    assertTrue(DeliveryUtils.isValidEgyptianPhone("01012345678"))
    val breakdown = DeliveryUtils.calculateFare(10.0, OfficeSettings(baseFare = 10.0, perKmFare = 5.0))
    assertEquals(60.0, breakdown.total, 0.01)
    assertEquals(30.0, breakdown.driverShare, 0.01)
    assertEquals(15.0, breakdown.employeeShare, 0.01)
    assertEquals(15.0, breakdown.ownerShare, 0.01)
  }
}
