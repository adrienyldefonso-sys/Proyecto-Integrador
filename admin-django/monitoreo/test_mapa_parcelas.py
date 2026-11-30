from django.urls import reverse
from rest_framework.test import APITestCase

from .models import Parcela, Usuario


class MapaParcelasTests(APITestCase):
    def setUp(self):
        self.administrador = Usuario.objects.create_superuser(username="admin", password="x")
        self.agronomo = Usuario.objects.create_user(
            username="agro", password="x", rol=Usuario.Rol.AGRONOMO
        )
        self.agricultor = Usuario.objects.create_user(
            username="agri", password="x", first_name="Ana", last_name="Quispe"
        )
        Parcela.objects.create(
            usuario=self.agricultor, nombre="Chacra A", cultivo="Papa", latitud=-12.0, longitud=-77.0
        )
        Parcela.objects.create(usuario=self.agricultor, nombre="Sin ubicacion")

    def test_el_administrador_recibe_solo_las_parcelas_con_ubicacion(self):
        self.client.force_authenticate(self.administrador)
        respuesta = self.client.get(reverse("admin-parcelas"))
        self.assertEqual(respuesta.status_code, 200)
        datos = respuesta.json()
        self.assertEqual([parcela["nombre"] for parcela in datos], ["Chacra A"])
        self.assertEqual(datos[0]["agricultor"], "Ana Quispe")
        self.assertEqual(datos[0]["latitud"], -12.0)
        self.assertEqual(datos[0]["usuario_id"], str(self.agricultor.id))

    def test_el_agronomo_no_ve_el_mapa_del_administrador(self):
        self.client.force_authenticate(self.agronomo)
        self.assertEqual(self.client.get(reverse("admin-parcelas")).status_code, 403)
