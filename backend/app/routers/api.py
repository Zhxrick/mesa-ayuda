"""API REST que consumen la web, el escritorio (Java) y el móvil (Kotlin)."""
from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.database import get_session
from app.models import Agente, Categoria, Cliente, Estado
from app.routers.deps import agente_actual
from app.schemas import (
    Catalogos, CambioEstado, ItemCatalogo, LoginEntrada, Metricas, TicketEntrada, TicketSalida, TokenSalida,
)
from app.security import crear_token, verificar_clave
from app.services import tickets as servicio

router = APIRouter(prefix="/api")


@router.post("/auth/login", response_model=TokenSalida)
def login(datos: LoginEntrada, session: Session = Depends(get_session)) -> TokenSalida:
    agente = session.scalar(select(Agente).where(Agente.correo == datos.correo.lower()))
    if agente is None or not verificar_clave(datos.clave, agente.clave_hash):
        # Mismo mensaje en ambos casos para no revelar qué correos existen.
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "Correo o clave incorrectos")
    return TokenSalida(token=crear_token(agente.id, agente.rol), nombre=agente.nombre, rol=agente.rol)


@router.get("/tickets", response_model=list[TicketSalida])
def listar(estado: Estado | None = None, session: Session = Depends(get_session),
           _: Agente = Depends(agente_actual)):
    return servicio.listar_tickets(session, estado)


@router.post("/tickets", response_model=TicketSalida, status_code=status.HTTP_201_CREATED)
def crear(datos: TicketEntrada, session: Session = Depends(get_session),
          agente: Agente = Depends(agente_actual)):
    try:
        return servicio.crear_ticket(session, datos, agente.id)
    except servicio.NoEncontradoError as error:
        raise HTTPException(status.HTTP_422_UNPROCESSABLE_ENTITY, str(error)) from error


@router.get("/tickets/{ticket_id}", response_model=TicketSalida)
def detalle(ticket_id: int, session: Session = Depends(get_session), _: Agente = Depends(agente_actual)):
    try:
        return servicio.obtener_ticket(session, ticket_id)
    except servicio.NoEncontradoError as error:
        raise HTTPException(status.HTTP_404_NOT_FOUND, str(error)) from error


# POST se acepta además de PATCH porque algunos clientes HTTP (Android HttpURLConnection) no soportan PATCH.
@router.api_route("/tickets/{ticket_id}/estado", methods=["PATCH", "POST"], response_model=TicketSalida)
def cambiar_estado(ticket_id: int, cambio: CambioEstado, session: Session = Depends(get_session),
                   _: Agente = Depends(agente_actual)):
    try:
        return servicio.cambiar_estado(session, ticket_id, cambio.estado)
    except servicio.NoEncontradoError as error:
        raise HTTPException(status.HTTP_404_NOT_FOUND, str(error)) from error
    except servicio.ReglaNegocioError as error:
        raise HTTPException(status.HTTP_409_CONFLICT, str(error)) from error


@router.get("/catalogos", response_model=Catalogos)
def catalogos(session: Session = Depends(get_session), _: Agente = Depends(agente_actual)):
    clientes = [ItemCatalogo(id=c.id, nombre=c.empresa) for c in session.scalars(select(Cliente))]
    categorias = [ItemCatalogo(id=c.id, nombre=c.nombre) for c in session.scalars(select(Categoria))]
    return Catalogos(clientes=clientes, categorias=categorias)


@router.get("/metricas", response_model=Metricas)
def metricas(session: Session = Depends(get_session), _: Agente = Depends(agente_actual)):
    return servicio.calcular_metricas(session)
