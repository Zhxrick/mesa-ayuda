"""Contratos de entrada y salida de la API (validación en el límite del sistema)."""
from datetime import datetime

from pydantic import BaseModel, ConfigDict, Field

from app.models import Estado, Prioridad


class LoginEntrada(BaseModel):
    correo: str = Field(min_length=5, max_length=120)
    clave: str = Field(min_length=8, max_length=128)


class TokenSalida(BaseModel):
    token: str
    nombre: str
    rol: str


class TicketEntrada(BaseModel):
    asunto: str = Field(min_length=5, max_length=150)
    descripcion: str = Field(default="", max_length=2000)
    prioridad: Prioridad = Prioridad.MEDIA
    cliente_id: int = Field(gt=0)
    categoria_id: int = Field(gt=0)


class CambioEstado(BaseModel):
    estado: Estado


class TicketSalida(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: int
    asunto: str
    descripcion: str
    prioridad: str
    estado: str
    creado_en: datetime
    resuelto_en: datetime | None
    cliente_id: int
    categoria_id: int
    agente_id: int | None


class ItemCatalogo(BaseModel):
    id: int
    nombre: str


class Catalogos(BaseModel):
    clientes: list[ItemCatalogo]
    categorias: list[ItemCatalogo]


class Metricas(BaseModel):
    total: int
    por_estado: dict[str, int]
    horas_promedio_resolucion: float | None
