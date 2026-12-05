package com.pagoflex.app.features.cobranza.presentation.viewmodel

import com.pagoflex.app.R
import com.pagoflex.app.core.MainDispatcherRule
import com.pagoflex.app.core.data.remote.CuentaRemota
import com.pagoflex.app.features.cobranza.data.CobranzaRepository
import com.pagoflex.app.features.cobranza.data.remote.CobranzaRemoto
import com.pagoflex.app.features.cobranza.data.remote.FakeCobranzaApi
import com.pagoflex.app.features.cobranza.presentation.model.CampoCompromiso
import com.pagoflex.app.features.perfil.FakePerfilApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.time.LocalDateTime

// registro de un compromiso por el ejecutivo (HU-11, RN-20) contra apis falsas
class RegistrarCompromisoViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    // fecha fija: así "hoy" no cambia según el día en que se corre la prueba
    private val ahora = LocalDateTime.of(2026, 10, 6, 10, 0)

    private lateinit var api: FakeCobranzaApi
    private lateinit var perfil: FakePerfilApi
    private lateinit var viewModel: RegistrarCompromisoViewModel

    @Before
    fun preparar() {
        api = FakeCobranzaApi()
        perfil = FakePerfilApi()
        val repositorio = CobranzaRepository(CobranzaRemoto(api), CuentaRemota(perfil))
        viewModel = RegistrarCompromisoViewModel(repositorio, ahora = { ahora })
    }

    // función de apoyo: persona ya registrada y compromiso correcto
    private fun llenarFormularioValido() {
        viewModel.setCampo(CampoCompromiso.RUT, "12.476.318-5")
        viewModel.setCampo(CampoCompromiso.CONCEPTO, "Cuota pie departamento")
        viewModel.setCampo(CampoCompromiso.MONTO, "$ 310.000")
        viewModel.setCampo(CampoCompromiso.VENCIMIENTO, "30-11-2026")
        viewModel.setCampo(CampoCompromiso.CUOTA, "16")
        viewModel.setTotalCuotas("36")
    }

    private fun errorDe(campo: CampoCompromiso) = viewModel.uiState.value.errores[campo]

    // ---------- rut y persona ----------

    @Test
    fun setCampoRut_conPersonaRegistrada_laMuestraYNoPideSusDatos() {
        viewModel.setCampo(CampoCompromiso.RUT, "12.476.318-5")

        val estado = viewModel.uiState.value
        assertTrue(estado.rutValido)
        assertEquals("Luis Alberto Muñoz Tapia", estado.personaEncontrada?.nombre)
        assertFalse(estado.pedirDatosPersona)
    }

    @Test
    fun setCampoRut_conPersonaNueva_pideSusDatos() {
        viewModel.setCampo(CampoCompromiso.RUT, "11.111.111-1")

        assertTrue(viewModel.uiState.value.rutValido)
        assertNull(viewModel.uiState.value.personaEncontrada)
        assertTrue(viewModel.uiState.value.pedirDatosPersona)
    }

    @Test
    fun setCampoRut_conRutInvalido_noBuscaPersona() {
        viewModel.setCampo(CampoCompromiso.RUT, "11.111.111-2")

        assertFalse(viewModel.uiState.value.rutValido)
        assertFalse(viewModel.uiState.value.pedirDatosPersona)
    }

    @Test
    fun validarCampoRut_conDigitoMalo_muestraErrorDeDigito() {
        viewModel.setCampo(CampoCompromiso.RUT, "11.111.111-2")

        viewModel.validarCampo(CampoCompromiso.RUT)

        assertEquals(R.string.val_rut_dv, errorDe(CampoCompromiso.RUT))
    }

    @Test
    fun validarCampoNombres_conPersonaRegistrada_noSeValida() {
        viewModel.setCampo(CampoCompromiso.RUT, "12.476.318-5")

        viewModel.validarCampo(CampoCompromiso.NOMBRES)

        assertNull(errorDe(CampoCompromiso.NOMBRES))
    }

    @Test
    fun validarCampoNombres_conPersonaNuevaYVacio_muestraObligatorio() {
        viewModel.setCampo(CampoCompromiso.RUT, "11.111.111-1")

        viewModel.validarCampo(CampoCompromiso.NOMBRES)

        assertEquals(R.string.val_nombres_obligatorios, errorDe(CampoCompromiso.NOMBRES))
    }

    @Test
    fun validarCampoTelefono_conPocosDigitos_muestraTelefonoInvalido() {
        viewModel.setCampo(CampoCompromiso.RUT, "11.111.111-1")
        viewModel.setCampo(CampoCompromiso.TELEFONO, "1234")

        viewModel.validarCampo(CampoCompromiso.TELEFONO)

        assertEquals(R.string.val_telefono_invalido, errorDe(CampoCompromiso.TELEFONO))
    }

    // ---------- monto, fecha y cuotas ----------

    @Test
    fun validarCampoMonto_vacio_muestraMontoObligatorio() {
        viewModel.validarCampo(CampoCompromiso.MONTO)

        assertEquals(R.string.val_monto_obligatorio, errorDe(CampoCompromiso.MONTO))
    }

    @Test
    fun validarCampoMonto_conLetras_muestraMontoEntero() {
        viewModel.setCampo(CampoCompromiso.MONTO, "abc")

        viewModel.validarCampo(CampoCompromiso.MONTO)

        assertEquals(R.string.val_monto_entero, errorDe(CampoCompromiso.MONTO))
    }

    @Test
    fun validarCampoMonto_enCero_muestraMayorQueCero() {
        viewModel.setCampo(CampoCompromiso.MONTO, "0")

        viewModel.validarCampo(CampoCompromiso.MONTO)

        assertEquals(R.string.val_monto_mayor_cero, errorDe(CampoCompromiso.MONTO))
    }

    @Test
    fun validarCampoVencimiento_conFechaPasada_muestraFechaPasada() {
        viewModel.setCampo(CampoCompromiso.VENCIMIENTO, "01-10-2026")

        viewModel.validarCampo(CampoCompromiso.VENCIMIENTO)

        assertEquals(R.string.val_fecha_pasada, errorDe(CampoCompromiso.VENCIMIENTO))
    }

    @Test
    fun validarCampoVencimiento_conFechaInexistente_muestraFormato() {
        viewModel.setCampo(CampoCompromiso.VENCIMIENTO, "31-02-2027")

        viewModel.validarCampo(CampoCompromiso.VENCIMIENTO)

        assertEquals(R.string.val_fecha_formato, errorDe(CampoCompromiso.VENCIMIENTO))
    }

    @Test
    fun validarCampoCuota_sinTotalTodavia_esperaAlTotal() {
        viewModel.setCampo(CampoCompromiso.CUOTA, "5")

        viewModel.validarCampo(CampoCompromiso.CUOTA)

        assertNull(errorDe(CampoCompromiso.CUOTA))
    }

    @Test
    fun validarTotalCuotas_conCuotaMayorAlTotal_muestraError() {
        viewModel.setCampo(CampoCompromiso.CUOTA, "5")
        viewModel.setTotalCuotas("3")

        viewModel.validarTotalCuotas()

        assertEquals(R.string.val_cuota_mayor_total, errorDe(CampoCompromiso.CUOTA))
    }

    @Test
    fun setCampo_despuesDeUnError_borraElErrorDeEseCampo() {
        viewModel.validarCampo(CampoCompromiso.MONTO)

        viewModel.setCampo(CampoCompromiso.MONTO, "1000")

        assertNull(errorDe(CampoCompromiso.MONTO))
    }

    // ---------- registrar ----------

    @Test
    fun registrar_conFormularioValido_devuelveElFolioYEnviaElMonto() {
        llenarFormularioValido()

        viewModel.registrar(usuarioId = 1)

        val registrado = viewModel.uiState.value.registrado
        assertNotNull(registrado)
        assertEquals("CP-2026-0001", registrado?.folio)
        assertEquals(310_000L, api.ultimoRegistro?.monto)
        assertEquals("2026-11-30", api.ultimoRegistro?.fechaVencimiento)
        assertFalse(viewModel.uiState.value.cargando)
    }

    @Test
    fun registrar_sinMonto_muestraErrorYNoLlamaAlServidor() {
        llenarFormularioValido()
        viewModel.setCampo(CampoCompromiso.MONTO, "")   // rompemos SOLO el monto

        viewModel.registrar(usuarioId = 1)

        assertEquals(R.string.val_monto_obligatorio, errorDe(CampoCompromiso.MONTO))
        assertNull(viewModel.uiState.value.registrado)
        assertNull(api.ultimoRegistro)
    }

    @Test
    fun registrar_conPersonaNuevaSinDatos_pideNombresApellidosCorreoYTelefono() {
        llenarFormularioValido()
        viewModel.setCampo(CampoCompromiso.RUT, "11.111.111-1")   // persona que no existe

        viewModel.registrar(usuarioId = 1)

        val errores = viewModel.uiState.value.errores
        assertEquals(R.string.val_nombres_obligatorios, errores[CampoCompromiso.NOMBRES])
        assertEquals(R.string.val_apellidos_obligatorios, errores[CampoCompromiso.APELLIDOS])
        assertEquals(R.string.val_correo_obligatorio, errores[CampoCompromiso.CORREO])
        assertEquals(R.string.val_telefono_obligatorio, errores[CampoCompromiso.TELEFONO])
    }

    @Test
    fun registrar_compromisoDuplicado_muestraErrorDeDuplicado() {
        api.codigoAlRegistrar = 409
        llenarFormularioValido()

        viewModel.registrar(usuarioId = 1)

        assertEquals(R.string.cob_error_duplicado, viewModel.uiState.value.errorGeneral)
        assertNull(viewModel.uiState.value.registrado)
    }

    @Test
    fun registrar_sinSesion_muestraErrorSinEmpresa() {
        perfil.sinConexion = true   // no se obtiene la cuenta del ejecutivo
        llenarFormularioValido()

        viewModel.registrar(usuarioId = 1)

        assertEquals(R.string.cob_error_sin_empresa, viewModel.uiState.value.errorGeneral)
    }

    @Test
    fun registrar_sinConexionAlBackend_muestraErrorGenerico() {
        llenarFormularioValido()
        api.sinConexion = true

        viewModel.registrar(usuarioId = 1)

        assertEquals(R.string.cob_error_generico, viewModel.uiState.value.errorGeneral)
        assertFalse(viewModel.uiState.value.cargando)
    }

    @Test
    fun nuevoRegistro_limpiaElFormulario() {
        llenarFormularioValido()
        viewModel.registrar(usuarioId = 1)

        viewModel.nuevoRegistro()

        assertNull(viewModel.uiState.value.registrado)
        assertEquals("", viewModel.uiState.value.formulario.rut)
    }
}
