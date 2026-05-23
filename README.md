# Rick & Morty — Android Test

App Android que consume el [Rick and Morty API](https://rickandmortyapi.com/api) y muestra una lista de personajes (imagen, nombre y estado), con manejo explícito de estados de UI (Loading / Success / Error con Retry).

## Stack

- **Lenguaje:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Arquitectura:** MVVM (UI → ViewModel → Repository → API)
- **Estado:** `StateFlow` + `sealed interface CharactersUiState`
- **Networking:** Retrofit + OkHttp + Moshi
- **Imágenes:** Coil (`SubcomposeAsyncImage`) con placeholder y error
- **DI:** `ServiceLocator` manual (singletons con `by lazy`)
- **Tests:** JUnit4 + kotlinx-coroutines-test + Turbine

## Cómo correr

Requiere Android Studio Hedgehog+ (Giraffe puede servir) y JDK 17.

1. Abrir la carpeta raíz en Android Studio (Android Studio generará automáticamente el `gradle wrapper` al hacer sync si no existe; si tienes Gradle 8.9+ localmente, `gradle wrapper` también lo crea).
2. Sync del proyecto.
3. Ejecutar la configuración `app` en un emulador o dispositivo con API 24+.

Tests unitarios: `./gradlew :app:testDebugUnitTest` (o desde Android Studio: click derecho en `CharactersViewModelTest`).

> Nota: el wrapper de Gradle (`gradlew`, `gradle-wrapper.jar`) no se incluye en el repo porque requiere binarios. Android Studio lo provisiona al primer sync. Si prefieres CLI: instala Gradle 8.9 y ejecuta `gradle wrapper --gradle-version 8.9` en la raíz.

## Estructura

```
app/src/main/java/com/arkamo/rickandmorty/
├── RickAndMortyApp.kt          # Application
├── data/
│   ├── api/
│   │   ├── RickAndMortyApi.kt  # Retrofit service
│   │   └── dto/                # DTOs Moshi
│   └── repository/
│       └── CharacterRepository.kt
├── domain/model/
│   └── Character.kt            # Modelo de dominio + enum CharacterStatus
├── di/
│   └── ServiceLocator.kt       # DI manual
└── ui/
    ├── MainActivity.kt
    ├── theme/Theme.kt
    └── characters/
        ├── CharactersUiState.kt
        ├── CharactersViewModel.kt
        └── CharactersScreen.kt
```

## Decisiones técnicas

### Manejo de estado

`CharactersUiState` es una `sealed interface` con tres variantes: `Loading`, `Success(characters)`, `Error(message)`. El ViewModel expone un único `StateFlow<CharactersUiState>` y la UI hace `when` exhaustivo sobre el estado. Esto:

- Hace imposible representar estados inválidos (p. ej. loading + error simultáneo).
- Mantiene la UI puramente declarativa: no hay banderas booleanas dispersas.
- Permite que el botón **Retry** sea solo `viewModel::retry`, sin lógica en la View.

Se usa `collectAsStateWithLifecycle()` para respetar el ciclo de vida (no recolectar cuando la app está en background).

### Carga de imágenes (criterio evaluado)

Se usó **Coil** con `SubcomposeAsyncImage` porque permite proveer slots `loading` y `error` declarativos en Compose, en lugar de usar drawables estáticos. Beneficios concretos:

- **Placeholder** mientras carga: `CircularProgressIndicator` sobre un fondo neutro.
- **Error de imagen**: caja con `?` (la app no se rompe si una URL falla).
- **Cache automático**: Coil cachea en memoria + disco, así que al hacer scroll de ida y vuelta no se vuelve a descargar.
- **Sin recargas innecesarias**: `LazyColumn` + `items(key = { it.id })` mantiene la identidad de cada fila, y Coil reusa la imagen ya decodificada para la misma URL.
- `crossfade(true)` para una transición suave que no parpadea.

### Arquitectura

MVVM minimalista con tres capas:

1. **UI (Compose)** — solo renderiza el estado y reenvía eventos (`retry`).
2. **ViewModel** — orquesta `Loading → Success/Error` con `viewModelScope.launch` + `runCatching`. Cero acoplamiento a Android (`Context`).
3. **Repository** — convierte DTOs (mutables, JSON) a modelo de dominio (`Character`, enum tipado para status). La UI nunca ve un DTO ni un string suelto de status.

`CharacterRepository` es una interfaz, lo que hace trivial inyectar un fake en tests sin librerías de mocking pesadas.

### DI: por qué `ServiceLocator` manual y no Hilt

Para una entrega de evaluación corta, Hilt añade plugin KAPT, anotaciones y configuración de testing que no aporta más claridad. Un `object ServiceLocator` con `by lazy` cubre exactamente el caso (singletons globales) en ~30 líneas y mantiene el build limpio. En una app real escalaría a Hilt cuando aparezcan múltiples `ViewModel`s y scopes.

### Networking

- Retrofit + Moshi por code-gen (`@JsonClass(generateAdapter = true)` está declarado, aunque para evitar agregar `ksp` en el test se usa `KotlinJsonAdapterFactory` por reflexión — trade-off explícito: un poco más lento pero sin plugins extra).
- Timeouts cortos (15s) para que el estado de error aparezca pronto en redes lentas.
- `HttpLoggingInterceptor` a nivel `BASIC` para diagnosticar en debug.

## Qué quedó fuera (por alcance del test)

- **Paginación** — la API soporta `?page=N`, no se implementó porque el reto pide "una lista" y la lógica de carga incremental + estado paginado merecía su propia iteración.
- **Pantalla de detalle** — cada `CharacterRow` es clickeable conceptualmente pero no navega; no se incluyó nav-compose.
- **Persistencia offline** — sin Room/DataStore; el repositorio es solo network.
- **Filtros / búsqueda** — la API los soporta (`?status=alive&name=rick`) pero quedaron fuera.
- **Tests instrumentados / UI tests** — solo unitario de ViewModel. Un test de la lista con `ComposeTestRule` sería el siguiente paso.
- **Theming completo** — se usa el `MaterialTheme` default; sin paleta custom.
- **Manejo de configuración (idioma)** — strings solo en inglés.

## Qué mejoraría con más tiempo

1. **Paginación incremental** con `LazyColumn` detectando el final del scroll, manteniendo el `UiState.Success` y agregando un sub-estado `loadingMore`.
2. **Navegación a detalle** con `androidx.navigation:navigation-compose` y un segundo ViewModel (`CharacterDetailViewModel`).
3. **Caché de red en disco** con `OkHttp.Cache(File, sizeBytes)` para soportar offline-first básico.
4. **Errores tipados** — distinguir "sin red", "5xx servidor", "parsing" en `CharactersUiState.Error` y mostrar mensajes específicos.
5. **Migrar a Hilt** si crece a más de 3 ViewModels.
6. **UI test con `createComposeRule`** validando que Loading→Success cambia el árbol de Compose.
7. **Detekt + ktlint** en CI.
8. **Coil `ImageLoader` global** con `crossfade`, `memoryCachePolicy` y `respectCacheHeaders` configurados desde la Application.

## Uso de IA

Usé **Claude (Claude Code)** como pair-programmer para acelerar el scaffolding:

- **Generó:** estructura base de Gradle (`libs.versions.toml`, `build.gradle.kts`), boilerplate de DTOs y Retrofit, esqueleto del `CharactersScreen` con Coil, y la suite de tests del ViewModel.
- **Lo que revisé y ajusté manualmente:** el contrato del `sealed interface` de estado (decisión propia: que `Error` lleve un `message: String` y no un `Throwable`), la firma del `factory()` del ViewModel para que sea trivial inyectar un repo fake en tests, el uso de `SubcomposeAsyncImage` (preferí slots declarativos sobre `placeholder()` / `error()` con drawables), y el alcance final que se entrega (descartar paginación y nav).
- **No usé IA para:** decidir la arquitectura (MVVM + Repository ya era una elección consciente dada por el reto), ni para escribir el README — este texto refleja las decisiones reales que tomé.
