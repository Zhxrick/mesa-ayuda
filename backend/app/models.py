"""Modelo de datos de la mesa de ayuda."""
from datetime import datetime, timezone
from enum import Enum

from sqlalchemy import CheckConstraint, ForeignKey, String
from sqlalchemy.orm import Mapped, mapped_column, relationship

from app.database import Base


def ahora_utc() -> datetime:
    """Fecha y hora UTC sin zona (así la guardan SQLite y PostgreSQL TIMESTAMP)."""
    return datetime.now(timezone.utc).replace(tzinfo=None)


class Prioridad(str, Enum):
    BAJA = "baja"
    MEDIA = "media"
    ALTA = "alta"
    CRITICA = "critica"


class Estado(str, Enum):
    ABIERTO = "abierto"
    EN_PROCESO = "en_proceso"
    RESUELTO = "resuelto"
    CERRADO = "cerrado"


class Rol(str, Enum):
    AGENTE = "agente"
    SUPERVISOR = "supervisor"


class Agente(Base):
    __tablename__ = "agentes"

    id: Mapped[int] = mapped_column(primary_key=True)
    nombre: Mapped[str] = mapped_column(String(100))
    correo: Mapped[str] = mapped_column(String(120), unique=True)
    clave_hash: Mapped[str] = mapped_column(String(200))
    rol: Mapped[str] = mapped_column(String(15), default=Rol.AGENTE.value)


class Cliente(Base):
    __tablename__ = "clientes"

    id: Mapped[int] = mapped_column(primary_key=True)
    empresa: Mapped[str] = mapped_column(String(120))
    ciudad: Mapped[str] = mapped_column(String(60))


class Categoria(Base):
    __tablename__ = "categorias"

    id: Mapped[int] = mapped_column(primary_key=True)
    nombre: Mapped[str] = mapped_column(String(60), unique=True)


class Ticket(Base):
    __tablename__ = "tickets"
    __table_args__ = (
        CheckConstraint("resuelto_en IS NULL OR resuelto_en >= creado_en", name="ck_fechas_ticket"),
    )

    id: Mapped[int] = mapped_column(primary_key=True)
    asunto: Mapped[str] = mapped_column(String(150))
    descripcion: Mapped[str] = mapped_column(String(2000), default="")
    prioridad: Mapped[str] = mapped_column(String(10), default=Prioridad.MEDIA.value)
    estado: Mapped[str] = mapped_column(String(15), default=Estado.ABIERTO.value)
    creado_en: Mapped[datetime] = mapped_column(default=ahora_utc)
    resuelto_en: Mapped[datetime | None] = mapped_column(default=None)

    cliente_id: Mapped[int] = mapped_column(ForeignKey("clientes.id"))
    categoria_id: Mapped[int] = mapped_column(ForeignKey("categorias.id"))
    agente_id: Mapped[int | None] = mapped_column(ForeignKey("agentes.id"), default=None)

    cliente: Mapped[Cliente] = relationship()
    categoria: Mapped[Categoria] = relationship()
    agente: Mapped[Agente | None] = relationship()
