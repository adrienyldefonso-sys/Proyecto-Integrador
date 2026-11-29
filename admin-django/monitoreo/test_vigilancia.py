from datetime import timedelta
from unittest import TestCase

from django.utils import timezone
from rest_framework.test import APITestCase

from .brotes import PLAGA_TIZON, agrupar_focos, construir_respuesta
from .geo import distancia_km
from .models import Comunicado, Diagnostico, EventoAuditoria, Parcela, Usuario


class DistanciaTests(TestCase):
    def test_un_grado_de_longitud_en_el_ecuador_son_unos_111_km(self):
        self.assertAlmostEqual(distancia_km(0, 0, 0, 1), 111.19, delta=0.5)

    def test_el_mismo_punto_da_cero(self):
        self.assertEqual(distancia_km(-12.0, -77.0, -12.0, -77.0), 0)


def _punto(id_, lat, lon, dias=0):
    return {
        "id": id_,
        "nombre": f"Lote {id_}",
        "agricultor": "juan",
        "latitud": lat,
        "longitud": lon,
        "fecha": timezone.now() - timedelta(days=dias),
        "detecciones": 1,
        "confirmadas": 0,
    }


class AgruparFocosTests(TestCase):
    def test_reune_parcelas_cercanas_y_deja_fuera_las_lejanas(self):
        puntos = [
            _punto("a", -12.0000, -77.0000),
            _punto("b", -12.0010, -77.0005),
            _punto("c", -12.0020, -77.0000),
            _punto("lejos", -12.5, -77.5),
        ]
        grupos, asignacion = agrupar_focos(puntos, km=1.0, minimo=2)
        self.assertEqual(len(grupos), 1)
        self.assertEqual({p["id"] for p in grupos[0]}, {"a", "b", "c"})
        self.assertNotIn("lejos", asignacion)

    def test_una_sola_parcela_no_forma_foco(self):
        grupos, _ = agrupar_focos([_punto("a", -12.0, -77.0)], km=1.0, minimo=2)
        self.assertEqual(grupos, [])

    def test_con_cuatro_parcelas_el_foco_es_de_nivel_alto(self):
        puntos = [_punto(str(i), -12.0 + i * 0.001, -77.0) for i in range(4)]
        respuesta = construir_respuesta(puntos, km=1.0, minimo=2)
        self.assertEqual(respuesta["focos"][0]["nivel"], "ALTA")
        self.assertEqual(respuesta["focos"][0]["parcelas"], 4)

    def test_con_tres_parcelas_el_foco_es_de_nivel_medio(self):
        puntos = [_punto(str(i), -12.0 + i * 0.001, -77.0) for i in range(3)]
        respuesta = construir_respuesta(puntos, km=1.0, minimo=2)
        self.assertEqual(respuesta["focos"][0]["nivel"], "MEDIA")


class BrotesEndpointTests(APITestCase):
    def setUp(self):
        self.admin = Usuario.objects.create(username="admin", is_superuser=True, is_staff=True)
        self.agronomo = Usuario.objects.create(username="agronomo1", rol=Usuario.Rol.AGRONOMO, is_staff=True)
        self.juan = Usuario.objects.create(username="juan", rol=Usuario.Rol.AGRICULTOR)
        for i in range(3):
            parcela = Parcela.objects.create(
                usuario=self.juan, nombre=f"Lote {i}", latitud=-12.0 + i * 0.001, longitud=-77.0
            )
            Diagnostico.objects.create(
                usuario=self.juan, parcela=parcela, plaga_detectada=PLAGA_TIZON, confianza=0.9
            )
        sana = Parcela.objects.create(usuario=self.juan, nombre="Sana", latitud=-12.0, longitud=-77.0)
        Diagnostico.objects.create(
            usuario=self.juan, parcela=sana, plaga_detectada="Potato___healthy", confianza=0.9
        )

    def test_solo_el_administrador_ve_los_focos(self):
        self.client.force_authenticate(self.agronomo)
        self.assertEqual(self.client.get("/api/administracion/brotes/").status_code, 403)

        self.client.force_authenticate(self.admin)
        respuesta = self.client.get("/api/administracion/brotes/")
        self.assertEqual(respuesta.status_code, 200)
        datos = respuesta.json()
        self.assertEqual(len(datos["focos"]), 1)
        self.assertEqual(datos["focos"][0]["parcelas"], 3)
        self.assertEqual(datos["parcelas_afectadas"], 3)

    def test_parametros_fuera_de_rango_responden_400(self):
        self.client.force_authenticate(self.admin)
        self.assertEqual(self.client.get("/api/administracion/brotes/?dias=abc").status_code, 400)
        self.assertEqual(self.client.get("/api/administracion/brotes/?dias=0").status_code, 400)


class RendimientoTests(APITestCase):
    def setUp(self):
        self.admin = Usuario.objects.create(username="admin", is_superuser=True, is_staff=True)
        self.agronomo = Usuario.objects.create(username="agronomo1", rol=Usuario.Rol.AGRONOMO, is_staff=True)
        self.juan = Usuario.objects.create(username="juan", rol=Usuario.Rol.AGRICULTOR)
        parcela = Parcela.objects.create(usuario=self.juan, nombre="Lote")
        ahora = timezone.now()
        E = Diagnostico.EstadoRevision
        Diagnostico.objects.create(
            usuario=self.juan, parcela=parcela, plaga_detectada=PLAGA_TIZON, confianza=0.9,
            estado_revision=E.CONFIRMADA, revisado_por=self.agronomo,
            fecha_captura=ahora - timedelta(hours=5), fecha_revision=ahora - timedelta(hours=3),
        )
        Diagnostico.objects.create(
            usuario=self.juan, parcela=parcela, plaga_detectada=PLAGA_TIZON, confianza=0.8,
            estado_revision=E.CORREGIDA, revisado_por=self.agronomo,
            fecha_captura=ahora - timedelta(hours=10), fecha_revision=ahora - timedelta(hours=4),
        )
        Diagnostico.objects.create(
            usuario=self.juan, parcela=parcela, plaga_detectada=PLAGA_TIZON, confianza=0.7,
            estado_revision=E.SOLICITADA, fecha_captura=ahora - timedelta(hours=60),
        )

    def test_resume_el_trabajo_de_cada_agronomo(self):
        self.client.force_authenticate(self.admin)
        datos = self.client.get("/api/administracion/rendimiento/").json()
        agronomo = next(a for a in datos["agronomos"] if a["usuario"] == "agronomo1")
        self.assertEqual(agronomo["revisadas"], 2)
        self.assertEqual(agronomo["confirmadas"], 1)
        self.assertEqual(agronomo["corregidas"], 1)
        self.assertEqual(agronomo["tiempo_medio_horas"], 4.0)
        self.assertEqual(datos["pendientes"], 1)
        self.assertEqual(datos["vencidas"], 1)
        self.assertEqual(datos["estados"], {"confirmadas": 1, "corregidas": 1, "pendientes": 1})

    def test_solo_el_administrador_lo_ve(self):
        self.client.force_authenticate(self.agronomo)
        self.assertEqual(self.client.get("/api/administracion/rendimiento/").status_code, 403)


class ComunicadosTests(APITestCase):
    def setUp(self):
        self.admin = Usuario.objects.create(username="admin", is_superuser=True, is_staff=True)
        self.agronomo = Usuario.objects.create(username="agronomo1", rol=Usuario.Rol.AGRONOMO, is_staff=True)
        self.client.force_authenticate(self.admin)

    def _crear(self, **datos):
        base = {"titulo": "Revisa tus lotes", "mensaje": "Se reportan casos de tizón en la zona."}
        base.update(datos)
        return self.client.post("/api/administracion/comunicados/", base, format="json")

    def test_crea_un_aviso_para_todos_y_queda_auditado(self):
        respuesta = self._crear(alcance="TODOS")
        self.assertEqual(respuesta.status_code, 201)
        self.assertEqual(respuesta.json()["alcance"], "TODOS")
        self.assertTrue(
            EventoAuditoria.objects.filter(accion="COMUNICADO_CREADO", usuario_id=str(self.admin.id)).exists()
        )

    def test_una_zona_exige_coordenadas_y_radio(self):
        respuesta = self._crear(alcance="ZONA")
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("zona", respuesta.json())

    def test_una_zona_valida_se_crea(self):
        respuesta = self._crear(alcance="ZONA", latitud=-12.05, longitud=-77.04, radio_km=2)
        self.assertEqual(respuesta.status_code, 201)
        self.assertEqual(respuesta.json()["radio_km"], 2.0)

    def test_el_radio_tiene_limite(self):
        respuesta = self._crear(alcance="ZONA", latitud=-12.05, longitud=-77.04, radio_km=80)
        self.assertEqual(respuesta.status_code, 400)
        self.assertIn("radio_km", respuesta.json())

    def test_desactivar_un_aviso(self):
        aviso = Comunicado.objects.create(titulo="Antiguo", mensaje="Ya no aplica")
        respuesta = self.client.post(f"/api/administracion/comunicados/{aviso.pk}/desactivar/")
        self.assertEqual(respuesta.status_code, 200)
        aviso.refresh_from_db()
        self.assertFalse(aviso.activo)

    def test_solo_el_administrador_los_gestiona(self):
        self.client.force_authenticate(self.agronomo)
        self.assertEqual(self.client.get("/api/administracion/comunicados/").status_code, 403)
        self.assertEqual(self._crear(alcance="TODOS").status_code, 403)
