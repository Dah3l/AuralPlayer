# Historial de cambios — AuralPlayer

Todas las novedades de cada versión del APK, de la más reciente a la primera.
Este archivo es la constancia oficial de cambios; las notas de cada release
en GitHub salen de aquí.

- **Jam ahora se llama Aural Party, y nace como tú elijas**: la sala compartida cambia de nombre en toda la app —menús, diálogos, avisos, «Empezar Aural Party», «Aural Party online» y «Aural Party local»— sin que cambie nada por dentro: las salas, los códigos y los enlaces de siempre siguen funcionando igual. Y al empezar un álbum, una playlist o una selección sin sala activa, Aural ya no crea la sala online automáticamente buscando las canciones en internet: primero te pregunta si la quieres online, cada quien desde donde esté, o local, en la misma WiFi o punto de acceso con tus canciones sonando tal cual desde tu teléfono. El campo del chat queda completo sobre el teclado, con su borde y el botón de enviar a la vista, y la cabecera de la sala se acorta y alinea sus elementos. En el menú de una canción, «Compartir» abre ahora la hoja completa de compartir —archivo si es local, Aural link, Aural Card, «escuchando ahora» y Aural Short— igual que en el reproductor, no solo el enlace. Las dos emisoras de Radio Aural, CUBA e INTERNACIONAL, viven también en el feed de Inicio con lo que suena, cuántos oyen y entrada directa. Y la sincronización del Aural Party local se aprieta un poco más: el anfitrión reporta su posición el doble de seguido y quien se une corrige antes y con más decisión, sin reubicar al anfitrión ni meter saltos constantes.
- **Reanudar en el Jam también suelta parejo y la fila del álbum respira**: la primera canción ya sonaba sincronizada, pero al pausar y reanudar quien mandaba arrancaba al toque y el otro equipo cuando le llegaba la orden, y ese desfase se notaba. Ahora reanudar es una suelta sincronizada igual que el arranque, en Jam local y en Jam online: la posición se congela, todos esperan la misma mini-cuenta y suenan a la vez, también quien manda; la alineación se rearma en cada cambio y reanudación y el anfitrión reporta su posición real enseguida. La radio sigue entrando al directo sin esperar. Y en álbumes y playlists el botón de Jam queda solo con su icono, sin texto, y el menú de gestión sube a los tres puntitos de arriba en la portada, fusionado con el de la imagen donde ya existía: la fila de botones ya cabe sin desplazar y no se pierde ninguna opción.
- **El Jam deja de nacer adelantado y ya no depende de la hora de tu teléfono**: quedaba alrededor de un segundo de diferencia entre equipos porque, si tu teléfono procesaba la suelta de la canción en el último instante de la mini-cuenta atrás, la posición esperada nacía adelantada en toda esa cuenta, y si la preparación terminaba un poco tarde la canción arrancaba desde cero con ese retraso plantado. Ahora la posición solo avanza desde que la cuenta suelta, procesarla tarde ya no sesga nada, y entrar tarde es entrar en la posición que toca. Además, toda la sincronización —Jam local, Jam online y radio— se mide con un reloj interno que no depende de la hora puesta en el equipo ni salta si el sistema la corrige: en Jam local manda el tiempo del anfitrión, en internet el del servidor, y la radio también mide su reloj contra el servidor mientras suena. La micro-velocidad que afina la sincronía ya no se confunde con tu velocidad elegida. En Jam local, anfitrión e invitado deben llevar esta misma versión. El diagnóstico de la sala ahora también dice qué rama de arranque se usó y de qué fuente suena la pista.
- **El Jam se pega a lo que oye el anfitrión, no a una cuenta teórica**: quedaba alrededor de un segundo de diferencia entre teléfonos, en Jam local y en Jam online, fuera quien fuera el anfitrión, porque quien se unía se alineaba a la posición teórica de la sala y el anfitrión suena un poco detrás de esa teoría por lo que tarda su teléfono en arrancar el audio. Ahora el anfitrión le dice a la sala su posición real cada pocos segundos y los demás se alinean a esa, con una alineación inicial al arrancar la canción y correcciones suaves sin saltos constantes; el anfitrión nunca se mueve. El diagnóstico de la sala ahora enseña los números en milisegundos —posición, esperada, deriva, reloj y velocidad— para poder comprobarlo en los dos equipos.
- **Jam parejo sin reubicaciones y letra también en canciones online**: la sincronización deja de mover la canción a cada rato. En Jam local el anfitrión es la referencia y nunca se reubica; quien se une se alinea sonando una pizca más rápido o más lento, sin saltos, y solo salta si el desfase es grande de verdad. En Jam online Aural ahora mide el reloj contra el servidor mientras la sala suena, así el desfase de alrededor de un segundo entre teléfonos baja a unos cientos de milisegundos constantes, también sin reubicaciones constantes. Con una sala Jam activa, la opción Jam del menú de canción —biblioteca, reproductor y donde ya salía— da dos variantes según tu permiso: reproducir directamente en la sala si mandas tú, o añadir a la cola si tienes permiso de añadir, además de empezar un Jam nuevo; sin sala activa, empezar Jam nuevo sigue como estaba. Y en el menú del reproductor vuelve «Agregar letra» para las canciones online fuera de una sala, que es donde buscar la letra en línea sí es útil; en radio, podcast y dentro de una sala sigue sin salir, como estaba.
- **Tus canciones locales suenan en el Jam local, parejas en los dos teléfonos**: en una sala Jam local ya puedes añadir tus canciones del dispositivo tal cual, desde un álbum o playlist, desde el menú de cada canción en la biblioteca y desde el reproductor, respetando el permiso de la sala y sin buscarlas en internet. El invitado las escucha desde tu teléfono por la misma WiFi o punto de acceso, sin gastar datos móviles, y solo dentro de la sala: al salir, ese acceso se apaga. La sincronización local se afina midiendo la red real entre los teléfonos, con arranque parejo y corrección de la deriva sin reiniciar la carga. Y la sala gana aire: fuera la tarjeta de invitar de la cola, el código de 4 dígitos y el icono del QR viven ahora en la cabecera, y el QR se abre en su ventana al tocarlo. En el Jam de internet todo sigue como estaba, con su equivalente en línea.
- **El anfitrión del Jam local entra en su sala al instante, también con VPN**: crear una Jam local ya no depende de que tu teléfono se conecte consigo mismo por la red, que con la VPN activa podía quedarse buscando al anfitrión siendo tú el anfitrión y no entrar nunca. Ahora eres el servidor y estás dentro en el mismo momento de crearla, con tu código de 4 dígitos y tu QR listos para invitar; solo quienes se unen te buscan en «Cerca de ti» y entran con el código o el escáner, como hasta ahora.
- **El anfitrión entra a su Jam local y el QR se escanea dentro de Aural**: al crear una Jam local ahora entras en tu sala en el mismo momento, como anfitrión, y dentro ves la info para invitar en tu misma WiFi o punto de acceso con el código de 4 dígitos grande y visible; tu propia sala ya no te aparece en «Cerca de ti» como si fueras un invitado. El QR ya no está siempre en la sala: queda tras el botón «Ver QR», que lo abre en una ventana cuando lo necesitas. Y quien se une puede tocar «Escanear QR del anfitrión» y apuntar con la cámara sin salir de la app —el permiso se pide solo en ese momento y, si lo niegas, sigues pudiendo entrar por «Cerca de ti» con el código—. La pantalla Salas Jam se ordena con dos pills arriba, «Jam online» y «Jam local», y cada una enseña solo lo suyo.
- **Jam local sin buscar IP y Salas Jam ordenada**: crear una Jam local ya no obliga a nadie a teclear direcciones raras. La sala aparece sola en «Cerca de ti» en los teléfonos que estén en tu misma WiFi o conectados a tu punto de acceso: tocan tu sala, teclean el código de confirmación de 4 cifras que enseña tu pantalla y entran. Ese código cambia cada vez que entra alguien nuevo y también caduca solo, así que no sirve para que entre cualquiera de la red ni se puede reutilizar; quien ya estaba dentro reconecta sin volver a teclearlo. El QR sigue ahí como atajo, con la confirmación incluida. Y la pantalla Salas Jam se ordena en dos apartados claros, Jam en línea y Jam local, cada uno con lo suyo y un solo botón principal, sin la columna mezclada de antes.
- **Jam local: escuchar juntos en el mismo lugar, sin internet**: ahora puedes crear una sala Jam en tu propio teléfono y que los demás entren por código o escaneando el QR con la cámara, estando en la misma WiFi o conectados a tu punto de acceso. Es la misma sala de siempre —cola, chat, arranque parejo esperando a que todos estén listos— pero la sincronización va por la red local y no gasta megas de nadie. Las canciones suenan de la copia de cada teléfono si la tiene descargada, o en línea si hay internet; a quien no tenga una canción sin conexión se le avisa claro sin romper la sala. Si el anfitrión cierra, todos reciben el aviso y vuelven a su reproducción normal. La radio y el Jam de internet quedan igual que antes.
- **Entrar a la radio y al Jam sin VPN**: Aural ahora entra primero por su propia web, que en Cuba abre sin VPN, y solo si ese camino no responde cae sola al servidor directo de siempre, dentro del mismo intento y sin que tengas que tocar nada. Las tarjetas de Emisoras también piden primero por la web y al abrirlas la app despierta el puente en segundo plano. En la pestaña Diagnóstico de la sala verás por qué camino entraste: «vía web» o «vía directo».
- **La radio en vivo, también en la web**: la página de Aural enseña qué suena ahora en CUBA e INTERNACIONAL, con su portada, cuántos están oyendo y la barra avanzando en directo, actualizándose sola sin recargar. Es el primer paso para entrar a la radio y al Jam sin VPN: la web hará de puente con el servidor, que sigue siendo el mismo de siempre.
- **Corrección interna del selector de destino del Jam**: un error de compilación por un import que faltaba en la pantalla principal dejaba el build en rojo; corregido añadiendo el import, igual que en el resto de la app. Sin cambio visible: el selector entre añadir a la sala actual o empezar un Jam nuevo queda como estaba.
- **Corrección interna del chat de la sala**: un error de compilación en el auto-scroll del chat al abrir el teclado dejaba el build en rojo; corregido leyendo el inset del teclado en contexto composable. Sin cambio visible: el campo sigue pegado al teclado y el último mensaje a la vista.
- **En el Jam, la canción arranca pareja para todos**: al cambiar de canción, saltar a la siguiente o empezar la cola, Aural prepara la pista en cada teléfono y espera a que todos estén listos antes de soltarla a la vez, para que nadie se quede atrás cargando mientras los demás ya van por la mitad. Verás «Esperando a que todos estén listos…» con quién ya está listo y quién sigue preparando; si un teléfono tarda demasiado o no puede con esa canción, la sala no se queda bloqueada y arranca igual al llegar el tope. Quien manda también espera con la sala, y pausar o mover la barra cancela la espera al instante. La radio no espera a nadie: entras al directo como siempre.
- **Varias listas DJ guardadas en cada emisora**: como DJ ya puedes preparar listas con nombre en CUBA y en INTERNACIONAL —por ejemplo una de noche y otra de mañana—, crearlas desde cero o copiando la que suena, editarlas sin que la radio se entere, renombrarlas y borrar las que sobren. La que está en el aire lleva su insignia «En el aire» y no se puede borrar. Al aplicar otra lista, la canción que suena no se corta: la siguiente ya sale de la lista nueva; y si quieres el corte ya, «Aplicar ahora» empieza la lista desde la primera para todos. Editar no es estar en el aire: el editor dice siempre qué lista estás tocando. Los oyentes no ven las listas, solo oyen la cola que toca.
- **El chat ya dice quién está escribiendo y la radio recuerda su historial**: en una sala Jam y en las emisoras verás «X está escribiendo…» sobre el campo (si escriben varios, «Varias personas están escribiendo…», sin nombres), en una fila fija que no mueve la lista. El historial de CUBA e INTERNACIONAL ahora vive en el servidor: sales, vuelves a entrar y la conversación sigue ahí, y subiendo en el chat cargas mensajes anteriores. En las salas Jam el chat sigue siendo efímero: sala nueva, sin historial viejo. Y enviar ya no se pierde: tu mensaje se ve al instante como «Enviando…» y, si se cae la conexión, sale solo al reconectar y llega una sola vez. El DJ de una emisora puede borrar un mensaje del historial y queda marcado como «Mensaje eliminado», también dentro de las citas.
- **Agregar al Jam desde tu biblioteca, eligiendo a dónde va**: ahora puedes mandar un álbum, una playlist, una canción suelta o varias marcadas a un Jam desde la biblioteca, el menú de la canción, el reproductor o la selección múltiple. Si ya estás en una sala donde puedes añadir, Aural te pregunta antes de hacer nada: añadir a tu sala actual —sin cortar lo que suena— o empezar un Jam nuevo; si no puedes añadir en esa sala, o estás en la radio, solo te ofrece empezar uno nuevo avisándote de que saldrás de la actual. Tus canciones descargadas entran directas y las locales se buscan en línea; las que no se encuentren quedan fuera con su aviso, y si la cola de tu sala está casi llena entra solo lo que quepa, diciéndotelo. En la radio ya no aparece la acción de Jam: la lista de la emisora se sigue editando desde la pestaña DJ.
- **En la sala y la radio, los controles responden al toque**: si mandas tú en una sala Jam o eres el DJ de la radio, pausar, dar play, saltar de canción y mover la barra ahora actúan en tu teléfono en el mismo instante en que tocas, sin esperar a que el servidor conteste; la sala se sincroniza detrás como siempre y, si el servidor no confirma, vuelves solo a lo que manda la sala con un aviso. El doble toque de pausa deshace, la barra ya no rebota atrás al soltarla y el icono cambia al instante igual en la sala, el mini-reproductor, el reproductor grande y la notificación. El cambio de canción en radio y Jam sigue siendo corte limpio, sin fundido, aunque tengas el fundido activado en Ajustes. Y fuera de la sala, pausar mientras una canción carga ya pausa de verdad, y saltar desde la notificación funde igual que saltar desde la app.
- **Un solo menú de canción, con iconos, para todo**: el menú de los tres puntitos ahora es el mismo para tus canciones locales y para las de en línea, con su icono en cada acción y las playlists en su propia página dentro del menú; las locales ya no enseñan «Descargar» y las de en línea guardadas en una playlist ya no pierden sus opciones. Y cuando suena la radio, una sala Jam o una canción en línea, el menú del reproductor deja de ofrecer lo que es del archivo local —eliminar, editar, cambiar portada, agregar letra y compartir el archivo— y se queda con lo que sí tiene sentido: guardar en playlist, descargar si aún no la tienes, temporizador, ecualizador, información y compartir el enlace, la tarjeta o el video de letra. En una emisora en vivo quedan temporizador, ecualizador, información y compartir. La velocidad ya no se puede tocar dentro de una sala o la radio, para no desincronizarte, y el temporizador en sesión pausa solo en tu teléfono, nunca a toda la sala.
- **El chat de la sala, pegado al teclado**: al abrir el teclado en el chat de una sala Jam o de la radio, el campo de escribir queda justo encima del teclado, sin el hueco que sobraba entre el campo y las teclas y sin saltos al teclear. Y si estabas al final de la conversación, el último mensaje se queda a la vista sobre el campo; si estabas leyendo mensajes de arriba, la lista no se mueve.
- **En la radio y como oyente, la barra del Now Playing ya no se arrastra**: fuera de la sala, en el reproductor grande, la barra de progreso sigue avanzando con el directo pero ya no se puede mover de posición si eres oyente de la radio o de una sala donde no mandas; se ve igual de viva, con su bolita y su color, simplemente no se deja arrastrar. Quien manda —anfitrión, co-anfitrión o DJ— conserva su barra y su búsqueda como hasta ahora, y fuera de la radio y el Jam el Now Playing no cambia en nada.
- **Chat a pantalla completa, reproductor que se contrae y carga sin engañar**: al tocar Chat el reproductor se recoge en una mini-barra con portada, título y play/pausa según tu rol y el chat se queda con casi toda la pantalla, con el compositor abajo y el teclado sin taparlo ni esconder el último mensaje; atrás vuelve a la sala, sin salir de ella. El botón de la esquina del reproductor lo contrae o lo expande a voluntad en cualquier pestaña: si lo contraes tú, se queda contraído al cambiar de pestaña, y si se contrajo solo por entrar al chat, al volver a la cola se expande solo. Responder ahora es un icono al lado de cada mensaje de los demás, ya no hay que tocar el mensaje ni buscar el botón de texto. La pestaña «Gente» pasa a llamarse «En sala». Y al entrar a la radio o cambiar de canción, mientras el audio aún no suena en tu teléfono verás «Cargando…» en vez de una barra ya avanzada que confunde; en cuanto suena, el progreso real del directo.
- **Menú online con iconos, directo al Jam y «Empezar Jam» desde tus listas**: el menú de una canción en línea enseña cada acción con su icono y, si estás en una sala donde puedes añadir, «Añadir a la lista del Jam» la mete en la cola sin salir de donde estás; guardar en playlist se abre como una página dentro del mismo menú, deslizando a un lado. Y en álbumes y playlists, locales y en línea, el botón «Empezar Jam» crea una sala con el nombre de la lista y la pone a sonar: las canciones que ya tienes entran directas, las locales se buscan en línea y solo entran si coinciden de verdad (si alguna no se encuentra, te lo dice: «18 de 20 entraron»), hasta 100 canciones. Si ya estabas en otra sala o en la radio, te avisa antes de salir de la actual.
- **Cola Jam que se arrastra, con portadas y sin números**: la cola de la sala y de la radio enseña la miniatura de cada canción sin numerar las posiciones. Quien manda reordena arrastrando desde el asa de la derecha, como en la cola de reproducción normal, y quita canciones con la X al instante; el nuevo orden se manda a la sala una sola vez al soltar. El título tiene su sitio hasta en dos líneas y el «por quién» ya no se corta nunca. Como oyente y en la radio la cola se ve igual, sin asa ni X.
- **En el Jam y la radio manda la sala, también desde fuera**: pausar, dar play, saltar o buscar desde el mini-reproductor, el Now Playing, la notificación o los auriculares ya no toca tu reproductor por su cuenta: si mandas tú, se difunde a la sala como con los botones de dentro; si eres oyente, pausas solo en tu teléfono y al dar play vuelves al directo, y el salto no te desincroniza. Fuera la etiqueta «Pausado en tu teléfono»: queda un solo botón play/pausa como el de quien manda, con «Volver al directo» cuando estás en pausa. Y «Salir» ahora se ve de un vistazo, con su botón y su icono de puerta, igual en la sala y en la radio.
- **Jam sin carteles de espera y con botón anterior**: tocar varias cosas seguidas en la sala ya no pierde la segunda acción ni saca el cartel de «espera» — play, pausa, siguiente, reordenar la cola y añadir canciones salen en orden por una sola puerta que respeta el freno del servidor, y si aun así el servidor frena, la acción se reintenta sola sin avisar. El aviso de estado ya no empuja la lista, escribir en el chat ya no se bloquea por tocar los controles, y quien manda tiene anterior/play/siguiente con cuerpo: anterior reinicia la canción si lleva más de 3 segundos o vuelve a la anterior de la sesión (en radio con DJ, la anterior de la lista). Fuera el botón de nota musical: tocar una canción de la cola la pone ahora.
- **Añadir varias canciones de una vez y Jam más elegante**: marca varias de varias búsquedas y «Añadir N» las mete en orden, con portadas visibles. La sala pierde las tarjetas con borde y el texto repetido: código protagonista con copiar/compartir en iconos, una sola acción clara y estado vacío limpio, en Sakura y en temas oscuros.
- **Botones de la sala que se notan**: copiar el código avisa, invitar nunca falla en silencio, cambiar Colaborativa/Solo anfitrión y reordenar o quitar de la cola se ve al instante. Ningún botón de la sala falla sin decir por qué.
- **Jam/Radio, atrás como debe ser**: estando en una sala o en la radio, atrás vuelve a la pantalla anterior sin salir de la app ni abandonar la sala; la música sigue sonando y al reabrir Jam sigues en la misma sala. «Salir» sigue siendo lo único que abandona.
- **Si ya la tienes, suena de tu teléfono** — en la radio y el Jam, una canción que ya tengas descargada en Aural o en tu biblioteca suena desde el archivo local, sin gastar datos resolviendo el stream, y la siguiente se prepara igual. Si ese archivo fallara, Aural cae sola a la versión en línea sin cortar la sesión, y el diagnóstico de la sala dice «local» cuando suena de tu teléfono.
- **Pausar en tu teléfono sin salir del directo** — en la radio y como oyente en una sala ya puedes pausar solo para ti: la sala sigue viva, el chat y la cola se actualizan, y al reanudar vuelves a la posición en directo de ese momento, no a donde pausaste. También vale pausando desde la notificación.
- **Chat de sala que se entiende y radio distinta del Jam** — cada mensaje lleva su avatar y nombre, los tuyos a un lado y los de los demás al otro, con botón «Responder» visible y la cita marcada con su barra teal para saber quién responde a quién. Y la radio ya no se mezcla con la sala Jam: la estación se ve en directo con su cola de solo lectura y su pestaña DJ, y la sala muestra su código, su modo y los controles que te tocan según tu rol.
- **En la radio y el Jam, corte limpio** — con una estación o sala sonando ya no entra el fundido entre canciones de Ajustes: el cambio lo manda el servidor y llega al segundo exacto, sin que tu teléfono funda por su cuenta con la siguiente precargada. Fuera de la radio, el fundido sigue como lo tengas configurado.
- **Radio y Jam con mejor aire** — el Now Playing ya no duplica el indicador de la radio o la sala y los kbps vuelven a una línea; las pestañas Cola, Chat, En sala y DJ y los botones de la sala tienen tamaño cómodo para el dedo; y las tarjetas de CUBA e INTERNACIONAL en Emisoras muestran el nombre entero, cuántos están oyendo y la canción con su artista sin cortar la información.
- **Emisoras al día y chip en el Now Playing** — las tarjetas de CUBA e INTERNACIONAL se refrescan solas cada 20 segundos mientras estás en Emisoras, con los oyentes y lo que suena legibles en dos líneas, y si la radio no responde lo dicen claro en vez de quedarse viejas. Y cuando escuchas una estación o estás en una sala Jam, el Now Playing lo muestra con un chip discreto «Radio Aural» o «Jam» junto a las demás etiquetas de la canción.
- **Radio y Jam que no se traban resolviendo la siguiente** — al cambiar de canción en una sala o estación, la nueva nace desde el principio con una cuenta atrás corta para que cada teléfono prepare su audio y todos arranquen a la vez, nunca casi al final heredando la posición de la anterior. Cuando quedan unos 30 segundos, Aural ya resuelve en segundo plano la siguiente de la cola o de la estación y reutiliza los streams ya resueltos, así el cambio es casi instantáneo aunque la resolución tarde. El diagnóstico temporal de la sala ahora también dice cuánto tardó en resolverse la canción y si vino de la caché o de la preparación anticipada.
- **Radio Aural y salas Jam** — las estaciones CUBA e INTERNACIONAL fijas arriba en Emisoras, siempre visibles con sus oyentes y lo que suena, y salas Jam privadas desde el icono de Jam junto a los tres puntitos para escuchar la misma canción al mismo segundo con tu gente: crear sala colaborativa o solo anfitrión, unirse por código o enlace aural://jam, cola y chat sincronizados, co-anfitrión y traspaso de anfitrión. El servidor solo sincroniza el estado; cada teléfono reproduce por su cuenta. En la radio no se puede pausar ni saltar: la app te devuelve al directo, y si una canción no se puede reproducir en tu teléfono se salta a la siguiente diciéndotelo claro, nunca en silencio sin explicación. Modo DJ con clave de admin (solo en memoria de la sesión, nunca guardada) para tomar el control y editar las listas de las estaciones desde la búsqueda online de Aural. Reconexión automática si se cae la conexión, sin bloquear tu música local. Las estaciones se ven en tarjetas grandes con la portada de lo que suena, y dentro de la sala todo queda en pestañas (Cola, Chat, En sala y DJ) con lo que suena siempre arriba. La radio respeta los márgenes de tu teléfono (barra de notificaciones y de navegación) y los textos se leen bien en tema claro y oscuro. En una sala Jam, quien manda tiene el botón «Reproducir la cola» siempre a la vista, y si la cola está vacía la app te dice que añadas la primera canción.
- **Radio y Jam que arrancan sin pelear con la carga** — entrar a una estación o reproducir la cola de una sala ya no reinicia la canción una y otra vez mientras carga en conexiones lentas: cada canción se carga una sola vez, la cola la manda el servidor y no desaparece al reproducir, y si una canción no puede sonar en tu teléfono Aural lo dice claro y la sala sigue con la siguiente. Dentro de la sala verás además un diagnóstico temporal con el estado real del reproductor, para cazar cualquier fallo que quede.
- **Radio y Jam sin recargarse cada dos segundos** — la sala ya no se recarga en bucle con el cartel de reconectando, el código de tu sala Jam no cambia solo ni la cola desaparece al reproducir, y salir de la sala sale al instante y libera los controles. Si algo falla dentro de la sala, el diagnóstico temporal lo dice claro en vez de quedarse en silencio.
- **Destello aproximado para letras por línea** — si una canción solo tiene letra sincronizada por línea (como pasa mucho en español), Aural estima el destello palabra por palabra repartiendo el tiempo de cada verso entre sus palabras, en el teléfono y sin gastar datos. Viene encendido y se puede apagar en Ajustes → Letras o en «Ajuste de letra». Se marca como aproximación, nunca como sincronía real: el micrófono sigue atenuado con una tilde junto a él y la hoja de fuentes lo dice claro. Si hay letra palabra por palabra real guardada, manda la real y la aproximación ni se calcula.
- **Ajuste de sincronía hasta ±10 s** — el ajuste de letra por canción ahora llega a diez segundos para cada lado (antes cinco), con los mismos chips de ±1 s y ±250 ms, aplicado en vivo y guardado por canción.

## v1.5.3 — 2026-12-12
- **Tus letras se quedan en el teléfono, y tú eliges cuál ves** — cada letra que se busca y se encuentra se guarda en disco bajo su fuente, y ninguna se pierde al cambiar la fuente: puedes cambiar entre las guardadas también sin conexión. Si eliges LRCLIB ves su letra normal, sin destello forzado, aunque tengas guardada una palabra por palabra de otra fuente; si la fuente elegida no tiene esa canción, Aural la busca solo en ella y, mientras tanto o si no la encuentra, te muestra la guardada diciéndolo claro. En Auto manda lo guardado en el teléfono, palabra por palabra si está; sin letra, busca primero el destello y solo cae a LRCLIB si no hay destello, sin descargar LRCLIB cuando el destello aparece. Si las fuentes no responden o no tienen la letra, Aural lo recuerda y no vuelve a buscar solo gastando datos; solo rebusca si tú lo pides a mano. Y al descargar una canción que escuchabas en línea, sus letras guardadas y su ajuste de sincronía pasan con ella a la copia descargada.
- **En Auto manda el destello guardado** — si primero entró la letra normal de LRCLIB y después bajaste a mano la palabra por palabra de otra fuente, al poner Auto ahora se ve el destello que ya está en el teléfono, también sin conexión; elegir LRCLIB sigue enseñando su normal guardada, sin destello forzado.
- **El destello no se degrada al arrancar** — abrir la app y entrar rápido a una canción ya no puede pisar su letra palabra por palabra guardada con una por línea; lo guardado se lee antes de decidir si hace falta buscar.
- **Destello también en versos de una palabra** — un verso que es una sola palabra ahora se ilumina con la misma animación continua que los demás, en la letra y en el Aural Short.
- **Tamaño de la letra en el Aural Short** — en la hoja del Short regulas la letra más grande o más pequeña con un deslizador y la vista previa te enseña cómo queda antes de crear; el tamaño se aplica al video en cualquier resolución y se recuerda para la próxima vez.

## v1.5.2 — 2026-12-12
- **Descargas oficiales, con su álbum** — buscar en Descargas ahora busca como en Online: primero las canciones oficiales del catálogo, con el nombre de su álbum a la vista, y solo si no hay catálogo se cae a los videos de siempre, ordenados con la oficial primero (canal del artista y «official audio» arriba; lyrics, covers y remixes bajan sin desaparecer). El álbum ya no se pierde al descargar desde el Now Playing, desde dentro de un álbum ni desde una playlist guardada, y si una canción llega sin álbum Aural lo rescata solo con certeza (el mismo video en el catálogo, el álbum que lo contiene o iTunes exacto); si no se sabe, queda vacío antes que inventado. Y en Descargas → Completadas puedes reparar tus descargas anteriores: álbumes que falten y portadas en alta, solo si tú lo tocas.
- **Portadas descargadas en alta y foto de galería a tu manera** — al descargar una canción, su portada ahora se pide en grande (1024, o la mejor foto del video) y queda así dentro del archivo y en Aural, sin bajarla dos veces ni que un respaldo chico la pise; en un álbum se baja una sola vez para todas. Con el ahorro de datos activo en datos móviles se sigue pidiendo como hasta ahora. Y al poner una foto de tu galería a una canción o a un álbum, ahora la recortas cuadrada como en las playlists, en grande y sin que salga girada.
- **Artistas que ya no salen vacíos** — un artista con paréntesis o con varios nombres en la etiqueta (como «(Www.FlowHoT.NeT)») enseñaba su número de canciones en la lista pero salía vacío al entrar; ahora el detalle usa el mismo criterio que la lista y muestra esas canciones.
- **Entrar en cada pantalla, con animación** — al abrir una sección (un álbum, un artista, Estadísticas, el Ecualizador, Ajustes y cada apartado dentro de Ajustes) la pantalla nueva se desliza desde la derecha, como en WhatsApp, y al volver se va hacia la derecha dejando ver la anterior. Sin cambios secos ni elementos mezclados, y con la misma fluidez saliendo de Inicio que de cualquier otra pestaña.
- **Ajustes, por fin en orden** — tu perfil arriba del todo y cada una de las seis secciones con su propia pantalla: Sonido y reproducción, Datos y descargas, Letras, Apariencia, Biblioteca y datos y Acerca de Aural. Atrás te deja siempre en la lista de Ajustes, y Temas se abre dentro de Apariencia. Cada fila enseña su valor actual (tema, tamaño de letra, fuente de la letra, resolución del Short, orden de cada lista) y los bloques se despliegan con una animación suave. El menú ⋮ queda como siempre. En Sonido, la Mezcla DJ va justo debajo del fundido, que es lo que afina; Normalizar volumen vive solo en el Ecualizador y la velocidad solo en el menú del Now Playing. En Letras ya no hay ajuste general (no todas las letras se adelantan igual): queda el ajuste por canción de ±5 s, que sigue mandando. Las flechas de calidad apuntan abajo al desplegarse, las notas de datos y YouTube/VPN se leen en su sección, «Solo estas carpetas» ahora se llama «Carpetas de música» y Dynamic Aural usa las mismas filas y desplegables que el resto. Novedades: traducción automática al abrir una letra (apagada por defecto, solo si hay traducción guardada o conexión); y orden por defecto de Canciones, Artistas y Álbumes, que solo manda cuando la lista no tiene su propio orden guardado. El Acerca de ya dice 18 temas.
- **Tus álbumes, a tu manera** — ponle a un álbum su propia foto, desde tu galería o buscada en internet, sin cambiar la foto de sus canciones; se ve en la biblioteca, en el detalle y en tus estadísticas. Y si renombras un álbum, el nombre nuevo se escribe en los archivos de sus canciones, con progreso y un aviso claro si algún archivo no se pudo tocar.
- **Elige de dónde viene la letra** — toca el micrófono en la letra de la canción (iluminado si es palabra por palabra, atenuado si es normal) y deja que Aural elija sola, como siempre, o escoge tú la fuente: las de palabra por palabra (BetterLyrics, BiniLyrics, LyricsPlus, Unison y LRC.RED) o las normales (LRCLIB y lyrics.ovh). Tu elección se guarda para todas las canciones, y si una fuente no tiene esa letra, Aural lo dice claro en vez de inventar. La primera vez, una burbuja te enseña el botón.
- **Canciones, artistas y álbumes en el orden que quieras** — tus listas locales se ordenan con sus criterios (canciones: recientes, más escuchadas, A-Z, artista o duración; artistas: recientes, más escuchados, A-Z o más canciones; álbumes: recientes, más escuchados, A-Z, artista o duración total), también al revés, y Aural recuerda el orden de cada lista. La barra de letras usa todo el alto hasta el MiniPlayer y entra con animación, y cuando no se usa la lista aprovecha su sitio. La cola suena en el orden que estás viendo.
- **Aural Shorts más largos** — el fragmento de letra para compartir como video llega hasta un minuto, y si el video estimado sale grande, Aural avisa sin bloquearte. La hoja deja ver y tocar todos sus botones con el aviso y sin él, también en pantallas más bajas.
- **Estadísticas solo de tus canciones** — la radio y los podcasts salen de las estadísticas de canciones, también de lo ya registrado, sin romper tu racha: los días de radio y podcast siguen contando. «Artista misterioso» ya no aparece entre tus artistas ni entre tus álbumes más escuchados, aunque esas canciones siguen contando, y la gráfica de todo el tiempo muestra los meses sin repetir el año en cada etiqueta.

## v1.5.1 — 2026-12-10
- **Letra palabra por palabra automática** — si una canción ya tenía letra guardada por línea, Aural vuelve a buscarla con el método nuevo y la actualiza sola a palabra por palabra cuando está disponible, con el destello apareciendo en vivo sin cerrar el Now Playing. Si no hay letra palabra por palabra, se queda la que ya tenías.
- **Actualizaciones más rápidas** — Aural revisa si hay actualización al abrir, como máximo una vez cada media hora.

## v1.5.0 — 2026-12-10
- **Letras palabra por palabra** — cuando una canción tiene letra con tiempo por palabra, Aural la ilumina al ritmo de la voz, con el destello también en la letra del Now Playing. Si no hay letra palabra por palabra, sigue la letra sincronizada de siempre.
- **Aural Shorts** — comparte un fragmento de la letra como video vertical, con la letra iluminándose, el fondo en el estilo de la app, varias resoluciones para elegir y el cierre con el logo de Aural.
- **Vista de letra en el Now Playing** — toca la letra y la portada se aparta con una animación suave para darle su espacio, con los controles siempre a mano, el verso actual centrado en su espacio y el estado guardado al salir.
- **Traducción de letras en línea** — la traducción aparece bajo cada verso y queda guardada en el teléfono, así después se ve sin conexión.
- **Estadísticas de tu escucha** — el Top 10 se convierte en estadísticas por periodo (7 días, 30 días o todo el tiempo), medidas por tiempo de reproducción, con tus canciones, artistas y álbumes más escuchados, tu historial, tu hora pico y tarjetas de tu Top 5 listas para compartir. Un artista cuenta aunque participe sin ser el primero, y si renombras una canción o un álbum fuera, la estadística se conserva con el nombre nuevo. Todo queda en tu teléfono, sin cuentas.
- **Descargas que no se pierden** — si una descarga de álbum o playlist se interrumpe por la red, la cancelas o cierras la app, queda en el centro de descargas para reanudarla sin repetir lo ya bajado.
- **Calidad por descarga** — en el diálogo de descarga eliges la calidad solo para esa descarga y el tamaño estimado se recalcula ahí mismo, sin tocar tu ajuste general.
- **Tu modo se queda** — el aleatorio y la repetición ya no se apagan al cambiar de álbum, playlist o canción; solo cambian cuando tú los cambias.
- **Compartir más claro** — botón de compartir en el Now Playing, Aural Card y Aural Short con su nombre, y el interruptor de Aural Link donde corresponde.
- **Fundido a tu manera** — elige si el fundido suena también al saltar de canción y si la portada se funde junto con el audio; la portada ahora se funde suave, sin tirones ni destellos de la portada por defecto al cambiar o deslizar.
- **Aural abre tus audios** — desde otra app, «Abrir con» ofrece Aural para reproducir un archivo de audio sin importarlo a tu biblioteca.
- **Sin canciones locales también hay música** — el aviso de biblioteca vacía ya no tapa la búsqueda ni las sugerencias en línea.
- **La música respeta lo demás** — pausa o baja el volumen con llamadas, notas de voz y audio de otras apps, y sigue sola si estaba sonando.
- **Actualizaciones más atentas** — Aural revisa si hay actualización al abrir, como máximo una vez por hora, y al instalar muestra las novedades de esa versión.
- **Detalles que se notan** — la racha y «Tu semana» cuentan desde que la tarjeta se asoma, tocar un verso en la letra detallada salta a ese punto de la canción, el menú principal gana iconos y desde el Now Playing puedes crear una lista nueva al agregar una canción.

## v1.4.1 — 2026-12-06
- **Archivos MP2 que sí suenan** — Aural deja que la canción intente sonar primero: si tu teléfono puede con ella, suena sin aviso; si de verdad no puede, avisa a los pocos segundos en vez de quedarse mudo. Y ya no confunde una portada grande con un archivo dañado.
- **Favoritas sin duplicar** — al descargar una canción que ya tenías en Favoritas, queda una sola vez, con el corazón igual en todas partes; quitarla desde cualquier sitio la quita de verdad.

## v1.4.0 — 2026-12-04
- **Tema Navidad más elegante** — la temporada navideña, desde el 5 de diciembre, estrena un aire más fino: verde pino profundo, rojo cereza y dorado champán, guirnalda de luces cálidas sin colores estridentes, nieve en capas suaves, la A de Aural como arbolito, la bolita del reproductor como copo y un montoncito de nieve sobre el mini-reproductor; la guirnalda vive sobre «Para ti» para no tapar el saludo y los odómetros de racha y semana animan una sola vez por entrada a Inicio. El arranque muestra solo el logo unos segundos, con copitos cayendo en Navidad.
- **Tarjeta de medios del sistema completa** — en Android 13+ y HyperOS la tarjeta muestra la barra de progreso arrastrable con tiempos y ahora también los botones de favorita y repetir; en pausa la tarjeta se mantiene.
- **Compartir playlists por WhatsApp ya funciona** — el archivo sigue siendo .m3u y WhatsApp lo acepta como documento; al tocarlo, Aural se ofrece para abrirlo y lo importa. Al importar, la playlist baja su propia imagen en alta calidad, no la miniatura de una canción.
- **Álbum descargado sin duplicar y con su portada buena** — al terminar de bajar, el álbum ya no sale dos veces hasta reiniciar: las canciones adoptan el álbum real en cuanto el escaneo lo conoce. Y la portada guardada de cada canción del álbum es la del álbum, no la miniatura del video; las portadas chicas de álbumes ya descargados se reparan solas.
- **Racha viva y recordatorios con mejor pulso** — la tarjeta de racha se actualiza al empezar a sonar, sin cambiar de pestaña, con su llama de silueta nueva saltando cuando el día cuenta. Los recordatorios ya no se silencian solos: avisan en momentos estratégicos (mañana, resumen del domingo, racha en peligro de noche), máximo dos al día de casos distintos, y manda el interruptor de Ajustes.
- **Compartir playlists por archivo** — comparte la receta, no la comida: «Compartir» en el menú de cada playlist genera su lista y abre la hoja de compartir al instante; al importarla, lo que ya tienes suena al instante, lo que trae fuente entra en línea y lo demás queda por resolver con su buscar, sin descargar nada solo. Las playlists de YouTube guardadas se ven y se gestionan igual que las tuyas, con el mismo menú en la tarjeta y en el detalle.
- **Menús y descargas con sentido** — en la vista online una playlist guardada ya no se quita desde ahí (quitarla vive en Playlists); el botón de descargar una playlist desaparece cuando ya está todo descargado y, si falta algo, baja solo lo que falta; en el Now Playing, «Eliminar canción» solo aparece si el archivo está en el teléfono y «Descargar» se va al terminar la descarga.
- **Android 10: editar y borrar como debe ser** — en teléfonos con Android 10, editar los datos de una canción ya escribe de verdad en el archivo y borrar canciones funciona: cuando hace falta, Aural pide el permiso del sistema y reintenta al aceptarlo.
- **Álbumes descargados en orden y sin duplicar** — un álbum descargado queda en el orden de sus canciones (no alfabético) y con su nombre al terminar la descarga; si ya lo tienes, Aural lo marca «Descargado» (o «Descarga parcial» y completa solo lo que falta) y avisa si ya existe un álbum con ese nombre en tu biblioteca. En Playlists, tus playlists locales tienen su propio encabezado y las guardadas de YouTube bajan su portada y miniaturas al guardarlas.
- **Ajuste de sincronía de la letra** — si la letra va adelantada o atrasada respecto a la canción, «Ajustar sincronía» la mueve hasta 5 segundos en cualquier sentido, con vista previa mientras suena. El ajuste se guarda por canción; el audio no se toca.
- **Actualizaciones dentro de la app** — cuando salga una versión nueva, Aural puede actualizarse sin bajar la APK completa: descarga solo lo que cambió (unos pocos MB), reconstruye la app, comprueba que quedó exacta y abre el instalador del teléfono. Al volver, tu cola sigue donde iba.
- **Descargar álbumes y playlists completos** — en el detalle de un álbum o playlist en línea, el botón de descarga baja todas las canciones, avisando antes cuántas son y cuánto ocupan. El progreso y la cancelación viven en Descargas.
- **Álbumes descargados con su nombre y su portada** — al descargar un álbum en línea, sus canciones quedan agrupadas bajo el nombre del álbum, con ese nombre en sus datos y la portada del álbum en cada canción, también sin conexión. Una playlist descargada no se convierte en álbum.
- **Playlists guardadas como tuyas** — una playlist de YouTube guardada se gestiona como una local: renombrar, eliminar y exportar su lista desde su menú, también en su detalle. El enlace original sigue a mano.
- **Playlists y podcasts sin conexión** — las playlists guardadas conservan sus canciones e imágenes en el teléfono: sin internet se ven igual, sin huecos. Las canciones que descargues desde una playlist suenan desde el archivo dentro de ella. Cada podcast guarda su portada en el teléfono y la usa en todas partes.
- **Despertador con carpeta** — la alarma acepta una carpeta de música como fuente, y los selectores de canción, playlist y carpeta tienen buscador.
- **Carpetas a tu manera** — oculta varias carpetas de una vez, dile «no mostrar más» al aviso de ocultar, la lista recuerda dónde estabas al volver, y en Ajustes puedes quedarte solo con las carpetas que elijas.
- **Archivos MP2 disfrazados** — si un archivo se llama .mp3 pero por dentro es MP2, Aural avisa en vez de quedarse mudo: conviértelo a MP3 para escucharlo.
- **Racha y recordatorios** — Inicio muestra tu racha de días escuchando y tu récord; Aural puede avisarte como máximo una vez al día (racha en peligro, cumpleaños, días sin escuchar o tu resumen del domingo), con interruptor en Ajustes para apagarlo.
- **Importar listas en línea** — al importar una lista exportada, entran también las canciones en línea con su foto, no solo las descargadas.

## v1.3.1 — 2026-12-03
- **Arranque en Android 8 y 9** — corregido el cierre al abrir la app en teléfonos con Android 8/9: el escaneo de la biblioteca pedía una columna que solo existe desde Android 10. Ahora en esos teléfonos la carpeta de cada canción se obtiene de su ruta, y Carpetas y las carpetas ocultas funcionan igual que en Android 10+.
- **Guardar la tarjeta de letra** — en Android 8/9 guardar la tarjeta de letra en la galería ya no falla por las columnas nuevas de Android 10+.
- **Copia de seguridad** — los ajustes, las playlists, las letras guardadas y el historial de escucha ya no viajan en la copia de seguridad de Google ni al pasar a otro teléfono.
- **Isla en Android 9** — cerrar la isla (Dynamic Aural) manteniéndola pulsada ya no tumba la app en Android 9: el desmontaje de la ventana ahora espera a que termine el dibujo en curso.
- **Aviso de actualización** — el aviso de nueva versión ahora enseña las novedades y el tamaño de la descarga antes de bajarla, y ofrece solo Apklis y GitHub (Uptodown rechazó la app y sale del aviso). «Más tarde» vuelve a avisar a los 3 días; con «No mostrar más para esta versión» calla hasta que salga otra.

## v1.3.0 — 2026-11-29
- **Portadas nítidas** — el detalle, el reproductor y las tarjetas del Inicio piden la portada en su mayor resolución (también en canciones guardadas hace tiempo); las listas siguen ligeras.
- **Ahorro de datos más fino** — con el ahorro activo, la siguiente canción se prepara solo hasta unos 30 s.
- **Descargas siempre a la vista** — mientras algo se descarga, junto al menú ⋮ aparece un anillo de progreso que lleva a la nueva subpestaña Descargando; la cabecera de Descargas se esconde al bajar sin trabar la lista; cada canción descargada guarda su portada dentro del archivo, se ve en Completadas y al tocarla suena desde la playlist Descargas.
- **Descargas con más cariño** — al buscar, tarjetas skeleton con la forma de los resultados; estados vacíos con presencia en Búsqueda y Completadas; y la cabecera se esconde al hacer scroll, como en el navegador.
- **Carpetas ocultas de verdad** — lo oculto ya no se escapa por ningún camino: la Sesión DJ (cola y rellenos), el aleatorio del Inicio, las recientes, la Playlist del día, la importación .m3u, la alarma, el Top 10, tu semana y tus artistas favoritos solo usan canciones visibles.
- **Menús del reproductor en tarjetas** — Compartir, Agregar a playlist, el temporizador y la velocidad muestran sus opciones en tarjetas como las de Ajustes.
- **Diseño más claro** — las marcas del reproductor (En línea, calidad y conexión) se leen bien en los temas claros, Sakura se ve rosado de verdad en todas sus superficies y el selector Locales/Online se entiende sin pesar tanto.
- **Streaming** — busca canciones, álbumes, playlists y artistas en línea y escúchalos sin descargarlos: la dirección se resuelve al reproducir y la cola mezcla canciones del teléfono con canciones en línea (marcadas «En línea»). Si una no se puede cargar, aviso corto y salto automático a la siguiente.
- **Búsqueda con tus pestañas** — el buscador filtra con las pestañas de siempre (Canciones, Artistas, Álbumes, Playlists) y un selector Locales/Online: en Locales ves tu biblioteca; en Online, los resultados en línea agrupados igual que los locales. Sin conexión, el lado Online avisa que no está disponible.
- **Detalle en línea como el local** — al tocar un álbum, artista o playlist en línea se abre su vista detallada de siempre, con su portada grande, sus canciones y los botones de reproducir y aleatorio. El botón de reproducir de la fila sigue sonando directo.
- **Streaming a tu manera** — en Ajustes → Sonido: calidad de streaming y opción de escuchar en línea solo con Wi-Fi. El aviso de consumo de datos sale una sola vez.
- **Streaming más fluido** — las canciones en línea cargan con más colchón y por flujo continuo, con la siguiente preparada y una caché pequeña para repeticiones y saltos; si la red flaquea, la siguiente carga baja temporalmente a ahorro.
- **Streaming sin VPN** — el audio en línea se pide con la misma conexión que las descargas y la dirección se prueba antes de sonar con rangos completos; si el servidor rechaza los rangos directos, suena por la vía secuencial de descarga desde la caché mientras baja, y la búsqueda de canciones y álbumes tiene respaldos cuando el filtro de música no devuelve nada.
- **Búsqueda y streaming sin VPN, segunda vuelta** — la búsqueda en línea usa el catálogo de YouTube Music para que las canciones oficiales y los álbumes salgan también sin VPN, y si una canción en línea falla, Aural reintenta esa misma canción por otras vías antes de saltar a la siguiente.
- **Opus primero y álbumes sin VPN** — el streaming en línea arranca por la vía secuencial fluida (Opus en ahorro y calidad, con M4A de respaldo) para que las canciones oficiales suenen también sin VPN, y si YouTube Music no devuelve álbumes, la búsqueda los recoge del YouTube normal.
- **Álbumes en línea y motivo al saltar** — los álbumes de la búsqueda en línea ya se leen en el formato en que YouTube Music los devuelve, y cuando una canción en línea no se puede reproducir, un modal muestra el motivo técnico completo que respondió el servidor, con botón para copiarlo.
- **Streaming simple y fluido** — el motor en línea vuelve a lo directo: NewPipe resuelve y el audio suena en M4A con colchón, caché y la siguiente preparada; si una canción falla, se reintenta una vez con una dirección fresca antes de saltar. La primera búsqueda en línea avisa que el catálogo de YouTube puede variar por región y que con VPN los resultados y la reproducción suelen ser mejores, y los resultados vacíos en línea lo recuerdan.
- **Reproducción en línea más ligera** — resolver una canción en línea ya no bloquea a las demás ni vuelve a probar direcciones ya conocidas: cada canción se prepara por su cuenta, la memoria de carga tiene tope por reproductor y el fundido entre canciones prepara la siguiente con tiempo y solo cruza cuando ya tiene su colchón cargado.
- **Arreglo de cierre al buscar en línea** — si la búsqueda en línea devolvía la misma canción dos veces, la lista podía cerrarse al hacer scroll; ahora los resultados se deduplican y ninguna lista de la app puede cerrarse por una clave repetida.
- **Arranque en línea más rápido y con estado de espera** — la primera canción en línea suena sin la espera de antes: la dirección se entrega directa y solo se comprueba si el servidor la rechaza. Mientras carga (arranque o conexión mala), el reproductor muestra su estado de espera en vez de parecer trabado, y junto a la marca «En línea» aparece la calidad real del stream en kbps.
- **Conexión a la vista y finales limpios** — el indicador del reproductor mide ahora la calidad real de tu conexión a internet según la velocidad de carga, y las canciones en línea terminan y se funden con la siguiente sin quedarse cargando ni mostrar avisos de fallo al final.
- **Emisoras y Podcasts llegan a las pestañas** — nuevas pestañas Emisoras y Podcasts tras Playlists, con tus colecciones guardadas en el teléfono: las emisoras suenan en vivo con su dirección directa y los podcasts reanudan el episodio donde lo dejaste.
- **Busca emisoras y podcasts** — con texto en el buscador, Emisoras encuentra estaciones por nombre, país o género (las cubanas primero) y Podcasts encuentra programas por título o autor. Cada emisora tiene su ficha con lo que está sonando y cada podcast su ficha con episodios, progreso y reanudación; en el reproductor, un episodio retrocede 15 segundos y adelanta 30.
- **La canción en línea se carga completa** — el reproductor sigue cargando la canción hasta tenerla entera en vez de parar a mitad de camino, el indicador de conexión aparece a los pocos segundos de sonar y los finales con red floja ya no cortan con avisos de fallo.
- **Calidad de streaming que se respeta y conexión a la vista** — con Calidad puesto, el stream busca 128 kbps y solo baja a 48 como último recurso o si la red flaquea un rato; cambiar la calidad en Ajustes vale desde la siguiente canción. El reproductor muestra además cómo va tu conexión (muy lenta, lenta, regular o buena) según la velocidad real de carga, y el aviso de espera ya no mueve el resto de la pantalla.
- **Búsqueda en línea pulida** — el selector Locales/Online solo aparece en las pestañas que lo usan; mientras los resultados cargan se ven esqueletos animados a pantalla completa (nunca un «sin resultados» adelantado), y cuando de verdad no hay resultados, un estado vacío con su globo y la nota de región.
- **Estado de espera acoplado** — el aviso de «Esperando conexión» ya no ocupa su propia fila: vive en el centro de la fila de tiempos, sin mover nada más de la pantalla.
- **Descargas bajo control y Online fijo** — toda descarga se puede cancelar desde el reproductor, la notificación y la pestaña Descargas, viendo tamaño, avance y velocidad; un podcast descargado pasa a sonar desde el archivo sin conexión, y «Sigue escuchando» muestra todos los episodios empezados. El selector Locales/Online queda fijo en Canciones, Artistas, Álbumes, Playlists, Emisoras y Podcasts: sin buscar nada, el lado Online muestra contenido relacionado con tu escucha y las playlists online se pueden guardar en el grupo «De YouTube».
- **Selección múltiple pulida** — la barra de acciones queda centrada sobre el mini-reproductor sin apretar los textos, y cambiar de pestaña cancela la selección.
- **Emisoras y podcasts más completos** — en el reproductor, una emisora o un episodio muestran «En línea» y su calidad real; si una emisora existe en varias calidades, su ficha deja escoger la versión. «Sigue escuchando» abre la lista de episodios empezados con su progreso y lo que queda por escuchar, y los botones de podcast enseñan los segundos (−15 y +30).
- **Descarga episodios y canciones en línea** — descarga un episodio desde su ficha o desde el menú del reproductor y escúchalo sin conexión; la canción en línea que suena también se puede descargar desde ese menú. El progreso se ve en el reproductor y en una notificación mientras baja.
- **Todas las pestañas a la vista** — Descargas y Carpetas vuelven a mostrarse: el deslizador de pestañas ahora sigue el número real de pestañas en vez de quedarse en siete.
- **Descargas ordenadas** — el botón de buscar en YouTube queda como icono junto al buscador y la pestaña se divide en Búsqueda y Completadas: lo terminado (canciones y podcasts) se agrupa de más reciente a más antigua con las mismas tarjetas de siempre. La notificación de descarga muestra el nombre y, en orden, tamaño total, descargado, porcentaje y velocidad, y al terminar pasa a completada sin quedarse en 100%.
- **Streaming con la conexión reutilizada** — los pedazos del audio en línea comparten la misma conexión en vez de abrir una nueva por pedazo y Aural prepara más canciones de la cola por adelantado: se siente menos como si la conexión fuera lenta cuando no lo es.
- **Finales y sugerencias que terminan** — una canción en línea que termina en pleno fundido cierra limpio y su final se reconoce también por la duración conocida, sin avisos de fallo; las sugerencias del lado Online cargan con tiempo límite y siempre salen del esqueleto, con contenido relacionado o con su estado guía.
- **Inicio con todo integrado** — el Inicio suma las tarjetas en línea de «Para ti» («Tu mood actual» y «Porque escuchas a…», desde tu escucha real), «Emisoras para ti» con tus emisoras y sugerencias, y «Podcasts» con «Sigue tu episodio», su progreso y el aviso de episodios nuevos. Todo lleva a su detalle o suena directo, y sin conexión las tarjetas en línea se ocultan y el Inicio local queda completo.
- **Navegación sin recargas** — los resultados de búsqueda en línea, las sugerencias y los detalles ya cargados quedan en memoria: cambiar de pestaña o de lado, o entrar y salir de un detalle, ya no vuelve a cargar ni muestra esqueletos. Solo un texto nuevo busca de nuevo.
- **Toque en línea casi instantáneo** — las primeras canciones de los resultados se preparan en segundo plano y el arranque necesita menos colchón, así que tocar una canción en línea suena casi al momento.
- **Slider sin bajón de calidad** — buscar con la barra de progreso ya no degrada el audio medio segundo: la búsqueda se hace una sola vez al soltar y la velocidad no se reaplica si ya es la tuya.
- **Buscador de Descargas estable** — la barra de búsqueda de Descargas ya no crece con textos largos ni con la fuente del sistema enorme: una sola línea y altura fija.
- **Streaming en línea estable** — la reproducción en línea vuelve al método probado: rangos fijos de 512 KB con el siguiente pedazo preparado antes de agotar el actual, caché de 256 MB, carga completa de la canción y refresco de la dirección si el servidor la corta. Las descargas siguen en su formato de siempre.
- **Favoritos sin importar el origen** — el menú de una canción en línea suma «Agregar a Favoritas»: lo que marques favorito, sea del teléfono o en línea, vive en la playlist Favoritas y suena desde ahí.
- **«Sigue escuchando» por programa** — la lista de episodios empezados se puede filtrar por el podcast al que pertenece cada episodio, con «Todos» para verlos todos.
- **Portadas con mejor calidad** — las canciones en línea cargan la mejor portada que ofrece la fuente en vez de la miniatura más pequeña: se ven nítidas en las listas, en el detalle y en el reproductor.
- **Streaming con VPN más rápido** — los pedazos del audio en línea ahora bajan en paralelo por varias conexiones, siempre en rangos fijos de 512 KB: si una conexión viene limitada, las demás suman velocidad y la canción carga por delante sin cambiar la calidad que elegiste.
- **Menos trabas y saltos en línea** — un pedazo que se queda sin bajar se descarta y se sigue por la vía segura en el mismo punto; si la conexión viene lenta, la siguiente canción ya arranca con todas las conexiones abiertas; si la velocidad no sostiene la calidad elegida, la canción baja a ahorro en el mismo punto en vez de trabarse una y otra vez; y un error pegado al final reintenta una vez antes de pasar a la siguiente.
- **Streaming que no desperdicia tus datos** — si el servidor renueva la dirección de una canción, los pedazos ya bajados se conservan en vez de tirarse; los pedazos son más pequeños (256 KB) para perder menos cuando uno se corta; la carga por adelantado baja a unos 3 minutos para no tirar audio al saltar canciones; y con el colchón bajo, Aural pausa las cargas de fondo y se concentra en la canción que suena. Si abrir más conexiones no suma velocidad (tope de la ruta, como pasa con algunos VPN), se queda en dos en vez de insistir.
- **Arranque sin trabas y ahorro justo** — con la conexión lenta, una canción en línea espera unos segundos más de colchón antes de sonar para no trabarse en los primeros 30 segundos, y un pedazo que se retrasa al llegar a él se sustituye al momento por la vía segura. Una traba del arranque ya no activa el ahorro temporal ni castiga la siguiente canción, y el ahorro se levanta solo cuando la conexión se recupera o una canción suena limpia entera. La pastilla de calidad va verde cuando suena a tu ajuste y naranja solo si el ahorro temporal la bajó. El análisis de ritmo de la Mezcla DJ lee las canciones en línea desde la misma caché de la reproducción: lo analizado queda guardado y la siguiente canción entra más caliente.
- **Menos gasto en segundo plano** — las sugerencias de la búsqueda vacía quedan guardadas en el teléfono por un día: abrirla varias veces ya no vuelve a buscar lo mismo. Al ojear listas solo se preparan las tres primeras canciones, y los podcasts preguntan primero si su lista de episodios cambió antes de bajarla entera: si no cambió, se usa la ya guardada.
- **Buscar cuesta mucho menos** — repetir una búsqueda ya no vuelve a pedir lo mismo: los resultados quedan guardados en el teléfono por un día y salen al instante. Al buscar, primero llegan las canciones y las demás secciones (álbumes, playlists y artistas) se piden solo cuando entras a su pestaña. Las listas cargan miniaturas pequeñas, los artistas y álbumes en línea se ven en lista como las canciones, y la portada grande se baja una sola vez al abrir el detalle o al sonar, reutilizándose después en todas partes sin verse pixelada. Las canciones visibles solo se preparan cuando dejas de deslizar.
- **La portada grande llega al reproductor** — al reproducir desde el detalle de un álbum o una playlist, el reproductor muestra la misma portada nítida del detalle en vez de la miniatura pequeña de la pista: la imagen grande se hereda al armar la cola y, si el detalle ya se visitó, sale de la caché sin gasto extra.
- **Mezcla DJ solo con tu música guardada** — la mezcla DJ (igualar tempo y cambiar los bajos) trabaja solo entre canciones del teléfono, descargas incluidas; si alguna suena en línea, la transición usa el fundido normal y nunca se gasta datos analizando el tempo de una canción en línea.
- **Menos batería en segundo plano** — el vigilante de fundidos solo trabaja rápido cuando hace falta (fundidos puntuales igual que siempre), el fondo del reproductor se queda quieto en pausa, con la batería baja no se inician análisis de tempo nuevos y los podcasts se refrescan una sola vez por apertura. En Ajustes → Sonido, un interruptor experimental de ahorro de batería pasa la decodificación al chip de audio en reproducción local plana.
- **Ahorro de datos** — un interruptor nuevo (activado de fábrica, en el aviso de datos y en Ajustes → Sonido) recorta la ceremonia de arranque en datos móviles: las canciones visibles ya no se preparan sin tocarlas y la portada en alta se pide solo al abrir el reproductor o el detalle, en un tamaño justo para verse nítida. Además, las canciones ya resueltas hoy no vuelven a pagar la preparación al reabrir la app. En Wi-Fi todo sigue igual.
- **Arranques más finos en datos** — con el ahorro de datos, la siguiente canción se prepara solo con unos segundos de adelanto (el cambio sigue instantáneo); las secciones de la búsqueda ya no se pierden al salir de la pantalla, y la app ya no confunde el goteo normal del servidor con una conexión lenta, así las canciones arrancan sin esperas innecesarias en redes sanas.
- **Sin parones por rangos muertos** — si el tramo que la canción espera no entrega datos en un par de segundos, Aural pide el mismo tramo por otra conexión y se queda con la primera que lo complete; y si un tramo se corta a mitad, a los pocos segundos continúa desde el byte ya recibido en vez de bajarlo otra vez. Arranques y cambios de canción más rápidos, sin gastar datos de más.
- **Identidad consistente en línea** — Aural pide la música en línea presentándose igual de principio a fin, sin disfraces mezclados, para que el servidor la trate como a la app oficial: menos goteo, menos cortes y arranques más rápidos.

## v1.2.0 — 2026-11-24

### Novedades
- **Nueva pestaña Inicio** — la app abre ahora en Inicio, todo en un solo lugar: Para ti, la Sesión DJ, tus artistas favoritos, lo último que escuchaste y tu semana en Aural, con accesos rápidos a Aleatorio, Favoritas, Tu Top 10 y Descargas.
- **Sesión DJ infinita** — música que no se acaba nunca: toda la biblioteca mezclada en una cola que se rellena sola, ordenada por ritmo para que una canción lleve a la siguiente sin parar. Se detiene al poner cualquier otra cola o al apagar la Mezcla DJ.
- **Mezcla DJ** — en Ajustes → Sonido, activa la mezcla: las canciones se funden y la que entra toma el tempo de la que sale, con cambio de bajos. Las canciones con tempo doble o mitad también mezclan. El BPM se analiza una vez en segundo plano mientras suena y se guarda, y se ve en el reproductor.
- **Crossfade** — las canciones se funden entre sí al terminar y también cuando saltas a mano. De 1 a 12 segundos, en Ajustes → Sonido.
- **Calidad de descarga** — en Ajustes → Sonido, elige entre ahorrar datos (48 kbps) o mejor calidad (128 kbps) al bajar canciones de YouTube.
- **Nuevo diseño** — la biblioteca se ve menos plana: secciones más claras y definidas, con el MiniPlayer flotando sobre la lista. Los temas oscuros ya no son negro puro y los claros separan mejor sus superficies.
- **Letras automáticas** — la letra aparece sola cuando suena la canción, sin buscarla a mano, y sigue la posición en vivo.
- **Optimizaciones de rendimiento** — se hicieron optimizaciones en la app para mejorar su rendimiento, incluso en teléfonos más antiguos.

### Más en esta versión
- **Portadas personalizadas** — cambia la portada de tus canciones desde iTunes o tu galería; la imagen se guarda en el teléfono y se ve al instante, sin internet.
- **Respaldo que sobrevive al cambio de equipo** — el respaldo casa ahora por título y artista (no por el ID del teléfono), así que al importar en otro equipo las playlists, favoritos y ajustes caen en la canción correcta. Incluye el historial del Top 10.
- **Editar las etiquetas reales del archivo** — al editar el título, artista o álbum, la app escribe los tags en el archivo mismo (MP3, M4A, FLAC), no solo en AuralPlayer: cualquier reproductor los ve.

### Arreglos
- La app ya no se cerraba al abrir con una cola restaurada.
- Al negar el permiso de audio ya no queda girando sin fin: sale la pantalla para dar el permiso.
- Las descargas de YouTube eligen ahora el mejor audio disponible y avisan el motivo si fallan.
- El ecualizador se activa al sonar la primera canción.

### Problema conocido
- La mezcla DJ puede dar tirones pequeños de vez en cuando al volver al tempo natural. Queda para la próxima versión (issue #3).

### Detalles técnicos
- La biblioteca ya no se recompone entera con cada tick del reproductor: StateFlows derivados, caché de la cola por firma y la notificación mapeada solo a lo que usa.
- Las portadas se decodifican a un tamaño máximo y el caché está limitado, para no disparar la RAM.
- Las descargas de YouTube ahora tienen timeouts y reintentan una vez con un enlace nuevo.

## v1.1.0 — 2026-11-13

### Novedades
- **Tu Top 10** — nueva pantalla en el menú ⋮ de la biblioteca con tus 10 canciones más escuchadas en Aural, ordenadas por tiempo de escucha. Con botones para compartir tu Top 10 como imagen o guardarla en la galería (la tarjeta lleva el logo y el color de tu tema). El conteo empieza con esta versión: los primeros días el Top 10 va creciendo a medida que escuchas.
- **Traducción de letras** — en la vista de letras, el botón de traducir muestra la letra en español, línea por línea y alineada con la original. La primera vez hay que descargar los modelos de traducción (unos 36 MB entre los dos, con tu confirmación antes); después funciona sin internet, y la descarga sigue en segundo plano aunque cambies de canción.
- **Despertador** — en Ajustes, programa la hora y despiértate con una canción o una playlist, solo una vez o todos los días. Suena aunque la app esté cerrada, y vuelve a programarse solo tras reiniciar el teléfono.
- **Respaldo** — en Ajustes, exporta tus playlists, favoritos, metadatos, portadas, letras y ajustes a un archivo JSON, e impórtalo en cualquier momento para recuperarlos (te pide confirmar antes de reemplazar).
- **Apagar al terminar** — en el temporizador del reproductor, además de los minutos, ahora puedes elegir "Al terminar la canción" o "Al terminar la lista": la música se detiene sola, sin tocar nada.
- **Compartir Escuchando ahora** — en el panel de compartir, nueva opción que genera una imagen con la portada y la canción que suena, con interruptor para añadir el Aural link. Las tarjetas salen en alta resolución (2160 px), con el logo original y el color de tu tema.
- **Perfil y cumpleaños** — la app te pregunta tu nombre (y tu cumpleaños, si quieres) para saludarte y felicitarte en tu día. Todo queda guardado solo en tu teléfono, se puede cambiar o borrar en Ajustes → Tu perfil, y el cumpleaños se guarda sin el año.
- **Novedades al actualizar** — al abrir la app tras una actualización, un modal te cuenta lo nuevo de la versión, y las funciones nuevas llevan un puntito del color del tema que desaparece al usarlas.
- **Letras más fiables** — la búsqueda en línea ahora limpia mejor los nombres (versiones, remixes, artistas invitados) y tiene un respaldo en texto plano cuando no hay letra sincronizada. Además, cuando no se encuentra la letra ya no aparece un "null" en la pantalla: sale el aviso de siempre.
- **Arreglos y detalles** — el usuario de QvaPay para donaciones ahora es @AuralPlayer; en Contacto se agregó la página web oficial; la parada al terminar la lista también funciona con una sola canción en la cola; el despertador ya no se queda sin poder apagarse si la canción o playlist elegida se borró, y las playlists vacías no se pueden elegir para sonar en silencio.

## v1.0.9 — 2026-11-07

### Novedades
- **Aural link** — comparte cualquier canción con un solo enlace: desde el menú ⋮ del reproductor o el menú de la canción, "Compartir Aural link" crea un enlace con el título y el artista. Quien lo abre cae en Descargas buscando esa canción para bajarla; quien no tiene la app cae en una página para descargarla. Los enlaces ahora viven en auralplayer.onrender.com (los viejos de github.io siguen funcionando igual). El enlace usa el título y el artista editados por el usuario cuando existen, no los originales.
- **Agregadas recientemente** — nueva lista en Playlists con todas tus canciones ordenadas por fecha de agregado, de la más nueva a la más vieja. Junto a los botones de reproducir y aleatorio hay un selector de periodo (Esta semana, Este mes, Este año, Todas) para ver solo las de ese tiempo.
- **Eliminar canciones** — ahora puedes borrar canciones de verdad: desde el menú ⋮ del reproductor ("Eliminar canción") o con el nuevo botón "Eliminar" de la selección múltiple. La app te pide confirmar y en Android 10+ el sistema también lo confirma; el archivo se borra del dispositivo y la canción desaparece de favoritos, playlists y la cola (si estaba sonando, pasa a la siguiente).
- **Compartir, en un solo panel** — el menú del reproductor se acortó: una sola opción "Compartir" abre un panel con la portada, el título y el artista, y tres formas de compartir: el archivo de audio, el Aural link y la Aural Card. El link y la tarjeta se pueden combinar: el link puede salir con la tarjeta (imagen + enlace en un solo envío) y al crear la tarjeta se puede añadir el Aural link.
- **Pausa al quitar los audífonos** — si se desconectan los audífonos, con cable o Bluetooth, la música se pausa sola.
- **Carpetas ocultas en todo** — esconder una carpeta ahora la saca de todas partes: Recientes, Favoritas, la Playlist del día, las playlists y la selección múltiple. Antes Recientes (y las demás listas) seguían mostrando esas canciones.
- **Recientes primero y con reloj** — en la pestaña Playlists, "Agregadas recientemente" ahora va antes de la Playlist del día, y su icono de la derecha es un reloj que abre la lista.
- **Letras en un solo modal** — el menú del reproductor queda con una sola opción, "Agregar letra": el modal trae primero la búsqueda en línea y después los archivos .lrc del teléfono.
- **Cerrar con flecha** — el botón para cerrar el reproductor ya no es una X, es una flecha hacia abajo.
- **Arreglos** — "Agregar canciones" en una playlist recién creada (vacía) no abría el selector: el botón no hacía nada. Ahora abre el picker y se pueden agregar canciones desde el primer momento. El botón "Todas" de la selección múltiple se mudó a la barra de arriba, junto al conteo, para que la barra de abajo no se apriete con el botón "Eliminar". El WhatsApp del desarrollador y el número para confirmar donaciones ahora es el +53 59648522.

## v1.0.8 — 2026-11-04

### Novedades
- **La isla ya gira los modos de reproducción** — en el panel expandido, el botón de la izquierda rota entre repetir todo 🔁, repetir una 🔂 y aleatorio 🔀, mostrando siempre el modo activo. El corazón de la derecha marca la canción como favorita sin salir de la isla.
- **YouTube y el micrófono, junto a "Abrir Aural"** — ahora flanquean el botón como dos botones circulares con su mismo estilo, para que el panel quede más ordenado.
- **El Now Playing se tiñe con la portada** — el fondo es un degradado de manchas con los colores reales de la portada, que se mueven lento y se funden al cambiar de canción. Funciona igual en todos los teléfonos. Sin portada, o si es en blanco y negro, entran los colores de tu tema.
- **El brillo de la portada, con sus colores** — el resplandor detrás de la portada ahora sale del color dominante de la propia portada, más chico y más suave, para que nunca desentone con el fondo.
- **Las letras también se tiñen** — la ventana de letras completas lleva el mismo fondo de colores de la portada, con un velo extra para que las líneas se lean sin esfuerzo, y las líneas se desvanecen solas al subir, fundiéndose en el fondo.
- **Aural Light, a tu color** — la luz que recorre la píldora va más lenta, es solo una línea fina sin punto en la cabeza, y se puede apagar o ponerle el color de otro tema (Sakura con Neon Prime, por ejemplo) desde Ajustes → Interfaz → Dynamic Aural.
- **Ordena las pestañas de la biblioteca** — toca el lápiz al final de las pestañas y arrastra para ponerlas en el orden que quieras (Canciones, Artistas, Álbumes, Playlists, Descargas, Carpetas). Se guarda y se mantiene al actualizar.
- **"Seleccionar todas" en la selección múltiple** — nuevo botón que marca de una vez todas las canciones visibles (respeta tu búsqueda o filtro activo).
- **Añadir a playlist, completo** — al mandar canciones a una playlist ahora ves TODAS tus playlists y una opción para crear una nueva con esa selección.
- **Agregar canciones a playlists existentes** — en la cabecera de cada playlist, junto a reproducir y aleatorio, hay un botón ＋ que abre el selector; las que ya están aparecen marcadas y no se duplican.
- **Contacto con el desarrollador** — nueva pantalla desde el menú ⋮ → "Contacto": WhatsApp, correo e Instagram de Aural, todo a un toque.
- **Confirma tu donación** — en ❤ Apoyar a Aural ahora aparece el número de WhatsApp para confirmar que tu apoyo llegó.
- **Arreglos** — repaso del borde de la sombra de la isla para que no se recorte sobre fondos claros; el ecualizador ya abre desde Ajustes; en el Now Playing, Compartir vuelve a su sitio, penúltimo del menú.

## v1.0.7 — 2026-11-01

### Novedades
- **Descargas de YouTube: ya se ve cuál quedó lista** — cuando una descarga termina bien, su tarjeta muestra una marca verde "Descargada" en vez del botón de descargar.
- **Actualizar la app, más claro** — el aviso de nueva versión ahora muestra tres tarjetas con el icono de cada tienda (Apklis, GitHub y Uptodown): toca la que prefieras y se abre su página de descarga.
- **Oculta las carpetas que no quieres ver** — mantén pulsada una carpeta en la biblioteca para ocultarla (ideal para los audios de WhatsApp, Telegram y demás). Desde el menú ⋮, en "Carpetas ocultas", las puedes volver a mostrar cuando quieras.
- **Navidad en Aural (20 – 26 de diciembre)** — igual que el Halloween: un tema más en el menú de Temas, solo visible durante la fecha, que se activa solo al abrir la app y al pasar la fecha vuelve solo a tu tema anterior. Si prefieres otro tema, lo cambias y se respeta. Viene con rojo navideño, verde pino y dorado, nieve cayendo en el home, una guirnalda de luces de colores parpadeando arriba y "❄ Felices fiestas ❄" en la pantalla de bienvenida.
- **Selección múltiple en la biblioteca** — mantén pulsada una canción para entrar en modo selección: marca varias con las casillas y añádelas de una vez a una playlist, a la cola o a favoritas. El botón de atrás sale del modo.
- **Ecualizador con página propia** — desde el menú ⋮ o desde el Now Playing: interruptor general, presets, 5 bandas, refuerzo de graves y audio inmersivo (si tu teléfono lo permite), y normalización de volumen. Todo se guarda y se mantiene al actualizar.
- **Isla dinámica** — una píldora flotante sobre otras apps con la portada, el título y una onda de colores que se mueve al ritmo de la música. Tócala para expandirla: portada grande, barra de progreso que sí se puede arrastrar, controles ⏮ ⏯ ⏭, botones para buscar en YouTube o reconocer una canción, abrir Aural y cerrar. También puedes arrastrarla para moverla, o lanzarla rápido a la derecha para buscar en YouTube y a la izquierda para reconocer. Solo aparece fuera de la app mientras hay música cargada; se activa en el menú ⋮ → "Isla dinámica" (pide permiso para mostrarse sobre otras apps). En Xiaomi/HyperOS puede pedir además el inicio automático y quitar las restricciones de batería.
- **Notificación con botones propios** — además de anterior, play/pausa y siguiente, la notificación trae el corazón de favorita y el botón de repetición, que rota entre desactivado, repetir una y repetir todas. (La barra de progreso arrastrable no es posible en las notificaciones de Android: el seek con gestos vive en la isla dinámica.)
- **Apoya a Aural** — nueva pantalla desde el menú ⋮ → "❤ Apoyar a Aural": si te gusta la app, puedes aportar por Transfermóvil (número de tarjeta con botón para copiar e instrucciones paso a paso) o por QvaPay (@Dah3l, con botón para copiar), con el monto que quieras.
- **Pantalla de Ajustes** — el menú ⋮ ahora solo trae Tema, Buscar actualizaciones, ❤ Apoyar a Aural y Ajustes. Todo lo demás (ecualizador, isla dinámica, carpetas ocultas, acerca de, licencia y repositorio) vive en la nueva pantalla de Ajustes, con secciones y su interruptor para la isla dinámica.
- **Arreglos** — la pantalla del ecualizador ya no se ve transparente ni pegada a la barra de estado; la isla dinámica ya no tumba la app al salir de ella.
- **Isla dinámica, refinada** — posición fija bajo la cámara (ya no se arrastra); píldora resumida más pequeña con solo el título en marquesina y la onda en chiquito; expandida compacta (máx. 340dp); la X la oculta por ahora y reaparece sola con canción nueva, play/pausa o al salir y volver a Aural (el interruptor de Ajustes sigue siendo el apagado total); sombra y borde sutil para que se distinga del fondo.
- **Pantalla de Ajustes** — el menú ⋮ ahora solo trae Tema, Buscar actualizaciones, ❤ Apoyar a Aural y Ajustes; el botón atrás (gesto o flecha) vuelve a la pantalla anterior en Ajustes y en el ecualizador.

## v1.0.6 — 2026-10-28

### Novedades
- **"Para ti" en el home** — la sección "Más reproducidas" ahora se llama "Para ti", porque ya no solo muestra lo más sonado.
- **La portada ahora se desliza como en la galería de fotos** — en la pantalla de Now Playing, la portada sigue tu dedo mientras la arrastras: si la llevas lo suficiente o la lanzas con fuerza, la animación se completa sola hasta la canción vecina (y si no, vuelve sola a su sitio). La canción cambia cuando la portada termina de llegar, así que el deslizamiento de salida y entrada siempre se ve completo. La sombra de la portada ya no se recorta en los bordes. El cambio es directo y respeta el aleatorio.
- **La portada reacciona a tu dedo con efecto carrusel** — al deslizar, las portadas vecinas se ven más pequeñas y atenuadas según su distancia al centro, el fondo de la pantalla toma el color de la música y funde de una canción a otra mientras arrastras, y el título con el artista se desvanecen y cambian a la mitad del camino.
- **La app recuerda dónde te quedaste** — si cierras la app por completo y la vuelves a abrir, el mini reproductor aparece con la última canción que sonaba y su lista, en pausa y lista para reproducir (nunca suena sola al abrir). Si esa canción ya no está en tu biblioteca, simplemente no se muestra nada.
- **Resplandor de la portada sin recortes** — el brillo detrás de la portada ahora se dibuja dentro de la pantalla, así que nunca se ve cortado en los bordes.
- **Playlist del día** — cada día la app te arma sola una playlist de 30 canciones aleatorias de tu biblioteca (si tienes menos, usa las que haya). Vive junto a Favoritas y Descargas, y al abrir la app en un día nuevo se renueva sola: la anterior desaparece. Si una te encanta, guárdala como permanente con el nombre que quieras desde su menú ⋮ y queda fija con tus demás playlists.
- **Halloween en Aural (27 de octubre – 1 de noviembre)** — un tema más en el menú de Temas, solo visible durante la fecha: se activa solo al abrir la app y al pasar la fecha vuelve solo a tu tema anterior. Si prefieres otro tema, lo cambias y se respeta. Viene con tonos naranja calabaza y morado, la palabra "Aural" con letra de terror, una telaraña en la esquina del home con una arañita que baja y sube por su hilo, dos fantasmitas flotando al fondo del Now Playing y, cada 1–2 minutos, una calavera que se asoma por un costado para saludar. Todo dibujado dentro de la app, sin pesar nada. Las animaciones ahora son suaves hasta en teléfonos modestos: cada personaje se dibuja una sola vez y el movimiento lo hace el procesador gráfico, sin relentizar las listas.

## v1.0.5 — 2026-10-25

### Novedades
- **Compatibilidad con Apklis** — el APK ahora se firma con firma v1 (JAR) y v2, como exigen las tiendas: la v1.0.4 solo traía firma v2 y Apklis la rechazaba. Sin cambios de funciones en esta versión.

## v1.0.4 — 2026-10-24

### Novedades
- **Aural Cards: guardar en la galería** — además de compartir, la tarjeta ahora se puede guardar directo en la galería (carpeta Aural) con el botón "Guardar en galería".
- **Home remodelado** — saludo según la hora en español y sin emojis, Aural grande con el logo al lado y el saludo debajo, búsqueda siempre visible, filtros en pills y header fijo (nada se encoge al scrollear); el menú ⋮ queda en la esquina superior derecha, como antes. Búsqueda con color sólido (sin degradado): más oscuro en temas claros para que se note, mismo tono de antes en los oscuros; degradado muy sutil en el mini reproductor para que el home no se vea tan plano; las pills vuelven a color entero sin degradado; la búsqueda recupera su borde del color del tema al pulsarla; el botón del micro queda 8dp más a la izquierda para no tocar la barra de desplazamiento.
- **Más reproducidas** — nueva sección en el home con las 2 playlists que más suenan, en tarjetas estilo For You con botón "Ver todas" a la pantalla de playlists; sin datos todavía muestra Favoritas y Descargas. Título y botón ▶ van dentro de la portada, sobre un degradado oscuro, como en la referencia; el ▶ va en el color del tema y con separación del texto para que no se pegue.
- **Navegación con swipe** — en la biblioteca se puede deslizar horizontal para cambiar de pestaña, además de tocar las pills. Y si la playlist Descargas está vacía, su botón de agregar música te lleva directo a la pestaña Descargas para buscar y descargar de YouTube.
- **Navegación pulida** — la pill sigue al swipe página por página sin delay ni saltos; la fila de pills se desplaza sola para mostrar la pestaña activa; al volver de un álbum, artista o playlist caes en la pestaña donde estabas; y salir de la app pide doble confirmación ("Pulsa de nuevo para salir").
- **Botón de Descargas vacía arreglado** — al volver de un detalle, la pestaña pedida (p. ej. Descargas) ya no la devuelve la sincronización del pager a la pestaña anterior: al montar, la pestaña manda y el pager se sincroniza a ella al instante.
- **Portada predeterminada** — las canciones sin portada muestran el signo de música como portada predeterminada.

### Mejoras
- **Detalle con imagen grande** — playlists, álbumes y artistas ahora abren con su portada en grande a lo ancho, con el título encima, y al subir la imagen se recoge con animación dejando solo la barra con el título y la flecha de volver.
- **Recorte de portada 1:1** — al elegir una foto para una playlist, ahora se muestra un editor con cuadrícula para ajustar el recorte cuadrado (arrastrar y pellizcar) antes de guardarla.
- **Título del detalle con más peso** — y se desvanece cuando el scroll pasa el 75% de la imagen, para que no choque con el título de la barra al colapsar.
- **Menú ⋮ para la foto de la playlist** — arriba a la derecha: agregar imagen o eliminar la actual (la foto ya no se cambia tocando la imagen). Sin foto, el detalle vuelve a su imagen por defecto.
- **Barra colapsada más alta y a tono** — un poco más alta, con la tonalidad del Now Playing, y la franja del notch con su mismo color.
- **Barra colapsada ya no deja pasar los toques** — antes un toque en la barra caía en la lista de detrás (podía sonar una canción sin querer); ahora la barra consume sus propios toques.

## v1.0.3 — 2026-10-23

### Novedades
- **Tema nuevo: Nightly Sakura** — el rosa de Sakura en modo oscuro, para
  escucharlo de noche sin dejar tu color.

### Mejoras
- **Los temas se visten de catálogo**: nombres nuevos en inglés estilo
  Pantone (Aural Classic, Abyssal Indigo, Solar Amber, Prism, Neon Prime,
  Lunar Pearl, Sakura, Nightly Sakura, Midnight X) y cada tema con su
  propio icono en el selector, en vez de emojis. La lista del selector
  ahora tiene scroll: hay 9 temas y vienen más.
- **El ▶ de cada playlist reproduce**: antes abría la lista; ahora la
  música empieza al momento, desde la primera canción.
- **Textos más claros en Playlists**: «Importar playlist» y «Exportar
  lista» (adiós a los «.m3u» en pantalla).
- **Se nota lo que tocas**: todos los tiles y tarjetas responden al
  pulsarlos con su efecto visual.
- **Botones de Now Playing con vida**: play/pause, favorito y el botón de
  modo (repetir/aleatorio) cambian de estado con animación.
- **Menús a tono**: hojas, menús y diálogos toman los colores completos
  del tema activo en los 9 temas.

### Correcciones
- **Vista de letra legible**: el encabezado ya no queda pegado a la barra
  de notificaciones y la flecha de volver se ve sobre el fondo oscuro
  (antes salía negra y se perdía).

### Ronda de ajustes (antes de publicar, probada en la build DEBUG)
- **Aviso de nueva versión**: al abrir la app (máximo una vez al día)
  Aural consulta el último release en GitHub y, si hay uno más nuevo
  que la versión instalada, muestra un diálogo con "Descargar" (abre
  la página del release en el navegador) y "Más tarde" (no vuelve a
  avisar por esa versión). En el menú ⋮ hay "Buscar actualizaciones"
  para comprobar a mano, con aviso de "Ya tienes la última versión"
  o de error si no hay conexión. Sin backend ni permisos nuevos; si
  GitHub no responde, el chequeo automático no muestra nada. La
  versión de "Acerca de" ahora se lee del build, no está escrita a
  mano.
- **Tarjetas de letras para compartir**: desde la vista de letras, el
  botón de compartir abre el selector de líneas (máx 6) y genera una
  tarjeta de 1440 px de ancho y alto ajustado al contenido (máximo
  3:4) con portada, título, artista, las líneas elegidas con su salto
  completo y la marca Aural con protagonismo (logo grande + nombre +
  eslogan "El sonido, sin ruido."); el fondo es un degradado de dos
  tonos sacados de la portada (o del tema elegido en el picker) y la
  onda de Aural aparece como marca de agua detrás de los versos. La
  fuente de los versos se elige según el contenido (hasta 40sp) para
  que nunca se corte un verso ni quede hueco, y la vista previa
  dibuja la tarjeta de forma nativa a escala exacta de lo que se
  exporta. Se comparte como imagen por la hoja del sistema (WhatsApp,
  Instagram, Telegram…).
- **Fix**: la foto de playlist elegida de la galería ahora se muestra
  también dentro de la playlist, no solo en la lista (antes el detalle
  seguía mostrando la portada de la primera canción).
- **Fix**: la vista de letras ya no deja pasar toques al Now Playing
  de detrás (al pulsar junto al botón de compartir se abría el menú ⋮,
  que está casi en el mismo sitio). El mismo bloqueo se aplicó al
  splash de inicio, que tampoco lo tenía. Revisadas el resto de
  vistas: hojas inferiores y diálogos ya consumen los toques fuera de
  ellos, y el propio Now Playing ya bloqueaba los de la biblioteca.
- **Aural Cards**: más contraste entre el fondo y la tarjeta (la
  tarjeta aclara un 22% y el degradado del fondo va de un 80% a un
  45% del color base, para que no se fundan); el color del texto se
  calcula ahora sobre la tarjeta, no sobre el color base.
- **Cabecera de letras más grande** y difuminado bajo el header: las
  líneas se funden con el fondo al pasar por debajo.
- **Favoritas se comporta como las demás**: su lista ya tiene drag para
  reordenar (el orden se guarda) y su menú ⋯ ofrece «Eliminar de la
  lista» para quitar el favorito.
- **Importar con su nombre**: la playlist importada se llama como el
  archivo elegido (o su título #PLAYLIST), no «Importada 23/10»; si el
  nombre existe, se numera («Nombre 2», «Nombre 3»…).
- **Fotos en tus playlists**: tocar la portada en el detalle de una
  playlist abre el selector de foto; esa foto se ve en la miniatura de
  la lista. Favoritas y Descargas conservan su corazón y su símbolo de
  descarga, sin cambios.
- **La búsqueda no se esconde con texto**: la barra solo se cierra
  cuando el campo está vacío.
- **Temas sin subtítulo**: las tarjetas muestran solo el nombre del tema.
- **Botón flotante de reconocimiento**: el micrófono se muda de la barra
  superior a un botón flotante abajo a la derecha, alineado a 16dp del
  borde y del mini-reproductor, con un anillo que pulsa suavemente.
  Un toque y abre «Identificar canción».
- **Letras tipo Spotify**: la ventana de letras muestra ahora la portada,
  el título y el artista de la canción, con una barra de progreso
  debajo que avanza mientras suena.
- **Nightly Sakura, rebalanceado**: fondos carbón casi neutros para que
  el rosa sea el protagonista.
- **7 temas claros nuevos** (16 en total): Royal Blue, Wine Red, Orange,
  Plum, Midnight Indigo, Cherry y Forest — crema de fondo y color fuerte
  de acento, salidos de dúos de diseño.
- **Temas a pantalla completa**: el selector es ahora una pantalla con
  tarjetas tipo splash (icono grande sobre el fondo de cada tema), en
  vez del diálogo modal.
- **La app recuerda dónde estabas**: al volver atrás, las listas de
  álbumes, artistas, playlists y la vista de letra conservan su
  posición.
- **Pull-to-refresh clásico**: la biblioteca se actualiza tirando hacia
  abajo, con el indicador circular que gira mientras rescanea y
  desaparece al terminar; desaparece el botón de actualizar de la
  cabecera.

## v1.0.2 — 2026-10-23

### Novedades
- **Aleatorio en Now Playing**: el botón de repetir ahora es un ciclo de
  cuatro estados — sin repetir, repetir todo, repetir uno y aleatorio. El
  aleatorio mezcla la cola y la repite en bucle, para que la música no se
  detenga al final. (La app no tenía botón de aleatorio visible; la mezcla
  existía por dentro pero sin botón.)

### Correcciones
- **YouTube en Android 10, 11 y 12**: la búsqueda (y con ella las descargas)
  cerraba la app en equipos con Android anterior al 13, porque NewPipe usa
  una función del sistema que solo existe desde Android 13. Ahora la app la
  trae empaquetada (desugaring, la misma solución de la app oficial de
  NewPipe) y funciona en todos los Android compatibles.

## v1.0.1 — 2026-10-22

### Mejoras
- **Reordenar arrastrando, por fin fino**: la cola de reproducción y las
  playlists se reordenan desde la agarradera con un movimiento suave y
  preciso, con auto-scroll al llegar a los bordes — la misma librería que
  usan reproductores open-source como InnerTune y OuterTune.
- **Playlists**: cada canción trae su menú de tres puntos también aquí,
  con «Eliminar de la lista» cuando estás dentro de una playlist.

### Correcciones
- **Descargas**: la canción descargada entra en tu playlist por su ID
  exacto; se acabaron las confusiones con temas del mismo nombre.
- **Arrastrar en playlists**: al soltar ya no se montan unas tarjetas
  sobre otras, y la cola ya no se queda pegada al arrastrar.

### Interno
- Proyecto actualizado a Kotlin 2.0.21 y al nuevo compilador de Compose:
  base más moderna para lo que viene.

## v1.0.0 — 2026-10-22

Primera versión pública de AuralPlayer. 🎧

- Biblioteca local completa: Canciones, Artistas, Álbumes, Playlists,
  Descargas y Carpetas, con índice A–Z, búsqueda y reescaneo.
- Descargas de audio de YouTube dentro de la app (quedan en Música/Aural).
- Letras sincronizadas estilo karaoke y reconocimiento de canciones
  tipo Shazam, también desde un azulejo de ajustes rápidos.
- Ecualizador de 5 bandas con presets y normalización de volumen.
- 8 temas de color para toda la app.
- Portadas personalizables (búsqueda en iTunes) y metadatos editables.
- Importar y exportar playlists en formato .m3u.
- Cola de reproducción reordenable, reproducción sin pausas (gapless),
  temporizador de apagado y velocidad de reproducción ajustable.
