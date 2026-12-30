"""Reglas de negocio de los tickets, independientes de la web y de la API."""
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.models import Categoria, Cliente, Estado, Ticket, ahora_utc
from app.schemas import TicketEntrada

# Flujo permitido de estados: solo se avanza, y un ticket resuelto puede reabrirse.
TRANSICIONES: dict[Estado, set[Estado]] = {
    Estado.ABIERTO: {Estado.EN_PROCESO},
    Estado.EN_PROCESO: {Estado.RESUELTO},
    Estado.RESUELTO: {Estado.CERRADO, Estado.EN_PROCESO},
    Estado.CERRADO: set(),
}


class ReglaNegocioError(ValueError):
    """Operación válida en forma pero no permitida por las reglas del negocio."""


class NoEncontradoError(LookupError):
    pass


def crear_ticket(session: Session, datos: TicketEntrada, agente_id: int) -> Ticket:
    if session.get(Cliente, datos.cliente_id) is None:
        raise NoEncontradoError(f"El cliente {datos.cliente_id} no existe")
    if session.get(Categoria, datos.categoria_id) is None:
        raise NoEncontradoError(f"La categoría {datos.categoria_id} no existe")

    ticket = Ticket(
        asunto=datos.asunto.strip(),
        descripcion=datos.descripcion.strip(),
        prioridad=datos.prioridad.value,
        cliente_id=datos.cliente_id,
        categoria_id=datos.categoria_id,
        agente_id=agente_id,
    )
    session.add(ticket)
    session.commit()
    session.refresh(ticket)
    return ticket


def obtener_ticket(session: Session, ticket_id: int) -> Ticket:
    ticket = session.get(Ticket, ticket_id)
    if ticket is None:
        raise NoEncontradoError(f"El ticket {ticket_id} no existe")
    return ticket


def listar_tickets(session: Session, estado: Estado | None = None, limite: int = 100) -> list[Ticket]:
    consulta = select(Ticket).order_by(Ticket.creado_en.desc()).limit(limite)
    if estado is not None:
        consulta = consulta.where(Ticket.estado == estado.value)
    return list(session.scalars(consulta))


def cambiar_estado(session: Session, ticket_id: int, nuevo: Estado) -> Ticket:
    ticket = obtener_ticket(session, ticket_id)
    actual = Estado(ticket.estado)
    if nuevo not in TRANSICIONES[actual]:
        raise ReglaNegocioError(f"No se puede pasar de '{actual.value}' a '{nuevo.value}'")

    ticket.estado = nuevo.value
    if nuevo == Estado.RESUELTO:
        ticket.resuelto_en = ahora_utc()
    elif nuevo == Estado.EN_PROCESO:
        ticket.resuelto_en = None
    session.commit()
    session.refresh(ticket)
    return ticket


def calcular_metricas(session: Session) -> dict:
    conteos = dict(session.execute(select(Ticket.estado, func.count()).group_by(Ticket.estado)).all())
    resueltos = session.scalars(select(Ticket).where(Ticket.resuelto_en.is_not(None))).all()
    horas = [(t.resuelto_en - t.creado_en).total_seconds() / 3600 for t in resueltos]
    return {
        "total": sum(conteos.values()),
        "por_estado": {e.value: conteos.get(e.value, 0) for e in Estado},
        "horas_promedio_resolucion": round(sum(horas) / len(horas), 2) if horas else None,
    }
