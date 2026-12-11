# Club Deportivo: módulo Campeonato y Equipos

## Qué se agregó

Módulo según el diagrama "CAMPEONATO Y EQUIPOS":

| Diagrama (UML)      | Tabla SQL              | Clave / restricciones                                              |
|---------------------|------------------------|--------------------------------------------------------------------|
| Campeonato          | `campeonato`           | PK `id_campeonato`; puntos por defecto 3 y 1; fin >= inicio       |
| Equipo              | `equipo`               | PK `id_equipo`; `dni_delegado` FK a persona.dni y UNIQUE; nombre único |
| InscripcionEquipo   | `inscripcion_equipo`   | PK compuesta (id_campeonato, id_equipo); `registrado_por` FK a usuario |

Los nombres de campos del diagrama (camelCase) se guardan en snake_case, como el resto de la base de datos.

Reglas de negocio (`util/ReglasCampeonatoEquipos.java`, sin dependencias de Android):
- Un delegado representa como máximo un equipo.
- El delegado debe ser una persona activa con rol de delegado.
- Un equipo inactivo no se puede inscribir.
- No se puede inscribir dos veces el mismo equipo en el mismo campeonato.
- Un campeonato finalizado no admite inscripciones ni cambios.
- Los nombres de equipo se comparan sin distinguir mayúsculas ni tildes.

Pantallas (solo ADMIN):
- Campeonatos (nueva pestaña inferior): lista, alta, edición y detalle con equipos inscritos.
  Mantener pulsada una inscripción para quitarla.
- Equipos: lista, alta y edición. Se accede desde el icono de la barra superior de Campeonatos.

## Otras correcciones

- Las claves de prueba ya no están escritas en el código fuente. Se generan aleatoriamente.
- Las cuentas de prueba deben cambiar su clave en el primer ingreso.
- Color neutro para estados que no son críticos (ej. "Planificado").
- Formularios de campeonato y equipo centrados en tablets.

- Migración de base de datos NO destructiva (`DbHelper.onUpgrade`). Antes borraba las tablas;
  ahora la versión 1 pasa a la 2 creando solo las tablas nuevas, sin perder datos.
- Diseño para tablets en la lista y los formularios nuevos (`res/layout-sw600dp/`).
- Pruebas unitarias reales (`ReglasCampeonatoEquiposTest`) en lugar de la plantilla `2 + 2`.
- Prueba instrumentada de la base de datos (`androidTest`).

## Cómo probarlo

1. Abrir la carpeta del proyecto en Android Studio.
2. Ejecutar `Build > Make Project`.
3. Pruebas unitarias: `./gradlew testDebugUnitTest`.
4. Pruebas en dispositivo o emulador: `./gradlew connectedDebugAndroidTest`.

Plantillas de jugadores (versión 3 de la base de datos):
- Tabla `plantilla`: jugador, equipo, campeonato y dorsal (opcional, 1 a 99).
- Un jugador solo puede estar en un equipo por campeonato (clave primaria compuesta).
- Solo se puede armar la plantilla de un equipo inscrito en ese campeonato (clave foránea compuesta).
- Quitar una inscripción borra su plantilla en cascada.
- Pantallas: el detalle de un equipo muestra su plantilla; la ficha de un jugador muestra en qué
  equipo jugó en cada campeonato. Tocar un equipo o un jugador navega entre ambas pantallas.



Cuentas iniciales: en una compilación de depuración (ejecutada desde Android Studio) las claves
son fijas para pruebas: admin@club.pe / Admin2026, delegado@club.pe / Delegado2026,
jugador@club.pe / Jugador2026. Cada cuenta debe cambiar su clave al primer ingreso. En compilaciones
de publicación las claves son aleatorias y solo aparecen en Logcat en depuración.
Los datos de prueba están en `res/raw/datos_prueba.sql`. Para cargarlos, desinstala la app y
ejecútala de nuevo: se crean 4 campeonatos (en curso, planificados y finalizado), 5 equipos
(uno inactivo), 6 delegados (uno inactivo), 21 jugadores (uno inactivo) y sus plantillas.
Si ya tienes una base de datos de una versión anterior, la migración solo agrega la tabla
`plantilla`; los datos de prueba no se vuelven a crear.

## Pendiente o limitaciones conocidas

- Los usuarios no se pueden eliminar, solo desactivar.
- La arquitectura usa fragments con DAO directos. Un ViewModel y un repositorio serían el siguiente paso.
- La autorización por rol se aplica en la navegación (la app de ADMIN no muestra estas pantallas
  a otros roles), pero los DAO no la verifican. Lo ideal es validarla también en la capa de datos.
- Las pantallas nuevas se verificaron con pruebas de lógica y de esquema SQL, pero no se
  compilaron con el SDK de Android ni se ejecutaron en un emulador en este entorno.
