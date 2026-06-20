package com.example.contadordepasos

import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun detectorDePasos_cuenta_un_pico_cuando_supera_el_umbral() {
        val detector = DetectorDePasos(alfa = 1f, umbral = 1f, intervaloMinimoEntrePasosMs = 300L)

        detector.detectarPaso(floatArrayOf(0f, 0f, 0f), 0L)
        val detectado = detector.detectarPaso(floatArrayOf(0f, 0f, 2f), 400L)

        assertTrue(detectado)
    }

    @Test
    fun detectorDePasos_respeta_el_intervalo_minimo() {
        val detector = DetectorDePasos(alfa = 1f, umbral = 1f, intervaloMinimoEntrePasosMs = 300L)

        detector.detectarPaso(floatArrayOf(0f, 0f, 0f), 0L)
        val primerPaso = detector.detectarPaso(floatArrayOf(0f, 0f, 2f), 400L)
        detector.detectarPaso(floatArrayOf(0f, 0f, 0f), 500L)
        val segundoPaso = detector.detectarPaso(floatArrayOf(0f, 0f, 2f), 600L)

        assertTrue(primerPaso)
        assertFalse(segundoPaso)
    }
}
