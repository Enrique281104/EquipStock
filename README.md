# EquipStock

Aplicación móvil Android para la **gestión de equipos tecnológicos y su mantenimiento** dentro de una organización. Permite registrar equipos, sus categorías y ubicaciones, y llevar el control de mantenimientos e incidencias, **con o sin conexión a internet**: la información se guarda en el teléfono y se sincroniza automáticamente con un servidor en la nube.

Proyecto de la asignatura **Desarrollo de Aplicaciones Móviles II (DAM235)** — Universidad de El Salvador, Facultad Multidisciplinaria de Occidente, Ingeniería en Desarrollo de Software, ciclo II-2026.

---

## Funcionalidades

La app tiene dos roles con permisos diferenciados.

| Módulo | Administrador | Técnico |
|---|---|---|
| **Autenticación** | Registro, inicio y cierre de sesión con JWT, sesión guardada, recuperación de contraseña por código al correo | Igual |
| **Dashboard** | Métricas globales: total de equipos, mantenimientos por estado y vencidos | Sus mantenimientos pendientes y vencidos |
| **Equipos** | CRUD completo, búsqueda, filtros por estado, detalle e historial | Consulta, búsqueda, filtros, detalle e historial |
| **Mantenimientos** | Registrar, editar, consultar, filtrar por técnico y reasignar | Registrar, editar y consultar solo los suyos |
| **Categorías** | CRUD completo con ícono representativo | Solo lectura |
| **Ubicaciones** | CRUD completo | Consulta la ubicación de cada equipo |
| **Perfil y configuración** | Editar perfil y foto, cambiar contraseña, notificaciones, modo oscuro, estado y ejecución de la sincronización | Igual |

Todo usuario que se registra desde la app queda como **Técnico**. Por seguridad, los Administradores se gestionan desde el backend, en rutas protegidas que solo puede usar un Administrador.

---

## Arquitectura

Arquitectura **cliente-servidor**: la app Android (cliente) consume un servicio web **REST** desplegado en la nube.

```mermaid
flowchart LR
    subgraph App["App Android"]
        UI["Pantallas<br/>(Activities y Fragments)"] --> VM["ViewModels"]
        VM --> REPO["Repositorios"]
        REPO --> DAO["DAO (Room)"]
        DAO --> ROOM[("SQLite local")]
        REPO --> API["Cliente REST<br/>(Retrofit + JWT)"]
        SYNC["Motor de sincronización<br/>(WorkManager)"] --> REPO
    end

    subgraph Nube["Google Cloud"]
        WS["API REST<br/>Spring Boot · Cloud Run"] --> DB[("PostgreSQL")]
    end

    API -- "HTTPS + token JWT" --> WS
```

- **Patrón DAO:** el acceso a datos locales se hace con DAO de Room. Las pantallas nunca hablan directamente con la base de datos ni con la API: siempre pasan por un **repositorio**.
- **Offline-first:** cada cambio se guarda primero en la base local, para que la app responda al instante aunque no haya internet, y después se envía al servidor.
- **Seguridad:** autenticación con **JWT**. Un interceptor de OkHttp agrega el token a cada petición y, si el token venció, cierra la sesión y lleva al Login.

### Sincronización automática

Cada registro local tiene un estado de sincronización:

| Estado | Significado |
|---|---|
| `SYNCED` | Igual que en el servidor |
| `PENDING_CREATE` | Creado sin conexión, falta enviarlo |
| `PENDING_UPDATE` | Editado sin conexión, falta enviarlo |
| `PENDING_DELETE` | Eliminado sin conexión, falta enviarlo |

La app sincroniza:

1. **Al recuperar la conexión** (por ejemplo, al quitar el modo avión), detectado con `ConnectivityManager.NetworkCallback`.
2. **Cada 30 minutos en segundo plano**, con WorkManager y solo cuando hay red.
3. **A mano**, desde *Perfil → Configuración → Ejecutar sincronización*.

Los conflictos se resuelven con el servidor como fuente de verdad. Por ejemplo, si llega un nombre duplicado, la API responde `409` y la app descarta el duplicado y avisa al usuario.

---

## Tecnologías

**App (este repositorio)**

| | |
|---|---|
| Lenguaje | Java 11 |
| SDK | `minSdk 26` (Android 8.0) · `targetSdk 36` |
| Base de datos local | Room 2.6.1 (SQLite) |
| Cliente REST | Retrofit 2.11 + Gson + OkHttp |
| Tareas en segundo plano | WorkManager 2.9.1 |
| Arquitectura de UI | ViewModel + LiveData |
| Interfaz | Material Design 3, temas claro y oscuro, SplashScreen API |
| Diseño | Figma |

**Servicio web** ([equipstock-api](https://github.com/Enrique281104/equipstock-api))

Spring Boot · Spring Security + JWT · Spring Data JPA · PostgreSQL · Docker · Google Cloud Run.

---

## Estructura del proyecto

```
app/src/main/java/edu/sv/ues/dam235/equipstock/
├── api/            Cliente Retrofit e interfaces de la API REST
├── database/       Base de datos Room: entidades y DAO
├── models/         Objetos que se envían y reciben de la API (DTO)
├── repositories/   Repositorios: unen la base local con la API
├── sync/           Motor de sincronización, WorkManager y notificaciones
├── utils/          Sesión, JWT, fechas, ajustes y otras utilidades
├── views/
│   ├── auth/           Bienvenida, Login, Registro, Recuperar contraseña
│   ├── dashboard/      Panel de inicio por rol
│   ├── equipment/      Equipos
│   ├── maintenance/    Mantenimientos
│   ├── categories/     Categorías
│   ├── locations/      Ubicaciones
│   └── ...             Perfil, Seguridad y Configuración
├── EquipStockApp.java
└── MainActivity.java
```

---

## Cómo ejecutar el proyecto

1. Clonar el repositorio:
   ```bash
   git clone https://github.com/Enrique281104/EquipStock.git
   ```
2. Abrirlo en **Android Studio** y esperar a que Gradle sincronice.
3. Ejecutarlo en un emulador o teléfono con **Android 8.0 o superior** y conexión a internet.

La app se conecta al servicio web ya desplegado en Cloud Run, así que no hace falta levantar el backend en la PC.

---

## Trabajo colaborativo

El proyecto se trabajó en equipo con **Git** y **GitHub**, en dos repositorios separados:

| Repositorio | Contenido |
|---|---|
| `EquipStock` (este) | App Android |
| [`equipstock-api`](https://github.com/Enrique281104/equipstock-api) | Servicio web REST |

### División del trabajo

Se dividió **por responsabilidad y por fases**, no por pantallas sueltas, para que toda la app usara la misma forma de llamar a la API y de guardar en Room:

1. **Cimientos:** base técnica (Retrofit, JWT, Room, temas) y el módulo de Categorías como plantilla para los demás.
2. **Módulos:** Equipos, Ubicaciones, Mantenimientos y Dashboard, siguiendo el patrón ya resuelto.
3. **Transversal:** sincronización, permisos por rol, búsquedas y filtros.
4. **Cierre:** pantallas de bienvenida, recuperación de contraseña, manejo del token vencido, ícono, pruebas en dispositivo físico y correcciones.

### Ramas

| Rama | Uso |
|---|---|
| `master` | Versión estable y entregable |
| `feature/base-y-categorias` | Base técnica, módulos y sincronización |
| `feature/layouts-y-recursos` | Diseño, pantallas de bienvenida, recuperación de contraseña, token vencido e ícono |

Cada integrante trabajó en **su propia rama**. Los cambios se integraron con **merge** y la versión final se une a `master` mediante un **Pull Request**. Las versiones importantes se marcan con **etiquetas** (`v0.9-pruebas`, `v1.0`).

### Reglas del equipo

- Hacer `git pull` antes de empezar a trabajar y `git push` al terminar cada sesión.
- Un commit por cada cambio terminado, con un mensaje que diga qué se hizo; por ejemplo, *"Agrega pantallas de bienvenida (Launch)"*.
- Los archivos compartidos (`build.gradle.kts`, `AndroidManifest.xml`, `colors.xml`, `strings.xml`) los edita **una sola persona a la vez**, avisando al otro integrante.
- Para evitar conflictos, cada módulo tiene su propio archivo de textos (`strings_equipos.xml`, `strings_bienvenida.xml`, etc.).
- **Nunca se suben credenciales:** `local.properties` está en `.gitignore`, y las claves del servidor (base de datos, JWT, correo) se guardan como variables de entorno en Cloud Run, no en el código.

---

## Equipo

| Integrante | Carnet | GitHub |
|---|---|---|
| Enrique | RF23006 | [Enrique281104](https://github.com/Enrique281104) |
| Mirna | RL22021 | [Mirna1111](https://github.com/Mirna1111) |
