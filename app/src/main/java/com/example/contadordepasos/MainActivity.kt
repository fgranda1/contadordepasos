package com.example.contadordepasos

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.verticalScroll
import com.example.contadordepasos.ui.theme.ContadorDePasosTheme
import java.time.LocalDate

class MainActivity : ComponentActivity(), SensorEventListener {

    private lateinit var administradorSensores: SensorManager
    private var acelerometro: Sensor? = null
    private val detectorDePasos = DetectorDePasos()
    private lateinit var almacenPasosDiarios: AlmacenPasosDiarios

    private var cantidadDePasos by mutableIntStateOf(0)
    private var mensajeDeEstado by mutableStateOf("")
    private val registroDiario = mutableStateListOf<RegistroDiario>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        administradorSensores = getSystemService(SENSOR_SERVICE) as SensorManager
        acelerometro = administradorSensores.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        almacenPasosDiarios = AlmacenPasosDiarios(this)

        actualizarDatos()
        mensajeDeEstado = if (acelerometro == null) {
            getString(R.string.sensor_not_available)
        } else {
            getString(R.string.sensor_ready)
        }

        enableEdgeToEdge()
        setContent {
            ContadorDePasosTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    PantallaContadorDePasos(
                        pasos = cantidadDePasos,
                        estado = mensajeDeEstado,
                        registros = registroDiario,
                        alReiniciarConteo = ::reiniciarConteoDeHoy,
                        alBorrarRegistro = ::borrarRegistroDiario,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        actualizarDatos()

        acelerometro?.let {
            administradorSensores.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onPause() {
        super.onPause()
        administradorSensores.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type != Sensor.TYPE_ACCELEROMETER) {
            return
        }

        val tiempoEnMs = event.timestamp / 1_000_000L
        if (detectorDePasos.detectarPaso(event.values, tiempoEnMs)) {
            cantidadDePasos = almacenPasosDiarios.incrementarPasos()
            actualizarRegistroDiario()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun actualizarDatos() {
        cantidadDePasos = almacenPasosDiarios.obtenerPasosDeHoy()
        actualizarRegistroDiario()
    }

    private fun actualizarRegistroDiario() {
        registroDiario.clear()
        registroDiario.addAll(almacenPasosDiarios.obtenerRegistros())
    }

    private fun reiniciarConteoDeHoy() {
        almacenPasosDiarios.reiniciarPasosDeHoy()
        actualizarDatos()
    }

    private fun borrarRegistroDiario(fecha: String) {
        almacenPasosDiarios.borrarRegistro(fecha)
        actualizarDatos()
    }
}

private class AlmacenPasosDiarios(context: Context) {

    private val preferencias = context.getSharedPreferences("pasos_diarios", MODO_PRIVADO)

    fun obtenerPasosDeHoy(): Int {
        val hoy = LocalDate.now().toString()
        val diaGuardado = preferencias.getString(CLAVE_DIA_ACTUAL, null)

        if (diaGuardado != hoy) {
            preferencias.edit().putString(CLAVE_DIA_ACTUAL, hoy).apply()
        }

        return preferencias.getInt(claveDePasos(hoy), 0)
    }

    fun incrementarPasos(): Int {
        val hoy = LocalDate.now().toString()
        val pasosActuales = obtenerPasosDeHoy() + 1

        preferencias.edit()
            .putString(CLAVE_DIA_ACTUAL, hoy)
            .putInt(claveDePasos(hoy), pasosActuales)
            .apply()

        return pasosActuales
    }

    fun reiniciarPasosDeHoy() {
        val hoy = LocalDate.now().toString()
        preferencias.edit()
            .putString(CLAVE_DIA_ACTUAL, hoy)
            .putInt(claveDePasos(hoy), 0)
            .apply()
    }

    fun borrarRegistro(fecha: String) {
        preferencias.edit()
            .remove(claveDePasos(fecha))
            .apply()
    }

    fun obtenerRegistros(): List<RegistroDiario> {
        return preferencias.all
            .mapNotNull { (clave, valor) ->
                if (!clave.startsWith(PREFIJO_CLAVE_PASOS)) {
                    return@mapNotNull null
                }

                val fecha = clave.removePrefix(PREFIJO_CLAVE_PASOS)
                val pasos = valor as? Int ?: return@mapNotNull null
                RegistroDiario(fecha = fecha, pasos = pasos)
            }
            .sortedByDescending { it.fecha }
    }

    private fun claveDePasos(dia: String): String = "pasos_$dia"

    companion object {
        private const val CLAVE_DIA_ACTUAL = "dia_actual"
        private const val MODO_PRIVADO = Context.MODE_PRIVATE
        private const val PREFIJO_CLAVE_PASOS = "pasos_"
    }
}

private data class RegistroDiario(
    val fecha: String,
    val pasos: Int
)

@Composable
private fun PantallaContadorDePasos(
    pasos: Int,
    estado: String,
    registros: List<RegistroDiario>,
    alReiniciarConteo: () -> Unit,
    alBorrarRegistro: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Spacer(modifier = Modifier.weight(1f, fill = false))
        Text(text = "Pasos de hoy", style = MaterialTheme.typography.titleLarge)
        Text(text = pasos.toString(), fontSize = 56.sp, fontWeight = FontWeight.Bold)
        Text(text = estado, style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(onClick = alReiniciarConteo) {
            Text("Reiniciar conteo")
        }

        Spacer(modifier = Modifier.padding(top = 8.dp))
        Text(text = "Registro diario", style = MaterialTheme.typography.titleMedium)

        if (registros.isEmpty()) {
            Text(
                text = "Todavia no hay dias registrados",
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            registros.forEach { registro ->
                FilaRegistroDiario(
                    registro = registro,
                    alBorrar = { alBorrarRegistro(registro.fecha) }
                )
            }
        }
    }
}

@Composable
private fun FilaRegistroDiario(
    registro: RegistroDiario,
    alBorrar: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = registro.fecha,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "${registro.pasos} pasos",
            style = MaterialTheme.typography.bodySmall
        )
        TextButton(onClick = alBorrar) {
            Text("Borrar")
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun VistaPreviaPantallaContadorDePasos() {
    ContadorDePasosTheme {
        PantallaContadorDePasos(
            pasos = 1234,
            estado = "Sensor listo",
            registros = listOf(
                RegistroDiario("2026-06-20", 1234),
                RegistroDiario("2026-06-19", 987),
                RegistroDiario("2026-06-18", 432)
            ),
            alReiniciarConteo = {},
            alBorrarRegistro = {}
        )
    }
}
