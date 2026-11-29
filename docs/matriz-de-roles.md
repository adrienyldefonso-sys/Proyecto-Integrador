# Autenticación y autorización de OjoDChakra

## Conceptos

- **Autenticación:** verificar quién es el usuario. Se hace con usuario y contraseña. La app móvil recibe un token; el panel web usa una sesión con cookie.
- **Autorización:** decidir qué puede hacer ese usuario. Se revisa el rol y, además, que el recurso pertenezca a quien lo pide.

## Roles

| Rol | Dónde trabaja | Cómo entra |
|---|---|---|
| Agricultor | App móvil | Usuario y contraseña en la app. Recibe un token de 30 días. |
| Agrónomo | Panel web | Formulario de acceso del panel. Sesión con cookie. |
| Administrador | Panel web y Django admin | Igual que el agrónomo. Es superusuario. |

## Matriz de permisos

| Acción | Agricultor | Agrónomo | Administrador |
|---|:---:|:---:|:---:|
| Registrar parcelas y diagnósticos desde la app | Sí (solo propios) | No | No |
| Ver sus parcelas en la app | Sí (solo propias) | No | No |
| Pedir revisión de un diagnóstico | Sí (solo propios) | No | No |
| Entrar al panel web | No (403) | Sí | Sí |
| Ver alertas, ruta, parcelas e historial | No | Sí | Sí |
| Confirmar o corregir un diagnóstico | No | Sí | Sí |
| Ver usuarios y su actividad | No | Sí | Sí |
| Activar o desactivar una cuenta de agricultor | No | Sí | Sí |
| Cerrar las sesiones móviles de un agricultor | No | Sí | Sí |
| Entrar al Django admin | No | Solo si tiene la casilla de administración | Sí |
| Consultar el registro de auditoría | No | No | Sí |
| Configurar el sistema y los roles | No | No | Sí |

## Reglas de seguridad

1. **Solo agrónomos y superusuarios entran al panel.** Un agricultor con la contraseña correcta recibe 403 y el intento queda registrado como `LOGIN_RECHAZADO`.
2. **Un agricultor nunca es staff.** Al guardar la cuenta, Django fuerza `is_staff=False`, así no puede entrar al Django admin.
3. **Límite de intentos.** Cinco contraseñas incorrectas seguidas bloquean el usuario durante 5 minutos (respuesta 429). Un acceso correcto reinicia el conteo.
4. **Cookies de sesión seguras.** La cookie de sesión no es accesible desde JavaScript (`HttpOnly`) y tiene `SameSite=Lax`. Expira a las 8 horas o al cerrar el navegador.
5. **Protección CSRF.** El login y todos los cambios exigen el token CSRF.
6. **Permisos por objeto.** En la API móvil, cada consulta de parcelas o revisiones exige el token del dueño. Una parcela ajena responde 404, igual que una inexistente, para no revelar que existe.
7. **Tokens de cuentas desactivadas.** Si el agricultor está desactivado, su token deja de funcionar aunque no haya vencido.
8. **Auditoría.** Se registran en `EventoAuditoria`, con usuario, fecha, IP y origen: inicios de sesión correctos, fallidos, rechazados y bloqueados, cierres de sesión, y cambios sobre cuentas.

## Códigos de respuesta

- **401:** usuario o contraseña incorrectos, o token no válido.
- **403:** la cuenta no tiene el rol necesario para la acción.
- **404:** el recurso no existe o pertenece a otro usuario.
- **429:** demasiados intentos de inicio de sesión.

## Pruebas

- Django: `python manage.py test monitoreo.test_seguridad`
  - Login de agrónomo correcto y registrado con IP.
  - Agricultor rechazado aunque la contraseña sea correcta.
  - Clave incorrecta (401) y bloqueo tras cinco fallos (429).
  - El acceso correcto reinicia el conteo.
  - Cookie `HttpOnly` y `SameSite=Lax`.
  - El login exige token CSRF.
  - Logout cierra la sesión.
  - Cuenta desactivada pierde la sesión.
  - Agricultor sin acceso al panel (403) en alertas, usuarios y métricas.
  - Agricultor nunca queda como staff.
  - Cambios sobre cuentas quedan auditados.
- Spring: la verificación de parcelas por dueño y de tokens desactivados aún no tiene pruebas automáticas. Pendiente antes de la entrega.
