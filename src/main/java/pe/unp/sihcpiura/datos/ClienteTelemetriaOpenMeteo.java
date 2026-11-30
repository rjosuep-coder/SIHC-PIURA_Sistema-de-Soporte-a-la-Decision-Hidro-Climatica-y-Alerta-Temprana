package pe.unp.sihcpiura.datos;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

import pe.unp.sihcpiura.estructuras.ArbolJerarquicoPiura;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.NivelJerarquia;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;
import pe.unp.sihcpiura.modelo.ZonaGeografica;

/**
 * Cliente de telemetría en vivo para los servicios gratuitos de Open-Meteo (Pronóstico atmosférico
 * y API Marina frente a la costa de Paita), implementado únicamente con {@code java.net.http}
 * y un analizador JSON propio en Java puro, con respaldo automático fuera de línea.
 *
 * @author RJp
 */
public class ClienteTelemetriaOpenMeteo {

    private static final String URL_MARINA_PAITA =
            "https://marine-api.open-meteo.com/v1/marine?latitude=-5.08&longitude=-81.25&current=sea_surface_temperature";

    private static final Duration TIMEOUT_CONEXION = Duration.ofSeconds(5);
    private static final Duration TIMEOUT_LOTE = Duration.ofSeconds(8);

    /** Coordenadas y metadatos paralelos de las 8 provincias oficiales de la Región Piura (200100..200800). */
    public static final String[] UBIGEOS_PROVINCIAS = {
        "200100", "200200", "200300", "200400", "200500", "200600", "200700", "200800"
    };
    public static final String[] NOMBRES_PROVINCIAS = {
        "Piura", "Ayabaca", "Huancabamba", "Morropón", "Paita", "Sullana", "Talara", "Sechura"
    };
    public static final double[] LATITUDES_PROVINCIAS = {
        -5.19, -4.64, -5.24, -5.10, -5.08, -4.90, -4.58, -5.56
    };
    public static final double[] LONGITUDES_PROVINCIAS = {
        -80.63, -79.71, -79.45, -80.16, -81.11, -80.69, -81.27, -80.82
    };
    public static final double[] ALTITUDES_PROVINCIAS = {
        29.0, 2709.0, 1929.0, 92.0, 3.0, 60.0, 15.0, 11.0
    };
    public static final boolean[] ES_PROVINCIA_COSTA_LLANO = {
        true, false, false, true, true, true, true, true
    };

    private final HttpClient clienteHttp;
    private boolean ultimaConsultaEnVivo;
    private String ultimoMensajeEstado;

    /**
     * Inicializa el cliente HTTP con tiempo máximo de espera de 5 segundos.
     */
    public ClienteTelemetriaOpenMeteo() {
        this.clienteHttp = HttpClient.newBuilder()
                .connectTimeout(TIMEOUT_CONEXION)
                .build();
        this.ultimaConsultaEnVivo = false;
        this.ultimoMensajeEstado = "Sin consultas ejecutadas.";
    }

    public boolean isUltimaConsultaEnVivo() {
        return ultimaConsultaEnVivo;
    }

    public String getUltimoMensajeEstado() {
        return ultimoMensajeEstado;
    }

    /**
     * Consulta la Temperatura Superficial del Mar (TSM) actual frente a Paita mediante Open-Meteo Marine API.
     * Si no hay conexión o vence el tiempo de espera, retorna el valor climatológico estacional de respaldo.
     *
     * @return TSM superficial del mar en grados Celsius.
     */
    public double consultarTsmMarinaCostaPiura() {
        double tsmRespaldo = calcularTsmClimaticaEstacional(LocalDate.now().getMonthValue());
        try {
            HttpRequest solicitud = HttpRequest.newBuilder()
                    .uri(URI.create(URL_MARINA_PAITA))
                    .timeout(TIMEOUT_CONEXION)
                    .GET()
                    .build();

            HttpResponse<String> respuesta = clienteHttp.send(solicitud, HttpResponse.BodyHandlers.ofString());
            if (respuesta.statusCode() == 200) {
                double tsmLeida = parsearTsmMarinaJson(respuesta.body());
                if (!Double.isNaN(tsmLeida) && tsmLeida >= 5.0 && tsmLeida <= 40.0) {
                    this.ultimaConsultaEnVivo = true;
                    this.ultimoMensajeEstado = "TSM marina en vivo obtenida desde Open-Meteo (" + tsmLeida + " °C).";
                    return tsmLeida;
                }
            }
            this.ultimaConsultaEnVivo = false;
            this.ultimoMensajeEstado = "Respuesta marina no válida (HTTP " + respuesta.statusCode()
                    + "); usando TSM climatológica de respaldo (" + tsmRespaldo + " °C).";
        } catch (Exception ex) {
            this.ultimaConsultaEnVivo = false;
            this.ultimoMensajeEstado = "Modo fuera de línea en consulta marina (" + ex.getClass().getSimpleName()
                    + "); usando TSM climatológica de respaldo (" + tsmRespaldo + " °C).";
        }
        return tsmRespaldo;
    }

    /**
     * Devuelve el índice {@code 0..7} de la provincia correspondiente a un UBIGEO de Piura.
     *
     * @param codigoUbigeo código UBIGEO regional, provincial o distrital.
     * @return índice de provincia ({@code 0 = Piura ... 7 = Sechura}).
     */
    public static int indiceProvinciaPorUbigeo(String codigoUbigeo) {
        if (codigoUbigeo == null || codigoUbigeo.length() < 4 || !codigoUbigeo.startsWith("200")) {
            return 0;
        }
        int idx = codigoUbigeo.charAt(3) - '1';
        return (idx >= 0 && idx < UBIGEOS_PROVINCIAS.length) ? idx : 0;
    }

    /**
     * Retorna una copia del arreglo con los nombres oficiales de las 8 provincias de Piura.
     *
     * @return arreglo de 8 nombres de provincia.
     */
    public static String[] obtenerNombresProvincias() {
        String[] copia = new String[NOMBRES_PROVINCIAS.length];
        for (int i = 0; i < NOMBRES_PROVINCIAS.length; i++) {
            copia[i] = NOMBRES_PROVINCIAS[i];
        }
        return copia;
    }

    /**
     * Consulta la telemetría actual de Open-Meteo Forecast API para las 8 capitales provinciales
     * de Piura en una única petición multi-punto, filtrando trazas costeras menores a {@code 0.5 mm}.
     * Ante fallas de red o respuesta incompleta, devuelve el respaldo realista diferenciado de las 8 provincias.
     *
     * @param tsmReferenciaPaita temperatura superficial del mar de referencia frente a Paita (°C).
     * @return arreglo de 8 registros hidro-climáticos (índices {@code 0..7} según {@link #NOMBRES_PROVINCIAS}).
     */
    public RegistroHidroClimatico[] consultarClimaActual8Provincias(double tsmReferenciaPaita) {
        double tsmValida = (Double.isNaN(tsmReferenciaPaita) || tsmReferenciaPaita < 5.0 || tsmReferenciaPaita > 40.0)
                ? calcularTsmClimaticaEstacional(LocalDate.now().getMonthValue())
                : tsmReferenciaPaita;

        String url = construirUrlPronostico8Provincias();
        try {
            HttpRequest solicitud = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(TIMEOUT_CONEXION)
                    .GET()
                    .build();

            HttpResponse<String> respuesta = clienteHttp.send(solicitud, HttpResponse.BodyHandlers.ofString());
            if (respuesta.statusCode() == 200) {
                String[] objetos = dividirObjetosRaizJson(respuesta.body());
                if (objetos.length == UBIGEOS_PROVINCIAS.length) {
                    RegistroHidroClimatico[] resultado = new RegistroHidroClimatico[UBIGEOS_PROVINCIAS.length];
                    for (int i = 0; i < UBIGEOS_PROVINCIAS.length; i++) {
                        resultado[i] = parsearBloqueProvincia(objetos[i], i, tsmValida);
                    }
                    this.ultimaConsultaEnVivo = true;
                    this.ultimoMensajeEstado = "Telemetría en vivo sincronizada para las 8 provincias de Piura.";
                    return resultado;
                }
            }
            this.ultimaConsultaEnVivo = false;
            this.ultimoMensajeEstado = "Open-Meteo multipunto devolvió HTTP " + respuesta.statusCode()
                    + "; usando perfil climático realista por provincia.";
        } catch (Exception ex) {
            this.ultimaConsultaEnVivo = false;
            this.ultimoMensajeEstado = "Sin conexión a Open-Meteo multipunto (" + ex.getClass().getSimpleName()
                    + "); usando perfil climático realista por provincia.";
        }
        return construirRespaldo8Provincias(tsmValida);
    }

    /**
     * Consulta la telemetría real individual de Open-Meteo Forecast API para los 65 distritos de Piura
     * divididos en 2 peticiones multipunto por lotes ({@code 33 + 32} distritos), incluyendo variables
     * horarias/actuales y acumulación diaria de hoy ({@code rain_sum, showers_sum, precipitation_sum}).
     *
     * @param nodosDistritos arreglo con los 65 nodos distritales del árbol territorial.
     * @param tsmReferenciaPaita temperatura superficial del mar de referencia frente a Paita (°C).
     * @return arreglo paralelo de 65 registros hidro-climáticos individuales.
     */
    public RegistroHidroClimatico[] consultarClimaActual65Distritos(
            NodoArbolTerritorial[] nodosDistritos,
            double tsmReferenciaPaita) {
        if (nodosDistritos == null || nodosDistritos.length == 0) {
            return new RegistroHidroClimatico[0];
        }
        double tsmValida = (Double.isNaN(tsmReferenciaPaita) || tsmReferenciaPaita < 5.0 || tsmReferenciaPaita > 40.0)
                ? calcularTsmClimaticaEstacional(LocalDate.now().getMonthValue())
                : tsmReferenciaPaita;

        int n = nodosDistritos.length;
        int lote1Cant = (n + 1) / 2;
        int lote2Cant = n - lote1Cant;
        RegistroHidroClimatico[] salida = new RegistroHidroClimatico[n];

        try {
            boolean okLote1 = consultarLoteDistritos(nodosDistritos, 0, lote1Cant, tsmValida, salida);
            boolean okLote2 = (lote2Cant == 0)
                    || consultarLoteDistritos(nodosDistritos, lote1Cant, lote2Cant, tsmValida, salida);

            if (okLote1 && okLote2) {
                diferenciarMicroclimaSiClonado(nodosDistritos, salida);
                this.ultimaConsultaEnVivo = true;
                this.ultimoMensajeEstado = n + " distritos sincronizados en vivo (Open-Meteo).";
                return salida;
            }
            this.ultimaConsultaEnVivo = false;
            this.ultimoMensajeEstado = "Respuesta multipunto incompleta de Open-Meteo; usando respaldo por distrito.";
        } catch (Exception ex) {
            this.ultimaConsultaEnVivo = false;
            this.ultimoMensajeEstado = "Sin conexión a Open-Meteo (" + ex.getClass().getSimpleName()
                    + "); usando perfil climático por distrito.";
        }
        return construirRespaldo65Distritos(nodosDistritos, tsmValida);
    }

    private boolean consultarLoteDistritos(
            NodoArbolTerritorial[] nodosDistritos,
            int inicio,
            int cantidad,
            double tsmValida,
            RegistroHidroClimatico[] destino) throws Exception {
        String url = construirUrlPronosticoLote(nodosDistritos, inicio, cantidad);
        HttpRequest solicitud = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(TIMEOUT_LOTE)
                .GET()
                .build();

        HttpResponse<String> respuesta = clienteHttp.send(solicitud, HttpResponse.BodyHandlers.ofString());
        if (respuesta.statusCode() != 200) {
            return false;
        }
        String[] objetos = dividirObjetosRaizJson(respuesta.body());
        if (objetos.length != cantidad) {
            return false;
        }
        for (int k = 0; k < cantidad; k++) {
            EntidadTerritorial dist = nodosDistritos[inicio + k].getEntidad();
            destino[inicio + k] = parsearRespuestaClimaActual(objetos[k], dist, tsmValida);
        }
        return true;
    }

    /**
     * Consulta la telemetría actual de Open-Meteo Forecast API para las coordenadas de un distrito
     * de Piura y la integra en un objeto {@link RegistroHidroClimatico} de 10 variables.
     * Ante fallas de red o tiempo de espera, devuelve el perfil realista de su provincia sin lanzar excepción.
     *
     * @param distrito entidad territorial objetivo.
     * @param tsmReferenciaPaita temperatura superficial del mar de referencia frente a Paita (°C).
     * @return registro hidro-climático actual (en vivo o respaldo).
     */
    public RegistroHidroClimatico consultarClimaActualDistrito(
            EntidadTerritorial distrito,
            double tsmReferenciaPaita) {
        if (distrito == null) {
            throw new IllegalArgumentException("El distrito para consulta telemétrica no puede ser nulo.");
        }

        double tsmValida = (Double.isNaN(tsmReferenciaPaita) || tsmReferenciaPaita < 5.0 || tsmReferenciaPaita > 40.0)
                ? calcularTsmClimaticaEstacional(LocalDate.now().getMonthValue())
                : tsmReferenciaPaita;

        String url = construirUrlPronostico(distrito.getLatitud(), distrito.getLongitud());
        try {
            HttpRequest solicitud = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(TIMEOUT_CONEXION)
                    .GET()
                    .build();

            HttpResponse<String> respuesta = clienteHttp.send(solicitud, HttpResponse.BodyHandlers.ofString());
            if (respuesta.statusCode() == 200) {
                RegistroHidroClimatico registroVivo = parsearRespuestaClimaActual(
                        respuesta.body(), distrito, tsmValida);
                this.ultimaConsultaEnVivo = true;
                this.ultimoMensajeEstado = "Telemetría en vivo sincronizada para " + distrito.getNombre() + ".";
                return registroVivo;
            }
            this.ultimaConsultaEnVivo = false;
            this.ultimoMensajeEstado = "Open-Meteo devolvió HTTP " + respuesta.statusCode()
                    + " para " + distrito.getNombre() + "; usando respaldo climático local.";
        } catch (Exception ex) {
            this.ultimaConsultaEnVivo = false;
            this.ultimoMensajeEstado = "Sin conexión a Open-Meteo para " + distrito.getNombre()
                    + " (" + ex.getClass().getSimpleName() + "); usando respaldo climático local.";
        }
        return construirRegistroRespaldo(distrito, tsmValida);
    }

    /**
     * Construye la URL de Open-Meteo Forecast usando siempre punto decimal para latitud y longitud.
     *
     * @param latitud latitud geográfica decimal.
     * @param longitud longitud geográfica decimal.
     * @return URL completa lista para {@link URI#create(String)}.
     */
    public static String construirUrlPronostico(double latitud, double longitud) {
        String latStr = Double.toString(Math.round(latitud * 10000.0) / 10000.0);
        String lonStr = Double.toString(Math.round(longitud * 10000.0) / 10000.0);
        return "https://api.open-meteo.com/v1/forecast?latitude=" + latStr
                + "&longitude=" + lonStr
                + "&current=temperature_2m,relative_humidity_2m,precipitation,rain,showers,weather_code,"
                + "cloud_cover,surface_pressure,wind_speed_10m,wind_direction_10m,cape"
                + "&hourly=precipitation,rain,showers,weather_code&forecast_days=1&timezone=America/Lima";
    }

    /**
     * Construye una URL multipunto por lote de distritos de Piura en una única petición Open-Meteo.
     *
     * @param nodosDistritos arreglo de nodos distritales.
     * @param inicio índice inicial dentro del arreglo.
     * @param cantidad número de distritos incluidos en el lote.
     * @return URL multipunto lista para {@link URI#create(String)}.
     */
    public static String construirUrlPronosticoLote(
            NodoArbolTerritorial[] nodosDistritos,
            int inicio,
            int cantidad) {
        StringBuilder lats = new StringBuilder();
        StringBuilder lons = new StringBuilder();
        for (int k = 0; k < cantidad; k++) {
            EntidadTerritorial ent = nodosDistritos[inicio + k].getEntidad();
            if (k > 0) {
                lats.append(',');
                lons.append(',');
            }
            lats.append(Double.toString(Math.round(ent.getLatitud() * 10000.0) / 10000.0));
            lons.append(Double.toString(Math.round(ent.getLongitud() * 10000.0) / 10000.0));
        }
        return "https://api.open-meteo.com/v1/forecast?latitude=" + lats
                + "&longitude=" + lons
                + "&current=temperature_2m,relative_humidity_2m,precipitation,rain,showers,weather_code,"
                + "cloud_cover,surface_pressure,wind_speed_10m,wind_direction_10m,cape"
                + "&hourly=precipitation,rain,showers,weather_code&forecast_days=1&timezone=America/Lima";
    }

    /**
     * Construye la URL multipunto de Open-Meteo Forecast para las 8 provincias de Piura en una sola consulta.
     *
     * @return URL multipunto lista para {@link URI#create(String)}.
     */
    public static String construirUrlPronostico8Provincias() {
        StringBuilder lats = new StringBuilder();
        StringBuilder lons = new StringBuilder();
        for (int i = 0; i < LATITUDES_PROVINCIAS.length; i++) {
            if (i > 0) {
                lats.append(',');
                lons.append(',');
            }
            lats.append(Double.toString(LATITUDES_PROVINCIAS[i]));
            lons.append(Double.toString(LONGITUDES_PROVINCIAS[i]));
        }
        return "https://api.open-meteo.com/v1/forecast?latitude=" + lats
                + "&longitude=" + lons
                + "&current=temperature_2m,relative_humidity_2m,precipitation,rain,showers,weather_code,"
                + "cloud_cover,surface_pressure,wind_speed_10m,wind_direction_10m,cape"
                + "&hourly=precipitation,rain,showers,weather_code&forecast_days=1&timezone=America/Lima";
    }

    /**
     * Extrae la temperatura superficial del mar desde una respuesta JSON de Open-Meteo Marine API.
     *
     * @param json cadena JSON cruda.
     * @return valor numérico de {@code sea_surface_temperature}, o {@code Double.NaN} si no existe.
     */
    public static double parsearTsmMarinaJson(String json) {
        return extraerValorNumericoJson(json, "sea_surface_temperature");
    }

    /**
     * Convierte una respuesta JSON de Open-Meteo Forecast API en un {@link RegistroHidroClimatico}
     * completo combinando las variables en vivo con los parámetros locales del distrito y aplicando
     * filtrado de trazas costeras menores a {@code 0.5 mm}.
     *
     * @param json cadena JSON devuelta por Open-Meteo.
     * @param distrito distrito de referencia.
     * @param tsmReferenciaPaita TSM marina actual o de respaldo (°C).
     * @return registro hidro-climático validado.
     */
    public static RegistroHidroClimatico parsearRespuestaClimaActual(
            String json,
            EntidadTerritorial distrito,
            double tsmReferenciaPaita) {
        if (json == null || json.trim().isEmpty()) {
            throw new IllegalArgumentException("La respuesta JSON de Open-Meteo está vacía.");
        }
        if (distrito == null) {
            throw new IllegalArgumentException("El distrito de referencia no puede ser nulo.");
        }
        return parsearCamposJsonAtmosfericos(
                json,
                distrito.getAltitudMsnm(),
                distrito.getZona() == ZonaGeografica.SIERRA_ANDINA ? 0.42 : 0.22,
                distrito.getZona().getFactorOrograficoBase(),
                tsmReferenciaPaita);
    }

    private static RegistroHidroClimatico parsearBloqueProvincia(
            String jsonObj,
            int idxProv,
            double tsmReferenciaPaita) {
        boolean esSierra = !ES_PROVINCIA_COSTA_LLANO[idxProv];
        return parsearCamposJsonAtmosfericos(
                jsonObj,
                ALTITUDES_PROVINCIAS[idxProv],
                esSierra ? 0.42 : 0.22,
                esSierra ? 1.55 : 1.0,
                tsmReferenciaPaita);
    }

    private static RegistroHidroClimatico parsearCamposJsonAtmosfericos(
            String json,
            double altitudMsnm,
            double trasvase,
            double factorOro,
            double tsmReferenciaPaita) {
        LocalDate hoy = LocalDate.now();
        int anio = hoy.getYear();
        int mes = hoy.getMonthValue();
        int dia = hoy.getDayOfMonth();

        double tsmClimatica = calcularTsmClimaticaEstacional(mes);
        double anomaliaTsm = clamp(tsmReferenciaPaita - tsmClimatica, -3.0, 6.0);

        double tempAire = leerConRespaldo(json, "temperature_2m", 25.0 - 6.5 * (altitudMsnm / 1000.0));
        double humedad = clamp(leerConRespaldo(json, "relative_humidity_2m", 68.0), 0.0, 100.0);

        double precipRaw = extraerValorNumericoJson(json, "precipitation");
        double rainRaw = extraerValorNumericoJson(json, "rain");
        double showersRaw = extraerValorNumericoJson(json, "showers");
        double weatherCode = extraerValorNumericoJson(json, "weather_code");
        double cloudCoverRaw = extraerValorNumericoJson(json, "cloud_cover");

        int horaActual = extraerHoraActualDesdeJson(json);
        double maxHourlyPrecip = extraerMaximoVentanaHorariaJson(json, "precipitation", horaActual);
        double maxHourlyRain = extraerMaximoVentanaHorariaJson(json, "rain", horaActual);
        double maxHourlyShowers = extraerMaximoVentanaHorariaJson(json, "showers", horaActual);
        double maxHourlyWmo = extraerMaximoVentanaHorariaJson(json, "weather_code", horaActual);
        double maxHourlyWindowRaw = maximoValido(maxHourlyPrecip, maximoValido(maxHourlyRain, maxHourlyShowers));

        double presion = clamp(
                leerConRespaldo(json, "surface_pressure", 1012.0 * Math.exp(-altitudMsnm / 8400.0)),
                500.0, 1100.0);
        double vientoKmh = Math.max(0.0, leerConRespaldo(json, "wind_speed_10m", 10.0));
        double vientoMs = clamp(vientoKmh / 3.6, -50.0, 50.0);
        double dirViento = clamp(leerConRespaldo(json, "wind_direction_10m", 210.0), 0.0, 360.0);
        double cape = Math.max(0.0, leerConRespaldo(json, "cape", 250.0));

        double intensidadHorariaMmh;
        boolean esJsonMinimo = Double.isNaN(weatherCode)
                && Double.isNaN(cloudCoverRaw)
                && Double.isNaN(rainRaw)
                && Double.isNaN(showersRaw)
                && Double.isNaN(maxHourlyWindowRaw);
        if (esJsonMinimo) {
            intensidadHorariaMmh = Double.isNaN(precipRaw) ? 0.0 : Math.max(0.0, precipRaw);
        } else {
            double paso15Min = !Double.isNaN(precipRaw)
                    ? Math.max(0.0, precipRaw)
                    : (!Double.isNaN(rainRaw)
                            ? Math.max(0.0, rainRaw)
                            : (!Double.isNaN(showersRaw) ? Math.max(0.0, showersRaw) : 0.0));
            double maxHourlyWindowMmh = Double.isNaN(maxHourlyWindowRaw) ? 0.0 : Math.max(0.0, maxHourlyWindowRaw);
            int codigoEfectivo = (int) Math.round(Math.max(
                    Double.isNaN(weatherCode) ? 0.0 : weatherCode,
                    Double.isNaN(maxHourlyWmo) ? 0.0 : maxHourlyWmo));
            boolean disparoConvectivo = !Double.isNaN(cloudCoverRaw)
                    && humedad >= 78.0
                    && cloudCoverRaw >= 85.0
                    && cape >= 400.0;
            boolean cieloSeco = (paso15Min < 0.25)
                    && (maxHourlyWindowMmh < 0.2)
                    && (codigoEfectivo < 51);

            if (cieloSeco && !disparoConvectivo) {
                intensidadHorariaMmh = 0.0;
            } else {
                double tasaDesde15Min = (paso15Min >= 0.15 || codigoEfectivo >= 51) ? (paso15Min * 4.0) : 0.0;
                double tasaBase = Math.max(tasaDesde15Min, maxHourlyWindowMmh);
                double factorConv = 1.0
                        + clamp((humedad - 72.0) / 35.0, 0.0, 0.55)
                        + clamp((cape - 300.0) / 1500.0, 0.0, 0.85);

                double pisoWmo = 0.0;
                if (codigoEfectivo >= 95) {
                    pisoWmo = 15.0;
                } else if (codigoEfectivo == 65 || codigoEfectivo == 82) {
                    pisoWmo = 14.0;
                } else if (codigoEfectivo == 63 || codigoEfectivo == 81) {
                    pisoWmo = 7.5;
                } else if (codigoEfectivo == 61 || codigoEfectivo == 80) {
                    pisoWmo = 4.5;
                } else if (disparoConvectivo) {
                    pisoWmo = 4.5;
                }

                if (codigoEfectivo >= 61 || disparoConvectivo) {
                    double umbralConv = pisoWmo * (0.92 + 0.35 * clamp((cape - 250.0) / 1200.0, 0.0, 1.0));
                    intensidadHorariaMmh = Math.max(tasaBase * factorConv, umbralConv);
                } else {
                    intensidadHorariaMmh = tasaBase;
                }
            }
        }
        intensidadHorariaMmh = clamp(Math.round(intensidadHorariaMmh * 100.0) / 100.0, 0.0, 90.0);

        double aguaPrecipitable = clamp(16.0 + (humedad * 0.28) + Math.max(0.0, anomaliaTsm) * 3.5, 5.0, 85.0);
        double zcitBaseEstacional = (mes >= 1 && mes <= 4) ? 0.5 : 2.6;
        double latZcit = clamp(zcitBaseEstacional - Math.max(0.0, anomaliaTsm - 0.5) * 1.1, -6.5, 5.0);
        double apiSuelo = (intensidadHorariaMmh < 0.2)
                ? clamp(8.0 + Math.max(0.0, humedad - 50.0) * 0.24, 5.0, 24.0)
                : clamp(18.0 + intensidadHorariaMmh * 2.8 + humedad * 0.14, 10.0, 96.0);
        double caudal = (intensidadHorariaMmh < 0.2)
                ? 0.5
                : Math.max(1.0, 4.0 + intensidadHorariaMmh * 12.0);

        RegistroHidroClimatico reg = new RegistroHidroClimatico(
                anio, mes, dia,
                tsmReferenciaPaita, anomaliaTsm, humedad, aguaPrecipitable, presion,
                tempAire, cape, vientoMs, dirViento, latZcit,
                trasvase, factorOro, apiSuelo, caudal, intensidadHorariaMmh
        );
        reg.setPrecipitacionMensualAcumuladaMm(intensidadHorariaMmh);
        return reg;
    }

    private static boolean esDistritoCosteroOLlano(EntidadTerritorial distrito) {
        ZonaGeografica zona = distrito.getZona();
        if (zona == ZonaGeografica.SIERRA_ANDINA) {
            return false;
        }
        if (zona == ZonaGeografica.LITORAL_COSTERO
                || zona == ZonaGeografica.PLANICIE_DESERTICA
                || zona == ZonaGeografica.VALLE_BAJO_CUENCA) {
            return true;
        }
        int idxProv = indiceProvinciaPorUbigeo(distrito.getCodigoUbigeo());
        return ES_PROVINCIA_COSTA_LLANO[idxProv];
    }

    /**
     * Divide un arreglo JSON raíz ({@code [{...},{...},...]}) o un único objeto JSON ({@code {...}})
     * en sus objetos de primer nivel mediante conteo de llaves en Java puro (sin colecciones externas).
     *
     * @param jsonArray respuesta JSON cruda de Open-Meteo (única o multipunto).
     * @return arreglo con cada objeto JSON individual en orden posicional.
     */
    public static String[] dividirObjetosRaizJson(String jsonArray) {
        if (jsonArray == null) {
            return new String[0];
        }
        String crudo = jsonArray.trim();
        if (crudo.isEmpty()) {
            return new String[0];
        }
        if (crudo.charAt(0) == '{') {
            return new String[]{crudo};
        }

        int capacidad = 16;
        String[] temporal = new String[capacidad];
        int conteo = 0;
        int nivel = 0;
        int inicioObj = -1;
        boolean enCadena = false;
        boolean escape = false;

        for (int i = 0; i < crudo.length(); i++) {
            char c = crudo.charAt(i);
            if (escape) {
                escape = false;
                continue;
            }
            if (c == '\\' && enCadena) {
                escape = true;
                continue;
            }
            if (c == '"') {
                enCadena = !enCadena;
                continue;
            }
            if (enCadena) {
                continue;
            }
            if (c == '{') {
                if (nivel == 0) {
                    inicioObj = i;
                }
                nivel++;
            } else if (c == '}') {
                nivel--;
                if (nivel == 0 && inicioObj >= 0) {
                    if (conteo == capacidad) {
                        capacidad *= 2;
                        String[] ampliado = new String[capacidad];
                        for (int k = 0; k < conteo; k++) {
                            ampliado[k] = temporal[k];
                        }
                        temporal = ampliado;
                    }
                    temporal[conteo++] = crudo.substring(inicioObj, i + 1);
                    inicioObj = -1;
                }
            }
        }
        String[] salida = new String[conteo];
        for (int i = 0; i < conteo; i++) {
            salida[i] = temporal[i];
        }
        return salida;
    }

    /**
     * Analizador JSON ligero en Java puro que extrae el valor numérico de una clave dada.
     * Si el JSON contiene un bloque {@code "current":{...}}, prioriza la búsqueda dentro de dicho
     * bloque para evitar colisiones con las cadenas de texto de {@code "current_units"}.
     *
     * @param json documento JSON completo o parcial.
     * @param clave nombre exacto de la propiedad JSON (sin comillas).
     * @return valor numérico encontrado o {@code Double.NaN} si no existe o es nulo/no numérico.
     */
    public static double extraerValorNumericoJson(String json, String clave) {
        if (json == null || clave == null || clave.isEmpty()) {
            return Double.NaN;
        }

        String ambito = extraerSubObjetoPorClave(json, "current");
        double valor = extraerEnBloque(ambito, clave);
        if (!Double.isNaN(valor)) {
            return valor;
        }
        if (ambito != json) {
            return extraerEnBloque(json, clave);
        }
        return Double.NaN;
    }

    /**
     * Extrae la hora local actual ({@code 0..23}) desde {@code "current":{"time":"...THH:MM"}}
     * o recurre al reloj del sistema en zona {@code America/Lima}.
     *
     * @param json respuesta JSON cruda de Open-Meteo.
     * @return hora del día en base 0..23.
     */
    private static int extraerHoraActualDesdeJson(String json) {
        String ambito = extraerSubObjetoPorClave(json, "current");
        int posTime = ambito.indexOf("\"time\"");
        if (posTime >= 0) {
            int posT = ambito.indexOf('T', posTime);
            if (posT >= 0 && posT + 2 < ambito.length()) {
                char d1 = ambito.charAt(posT + 1);
                char d2 = ambito.charAt(posT + 2);
                if (d1 >= '0' && d1 <= '9' && d2 >= '0' && d2 <= '9') {
                    int hora = (d1 - '0') * 10 + (d2 - '0');
                    if (hora >= 0 && hora <= 23) {
                        return hora;
                    }
                }
            }
        }
        return LocalTime.now(ZoneId.of("America/Lima")).getHour();
    }

    /**
     * Extrae el valor máximo de un arreglo horario {@code "hourly":{"clave":[...]}} dentro de la
     * ventana activa de 3 horas {@code [horaCentro - 1, horaCentro, horaCentro + 1]}.
     *
     * @param json respuesta JSON de Open-Meteo.
     * @param clave nombre de la serie horaria.
     * @param horaCentro hora actual de referencia (0..23).
     * @return máximo dentro de la ventana de 3 horas o {@code Double.NaN} si no existe.
     */
    public static double extraerMaximoVentanaHorariaJson(String json, String clave, int horaCentro) {
        if (json == null || clave == null || clave.isEmpty()) {
            return Double.NaN;
        }
        String bloqueHorario = extraerSubObjetoPorClave(json, "hourly");
        if (bloqueHorario == json) {
            return Double.NaN;
        }
        String patron = "\"" + clave + "\"";
        int posClave = bloqueHorario.indexOf(patron);
        if (posClave < 0) {
            return Double.NaN;
        }
        int posCorchete = bloqueHorario.indexOf('[', posClave + patron.length());
        if (posCorchete < 0) {
            return Double.NaN;
        }
        int posCierre = bloqueHorario.indexOf(']', posCorchete);
        if (posCierre < 0) {
            posCierre = bloqueHorario.length();
        }
        String contenido = bloqueHorario.substring(posCorchete + 1, posCierre);
        double maximo = Double.NaN;
        int indice = 0;
        int inicio = 0;
        for (int i = 0; i <= contenido.length(); i++) {
            if (i == contenido.length() || contenido.charAt(i) == ',') {
                String token = contenido.substring(inicio, i).trim();
                if (Math.abs(indice - horaCentro) <= 1
                        && !token.isEmpty()
                        && !token.startsWith("\"")
                        && !"null".equalsIgnoreCase(token)) {
                    try {
                        double val = Double.parseDouble(token);
                        if (!Double.isNaN(val)) {
                            maximo = Double.isNaN(maximo) ? val : Math.max(maximo, val);
                        }
                    } catch (NumberFormatException ex) {
                        // Ignorar elemento no numérico
                    }
                }
                indice++;
                inicio = i + 1;
            }
        }
        return maximo;
    }

    private static double maximoValido(double a, double b) {
        if (Double.isNaN(a)) {
            return b;
        }
        if (Double.isNaN(b)) {
            return a;
        }
        return Math.max(a, b);
    }

    private static String extraerSubObjetoPorClave(String json, String nombreClave) {
        int idxClave = json.indexOf("\"" + nombreClave + "\"");
        if (idxClave < 0) {
            return json;
        }
        int idxLlaveAbierta = json.indexOf('{', idxClave);
        if (idxLlaveAbierta < 0) {
            return json;
        }
        int nivel = 0;
        for (int i = idxLlaveAbierta; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '{') {
                nivel++;
            } else if (c == '}') {
                nivel--;
                if (nivel == 0) {
                    return json.substring(idxLlaveAbierta, i + 1);
                }
            }
        }
        return json;
    }

    private static double extraerEnBloque(String bloque, String clave) {
        String patron = "\"" + clave + "\"";
        int desde = 0;
        while (desde < bloque.length()) {
            int posClave = bloque.indexOf(patron, desde);
            if (posClave < 0) {
                return Double.NaN;
            }
            int posDosPuntos = bloque.indexOf(':', posClave + patron.length());
            if (posDosPuntos < 0) {
                return Double.NaN;
            }

            int inicioValor = posDosPuntos + 1;
            while (inicioValor < bloque.length() && esEspacioJson(bloque.charAt(inicioValor))) {
                inicioValor++;
            }
            if (inicioValor >= bloque.length()) {
                return Double.NaN;
            }

            char primerChar = bloque.charAt(inicioValor);
            if (primerChar == '"' || primerChar == '{' || primerChar == '[' || primerChar == 'n') {
                // Es cadena (p.ej. unidades), objeto o null; continuar por si la clave reaparece
                desde = inicioValor + 1;
                continue;
            }

            int finValor = inicioValor;
            while (finValor < bloque.length()) {
                char c = bloque.charAt(finValor);
                if (c == ',' || c == '}' || c == ']' || esEspacioJson(c)) {
                    break;
                }
                finValor++;
            }

            String token = bloque.substring(inicioValor, finValor).trim();
            try {
                return Double.parseDouble(token);
            } catch (NumberFormatException ex) {
                desde = finValor + 1;
            }
        }
        return Double.NaN;
    }

    private static boolean esEspacioJson(char c) {
        return c == ' ' || c == '\n' || c == '\r' || c == '\t';
    }

    private static double leerConRespaldo(String json, String clave, double respaldo) {
        double valor = extraerValorNumericoJson(json, clave);
        return Double.isNaN(valor) ? respaldo : valor;
    }

    /**
     * Genera un arreglo de 8 registros hidro-climáticos realistas y diferenciados por provincia
     * (costa seca {@code 0.0 mm} y sierra andina con humedad/llovizna ligera), empleado como
     * respaldo inmediato cuando no hay conectividad externa con Open-Meteo.
     *
     * @param tsmReferencia temperatura superficial del mar frente a Paita (°C).
     * @return arreglo de 8 registros (uno por cada provincia de Piura).
     */
    public static RegistroHidroClimatico[] construirRespaldo8Provincias(double tsmReferencia) {
        LocalDate hoy = LocalDate.now();
        int anio = hoy.getYear();
        int mes = hoy.getMonthValue();
        int dia = hoy.getDayOfMonth();
        double tsmValida = (Double.isNaN(tsmReferencia) || tsmReferencia < 5.0 || tsmReferencia > 40.0)
                ? calcularTsmClimaticaEstacional(mes)
                : tsmReferencia;
        double tsmClim = calcularTsmClimaticaEstacional(mes);
        double anom = clamp(tsmValida - tsmClim, -3.0, 6.0);
        double zcit = clamp(((mes >= 1 && mes <= 4) ? 0.5 : 2.6) - Math.max(0.0, anom - 0.5) * 1.1, -6.5, 5.0);

        // Piura, Ayabaca, Huancabamba, Morropón, Paita, Sullana, Talara, Sechura
        double[] temps = {26.8, 14.8, 16.4, 27.9, 22.8, 27.4, 23.4, 23.1};
        double[] hums = {62.0, 78.0, 76.0, 58.0, 74.0, 60.0, 72.0, 73.0};
        double[] presiones = {1012.4, 735.0, 808.0, 1008.8, 1013.2, 1011.2, 1012.9, 1013.0};
        double[] lluvias = {0.0, 0.8, 0.6, 0.0, 0.0, 0.0, 0.0, 0.0};
        double[] apis = {16.0, 30.0, 28.0, 15.0, 14.0, 15.0, 13.0, 14.0};
        double[] vientos = {3.2, 2.4, 2.6, 2.8, 4.1, 3.0, 4.4, 3.9};

        RegistroHidroClimatico[] perfiles = new RegistroHidroClimatico[UBIGEOS_PROVINCIAS.length];
        for (int i = 0; i < UBIGEOS_PROVINCIAS.length; i++) {
            boolean sierra = !ES_PROVINCIA_COSTA_LLANO[i];
            double aguaPrec = clamp(16.0 + hums[i] * 0.28, 8.0, 75.0);
            double caudal = (lluvias[i] < 0.5) ? 0.5 : (2.2 + lluvias[i] * 3.5);
            RegistroHidroClimatico r = new RegistroHidroClimatico(
                    anio, mes, dia,
                    tsmValida, anom, hums[i], aguaPrec, presiones[i],
                    temps[i], sierra ? 320.0 : 160.0, vientos[i], 210.0, zcit,
                    sierra ? 0.42 : 0.22, sierra ? 1.55 : 1.0, apis[i], caudal, lluvias[i]);
            r.setPrecipitacionMensualAcumuladaMm(lluvias[i]);
            perfiles[i] = r;
        }
        return perfiles;
    }

    /**
     * Aplica diferenciación física micro-orográfica por distrito sobre arreglos paralelos de UBIGEO
     * y telemetría cuando {@code >= 2} distritos de una misma provincia comparten un valor idéntico
     * de precipitación positiva por resolución de celda ERA5/IFS. Respeta íntegramente lluvias
     * aisladas en un único distrito (como La Unión frente a Piura seco).
     *
     * @param arbol árbol territorial para resolver entidades distritales.
     * @param ubigeos arreglo paralelo de UBIGEO distritales.
     * @param registros arreglo paralelo de registros a modular in situ.
     */
    public static void diferenciarMicroclimaSiClonado(
            ArbolJerarquicoPiura arbol,
            String[] ubigeos,
            RegistroHidroClimatico[] registros) {
        if (arbol == null || ubigeos == null || registros == null || ubigeos.length != registros.length) {
            return;
        }
        NodoArbolTerritorial[] todos = arbol.obtenerNodosPorNivel(NivelJerarquia.DISTRITO);
        NodoArbolTerritorial[] alineados = new NodoArbolTerritorial[ubigeos.length];
        for (int i = 0; i < ubigeos.length; i++) {
            for (int j = 0; j < todos.length; j++) {
                if (todos[j].getEntidad().getCodigoUbigeo().equals(ubigeos[i])) {
                    alineados[i] = todos[j];
                    break;
                }
            }
        }
        diferenciarMicroclimaSiClonado(alineados, registros);
    }

    /**
     * Aplica diferenciación física micro-orográfica cuando múltiples distritos de una provincia
     * reciben un valor de lluvia positiva idéntico por compartir celda atmosférica.
     *
     * @param nodosDistritos arreglo de nodos distritales alineados con {@code registros}.
     * @param registros registros hidro-climáticos distritales.
     */
    public static void diferenciarMicroclimaSiClonado(
            NodoArbolTerritorial[] nodosDistritos,
            RegistroHidroClimatico[] registros) {
        if (nodosDistritos == null || registros == null || nodosDistritos.length != registros.length) {
            return;
        }
        int n = nodosDistritos.length;
        double[] lluviasOrig = new double[n];
        for (int i = 0; i < n; i++) {
            lluviasOrig[i] = (registros[i] != null) ? registros[i].getPrecipitacionPluvialMm() : 0.0;
        }

        for (int p = 0; p < UBIGEOS_PROVINCIAS.length; p++) {
            int[] idxProv = new int[n];
            int cantProv = 0;
            for (int i = 0; i < n; i++) {
                if (nodosDistritos[i] == null || registros[i] == null) {
                    continue;
                }
                if (indiceProvinciaPorUbigeo(nodosDistritos[i].getEntidad().getCodigoUbigeo()) == p) {
                    idxProv[cantProv++] = i;
                }
            }

            boolean[] yaProcesado = new boolean[cantProv];
            for (int a = 0; a < cantProv; a++) {
                if (yaProcesado[a]) {
                    continue;
                }
                double llBase = lluviasOrig[idxProv[a]];
                if (llBase < 0.3) {
                    continue;
                }

                int[] grupo = new int[cantProv];
                int tamGrupo = 0;
                for (int b = a; b < cantProv; b++) {
                    if (!yaProcesado[b] && Math.abs(lluviasOrig[idxProv[b]] - llBase) <= 0.02) {
                        grupo[tamGrupo++] = b;
                    }
                }
                if (tamGrupo < 2) {
                    continue;
                }

                double sumAlt = 0.0;
                double sumHum = 0.0;
                for (int g = 0; g < tamGrupo; g++) {
                    int idxReal = idxProv[grupo[g]];
                    yaProcesado[grupo[g]] = true;
                    sumAlt += nodosDistritos[idxReal].getEntidad().getAltitudMsnm();
                    sumHum += registros[idxReal].getHumedadRelativa();
                }
                double altMed = sumAlt / tamGrupo;
                double humMed = sumHum / tamGrupo;

                for (int g = 0; g < tamGrupo; g++) {
                    int idxReal = idxProv[grupo[g]];
                    EntidadTerritorial ent = nodosDistritos[idxReal].getEntidad();
                    RegistroHidroClimatico reg = registros[idxReal];

                    double dAlt = clamp((ent.getAltitudMsnm() - altMed) / Math.max(80.0, altMed + 40.0), -0.035, 0.035);
                    double dPend = clamp((ent.getPendienteTerrenoPorcentaje() - 2.5) * 0.004, -0.010, 0.015);
                    double dExp = (0.35 - ent.getFactorExposicionMarina()) * 0.025;
                    double dHum = (reg.getHumedadRelativa() - humMed) * 0.001;
                    double mod = clamp(1.0 + dAlt + dPend + dExp + dHum, 0.95, 1.05);

                    double nuevaLluvia = Math.max(0.25, Math.round(llBase * mod * 100.0) / 100.0);
                    reg.setPrecipitacionPluvialMm(nuevaLluvia);
                    reg.setPrecipitacionMensualAcumuladaMm(Math.max(reg.getPrecipitacionMensualAcumuladaMm(), nuevaLluvia));
                }
            }
        }
    }

    /**
     * Construye el respaldo hidro-climático realista e individualizado para los 65 distritos de Piura
     * cuando no existe conexión con Open-Meteo (costa/valle bajo en {@code 0.0 mm} y sierra diferenciada).
     *
     * @param nodosDistritos arreglo de nodos distritales del árbol.
     * @param tsmReferencia temperatura superficial del mar frente a Paita (°C).
     * @return arreglo paralelo de registros distritales.
     */
    public static RegistroHidroClimatico[] construirRespaldo65Distritos(
            NodoArbolTerritorial[] nodosDistritos,
            double tsmReferencia) {
        if (nodosDistritos == null) {
            return new RegistroHidroClimatico[0];
        }
        RegistroHidroClimatico[] salida = new RegistroHidroClimatico[nodosDistritos.length];
        for (int i = 0; i < nodosDistritos.length; i++) {
            EntidadTerritorial dist = nodosDistritos[i].getEntidad();
            RegistroHidroClimatico reg = construirRegistroRespaldo(dist, tsmReferencia);
            if (!esDistritoCosteroOLlano(dist)) {
                double ll = clamp(
                        0.20 + (dist.getAltitudMsnm() / 3200.0) * 0.52 + (dist.getPendienteTerrenoPorcentaje() / 100.0) * 0.14,
                        0.20,
                        0.88);
                double llRed = Math.round(ll * 100.0) / 100.0;
                reg.setPrecipitacionPluvialMm(llRed);
                reg.setPrecipitacionMensualAcumuladaMm(llRed);
                reg.setCaudalCuencaM3s(Math.max(0.5, 2.2 + llRed * 3.5));
            }
            salida[i] = reg;
        }
        return salida;
    }

    private static RegistroHidroClimatico construirRegistroRespaldo(
            EntidadTerritorial distrito,
            double tsmReferencia) {
        RegistroHidroClimatico[] perfiles = construirRespaldo8Provincias(tsmReferencia);
        int idx = indiceProvinciaPorUbigeo(distrito.getCodigoUbigeo());
        RegistroHidroClimatico base = new RegistroHidroClimatico(perfiles[idx]);
        double deltaAltKm = (distrito.getAltitudMsnm() - ALTITUDES_PROVINCIAS[idx]) / 1000.0;
        base.setTemperaturaAireC(clamp(base.getTemperaturaAireC() - 6.5 * deltaAltKm, -10.0, 45.0));
        base.setPresionAtmosfericaHpa(clamp(1012.0 * Math.exp(-distrito.getAltitudMsnm() / 8400.0), 550.0, 1050.0));
        base.setFactorOrograficoLocal(distrito.getZona().getFactorOrograficoBase());
        if (esDistritoCosteroOLlano(distrito)) {
            base.setPrecipitacionPluvialMm(0.0);
            base.setPrecipitacionMensualAcumuladaMm(0.0);
        }
        return base;
    }

    private static double calcularTsmClimaticaEstacional(int mes) {
        return Math.round((22.3 + 2.9 * Math.cos(((mes - 2.4) / 12.0) * 2.0 * Math.PI)) * 100.0) / 100.0;
    }

    private static double clamp(double valor, double min, double max) {
        if (valor < min) {
            return min;
        }
        if (valor > max) {
            return max;
        }
        return valor;
    }
}
