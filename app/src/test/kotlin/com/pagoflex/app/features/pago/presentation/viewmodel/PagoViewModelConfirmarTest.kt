package com.pagoflex.app.features.pago.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.esperarHasta
import com.pagoflex.app.features.pago.FakePagoApi
import com.pagoflex.app.features.pago.data.MetodoPagoModel
import com.pagoflex.app.features.pago.data.PagoRepository
import com.pagoflex.app.features.pago.presentation.model.PasoPago
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

// cotizar y confirmar el pago (complementa a PagoViewModelTest, que prueba elegir método y avanzar)
class PagoViewModelConfirmarTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var api: FakePagoApi
    private lateinit var viewModel: PagoViewModel

    @Before
    fun preparar() {
        api = FakePagoApi()
        viewModel = PagoViewModel(PagoRepository(api))
    }

    // ---------- funciones de apoyo ----------

    // la cotización va en Dispatchers.IO: se espera a que termine
    private fun iniciarPagoYEsperar(folio: String = "PF-001") {
        viewModel.iniciarPago(folio, "sesion-prueba")
        esperarHasta { !viewModel.uiState.value.cargando }
    }

    private fun llegarAConfirmacion() {
        iniciarPagoYEsperar()
        viewModel.seleccionarMetodo(MetodoPagoModel.DEBITO)
        viewModel.avanzarAConfirmacion()
    }

    private fun confirmarYEsperar() {
        viewModel.confirmarPago()
        esperarHasta { !viewModel.uiState.value.procesando }
    }

    // ---------- cotización ----------

    @Test
    fun iniciarPago_muestraLaCotizacion() {
        iniciarPagoYEsperar()

        assertEquals("PF-001", viewModel.uiState.value.resumen?.folio)
        assertEquals(25_000L, viewModel.uiState.value.resumen?.total)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun iniciarPago_compromisoYaPagado_muestraErrorDePagado() {
        api.errorAlCotizar = 409 to "ALREADY_PAID"

        iniciarPagoYEsperar()

        assertEquals(R.string.pago_error_pagado, viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.resumen)
    }

    @Test
    fun iniciarPago_cuotaAnteriorPendiente_muestraElFolioQueBloquea() {
        api.errorAlCotizar = 409 to "PAYMENT_OUT_OF_ORDER"
        api.folioAnterior = "PF-000"

        iniciarPagoYEsperar()

        assertEquals(R.string.pago_error_orden, viewModel.uiState.value.error)
        assertEquals("PF-000", viewModel.uiState.value.folioBloqueante)
    }

    @Test
    fun iniciarPago_compromisoQueNoExiste_muestraNoDisponible() {
        api.errorAlCotizar = 404 to ""

        iniciarPagoYEsperar()

        assertEquals(R.string.pago_error_no_disponible, viewModel.uiState.value.error)
    }

    @Test
    fun iniciarPago_errorDesconocido_muestraErrorGeneral() {
        api.errorAlCotizar = 500 to ""

        iniciarPagoYEsperar()

        assertEquals(R.string.pago_error_general, viewModel.uiState.value.error)
    }

    // ---------- confirmación ----------

    @Test
    fun confirmarPago_sinLlegarAConfirmacion_noPaga() {
        iniciarPagoYEsperar()
        viewModel.seleccionarMetodo(MetodoPagoModel.DEBITO)

        viewModel.confirmarPago()

        assertTrue(api.llavesRecibidas.isEmpty())
    }

    @Test
    fun confirmarPago_conDatosValidos_muestraElComprobante() {
        llegarAConfirmacion()

        confirmarYEsperar()

        assertEquals("CMP-2026-0001", viewModel.uiState.value.comprobanteConfirmado)
        assertEquals("DEBITO", api.ultimoPago?.medioPago)
        assertEquals("cotizacion-prueba", api.ultimoPago?.cotizacionId)
    }

    @Test
    fun confirmarPago_despuesDelComprobante_noPermiteCambiarMetodoNiVolver() {
        llegarAConfirmacion()
        confirmarYEsperar()

        viewModel.seleccionarMetodo(MetodoPagoModel.CREDITO)
        viewModel.volver()

        assertEquals(MetodoPagoModel.DEBITO, viewModel.uiState.value.metodo)
        assertEquals(PasoPago.CONFIRMACION, viewModel.uiState.value.paso)
    }

    @Test
    fun confirmarPago_sinConexion_quedaInciertoYReintentaConLaMismaLlave() {
        // 1. preparar: se corta la conexión al pagar
        llegarAConfirmacion()
        api.sinConexionAlPagar = true

        // 2. ejecutar: primer intento y reintento
        confirmarYEsperar()
        assertTrue(viewModel.uiState.value.resultadoIncierto)
        assertEquals(R.string.pago_error_conexion, viewModel.uiState.value.error)

        api.sinConexionAlPagar = false
        confirmarYEsperar()

        // 3. verificar: la misma llave evita cobrar dos veces
        assertEquals(2, api.llavesRecibidas.size)
        assertEquals(api.llavesRecibidas[0], api.llavesRecibidas[1])
        assertEquals("CMP-2026-0001", viewModel.uiState.value.comprobanteConfirmado)
    }

    @Test
    fun confirmarPago_siCambioElMonto_pideConfirmarDeNuevo() {
        llegarAConfirmacion()
        api.errorAlPagar = 409 to "QUOTE_CHANGED"

        viewModel.confirmarPago()
        esperarHasta { viewModel.uiState.value.error != null }

        val estado = viewModel.uiState.value
        assertEquals(R.string.pago_error_cambio, estado.error)
        assertEquals(PasoPago.METODO, estado.paso)
        assertEquals("PF-001", estado.resumen?.folio)
        assertFalse(estado.procesando)
    }

    @Test
    fun confirmarPago_medioDePagoInvalido_muestraErrorDeMedio() {
        llegarAConfirmacion()
        api.errorAlPagar = 422 to "INVALID_PAYMENT_METHOD"

        confirmarYEsperar()

        assertEquals(R.string.pago_error_medio, viewModel.uiState.value.error)
        assertNull(viewModel.uiState.value.comprobanteConfirmado)
    }

    @Test
    fun volver_desdeConfirmacion_regresaAlMetodo() {
        llegarAConfirmacion()

        viewModel.volver()

        assertEquals(PasoPago.METODO, viewModel.uiState.value.paso)
    }
}
