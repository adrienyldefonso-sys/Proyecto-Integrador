from rest_framework.test import APITestCase

from .models import Comunicado, EventoAuditoria, Usuario


class BorrarComunicadosTests(APITestCase):
    def setUp(self):
        self.admin = Usuario.objects.create(username="admin", is_superuser=True, is_staff=True)
        self.agronomo = Usuario.objects.create(username="agronomo1", rol=Usuario.Rol.AGRONOMO, is_staff=True)
        self.client.force_authenticate(self.admin)

    def test_no_se_borra_un_aviso_activo(self):
        aviso = Comunicado.objects.create(titulo="Vigente", mensaje="Sigue activo")
        respuesta = self.client.delete(f"/api/administracion/comunicados/{aviso.pk}/")
        self.assertEqual(respuesta.status_code, 400)
        self.assertTrue(Comunicado.objects.filter(pk=aviso.pk).exists())

    def test_se_borra_un_aviso_desactivado_y_queda_auditado(self):
        aviso = Comunicado.objects.create(titulo="Antiguo", mensaje="Ya no aplica", activo=False)
        respuesta = self.client.delete(f"/api/administracion/comunicados/{aviso.pk}/")
        self.assertEqual(respuesta.status_code, 204)
        self.assertFalse(Comunicado.objects.filter(pk=aviso.pk).exists())
        self.assertTrue(EventoAuditoria.objects.filter(accion="COMUNICADO_ELIMINADO").exists())

    def test_solo_el_administrador_borra(self):
        aviso = Comunicado.objects.create(titulo="Antiguo", mensaje="Ya no aplica", activo=False)
        self.client.force_authenticate(self.agronomo)
        respuesta = self.client.delete(f"/api/administracion/comunicados/{aviso.pk}/")
        self.assertEqual(respuesta.status_code, 403)
        self.assertTrue(Comunicado.objects.filter(pk=aviso.pk).exists())

    def test_un_aviso_inexistente_responde_404(self):
        respuesta = self.client.delete("/api/administracion/comunicados/999999/")
        self.assertEqual(respuesta.status_code, 404)
