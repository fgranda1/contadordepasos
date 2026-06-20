# Contador de pasos

Este proyecto es una aplicacion Android sencilla que cuenta pasos usando el acelerometro del dispositivo.

La idea principal fue mantener el codigo facil de leer, con pocas piezas y sin capas innecesarias. En vez de usar sensores mas avanzados del sistema para pasos, la app lee directamente el acelerometro y aplica una regla simple para decidir cuando un movimiento se parece a un paso.

## Que hace la aplicacion

- Lee datos del acelerometro en tiempo real.
- Detecta pasos a partir del movimiento del telefono.
- Muestra en pantalla el conteo actual del dia.
- Guarda un registro diario de pasos.
- Permite reiniciar el conteo del dia actual.
- Permite borrar un registro diario especifico desde la interfaz.

## Video para simular pasos en el emulador

Si quieres probar la app desde el emulador y simular el movimiento del celular para generar pasos, puedes seguir este video:

- [Loom: como mover el celular desde el emulador para simular los pasos](https://www.loom.com/share/79ab2344c50f4b909a3511ba97828dbd?from_recorder=1&focus_title=1)

## Permisos necesarios

En la version actual no se pide ningun permiso especial en tiempo de ejecucion para contar pasos.

Esto pasa porque la app usa:

- `Sensor.TYPE_ACCELEROMETER`

El acelerometro forma parte de los sensores fisicos normales del dispositivo y Android permite leerlo sin pedir permisos al usuario.

### Aclaracion importante

Existe otro enfoque posible para contar pasos usando sensores como:

- `Sensor.TYPE_STEP_COUNTER`
- `Sensor.TYPE_STEP_DETECTOR`

En algunos proyectos, segun la version de Android y el enfoque elegido, puede ser necesario usar permisos relacionados con actividad fisica, por ejemplo `ACTIVITY_RECOGNITION`. Esta app no depende de eso porque no usa esos sensores. Todo el conteo se calcula manualmente a partir del acelerometro.

## Sensor usado

Se usa un solo sensor:

- acelerometro

El acelerometro entrega continuamente tres valores:

- `X`
- `Y`
- `Z`

Esos valores representan aceleracion en cada eje del dispositivo. Cuando el telefono se mueve al caminar, esos numeros cambian todo el tiempo.

## Como funciona la deteccion de pasos

La deteccion esta implementada en el archivo `DetectorDePasos.kt`.

La idea general es esta:

1. Android entrega muchos datos por segundo del acelerometro.
2. Esos datos incluyen tanto el movimiento real como la gravedad.
3. Primero se intenta separar la gravedad del movimiento util.
4. Luego se calcula que tan fuerte fue el movimiento total.
5. Si ese movimiento supera cierto umbral y paso suficiente tiempo desde el ultimo paso detectado, se cuenta un nuevo paso.

### Paso 1: leer los valores del acelerometro

Cada evento del sensor trae un arreglo con tres numeros:

- `valores[0]` para `X`
- `valores[1]` para `Y`
- `valores[2]` para `Z`

La app recibe esos datos en `onSensorChanged(...)` dentro de `MainActivity`.

### Paso 2: separar gravedad y movimiento

El acelerometro no solo mide el movimiento del usuario. Tambien "ve" la gravedad.

Por eso el detector usa una tecnica simple de filtrado:

- mantiene una estimacion de la gravedad en cada eje
- resta esa gravedad estimada al valor medido

Con eso se obtiene una aceleracion mas cercana al movimiento real del telefono.

En codigo, esa parte usa una variable llamada `alfa`.

`alfa` controla cuanto del valor anterior se conserva al actualizar la gravedad estimada:

```kotlin
gravedad[0] = alfa * gravedad[0] + (1 - alfa) * valores[0]
```

No hace falta conocer la formula en profundidad para entender la idea: el detector suaviza la señal para quedarse con la parte lenta como gravedad, y luego usa la diferencia como movimiento.

### Paso 3: calcular la magnitud del movimiento

Despues de quitar la gravedad, se calcula una sola medida que represente el movimiento total del telefono.

Para eso se combinan `X`, `Y` y `Z` con la formula de magnitud:

```text
magnitud = sqrt(x*x + y*y + z*z)
```

Esto permite trabajar con un solo numero en vez de analizar cada eje por separado.

## Paso 4: aplicar un umbral

La app compara esa magnitud con un valor minimo llamado `umbral`.

- si la magnitud no llega al umbral, no se considera paso
- si la magnitud lo supera, podria ser un paso

Esto evita contar pequeños movimientos o ruido del sensor.

## Paso 5: evitar contar el mismo paso varias veces

Cuando una persona da un paso, el movimiento puede producir varios cambios seguidos en el sensor.

Si solo se usara el umbral, un solo paso podria contarse dos o tres veces.

Para evitar eso, el detector usa dos reglas extra:

- solo cuenta cuando la señal pasa de "debajo del umbral" a "encima del umbral"
- exige un tiempo minimo entre pasos

Ese tiempo minimo esta guardado en:

- `intervaloMinimoEntrePasosMs`

En este proyecto vale `300` milisegundos.

Eso significa que si dos picos aparecen demasiado cerca en el tiempo, el segundo se ignora.

## Que tan exacto es este algoritmo

El algoritmo es simple y util para aprender, probar y entender el flujo completo de una app con sensores.

Tambien es importante saber sus limites:

- no todos los usuarios caminan igual
- la forma de llevar el telefono cambia la señal
- mover el telefono con la mano puede generar falsos positivos
- caminar muy suave puede producir falsos negativos

En otras palabras, funciona como una aproximacion razonable, no como un podometro medico o de produccion avanzada.

## Como se guardan los pasos

La app guarda los datos con `SharedPreferences`, que es una forma simple de persistir pares `clave -> valor`.

Se usa una clave por fecha, por ejemplo:

- `pasos_2026-06-20`

Y como valor se guarda un numero entero con la cantidad de pasos de ese dia.

Esto permite:

- recuperar el conteo del dia actual al abrir la app
- mostrar una lista de registros diarios anteriores
- reiniciar el conteo del dia actual
- borrar un dia puntual

No se usa base de datos porque para este caso era innecesario y agregaria complejidad sin aportar claridad.

## Como se actualiza la interfaz

La interfaz esta hecha con Jetpack Compose.

La pantalla principal muestra:

- los pasos del dia
- un texto de ayuda
- un boton para reiniciar el conteo
- una lista simple con el registro diario
- un boton `Borrar` para cada registro

Cada vez que se detecta un paso:

1. se incrementa el valor guardado
2. se actualiza el conteo actual
3. se refresca la lista de registros

El objetivo fue que la UI fuera funcional y clara, sin efectos ni componentes innecesarios.

## Estructura del proyecto

La parte principal del proyecto esta en:

```text
app/
  src/
    main/
      java/com/example/contadordepasos/
      res/
      AndroidManifest.xml
```

### Archivos mas importantes

- `app/src/main/java/com/example/contadordepasos/MainActivity.kt`
  - punto de entrada de la app
  - registra el sensor
  - recibe los eventos del acelerometro
  - actualiza la UI
  - guarda, reinicia y borra registros diarios

- `app/src/main/java/com/example/contadordepasos/DetectorDePasos.kt`
  - contiene la logica del algoritmo de deteccion de pasos
  - es una pieza separada para que la deteccion no quede mezclada con la pantalla

- `app/src/main/res/values/strings.xml`
  - contiene textos visibles para el usuario

- `app/src/main/AndroidManifest.xml`
  - define la configuracion basica de la aplicacion Android

- `app/build.gradle.kts`
  - configura la compilacion del modulo `app`
  - dependencias
  - versiones de SDK usadas por Android

- `app/src/test/java/com/example/contadordepasos/ExampleUnitTest.kt`
  - pruebas unitarias sencillas para el detector de pasos

## Archivos nuevos creados en este proyecto

Durante este trabajo se creo este archivo nuevo:

- `app/src/main/java/com/example/contadordepasos/DetectorDePasos.kt`

Y ahora tambien se agrega:

- `README.md`

Ademas se modificaron archivos ya existentes para integrar la funcionalidad:

- `app/src/main/java/com/example/contadordepasos/MainActivity.kt`
- `app/src/main/res/values/strings.xml`
- `app/build.gradle.kts`
- `app/src/test/java/com/example/contadordepasos/ExampleUnitTest.kt`

## Resumen tecnico corto

Si alguien quiere quedarse con la idea central, es esta:

- Android entrega aceleracion en `X`, `Y`, `Z`
- la app filtra la gravedad
- calcula la magnitud del movimiento
- si el pico supera un umbral y no ocurre demasiado cerca del anterior, cuenta un paso
- guarda el resultado por fecha usando `SharedPreferences`
- muestra el estado en una UI Compose muy simple

Ese es el sistema completo, sin servicios en segundo plano, sin base de datos y sin arquitectura compleja.
