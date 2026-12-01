# Autenticación y autorización de OjoDChakra

## Conceptos

- **Autenticación:** verificar quién es el usuario. Se hace con usuario y contraseña. La app móvil recibe un token; el panel web y `/admin/` usan una sesión con cookie.
- **Autorización:** decidir qué puede hacer ese usuario. Se revisa el rol y, además, que el recurso pertenezca a quien lo pide.

## Roles

| Rol | Dónde trabaja | Cómo entra |
|---|---|---|
| Agricultor | App móvil (API Spring) | Usuario y contraseña en la app. Recibe un token de 30 días. |
| Agrónomo | Panel React (API Django) | Formulario de acceso del panel. Sesión con cookie. |
| Administrador de datos | `/admin/` de Django (grupo "Administrador de datos") | Rol "Administrador de datos", casilla de staff y en el grupo. No entra al panel React. |
| Administrador | Panel React y `/admin/` | Superusuario. |

## Matriz de permisos

| Acción | Agricultor | Agrónomo | Admin. de datos | Administrador |
|---|:---:|:---:|:---:|:---:|
| Registrar parcelas y diagnósticos desde la app | Sí (solo propios) | No | No | No |
| Ver sus parcelas en la app (incluidas las asignadas) | Sí | No | No | No |
| Pedir revisión de un diagnóstico | Sí (solo propios) | No | No | No |
| Entrar al panel React | No (403) | Sí (su panel) | No (403) | Sí (su apartado) |
| Ver alertas, ruta, parcelas e historial | No | Sí | No | No |
| Confirmar o corregir la revisión de un diagnóstico | No | Sí | No | No |
| Crear parcelas y asignarlas a un agricultor | No | No | Sí (en `/admin/`) | Sí |
| Editar parcelas | No | No | Sí (en `/admin/`) | Sí |
| Corregir datos de un diagnóstico (no la revisión) | No | No | Sí (en `/admin/`) | Sí |
| Borrar parcelas o diagnósticos | No | No | No | Sí |
| Ver agricultores (solo lectura) | No | No | Sí (en `/admin/`) | Sí (en Usuarios) |
| Activar o desactivar una cuenta de agricultor | No | No | No | Sí |
| Cerrar las sesiones móviles de un agricultor | No | No | No | Sí |
| Ver cuentas bloqueadas y desbloquearlas | No | No | No | Sí |
| Consultar y exportar la auditoría de accesos | No | No | No | Sí |
| Activar o desactivar agrónomos | No | No | No | Sí |
| Pedir acceso como agrónomo con su constancia (formulario público) | No | Sí, queda pendiente hasta aprobación | No | No |
| Aprobar o rechazar solicitudes de agrónomos y ver sus constancias | No | No | No | Sí |
| Ver el resumen de calidad de los datos | No | No | No | Sí |
| Ver los focos de tizón por zona (vigilancia de brotes) | No | No | No | Sí |
| Ver el rendimiento del equipo de agrónomos | No | No | No | Sí |
| Crear, listar y desactivar comunicados a agricultores | No | No | No | Sí |
| Ver el mapa de parcelas de todos los agricultores para elegir la zona de un comunicado | No | No | No | Sí |
| Recibir comunicados como notificación en la app | Sí (si llega a su zona o a todos) | No | No | No |
| Cambiar roles y crear superusuarios | No | No | No | Sí (en `/admin/`) |

## Reglas de seguridad

1. **Cada rol tiene su apartado.** El agrónomo ve Resumen, Alertas, Parcelas y Revisiones. El administrador ve su sección Administración y Usuarios, y no las pantallas del agrónomo. Cada endpoint exige su rol: el superusuario no pasa las verificaciones del agrónomo. Un agricultor con la contraseña correcta recibe 403 y el intento queda registrado como `LOGIN_RECHAZADO`. El administrador de datos también recibe 403.
2. **`/admin/` es solo para superusuarios y para el grupo "Administrador de datos".** El agrónomo no entra aunque tenga la casilla de staff: el acceso lo decide el grupo, no la casilla.
3. **Un agricultor nunca es staff.** Al guardar la cuenta, Django fuerza `is_staff=False`.
4. **Límite de intentos.** Tres contraseñas incorrectas seguidas bloquean la cuenta 5 minutos (respuesta 429). El bloqueo se guarda en la base de datos, así el administrador puede verlo y liberarlo. Un acceso correcto reinicia el conteo.
5. **Cookies de sesión seguras.** La cookie de sesión no es accesible desde JavaScript (`HttpOnly`) y tiene `SameSite=Lax`. Expira a las 8 horas o al cerrar el navegador.
6. **Protección CSRF.** El login y todos los cambios exigen el token CSRF.
7. **Permisos por objeto.** En la API móvil, cada consulta de parcelas o revisiones exige el token del dueño. Una parcela ajena responde 404, igual que una inexistente.
8. **Tokens de cuentas desactivadas.** Si el agricultor está desactivado, su token deja de funcionar aunque no haya vencido. Lo mismo pasa con la sesión de un agrónomo desactivado.
9. **El administrador de datos no revisa diagnósticos.** En `/admin/` no puede tocar la revisión, la etiqueta validada ni la observación del agrónomo.
10. **Auditoría.** Cada acción sensible queda en `EventoAuditoria` con usuario, fecha, IP y origen: accesos (correctos, fallidos, rechazados y bloqueados), cierres de sesión, cambios de cuentas, desbloqueos, cambios de agrónomos, y altas o ediciones de parcelas y diagnósticos desde `/admin/`.
11. **CSV sin fórmulas.** Las exportaciones escapan las celdas que empiezan con `=`, `+`, `-` o `@` para que Excel no las ejecute.
12. **Parcelas asignadas.** Una parcela creada por el administrador de datos pertenece al agricultor (campo `usuario`) y guarda quién la creó (campo `creada_por`). El agricultor la ve como suya en la app. La app no tiene pantalla para editar parcelas (solo consulta y registra), y la API de Spring tampoco expone edición ni borrado. Por eso no hay nada que bloquear: los cambios de una parcela se hacen en `/admin/`, con permisos del administrador de datos.

13. **Comunicados.** El administrador los crea para todos los agricultores o para una zona (centro y radio). La app los descarga en cada sincronización de fondo, con conexión, y muestra como notificación solo los que no ha visto. La primera sincronización marca los existentes como vistos, para no notificar avisos antiguos. Si el usuario no concede el permiso de notificaciones (Android 13 y superior), la app sigue sincronizando sin mostrarlas.

14. **Registro de agrónomos.** La solicitud crea una cuenta inactiva: no puede entrar al panel ni a la app hasta que el administrador la apruebe. Si la contraseña es correcta, el login explica el estado (pendiente o rechazada) y ese intento no cuenta como fallo. El administrador no puede activar a un agrónomo sin aprobar su solicitud. La constancia solo la ve el administrador, por una vista autenticada. El formulario acepta hasta 20 solicitudes por hora desde una misma IP.

## Códigos de respuesta

- **400:** datos mal escritos (por ejemplo, una fecha que no sigue AAAA-MM-DD).
- **401:** usuario o contraseña incorrectos, o token no válido.
- **403:** la cuenta no tiene el rol necesario para la acción.
- **404:** el recurso no existe, pertenece a otro usuario o no tiene bloqueos que quitar.
- **429:** demasiados intentos de inicio de sesión.

## Pruebas

- Django: `python manage.py test monitoreo`
  - `test_seguridad`: login correcto y registrado con IP, agricultor rechazado, clave incorrecta (401), bloqueo tras tres fallos (429), reinicio del conteo, cookie `HttpOnly` y `SameSite=Lax`, CSRF, logout y pérdida de sesión al desactivar.
  - `test_administracion`: solo el administrador ve el resumen, bloqueos listados y desbloqueados, auditoría filtrada y exportada, fechas mal escritas (400), agrónomos desactivables sin tocarse a sí mismo, y acceso a `/admin/` solo para el grupo de datos y el superusuario.
  - `test_usuarios_api`: lista de agricultores y cierre de sesiones móviles solo para el administrador.
  - `test_roles`: cada rol solo llega a sus endpoints y la sesión indica el rol correcto.
  - `tests.py`: el superusuario recibe 403 en las consultas del agrónomo.
  - `test_vigilancia`: distancia en km, agrupación de focos por cercanía y tizón, endpoints de brotes, rendimiento y comunicados, validación de datos y permisos (solo administrador).
- Spring: `ComunicadoServicioTest` (alcance a todos o por zona, y distancia).
- React: `npm test` (incluye `ruta.administracion.test.js`, `graficos.test.js` y `mapa.test.js`) y `npm run build`.
