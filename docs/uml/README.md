# Diagramas UML

Cada diagrama tiene su fuente editable en Mermaid (`.mmd`) y su imagen en `img/`.

## Casos de uso

Qué puede hacer cada actor. En esta versión el supervisor tiene los mismos permisos que el agente.

![Casos de uso](img/1-casos-de-uso.png)

Fuente: [`1-casos-de-uso.mmd`](1-casos-de-uso.mmd)

## Componentes

La web y la API comparten los mismos servicios: las reglas de negocio existen una sola vez.

![Componentes](img/2-componentes.png)

Fuente: [`2-componentes.mmd`](2-componentes.mmd)

## Clases del dominio

Entidades, enumeraciones y el servicio que las gestiona. En el código, `ServicioTickets` es el módulo `services/tickets.py`.

![Clases del dominio](img/3-clases.png)

Fuente: [`3-clases.mmd`](3-clases.mmd)

## Secuencia: cambiar el estado de un ticket

Incluye los caminos de error: token inválido (401) y transición no permitida (409).

![Secuencia: cambiar el estado de un ticket](img/4-secuencia-cambio-estado.png)

Fuente: [`4-secuencia-cambio-estado.mmd`](4-secuencia-cambio-estado.mmd)

## Estados del ticket

Transiciones permitidas, definidas en `TRANSICIONES`.

![Estados del ticket](img/5-estados-ticket.png)

Fuente: [`5-estados-ticket.mmd`](5-estados-ticket.mmd)

## Despliegue

Dónde corre cada parte y cómo se comunican.

![Despliegue](img/6-despliegue.png)

Fuente: [`6-despliegue.mmd`](6-despliegue.mmd)
