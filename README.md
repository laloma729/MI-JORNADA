# MI-JORNADA

Aplicación Android nativa y offline para registrar jornadas, pausas, servicios, cobros y resúmenes.

## Funciones
- Iniciar, pausar, reanudar y finalizar una jornada.
- Base de datos SQLite local: funciona sin conexión y conserva los registros.
- Historial con horas de inicio y fin.
- Cálculo de tiempo efectivo descontando pausas.
- Registro de cobros y notas al finalizar.
- Resumen de horas del día y últimos siete días.
- Compilación automática del APK mediante GitHub Actions.

## Compilar
Requiere JDK 17 y Gradle 8.9: `gradle assembleDebug`

APK: `app/build/outputs/apk/debug/app-debug.apk`
Paquete: `es.laloma729.mijornada`
