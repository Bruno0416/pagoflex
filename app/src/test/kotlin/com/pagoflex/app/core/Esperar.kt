package com.pagoflex.app.core

// algunas llamadas terminan en otro hilo (retrofit, Dispatchers.IO): la prueba espera,
// como máximo 3 segundos, a que se cumpla la condición antes de revisar el estado
fun esperarHasta(condicion: () -> Boolean) {
    val limite = System.currentTimeMillis() + 3_000
    while (!condicion()) {
        check(System.currentTimeMillis() < limite) { "La condición no se cumplió a tiempo" }
        Thread.sleep(5)
    }
}
