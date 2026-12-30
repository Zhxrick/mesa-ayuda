"""Dependencias compartidas: agente autenticado a partir del token Bearer."""
from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from sqlalchemy.orm import Session

from app.database import get_session
from app.models import Agente
from app.security import leer_token

_bearer = HTTPBearer(auto_error=False)


def agente_actual(
    credenciales: HTTPAuthorizationCredentials | None = Depends(_bearer),
    session: Session = Depends(get_session),
) -> Agente:
    no_autorizado = HTTPException(status.HTTP_401_UNAUTHORIZED, "Token ausente o inválido")
    if credenciales is None:
        raise no_autorizado
    datos = leer_token(credenciales.credentials)
    if datos is None:
        raise no_autorizado
    agente = session.get(Agente, int(datos["sub"]))
    if agente is None:
        raise no_autorizado
    return agente
