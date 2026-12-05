package com.pagoflex.app.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

// viewModelScope corre en Dispatchers.Main, que en la jvm no existe (es el hilo de la pantalla).
// esta regla lo cambia por uno de prueba antes de cada test y lo devuelve al terminar.
// con UnconfinedTestDispatcher el launch se ejecuta al tiro: al volver de la función ya está el estado.
//
// uso en la clase de prueba:
//   @get:Rule
//   val mainDispatcherRule = MainDispatcherRule()
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
