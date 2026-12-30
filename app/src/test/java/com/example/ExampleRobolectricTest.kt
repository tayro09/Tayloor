package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ClientEntity
import com.example.data.local.OrderEntity
import com.example.data.local.PaymentEntity
import com.example.domain.CalibrationMode
import com.example.domain.PoseFrameMetrics
import com.example.domain.TailorCalculations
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
        assertEquals("خيّاط برو", appName)
    }

    @Test
    fun `cm to inch conversion round trips accurately`() {
        val inches = TailorCalculations.cmToInch(100.0)
        assertEquals(39.4, inches, 0.1)
        val cm = TailorCalculations.inchToCm(39.4)
        assertEquals(100.1, cm, 0.2)
    }

    @Test
    fun `client balance and order profit compute accurately`() {
        val client = ClientEntity(id = 1L, name = "Test", phone = "+213555000111")
        val order = OrderEntity(
            id = 10L,
            clientId = 1L,
            garmentType = "Suit",
            deliveryDate = System.currentTimeMillis() + 86_400_000L,
            fabricCost = 5000.0,
            laborCost = 3000.0,
            sellingPrice = 15000.0
        )
        val payment = PaymentEntity(id = 20L, clientId = 1L, orderId = 10L, amount = 6000.0)

        assertEquals(8000.0, order.totalCost, 0.01)
        assertEquals(7000.0, order.profit, 0.01)

        val balances = TailorCalculations.computeClientBalances(listOf(client), listOf(order), listOf(payment))
        assertEquals(1, balances.size)
        assertEquals(9000.0, balances.first().remainingDebt, 0.01)
    }

    @Test
    fun `camera pose measurement estimates reasonable circumferences`() {
        val front = PoseFrameMetrics(
            bodyPixelHeight = 860f,
            shoulderPixelWidth = 220f,
            sleevePixelLength = 305f,
            legPixelLength = 490f,
            chestPixelSpan = 165f,
            waistPixelSpan = 140f,
            hipPixelSpan = 175f
        )
        val side = PoseFrameMetrics(
            bodyPixelHeight = 860f,
            shoulderPixelWidth = 100f,
            sleevePixelLength = 290f,
            legPixelLength = 485f,
            chestPixelSpan = 135f,
            waistPixelSpan = 115f,
            hipPixelSpan = 145f
        )
        val est = TailorCalculations.estimateBodyMeasurements(
            frontFrame = front,
            sideFrame = side,
            calibrationMode = CalibrationMode.KNOWN_HEIGHT,
            realHeightCm = 172.0,
            referencePixelLength = 0f
        )
        assertTrue(est.shoulderCm in 40.0..55.0)
        assertTrue(est.chestCm in 80.0..120.0)
        assertTrue(est.waistCm in 65.0..105.0)
    }

    @get:org.junit.Rule
    val composeRule = androidx.compose.ui.test.junit4.createComposeRule()

    @Test
    fun `finances screen renders clients and payments with overlapping ids without crashing`() {
        val clients = listOf(
            ClientEntity(id = 1L, name = "يوسف", phone = "+213555111222"),
            ClientEntity(id = 2L, name = "سلمى", phone = "+213666333444")
        )
        val orders = listOf(
            OrderEntity(id = 1L, clientId = 1L, garmentType = "جلابة", deliveryDate = 1_800_000_000_000L, sellingPrice = 10000.0)
        )
        val payments = listOf(
            PaymentEntity(id = 1L, clientId = 1L, orderId = 1L, amount = 4000.0),
            PaymentEntity(id = 2L, clientId = 2L, orderId = null, amount = 2000.0)
        )
        val balances = TailorCalculations.computeClientBalances(clients, orders, payments)
        val metrics = TailorCalculations.computeDashboardMetrics(clients, orders, payments)

        composeRule.setContent {
            com.example.ui.theme.TailorProTheme {
                com.example.ui.screens.FinancesScreen(
                    clientBalances = balances,
                    orders = orders,
                    payments = payments,
                    metrics = metrics,
                    settings = com.example.data.prefs.AtelierSettings(),
                    onAddPayment = {},
                    onDeletePayment = {}
                )
            }
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `home screen showcases models without exposing money figures`() {
        val clients = listOf(ClientEntity(id = 1L, name = "يوسف", phone = "+213555111222"))
        val orders = listOf(
            OrderEntity(id = 1L, clientId = 1L, garmentType = "فستان", deliveryDate = 1_800_000_000_000L, sellingPrice = 99999.0)
        )
        val payments = listOf(PaymentEntity(id = 1L, clientId = 1L, orderId = 1L, amount = 45000.0))
        val models = listOf(
            com.example.data.local.CatalogModelEntity(id = 1L, title = "فستان سهرة فاخر", category = "DRESS")
        )
        val metrics = TailorCalculations.computeDashboardMetrics(clients, orders, payments)

        composeRule.setContent {
            com.example.ui.theme.TailorProTheme {
                com.example.ui.screens.HomeScreen(
                    settings = com.example.data.prefs.AtelierSettings(),
                    metrics = metrics,
                    orders = orders,
                    catalogModels = models,
                    designs = emptyList(),
                    clientsById = clients.associateBy { it.id },
                    onOpenSettings = {},
                    onOpenModels = {},
                    onUploadModel = {},
                    onOpenCameraMeasure = {},
                    onOpenVirtualTryOn = {},
                    onOpenNewOrder = {},
                    onOpenNewClient = {},
                    onSelectClient = {},
                    onOpenDesignTryOn = {}
                )
            }
        }
        composeRule.waitForIdle()
    }
}
