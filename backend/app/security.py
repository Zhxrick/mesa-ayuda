"""Hash de claves y tokens de sesión (ISO 27001: control de acceso)."""
import hashlib
import hmac
import secrets
from datetime import datetime, timedelta, timezone

import jwt

from app.config import SECRET_KEY, TOKEN_HOURS

_ITERACIONES = 210_000
_ALGORITMO = "HS256"


def hash_clave(clave: str) -> str:
    sal = secrets.token_hex(16)
    digest = hashlib.pbkdf2_hmac("sha256", clave.encode(), bytes.fromhex(sal), _ITERACIONES)
    return f"{sal}${digest.hex()}"


def verificar_clave(clave: str, guardada: str) -> bool:
    try:
        sal, esperado = guardada.split("$", 1)
    except ValueError:
        return False
    digest = hashlib.pbkdf2_hmac("sha256", clave.encode(), bytes.fromhex(sal), _ITERACIONES)
    return hmac.compare_digest(digest.hex(), esperado)


def crear_token(agente_id: int, rol: str) -> str:
    expira = datetime.now(timezone.utc) + timedelta(hours=TOKEN_HOURS)
    return jwt.encode({"sub": str(agente_id), "rol": rol, "exp": expira}, SECRET_KEY, algorithm=_ALGORITMO)


def leer_token(token: str) -> dict | None:
    try:
        return jwt.decode(token, SECRET_KEY, algorithms=[_ALGORITMO])
    except jwt.PyJWTError:
        return None
