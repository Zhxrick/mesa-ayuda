"""Cada prueba usa una base SQLite en memoria, aislada y vacía."""
import os

os.environ.setdefault("MESA_SECRET_KEY", "clave-solo-para-pruebas")

import pytest  # noqa: E402
from fastapi.testclient import TestClient  # noqa: E402
from sqlalchemy import create_engine  # noqa: E402
from sqlalchemy.orm import sessionmaker  # noqa: E402
from sqlalchemy.pool import StaticPool  # noqa: E402

from app.database import Base, get_session  # noqa: E402
from app.main import app  # noqa: E402
from app.models import Agente, Categoria, Cliente  # noqa: E402
from app.security import hash_clave  # noqa: E402

CLAVE = "Clave-Prueba-123"


@pytest.fixture()
def session():
    motor = create_engine("sqlite://", connect_args={"check_same_thread": False}, poolclass=StaticPool)
    Base.metadata.create_all(motor)
    fabrica = sessionmaker(bind=motor)
    with fabrica() as s:
        s.add(Agente(nombre="Ana", correo="ana@test.co", clave_hash=hash_clave(CLAVE)))
        s.add(Cliente(empresa="Cliente Uno", ciudad="Barranquilla"))
        s.add(Categoria(nombre="Acceso"))
        s.commit()
        yield s


@pytest.fixture()
def cliente(session):
    app.dependency_overrides[get_session] = lambda: session
    yield TestClient(app)
    app.dependency_overrides.clear()


@pytest.fixture()
def auth(cliente):
    respuesta = cliente.post("/api/auth/login", json={"correo": "ana@test.co", "clave": CLAVE})
    return {"Authorization": f"Bearer {respuesta.json()['token']}"}


@pytest.fixture()
def ticket(cliente, auth):
    datos = {"asunto": "No puedo ingresar", "cliente_id": 1, "categoria_id": 1, "prioridad": "alta"}
    return cliente.post("/api/tickets", json=datos, headers=auth).json()
