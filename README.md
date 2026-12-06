# SIHC-PIURA — Sistema de Soporte a la Decisión Hidro-Climática y Alerta Temprana

**Autor:** Ricardo Pingo (`@author RJp`)  
**Institución:** Universidad Nacional de Piura (UNP)  
**Tecnología:** Java 21+ (Swing + Java 2D, Java puro y **cero uso de `java.util`**)

---

## Propósito del Proyecto

**SIHC-PIURA** es una plataforma de escritorio de soporte a la decisión pública y defensa civil orientada al monitoreo pluvial, modelamiento de cuencas y alerta temprana de inundaciones y huaicos en los **65 distritos de la Región Piura**. Combina telemetría meteorológica en vivo, series climáticas históricas reales (2007–2026), un motor hidro-climático evolutivo día a día y cartografía satelital interactiva de tres niveles sin depender de librerías ni colecciones estándar externas.

---

## Estructuras de Datos Implementadas desde Cero (Sin `java.util`)

El núcleo estructural del sistema (`src/main/java/pe/unp/sihcpiura/estructuras/`) implementa cinco estructuras de datos enlazadas e indexadas propias sin importar ninguna clase de `java.util`:

1. **`ArbolJerarquicoPiura` + `NodoArbolTerritorial`**  
   Árbol general con representación *primer hijo / siguiente hermano* que organiza las **74 entidades territoriales** de la región (**1 Región → 8 Provincias → 65 Distritos**). Soporta propagación descendente en **preorden** de condiciones regionales y consolidación ascendente en **postorden** de población, precipitación, caudal y nivel de alerta máxima.
2. **`TablaHashNodos`**  
   Tabla hash con encadenamiento separado (*separate chaining*) sobre arreglo de cubetas para resolución en tiempo constante **`O(1)` promedio** por código **UBIGEO** o nombre territorial normalizado.
3. **`ListaSerieClimatica` y `ListaEvolucionDiaria`**  
   Listas doblemente/simplemente enlazadas personalizadas:
   - `ListaSerieClimatica`: almacena los **15,600 registros mensuales históricos (2007–2026)** y calcula estadística climática (`media`, desviación estándar `σ`, percentiles `P90` y `P95`, e intervalo de confianza `IC95`).
   - `ListaEvolucionDiaria`: modela cronológicamente las instantáneas diarias (`Día 1..30` o `Día 1..90`) producidas por el simulador evolutivo.
4. **`ColaPrioridadEmergencias`**  
   Cola de prioridad implementada sobre un **montículo binario máximo (*max-heap*)** dinámico que ordena los distritos según severidad COER (`Rojo`, `Naranja`, `Amarillo`, `Verde`), índice de riesgo compuesto (`0–100`) y probabilidad de huaico.
5. **`PilaEscenariosSimulados`**  
   Pila **LIFO** enlazada que registra el historial de escenarios ejecutados y permite deshacer hacia la configuración anterior restaurando el árbol territorial y las cuencas.

---

## Las 10 Variables Hidro-Climáticas del Modelo

Cada observación o estado simulado (`RegistroHidroClimatico`) integra 10 dimensiones físicas:

1. **Oceánica:** Temperatura Superficial del Mar (`TSM` frente a Paita, °C) y anomalía térmica **ICEN Niño 1+2** (°C).
2. **Termodinámica:** Humedad relativa superficial (%) y columna de agua precipitable (mm).
3. **Barométrica:** Presión atmosférica superficial (hPa).
4. **Convectiva:** Temperatura del aire (°C) y Energía Potencial Convectiva Disponible (`CAPE`, J/kg).
5. **Viento Dinámico:** Convergencia horizontal de viento (m/s) y dirección azimutal (°).
6. **Sinóptica:** Latitud media de la Zona de Convergencia Intertropical (`ZCIT`, °).
7. **Humedad Andina:** Índice de trasvase amazónico hacia la vertiente del Pacífico.
8. **Orografía Local:** Factor orográfico por zona geográfica (`Litoral Costero`, `Planicie Desértica`, `Valle Bajo de Cuenca`, `Piedemonte / Valle Alto`, `Sierra Andina`).
9. **Geotecnia de Suelo:** Índice de saturación antecedente del suelo (`API`, %).
10. **Hidrológica:** Precipitación pluvial diaria/acumulada (mm) y caudal de cuenca / quebradas (m³/s).

---

## Fuentes de Datos Reales Integradas

- **INEI:** Catálogo oficial jerárquico de 74 jurisdicciones de Piura y polígonos vectoriales (`src/main/resources/mapas/poligonos_piura_inei.txt`).
- **Esri World Imagery / World Hillshade:** 9 mapas satelitales con relieve en relación de aspecto `4:3` (`1000 × 750 px`, región completa y 8 provincias) en `src/main/resources/mapas/`.
- **Open-Meteo Forecast & Marine API:** Telemetría meteorológica en vivo por coordenadas para los **65 distritos individuales** (`current=...`, sin mezclar pronósticos diarios acumulados) y **TSM marina** en Paita (`ClienteTelemetriaOpenMeteo`).
- **IGP (ICEN — Índice Costero El Niño):** Series históricas calibradas en `datos/series_historicas_piura.csv` (**15,600 registros**, 2007–2026) y escenarios históricos reales (incluyendo **Niño Costero 2017** y **Ciclón Yaku 2023**).

---

## Guía Rápida de Uso

1. **Modo de Operación (Panel Izquierdo):**
   - **Clima de Hoy (En Vivo):** Consulta en tiempo real la precipitación instantánea observada en los 65 distritos y la TSM frente a Paita mediante Open-Meteo (con respaldo offline seguro si no hay conexión).
   - **Simulador Día a Día:** Permite elegir tres modos temporales — **Fecha Exacta de Inicio** (30 días), **Mes Completo** (30 días) o **Estación Completa** (90 días) — y ajustar TSM, humedad, viento y saturación inicial del suelo para el Día 1. Al iniciar la reproducción, los controles reflejan automáticamente la evolución atmosférica diaria y se puede saltar a cualquier día desde la barra temporal o los controles de día.
2. **Explorador Satelital en 3 Niveles (Centro Superior):**
   - **Nivel 1 (Región Piura):** Vista de las 8 provincias sobre imagen satelital y relieve con resumen pluvial.
   - **Nivel 2 (Provincial):** Clic en una provincia para explorar individualmente cada uno de sus distritos y límites INEI.
   - **Nivel 3 (Escena Local 3D + Cilindro Volumétrico):** Clic en un distrito para observar la acumulación hídrica en perspectiva 3D sobre el plano del suelo y el **Cilindro Volumétrico de 4 escalas** (`1,000 L` a `1,000,000 L`) con deslizador continuo de duración de tormenta (**15 min a 12 h**).
3. **Paneles de Decisión (Fila Inferior):**
   - **Diagnóstico del Territorio Seleccionado:** Severidad COER, fenómeno dominante y protocolo recomendado.
   - **Estado de Ríos y Represas de Piura:** Caudales en **Río Piura**, **Río Chira** y almacenamiento en embalses **Poechos** y **San Lorenzo**.
   - **Alertas Activas por Distrito:** Cola de prioridades ordenada de mayor a menor riesgo.

---

## Instalación Rápida en Windows (Sin saber programar)

**No necesita instalar Java ni programas adicionales.** Puede instalar **SIHC-PIURA** o usarlo directamente desde una memoria USB en **3 pasos simples**:

### Opción A — Instalador tradicional (Recomendado)
1. Ingrese a la sección **[Releases](https://github.com/rjosuep-coder/SIHC-PIURA_Sistema-de-Soporte-a-la-Decision-Hidro-Climatica-y-Alerta-Temprana/releases)** de este repositorio y descargue el archivo **`SIHC-PIURA-1.0.0-Setup.exe`**.
2. Haga **doble clic** sobre el archivo descargado y siga el asistente en español (**Siguiente → Instalar**).
   *(Si Windows Defender SmartScreen muestra un aviso de aplicación desconocida por tratarse de un proyecto académico universitario sin firma comercial, haga clic en **"Más información"** y luego en **"Ejecutar de todas formas"**).*
3. Al finalizar, abra **SIHC-PIURA** desde el acceso directo creado en su **Escritorio** o desde el **Menú Inicio** de Windows.

### Opción B — Versión Portable (Para USB o usar sin instalar)
1. Descargue el paquete ZIP de la versión portable **`SIHC-PIURA`** desde **[Releases](https://github.com/rjosuep-coder/SIHC-PIURA_Sistema-de-Soporte-a-la-Decision-Hidro-Climatica-y-Alerta-Temprana/releases)**.
2. Haga clic derecho → **Extraer todo...** en la carpeta de su computadora o memoria USB.
3. Abra la carpeta extraída y haga **doble clic en `SIHC-PIURA.exe`**.

---

## Para Desarrolladores (Código Fuente)

<details>
<summary>Ver instrucciones técnicas para desarrolladores y compilación desde el código fuente</summary>

### Requisitos
- **Java Development Kit (JDK) 21 o superior** (verificado con Eclipse Adoptium JDK 25).
- **Inno Setup 6** (opcional, requerido únicamente para generar `SIHC-PIURA-1.0.0-Setup.exe` con `generar_exe.bat`).

### Ejecución rápida desde el repositorio (`ejecutar.bat`)
```bat
ejecutar.bat
```

Para comprobar los renderizados de los 3 niveles sin abrir la ventana interactiva:

```bat
ejecutar.bat --prueba-headless
```

### Generar distribuciones nativas (`generar_exe.bat`)
Compila el proyecto, empaqueta `target\SIHC-PIURA.jar` y genera en `dist\` tanto la versión portable (`dist\SIHC-PIURA\SIHC-PIURA.exe` mediante `jpackage`) como el instalador tradicional (`dist\SIHC-PIURA-1.0.0-Setup.exe` mediante Inno Setup usando [`instalador_sihc_piura.iss`](instalador_sihc_piura.iss)):

```bat
generar_exe.bat
```

Verificación rápida de recursos embebidos en el ejecutable portable desde cualquier directorio:

```bat
dist\SIHC-PIURA\SIHC-PIURA.exe --verificar-ui
```

### Compilación manual con `javac` o Maven
```powershell
New-Item -ItemType Directory -Force target\classes | Out-Null
$fuentes = Get-ChildItem -Recurse -Path src\main\java -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -Xlint:all -Werror -d target\classes $fuentes
Copy-Item -Recurse -Force src\main\resources\* target\classes\
java "-Dfile.encoding=UTF-8" "-Dstdout.encoding=UTF-8" -cp target\classes pe.unp.sihcpiura.AplicacionSIHCPiura
```

Con Maven (empaquetado JAR sin dependencias externas):
```powershell
mvn clean package
java "-Dfile.encoding=UTF-8" -jar target\sihc-piura-1.0.0.jar
```

### Suites de Verificación Incluidas
Tras compilar en `target\classes`, pueden ejecutarse secuencialmente:
- `pe.unp.sihcpiura.PruebaFase1Nucleo`
- `pe.unp.sihcpiura.PruebaFase2DatosReales`
- `pe.unp.sihcpiura.PruebaFase3MotorPrediccion`
- `pe.unp.sihcpiura.PruebaFase4InterfazGrafica`
- `pe.unp.sihcpiura.PruebaFase5ACartografiaYCalibracion`
- `pe.unp.sihcpiura.PruebaFase6AMotorDiarioYMapas43`
- `pe.unp.sihcpiura.PruebaFase6BInterfazLimpia`

</details>
