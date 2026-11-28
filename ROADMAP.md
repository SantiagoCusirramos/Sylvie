# Roadmap: Sylvie

## Contexto

- **Qué es:** una app Android que escanea el código de barras de un producto (alimento, bebida o cosmético) y le da un puntaje de salud de 0 a 100. Ese puntaje se personaliza con las alergias, intolerancias y preferencias del usuario.
- **Backend:** 5 servicios Spring Boot (gateway, usuarios, productos, análisis y recomendaciones) con PostgreSQL. Se levanta con Docker Compose o Kubernetes.
- **Autor:** Santiago, en un proyecto individual con 11 commits.

### Revisión del 27/11/2026

Cada error se reprodujo primero con una prueba o contra el stack levantado en docker compose. Después se corrigió y se volvió a verificar por el gateway.

| # | Error | Dónde |
|---|---|---|
| 1 | Las recomendaciones **no miraban los ingredientes**. Con cualquier alergia registrada, todo salía `NO_APTO` (por ejemplo, el agua "porque contiene maní") | `ms-recomendaciones` |
| 2 | La app guardaba **3 ingredientes inventados** (Agua, Parabenos, Glicerina) para cada producto y comparaba las restricciones contra ellos | `ResultFragment` |
| 3 | El login no devolvía el `id`, así que después de loguearse el perfil, las restricciones, el historial y las recomendaciones no hacían nada | `ms-usuarios` + `LoginFragment` |
| 4 | El registro y el perfil devolvían el **hash BCrypt de la contraseña** | `Usuario` |
| 5 | Borrar una restricción siempre fallaba con 404, porque el `deleteBy…` no tenía transacción | `UsuarioService` |
| 6 | El `RetrofitInstance` sin commitear mandaba todas las llamadas al puerto de `ms-usuarios` | app |
| 7 | Los servicios ignoraban las variables `DB_*` y `MS_*_URL`, porque los hosts estaban fijos. En k8s no llegaban a Postgres | `application.properties` |
| 8 | Las rutas del gateway estaban duplicadas, una con nombres de docker y otra con nombres de k8s. La del YAML usaba un prefijo que Gateway 5 ya no lee | `api-gateway` |
| 9 | La entidad `ProductoIngrediente` tenía un `id` que no existe en la tabla, y `ddl-auto=update` lo agregaba sin avisar | `ms-productos` |
| 10 | `spring-security-crypto 6.1.2` estaba fijado y chocaba con Spring Security 7 | `ms-usuarios/pom.xml` |
| 11 | `init.sql` tenía un error de sintaxis después de 'Maní' | `docker/init.sql` |
| 12 | Un producto inexistente daba 400 y mostraba URLs internas | `ms-analisis` y `ms-recomendaciones` |
| 13 | Los Dockerfiles necesitaban un `mvn package` previo, y `mvnw` no era ejecutable | Dockerfiles |
| 14 | Los manifiestos de k8s tenían el namespace fijo, contraseñas y una tercera copia de `init.sql` | `k8s/` |

**Pruebas:**
- 25 pruebas unitarias en el backend (`ms-usuarios`, `ms-analisis` y `ms-recomendaciones`).
- 2 pruebas de contrato en la app.

---

## Limitaciones conocidas

- **No hay autenticación real.** El token del login es un UUID que nadie valida, y todos los endpoints son públicos. Cualquiera puede leer o modificar las restricciones de otro usuario si conoce su id.
- **El seed está incompleto:** solo 13 de los 43 productos tienen ingredientes cargados. Los demás reciben un puntaje neutro de 50.
- **Reglas de puntaje fijas en el código:** −25 por cada ingrediente ALTO y −10 por cada MEDIO.
- **Coincidencia por texto simple.** "mani" coincide con "Maní", pero "soya" no coincide con "Soja" ni "leche" con "lactosa". No hay sinónimos.
- **No hay pruebas de `ms-productos` ni del gateway,** ni pruebas de integración con una base real (solo pruebas manuales con docker compose).
- `ms-analisis` guarda un registro de análisis cada vez que `ms-recomendaciones` lo consulta.
- La interfaz de la app está **sin probar en un dispositivo** después de estos cambios. Faltan las pruebas funcionales.
- La app usa Fragments sin ViewModels. La lógica de red está en `ResultFragment`.

---

## Próximos pasos

### 1. Seguridad (lo más importante)
- [ ] **JWT:** `ms-usuarios` firma el token, el gateway lo valida, y cada servicio usa el `id` del token en vez del que viene en la URL.
- [ ] Rate limiting en el login.
- [ ] HTTPS en el despliegue (Ingress con TLS) y quitar el cleartext de la app.

### 2. Calidad
- [ ] Pruebas de integración con Testcontainers (PostgreSQL) para los repositorios.
- [ ] Pruebas de `ms-productos` y del gateway (rutas).
- [ ] GitHub Actions: `mvn test` por servicio y `gradlew testDebugUnitTest`.
- [ ] Migraciones con Flyway en lugar de `init.sql`.
- [ ] App: pasar a ViewModels con `StateFlow` y sacar la lógica de los Fragments.

### 3. Más flexible
- [ ] **Reglas de puntaje configurables** desde la base de datos o un YAML: pesos por nivel de riesgo y por categoría.
- [ ] **Perfiles predefinidos:** vegano, celíaco, diabético o embarazo, que agregan varias restricciones de una vez.
- [ ] **Sinónimos de ingredientes** (soya y soja; leche, lactosa y caseína).
- [ ] **Open Food Facts:** si el código no está en la base, consultar su API pública e importar el producto con sus ingredientes. Así se resuelve también el seed incompleto.
- [ ] Más categorías, no solo alimento, bebida y cosmético.

### 4. iOS con Kotlin Multiplatform
| Paso | Qué |
|---|---|
| 1 | Crear un módulo `shared` (KMP) con los modelos, el cliente HTTP (Ktor en vez de Retrofit) y la lógica de restricciones |
| 2 | Pasar la base local de SQLite manual a SQLDelight o Room KMP |
| 3 | Pasar la interfaz a Compose Multiplatform, o mantener la de Android y hacer SwiftUI en iOS |
| 4 | Escáner: ML Kit en Android y AVFoundation/VisionKit en iOS (con `expect`/`actual`) |

⚠️ Para compilar y firmar la app de iOS **hace falta una Mac con Xcode**: propia, prestada o un runner `macos` de GitHub Actions. Todo lo compartido se puede desarrollar y probar en Linux.

### 5. Portafolio
- [ ] Capturas y un GIF del escaneo en el README.
- [ ] Publicar las imágenes en GHCR con GitHub Actions.
