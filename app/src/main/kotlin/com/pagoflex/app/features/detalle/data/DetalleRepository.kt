package com.pagoflex.app.features.detalle.data

import com.pagoflex.app.core.network.RetrofitClient
import com.pagoflex.app.features.home.data.remote.dto.response.MiCompromisoResponse
import com.pagoflex.app.features.detalle.data.remote.DetalleApi
import retrofit2.create

/** Consulta un compromiso del usuario autenticado; pagabilidad y total son autoritativos. */
// la api llega por el constructor para poder probar con una falsa; en la app se usa la de RetrofitClient
class DetalleRepository(
    private val api: DetalleApi = RetrofitClient.retrofit.create<DetalleApi>()
) {

    suspend fun obtenerDetalle(folio: String): MiCompromisoResponse = api.detalle(folio)
}
