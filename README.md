# Proyecto-Integrador

Desarrollo del proyecto integrador OjoDChakra, que se encarga de la detección de enfermedades de cultivos utilizando IA sin necesidad de una red local. Grupo conformado por: Olano Lizarbe Brayan, Santibañez Leon Jose e Yldefonso Solis Becker.

## Componentes

| Componente | Carpeta | Tecnología | Función |
|---|---|---|---|
| API y panel del agrónomo y del administrador | `admin-django/` | Django 4.2 y Django REST Framework | Modelos y migraciones, API del panel, roles y auditoría. Los modelos están en `admin-django/monitoreo/models.py`. |
| Panel web | `admin-react/` | React 19 y Vite | Pantallas del agrónomo y del administrador. Consume la API de Django por el proxy de Vite (`/api`). |
| API para la app móvil | `web-springboot/agricultor/agricultor/` | Spring Boot 3 y JPA | Parcelas, sesión del agricultor y comunicados para la app. |
| App móvil | `movil-kotlin/` | Kotlin y Android | Registro de parcelas, diagnóstico de plagas y notificaciones de comunicados. |

## Cómo ejecutar

Requisitos: Python 3.10 o superior, Node.js LTS, Java 21, MySQL (XAMPP) y Android Studio para la app.

Con todo el proyecto, desde la raíz en PowerShell (MySQL debe estar encendido en el puerto 3306):

```powershell
.\iniciar.ps1
```

El script abre Django en `http://127.0.0.1:8000`, React en `http://localhost:5173`, Spring Boot en `http://127.0.0.1:8080` y ejecuta `adb reverse` para que la app del emulador llegue a Spring.

Por componente:

```powershell
# Django
cd admin-django
pip install -r requirements.txt   # dentro de venv312
python manage.py migrate
python manage.py runserver

# React
cd admin-react
npm install
npm run dev

# Spring Boot
cd web-springboot\agricultor\agricultor
.\mvnw.cmd spring-boot:run
```

Pruebas y verificación:

```powershell
cd admin-django; python manage.py test monitoreo
cd admin-react; npm test; npm run lint; npm run build
cd web-springboot\agricultor\agricultor; .\mvnw.cmd test
```

`node_modules` y `dist` no se suben al repositorio (están en `admin-react/.gitignore`).

## Rutas

### API de Django (panel, sesión con cookie)

| Método | Ruta | Acción | Rol |
|---|---|---|---|
| GET | `/api/parcelas/` | Lista las parcelas. Admite búsqueda con `?search=texto` sobre nombre, cultivo, referencia y agricultor. | Agrónomo |
| GET | `/api/parcelas/<id>/historial/` | Diagnósticos de una parcela, con `?desde=` y `?hasta=` (AAAA-MM-DD). | Agrónomo |
| GET | `/api/alertas/` | Alertas de parcelas con plagas. | Agrónomo |
| GET | `/api/revisiones/` | Diagnósticos pendientes o revisados. | Agrónomo |
| POST | `/api/diagnosticos/<id>/revision/` | Confirma o corrige la revisión de un diagnóstico. | Agrónomo |
| POST | `/api/login/` y `/api/logout/` | Inicio y cierre de sesión. | Todos |
| GET | `/api/sesion/` | Datos de la sesión actual y su rol. | Todos |
| GET | `/api/usuarios/` y `/api/usuarios/<id>/` | Lista y detalle de agricultores. | Administrador |
| `/api/administracion/...` | Resumen, bloqueos, auditoría, agrónomos, brotes, rendimiento y comunicados. | Administrador |

### API de Spring Boot (app móvil, `X-Api-Key` y token Bearer)

| Método | Ruta | Acción |
|---|---|---|
| GET | `/api/parcelas?usuarioId=` | Parcelas del agricultor. |
| GET | `/api/parcelas/{id}` | Detalle de una parcela. |
| POST | `/api/parcelas` | Registra una parcela de forma idempotente. |
| GET | `/api/comunicados?usuarioId=` | Comunicados activos que le corresponden al agricultor. |

### Pantallas del panel (ruta por hash)

`#/resumen`, `#/alertas`, `#/parcelas` y `#/parcelas/<id>` (detalle con historial), `#/revisiones`, `#/usuarios` y `#/usuarios/<id>`, y para el administrador `#/administracion`, `#/brotes`, `#/equipo` y `#/comunicados`.

## Módulo de pago y servicios externos

El proyecto **no incluye pagos**: no tiene pedidos, carrito ni cobro, así que no hay pasarela de pago ni estados de pedido. Los datos que se guardan son usuarios, parcelas, diagnósticos, revisiones, comunicados y auditoría.

Servicios externos que usa hoy:

- **Open-Meteo** (pronóstico del clima). Lo consume la app móvil en `movil-kotlin/app/src/main/java/com/yldefonso/ojodchakra/red/ClienteClima.kt`.

Si el proyecto incluyera cobros, por ejemplo por la asesoría del agrónomo, la pasarela se invocaría cuando el agricultor confirma la compra. Django enviaría solo el monto, la moneda y el identificador del pedido; los datos de la tarjeta los captura la pasarela, nunca el proyecto. Los estados serían PENDIENTE, PAGADO, ENTREGADO y CANCELADO. Nunca se guardarían el número de tarjeta ni el código de seguridad.
