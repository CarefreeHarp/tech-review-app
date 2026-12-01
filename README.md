# Devicers

App Android para descubrir productos tecnológicos, compartir reseñas y conversar con la comunidad.

## Tecnologías

| Área | Implementación |
| --- | --- |
| Android | **Kotlin**, **Jetpack Compose**, Material 3 y Navigation Compose. La interfaz se adapta al ancho disponible y permite cambiar el idioma y el tema. |
| Arquitectura | **MVVM (Model-View-ViewModel)** con `StateFlow` para el estado observable, repositorios para el acceso a datos y **Hilt** para inyectar dependencias. |
| Backend y datos | **Cloud Firestore** como base documental NoSQL para el catálogo, las reseñas, los perfiles y los chats en tiempo real. **Firebase Authentication** gestiona el acceso, **Cloud Storage** almacena imágenes y **Firebase Cloud Messaging** envía notificaciones. |
| Pagos y despliegue | **Wompi** permite comprar créditos DiviciS para destacar reseñas. **Cloud Functions** valida eventos de pago y acredita cada compra aprobada una sola vez. **Firebase Hosting** sirve las páginas de verificación de correo y recuperación de contraseña. |
| IA y mapas | **Gemini** recomienda productos a partir de texto o fotos y responde preguntas sobre las reseñas. **MapTiler** muestra las reseñas geolocalizadas con filtros de antigüedad y valoración. |
| Pruebas | **JUnit y MockK** para pruebas unitarias, **Compose UI Test** para flujos de interfaz y **Firebase Emulator Suite** para pruebas de integración. |

🏆 **1st Place - Best Project in Mobile Development - Pontificia Universidad Javeriana.** Proyecto de seis meses premiado por su funcionalidad, UI/UX, cumplimiento de requisitos del cliente y valor para el negocio. [Video de demostración](https://youtu.be/bTS_sAeHWWg?si=TmpRpruCYhxEjSrL)

## Capturas

| Búsqueda de productos | Solicitud de producto | Asistente de Devicers | Chats |
| --- | --- | --- | --- |
| <img src="ReadMeAssets/screenshots-en/product-search.webp" width="225" alt="Product search filters" /> | <img src="ReadMeAssets/screenshots-en/product-request.webp" width="225" alt="Request a product" /> | <img src="ReadMeAssets/screenshots-en/product-assistant.webp" width="225" alt="Devicers Assistant" /> | <img src="ReadMeAssets/screenshots-en/chats.webp" width="225" alt="Chats" /> |

## Cómo ejecutarlo

- **Requisitos** · Android Studio, JDK 21, Android SDK 37.1 y un dispositivo o emulador con Android 8.0 (API 26) o posterior.
- Abre `DevicersApp/` en Android Studio, sincroniza Gradle y pulsa **Run** para instalar la app y conectarla al proyecto Firebase configurado.
- Para habilitar el asistente y el mapa, añade `gemini.apiKey` y `MAPTILER_API_KEY` a `DevicersApp/local.properties`.
- Para usar Firebase local, instala Node.js 24 y Firebase CLI. Ejecuta `npm ci --prefix "CLOUD FUNCTIONS/functions"` y `make firebase-clean` desde la raíz. Después inicia la app en el emulador con **Debug** para conectar Authentication, Firestore y Storage a los emuladores.
