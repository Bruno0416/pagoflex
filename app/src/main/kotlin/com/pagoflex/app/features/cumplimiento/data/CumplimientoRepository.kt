package com.pagoflex.app.features.cumplimiento.data

import com.pagoflex.app.core.network.RetrofitClient
import com.pagoflex.app.features.cumplimiento.data.remote.CumplimientoApi
import com.pagoflex.app.features.cumplimiento.data.remote.dto.response.CumplimientoResponse
import retrofit2.create

// la api llega por el constructor para poder probar con una falsa; en la app se usa la de RetrofitClient
class CumplimientoRepository(
    private val api: CumplimientoApi = RetrofitClient.retrofit.create<CumplimientoApi>()
) {

    suspend fun obtenerCumplimiento(): CumplimientoResponse = api.obtener()
}
