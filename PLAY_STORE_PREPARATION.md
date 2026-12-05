# MI JORNADA — preparación para Google Play

## Modelo comercial acordado

- **Gratis:** registrar jornadas y calcular únicamente el tiempo trabajado.
- **Premium (compra única, de por vida):** elimina la publicidad y desbloquea el cálculo de sueldo, tarifa por hora, anticipos, saldo pendiente, alarmas y recordatorios, calendario mensual, historial completo, resumen mensual y tareas.
- Identificador de producto previsto en Google Play Billing: `mi_jornada_premium_lifetime`.
- Tipo de producto: compra única no consumible (producto de pago permanente), no suscripción.

## Estado real de publicación

Este repositorio aún NO debe subirse a producción. Antes hacen falta:
1. Integrar Google Play Billing y validar la compra/restauración Premium.
2. Integrar publicidad con identificadores reales de AdMob y consentimiento/privacidad adecuados para el Espacio Económico Europeo. Durante desarrollo solo se deben usar anuncios de prueba.
3. Aplicar las restricciones Gratis/Premium en la interfaz y en todas las acciones, conservando los registros locales existentes.
4. Completar política de privacidad pública, declaración de Seguridad de datos, clasificación de contenido y ficha de tienda.
5. Generar y probar el Android App Bundle de release. La clave de carga debe conservarse de forma segura; Google Play App Signing puede gestionar la firma final.
6. Ejecutar pruebas de compra en una pista interna con usuarios de prueba.

## Ficha de tienda — borrador

**Nombre:** Mi Jornada Laboral

**Descripción breve:** Registra tus jornadas y controla tus horas de trabajo de forma sencilla.

**Descripción completa:**
Mi Jornada Laboral te ayuda a llevar un registro claro de tus horas de trabajo.

Con la versión gratuita puedes registrar tus jornadas y consultar el tiempo trabajado. Si activas Premium, desbloqueas las herramientas de gestión: cálculo de sueldo, tarifa por hora, anticipos, cantidades pendientes, alarmas y recordatorios, calendario mensual, historial, resumen de ganancias y tareas.

Premium se plantea como una compra única de por vida, sin cuotas mensuales y sin anuncios.

**Categoría sugerida:** Productividad.

## Reglas técnicas

- No cambiar el applicationId: `es.laloma729.mijornada`.
- Mantener la base SQLite y migrar con cuidado: no borrar ni reiniciar datos existentes.
- Mantener las alarmas ya implementadas y probarlas en Android/HyperOS.
- No declarar que hay compra, anuncios o funciones Premium operativas hasta completar y probar sus integraciones.
