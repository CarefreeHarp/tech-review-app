# Conversaciones privadas en Firestore

## Accesos y alcance

La opción Chats ocupa el antiguo lugar de Activity en la navegación inferior y en el menú lateral. La campana de Home abre la pantalla de actividad existente. Una lista vacía ofrece buscar perfiles; en un perfil ajeno, Enviar mensaje abre la pantalla sin escribir documentos. La conversación se establece al enviar el primer mensaje. No se crean chats con el perfil propio.

Las acciones de enviar reseña de Home y Review abren un panel inferior con las conversaciones existentes. Seleccionar una envía una referencia a la reseña, sin copiar su contenido ni crear otra conversación. El panel confirma el envío y conserva la selección si hay un error.

Los chats utilizan exclusivamente Firestore. El selector Firestore/Retrofit sigue aplicándose a la información general existente; no se han añadido endpoints de chat a Express. Firebase Authentication mantiene la sesión y Firebase Storage almacena las fotos. La identidad se resuelve a partir de `Utils.getCurrentUserId()`, sin una sesión global adicional.

## Documentos

`chats/{first_user_id}_{second_user_id}` conserva el orden de quien inicia la conversación. Antes de crear un documento, una transacción consulta ambas orientaciones; dos primeros envíos concurrentes convergen en el mismo chat y conservan ambos mensajes. Los contadores `next_message_id_a` y `next_message_id_b` comienzan en 1 antes de asignar el primer mensaje; el contador de quien envía queda en 2. La creación guarda el chat, el primer mensaje, su fecha y su remitente en una sola transacción. Los documentos vacíos de versiones anteriores no se muestran en la lista y no se borran automáticamente.

Cada remitente guarda sus mensajes en `chats/{chatId}/{senderId}/{messageId}`. El campo `message_id` es un entero; el nombre del documento es su representación decimal. El mensaje contiene `type`, `sent_at`, `is_liked` y los campos de contenido correspondientes al tipo:

| Tipo | Contenido |
| --- | --- |
| `text` | `text`: texto no vacío |
| `image` | `image_storage_path`: ruta de la foto en Storage; `text`: descripción opcional |
| `review` | `review_id`: ID numérico de la reseña |

El remitente se obtiene de la ruta. Un ID solo es único dentro de su subcolección; las claves de interfaz incluyen remitente e ID. `is_liked` corresponde al like del destinatario. Un doble toque en la burbuja recibida lo establece en true; repetirlo no lo quita. El corazón no se muestra mientras sea false. Una vez visible, el destinatario puede tocarlo para quitarlo. El remitente solo observa la reacción del otro participante.

Enviar un mensaje crea el documento, incrementa su contador y actualiza `last_message_at` y `last_message_sender_id` en la misma transacción. Se usan fechas del servidor. El bloque puede reintentarse y no modifica la interfaz ni realiza operaciones de Storage. El envío transaccional requiere conexión y no se presenta como confirmado antes de completarse.

## Fotos y referencias a reseñas

La URI seleccionada se conserva en el estado del ViewModel y `AsyncImage` la lee localmente para mostrar una miniatura antes de enviar. Una X permite retirar la selección. El editor admite texto junto con la imagen: ambos se envían en un único mensaje y el texto aparece debajo de la foto. La selección no inicia cargas de red.

El selector del sistema permite elegir una foto sin pedir acceso general a la galería ni permiso de micrófono. El repositorio la sube a una ruta única `chatPhotos/{senderId}/{archivoId}` antes de publicar el mensaje. La ruta no depende de que exista un documento de chat. La carga no participa en la transacción de Firestore. Si la publicación falla, el ViewModel conserva la ruta para reintentar sin volver a subir el archivo mientras se conserve ese borrador. No hay soporte de audio.

Las URLs de descarga se resuelven desde las rutas; no se persisten en los mensajes. Las tarjetas de reseña consultan solamente la reseña referenciada, su producto y su autor. Los resultados se reutilizan mientras la conversación permanece cargada. Una reseña retirada muestra una tarjeta no disponible; un fallo de red o de carga de adjunto no impide leer el resto del chat. El error del adjunto aparece únicamente en su burbuja, sin repetirlo en la cabecera ni mostrar allí un botón de reintento por ese fallo.

## Paginación y recepción en vivo

Se mantienen dos listeners limitados a veinte mensajes recientes, uno por remitente. Se espera una instantánea confirmada por el servidor para no tomar una caché incompleta o una fecha pendiente como datos definitivos.

Las consultas ordenan por `message_id` numérico descendente. El contador y `sent_at` se asignan juntos en transacciones que actualizan el mismo documento del chat: los IDs siguen el orden de confirmación. Esto evita necesitar un índice compuesto diferente para cada subcolección cuyo nombre es el ID de un usuario. Las fechas de los mensajes no se editan después del envío.

Cada remitente tiene su cursor y su buffer. Inicialmente pueden descargarse hasta cuarenta mensajes, pero se muestran veinte. La mezcla compara las cabezas por fecha completa; antes de elegir otra cabeza se repone una secuencia sin candidatos si todavía tiene historial. Los sobrantes permanecen en memoria. Subir hacia el extremo antiguo solicita otros veinte sin duplicar consultas simultáneas; también existe una acción explícita para cargar historial.

La mezcla compara `Instant`, conservando fracciones de segundo. En empate exacto, el primer participante aparece antes en el orden cronológico. Dentro del mismo remitente desempata el ID. La lista interna es descendente y `LazyColumn(reverseLayout = true)` deja los recientes abajo. Cada burbuja muestra solamente la hora HH:mm; la fecha aparece únicamente en los separadores. Los separadores diarios se calculan con la zona horaria del dispositivo y se recomponen al unir páginas, sin documentos adicionales de separadores.

Salir de la ventana de veinte no elimina un mensaje ya cargado. Si una reconexión entrega una ventana que ha saltado más de veinte mensajes, se consulta el hueco antes de actualizar la presentación. Los mensajes históricos se recuperan mediante consultas puntuales; la escucha continua de modificaciones y likes remotos corresponde a la ventana reciente. El like realizado desde la pantalla también se confirma y actualiza en mensajes históricos cargados.

## Confirmaciones de lectura

`messages_last_seen_at_a` y `messages_last_seen_at_b` empiezan en null. Cada participante avanza su marca hasta el mensaje recibido más reciente que realmente está visible, no hasta la hora del reloj ni hasta el último documento precargado. La transacción conserva la mayor fecha para que un dispositivo no haga retroceder la lectura de otro.

La pantalla muestra Visto con separación de 8 dp bajo el último mensaje propio cuya fecha está cubierta por la marca del otro participante. Las llegadas visibles durante una confirmación pendiente se agrupan para confirmarlas después. Los listeners y la confirmación pendiente se cancelan al dejar de estar visible la pantalla.

## Indicador de mensajes sin leer

Las tarjetas de conversación muestran `new_notification` y un borde de 2 dp con el rojo burgundy de la paleta cuando el último mensaje recibido es posterior a la marca de lectura del usuario actual. Si el resumen del chat pertenece al otro remitente, se reutiliza `last_message_at`; si pertenece al usuario actual, se consulta únicamente el último mensaje de la subcolección del otro participante (`limit(1)`). Así un envío propio no oculta mensajes recibidos que aún no se han leído. La escucha del documento actualiza la lista cuando cambia el último envío o la marca de lectura.

## Notificaciones de Home

Cada entrada a Home consulta el perfil actual y solo la última notificación: filtro por `user_id`, orden por `created_at` descendente y `limit(1)`. El índice correspondiente está definido tanto en la configuración principal como en la del emulador.

Al entrar a actividad se actualiza `users/{userId}.notifications_last_viewed_at` con hora del servidor, antes de cargar el listado. No se cambia `is_read` en todos los documentos ni se migran perfiles en masa.

- Sin notificaciones: campana normal.
- Con notificaciones y sin marca de visita: campana con `new_notification` superpuesto.
- Última notificación posterior a la marca: indicador superpuesto.
- Última notificación cubierta por la marca: campana normal.

La nueva consulta limitada y la marca de visita están implementadas para Firestore. Un fallo de comprobación no se interpreta como ausencia de avisos.

## Arquitectura

Cada pantalla mantiene su `FeatureState` mediante un `MutableStateFlow` privado y expone un `StateFlow` de solo lectura. Las Views reciben el ViewModel desde AppNavigation; sus contenidos reciben el estado completo y eventos. El scroll y las animaciones son estado interno de presentación.

Los repositorios coordinan modelos comunes; los DataSources realizan consultas, listeners, cargas y transacciones. Los DTO y sus mappers quedan en la capa de datos. Hilt proporciona las dependencias. Las nuevas vistas respetan recursos de texto, paleta activa, tipografía central, dimensiones en dp y el componente compartido ProfileAvatar.
