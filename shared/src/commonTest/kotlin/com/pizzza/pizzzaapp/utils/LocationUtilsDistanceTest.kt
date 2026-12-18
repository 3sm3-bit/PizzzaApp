package com.pizzza.pizzzaapp.utils

import kotlin.test.Test
import kotlin.test.assertEquals

/** LocationUtils: distancia entre coordenadas y casos límite del precio por km. */
class LocationUtilsDistanceTest {

    @Test
    fun el_mismo_punto_esta_a_0_km() {
        assertEquals(0.0, LocationUtils.calculateDistanceInKm(-12.05, -77.04, -12.05, -77.04))
    }

    @Test
    fun un_grado_de_longitud_en_el_ecuador_son_unos_111_km() {
        assertEquals(111.19, LocationUtils.calculateDistanceInKm(0.0, 0.0, 0.0, 1.0), absoluteTolerance = 0.01)
    }

    @Test
    fun la_distancia_es_la_misma_en_los_dos_sentidos() {
        val ida = LocationUtils.calculateDistanceInKm(-12.05, -77.04, -12.10, -77.00)
        val vuelta = LocationUtils.calculateDistanceInKm(-12.10, -77.00, -12.05, -77.04)

        assertEquals(ida, vuelta, absoluteTolerance = 1e-9)
    }

    @Test
    fun a_0_km_se_cobra_el_minimo_de_1_km() {
        assertEquals(40.0, LocationUtils.calculateDeliveryPrice(0.0, 40.0))
    }

    @Test
    fun el_precio_final_se_redondea() {
        // 2 km × 12.3 = 24.6 → 25
        assertEquals(25.0, LocationUtils.calculateDeliveryPrice(1.5, 12.3))
    }
}
