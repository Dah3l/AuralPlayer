'use strict';
/*
 * Puente Render de AuralPlayer (bloques A1+A2).
 *
 * Un solo proceso Node, SOLO stdlib (http, https, crypto, fs, path):
 * Render no necesita instalar paquetes.
 *
 * Qué hace, y nada más:
 *   1. Sirve la web estática tal cual desde ../docs (una sola fuente:
 *      el index.html del repo, con su og/JSON-LD intactos). Las
 *      páginas conocidas también abren sin .html (/admin, /activar,
 *      /novedades, /privacidad, con o sin barra final): lista exacta,
 *      no un comodín.
 *   2. GET /salud  -> 200 "ok" (despertador A5 + toque de la app A4).
 *   3. GET /rooms  -> proxy a Cloudflare con cache de 5 s en memoria.
 *   4. WS  /ws?room=CODIGO | /ws?create=1 -> puente WebSocket hacia
 *      Cloudflare, reenviando frames sin parsear el JSON.
 *   5. POST /stats/ping -> proxy a Cloudflare, cuerpo máximo 4 KB,
 *      sin cache (ping diario anónimo de la app, solo release).
 *   6. GET /stats/resumen -> proxy con cache en memoria de 60 s
 *      (contador y rankings públicos de la web).
 *   7. GET /join/<código> -> página de aterrizaje de la sala
 *      Party (docs/join.html): el enlace compartido vive en
 *      Render, como el Aural Link, y abre sin VPN; el botón
 *      «Ir a Aural» entra a Party con el código ya puesto.
 *   8. GET /stats/admin y POST /stats/test -> proxy reenviando la
 *      cabecera X-Aural-Admin, sin cache y sin loguear la clave ni
 *      el cuerpo (vista de prueba y datos es_test).
 *      Rutas y métodos exactos: método equivocado 405, ruta
 *      parecida pero no exacta 404. No es un proxy genérico.
 *   9. GET /artistas -> proxy a Cloudflare con cache en memoria
 *      de 5 min (?fresco=1 salta la cache al abrir un perfil).
 *      GET/POST /artistas/admin y POST /artistas/admin/borrar ->
 *      proxy reenviando X-Aural-Admin, sin cache, cuerpo máximo
 *      64 KB, sin loguear contenido ni clave; tras un POST se
 *      invalida la cache pública.
 *  10. GET /artistas/nicolie-kohly.jpg -> foto de la artista
 *      afiliada incrustada en base64 (foto-nicolie.js): el
 *      conector de GitHub no sube binarios.
 *  11. GET /artista/<slug> -> perfil web docs/artista.html;
 *      slug con otra forma = 404, sin comodines.
 *
 * Seguridad: ruta decodificada con bytes nulos o caracteres de
 * control = 400 (GET /%00 tumbaba el proceso: path.resolve lanza
 * con NUL) y red global try/catch en HTTP y upgrade para que
 * ningún GET tumbe el puente. En WS y /stats/* el puente pone
 * él mismo X-Aural-Client-IP con la IP real del cliente,
 * sobrescribiendo siempre cualquier valor entrante (el servidor
 * la usa solo para segmentar rate-limits, nunca como identidad).
 * NO es un proxy abierto. El destino es fijo en este archivo,
 * nunca viene del cliente. No se loguea contenido de mensajes (ni chat,
 * ni ADMIN_KEY: viaja dentro del WS y aquí solo pasan bytes sin mirar).
 * Logs solo de conexión/desconexión y errores, sin payloads.
 *
 * Sin estado entre reinicios salvo las caches de /rooms y
 * /stats/resumen: si Render
 * reinicia el servicio, vuelve solo. Cloudflare sigue siendo el cerebro.
 */

const http = require('http');
const https = require('https');
const crypto = require('crypto');
const fs = require('fs');
const path = require('path');

// Foto de Nicolie Kohly en base64 (ver foto-nicolie.js): se
// decodifica una sola vez al arrancar y se sirve tal cual.
const FOTO_NICOLIE_JPG = Buffer.from(require('./foto-nicolie'), 'base64');

// --- Destino fijo (nunca del cliente) -------------------------------------
const UPSTREAM_HOST = 'aural-radio-server.feisbucfalzo.workers.dev';
const UPSTREAM_PORT = 443;

// La web vive en ../docs respecto a esta carpeta (render-bridge/).
// En el repo clonado por Render eso existe igual, ponga Dahel el Root
// Directory en la raíz o en render-bridge: el clon trae todo el repo.
const DOCS_DIR = path.resolve(__dirname, '..', 'docs');

const PORT = process.env.PORT || 3000;

// Límites razonables, cierre limpio al exceder.
const MAX_WS_TOTAL = 200;
const MAX_WS_PER_IP = 8;
const MAX_FRAME_BYTES = 4 * 1024 * 1024; // por frame
const MAX_MESSAGE_BYTES = 8 * 1024 * 1024; // mensaje fragmentado completo
const BACKPRESSURE_BYTES = 1024 * 1024; // si el destino no drena, cerrar
const PAUSE_BYTES = 256 * 1024; // pausar origen hasta que drene
const UPSTREAM_HANDSHAKE_TIMEOUT_MS = 10000;
// Poda de fantasmas en el puente (2026-12-17): ping de protocolo
// cada 20 s en ambos tramos (app y Cloudflare responden pong solos)
// y cierre de ambos lados si un tramo lleva 60 s sin ningún frame.
// Sin esto, un teléfono que muere sin cierre limpio dejaba el tramo
// hacia Cloudflare abierto y el servidor lo seguía contando como
// oyente. El servidor además poda por su cuenta (90/300 s).
const WS_PING_INTERVAL_MS = 20000;
const WS_IDLE_TIMEOUT_MS = 60000;
const WS_IDLE_CHECK_MS = 10000;
const ROOMS_CACHE_MS = 5000;
const ROOMS_UPSTREAM_TIMEOUT_MS = 8000;

function log(msg) {
  console.log(new Date().toISOString() + ' ' + msg);
}

// Bytes nulos y caracteres de control (C0 + DEL) en la ruta ya
// decodificada: rechazo 400 antes de tocar fs/path/URL de destino.
function hasControlChars(text) {
  for (let i = 0; i < text.length; i++) {
    const code = text.charCodeAt(i);
    if (code <= 0x1f || code === 0x7f) return true;
  }
  return false;
}

// IP real del cliente para X-Aural-Client-IP. Render pone la IP
// en X-Forwarded-For; se valida el formato (IPv4/IPv6) para que
// un valor forjado con saltos de línea nunca llegue a una
// cabecera saliente (Node lanzaría y tumbaría el upgrade).
function clientIp(req) {
  const xff = req.headers['x-forwarded-for'];
  let candidate = '';
  if (typeof xff === 'string' && xff.length) {
    candidate = xff.split(',')[0].trim();
  }
  if (!candidate) candidate = req.socket.remoteAddress || '';
  // IPv4 con puerto o IPv6 con zona: quedarse con la dirección.
  candidate = candidate.replace(/^::ffff:/i, '').split('%')[0];
  if (/^[0-9]{1,3}(\.[0-9]{1,3}){3}$/.test(candidate) ||
      /^[0-9a-fA-F:]{2,45}$/.test(candidate)) {
    return candidate;
  }
  return 'desconocida';
}

// =========================================================================
// Estáticos (../docs tal cual)
// =========================================================================

const MIME = {
  '.html': 'text/html; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.js': 'text/javascript; charset=utf-8',
  '.mjs': 'text/javascript; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.svg': 'image/svg+xml',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.webp': 'image/webp',
  '.gif': 'image/gif',
  '.ico': 'image/x-icon',
  '.txt': 'text/plain; charset=utf-8',
  '.xml': 'application/xml; charset=utf-8',
  '.woff': 'font/woff',
  '.woff2': 'font/woff2',
  '.mp3': 'audio/mpeg',
  '.mp4': 'video/mp4',
};

function serveStatic(req, res, pathname) {
  let rel;
  try {
    rel = decodeURIComponent(pathname);
  } catch (_) {
    return sendText(res, 400, 'bad request');
  }
  if (hasControlChars(rel)) {
    return sendText(res, 400, 'bad request');
  }
  if (rel === '/' || rel === '') rel = '/index.html';
  // Páginas conocidas sin .html (Dahel teclea /admin): lista exacta,
  // con o sin barra final. Nada de comodín: cualquier otra ruta sin
  // extensión sigue 404, y las rutas exactas de arriba (/salud,
  // /rooms, /stats/*, /ws) se resuelven antes de llegar aquí.
  const PAGE_ALIASES = {
    '/admin': '/admin.html',
    '/activar': '/activar.html',
    '/novedades': '/novedades.html',
    '/privacidad': '/privacidad.html',
    // Aural Link compartido: /l/ y /l sirven docs/l/index.html
    // (sin esto la carpeta daba 404 a quien no tiene la app).
    '/l': '/l/index.html',
  };
  const aliasKey = rel.length > 1 && rel.endsWith('/')
    ? rel.slice(0, -1) : rel;
  if (Object.prototype.hasOwnProperty.call(PAGE_ALIASES, aliasKey)) {
    rel = PAGE_ALIASES[aliasKey];
  }

  // Sin directory traversal: la ruta resuelta debe quedar dentro de DOCS_DIR.
  const filePath = path.resolve(DOCS_DIR, '.' + rel);
  if (filePath !== DOCS_DIR && !filePath.startsWith(DOCS_DIR + path.sep)) {
    return sendText(res, 404, 'not found');
  }

  fs.stat(filePath, (err, st) => {
    if (err || !st.isFile()) return sendText(res, 404, 'not found');
    const type = MIME[path.extname(filePath).toLowerCase()] ||
      'application/octet-stream';
    // HTML siempre fresco (la sección en vivo y los textos mandan);
    // assets con cache corta razonable.
    const cache = type.startsWith('text/html')
      ? 'no-cache'
      : 'public, max-age=3600';
    res.writeHead(200, {
      'Content-Type': type,
      'Content-Length': st.size,
      'Cache-Control': cache,
      'X-Content-Type-Options': 'nosniff',
      'Referrer-Policy': 'strict-origin-when-cross-origin',
    });
    if (req.method === 'HEAD') return res.end();
    const stream = fs.createReadStream(filePath);
    stream.on('error', () => res.destroy());
    stream.pipe(res);
  });
}

function sendText(res, code, text) {
  if (res.destroyed || res.writableEnded) return;
  const body = Buffer.from(text, 'utf8');
  res.writeHead(code, {
    'Content-Type': 'text/plain; charset=utf-8',
    'Content-Length': body.length,
    'Cache-Control': 'no-store',
    'X-Content-Type-Options': 'nosniff',
  });
  res.end(body);
}

function sendJson(res, code, obj) {
  if (res.destroyed || res.writableEnded) return;
  const body = Buffer.from(JSON.stringify(obj), 'utf8');
  res.writeHead(code, {
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': body.length,
    'Cache-Control': 'no-store',
    'X-Content-Type-Options': 'nosniff',
  });
  res.end(body);
}

// =========================================================================
// GET /rooms -> Cloudflare, cache 5 s, solo GET, solo esa ruta
// =========================================================================

let roomsCache = null; // { at: ms, body: Buffer }
let roomsInFlight = null; // Promise<Buffer> para no martillar en paralelo

function fetchRoomsUpstream() {
  return new Promise((resolve, reject) => {
    const req = https.request(
      {
        host: UPSTREAM_HOST,
        port: UPSTREAM_PORT,
        path: '/rooms',
        method: 'GET',
        headers: { Accept: 'application/json' },
        timeout: ROOMS_UPSTREAM_TIMEOUT_MS,
      },
      (up) => {
        const chunks = [];
        let size = 0;
        up.on('data', (c) => {
          size += c.length;
          if (size > 1024 * 1024) {
            req.destroy(new Error('rooms too large'));
            return;
          }
          chunks.push(c);
        });
        up.on('end', () => {
          if (up.statusCode !== 200) {
            reject(new Error('upstream status ' + up.statusCode));
          } else {
            resolve(Buffer.concat(chunks));
          }
        });
      }
    );
    req.on('timeout', () => req.destroy(new Error('rooms timeout')));
    req.on('error', reject);
    req.end();
  });
}

async function handleRooms(res) {
  const now = Date.now();
  if (roomsCache && now - roomsCache.at < ROOMS_CACHE_MS) {
    return sendRoomsBody(res, roomsCache.body);
  }
  try {
    if (!roomsInFlight) {
      roomsInFlight = fetchRoomsUpstream()
        .then((body) => {
          roomsCache = { at: Date.now(), body };
          return body;
        })
        .finally(() => {
          roomsInFlight = null;
        });
    }
    const body = await roomsInFlight;
    sendRoomsBody(res, body);
  } catch (err) {
    // Error discreto: sin detalle interno, sin payload.
    log('rooms proxy error: ' + err.message);
    if (!res.headersSent) sendJson(res, 502, { error: 'radio no disponible' });
  }
}

function sendRoomsBody(res, body) {
  res.writeHead(200, {
    'Content-Type': 'application/json; charset=utf-8',
    'Content-Length': body.length,
    'Cache-Control': 'no-store',
    'X-Content-Type-Options': 'nosniff',
  });
  res.end(body);
}

// =========================================================================
// Estadísticas anónimas: proxy exacto de /stats/* a Cloudflare
// =========================================================================
//
// Rutas y métodos exactos, destino fijo UPSTREAM_HOST, sin loguear
// cuerpos ni la clave admin (viaja solo en la cabecera
// X-Aural-Admin, que se reenvía tal cual en admin/test y jamás se
// escribe en un log ni en una URL: la query del cliente se descarta).
//   POST /stats/ping    -> proxy, cuerpo máximo 4 KB, sin cache.
//   GET  /stats/resumen -> proxy con cache en memoria de 60 s.
//   GET  /stats/admin   -> proxy con X-Aural-Admin, sin cache.
//   POST /stats/test    -> proxy con X-Aural-Admin, cuerpo máx. 4 KB.
// Método equivocado en ruta exacta = 405 (en el enrutado de abajo);
// ruta parecida pero no exacta = 404 como cualquier estático ausente.
// Esto NO abre un proxy genérico.

const STATS_ROUTES = {
  '/stats/ping': 'POST',
  '/stats/resumen': 'GET',
  '/stats/admin': 'GET',
  '/stats/test': 'POST',
};
const STATS_CACHE_MS = 60000;
const STATS_UPSTREAM_TIMEOUT_MS = 8000;
const STATS_MAX_BODY_BYTES = 4096;

let statsResumenCache = null; // { at: ms, body: Buffer }
let statsResumenInFlight = null; // Promise<Buffer>

function fetchProxyUpstream(pathname, method, body, adminKey, contentType, ip, maxUpstreamBytes) {
  return new Promise((resolve, reject) => {
    // IP real puesta por el puente; la entrante del cliente
    // (si traía X-Aural-Client-IP) nunca se reenvía.
    const headers = {
      Accept: 'application/json',
      'X-Aural-Client-IP': ip || 'desconocida',
    };
    if (body && body.length) {
      headers['Content-Type'] = contentType || 'application/json';
      headers['Content-Length'] = body.length;
    }
    if (adminKey) headers['X-Aural-Admin'] = adminKey;
    const req = https.request(
      {
        host: UPSTREAM_HOST,
        port: UPSTREAM_PORT,
        path: pathname, // ruta exacta, sin query del cliente
        method,
        headers,
        timeout: STATS_UPSTREAM_TIMEOUT_MS,
      },
      (up) => {
        const chunks = [];
        let size = 0;
        up.on('data', (c) => {
          size += c.length;
          if (size > (maxUpstreamBytes || 1024 * 1024)) {
            req.destroy(new Error('upstream too large'));
            return;
          }
          chunks.push(c);
        });
        up.on('end', () => {
          resolve({
            status: up.statusCode || 502,
            contentType: up.headers['content-type'] ||
              'application/json; charset=utf-8',
            body: Buffer.concat(chunks),
          });
        });
      }
    );
    req.on('timeout', () => req.destroy(new Error('upstream timeout')));
    req.on('error', reject);
    if (body && body.length) req.write(body);
    req.end();
  });
}

function sendProxyUpstream(res, upstream) {
  if (upstream.status === 204 || !upstream.body.length) {
    res.writeHead(upstream.status, {
      'Content-Length': 0,
      'Cache-Control': 'no-store',
      'X-Content-Type-Options': 'nosniff',
    });
    return res.end();
  }
  res.writeHead(upstream.status, {
    'Content-Type': upstream.contentType,
    'Content-Length': upstream.body.length,
    'Cache-Control': 'no-store',
    'X-Content-Type-Options': 'nosniff',
  });
  res.end(upstream.body);
}

// Lee el cuerpo con tope duro; null si se pasa (ya respondió 413).
function readProxyBody(req, res, maxBytes) {
  return new Promise((resolve) => {
    const declared = Number(req.headers['content-length']);
    if (Number.isFinite(declared) && declared > maxBytes) {
      sendJson(res, 413, { error: 'cuerpo demasiado grande' });
      req.resume();
      return resolve(null);
    }
    const chunks = [];
    let size = 0;
    let done = false;
    req.on('data', (c) => {
      if (done) return;
      size += c.length;
      if (size > maxBytes) {
        done = true;
        sendJson(res, 413, { error: 'cuerpo demasiado grande' });
        req.resume();
        return resolve(null);
      }
      chunks.push(c);
    });
    req.on('end', () => {
      if (!done) resolve(Buffer.concat(chunks));
    });
    req.on('error', () => {
      if (!done) resolve(null);
    });
  });
}

async function handleStats(req, res, pathname) {
  try {
    if (pathname === '/stats/resumen') {
      const now = Date.now();
      if (statsResumenCache && now - statsResumenCache.at < STATS_CACHE_MS) {
        return sendProxyUpstream(res, {
          status: 200,
          contentType: 'application/json; charset=utf-8',
          body: statsResumenCache.body,
        });
      }
      if (!statsResumenInFlight) {
        statsResumenInFlight = fetchProxyUpstream(
          pathname, 'GET', null, null, null, clientIp(req)
        )
          .then((upstream) => {
            if (upstream.status === 200) {
              statsResumenCache = { at: Date.now(), body: upstream.body };
            }
            return upstream;
          })
          .finally(() => {
            statsResumenInFlight = null;
          });
      }
      return sendProxyUpstream(res, await statsResumenInFlight);
    }
    const isAdminRoute = pathname === '/stats/admin' || pathname === '/stats/test';
    const adminKey = isAdminRoute ? req.headers['x-aural-admin'] : null;
    let body = null;
    if (req.method === 'POST') {
      body = await readProxyBody(req, res, STATS_MAX_BODY_BYTES);
      if (body === null) return; // 413 ya respondido
    }
    const upstream = await fetchProxyUpstream(
      pathname,
      req.method,
      body,
      adminKey,
      req.headers['content-type'],
      clientIp(req)
    );
    sendProxyUpstream(res, upstream);
  } catch (err) {
    // Error discreto: sin detalle interno, sin payload, sin clave.
    log('stats proxy error: ' + err.message);
    if (!res.headersSent) sendJson(res, 502, { error: 'estadísticas no disponibles' });
  }
}


// =========================================================================
// Artistas afiliados: proxy exacto de /artistas* a Cloudflare
// =========================================================================
//
// Mismo patrón que /stats/*, destino fijo UPSTREAM_HOST, sin
// loguear cuerpos ni la clave admin (viaja solo en X-Aural-Admin
// y jamás en una URL: la query del cliente se descarta salvo el
// ?fresco=1 público). Rutas y métodos exactos; ruta parecida
// pero no exacta = 404. Esto NO abre un proxy genérico.
//   GET  /artistas               -> cache en memoria de 5 min;
//                                   ?fresco=1 la salta (perfil).
//   GET  /artistas/admin         -> con X-Aural-Admin, sin cache.
//   POST /artistas/admin         -> con X-Aural-Admin, máx. 64 KB.
//   POST /artistas/admin/borrar  -> con X-Aural-Admin, máx. 64 KB.
// Tras cualquier POST admin se invalida la cache pública para
// que el cambio se vea sin esperar los 5 min.

const ARTISTAS_ROUTES = {
  '/artistas': ['GET'],
  '/artistas/admin': ['GET', 'POST'],
  '/artistas/admin/borrar': ['POST'],
};
const ARTISTAS_CACHE_MS = 5 * 60 * 1000;
const ARTISTAS_MAX_BODY_BYTES = 64 * 1024;
const ARTISTAS_MAX_UPSTREAM_BYTES = 4 * 1024 * 1024;

let artistasCache = null; // { at: ms, body: Buffer }
let artistasInFlight = null; // Promise<upstream> de la lectura pública

async function handleArtistas(req, res, pathname, url) {
  try {
    if (pathname === '/artistas') {
      const fresco = url.searchParams.get('fresco') === '1';
      const now = Date.now();
      if (!fresco && artistasCache &&
          now - artistasCache.at < ARTISTAS_CACHE_MS) {
        return sendProxyUpstream(res, {
          status: 200,
          contentType: 'application/json; charset=utf-8',
          body: artistasCache.body,
        });
      }
      const fetchPublico = () => fetchProxyUpstream(
        pathname, 'GET', null, null, null, clientIp(req),
        ARTISTAS_MAX_UPSTREAM_BYTES
      ).then((upstream) => {
        if (upstream.status === 200) {
          artistasCache = { at: Date.now(), body: upstream.body };
        }
        return upstream;
      });
      if (fresco) return sendProxyUpstream(res, await fetchPublico());
      if (!artistasInFlight) {
        artistasInFlight = fetchPublico()
          .finally(() => { artistasInFlight = null; });
      }
      return sendProxyUpstream(res, await artistasInFlight);
    }
    // Admin: sin cache, clave reenviada tal cual, cuerpo con tope.
    let body = null;
    if (req.method === 'POST') {
      body = await readProxyBody(req, res, ARTISTAS_MAX_BODY_BYTES);
      if (body === null) return; // 413 ya respondido
    }
    try {
      const upstream = await fetchProxyUpstream(
        pathname,
        req.method,
        body,
        req.headers['x-aural-admin'],
        req.headers['content-type'],
        clientIp(req),
        ARTISTAS_MAX_UPSTREAM_BYTES
      );
      if (req.method === 'POST') artistasCache = null;
      sendProxyUpstream(res, upstream);
    } catch (err) {
      // Si el POST llegó a aplicarse y la respuesta se perdió,
      // la cache pública no debe seguir enseñando lo viejo.
      if (req.method === 'POST') artistasCache = null;
      throw err;
    }
  } catch (err) {
    // Error discreto: sin detalle interno, sin payload, sin clave.
    log('artistas proxy error: ' + err.message);
    if (!res.headersSent) sendJson(res, 502, { error: 'artistas no disponibles' });
  }
}

// Foto incrustada de Nicolie Kohly: una sola ruta exacta.
function serveFotoNicolie(req, res) {
  res.writeHead(200, {
    'Content-Type': 'image/jpeg',
    'Content-Length': FOTO_NICOLIE_JPG.length,
    'Cache-Control': 'public, max-age=86400',
    'X-Content-Type-Options': 'nosniff',
  });
  if (req.method === 'HEAD') return res.end();
  res.end(FOTO_NICOLIE_JPG);
}

// =========================================================================
// WebSocket RFC6455 con stdlib (sin permessage-deflate)
// =========================================================================

const WS_GUID = '258EAFA5-E914-47DA-95CA-C5AB0DC85B11';

function wsAccept(key) {
  return crypto.createHash('sha1').update(key + WS_GUID).digest('base64');
}

// Construye un frame. mask=true solo en el tramo cliente->Cloudflare
// (RFC6455: el cliente enmascara, el servidor no).
function buildFrame(fin, opcode, payload, mask) {
  const len = payload.length;
  let headerLen = 2;
  if (len >= 126 && len <= 0xffff) headerLen += 2;
  else if (len > 0xffff) headerLen += 8;
  if (mask) headerLen += 4;
  const frame = Buffer.alloc(headerLen + len);
  frame[0] = (fin ? 0x80 : 0) | (opcode & 0x0f);
  let offset = 2;
  if (len < 126) {
    frame[1] = len;
  } else if (len <= 0xffff) {
    frame[1] = 126;
    frame.writeUInt16BE(len, offset);
    offset += 2;
  } else {
    frame[1] = 127;
    frame.writeBigUInt64BE(BigInt(len), offset);
    offset += 8;
  }
  if (mask) {
    frame[1] |= 0x80;
    const maskKey = crypto.randomBytes(4);
    maskKey.copy(frame, offset);
    offset += 4;
    for (let i = 0; i < len; i++) {
      frame[offset + i] = payload[i] ^ maskKey[i & 3];
    }
  } else {
    payload.copy(frame, offset);
  }
  return frame;
}

/*
 * Parser incremental de frames. Llama onFrame({fin, opcode, payload})
 * por cada frame completo, tal cual llegó (fragmentación incluida: se
 * reenvía fragmento a fragmento, sin reensamblar ni parsear JSON).
 * onError(codigoClose) si el frame viola el protocolo o los límites.
 */
class FrameParser {
  constructor(onFrame, onError) {
    this.buf = Buffer.alloc(0);
    this.onFrame = onFrame;
    this.onError = onError;
    this.fragmentBytes = 0; // acumulado del mensaje en curso
    this.dead = false;
  }

  push(chunk) {
    if (this.dead) return;
    this.buf = this.buf.length ? Buffer.concat([this.buf, chunk]) : chunk;
    for (;;) {
      const frame = this.tryParseOne();
      if (!frame) return; // falta data
      if (this.dead) return;
      this.onFrame(frame);
      if (this.dead) return;
    }
  }

  fail(code) {
    this.dead = true;
    this.onError(code);
  }

  tryParseOne() {
    const buf = this.buf;
    if (buf.length < 2) return null;
    const b0 = buf[0];
    const b1 = buf[1];
    const fin = (b0 & 0x80) !== 0;
    const rsv = b0 & 0x70;
    const opcode = b0 & 0x0f;
    const masked = (b1 & 0x80) !== 0;
    let len = b1 & 0x7f;
    let offset = 2;

    // Sin extensiones negociadas: RSV debe ser 0.
    if (rsv !== 0) return this.fail(1002), null;
    // Opcodes válidos: 0 cont, 1 texto, 2 binario, 8 close, 9 ping, 10 pong.
    if (![0, 1, 2, 8, 9, 10].includes(opcode)) return this.fail(1002), null;

    if (len === 126) {
      if (buf.length < offset + 2) return null;
      len = buf.readUInt16BE(offset);
      offset += 2;
    } else if (len === 127) {
      if (buf.length < offset + 8) return null;
      const big = buf.readBigUInt64BE(offset);
      offset += 8;
      if (big > BigInt(MAX_FRAME_BYTES)) return this.fail(1009), null;
      len = Number(big);
    }
    if (len > MAX_FRAME_BYTES) return this.fail(1009), null;
    // Frames de control: nunca fragmentados y <=125 bytes.
    if (opcode >= 8 && (!fin || len > 125)) return this.fail(1002), null;

    let maskKey = null;
    if (masked) {
      if (buf.length < offset + 4) return null;
      maskKey = buf.subarray(offset, offset + 4);
      offset += 4;
    }
    if (buf.length < offset + len) return null;

    let payload = buf.subarray(offset, offset + len);
    if (masked) {
      const unmasked = Buffer.alloc(len);
      for (let i = 0; i < len; i++) unmasked[i] = payload[i] ^ maskKey[i & 3];
      payload = unmasked;
    } else {
      payload = Buffer.from(payload);
    }
    this.buf = buf.subarray(offset + len);

    // Límite del mensaje fragmentado completo.
    if (opcode === 1 || opcode === 2) this.fragmentBytes = len;
    else if (opcode === 0) this.fragmentBytes += len;
    if ((opcode === 0 || opcode === 1 || opcode === 2) &&
        this.fragmentBytes > MAX_MESSAGE_BYTES) {
      return this.fail(1009), null;
    }
    if (fin && opcode < 8) this.fragmentBytes = 0;

    return { fin, opcode, payload };
  }
}

// =========================================================================
// Puente WS: app <-> este servicio <-> Cloudflare
// =========================================================================

let wsTotal = 0;
const wsPerIp = new Map();

// Solo ?room=CODIGO o ?create=1. Nada más pasa.
function validWsQuery(searchParams) {
  const keys = [...searchParams.keys()];
  if (keys.length !== 1) return null;
  if (keys[0] === 'create' && searchParams.get('create') === '1') {
    return 'create=1';
  }
  if (keys[0] === 'room') {
    const code = searchParams.get('room') || '';
    // CUBA, INTERNACIONAL y códigos Jam alfanuméricos con - y _.
    if (/^[A-Za-z0-9_-]{1,32}$/.test(code)) {
      return 'room=' + encodeURIComponent(code);
    }
  }
  return null;
}

function rejectUpgrade(socket, code, text) {
  const body = Buffer.from(text, 'utf8');
  socket.write(
    'HTTP/1.1 ' + code + ' ' + text + '\r\n' +
    'Content-Type: text/plain; charset=utf-8\r\n' +
    'Content-Length: ' + body.length + '\r\n' +
    'Connection: close\r\n\r\n'
  );
  socket.end(body);
  socket.destroy();
}

/*
 * Abre el WS cliente hacia Cloudflare (host fijo) y, solo si el
 * handshake completa, acepta el upgrade de la app. Si Cloudflare no
 * responde, la app recibe 502 y su bucle de reconexión/fallback (A4)
 * decide; nunca queda un socket a medias.
 */
function handleUpgrade(req, socket, head) {
  socket.on('error', () => {});
  try {
    handleUpgradeInner(req, socket, head);
  } catch (err) {
    // Red global: ningún upgrade tumba el proceso.
    log('upgrade error: ' + (err && err.message));
    try { rejectUpgrade(socket, 400, 'bad request'); } catch (_) {
      socket.destroy();
    }
  }
}

function handleUpgradeInner(req, socket, head) {
  let url;
  try {
    url = new URL(req.url, 'http://puente.local');
  } catch (_) {
    return rejectUpgrade(socket, 400, 'bad request');
  }
  let decodedPath;
  try {
    decodedPath = decodeURIComponent(url.pathname);
  } catch (_) {
    return rejectUpgrade(socket, 400, 'bad request');
  }
  if (hasControlChars(decodedPath) ||
      hasControlChars(url.search)) {
    return rejectUpgrade(socket, 400, 'bad request');
  }
  if (url.pathname !== '/ws') return rejectUpgrade(socket, 404, 'not found');

  const query = validWsQuery(url.searchParams);
  if (!query) return rejectUpgrade(socket, 400, 'bad request');

  const key = req.headers['sec-websocket-key'];
  const version = req.headers['sec-websocket-version'];
  if (!key || version !== '13') {
    return rejectUpgrade(socket, 400, 'bad request');
  }

  const ip = clientIp(req);
  if (wsTotal >= MAX_WS_TOTAL || (wsPerIp.get(ip) || 0) >= MAX_WS_PER_IP) {
    log('ws rechazado por límite ip=' + ip + ' total=' + wsTotal);
    return rejectUpgrade(socket, 503, 'too many connections');
  }

  // Reservar cupo desde ya (también durante el handshake).
  wsTotal += 1;
  wsPerIp.set(ip, (wsPerIp.get(ip) || 0) + 1);
  let released = false;
  const release = () => {
    if (released) return;
    released = true;
    wsTotal -= 1;
    const n = (wsPerIp.get(ip) || 1) - 1;
    if (n <= 0) wsPerIp.delete(ip);
    else wsPerIp.set(ip, n);
  };

  const upstreamKey = crypto.randomBytes(16).toString('base64');
  let established = false;
  let upstreamSocket = null;

  const handshakeTimer = setTimeout(() => {
    if (!established) {
      log('ws handshake upstream timeout ip=' + ip);
      upstreamReq.destroy();
      if (upstreamSocket) upstreamSocket.destroy();
      rejectUpgrade(socket, 502, 'bad gateway');
      release();
    }
  }, UPSTREAM_HANDSHAKE_TIMEOUT_MS);

  function failHandshake(motivo) {
    if (established) return;
    clearTimeout(handshakeTimer);
    log('ws handshake upstream falló (' + motivo + ') ip=' + ip);
    upstreamReq.destroy();
    if (!socket.destroyed) rejectUpgrade(socket, 502, 'bad gateway');
    release();
  }

  // Handshake WS cliente hacia Cloudflare con https.request (stdlib):
  // host fijo, misma query ya validada, sin extensiones negociadas
  // (nada de permessage-deflate en ninguno de los dos tramos).
  const upstreamReq = https.request({
    host: UPSTREAM_HOST,
    port: UPSTREAM_PORT,
    path: '/ws?' + query,
    method: 'GET',
    headers: {
      Connection: 'Upgrade',
      Upgrade: 'websocket',
      'Sec-WebSocket-Key': upstreamKey,
      'Sec-WebSocket-Version': '13',
      // IP real puesta por el puente (sobrescribe la entrante).
      'X-Aural-Client-IP': ip,
    },
  });

  upstreamReq.on('upgrade', (res, upstream, headUpstream) => {
    upstreamSocket = upstream;
    upstream.on('error', () => {});
    if (res.headers['sec-websocket-accept'] !== wsAccept(upstreamKey)) {
      upstream.destroy();
      return failHandshake('accept inválido');
    }
    established = true;
    clearTimeout(handshakeTimer);

    // Aceptar a la app (sin extensiones: nada de permessage-deflate).
    socket.write(
      'HTTP/1.1 101 Switching Protocols\r\n' +
      'Upgrade: websocket\r\n' +
      'Connection: Upgrade\r\n' +
      'Sec-WebSocket-Accept: ' + wsAccept(key) + '\r\n' +
      '\r\n'
    );
    socket.setNoDelay(true);
    upstream.setNoDelay(true);
    log('ws conectado ip=' + ip + ' total=' + wsTotal);

    bridgeSockets(socket, upstream, ip, release);

    // Bytes que ya venían pegados a los handshakes.
    if (head && head.length) socket.emit('data', head);
    if (headUpstream && headUpstream.length) {
      upstream.emit('data', headUpstream);
    }
  });
  upstreamReq.on('response', (res) => {
    res.resume();
    failHandshake('respuesta ' + res.statusCode);
  });
  upstreamReq.on('error', () => failHandshake('error de red'));
  upstreamReq.end();

  socket.once('close', () => {
    if (!established) {
      clearTimeout(handshakeTimer);
      upstreamReq.destroy();
      if (upstreamSocket) upstreamSocket.destroy();
      release();
    }
  });
}

/*
 * Reenvío frame a frame en ambos sentidos, sin parsear JSON.
 * - Ping de protocolo: se responde pong en el mismo tramo (no se
 *   reenvía), así no se toca el ping de aplicación (mensaje texto).
 * - Keepalive propio: ping de protocolo cada 20 s a cada tramo y
 *   timeout de inactividad de 60 s por tramo; si un lado queda
 *   medio abierto (sin frames ni pong), se cierran ambos y el
 *   servidor registra la salida al momento, sin oyentes fantasma.
 * - Close: se propaga al otro lado con el mismo código y motivo.
 * - Backpressure: pausa el origen si el destino acumula; si supera el
 *   umbral duro, cierra esa conexión (no acumular sin límite).
 */
function bridgeSockets(appSocket, upstreamSocket, ip, release) {
  let closed = false;
  let lastAppAt = Date.now();
  let lastUpstreamAt = Date.now();
  let pingTimer = null;
  let idleTimer = null;

  // Keepalive TCP además del ping WS: ayuda a detectar medio
  // abierto en redes móviles que duermen la conexión.
  try { appSocket.setKeepAlive(true, 30000); } catch (_) {}
  try { upstreamSocket.setKeepAlive(true, 30000); } catch (_) {}

  function finish(reason) {
    if (closed) return;
    closed = true;
    if (pingTimer) clearInterval(pingTimer);
    if (idleTimer) clearInterval(idleTimer);
    log('ws desconectado ip=' + ip + ' motivo=' + reason + ' total=' + (wsTotal - 1));
    release();
  }

  function hardClose(reason) {
    finish(reason);
    appSocket.destroy();
    upstreamSocket.destroy();
  }

  // Envía un frame a un destino; false si hubo que cerrar por backpressure.
  function sendTo(dest, source, fin, opcode, payload, mask) {
    if (dest.destroyed || !dest.writable) return false;
    if (dest.writableLength > BACKPRESSURE_BYTES) {
      hardClose('backpressure');
      return false;
    }
    const ok = dest.write(buildFrame(fin, opcode, payload, mask));
    if (!ok || dest.writableLength > PAUSE_BYTES) {
      source.pause();
      dest.once('drain', () => {
        if (!closed) source.resume();
      });
    }
    return true;
  }

  function makeSide(source, dest, destMask, name) {
    const parser = new FrameParser(
      (frame) => {
        if (closed) return;
        // Cualquier frame (pong incluido) es señal de vida de
        // este tramo para el timeout de inactividad.
        if (name === 'app') lastAppAt = Date.now();
        else lastUpstreamAt = Date.now();
        if (frame.opcode === 9) {
          // Ping de protocolo -> pong en este mismo tramo.
          sendTo(source, source, true, 10, frame.payload, name === 'upstream');
          return;
        }
        if (frame.opcode === 10) return; // pong: se consume aquí
        if (frame.opcode === 8) {
          // Propagar cierre con mismo código/motivo y cerrar ambos.
          const code = frame.payload.length >= 2
            ? frame.payload.readUInt16BE(0)
            : 1005;
          sendTo(dest, source, true, 8, frame.payload, destMask);
          // Eco de close al que cerró, si aún no lo recibió.
          sendTo(source, source, true, 8, frame.payload, name === 'upstream');
          finish('close ' + code + ' desde ' + name);
          setTimeout(() => {
            appSocket.destroy();
            upstreamSocket.destroy();
          }, 250).unref();
          appSocket.end();
          upstreamSocket.end();
          return;
        }
        // Texto/binario/continuación: tal cual, sin mirar el contenido.
        sendTo(dest, source, frame.fin, frame.opcode, frame.payload, destMask);
      },
      (code) => {
        // Frame inválido o demasiado grande: cierre limpio con código.
        const payload = Buffer.alloc(2);
        payload.writeUInt16BE(code, 0);
        sendTo(source, source, true, 8, payload, name === 'upstream');
        sendTo(dest, source, true, 8, payload, destMask);
        finish('frame inválido ' + code + ' desde ' + name);
        setTimeout(() => {
          appSocket.destroy();
          upstreamSocket.destroy();
        }, 250).unref();
        appSocket.end();
        upstreamSocket.end();
      }
    );
    source.on('data', (chunk) => parser.push(chunk));
  }

  // app -> Cloudflare: el tramo cliente enmascara.
  makeSide(appSocket, upstreamSocket, true, 'app');
  // Cloudflare -> app: el tramo servidor no enmascara.
  makeSide(upstreamSocket, appSocket, false, 'upstream');

  // Ping de protocolo a cada tramo (hacia la app sin máscara,
  // hacia Cloudflare enmascarado como cliente). La respuesta pong
  // actualiza lastAppAt/lastUpstreamAt en makeSide.
  pingTimer = setInterval(() => {
    if (closed) return;
    try {
      if (!appSocket.destroyed && appSocket.writable) {
        appSocket.write(buildFrame(true, 9, Buffer.alloc(0), false));
      }
      if (!upstreamSocket.destroyed && upstreamSocket.writable) {
        upstreamSocket.write(buildFrame(true, 9, Buffer.alloc(0), true));
      }
    } catch (_) {
      hardClose('error enviando ping');
    }
  }, WS_PING_INTERVAL_MS);
  pingTimer.unref();

  // Timeout de inactividad: un tramo sin frames ni pong en 60 s
  // está medio abierto; cerrar ambos lados para que el servidor
  // deje de contarlo como oyente/participante.
  idleTimer = setInterval(() => {
    if (closed) return;
    const now = Date.now();
    if (now - lastAppAt > WS_IDLE_TIMEOUT_MS) {
      hardClose('inactividad tramo app');
    } else if (now - lastUpstreamAt > WS_IDLE_TIMEOUT_MS) {
      hardClose('inactividad tramo upstream');
    }
  }, WS_IDLE_CHECK_MS);
  idleTimer.unref();

  appSocket.once('close', () => {
    if (!closed) {
      finish('socket app cerrado');
      upstreamSocket.destroy();
    }
  });
  upstreamSocket.once('close', () => {
    if (!closed) {
      finish('socket upstream cerrado');
      appSocket.destroy();
    }
  });
  appSocket.once('error', () => {
    if (!closed) hardClose('error socket app');
  });
  upstreamSocket.once('error', () => {
    if (!closed) hardClose('error socket upstream');
  });
}

// =========================================================================
// Servidor HTTP
// =========================================================================

const server = http.createServer((req, res) => {
  // Red global: ningún GET (/%00 incluido) tumba el proceso.
  try {
    handleHttp(req, res);
  } catch (err) {
    log('http error: ' + (err && err.message));
    try {
      if (!res.headersSent) sendText(res, 500, 'error');
      else res.destroy();
    } catch (_) {
      res.destroy();
    }
  }
});

function handleHttp(req, res) {
  let url;
  try {
    url = new URL(req.url, 'http://puente.local');
  } catch (_) {
    return sendText(res, 400, 'bad request');
  }
  const pathname = url.pathname;
  let decodedPath;
  try {
    decodedPath = decodeURIComponent(pathname);
  } catch (_) {
    return sendText(res, 400, 'bad request');
  }
  if (hasControlChars(decodedPath)) {
    return sendText(res, 400, 'bad request');
  }

  if (pathname === '/salud') {
    if (req.method !== 'GET' && req.method !== 'HEAD') {
      return sendText(res, 405, 'method not allowed');
    }
    return sendText(res, 200, 'ok');
  }

  if (pathname === '/rooms') {
    if (req.method !== 'GET') return sendText(res, 405, 'method not allowed');
    return handleRooms(res);
  }

  if (Object.prototype.hasOwnProperty.call(STATS_ROUTES, pathname)) {
    if (req.method !== STATS_ROUTES[pathname]) {
      return sendText(res, 405, 'method not allowed');
    }
    return handleStats(req, res, pathname);
  }

  if (pathname === '/artistas/nicolie-kohly.jpg') {
    if (req.method !== 'GET' && req.method !== 'HEAD') {
      return sendText(res, 405, 'method not allowed');
    }
    return serveFotoNicolie(req, res);
  }

  if (Object.prototype.hasOwnProperty.call(ARTISTAS_ROUTES, pathname)) {
    if (!ARTISTAS_ROUTES[pathname].includes(req.method)) {
      return sendText(res, 405, 'method not allowed');
    }
    return handleArtistas(req, res, pathname, url);
  }

  if (pathname.startsWith('/artista/')) {
    if (req.method !== 'GET' && req.method !== 'HEAD') {
      return sendText(res, 405, 'method not allowed');
    }
    // Solo un slug con su forma (minúsculas, dígitos y guiones
    // simples entre palabras); cualquier otra cosa bajo
    // /artista/ es 404, sin comodines.
    const slug = pathname.slice('/artista/'.length)
      .replace(/\/$/, '');
    if (!/^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(slug) || slug.length > 64) {
      return sendText(res, 404, 'not found');
    }
    return serveStatic(req, res, '/artista.html');
  }

  if (pathname.startsWith('/join/')) {
    if (req.method !== 'GET' && req.method !== 'HEAD') {
      return sendText(res, 405, 'method not allowed');
    }
    // Solo un código de sala con su forma; cualquier otra
    // cosa bajo /join/ es 404, sin comodines.
    const code = pathname.slice('/join/'.length)
      .replace(/\/$/, '');
    if (!/^[A-Za-z0-9-]{4,12}$/.test(code)) {
      return sendText(res, 404, 'not found');
    }
    return serveStatic(req, res, '/join.html');
  }

  if (pathname === '/ws') {
    // Sin upgrade no hay nada que servir aquí.
    return sendText(res, 426, 'upgrade required');
  }

  if (req.method !== 'GET' && req.method !== 'HEAD') {
    return sendText(res, 405, 'method not allowed');
  }
  serveStatic(req, res, pathname);
}

server.on('upgrade', handleUpgrade);

// Peticiones malformadas a nivel HTTP: 400 y cierre, sin ruido.
server.on('clientError', (err, socket) => {
  try {
    if (socket.writable) {
      socket.end(
        'HTTP/1.1 400 Bad Request\r\nConnection: close\r\n\r\n'
      );
    } else {
      socket.destroy();
    }
  } catch (_) {
    socket.destroy();
  }
});

// Timeouts sanos: el upgrade WS no debe morir por el timeout HTTP.
server.headersTimeout = 30000;
server.requestTimeout = 30000;
server.timeout = 0; // los WS viven lo que viva la sala

if (require.main === module) {
  server.listen(PORT, () => {
    log('puente Aural escuchando en puerto ' + PORT +
        ' (docs: ' + DOCS_DIR + ', upstream: ' + UPSTREAM_HOST + ')');
  });
}

// Solo para pruebas locales; en Render se ejecuta como programa principal.
module.exports = { buildFrame, FrameParser, validWsQuery, wsAccept,
  hasControlChars, clientIp };
