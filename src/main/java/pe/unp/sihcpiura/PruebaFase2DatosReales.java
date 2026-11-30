package pe.unp.sihcpiura;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

import pe.unp.sihcpiura.datos.CatalogoEscenariosReales;
import pe.unp.sihcpiura.datos.CatalogoGeograficoPiura;
import pe.unp.sihcpiura.datos.ClienteTelemetriaOpenMeteo;
import pe.unp.sihcpiura.datos.GeneradorSeriesHistoricasPiura;
import pe.unp.sihcpiura.datos.GestorArchivosCsvPiura;
import pe.unp.sihcpiura.estructuras.ArbolJerarquicoPiura;
import pe.unp.sihcpiura.estructuras.ListaSerieClimatica;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.estructuras.TablaHashNodos;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.EscenarioSimulacion;
import pe.unp.sihcpiura.modelo.EstadisticaClimaticaNodo;
import pe.unp.sihcpiura.modelo.NivelJerarquia;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;

/**
 * Banco de pruebas integral de la Fase 2 del proyecto SIHC-PIURA:
 * verifica el catálogo oficial INEI de 74 nodos (1 Región, 8 Provincias, 65 Distritos),
 * la generación de 15,600 registros históricos de 20 años (2007-2026),
 * la persistencia e importación CSV UTF-8 y el analizador JSON + cliente Open-Meteo.
 *
 * @author RJp
 */
public class PruebaFase2DatosReales {

    private static final String RUTA_CSV_HISTORICO = "datos/series_historicas_piura.csv";
    private static final String RUTA_CSV_MUESTRA_ESTACION = "datos/muestra_estacion_importacion.csv";

    /**
     * Punto de entrada de la verificación integral de la Fase 2.
     *
     * @param args argumentos de línea de comandos (no utilizados).
     */
    public static void main(String[] args) {
        System.out.println("===================================================================================");
        System.out.println("  SIHC-PIURA | VERIFICACIÓN FASE 2: CATÁLOGO INEI (74 NODOS), 15,600 REGISTROS");
        System.out.println("===================================================================================");

        // 1. Construir árbol oficial completo y tabla hash
        TablaHashNodos tablaHash = CatalogoGeograficoPiura.crearTablaHashOptima();
        ArbolJerarquicoPiura arbol = CatalogoGeograficoPiura.construirArbolCompleto(tablaHash);

        int totalNodos = arbol.contarTotalNodos();
        int totalProvincias = arbol.contarPorNivel(NivelJerarquia.PROVINCIA);
        int totalDistritos = arbol.contarPorNivel(NivelJerarquia.DISTRITO);
        int poblacionRegional = arbol.getRaiz().getEntidad().getPoblacionEstimada();

        verificar(totalNodos == 74, "El árbol oficial debe tener 74 nodos, encontrados: " + totalNodos);
        verificar(totalProvincias == 8, "Deben existir 8 provincias oficiales, encontradas: " + totalProvincias);
        verificar(totalDistritos == 65, "Deben existir 65 distritos oficiales, encontrados: " + totalDistritos);
        verificar(poblacionRegional > 1500000, "La población agregada regional debe superar 1.5M.");

        // Verificar que los 74 UBIGEO están indexados en TablaHashNodos y las desambiguaciones funcionan
        NodoArbolTerritorial[] todosNodos = arbol.obtenerTodosLosNodosArreglo();
        for (int i = 0; i < todosNodos.length; i++) {
            String ubigeo = todosNodos[i].getEntidad().getCodigoUbigeo();
            verificar(tablaHash.buscar(ubigeo) == todosNodos[i],
                    "UBIGEO no indexado correctamente en TablaHashNodos: " + ubigeo);
        }
        verificar(tablaHash.buscar("Salitral").getEntidad().getCodigoUbigeo().equals("200406"),
                "Desambiguación fallida para 'Salitral' (Morropón 200406).");
        verificar(tablaHash.buscar("Salitral (Sullana)").getEntidad().getCodigoUbigeo().equals("200608"),
                "Desambiguación fallida para 'Salitral (Sullana)' (200608).");
        verificar(tablaHash.buscar("Provincia Piura").getEntidad().getCodigoUbigeo().equals("200100"),
                "Búsqueda de provincia Piura fallida.");
        verificar(tablaHash.buscar("Piura").getEntidad().getCodigoUbigeo().equals("200101"),
                "Búsqueda de distrito capital Piura fallida.");

        System.out.println("\n[1] Catálogo Geográfico INEI Piura:");
        System.out.println("  - Nodos totales: " + totalNodos + " (1 Región + " + totalProvincias
                + " Provincias + " + totalDistritos + " Distritos)");
        System.out.println("  - Población regional agregada: " + poblacionRegional + " habitantes");
        System.out.println("  - TablaHashNodos: claves=" + tablaHash.getCantidadElementos()
                + ", capacidad=" + tablaHash.getCapacidad()
                + ", colisiones=" + tablaHash.getTotalColisiones()
                + ", factorCarga=" + redondear(tablaHash.calcularFactorCarga()));

        // 2. Poblar serie histórica de 20 años (2007-2026 = 240 meses x 65 distritos = 15,600 registros)
        int totalGenerados = GeneradorSeriesHistoricasPiura.poblarSeries20Anios(arbol);
        verificar(totalGenerados == 15600,
                "Se esperaban 15,600 registros históricos, generados: " + totalGenerados);
        verificar(arbol.contarTotalRegistrosHistoricos() == 15600,
                "El conteo total de registros del árbol debe ser exactamente 15,600.");

        String[] ubigeosRepresentativos = {
            "200501", // Paita (Litoral)
            "200101", // Piura (Valle Bajo)
            "200105", // Catacaos (Valle Bajo)
            "200401", // Chulucanas (Piedemonte)
            "200114", // Tambogrande (Piedemonte)
            "200302", // Canchaque (Sierra Andina)
            "200201", // Ayabaca (Sierra Andina)
            "200301", // Huancabamba (Sierra Andina)
            "200706", // Máncora (Litoral Norte)
            "200801"  // Sechura (Litoral Sur)
        };

        System.out.println("\n[2] Estadísticas de Series Históricas (2007-2026 | 15,600 registros):");
        for (int i = 0; i < ubigeosRepresentativos.length; i++) {
            EntidadTerritorial dist = tablaHash.buscar(ubigeosRepresentativos[i]).getEntidad();
            EstadisticaClimaticaNodo est = dist.getEstadisticaActual();
            double pico2017 = obtenerMaximoAnio(dist.getHistorialClimatico(), 2017);
            double pico2023 = obtenerMaximoAnio(dist.getHistorialClimatico(), 2023);
            verificar(est.getCantidadMuestras() == 240, "Cada distrito debe tener 240 registros.");
            verificar(pico2017 > est.getMediaPrecipitacionMm(),
                    "El pico del Niño Costero 2017 debe superar la media histórica en " + dist.getNombre());
            verificar(pico2023 > est.getMediaPrecipitacionMm(),
                    "El pico del Ciclón Yaku 2023 debe superar la media histórica en " + dist.getNombre());

            System.out.println("  - " + dist.getNombre() + " [" + dist.getCodigoUbigeo() + ", "
                    + dist.getZona().getEtiqueta() + ", " + dist.getAltitudMsnm() + "m]: "
                    + "media=" + redondear(est.getMediaPrecipitacionMm()) + "mm, "
                    + "sigma=" + redondear(est.getDesviacionEstandarPrecipitacion()) + "mm, "
                    + "P90=" + redondear(est.getPercentil90PrecipitacionMm()) + "mm, "
                    + "P95=" + redondear(est.getPercentil95PrecipitacionMm()) + "mm, "
                    + "IC95=[" + redondear(est.getIntervaloConfianza95Inferior()) + ", "
                    + redondear(est.getIntervaloConfianza95Superior()) + "], "
                    + "Pico2017=" + redondear(pico2017) + "mm, "
                    + "Pico2023=" + redondear(pico2023) + "mm");
        }

        // Verificar escenarios predefinidos
        EscenarioSimulacion[] escenariosPreset = CatalogoEscenariosReales.obtenerEscenariosPredefinidos();
        verificar(escenariosPreset.length == 5, "Deben existir 5 escenarios predefinidos.");
        System.out.println("\n[3] Escenarios ENFEN predefinidos cargados (" + escenariosPreset.length + "):");
        for (int i = 0; i < escenariosPreset.length; i++) {
            System.out.println("  - " + escenariosPreset[i]);
        }

        // 3. Exportar CSV de 15,600 registros y probar re-importación de estación
        try {
            int exportadas = GestorArchivosCsvPiura.exportarSeriesHistoricasCsv(arbol, RUTA_CSV_HISTORICO);
            verificar(exportadas == 15600, "Deben exportarse 15,600 filas CSV, exportadas: " + exportadas);

            File archivoExportado = new File(RUTA_CSV_HISTORICO);
            verificar(archivoExportado.exists() && archivoExportado.length() > 100000,
                    "El archivo CSV histórico en disco debe existir y tener tamaño válido.");

            escribirCsvMuestraEstacion(RUTA_CSV_MUESTRA_ESTACION);
            int importadas = GestorArchivosCsvPiura.importarRegistrosEstacionCsv(
                    arbol, tablaHash, RUTA_CSV_MUESTRA_ESTACION);
            verificar(importadas == 5, "Deben importarse 5 registros desde el CSV de estación.");
            verificar(arbol.contarTotalRegistrosHistoricos() == 15605,
                    "El total tras importar 5 registros debe ser 15,605.");
            verificar(tablaHash.buscar("200101").getEntidad().getHistorialClimatico().getTamanio() == 241,
                    "Piura (200101) debe contar ahora con 241 registros.");

            System.out.println("\n[4] Persistencia e Importación CSV UTF-8:");
            System.out.println("  - Exportado: " + archivoExportado.getPath()
                    + " (" + exportadas + " filas, " + archivoExportado.length() + " bytes)");
            System.out.println("  - Importado: " + RUTA_CSV_MUESTRA_ESTACION
                    + " (" + importadas + " filas nuevas -> total árbol="
                    + arbol.contarTotalRegistrosHistoricos() + ")");
        } catch (IOException ex) {
            throw new IllegalStateException("Error de E/S durante prueba CSV: " + ex.getMessage(), ex);
        }

        // 4. Verificar analizador JSON propio de Open-Meteo y consulta segura con respaldo
        String jsonPronosticoMuestra = "{"
                + "\"latitude\":-5.19,\"longitude\":-80.63,\"timezone\":\"America/Lima\","
                + "\"current_units\":{\"time\":\"iso8601\",\"temperature_2m\":\"°C\","
                + "\"relative_humidity_2m\":\"%\",\"precipitation\":\"mm\",\"surface_pressure\":\"hPa\","
                + "\"wind_speed_10m\":\"km/h\",\"wind_direction_10m\":\"°\",\"cape\":\"J/kg\"},"
                + "\"current\":{\"time\":\"2026-03-18T14:00\",\"temperature_2m\":31.4,"
                + "\"relative_humidity_2m\":78,\"precipitation\":4.8,\"surface_pressure\":1008.2,"
                + "\"wind_speed_10m\":16.2,\"wind_direction_10m\":235,\"cape\":1480.5}"
                + "}";
        String jsonMarinoMuestra = "{"
                + "\"latitude\":-5.08,\"longitude\":-81.25,"
                + "\"current_units\":{\"sea_surface_temperature\":\"°C\"},"
                + "\"current\":{\"time\":\"2026-03-18T14:00\",\"sea_surface_temperature\":27.9}"
                + "}";

        double tsmMuestra = ClienteTelemetriaOpenMeteo.parsearTsmMarinaJson(jsonMarinoMuestra);
        verificar(Math.abs(tsmMuestra - 27.9) < 0.001, "Error al parsear sea_surface_temperature JSON.");

        EntidadTerritorial distPiura = tablaHash.buscar("200101").getEntidad();
        RegistroHidroClimatico regJson = ClienteTelemetriaOpenMeteo.parsearRespuestaClimaActual(
                jsonPronosticoMuestra, distPiura, tsmMuestra);
        verificar(Math.abs(regJson.getTemperaturaAireC() - 31.4) < 0.001, "Error al parsear temperature_2m.");
        verificar(Math.abs(regJson.getHumedadRelativa() - 78.0) < 0.001, "Error al parsear relative_humidity_2m.");
        verificar(Math.abs(regJson.getPrecipitacionPluvialMm() - 4.8) < 0.001, "Error al parsear precipitation.");
        verificar(Math.abs(regJson.getPresionAtmosfericaHpa() - 1008.2) < 0.001, "Error al parsear surface_pressure.");
        verificar(Math.abs(regJson.getConvergenciaVientoMs() - 4.5) < 0.01, "Error al convertir wind_speed_10m a m/s.");
        verificar(Math.abs(regJson.getDireccionVientoGrados() - 235.0) < 0.001, "Error al parsear wind_direction_10m.");
        verificar(Math.abs(regJson.getEnergiaConvectivaCAPE() - 1480.5) < 0.001, "Error al parsear cape.");

        // Prueba segura de consulta HTTP (con respaldo automático fuera de línea)
        ClienteTelemetriaOpenMeteo clienteApi = new ClienteTelemetriaOpenMeteo();
        double tsmConsulta = clienteApi.consultarTsmMarinaCostaPiura();
        String estadoTsm = clienteApi.getUltimoMensajeEstado();
        RegistroHidroClimatico telemetriaPiura = clienteApi.consultarClimaActualDistrito(distPiura, tsmConsulta);
        String estadoDistrito = clienteApi.getUltimoMensajeEstado();
        verificar(telemetriaPiura != null, "La consulta Open-Meteo (o su respaldo) nunca debe retornar null.");

        System.out.println("\n[5] Cliente Telemetría Open-Meteo (Parser JSON propio + Respaldo):");
        System.out.println("  - Parseo JSON muestra -> TSM=" + tsmMuestra + "°C, Temp="
                + regJson.getTemperaturaAireC() + "°C, HR=" + regJson.getHumedadRelativa()
                + "%, Lluvia=" + regJson.getPrecipitacionPluvialMm() + "mm, CAPE="
                + regJson.getEnergiaConvectivaCAPE() + "J/kg");
        System.out.println("  - Consulta TSM costa Piura: " + estadoTsm);
        System.out.println("  - Consulta distrito Piura: " + estadoDistrito + " -> " + telemetriaPiura);

        System.out.println("\n===================================================================================");
        System.out.println("  TODAS LAS VERIFICACIONES DE LA FASE 2 FINALIZARON EXITOSAMENTE (OK)");
        System.out.println("===================================================================================");
    }

    private static double obtenerMaximoAnio(ListaSerieClimatica serie, int anioObjetivo) {
        double max = 0.0;
        ListaSerieClimatica.NodoRegistro actual = serie.getCabeza();
        while (actual != null) {
            RegistroHidroClimatico reg = actual.getDato();
            if (reg.getAnio() == anioObjetivo && reg.getPrecipitacionPluvialMm() > max) {
                max = reg.getPrecipitacionPluvialMm();
            }
            actual = actual.getSiguiente();
        }
        return max;
    }

    private static void escribirCsvMuestraEstacion(String rutaArchivo) throws IOException {
        File archivo = new File(rutaArchivo);
        if (archivo.getParentFile() != null && !archivo.getParentFile().exists()) {
            archivo.getParentFile().mkdirs();
        }
        try (BufferedWriter escritor = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(archivo, false), StandardCharsets.UTF_8))) {
            escritor.write(GestorArchivosCsvPiura.ENCABEZADO_CSV);
            escritor.newLine();
            escritor.write("200101,2026,3,19,27.8,2.4,84.0,52.0,1008.5,31.2,1620.0,4.8,235.0,-1.8,0.45,1.15,62.0,420.0,68.5");
            escritor.newLine();
            escritor.write("200105,2026,3,19,27.8,2.4,85.0,53.0,1008.7,31.0,1590.0,4.5,230.0,-1.8,0.45,1.15,64.0,435.0,64.2");
            escritor.newLine();
            escritor.write("200401,2026,3,19,27.8,2.4,86.0,54.0,1002.1,30.4,1850.0,5.2,240.0,-1.8,0.60,1.35,71.0,510.0,96.4");
            escritor.newLine();
            escritor.write("200302,2026,3,19,27.8,2.4,91.0,48.0,881.5,21.8,1920.0,6.1,245.0,-1.8,0.78,1.60,83.0,215.0,142.0");
            escritor.newLine();
            escritor.write("200501,2026,3,19,27.8,2.4,82.0,49.0,1010.4,29.5,1120.0,3.9,220.0,-1.8,0.32,1.00,48.0,65.0,34.8");
            escritor.newLine();
        }
    }

    private static void verificar(boolean condicion, String mensajeError) {
        if (!condicion) {
            throw new IllegalStateException("FALLO DE VERIFICACIÓN FASE 2: " + mensajeError);
        }
    }

    private static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
