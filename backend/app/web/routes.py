"""Sitio web: páginas HTML que usan los mismos servicios que la API."""
from pathlib import Path

from fastapi import APIRouter, Depends, Form, Request
from fastapi.responses import HTMLResponse, RedirectResponse
from fastapi.templating import Jinja2Templates
from sqlalchemy import select
from sqlalchemy.orm import Session

from app.database import get_session
from app.models import Agente, Categoria, Cliente, Estado, Prioridad, Ticket
from app.schemas import TicketEntrada
from app.security import crear_token, leer_token, verificar_clave
from app.services import tickets as servicio

router = APIRouter()
plantillas = Jinja2Templates(directory=Path(__file__).parent / "templates")
COOKIE = "sesion"


def _agente_web(request: Request, session: Session) -> Agente | None:
    datos = leer_token(request.cookies.get(COOKIE, ""))
    return session.get(Agente, int(datos["sub"])) if datos else None


def _a_login() -> RedirectResponse:
    return RedirectResponse("/login", status_code=303)


def _pagina_nuevo(request: Request, session: Session, agente: Agente, error: str | None = None,
                  codigo: int = 200) -> HTMLResponse:
    return plantillas.TemplateResponse(request, "nuevo.html", {
        "agente": agente,
        "error": error,
        "clientes": session.scalars(select(Cliente)).all(),
        "categorias": session.scalars(select(Categoria)).all(),
        "prioridades": [p.value for p in Prioridad],
    }, status_code=codigo)


def _pagina_detalle(request: Request, agente: Agente, ticket: Ticket, error: str | None = None,
                    codigo: int = 200) -> HTMLResponse:
    siguientes = [e.value for e in Estado if e in servicio.TRANSICIONES[Estado(ticket.estado)]]
    return plantillas.TemplateResponse(request, "detalle.html", {
        "agente": agente, "ticket": ticket, "siguientes": siguientes, "error": error,
    }, status_code=codigo)


@router.get("/login", response_class=HTMLResponse)
def ver_login(request: Request):
    return plantillas.TemplateResponse(request, "login.html", {"error": None})


@router.post("/login", response_class=HTMLResponse)
def hacer_login(request: Request, correo: str = Form(...), clave: str = Form(...),
                session: Session = Depends(get_session)):
    agente = session.scalar(select(Agente).where(Agente.correo == correo.lower()))
    if agente is None or not verificar_clave(clave, agente.clave_hash):
        return plantillas.TemplateResponse(request, "login.html", {"error": "Correo o clave incorrectos"},
                                           status_code=401)
    respuesta = RedirectResponse("/", status_code=303)
    respuesta.set_cookie(COOKIE, crear_token(agente.id, agente.rol), httponly=True, samesite="lax")
    return respuesta


@router.get("/salir")
def salir():
    respuesta = _a_login()
    respuesta.delete_cookie(COOKIE)
    return respuesta


@router.get("/", response_class=HTMLResponse)
def inicio(request: Request, estado: str | None = None, session: Session = Depends(get_session)):
    agente = _agente_web(request, session)
    if agente is None:
        return _a_login()
    filtro = Estado(estado) if estado in {e.value for e in Estado} else None
    return plantillas.TemplateResponse(request, "tickets.html", {
        "agente": agente,
        "tickets": servicio.listar_tickets(session, filtro),
        "metricas": servicio.calcular_metricas(session),
        "estados": [e.value for e in Estado],
        "filtro": filtro.value if filtro else "",
    })


@router.get("/tickets/nuevo", response_class=HTMLResponse)
def ver_nuevo(request: Request, session: Session = Depends(get_session)):
    agente = _agente_web(request, session)
    if agente is None:
        return _a_login()
    return _pagina_nuevo(request, session, agente)


@router.post("/tickets/nuevo")
def crear(request: Request, asunto: str = Form(...), descripcion: str = Form(""),
          prioridad: str = Form(...), cliente_id: int = Form(...), categoria_id: int = Form(...),
          session: Session = Depends(get_session)):
    agente = _agente_web(request, session)
    if agente is None:
        return _a_login()
    try:
        datos = TicketEntrada(asunto=asunto, descripcion=descripcion, prioridad=prioridad,
                              cliente_id=cliente_id, categoria_id=categoria_id)
        ticket = servicio.crear_ticket(session, datos, agente.id)
    except (ValueError, servicio.NoEncontradoError) as error:
        return _pagina_nuevo(request, session, agente, f"Revise los datos: {error}", codigo=422)
    return RedirectResponse(f"/tickets/{ticket.id}", status_code=303)


@router.get("/tickets/{ticket_id}", response_class=HTMLResponse)
def ver_detalle(request: Request, ticket_id: int, session: Session = Depends(get_session)):
    agente = _agente_web(request, session)
    if agente is None:
        return _a_login()
    try:
        ticket = servicio.obtener_ticket(session, ticket_id)
    except servicio.NoEncontradoError:
        return RedirectResponse("/", status_code=303)
    return _pagina_detalle(request, agente, ticket)


@router.post("/tickets/{ticket_id}/estado")
def cambiar_estado(request: Request, ticket_id: int, estado: str = Form(...),
                   session: Session = Depends(get_session)):
    agente = _agente_web(request, session)
    if agente is None:
        return _a_login()
    try:
        ticket = servicio.obtener_ticket(session, ticket_id)
    except servicio.NoEncontradoError:
        return RedirectResponse("/", status_code=303)
    if estado not in {e.value for e in Estado}:
        return _pagina_detalle(request, agente, ticket, "El estado indicado no existe", codigo=422)
    try:
        servicio.cambiar_estado(session, ticket_id, Estado(estado))
    except servicio.ReglaNegocioError as error:
        return _pagina_detalle(request, agente, ticket, str(error), codigo=409)
    return RedirectResponse(f"/tickets/{ticket_id}", status_code=303)
