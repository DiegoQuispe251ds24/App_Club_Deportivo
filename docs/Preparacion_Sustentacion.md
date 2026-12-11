# Preparación para la sustentación: Club Deportivo

Respuestas basadas en el código del proyecto. Cada respuesta indica dónde está la evidencia.

## 1. Arquitectura y organización

**¿Cómo está organizado el código?**
Por paquetes: `data` (base de datos y DAO), `model` (entidades y enums), `util` (validaciones, reglas y utilidades) y `ui` (pantallas, agrupadas por función: personas, usuarios, campeonatos, equipos). Las reglas de negocio del módulo nuevo están en `util/ReglasCampeonatoEquipos.java`, sin dependencias de Android, por eso se pueden probar en el computador sin emulador.

**¿Por qué SQLiteOpenHelper y no Room?**
La rúbrica acepta cualquiera de los dos. Con SQLiteOpenHelper escribo el SQL y controlo el esquema directamente (`DbContract.java`). Room ofrece comprobación en compilación y menos código repetido, pero agrega procesamiento de anotaciones y oculta el SQL. Elegí SQLiteOpenHelper para poder explicar cada restricción.

**¿Por qué los fragments llaman directamente a los DAO?**
Fue una decisión por simplicidad. Un ViewModel y un repositorio serían la mejora natural. Admito que es una limitación del proyecto.

## 2. Base de datos

**¿Qué tablas tiene y cómo se relacionan?**
- `persona` 1 a 0..1 `equipo`: `equipo.dni_delegado` es FK a `persona.dni` y es UNIQUE, así que cada delegado representa como máximo un equipo.
- `equipo` 1 a N `inscripcion_equipo`.
- `campeonato` 1 a N `inscripcion_equipo`.
- `usuario` 1 a N `inscripcion_equipo` mediante `registrado_por`, para saber quién hizo cada inscripción.
- `usuario` a `persona`: `usuario.persona_id` es FK y UNIQUE.
- `persona` (jugadores) N a M con `equipo` y `campeonato` mediante `plantilla`: la clave primaria
  (campeonato, persona) impide que un jugador esté en dos equipos del mismo campeonato, y una FK
  compuesta exige que el equipo esté inscrito.

**¿Por qué la clave primaria de la inscripción es compuesta?**
La combinación (campeonato, equipo) identifica una única inscripción. Así la base de datos rechaza duplicados aunque la app tenga un fallo.

**¿Qué pasa si borro un campeonato?**
Sus inscripciones se borran en cascada (`ON DELETE CASCADE`). No se puede borrar una persona que sea delegada de algún equipo (`ON DELETE RESTRICT`): la base de datos lo impide. En la app no hay borrado físico: se usa borrado lógico (desactivar).

**¿Cómo se garantiza la integridad?**
Con cuatro mecanismos: claves foráneas activadas en `onConfigure` (`PRAGMA foreign_keys`), restricciones `CHECK` (por ejemplo, el empate no puede valer más que la victoria), restricciones `UNIQUE` y transacciones en `InscripcionDao.inscribir`, `desinscribir` y `PersonaDao.cambiarEstado`.

**¿Cómo se versiona la base de datos?**
`DB_VERSION` pasó de 1 a 3 (v2: campeonatos y equipos; v3: plantillas). `onCreate` crea todo desde cero. `onUpgrade` crea solo las tablas nuevas, sin borrar datos. Antes la migración borraba todas las tablas, y ese era un error que corregí.

**Ejemplo de un problema que encontré y resolví:**
`COLLATE NOCASE` de SQLite solo ignora mayúsculas en letras ASCII. Con eso, "Unión" y "UNIÓN" se consideraban nombres distintos. Lo detecté con una prueba en SQLite y lo resolví comparando en Java con `toLowerCase(Locale.ROOT)` (`ReglasCampeonatoEquipos.nombresIguales`).

## 3. Hilos y rendimiento

**¿Cómo evitan que la app se congele con operaciones de base de datos?**
Con `AppExecutors`: un solo hilo de fondo ejecuta las consultas y el resultado vuelve al hilo principal con un `Handler`. Antes de actualizar la pantalla se verifica que la actividad siga viva, para no tocar vistas destruidas.

**¿Por qué un solo hilo?**
SQLite permite un escritor a la vez. Un solo hilo evita conflictos de escritura y no necesita sincronización adicional.

## 4. Seguridad

**¿Cómo se guardan las contraseñas?**
Con PBKDF2-HMAC-SHA256, 60.000 iteraciones y una sal aleatoria por usuario (`util/PasswordUtils.java`). La comparación usa `MessageDigest.isEqual`, que tarda lo mismo sin importar dónde difieran los caracteres. Nunca se guarda texto plano.

**¿Y las contraseñas de prueba?**
Antes estaban escritas en el código. Ahora se generan aleatoriamente al crear la base de datos. Aparecen en Logcat solo en compilaciones de depuración, y cada cuenta debe cambiarla al primer ingreso.

**¿Cómo funciona la sesión?**
`SessionManager` guarda en SharedPreferences solo el id, el correo y el rol, nunca la contraseña. Al iniciar, `MainActivity.verificarCuenta` vuelve a consultar la base de datos: si la cuenta fue desactivada o cambió de rol, la sesión se actualiza o se cierra.

**Debilidad que debo reconocer:**
La autorización por rol se aplica en la navegación, pero los DAO no la verifican. Una mejora sería validar el rol en la capa de datos también.

## 5. Pruebas

**¿Qué pruebas tiene el proyecto?**
- 10 pruebas unitarias de las reglas del módulo (`ReglasCampeonatoEquiposTest`): nombres, fechas, puntos, inscripciones.
- Pruebas de instrumentación de la base de datos (`ExampleInstrumentedTest`): verifican que las tablas existan y que no haya violaciones de claves foráneas.

**¿Qué no está probado?**
No hay pruebas automáticas de la interfaz ni de la migración de la versión 1 a la 2 con datos reales. Sería el siguiente paso.

## 6. Demostración sugerida (5 minutos)

1. Instalar la app y mostrar en Logcat las cuentas iniciales.
2. Ingresar con la cuenta de administrador y cambiar la clave.
3. Abrir **Campeonatos**, mostrar "Copa Apertura 2026" y sus equipos inscritos.
4. Crear un equipo nuevo y mostrar que el selector de delegados solo ofrece delegados sin equipo.
5. Intentar inscribir el mismo equipo dos veces: la app muestra el motivo.
6. Abrir "Torneo Clausura 2025" (finalizado) y mostrar que no permite inscripciones.
7. Girar el teléfono o usar un tablet para mostrar la adaptación de pantalla.

## 7. Preguntas difíciles que conviene preparar

- **¿Qué harías si el delegado se desactiva a mitad de un campeonato?** La inscripción existente se conserva, pero no se permiten nuevas inscripciones de ese equipo. Esta regla está en `validarInscripcion`.
- **¿Hay pruebas de los DAO?** Hay una prueba de instrumentación básica que revisa el esquema y las claves foráneas. Faltan pruebas de inscripción y desinscripción, que deberían ejecutarse en un emulador.
- **¿Qué pasa con las fechas en formato de texto?** SQLite no tiene tipo fecha. Se guardan como `AAAA-MM-DD`, y ese formato permite comparar fechas como texto. La validación se hace en Java con `LocalDate`.
