"""Pruebas de la API: autenticación, validación y reglas de negocio."""
import pytest

from tests.conftest import CLAVE


class TestAutenticacion:
    def test_login_correcto_devuelve_token(self, cliente):
        r = cliente.post("/api/auth/login", json={"correo": "ana@test.co", "clave": CLAVE})
        assert r.status_code == 200
        assert r.json()["token"]

    @pytest.mark.parametrize("correo,clave", [("ana@test.co", "otra-clave-x"), ("nadie@test.co", CLAVE)])
    def test_login_fallido_no_revela_cual_dato_fallo(self, cliente, correo, clave):
        r = cliente.post("/api/auth/login", json={"correo": correo, "clave": clave})
        assert r.status_code == 401
        assert r.json()["detail"] == "Correo o clave incorrectos"

    def test_endpoint_protegido_sin_token(self, cliente):
        assert cliente.get("/api/tickets").status_code == 401

    def test_token_invalido(self, cliente):
        r = cliente.get("/api/tickets", headers={"Authorization": "Bearer token-falso"})
        assert r.status_code == 401


class TestCrearTicket:
    def test_crea_ticket_abierto(self, ticket):
        assert ticket["estado"] == "abierto"
        assert ticket["prioridad"] == "alta"
        assert ticket["resuelto_en"] is None

    @pytest.mark.parametrize("cambio", [{"asunto": "abc"}, {"prioridad": "urgentisima"}, {"cliente_id": 0}])
    def test_rechaza_datos_invalidos(self, cliente, auth, cambio):
        datos = {"asunto": "Asunto válido", "cliente_id": 1, "categoria_id": 1} | cambio
        assert cliente.post("/api/tickets", json=datos, headers=auth).status_code == 422

    def test_rechaza_cliente_inexistente(self, cliente, auth):
        datos = {"asunto": "Asunto válido", "cliente_id": 999, "categoria_id": 1}
        r = cliente.post("/api/tickets", json=datos, headers=auth)
        assert r.status_code == 422
        assert "999" in r.json()["detail"]


class TestEstados:
    def _cambiar(self, cliente, auth, ticket_id, estado):
        return cliente.patch(f"/api/tickets/{ticket_id}/estado", json={"estado": estado}, headers=auth)

    def test_flujo_completo_registra_fecha_de_resolucion(self, cliente, auth, ticket):
        assert self._cambiar(cliente, auth, ticket["id"], "en_proceso").status_code == 200
        resuelto = self._cambiar(cliente, auth, ticket["id"], "resuelto").json()
        assert resuelto["resuelto_en"] is not None
        assert self._cambiar(cliente, auth, ticket["id"], "cerrado").json()["estado"] == "cerrado"

    def test_no_permite_saltar_estados(self, cliente, auth, ticket):
        r = self._cambiar(cliente, auth, ticket["id"], "cerrado")
        assert r.status_code == 409

    def test_ticket_cerrado_no_cambia(self, cliente, auth, ticket):
        for estado in ["en_proceso", "resuelto", "cerrado"]:
            self._cambiar(cliente, auth, ticket["id"], estado)
        assert self._cambiar(cliente, auth, ticket["id"], "en_proceso").status_code == 409

    def test_reabrir_borra_fecha_de_resolucion(self, cliente, auth, ticket):
        for estado in ["en_proceso", "resuelto", "en_proceso"]:
            r = self._cambiar(cliente, auth, ticket["id"], estado)
        assert r.json()["resuelto_en"] is None

    def test_post_equivale_a_patch(self, cliente, auth, ticket):
        r = cliente.post(f"/api/tickets/{ticket['id']}/estado", json={"estado": "en_proceso"}, headers=auth)
        assert r.status_code == 200 and r.json()["estado"] == "en_proceso"

    def test_ticket_inexistente(self, cliente, auth):
        assert self._cambiar(cliente, auth, 999, "en_proceso").status_code == 404
        assert cliente.get("/api/tickets/999", headers=auth).status_code == 404


class TestConsultas:
    def test_lista_y_filtra_por_estado(self, cliente, auth, ticket):
        assert len(cliente.get("/api/tickets", headers=auth).json()) == 1
        assert cliente.get("/api/tickets?estado=cerrado", headers=auth).json() == []

    def test_catalogos(self, cliente, auth):
        datos = cliente.get("/api/catalogos", headers=auth).json()
        assert datos["clientes"][0]["nombre"] == "Cliente Uno"
        assert datos["categorias"][0]["nombre"] == "Acceso"

    def test_metricas_sin_resueltos(self, cliente, auth, ticket):
        datos = cliente.get("/api/metricas", headers=auth).json()
        assert datos["total"] == 1
        assert datos["por_estado"]["abierto"] == 1
        assert datos["horas_promedio_resolucion"] is None
