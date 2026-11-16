# Asistentes con IA: chat de reseñas y asistente de productos

## Accesos y alcance

En el detalle de un producto, un botón flotante redondo abre "Pregúntale a las reseñas" en un panel inferior. Responde preguntas sobre ese producto usando solo sus reseñas y, si la persona quiere comprarlo, muestra las tiendas registradas.

En Buscar, un botón flotante redondo abre el Asistente Devicers en pantalla completa. Recibe texto, una foto (tomada con la cámara o elegida de la galería) o ambos, y recomienda productos del catálogo. Cada recomendación es una tarjeta que abre el producto; debajo, un acceso abre la reseña mejor valorada de ese producto.

Las dos funciones usan Gemini mediante `GeminiService`, igual que el resumen de reseñas, la moderación y la mejora de redacción. Los datos de la app se leen con los repositorios agrupados, así que funcionan con Firestore y con Retrofit según `BackendConfig.USE_FIRESTORE`.

## Capas

| Capa | Chat de reseñas | Asistente de productos |
| --- | --- | --- |
| Vista | `product/components/ProductChatSheet.kt` (botón y panel) | `assistant/AssistantView.kt` y, en `assistant/components/`, `AssistantMessageBubble`, `AssistantFeaturedReview`, `AssistantThinking`, `AssistantCenteredMessage`, `AssistantPhotoOptions` y `AssistantPhotoOption`; el botón que lo abre es `search_product/components/AssistantButton.kt` |
| Estado | Campos `chat*`, `stores` e `isChatOpen` de `ProductState` | `AssistantState` (incluye `showPhotoOptions`); la foto pendiente de la cámara se guarda en el `SavedStateHandle` del ViewModel |
| ViewModel | `ProductViewModel` (`openChat`, `sendChatQuestion`) | `AssistantViewModel` |
| Repositorio de IA | `data/ai/ProductChatRepository` | `data/ai/ProductAssistantRepository` |
| Repositorios de datos | `ProductRepository.getStores`, reseñas ya cargadas por la pantalla | `ProductRepository`, `CategoryRepository`, `ReviewRepository`, `UserRepository` |
| Soporte | `ContentModerationRepository` | `ContentModerationRepository`, `AssistantImageReader` |

La UI nunca consulta directamente un datasource ni Firestore. Los ViewModels piden los datos a los repositorios agrupados, como `ProductViewModel` y `FoundProductsViewModel`, y pasan esos datos al repositorio de IA. Los repositorios de `data/ai` solo construyen la instrucción, llaman a Gemini y validan la respuesta.

## Cómo se buscan los productos

1. `AssistantViewModel` carga una vez el catálogo activo con `ProductRepository.getProducts`, las categorías con `CategoryRepository.getCategories` y las reseñas activas con `ReviewRepository.getReviews`. Une a cada producto su nombre de categoría y sus reseñas, como hace la búsqueda.
2. Si hay foto, `AssistantImageReader` la reduce a 1024 px por lado, la endereza según su orientación EXIF y la convierte a JPEG en Base64.
3. `ProductAssistantRepository` envía a Gemini una sola petición con dos partes: el texto (reglas, catálogo con `[ID n] nombre – modelo, marca, categoría (promedio)`, últimos mensajes y la pregunta) y la imagen como `inlineData`.
4. Gemini responde un JSON `{"answer": ..., "product_ids": [...]}`. El repositorio descarta los IDs que no existen en el catálogo, quita enlaces del texto y limita los resultados a cuatro.
5. El ViewModel dibuja las tarjetas con los `ProductInfo` reales del catálogo y busca la reseña destacada de cada uno (mayor calificación y luego más likes). Solo consulta los autores de esas reseñas con `UserRepository.getByIds`. `AssistantFeaturedReview` la muestra bajo la tarjeta con el autor y la calificación, y al tocarla abre la reseña.

La IA elige qué productos mostrar, pero los datos que se ven siempre salen de la base de datos.

## Chat de reseñas

`ProductChatRepository` envía la calificación, el título y el texto de cada reseña con su ID, sin datos del autor. Gemini responde `{"answer", "review_ids", "show_stores"}`. Los IDs inexistentes se descartan y la app pone el nombre y la calificación de cada reseña citada. Gemini nunca escribe enlaces: si `show_stores` es verdadero, la vista muestra botones con `productUrl` o `websiteUrl` de `articles/{id}/stores`. Si el producto no tiene tiendas, `show_stores` se ignora.

## Seguridad y errores

- Las preguntas pasan por `ContentModerationRepository` antes de llegar a Gemini.
- `generateWithFallback` reintenta cuando Gemini está saturado y luego usa el modelo de respaldo.
- Si la respuesta falla, el mensaje de la persona se retira y su texto y su foto vuelven al editor para reintentar.
- La cámara guarda la foto en `cache/assistant_photos/` mediante el `FileProvider` declarado en el manifiesto (`res/xml/file_paths.xml`). La app abre la cámara del sistema, así que no pide permiso de cámara. Antes de cada foto nueva se borran solo las de más de un día: las recientes pueden seguir en el editor (si se cancela la cámara) o en mensajes del chat.
- Si el celular no puede abrir la cámara, el asistente muestra `assistant_camera_error` y sugiere usar la galería.
- `GeminiPart` admite texto o imagen. Los campos nulos no se envían, así que las peticiones de solo texto existentes no cambian.

## Pruebas

| Archivo | Qué verifica |
| --- | --- |
| `test/.../ai/ProductChatRepositoryTest.kt` | Citas válidas, enlaces quitados, tiendas solo si existen, instrucción sin datos del autor y errores. |
| `test/.../ai/ProductAssistantRepositoryTest.kt` | Solo IDs del catálogo, foto enviada como segunda parte, catálogo con IDs en la instrucción, enlaces quitados y errores. |
| `test/.../ViewModel/AssistantViewModelUnitTest.kt` | Catálogo armado con los repositorios, error de carga, respuesta con reseña destacada, reintento tras un fallo y moderación. |
| `test/.../ViewModel/ProductViewModelUnitTest.kt` | Constructor actualizado con el chat de reseñas, los seguimientos y las preferencias de privacidad; simula `android.util.Log`. |

## Límites

El catálogo completo se envía en cada pregunta (hasta 300 productos), suficiente para el tamaño actual de la base. Con miles de productos convendría filtrar primero por categoría o texto. Gemini no conoce precios ni enlaces, y el asistente no lo pretende.
