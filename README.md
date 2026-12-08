# FinanceTracker

[![CI](https://github.com/hugo044/finance-tracker/actions/workflows/ci.yml/badge.svg)](https://github.com/hugo044/finance-tracker/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![JavaFX 21](https://img.shields.io/badge/JavaFX-21-blue)
[![Licencia: MIT](https://img.shields.io/badge/licencia-MIT-green)](LICENSE)

Aplicación de escritorio para controlar las finanzas personales, hecha como proyecto de **DAM** (Desarrollo de Aplicaciones Multiplataforma) con **Java 21**, **JavaFX 21** (FXML) y **SQLite** mediante JDBC puro.

Funciona sin servidor ni instalación de base de datos: los datos se guardan en un único fichero local.

![Pantalla principal de FinanceTracker](docs/screenshots/main.png)

## Funcionalidad

- Alta y baja de **ingresos y gastos** con fecha, categoría, descripción e importe.
- **Resumen** de ingresos, gastos y balance, filtrable por mes.
- **Gráficos**: gastos por categoría (tarta) e ingresos/gastos por mes (barras).
- **Importar y exportar CSV** (la exportación respeta el mes filtrado). La importación es atómica: si una línea falla no se guarda nada y se indica el número de línea.
- Importes guardados en **céntimos** (enteros) para evitar errores de redondeo con decimales.

En `samples/demo.csv` hay datos de ejemplo para probar la importación.

## Requisitos

- JDK 21
- Maven 3.9+ o el wrapper incluido (`./mvnw` en Linux/macOS, `mvnw.cmd` en Windows)

## Ejecutar

```bash
mvn javafx:run
```

La base de datos se crea en `~/.finance-tracker/finance.db`. Para usar otra ruta, define la variable de entorno `FINANCE_DB`:

```bash
FINANCE_DB=/ruta/mis-datos.db mvn javafx:run
```

## Tests

```bash
mvn verify
```

19 tests con JUnit 5 y AssertJ, sin necesidad de interfaz gráfica:

- `JdbcTransactionDaoTest`: CRUD sobre SQLite en memoria, orden, rangos de fechas, categorías y *rollback* de la inserción por lotes.
- `SummaryServiceTest`: totales, gasto por categoría y agrupación por mes.
- `CsvServiceTest`: ida y vuelta con comas y comillas, cabecera, líneas vacías y errores con número de línea.

## Arquitectura

```
src/main/java/com/financetracker/
├── App.java, Launcher.java     # arranque de JavaFX
├── model/                      # Transaction (record con validación) y TransactionType
├── db/                         # Database: conexión SQLite y esquema
├── dao/                        # TransactionDao (interfaz) + JdbcTransactionDao
├── service/                    # SummaryService (cálculos) y CsvService (import/export)
└── ui/MainController.java      # controlador de main.fxml
src/main/resources/com/financetracker/ui/
├── main.fxml                   # vista
└── styles.css
```

Patrón **DAO** para aislar el acceso a datos, lógica de cálculo en servicios sin dependencias de JavaFX (por eso se prueba sin interfaz) y vista en FXML con un único controlador.

## Regenerar la captura del README

La captura se genera con una herramienta de desarrollo (`src/test/.../ScreenshotTool`) que carga `samples/demo.csv` en una base en memoria y guarda la ventana como PNG:

```bash
mvn -q test-compile dependency:build-classpath -Dmdep.outputFile=target/cp.txt
java -cp "target/classes:target/test-classes:$(cat target/cp.txt)" \
  com.financetracker.tools.ScreenshotTool samples/demo.csv docs/screenshots/main.png
```

(En Windows el separador del classpath es `;` en lugar de `:`.)

## Posibles mejoras

- Edición de movimientos existentes y presupuestos mensuales por categoría.
- Movimientos recurrentes.
- Empaquetado con `jpackage` para distribuir un instalador.
- Migraciones de esquema con Flyway.

## Licencia

[MIT](LICENSE)
