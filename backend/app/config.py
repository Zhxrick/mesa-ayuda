"""Configuración leída de variables de entorno (sin secretos en el código)."""
import os
import secrets
import warnings
from pathlib import Path

_SQLITE_LOCAL = Path(__file__).resolve().parent.parent / "mesa_ayuda.db"
DATABASE_URL = os.getenv("MESA_DATABASE_URL", f"sqlite:///{_SQLITE_LOCAL.as_posix()}")
TOKEN_HOURS = int(os.getenv("MESA_TOKEN_HOURS", "8"))

_secret = os.getenv("MESA_SECRET_KEY")
if not _secret:
    warnings.warn("MESA_SECRET_KEY no está definida: se usa una clave temporal (solo para desarrollo).")
    _secret = secrets.token_urlsafe(32)
SECRET_KEY = _secret
