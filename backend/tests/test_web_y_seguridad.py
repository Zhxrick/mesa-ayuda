"""Pruebas del sitio web y de las funciones de seguridad."""
from app.security import crear_token, hash_clave, leer_token, verificar_clave
from tests.conftest import CLAVE


class TestSeguridad:
    def test_hash_no_guarda_la_clave_en_claro(self):
        guardada = hash_clave("MiClave-Segura1")
        assert "MiClave-Segura1" not in guardada
        assert verificar_clave("MiClave-Segura1", guardada)
        assert not verificar_clave("otra", guardada)

    def test_mismo_texto_produce_hashes_distintos(self):
        assert hash_clave("igual-12345") != hash_clave("igual-12345")

    def test_hash_malformado_no_rompe(self):
        assert verificar_clave("x", "sin-separador") is False

    def test_token_ida_y_vuelta(self):
        assert leer_token(crear_token(7, "agente"))["sub"] == "7"
        assert leer_token("basura") is None


class TestWeb:
    def test_sin_sesion_redirige_a_login(self, cliente):
        r = cliente.get("/", follow_redirects=False)
        assert r.status_code == 303 and r.headers["location"] == "/login"

    def test_login_web_y_creacion_de_ticket(self, cliente):
        r = cliente.post("/login", data={"correo": "ana@test.co", "clave": CLAVE}, follow_redirects=False)
        assert r.status_code == 303
        assert "Mesa de Ayuda" in cliente.get("/").text

        datos = {"asunto": "Pantalla en blanco", "prioridad": "media", "cliente_id": 1, "categoria_id": 1}
        r = cliente.post("/tickets/nuevo", data=datos, follow_redirects=True)
        assert "Pantalla en blanco" in r.text
        assert "Pasar a en proceso" in r.text

    def test_login_web_fallido(self, cliente):
        r = cliente.post("/login", data={"correo": "ana@test.co", "clave": "incorrecta1"})
        assert r.status_code == 401
        assert "Correo o clave incorrectos" in r.text

    def test_formulario_invalido_muestra_error(self, cliente):
        cliente.post("/login", data={"correo": "ana@test.co", "clave": CLAVE})
        datos = {"asunto": "x", "prioridad": "media", "cliente_id": 1, "categoria_id": 1}
        r = cliente.post("/tickets/nuevo", data=datos)
        assert r.status_code == 422
        assert "Revise los datos" in r.text


class TestCambioDeEstadoWeb:
    def _cambiar(self, cliente, ticket_id, estado):
        return cliente.post(f"/tickets/{ticket_id}/estado", data={"estado": estado}, follow_redirects=False)

    def _ingresar(self, cliente):
        cliente.post("/login", data={"correo": "ana@test.co", "clave": CLAVE})

    def test_cambio_permitido_vuelve_al_detalle(self, cliente, ticket):
        self._ingresar(cliente)
        r = self._cambiar(cliente, ticket["id"], "en_proceso")
        assert r.status_code == 303 and r.headers["location"] == f"/tickets/{ticket['id']}"
        assert "Pasar a resuelto" in cliente.get(f"/tickets/{ticket['id']}").text

    def test_cambio_no_permitido_muestra_el_motivo(self, cliente, ticket):
        self._ingresar(cliente)
        r = self._cambiar(cliente, ticket["id"], "cerrado")
        assert r.status_code == 409
        assert "No se puede pasar de" in r.text
        assert "Pasar a en proceso" in r.text

    def test_estado_desconocido_muestra_error(self, cliente, ticket):
        self._ingresar(cliente)
        r = self._cambiar(cliente, ticket["id"], "inventado")
        assert r.status_code == 422
        assert "El estado indicado no existe" in r.text

    def test_ticket_inexistente_vuelve_al_inicio(self, cliente):
        self._ingresar(cliente)
        r = self._cambiar(cliente, 999, "en_proceso")
        assert r.status_code == 303 and r.headers["location"] == "/"

    def test_sin_sesion_no_cambia_el_estado(self, cliente, ticket, auth):
        r = self._cambiar(cliente, ticket["id"], "en_proceso")
        assert r.headers["location"] == "/login"
        assert cliente.get(f"/api/tickets/{ticket['id']}", headers=auth).json()["estado"] == "abierto"
