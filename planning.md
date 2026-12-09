# planning.md — Planificación del proyecto

**Proyecto:** Tracker de Candidaturas Laborales
**Equipo:** Francisco José Vela Ponce y Alejandro López García

---

# Entrega v3.0 (Hibernate + JavaFX avanzado + Ollama4j)

## 1. Decisiones de diseño

- [x] **Estilo de clase:** seguimos la estructura de los proyectos vistos en clase (`HelloHibernateG1`, `HelloIA`, `HelloIAFx` e `InventarioAppG1`). Para la IA usamos **Ollama4j**, tal y como pide el enunciado, manteniendo el mismo patrón de diseño.
- [x] **Configuración de Hibernate:** `hibernate.cfg.xml` y un único `SessionFactory` (`FabricaSesiones`). La URL, el usuario y la contraseña se externalizan en `config.properties` o variables de entorno para conservar la configuración de la v2.0. Versión: Hibernate ORM 7.4.13.Final.
- [x] **Tablas:** `hbm2ddl.auto=update` para que Hibernate cree `nota` y `contacto` sin perder datos existentes. Se elimina `schema.sql`.
- [x] **Entidades:** los records de la v2.0 pasan a ser clases con `@Entity` y Lombok (`@Getter`, `@Setter`, `@NoArgsConstructor`). Evitamos `@Data` para no incluir las listas de relaciones en `equals`, `hashCode` y `toString` (previniendo recursión infinita y `LazyInitializationException`); `equals` se basa en el `id`.
- [x] **Repositorios:** interfaz genérica `Repositorio<T, ID>` y un repositorio por entidad usando `getCurrentSession()`. La lógica común (`find`, `persist`/`merge`, `remove`) se centraliza en `RepositorioHibernate`.
- [x] **Transacciones:** gestionadas en la capa de servicio (`beginTransaction`, `commit`, `rollback`), encapsuladas en `Transacciones.ejecutar` para evitar código repetitivo.
- [x] **Validaciones:** trasladadas a los servicios (anteriormente estaban en los constructores de los records).
- [x] **Relaciones:** las cuatro relaciones `@OneToMany` del enunciado con `mappedBy` y su correspondiente `@ManyToOne`. Las `@ManyToOne` son `EAGER` y las colecciones `LAZY` (resueltas con `JOIN FETCH` en las consultas necesarias).
- [x] **Borrados:** configurados con `cascade`. Eliminar una candidatura borra sus entrevistas y notas; eliminar una empresa borra sus contactos y candidaturas (manteniendo el aviso previo al usuario).
- [x] **Edición de candidaturas y empresas:** el servicio recupera la entidad con `find` y actualiza sus campos mediante setters. Evitamos `merge` directo porque el objeto procedente de la vista no contiene las colecciones y `orphanRemoval` eliminaría notas y entrevistas asociadas.
- [x] **Estados en la base de datos:** `AttributeConverter` para persistirlos en minúsculas (`pendiente`...), manteniendo compatibilidad con la v2.0 y el CSV.
- [x] **Notas:** nueva entidad `Nota` (contenido y fecha). Al importar el CSV, la columna `notas` se transforma en una nota asociada a la candidatura. Su gestión se traslada a la vista de detalle.
- [x] **Contactos:** nombre, empresa, puesto, email, teléfono, fecha de contacto y notas, con validación de formato en email y teléfono opcionales.
- [x] **Consultas:** HQL con parámetros con nombre. El filtrado dinámico de candidaturas se construye concatenando cláusulas HQL seguras.
- [x] **Estadísticas:** consultas HQL con `GROUP BY` y `COUNT`. Los porcentajes por estado y la tasa de éxito se calculan en `EstadisticasService`.
- [x] **Asistente IA:** `ProveedorModelo`, `ProveedorModeloOllama` con Ollama4j 1.1.6 (modelo `llama3.2` configurable) y `GeneradorService`. El prompt estructura la carta de presentación (saludo, perfil, motivación y solicitud de entrevista) nutriéndose de los datos de la candidatura, entrevistas, notas y contactos, con instrucción explícita de no inventar información.
- [x] **Interfaz:** `NavegadorEscenas` con factoría de controladores e inyección por constructor, `ContextoApp` para compartir estado entre vistas y controladores con `Initializable`. Las vistas se organizan en `views/`. Se amplía el menú lateral con Contactos y Estadísticas, `TabPane` en estadísticas, `TitledPane` de notas en el detalle y diálogo asíncrono para el asistente IA mediante `CompletableFuture`.
- [x] **module-info:** prescindimos de él para evitar conflictos de reflexión y apertura de paquetes con Hibernate, Lombok y dependencias automáticas, manteniendo la configuración funcional de la v2.0.
- [x] **Tests:** Mockito para servicios (mockeando `SessionFactory`), tests de integración de servicios + repositorios con H2 en memoria (`create-drop`), y pruebas unitarias del generador de IA simulando `ProveedorModelo`.

## 2. Plan de trabajo

### 2.1 Acceso a Datos

- [x] Dependencias de Hibernate, Lombok y Ollama4j, `hibernate.cfg.xml` y `FabricaSesiones`
- [x] Entidades `Empresa`, `Oferta` y `Entrevista` con anotaciones JPA, Lombok y conversores de enums
- [x] Entidades `Nota` y `Contacto` con sus relaciones
- [x] `Repositorio<T, ID>` y `RepositorioHibernate`
- [x] Repositorios de empresas y candidaturas (HQL, filtros y actualizaciones)
- [x] Repositorios de entrevistas, notas y contactos
- [x] Servicios con control transaccional y validaciones; adaptación de importación CSV
- [x] Estadísticas con HQL y `EstadisticasService`
- [x] `ProveedorModelo`, `ProveedorModeloOllama` y `GeneradorService`
- [x] Batería de tests unitarios y de integración

### 2.2 Desarrollo de Interfaces

- [x] `NavegadorEscenas`, `ContextoApp` y controladores con `Initializable`
- [x] Actualización del menú lateral con Contactos y Estadísticas
- [x] Panel de estadísticas con tarjetas resumen, `TabPane` y `BarChart`
- [x] Pantalla de gestión de contactos (tabla con filtro + formulario)
- [x] Sección de notas en el detalle de candidatura y visualización de contactos de empresa
- [x] Diálogo del asistente IA con ejecución en segundo plano
- [x] Ajustes de estilos en `tracker.css` (pestañas, gráficos, foco y accesibilidad)
- [ ] Revisión visual de los nuevos FXML en Scene Builder
- [ ] Pruebas cruzadas entre los dos miembros del equipo

## 3. Reparto de tareas

| Tarea | Francisco José | Alejandro |
|---|---|---|
| Hibernate: dependencias, `hibernate.cfg.xml` y `FabricaSesiones` | ✔ | |
| Entidades `Empresa`, `Oferta` y `Entrevista` y conversores | ✔ | |
| Entidades `Nota` y `Contacto` | | ✔ |
| `Repositorio<T, ID>`, repositorios de empresas y candidaturas | ✔ | |
| Repositorios de entrevistas, notas y contactos | | ✔ |
| `Transacciones`, `OfertaService` y `EmpresaService` | ✔ | |
| `EntrevistaService`, `NotaService`, `ContactoService` y sus tests | | ✔ |
| Estadísticas (repositorio, servicio y tests) | ✔ | |
| Tests de integración de servicios con H2 | ✔ | |
| Asistente IA con Ollama4j, tests y diálogo en interfaz | | ✔ |
| `NavegadorEscenas`, `ContextoApp`, arranque y pantallas de candidaturas y empresas | ✔ | |
| Pantallas de entrevistas y contactos | | ✔ |
| Panel de estadísticas y notas en el detalle | ✔ | |
| Estilos, accesibilidad y README | ✔ | |
| `AGENTS.md` y `planning.md` | | ✔ |
| Vídeo de demostración | ✔ | ✔ |

## 4. Registro de consultas y apoyo técnico

| Fecha | Quién | Recurso / Herramienta | Consulta realizada | Resultado / aplicación en el proyecto |
|---|---|---|---|---|
| 09/12/2026 | Francisco José | Documentación Hibernate / Asistente IA | «¿Cómo evitar `LazyInitializationException` y recursión infinita al usar Lombok en entidades JPA con relaciones `@OneToMany`?» | Se sustituyó `@Data` por `@Getter`, `@Setter` y `@NoArgsConstructor`, implementando `equals` y `hashCode` únicamente con el campo `id`. |
| 09/12/2026 | Alejandro | Documentación Ollama4j / Asistente IA | «Ejemplo de petición asíncrona en JavaFX con `CompletableFuture` para consumir la API local de Ollama4j sin bloquear la interfaz» | Implementación de `ProveedorModeloOllama` y llamada mediante `CompletableFuture.supplyAsync` + `Platform.runLater` en el controlador del asistente. |

## 5. Checklist de entrega v3.0

- [ ] `mvn test` pasa en verde
- [ ] La aplicación arranca con MySQL en Docker e importa `candidaturas.csv`
- [ ] Probado: contactos, notas, estadísticas (las tres pestañas) y asistente IA con Ollama arrancado y apagado
- [ ] Tag `v3.0` en `main`
- [ ] Vídeo de 5 a 10 minutos con ambos mostrando la aplicación funcionando
- [x] README con la v3.0 y tabla de contribuciones
- [x] `AGENTS.md` y `planning.md` actualizados

---

# Entrega v2.0 (JDBC + JavaFX)

## 1. Decisiones de diseño

- [x] **Base de datos:** MySQL 8.4 en Docker (`docker/docker-compose.yml`), expuesto en el puerto 3307 para evitar conflictos locales.
- [x] **Creación de tablas:** ejecución automática de `schema.sql` al iniciar con `CREATE TABLE IF NOT EXISTS` para preservar datos.
- [x] **Configuración:** archivo `config.properties` en la raíz del proyecto; prioridad para variables de entorno (`TRACKER_DB_URL`, `TRACKER_DB_USER`, `TRACKER_DB_PASSWORD`).
- [x] **Conexiones:** gestión por operación mediante `try-with-resources` en `FabricaConexiones`.
- [x] **Excepciones:** `PersistenciaException` encapsula las `SQLException` con mensajes amigables.
- [x] **Modelo:** records inmutables con validación en constructor. `Oferta` contiene la referencia completa a `Empresa`.
- [x] **Salario:** campo opcional (`NULL` en BD, `null` en Java) para diferenciar ausencia de dato frente a 0.
- [x] **Filtros:** combinación dinámica mediante `AND` en SQL, buscando coincidencias tanto en título como en nombre de empresa.
- [x] **Borrados:** eliminación en cascada controlada por transacción y confirmación previa indicando el número de registros afectados.
- [x] **Importación CSV:** omisión y reporte de líneas erróneas; inserción atómica de registros válidos en una única transacción, creando empresas inexistentes bajo el sector «Sin especificar».
- [x] **Validaciones:** reglas de integridad en el modelo y reglas de negocio en servicios (fechas no futuras, formato URL `http://`/`https://` y unicidad de empresas).
- [x] **Interfaz:** menú lateral basado en el prototipo de Figma y carga de vistas mediante `FXMLLoader` con inyección de servicios por constructor.
- [x] **Cambio de estado (HU-12):** `ComboBox` personalizado con indicadores de color integrado en la tabla.
- [x] **Entrevistas en detalle (HU-11):** `TitledPane` desplegable con tabla asociada y diálogo modal para alta/edición.
- [x] **Estilos:** hoja única `tracker.css` siguiendo el manual de estilo definido.
- [x] **Tests:** Mockito para capa de servicio y H2 en modo MySQL para repositorios JDBC.
- [x] **Flujo de Git:** commits directos a `main`, cada miembro desde su cuenta personal.

## 2. Plan de trabajo

### 2.1 Acceso a Datos

- [x] Configuración de Maven (JavaFX, MySQL, Mockito y H2)
- [x] `docker-compose.yml` para levantar MySQL
- [x] `schema.sql` con tablas, claves ajenas y restricciones
- [x] Carga externalizada de configuración e inicialización de esquema
- [x] Modelo de dominio: `Empresa`, `Oferta` con empresa, salario y descripción, `FiltroOferta`
- [x] Repositorio JDBC de empresas (con número de candidaturas por empresa)
- [x] Repositorio JDBC de candidaturas con filtros y cambio rápido de estado
- [x] Modelo y repositorio JDBC de entrevistas (consultas `JOIN` a tres tablas)
- [x] Control transaccional en borrados en cascada
- [x] Importación transaccional desde CSV
- [x] Capa de servicios con validaciones de negocio
- [x] Tests con Mockito y H2

### 2.2 Desarrollo de Interfaces

- [x] Clase principal JavaFX, `Launcher` y estructura de navegación lateral
- [x] Hoja de estilos `tracker.css`
- [x] Vista principal de candidaturas con filtros, ordenación y botones de acción
- [x] Selector de estado integrado en tabla
- [x] Vista de detalle de candidatura con datos de empresa y entrevistas
- [x] Formulario de creación y edición de candidaturas
- [x] Vista de gestión de empresas (tabla + formulario)
- [x] Vista de gestión de entrevistas y diálogo modal desde detalle
- [ ] Ajuste fino de layouts FXML en Scene Builder
- [ ] Validación conjunta de flujos de usuario

## 3. Reparto de tareas

| Tarea | Francisco José | Alejandro |
|---|---|---|
| Proyecto, Docker, esquema SQL y configuración | ✔ | |
| Empresas y candidaturas: modelo, repositorio JDBC y tests | ✔ | |
| Entrevistas: modelo, repositorio JDBC y tests | | ✔ |
| Importación del CSV a la base de datos | | ✔ |
| `OfertaService` y tests | ✔ | |
| `EmpresaService`, `EntrevistaService` y tests | | ✔ |
| Arranque, navegación y hoja de estilos | ✔ | |
| Pantallas de candidaturas (listado, detalle y formulario) | ✔ | |
| Pantallas de empresas y entrevistas, panel y diálogo de entrevistas del detalle | | ✔ |
| README | ✔ | |
| `AGENTS.md` y `planning.md` | | ✔ |
| Vídeo de demostración | ✔ | ✔ |

## 4. Registro de consultas y apoyo técnico

| Fecha | Quién | Recurso / Herramienta | Consulta realizada | Resultado / aplicación en el proyecto |
|---|---|---|---|---|
| 26/11/2026 | Francisco José | StackOverflow / Asistente IA | «¿Cómo inyectar servicios por constructor en controladores de JavaFX usando `FXMLLoader`?» | Uso de `loader.setControllerFactory(...)` en la clase de navegación para desacoplar controladores y servicios. |
| 26/11/2026 | Alejandro | Documentación JDBC / Asistente IA | «Ejemplo de rollback manual en JDBC al importar múltiples líneas desde un CSV en una sola transacción» | Implementación del bloque `conn.setAutoCommit(false)` con `commit()` al finalizar y `rollback()` en el bloque `catch` dentro de la importación. |

## 5. Checklist de entrega v2.0

- [ ] `mvn test` pasa en verde
- [ ] La aplicación arranca con MySQL en Docker e importa `candidaturas.csv`
- [ ] Probadas todas las pantallas: listado, filtros, cambio de estado, detalle, formularios, empresas y entrevistas
- [ ] Tag `v2.0` en `main`
- [ ] Vídeo de 5 a 10 minutos con ambos mostrando la aplicación funcionando
- [x] README con tecnologías, instrucciones de ejecución de cada versión y tabla de contribuciones
- [x] `schema.sql` y configuración externalizada
- [x] `AGENTS.md` y `planning.md` actualizados

---

# Entrega v1.0 (Archivos + CLI + Diseño)

## 1. Decisiones de diseño

- [x] **Fecha en `-añadir`:** `--fecha` es opcional; si no se indica, se usa la fecha actual del sistema.
- [x] **Campos opcionales en `-añadir`:** soporte para `--enlace` y `--notas`.
- [x] **Identificadores:** el nuevo ID es el mayor existente + 1.
- [x] **Importación:** las candidaturas importadas se añaden al final con IDs nuevos, omitiendo y notificando líneas inválidas.
- [x] **Filtros de `-listar`:** búsqueda insensible a mayúsculas; coincidencia parcial en `--empresa` y combinación lógica `AND` si se dan ambos filtros.
- [x] **Escape de delimitadores:** reemplazo de `;` por `,` en textos de entrada para proteger la estructura del CSV.
- [x] **Parseo de CLI:** procesamiento manual de `String[] args` sin dependencias externas.
- [x] **Integridad del CSV:** validación previa de lectura para evitar sobrescrituras destructivas ante archivos corruptos.
- [x] **Compatibilidad de caracteres:** soporte tanto para `-añadir` como `-anadir` por codificación de consola en Windows.
- [x] **Documentación:** Javadoc en clases y métodos públicos.
- [x] **Flujo de Git:** trabajo colaborativo sobre `main` con cuentas individuales.

## 2. Reparto de tareas

| Tarea | Francisco José | Alejandro |
|---|---|---|
| Modelo + repositorio CSV + tests | ✔ | |
| Servicio + CLI + tests | | ✔ |
| Pantallas de Figma | ✔ | ✔ |
| Manual de estilo | ✔ | ✔ |
| README y CSV de prueba | ✔ | ✔ |
| Vídeo de demostración | ✔ | ✔ |

## 3. Registro de consultas y apoyo técnico

| Fecha | Quién | Recurso / Herramienta | Consulta realizada | Resultado / aplicación en el proyecto |
|---|---|---|---|---|
| 28/10/2026 | Alejandro | Asistente IA | «Genera un archivo CSV de prueba con 15 candidaturas laborales separadas por punto y coma (`id;titulo;empresa;estado;fechaPostulacion;enlace;notas`), fechas `dd/MM/yyyy` de los últimos 3 meses y al menos 3 ofertas por cada estado (`pendiente`, `entrevista`, `rechazado`, `aceptado`).» | Creación del fichero inicial `candidaturas.csv` para las pruebas de carga y filtrado en la CLI. |
| 29/10/2026 | Francisco José | Documentación Maven | «Configuración de `maven-assembly-plugin` o `maven-shade-plugin` para generar un JAR ejecutable con dependencias» | Ajuste del `pom.xml` para empaquetar y ejecutar la aplicación desde consola con `java -jar`. |