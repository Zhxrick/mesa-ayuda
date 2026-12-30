"""Carga datos de demostración (ficticios). Uso: python -m app.seed"""
import os
import random
from datetime import timedelta

from sqlalchemy import select

from app.database import Base, SessionLocal, engine
from app.models import Agente, Categoria, Cliente, Estado, Prioridad, Rol, ahora_utc
from app.schemas import TicketEntrada
from app.security import hash_clave
from app.services import tickets as servicio

CLAVE_DEMO = os.getenv("MESA_CLAVE_DEMO", "Demo-Mesa-2026")


def main() -> None:
    Base.metadata.create_all(engine)
    with SessionLocal() as session:
        if session.scalar(select(Agente).limit(1)):
            print("La base ya tiene datos; no se cargó nada.")
            return
        session.add_all([
            Agente(nombre="Ana Agente", correo="ana@mesaayuda.test", clave_hash=hash_clave(CLAVE_DEMO)),
            Agente(nombre="Sara Supervisora", correo="sara@mesaayuda.test", clave_hash=hash_clave(CLAVE_DEMO),
                   rol=Rol.SUPERVISOR.value),
        ])
        session.add_all(Cliente(empresa=f"Cliente {i}", ciudad=c)
                        for i, c in enumerate(["Barranquilla", "Bogotá", "Medellín", "Cali"], start=1))
        session.add_all(Categoria(nombre=n) for n in ["Acceso", "Error de aplicación", "Lentitud", "Reporte"])
        session.commit()

        random.seed(7)
        for numero in range(1, 21):
            datos = TicketEntrada(asunto=f"Caso de soporte {numero}", prioridad=random.choice(list(Prioridad)),
                                  cliente_id=random.randint(1, 4), categoria_id=random.randint(1, 4))
            ticket = servicio.crear_ticket(session, datos, agente_id=1)
            ticket.creado_en = ahora_utc() - timedelta(hours=random.randint(2, 96))
            session.commit()
            for estado in [Estado.EN_PROCESO, Estado.RESUELTO][: random.randint(0, 2)]:
                servicio.cambiar_estado(session, ticket.id, estado)
    print("Datos de demostración cargados. Usuarios: ana@mesaayuda.test / sara@mesaayuda.test")


if __name__ == "__main__":
    main()
