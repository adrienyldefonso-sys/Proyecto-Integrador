import shutil
import tempfile

from django.core.cache import cache
from django.core.files.uploadedfile import SimpleUploadedFile
from django.test import override_settings
from rest_framework.test import APITestCase

from .models import EventoAuditoria, SolicitudAgronomo, Usuario

CLAVE = "Cosecha-Segura-2026!"


def _constancia(nombre="constancia.pdf", contenido=b"%PDF-1.4 constancia de prueba"):
    return SimpleUploadedFile(nombre, contenido)


def _formulario(**cambios):
    datos = {
        "usuario": "agro.perez",
        "nombres": "Lucía",
        "apellidos": "Pérez Quispe",
        "correo": "lucia.perez@example.com",
        "clave": CLAVE,
        "confirmar_clave": CLAVE,
        "cip": "123456",
        "especialidad": "Fitopatología",
        "declaracion": "true",
        "constancia": _constancia(),
    }
    datos.update(cambios)
    return datos


class RegistroAgronomoTests(APITestCase):
    @classmethod
    def setUpClass(cls):
        super().setUpClass()
        cls._carpeta = tempfile.mkdtemp()
        cls._ajuste = override_settings(MEDIA_ROOT=cls._carpeta)
        cls._ajuste.enable()

    @classmethod
    def tearDownClass(cls):
        cls._ajuste.disable()
        shutil.rmtree(cls._carpeta, ignore_errors=True)
        super().tearDownClass()

    def setUp(self):
        cache.clear()  # el límite de solicitudes se guarda en la caché
        self.admin = Usuario.objects.create(username="admin", is_superuser=True, is_staff=True)
        self.agronomo = Usuario.objects.create(
            username="agronomo1", rol=Usuario.Rol.AGRONOMO, email="ocupado@example.com"
        )

    def registrar(self, **cambios):
        self.client.force_authenticate(None)  # el registro es público
        return self.client.post("/api/registro/agronomo/", _formulario(**cambios), format="multipart")

    def entrar(self, usuario, clave):
        return self.client.post(
            "/api/login/", {"usuario": usuario, "clave": clave, "como": "agronomo"}, format="json"
        )

    def test_el_registro_crea_una_cuenta_pendiente_e_inactiva(self):
        self.assertEqual(self.registrar().status_code, 201)
        cuenta = Usuario.objects.get(username="agro.perez")
        self.assertFalse(cuenta.is_active)
        self.assertEqual(cuenta.rol, Usuario.Rol.AGRONOMO)
        self.assertTrue(cuenta.check_password(CLAVE))
        solicitud = SolicitudAgronomo.objects.get(usuario=cuenta)
        self.assertEqual(solicitud.estado, SolicitudAgronomo.Estado.PENDIENTE)
        self.assertEqual(solicitud.cip, "123456")
        self.assertTrue(EventoAuditoria.objects.filter(accion="REGISTRO_AGRONOMO").exists())

    def test_la_cuenta_pendiente_no_entra_y_se_le_explica_por_que(self):
        self.registrar()
        respuesta = self.entrar("agro.perez", CLAVE)
        self.assertEqual(respuesta.status_code, 403)
        self.assertIn("pendiente", respuesta.json()["detail"])
        # Con una contraseña incorrecta sigue siendo un fallo normal de acceso
        self.assertEqual(self.entrar("agro.perez", "otra-clave-2026").status_code, 401)

    def test_los_datos_invalidos_no_crean_la_cuenta(self):
        casos = {
            "cip con letras": {"cip": "12A45"},
            "cip muy corto": {"cip": "123"},
            "claves distintas": {"confirmar_clave": "Otra-Clave-2026!"},
            "clave debil": {"clave": "123", "confirmar_clave": "123"},
            "sin declaracion": {"declaracion": "false"},
            "extension no permitida": {"constancia": _constancia("constancia.exe", b"MZ........")},
            "contenido que no es constancia": {"constancia": _constancia("constancia.pdf", b"hola mundo")},
            "constancia demasiado grande": {
                "constancia": _constancia("grande.pdf", b"%PDF-" + b"0" * (5 * 1024 * 1024))
            },
            "correo repetido": {"correo": "ocupado@example.com"},
        }
        for nombre, cambios in casos.items():
            with self.subTest(caso=nombre):
                self.assertEqual(self.registrar(**cambios).status_code, 400)
                self.assertFalse(Usuario.objects.filter(username="agro.perez").exists())

    def test_el_cip_no_se_repite(self):
        self.assertEqual(self.registrar().status_code, 201)
        otro = self.registrar(usuario="agro.otro", correo="otro@example.com", cip="123456")
        self.assertEqual(otro.status_code, 400)
        self.assertFalse(Usuario.objects.filter(username="agro.otro").exists())

    def test_el_administrador_aprueba_y_el_agronomo_entra(self):
        self.registrar()
        cuenta = Usuario.objects.get(username="agro.perez")
        solicitud = SolicitudAgronomo.objects.get(usuario=cuenta)

        self.client.force_authenticate(self.admin)
        pendientes = self.client.get("/api/administracion/solicitudes/?estado=PENDIENTE").json()
        self.assertEqual([s["usuario"] for s in pendientes], ["agro.perez"])

        respuesta = self.client.post(f"/api/administracion/solicitudes/{solicitud.pk}/aprobar/", {}, format="json")
        self.assertEqual(respuesta.status_code, 200)
        cuenta.refresh_from_db()
        solicitud.refresh_from_db()
        self.assertTrue(cuenta.is_active)
        self.assertEqual(solicitud.estado, SolicitudAgronomo.Estado.APROBADA)
        # El id llega de la base como texto; el del objeto en memoria es un UUID
        self.assertEqual(solicitud.revisado_por_id, str(self.admin.pk))
        self.assertTrue(EventoAuditoria.objects.filter(accion="SOLICITUD_APROBADA").exists())

        self.assertEqual(self.client.post(f"/api/administracion/solicitudes/{solicitud.pk}/aprobar/", {}, format="json").status_code, 400)

        self.client.force_authenticate(None)
        acceso = self.entrar("agro.perez", CLAVE)
        self.assertEqual(acceso.status_code, 200)
        self.assertTrue(acceso.json()["es_agronomo"])

    def test_el_administrador_rechaza_con_motivo_y_el_agronomo_lo_ve(self):
        self.registrar()
        solicitud = SolicitudAgronomo.objects.get(usuario__username="agro.perez")
        self.client.force_authenticate(self.admin)
        url = f"/api/administracion/solicitudes/{solicitud.pk}/rechazar/"
        self.assertEqual(self.client.post(url, {"motivo": ""}, format="json").status_code, 400)
        self.assertEqual(self.client.post(url, {"motivo": "Constancia ilegible"}, format="json").status_code, 200)

        solicitud.refresh_from_db()
        self.assertEqual(solicitud.estado, SolicitudAgronomo.Estado.RECHAZADA)
        self.assertFalse(Usuario.objects.get(username="agro.perez").is_active)
        self.assertTrue(EventoAuditoria.objects.filter(accion="SOLICITUD_RECHAZADA").exists())

        self.client.force_authenticate(None)
        respuesta = self.entrar("agro.perez", CLAVE)
        self.assertEqual(respuesta.status_code, 403)
        self.assertIn("Constancia ilegible", respuesta.json()["detail"])

    def test_no_se_activa_a_un_agronomo_sin_aprobar(self):
        self.registrar()
        cuenta = Usuario.objects.get(username="agro.perez")
        self.client.force_authenticate(self.admin)
        respuesta = self.client.post(f"/api/administracion/agronomos/{cuenta.pk}/estado/", {"activo": True}, format="json")
        self.assertEqual(respuesta.status_code, 400)
        cuenta.refresh_from_db()
        self.assertFalse(cuenta.is_active)

    def test_solo_el_administrador_revisa_y_ve_las_constancias(self):
        self.registrar()
        solicitud = SolicitudAgronomo.objects.get(usuario__username="agro.perez")
        self.client.force_authenticate(self.agronomo)
        self.assertEqual(self.client.get("/api/administracion/solicitudes/").status_code, 403)
        self.assertEqual(self.client.get(f"/api/administracion/solicitudes/{solicitud.pk}/constancia/").status_code, 403)
        self.assertEqual(self.client.post(f"/api/administracion/solicitudes/{solicitud.pk}/aprobar/", {}, format="json").status_code, 403)
        self.client.force_authenticate(None)
        self.assertEqual(self.client.get("/api/administracion/solicitudes/").status_code, 403)

    def test_la_constancia_se_muestra_al_administrador(self):
        self.registrar()
        solicitud = SolicitudAgronomo.objects.get(usuario__username="agro.perez")
        self.client.force_authenticate(self.admin)
        respuesta = self.client.get(f"/api/administracion/solicitudes/{solicitud.pk}/constancia/")
        self.assertEqual(respuesta.status_code, 200)
        self.assertEqual(respuesta["Content-Type"], "application/pdf")
        self.assertTrue(b"".join(respuesta.streaming_content).startswith(b"%PDF-"))

    def test_el_resumen_cuenta_las_solicitudes_pendientes(self):
        self.registrar()
        self.client.force_authenticate(self.admin)
        self.assertEqual(self.client.get("/api/administracion/resumen/").json()["solicitudes_pendientes"], 1)
