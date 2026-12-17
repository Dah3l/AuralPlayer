# Puente Render de AuralPlayer

Servicio web mínimo (Node, **solo stdlib, cero dependencias**) que vive en
este mismo repo, en `render-bridge/`, y hace tres cosas:

1. **Sirve la web actual tal cual** desde `../docs` (una sola fuente: el
   `docs/index.html` del repo, con su og, verificación de Google y JSON-LD
   intactos). No hay copia duplicada de la web.
2. **`GET /salud`** → `200 ok`. Es la ruta que toca el despertador de
   Cloudflare cada 10 minutos (ver `despertador/`) y el toque de la app.
3. **Puente hacia Cloudflare** (`aural-radio-server.feisbucfalzo.workers.dev`,
   host fijo en `server.js`, nunca viene del cliente):
   - `GET /rooms` → proxy con cache de 5 s en memoria. Solo GET, solo esa ruta.
   - `WS /ws?room=CODIGO` o `/ws?create=1` → WebSocket cliente hacia
     Cloudflare con la misma query; reenvío de frames tal cual, sin parsear
     el JSON. Ping/pong de protocolo se responde en cada tramo (el ping de
     aplicación, que es un mensaje de texto, pasa intacto); el cierre se
     propaga con el mismo código; si un lado no drena (backpressure), se
     cierra esa conexión en vez de acumular sin límite. Keepalive propio:
     ping de protocolo cada 20 s a cada tramo, keepalive TCP y timeout de
     inactividad de 60 s por tramo: si un lado queda medio abierto (teléfono
     muerto sin cierre limpio), se cierran ambos y el servidor deja de
     contarlo como oyente, sin fantasmas.

Seguridad: **no es un proxy abierto**. Solo `/ws` y `/rooms`, solo hacia el
host fijo de Cloudflare. No se loguea contenido de mensajes (ni chat ni
ADMIN_KEY: viajan dentro del WebSocket y aquí solo pasan bytes sin mirar).
Logs solo de conexión/desconexión y errores, sin payloads. Límite de 8
conexiones WS simultáneas por IP y 200 en total, con cierre limpio.

Sin base de datos, sin disco, sin estado entre reinicios (salvo la cache de
`/rooms`): si Render reinicia el servicio, vuelve solo. Cloudflare sigue
siendo el cerebro (salas, piloto 24/7, listas DJ, chat); el audio no pasa
por aquí, solo mensajes de sincronización.

Escucha en `process.env.PORT` (lo pone Render).

## Configuración exacta en Render

Al crear el **Web Service** desde el repo `Dah3l/AuralPlayer`:

| Campo | Valor |
|---|---|
| Name | el que quieras para la URL temporal, p. ej. `auralplayer-puente` |
| Region | la más cercana que ofrezca el plan Free |
| Branch | `main` |
| **Root Directory** | `render-bridge` |
| Runtime | Node |
| **Build Command** | *(vacío)* — no hay nada que instalar. Si Render exige texto, pon `true`. |
| **Start Command** | `node server.js` |
| Instance Type / Plan | **Free** |
| Variables de entorno | ninguna (Render pone `PORT` solo) |

Nota sobre Root Directory: Render clona el repo completo y solo cambia la
carpeta de trabajo, así que `../docs` sigue existiendo y el puente sirve la
web desde ahí. No hace falta duplicar `index.html` dentro de `render-bridge/`.

## Pasos manuales en orden (Dahel)

1. Espera a que el código (`render-bridge/`, `docs/index.html` con la
   sección en vivo y `despertador/`) esté subido al repo. **No borres el
   sitio estático actual ni muevas el dominio todavía.**
2. En [render.com](https://render.com): **New → Web Service**, conecta el
   repo `Dah3l/AuralPlayer` y rellena los campos de la tabla de arriba
   (Root Directory `render-bridge`, Build vacío o `true`,
   Start `node server.js`, plan **Free**). Crea el servicio y deja que
   despliegue.
3. Cuando despliegue, pruébalo en su **URL temporal** de Render
   (algo como `https://auralplayer-puente.onrender.com`), sin VPN:
   - `/` → tu web de siempre, con la sección «Radio Aural en vivo»
     enseñando CUBA e INTERNACIONAL avanzando.
   - `/salud` → debe decir `ok`.
   - `/rooms` → debe enseñar el JSON de las estaciones.
   Si algo no se ve, **no sigas**: foto del error y a Codi.
4. Solo cuando la URL temporal funcione: mueve el dominio
   `auralplayer.onrender.com` del sitio estático viejo a este servicio.
   En Render, el subdominio `*.onrender.com` sale del **nombre** del
   servicio, así que el camino es renombrar: primero renombra el sitio
   estático viejo a otro nombre (p. ej. `auralplayer-viejo`) para liberar
   `auralplayer`, y enseguida renombra este Web Service a `auralplayer`.
   La dirección que conoce la gente no cambia. Verifica sin VPN que
   `https://auralplayer.onrender.com/` abre con la sección en vivo y que
   `/salud` responde `ok`. Después de verificar, ya puedes borrar el sitio
   estático viejo.
5. Pon el despertador de Cloudflare (ver `despertador/README.md`) para que
   el servicio no se duerma.
6. Con el puente y el despertador puestos, la app pasa a entrar primero por
   `wss://auralplayer.onrender.com/ws` con respaldo a Cloudflare (bloque A4,
   paso aparte). Prueba sin VPN con el checklist de la Parte A.

## Por qué el despertador (y el ojo honesto)

Render gratis duerme el servicio a los 15 minutos sin tráfico y despertar
tarda ~1 minuto. El despertador toca `/salud` cada 10 minutos y lo mantiene
despierto. Render gratis da 750 horas al mes; despierto todo el mes son
~720: cabe con un solo servicio. Si algún mes se pasaran las 750 h, Render
suspende el servicio hasta el mes siguiente y la app caería sola al respaldo
Cloudflare (con VPN) hasta que vuelva. Con un solo servicio no debería pasar.

## Probar en local

```bash
cd render-bridge
PORT=3000 node server.js
# otra terminal:
curl localhost:3000/salud   # ok
curl localhost:3000/rooms   # JSON de Cloudflare vía puente
# y abre http://localhost:3000/ en el navegador
```
