# Seguridad del proyecto

## Canal de comunicación

Para comunicar una vulnerabilidad de forma privada, contacta con el titular del proyecto a través del correo de soporte que se publique en la ficha oficial de Google Play. No publiques detalles explotables en incidencias públicas.

## Reglas para colaboradores

- No incluir contraseñas, tokens, claves API privadas ni archivos de firma en el código.
- No subir archivos `.jks`, `.keystore`, `.pem`, `.p12`, credenciales de Google ni archivos locales de configuración.
- Los secretos de compilación deben almacenarse exclusivamente como GitHub Actions Secrets.
- No aceptar cambios que alteren el identificador `es.laloma729.mijornada` sin autorización del titular.
- No introducir SDK de publicidad, analítica o compras sin revisar permisos, privacidad y dependencias.
- Toda compra Premium debe verificarse con Google Play Billing; nunca confiar en una preferencia local editable para conceder Premium.

## Usuarios

La aplicación no debe solicitar datos que no sean necesarios para sus funciones. Los registros de jornada deben permanecer locales salvo que una función de sincronización se diseñe, documente y autorice expresamente.

## Incidentes

Ante una sospecha de filtración de claves, revocar o rotar inmediatamente el secreto afectado desde el proveedor correspondiente, revisar el historial de acciones y generar una nueva clave de carga si procede.
