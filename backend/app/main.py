"""Punto de entrada: une la API, el sitio web y los archivos estáticos."""
from pathlib import Path

from fastapi import FastAPI
from fastapi.staticfiles import StaticFiles

from app.database import Base, engine
from app.routers import api
from app.web import routes as web

Base.metadata.create_all(engine)

app = FastAPI(title="Mesa de Ayuda", version="1.0.0")
app.mount("/static", StaticFiles(directory=Path(__file__).parent / "web" / "static"), name="static")
app.include_router(api.router)
app.include_router(web.router)
