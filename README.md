# HiddenWord — Desmadre Multiversal (versión Java)

Versión en Java del proyecto `juego-palabras-secreta` (Flask). Mismo juego, mismas
pantallas, mismas rutas, misma base de datos `crossover_db`.

## Equivalencias Python → Java

| Python (Flask)                         | Java (Spring Boot 3)                                  |
|----------------------------------------|-------------------------------------------------------|
| `app.py`                               | `controllers/AuthController`, `GameController`, `AdminController` |
| Flask-Login (`login_user`, `@login_required`) | Spring Security (`security/SecurityConfig`)    |
| `@admin_required`                      | chequeo `currentUser.isAdmin()` en `AdminController`  |
| `entities/user.py`, `level.py`         | `entities/User.java`, `Level.java`                    |
| métodos estáticos con pymysql          | `persistence/UserRepository`, `LevelRepository` (JdbcTemplate) |
| `persistence/db.py`                    | `application.properties` + `.env`                     |
| `security/crypto.py` (Fernet)          | `security/Crypto.java` (Fernet implementado igual)    |
| werkzeug `generate_password_hash`      | `security/WerkzeugPasswordEncoder.java`               |
| `enums/profile.py`                     | `enums/Profile.java`                                  |
| `templates/*.html` (Jinja)             | `src/main/resources/templates/*.html` (Thymeleaf)     |
| `static/`                              | `src/main/resources/static/` (CSS y JS sin cambios)   |

**Compatibilidad con la versión Python:** usan la misma base de datos sin cambios.
Las palabras cifradas en Python se descifran en Java (y al revés) con la misma
`SECRET_KEY`, y los usuarios registrados en Python inician sesión en Java con
su misma contraseña.

## Dificultades

Al comenzar una partida (pantalla de bienvenida en `/game`) el jugador elige la dificultad:

| Dificultad | Intentos por nivel | Pista del admin | Extra                          |
|------------|--------------------|-----------------|--------------------------------|
| Fácil      | 5                  | Sí              | Muestra la primera letra y el largo: `T _ _ _ _ _ _ _` |
| Normal     | 3                  | Sí              | Igual que el juego original    |
| Difícil    | 2                  | No              | Solo la imagen                 |

- La dificultad **solo se elige al comenzar**. Durante la partida no se puede cambiar.
- La partida (dificultad, nivel actual e intentos) se guarda **en la sesión del servidor**
  (`game/GameState.java`), no en el navegador, así que no se puede hacer trampa desde la
  consola ni recargando la página para recuperar intentos.
- Si el jugador vuelve a `/game` a mitad de partida, puede **continuar** con la misma
  dificultad o empezar una **partida nueva** con otra (pierde el progreso y empieza desde el nivel 1).
- Al perder o al ganar, la partida termina y se vuelve a elegir dificultad.
- Ya no se puede saltar niveles escribiendo `/game/3` en la barra: siempre te manda a tu nivel actual.
- Para ajustar los valores (intentos, pista, etc.) solo se edita `enums/Difficulty.java`.

Rutas nuevas o modificadas:

- `POST /api/game/start` — `{"difficulty": "FACIL" | "NORMAL" | "DIFICIL"}` crea la partida.
- `POST /api/answer` — ahora responde `attemptsLeft`, `gameOver`, `finished` y `redirect`.
- `GET /victory` — solo se abre al ganar una partida y muestra la dificultad.

## Requisitos

- Java 17 o superior
- Maven 3.9+ (o el que trae IntelliJ / VS Code)
- MySQL con la base `crossover_db` (puedes usar `crossover_db.sql`)

## Cómo correrlo

1. Copia `.env.example` como `.env` en la raíz del proyecto y llena:
   - `SECRET_KEY`: la misma clave Fernet que usa el equipo (la del grupo privado).
   - `DB_PASSWORD`: tu contraseña de MySQL. Cada quien pone la suya; ya no hay
     que tocar `db.py` ni hacer `git stash`.
2. Ejecuta:
   ```bash
   mvn spring-boot:run
   ```
3. Abre http://localhost:8080

## Pruebas

```bash
mvn test
```

- `CompatibilidadPythonTest`: verifica que tokens Fernet y hashes de werkzeug
  generados en Python funcionen en Java.
- `FlujoCompletoTest`: registro → login → admin → elegir dificultad → juego → victoria,
  con una BD H2 en memoria (no necesita MySQL).
- `GameStateTest`: reglas de cada dificultad e intentos de la partida.

## Diferencias pequeñas respecto a la versión Python

- El puerto es 8080 (Flask usa 5000).
- La comparación de respuestas ignora mayúsculas en ambos lados.
- Si el admin deja vacía la palabra secreta, solo se actualiza la pista
  (en Python devolvía "Faltan campos").
- Los niveles que aún tienen `'palabra'` sin cifrar (datos de ejemplo) no
  rompen el juego: hay que configurarlos desde el panel de admin.
