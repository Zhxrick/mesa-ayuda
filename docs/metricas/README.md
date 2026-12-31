# Reporte de métricas

Medición del 2026-12-30, después de corregir los hallazgos de la revisión de código limpio. Las cifras salen de ejecutar las herramientas indicadas, no son estimaciones.

## 1. Métricas de proyecto

| Entregable | Estado al 2026-12-30 |
|---|---|
| API y sitio web (Python) | Terminado |
| Aplicación de escritorio (Java) | Terminado |
| Aplicación móvil (Kotlin) | Terminado |
| Repositorio público e integración continua configurada | Terminado |
| Diagramas UML | Terminado |
| Reporte de métricas | Terminado |
| Documento del proyecto | Pendiente |
| Video de sustentación | Pendiente |

**Avance:** 6 de 8 entregables (75 %). Fecha límite: 2027-01-03.
**Periodo de construcción del producto:** 2026-12-20. No se llevó registro de horas, por lo que no se reporta esfuerzo.

## 2. Métricas de proceso

### Pruebas automáticas

| Entorno | Pruebas | Fallidas | Herramienta |
|---|---|---|---|
| API y web | 32 | 0 | pytest |
| Escritorio | 8 | 0 | JUnit 5 |
| Móvil | 6 | 0 | JUnit 4 |
| **Total** | **46** | **0** | |

### Cobertura (API y web)

| Medida | Valor |
|---|---|
| Sentencias cubiertas | 337 de 388 (87 %) |
| Cobertura combinada de sentencias y ramas | 85 % |
| Reglas de negocio (`services/tickets.py`) | 97 % |
| Seguridad (`security.py`) | 100 % |
| Sitio web (`web/routes.py`) | 85 % |
| Carga de datos de demostración (`seed.py`) | 0 % |

La cobertura de escritorio y móvil no se midió.

### Defectos detectados por fase

| # | Defecto | Fase en que se detectó | Estado |
|---|---|---|---|
| 1 | Uso de `datetime.utcnow()`, obsoleto en Python 3.12 | Pruebas unitarias | Corregido |
| 2 | El promedio de resolución salía en 0 con los datos de demostración | Prueba manual de la web | Corregido |
| 3 | Código sin uso en `VistaPrincipal.java` | Revisión de código | Corregido |
| 4 | Android no soporta el método PATCH para cambiar el estado | Revisión de código | Corregido, con prueba |
| 5 | Versión de compilación de Android inferior a la exigida por las librerías | Compilación | Corregido |
| 6 | El mensaje de un error anterior seguía visible tras ingresar | Prueba en emulador | Corregido |
| 7 | La pantalla de ingreso quedaba bajo la barra de estado | Prueba en emulador | Corregido |
| 8 | La web ignoraba un cambio de estado no permitido sin avisar | Revisión de código | Corregido, con prueba |

| Fase | Defectos | Porcentaje |
|---|---|---|
| Revisión de código | 3 | 37,5 % |
| Compilación | 1 | 12,5 % |
| Pruebas unitarias | 1 | 12,5 % |
| Pruebas manuales y en emulador | 3 | 37,5 % |

Los defectos 6 y 7 se corrigieron y compilaron, pero falta repetir su prueba en el emulador.

## 3. Métricas de producto

| Métrica | API y web | Escritorio | Móvil |
|---|---|---|---|
| Líneas de código (sin comentarios ni pruebas) | 443 | 428 | 387 |
| Funciones | 32 | 36 | 24 |
| Líneas promedio por función | 7,4 | 7,7 | 11,7 |
| Complejidad ciclomática promedio | 2,6 | 1,6 | 2,0 |
| Complejidad ciclomática máxima | 6 | 6 | 8 |
| Funciones que superan el límite de la herramienta (15) | 0 | 0 | 0 |

Medido con lizard. Con radon, que también cuenta las clases, la complejidad promedio de la API y la web es 1,98 (nivel A).

| Otras métricas | Valor |
|---|---|
| Código duplicado entre los tres entornos | 0 % |
| Índice de mantenibilidad de la API y la web (radon) | Nivel A en todos los archivos; el más bajo es `web/routes.py`, con 37,8 |
| Errores de estilo (flake8) | 0 |
| Densidad de defectos detectados | 8 en 1 258 líneas: 6,4 por cada mil líneas |

## 4. Lectura de los resultados

- **Fortalezas:** funciones cortas y simples, sin duplicación, y reglas de negocio cubiertas casi por completo.
- **Por mejorar:** la medición de cobertura en escritorio y móvil, y la separación de `web/routes.py`, que concentra todas las páginas.
- **Aprendizaje:** el 37,5 % de los defectos apareció solo al usar la aplicación. Las pruebas automáticas no reemplazan la prueba manual de las pantallas.

## 5. Cómo repetir la medición

```powershell
cd backend
.\.venv\Scripts\python -m pytest --cov=app --cov-branch
.\.venv\Scripts\python -m flake8 app tests
.\.venv\Scripts\python -m radon cc app -a -s
.\.venv\Scripts\python -m radon mi app -s
cd ..
pip install lizard
lizard backend/app desktop/src/main mobile/app/src/main
lizard -Eduplicate backend/app desktop/src/main mobile/app/src/main
```
