from django.urls import reverse
from rest_framework.test import APITestCase

from .models import Parcela, Usuario


class BusquedaParcelasTests(APITestCase):
    def setUp(self):
        self.agronomo = Usuario.objects.create_user(
            username="agro", password="x", rol=Usuario.Rol.AGRONOMO
        )
        agricultor = Usuario.objects.create_user(username="agri", password="x")
        Parcela.objects.create(
            usuario=agricultor, nombre="Chacra Los Andes", cultivo="Papa", referencia="Chosica"
        )
        Parcela.objects.create(
            usuario=agricultor, nombre="Finca Sol", cultivo="Maiz", referencia="Huaral"
        )
        self.client.force_authenticate(self.agronomo)

    def _nombres(self, busqueda=None):
        parametros = {"search": busqueda} if busqueda is not None else {}
        respuesta = self.client.get(reverse("parcelas"), parametros)
        self.assertEqual(respuesta.status_code, 200)
        return sorted(parcela["nombre"] for parcela in respuesta.json())

    def test_sin_busqueda_devuelve_todas_las_parcelas(self):
        self.assertEqual(self._nombres(), ["Chacra Los Andes", "Finca Sol"])

    def test_busca_por_nombre(self):
        self.assertEqual(self._nombres("andes"), ["Chacra Los Andes"])

    def test_busca_por_cultivo_sin_distinguir_mayusculas(self):
        self.assertEqual(self._nombres("PAPA"), ["Chacra Los Andes"])

    def test_busca_por_referencia(self):
        self.assertEqual(self._nombres("huaral"), ["Finca Sol"])

    def test_busqueda_sin_coincidencias_devuelve_lista_vacia(self):
        self.assertEqual(self._nombres("no existe"), [])
