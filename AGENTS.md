# AGENTS.md — Guía de arquitectura y convenciones del proyecto

> Este documento define las reglas de arquitectura, convenciones de código y estándares de calidad acordados por el equipo para el desarrollo y mantenimiento del repositorio.

## Equipo

- Francisco José Vela Ponce
- Alejandro López García

## Proyecto

**Tracker de Candidaturas Laborales**: aplicación Java para hacer seguimiento de candidaturas a ofertas de empleo (ejercicio integrador del 1er trimestre, Acceso a Datos + Desarrollo de Interfaces).

Entrega actual: **v3.0 (Hibernate + JavaFX avanzado + Ollama4j)**. La v1.0 (archivos + CLI) y la v2.0 (JDBC + JavaFX) están cerradas en sus tags `v1.0` y `v2.0`.

## Reglas obligatorias de la v3.0

1. Java 24 o superior, gestionado con Maven.
2. Persistencia en **MySQL con Hibernate**, configurado con `hibernate.cfg.xml` y un único `SessionFactory` (`FabricaSesiones`). **Nada de JDBC directo** (`Connection`, `PreparedStatement`, `ResultSet`): todo pasa por la `Session` de Hibernate.
3. Entidades mapeadas con anotaciones JPA (`@Entity`, `@Table`, `@Id`, `@Column`, `@ManyToOne`, `@OneToMany`...) y getters/setters de Lombok (`@Getter`, `@Setter`, `@NoArgsConstructor`; evitar `@Data` para no incluir las colecciones en `equals` y `toString`). Relaciones: Empresa → Oferta, Oferta → Entrevista, Oferta → Nota y Empresa → Contacto, todas `@OneToMany` con su `@ManyToOne` correspondiente.
4. Las consultas se escriben en **HQL** con parámetros con nombre (`:id`); nunca se concatenan valores directamente.
5. Los repositorios implementan `Repositorio<T, ID>` y usan `getCurrentSession()` sin abrir transacciones; **los servicios** gestionan el ciclo transaccional (`beginTransaction`, `commit` y `rollback` en caso de error).
6. La configuración de la conexión y de Ollama se mantiene **externalizada**: `config.properties` o variables de entorno.
7. Interfaz en **JavaFX**. Todas las vistas se maquetan en **Scene Builder** (`.fxml`); en Java solo se implementan eventos, carga de datos, factorías de celdas, bindings y validaciones de entrada.
8. Los controladores **solo se comunican con los servicios**, nunca directamente con los repositorios ni con Hibernate.
9. Los controladores usan `ObservableList` y *property bindings* para mantener la interfaz sincronizada con el modelo.
10. Integración con Ollama4j mediante `ProveedorModelo` y `GeneradorService`. Las peticiones al modelo nunca se ejecutan en el hilo principal de JavaFX: se emplea `CompletableFuture.supplyAsync` y `Platform.runLater`.
11. Navegación centralizada mediante `NavegadorEscenas` con factoría de controladores (inyección por constructor) y `ContextoApp` para compartir información entre vistas. Todos los controladores implementan `Initializable`.
12. Los errores se comunican al usuario mediante mensajes claros (`Alert` o etiquetas de estado). La aplicación nunca se cierra abruptamente ni enseña trazas de excepción, incluso si el servicio de Ollama no está disponible.

## Modelo de datos

```
EMPRESA    (id, nombre, sector, web, fecha_registro)
OFERTA     (id, id_empresa FK, titulo, descripcion, estado, fecha_postulacion, enlace, salario)
ENTREVISTA (id, id_oferta FK, fecha, tipo, notas, resultado)
NOTA       (id, id_oferta FK, contenido, fecha)
CONTACTO   (id, id_empresa FK, nombre, email, telefono, puesto, fecha_contacto, notas)
```

- Estados de una candidatura: `pendiente`, `entrevista`, `rechazado`, `aceptado` (enum `Estado`), persistidos en minúsculas mediante un `AttributeConverter`.
- Tipos de entrevista: `telefónica`, `técnica`, `presencial`, `online` (enum `TipoEntrevista`).
- Resultados: `pendiente`, `positivo`, `negativo` (enum `ResultadoEntrevista`).
- Fechas tipadas con `LocalDate`, en pantalla como `dd/MM/yyyy`.
- `salario` es opcional: `null` en Java y `NULL` en base de datos, nunca `0`.
- El antiguo campo `notas` de la oferta de la v2.0 se sustituye por la colección relacional de `Nota`.

## Estructura de paquetes

```
src/main/java/es/tracker/
  modelo/          entidades JPA con Lombok, enums, conversores y records de estadísticas
  config/          ConfiguracionBD, ConfiguracionIa, FabricaSesiones
  repositorio/     Repositorio<T, ID>, un repositorio Hibernate por entidad y lector CSV
  servicio/        un servicio por entidad y EstadisticasService (validaciones y transacciones)
  ia/              ProveedorModelo, ProveedorModeloOllama y GeneradorService
  ui/              AppTracker, Launcher, Servicios, Dialogos, Formatos
  ui/comun/        NavegadorEscenas y ContextoApp
  ui/controlador/  un controlador por pantalla
```

## Calidad del código

- Código limpio, modularizado por paquetes, sin código muerto ni trazas de depuración.
- Nomenclatura de clases, métodos y variables en **español**.
- **Javadoc** en clases y métodos públicos con descripciones claras y concisas. **Evitar comentarios innecesarios dentro de los métodos.**
- Sin duplicación de lógica entre capas.
- `PersistenciaException` envuelve las excepciones de Hibernate para desacoplar la capa de presentación.

## Pruebas

- JUnit 5 y Mockito para pruebas unitarias de servicios (mockeando repositorios y `SessionFactory`).
- Pruebas de integración de servicios y repositorios con **H2 en memoria** en modo MySQL (`create-drop`). Nunca ejecutar tests contra la base de datos de producción/desarrollo.
- El generador de IA se testea de forma aislada simulando `ProveedorModelo`.

## Control de versiones

- Repositorio único en GitHub con ambos miembros como colaboradores.
- Commits atómicos y frecuentes por funcionalidad completada, con mensajes descriptivos en español.
- Cada miembro realiza sus commits desde su propia cuenta sin reescribir el historial.
- Cada entrega estable se etiqueta en `main` (`v1.0`, `v2.0`, `v3.0`).

## Flujo de trabajo y asistencia

- Cualquier asistente o herramienta de apoyo utilizada durante el desarrollo debe ajustarse estrictamente a las convenciones descritas en este documento.
- Toda modificación propuesta debe ser revisada, comprendida y validada por ambos miembros antes de integrarse en el repositorio.
- Las decisiones arquitectónicas relevantes se documentan en `planning.md`.