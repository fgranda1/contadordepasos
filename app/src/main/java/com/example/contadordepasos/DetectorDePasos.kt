package com.example.contadordepasos

import kotlin.math.sqrt

class DetectorDePasos(
    private val alfa: Float = 0.8f,
    private val umbral: Float = 1.2f,
    private val intervaloMinimoEntrePasosMs: Long = 300L
) {

    private val gravedad = FloatArray(3)
    private var ultimoPasoEnMs = 0L
    private var estabaSobreElUmbral = false

    fun detectarPaso(valores: FloatArray, tiempoEnMs: Long): Boolean {
        if (valores.size < 3) {
            return false
        }

        gravedad[0] = alfa * gravedad[0] + (1 - alfa) * valores[0]
        gravedad[1] = alfa * gravedad[1] + (1 - alfa) * valores[1]
        gravedad[2] = alfa * gravedad[2] + (1 - alfa) * valores[2]

        val aceleracionX = valores[0] - gravedad[0]
        val aceleracionY = valores[1] - gravedad[1]
        val aceleracionZ = valores[2] - gravedad[2]
        val magnitud = sqrt(
            aceleracionX * aceleracionX +
                aceleracionY * aceleracionY +
                aceleracionZ * aceleracionZ
        )

        val superaElUmbral = magnitud > umbral
        val pasoTiempoSuficiente = tiempoEnMs - ultimoPasoEnMs >= intervaloMinimoEntrePasosMs
        val seDetectoPaso = superaElUmbral && !estabaSobreElUmbral && pasoTiempoSuficiente

        if (seDetectoPaso) {
            ultimoPasoEnMs = tiempoEnMs
        }

        estabaSobreElUmbral = superaElUmbral
        return seDetectoPaso
    }
}
