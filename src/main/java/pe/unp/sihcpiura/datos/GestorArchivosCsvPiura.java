package pe.unp.sihcpiura.datos;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

import pe.unp.sihcpiura.estructuras.ArbolJerarquicoPiura;
import pe.unp.sihcpiura.estructuras.ListaSerieClimatica;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.estructuras.TablaHashNodos;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.NivelJerarquia;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;

/**
 * Gestor de persistencia e importación de archivos CSV en codificación UTF-8 para
 * series históricas y reportes de estaciones meteorológicas de la Región Piura.
 * Implementado sin colecciones estándar ni analizadores externos.
 *
 * @author RJp
 */
public final class GestorArchivosCsvPiura {

    /** Encabezado estándar de 19 columnas para intercambio de series hidro-climáticas. */
    public static final String ENCABEZADO_CSV =
            "ubigeo,anio,mes,dia,tsm,anomalia_tsm,humedad,agua_precipitable,presion_hpa,"
            + "temp_aire,cape,viento_ms,dir_viento,lat_zcit,trasvase,factor_orog,"
            + "api_suelo,caudal_m3s,precipitacion_mm";

    private GestorArchivosCsvPiura() {
    }

    /**
     * Exporta todas las series históricas de los 65 distritos del árbol hacia un archivo CSV UTF-8.
     *
     * @param arbol árbol jerárquico poblado de la Región Piura.
     * @param rutaArchivo ruta de destino en disco (ej. {@code datos/series_historicas_piura.csv}).
     * @return cantidad total de filas de datos escritas en el archivo.
     * @throws IOException si ocurre un error de escritura en disco.
     */
    public static int exportarSeriesHistoricasCsv(ArbolJerarquicoPiura arbol, String rutaArchivo) throws IOException {
        if (arbol == null) {
            throw new IllegalArgumentException("El árbol jerárquico no puede ser nulo.");
        }
        if (rutaArchivo == null || rutaArchivo.trim().isEmpty()) {
            throw new IllegalArgumentException("La ruta del archivo CSV no puede ser vacía.");
        }

        File archivo = new File(rutaArchivo);
        File carpetaPadre = archivo.getParentFile();
        if (carpetaPadre != null && !carpetaPadre.exists()) {
            carpetaPadre.mkdirs();
        }

        NodoArbolTerritorial[] distritos = arbol.obtenerNodosPorNivel(NivelJerarquia.DISTRITO);
        int filasEscritas = 0;

        try (BufferedWriter escritor = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(archivo, false), StandardCharsets.UTF_8))) {
            escritor.write(ENCABEZADO_CSV);
            escritor.newLine();

            for (int i = 0; i < distritos.length; i++) {
                EntidadTerritorial distrito = distritos[i].getEntidad();
                String ubigeo = distrito.getCodigoUbigeo();
                ListaSerieClimatica.NodoRegistro actual = distrito.getHistorialClimatico().getCabeza();

                while (actual != null) {
                    RegistroHidroClimatico r = actual.getDato();
                    escritor.write(formatearFilaCsv(ubigeo, r));
                    escritor.newLine();
                    filasEscritas++;
                    actual = actual.getSiguiente();
                }
            }
        }
        return filasEscritas;
    }

    /**
     * Importa registros desde un archivo CSV de estación meteorológica, localiza cada distrito
     * en O(1) mediante {@link TablaHashNodos}, inserta los registros en su {@link ListaSerieClimatica}
     * y recalcula las estadísticas afectadas y la agregación regional.
     *
     * @param arbol árbol jerárquico de Piura.
     * @param tablaHash tabla hash indexada por UBIGEO.
     * @param rutaArchivo ruta del archivo CSV origen.
     * @return número de registros importados exitosamente.
     * @throws IOException si el archivo no existe o no puede leerse.
     */
    public static int importarRegistrosEstacionCsv(
            ArbolJerarquicoPiura arbol,
            TablaHashNodos tablaHash,
            String rutaArchivo) throws IOException {
        if (arbol == null) {
            throw new IllegalArgumentException("El árbol jerárquico no puede ser nulo.");
        }
        if (rutaArchivo == null || rutaArchivo.trim().isEmpty()) {
            throw new IllegalArgumentException("La ruta del archivo CSV no puede ser vacía.");
        }

        File archivo = new File(rutaArchivo);
        if (!archivo.exists() || !archivo.isFile()) {
            throw new IOException("No se encontró el archivo CSV: " + archivo.getAbsolutePath());
        }

        NodoArbolTerritorial[] distritos = arbol.obtenerNodosPorNivel(NivelJerarquia.DISTRITO);
        boolean[] distritoActualizado = new boolean[distritos.length];
        int registrosImportados = 0;
        int numeroLinea = 0;

        try (BufferedReader lector = new BufferedReader(
                new InputStreamReader(new FileInputStream(archivo), StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = lector.readLine()) != null) {
                numeroLinea++;
                String limpia = limpiarBomYEspacios(linea);
                if (limpia.isEmpty()) {
                    continue;
                }
                if (numeroLinea == 1 && limpia.toLowerCase().startsWith("ubigeo,")) {
                    continue;
                }

                String[] columnas = dividirPorComas(limpia);
                if (columnas.length < 19) {
                    throw new IOException("Línea " + numeroLinea + " inválida (se esperaban 19 columnas, encontradas "
                            + columnas.length + ").");
                }

                String ubigeo = columnas[0].trim();
                NodoArbolTerritorial nodoDestino = (tablaHash != null) ? tablaHash.buscar(ubigeo) : null;
                if (nodoDestino == null) {
                    nodoDestino = arbol.buscarPorUbigeo(ubigeo);
                }
                if (nodoDestino == null) {
                    continue;
                }

                RegistroHidroClimatico reg = new RegistroHidroClimatico(
                        Integer.parseInt(columnas[1].trim()),
                        Integer.parseInt(columnas[2].trim()),
                        Integer.parseInt(columnas[3].trim()),
                        Double.parseDouble(columnas[4].trim()),
                        Double.parseDouble(columnas[5].trim()),
                        Double.parseDouble(columnas[6].trim()),
                        Double.parseDouble(columnas[7].trim()),
                        Double.parseDouble(columnas[8].trim()),
                        Double.parseDouble(columnas[9].trim()),
                        Double.parseDouble(columnas[10].trim()),
                        Double.parseDouble(columnas[11].trim()),
                        Double.parseDouble(columnas[12].trim()),
                        Double.parseDouble(columnas[13].trim()),
                        Double.parseDouble(columnas[14].trim()),
                        Double.parseDouble(columnas[15].trim()),
                        Double.parseDouble(columnas[16].trim()),
                        Double.parseDouble(columnas[17].trim()),
                        Double.parseDouble(columnas[18].trim())
                );

                nodoDestino.getEntidad().agregarRegistroHistorico(reg);
                marcarDistritoActualizado(distritos, distritoActualizado, ubigeo);
                registrosImportados++;
            }
        }

        for (int i = 0; i < distritos.length; i++) {
            if (distritoActualizado[i]) {
                distritos[i].getEntidad().recalcularEstadisticas();
            }
        }
        if (registrosImportados > 0) {
            arbol.agregarResultadosPostorden();
        }
        return registrosImportados;
    }

    private static void marcarDistritoActualizado(
            NodoArbolTerritorial[] distritos,
            boolean[] flags,
            String ubigeo) {
        for (int i = 0; i < distritos.length; i++) {
            if (distritos[i].getEntidad().getCodigoUbigeo().equalsIgnoreCase(ubigeo)) {
                flags[i] = true;
                return;
            }
        }
    }

    private static String formatearFilaCsv(String ubigeo, RegistroHidroClimatico r) {
        StringBuilder sb = new StringBuilder(140);
        sb.append(ubigeo).append(',');
        sb.append(r.getAnio()).append(',');
        sb.append(r.getMes()).append(',');
        sb.append(r.getDia()).append(',');
        sb.append(decimalPunto(r.getTemperaturaSuperficialMarTSM())).append(',');
        sb.append(decimalPunto(r.getAnomaliaTSM())).append(',');
        sb.append(decimalPunto(r.getHumedadRelativa())).append(',');
        sb.append(decimalPunto(r.getAguaPrecipitableMm())).append(',');
        sb.append(decimalPunto(r.getPresionAtmosfericaHpa())).append(',');
        sb.append(decimalPunto(r.getTemperaturaAireC())).append(',');
        sb.append(decimalPunto(r.getEnergiaConvectivaCAPE())).append(',');
        sb.append(decimalPunto(r.getConvergenciaVientoMs())).append(',');
        sb.append(decimalPunto(r.getDireccionVientoGrados())).append(',');
        sb.append(decimalPunto(r.getLatitudZCIT())).append(',');
        sb.append(decimalPunto(r.getIndiceTrasvaseAmazonico())).append(',');
        sb.append(decimalPunto(r.getFactorOrograficoLocal())).append(',');
        sb.append(decimalPunto(r.getSaturacionAntecedenteSueloAPI())).append(',');
        sb.append(decimalPunto(r.getCaudalCuencaM3s())).append(',');
        sb.append(decimalPunto(r.getPrecipitacionPluvialMm()));
        return sb.toString();
    }

    /**
     * Formatea un número decimal siempre con punto ('.') independiente de la configuración regional.
     *
     * @param valor número real.
     * @return representación textual con 2 decimales y punto decimal.
     */
    private static String decimalPunto(double valor) {
        double redondeado = Math.round(valor * 100.0) / 100.0;
        if (redondeado == 0.0) {
            redondeado = 0.0;
        }
        return Double.toString(redondeado);
    }

    private static String limpiarBomYEspacios(String linea) {
        String resultado = linea;
        if (!resultado.isEmpty() && resultado.charAt(0) == '\uFEFF') {
            resultado = resultado.substring(1);
        }
        return resultado.trim();
    }

    private static String[] dividirPorComas(String linea) {
        int contador = 1;
        for (int i = 0; i < linea.length(); i++) {
            if (linea.charAt(i) == ',') {
                contador++;
            }
        }
        String[] partes = new String[contador];
        int inicio = 0;
        int idx = 0;
        for (int i = 0; i < linea.length(); i++) {
            if (linea.charAt(i) == ',') {
                partes[idx] = linea.substring(inicio, i);
                idx++;
                inicio = i + 1;
            }
        }
        partes[idx] = linea.substring(inicio);
        return partes;
    }
}
