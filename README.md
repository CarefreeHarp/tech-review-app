# Devicers - 🏆 **1st Place - Best Project in Mobile Development**

An Android app from Pontificia Universidad Javeriana for discovering tech products, sharing reviews, and connecting with the community.

Our team built Devicers over six months and won for its functionality, UI/UX, fit with client requirements, and business value. [Watch the demo](https://youtu.be/bTS_sAeHWWg?si=TmpRpruCYhxEjSrL)

## Technologies

| Area | Implementation |
| --- | --- |
| Android | **Kotlin**, **Jetpack Compose**, Material 3, and Navigation Compose. The interface adapts to the window width and supports multiple languages and themes. |
| Architecture | **MVVM (Model-View-ViewModel)** uses `StateFlow` for observable screen state, repositories for data access, and **Hilt** for dependency injection. |
| Backend and data | **Cloud Firestore** is the NoSQL document database for the product catalog, reviews, profiles, and real-time chat. **Firebase Authentication** manages sign-in, **Cloud Storage** stores images, and **Firebase Cloud Messaging** delivers notifications. |
| Payments and deployment | **Wompi** lets users buy DiviciS credits to highlight reviews. **Cloud Functions** verifies payment events and credits each approved purchase once. **Firebase Hosting** serves the email verification and password reset pages. |
| AI and maps | **Gemini** recommends products from text or photos and answers questions using product reviews. **MapTiler** displays geotagged reviews with filters for recency and rating. |
| Testing | **JUnit and MockK** cover unit tests, **Compose UI Test** exercises app flows, and **Firebase Emulator Suite** supports integration tests. |

## Screenshots

| Home | Following | Activity | Review details |
| --- | --- | --- | --- |
| <img src="ReadMeAssets/screenshots-en/home.webp" width="225" alt="Home" /> | <img src="ReadMeAssets/screenshots-en/following-feed.webp" width="225" alt="Following" /> | <img src="ReadMeAssets/screenshots-en/activity.webp" width="225" alt="Activity" /> | <img src="ReadMeAssets/screenshots-en/review-detail.webp" width="225" alt="Review details" /> |

| Product search | Product results | Product details | Ask the reviews |
| --- | --- | --- | --- |
| <img src="ReadMeAssets/screenshots-en/product-search.webp" width="225" alt="Product search" /> | <img src="ReadMeAssets/screenshots-en/product-results.webp" width="225" alt="Product results" /> | <img src="ReadMeAssets/screenshots-en/product-detail.webp" width="225" alt="Product details" /> | <img src="ReadMeAssets/screenshots-en/review-assistant.webp" width="225" alt="Ask the reviews" /> |

| Choose a product | Rate a product | Request a product | Product assistant |
| --- | --- | --- | --- |
| <img src="ReadMeAssets/screenshots-en/create-review.webp" width="225" alt="Choose a product" /> | <img src="ReadMeAssets/screenshots-en/rate-product.webp" width="225" alt="Rate a product" /> | <img src="ReadMeAssets/screenshots-en/product-request.webp" width="225" alt="Request a product" /> | <img src="ReadMeAssets/screenshots-en/product-assistant.webp" width="225" alt="Product assistant" /> |

| Profile search | Profile results | Public profile | Preferences |
| --- | --- | --- | --- |
| <img src="ReadMeAssets/screenshots-en/user-search.webp" width="225" alt="Profile search" /> | <img src="ReadMeAssets/screenshots-en/user-results.webp" width="225" alt="Profile results" /> | <img src="ReadMeAssets/screenshots-en/public-profile.webp" width="225" alt="Public profile" /> | <img src="ReadMeAssets/screenshots-en/preferences.webp" width="225" alt="Preferences" /> |

| Chats | Followers | Review map | Map filters |
| --- | --- | --- | --- |
| <img src="ReadMeAssets/screenshots-en/chats.webp" width="225" alt="Chats" /> | <img src="ReadMeAssets/screenshots-en/followers.webp" width="225" alt="Followers" /> | <img src="ReadMeAssets/screenshots-en/review-map.webp" width="225" alt="Review map" /> | <img src="ReadMeAssets/screenshots-en/map-filters.webp" width="225" alt="Map filters" /> |

## Run locally

- **Requirements** · Android Studio, JDK 21, Android SDK 37.1, and a device or emulator with Android 8.0 (API 26) or later.
- Open `DevicersApp/` in Android Studio, sync Gradle, and select **Run** to install the app and connect to its configured Firebase project.
- To enable the assistant and map, add `gemini.apiKey` and `MAPTILER_API_KEY` to `DevicersApp/local.properties`.
- To use Firebase locally, install Node.js 24 and Firebase CLI. From the repository root, run `npm ci --prefix "CLOUD FUNCTIONS/functions"` and `make firebase-clean`. Then launch the app with **Debug** on the Android emulator to connect Authentication, Firestore, and Storage to the local emulators.
