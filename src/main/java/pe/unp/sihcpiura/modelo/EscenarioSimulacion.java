package pe.unp.sihcpiura.modelo;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Instantánea completa de una corrida de simulación hidro-climática para la Región Piura,
 * utilizada en la pila LIFO de escenarios simulados para comparación e historial de decisiones.
 *
 * @author RJp
 */
public class EscenarioSimulacion {

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private String nombreEscenario;
    private int mesSeleccionado;
    private EstacionAnual estacionSeleccionada;

    // Parámetros de entrada de las 10 variables físicas
    private double temperaturaSuperficialMarTSM;
    private double anomaliaTSM;
    private double humedadRelativa;
    private double aguaPrecipitableMm;
    private double presionAtmosfericaHpa;
    private double temperaturaAireC;
    private double energiaConvectivaCAPE;
    private double convergenciaVientoMs;
    private double direccionVientoGrados;
    private double latitudZCIT;
    private double indiceTrasvaseAmazonico;
    private double factorOrograficoBase;
    private double saturacionAntecedenteSueloAPI;
    private double caudalBaseCuencaM3s;

    // Resumen regional resultante
    private double precipitacionPromedioRegionalMm;
    private int totalAlertasRojasActivas;
    private int totalAlertasNaranjasActivas;
    private String marcaTemporal;

    /**
     * Constructor por defecto que inicializa la marca temporal actual y valores base neutros.
     */
    public EscenarioSimulacion() {
        this.nombreEscenario = "Escenario Base";
        this.mesSeleccionado = 2;
        this.estacionSeleccionada = EstacionAnual.VERANO;
        this.temperaturaSuperficialMarTSM = 25.0;
        this.anomaliaTSM = 0.5;
        this.humedadRelativa = 72.0;
        this.aguaPrecipitableMm = 38.0;
        this.presionAtmosfericaHpa = 1010.5;
        this.temperaturaAireC = 28.5;
        this.energiaConvectivaCAPE = 750.0;
        this.convergenciaVientoMs = 2.2;
        this.direccionVientoGrados = 225.0;
        this.latitudZCIT = 0.5;
        this.indiceTrasvaseAmazonico = 0.35;
        this.factorOrograficoBase = 1.0;
        this.saturacionAntecedenteSueloAPI = 35.0;
        this.caudalBaseCuencaM3s = 120.0;
        this.precipitacionPromedioRegionalMm = 0.0;
        this.totalAlertasRojasActivas = 0;
        this.totalAlertasNaranjasActivas = 0;
        this.marcaTemporal = LocalDateTime.now().format(FORMATO_FECHA);
    }

    /**
     * Constructor completo para registrar un escenario simulado y su resumen regional.
     *
     * @param nombreEscenario etiqueta descriptiva del escenario.
     * @param mesSeleccionado mes objetivo (1 a 12).
     * @param temperaturaSuperficialMarTSM TSM en °C.
     * @param anomaliaTSM anomalía térmica ICEN en °C.
     * @param humedadRelativa humedad relativa en %.
     * @param aguaPrecipitableMm agua precipitable en mm.
     * @param presionAtmosfericaHpa presión atmosférica en hPa.
     * @param temperaturaAireC temperatura del aire en °C.
     * @param energiaConvectivaCAPE CAPE en J/kg.
     * @param convergenciaVientoMs convergencia de viento en m/s.
     * @param direccionVientoGrados dirección del viento en grados (0 a 360).
     * @param latitudZCIT latitud de la ZCIT en grados.
     * @param indiceTrasvaseAmazonico índice de humedad amazónica (0.0 a 1.0).
     * @param factorOrograficoBase factor orográfico regional de partida.
     * @param saturacionAntecedenteSueloAPI saturación antecedente API en %.
     * @param caudalBaseCuencaM3s caudal base regional en m³/s.
     * @param precipitacionPromedioRegionalMm lluvia promedio regional calculada en mm.
     * @param totalAlertasRojasActivas cantidad de alertas rojas activas.
     * @param totalAlertasNaranjasActivas cantidad de alertas naranjas activas.
     * @param marcaTemporal marca de tiempo legible (si es nula o vacía se genera automáticamente).
     */
    public EscenarioSimulacion(
            String nombreEscenario,
            int mesSeleccionado,
            double temperaturaSuperficialMarTSM,
            double anomaliaTSM,
            double humedadRelativa,
            double aguaPrecipitableMm,
            double presionAtmosfericaHpa,
            double temperaturaAireC,
            double energiaConvectivaCAPE,
            double convergenciaVientoMs,
            double direccionVientoGrados,
            double latitudZCIT,
            double indiceTrasvaseAmazonico,
            double factorOrograficoBase,
            double saturacionAntecedenteSueloAPI,
            double caudalBaseCuencaM3s,
            double precipitacionPromedioRegionalMm,
            int totalAlertasRojasActivas,
            int totalAlertasNaranjasActivas,
            String marcaTemporal) {
        if (nombreEscenario == null || nombreEscenario.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del escenario no puede ser nulo ni vacío.");
        }
        this.nombreEscenario = nombreEscenario.trim();
        if (mesSeleccionado < 1 || mesSeleccionado > 12) {
            throw new IllegalArgumentException("El mes seleccionado debe estar entre 1 y 12: " + mesSeleccionado);
        }
        this.mesSeleccionado = mesSeleccionado;
        this.estacionSeleccionada = EstacionAnual.desdeMes(mesSeleccionado);
        validarRango(temperaturaSuperficialMarTSM, 5.0, 40.0, "temperaturaSuperficialMarTSM");
        this.temperaturaSuperficialMarTSM = temperaturaSuperficialMarTSM;
        validarRango(anomaliaTSM, -10.0, 15.0, "anomaliaTSM");
        this.anomaliaTSM = anomaliaTSM;
        validarRango(humedadRelativa, 0.0, 100.0, "humedadRelativa");
        this.humedadRelativa = humedadRelativa;
        validarRango(aguaPrecipitableMm, 0.0, 200.0, "aguaPrecipitableMm");
        this.aguaPrecipitableMm = aguaPrecipitableMm;
        validarRango(presionAtmosfericaHpa, 500.0, 1100.0, "presionAtmosfericaHpa");
        this.presionAtmosfericaHpa = presionAtmosfericaHpa;
        validarRango(temperaturaAireC, -20.0, 55.0, "temperaturaAireC");
        this.temperaturaAireC = temperaturaAireC;
        validarRango(energiaConvectivaCAPE, 0.0, 10000.0, "energiaConvectivaCAPE");
        this.energiaConvectivaCAPE = energiaConvectivaCAPE;
        validarRango(convergenciaVientoMs, -50.0, 50.0, "convergenciaVientoMs");
        this.convergenciaVientoMs = convergenciaVientoMs;
        validarRango(direccionVientoGrados, 0.0, 360.0, "direccionVientoGrados");
        this.direccionVientoGrados = direccionVientoGrados;
        validarRango(latitudZCIT, -15.0, 15.0, "latitudZCIT");
        this.latitudZCIT = latitudZCIT;
        validarRango(indiceTrasvaseAmazonico, 0.0, 1.0, "indiceTrasvaseAmazonico");
        this.indiceTrasvaseAmazonico = indiceTrasvaseAmazonico;
        validarRango(factorOrograficoBase, 0.1, 10.0, "factorOrograficoBase");
        this.factorOrograficoBase = factorOrograficoBase;
        validarRango(saturacionAntecedenteSueloAPI, 0.0, 100.0, "saturacionAntecedenteSueloAPI");
        this.saturacionAntecedenteSueloAPI = saturacionAntecedenteSueloAPI;
        validarRango(caudalBaseCuencaM3s, 0.0, 50000.0, "caudalBaseCuencaM3s");
        this.caudalBaseCuencaM3s = caudalBaseCuencaM3s;
        if (Double.isNaN(precipitacionPromedioRegionalMm) || Double.isInfinite(precipitacionPromedioRegionalMm)
                || precipitacionPromedioRegionalMm < 0.0) {
            throw new IllegalArgumentException("La precipitación promedio regional no puede ser negativa.");
        }
        this.precipitacionPromedioRegionalMm = precipitacionPromedioRegionalMm;
        if (totalAlertasRojasActivas < 0) {
            throw new IllegalArgumentException("El total de alertas rojas no puede ser negativo.");
        }
        this.totalAlertasRojasActivas = totalAlertasRojasActivas;
        if (totalAlertasNaranjasActivas < 0) {
            throw new IllegalArgumentException("El total de alertas naranjas no puede ser negativo.");
        }
        this.totalAlertasNaranjasActivas = totalAlertasNaranjasActivas;
        if (marcaTemporal == null || marcaTemporal.trim().isEmpty()) {
            this.marcaTemporal = LocalDateTime.now().format(FORMATO_FECHA);
        } else {
            this.marcaTemporal = marcaTemporal.trim();
        }
    }

    private static void validarRango(double valor, double min, double max, String campo) {
        if (Double.isNaN(valor) || Double.isInfinite(valor) || valor < min || valor > max) {
            throw new IllegalArgumentException(campo + " fuera de rango [" + min + ", " + max + "]: " + valor);
        }
    }

    public String getNombreEscenario() {
        return nombreEscenario;
    }

    public void setNombreEscenario(String nombreEscenario) {
        if (nombreEscenario == null || nombreEscenario.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del escenario no puede ser nulo ni vacío.");
        }
        this.nombreEscenario = nombreEscenario.trim();
    }

    public int getMesSeleccionado() {
        return mesSeleccionado;
    }

    public void setMesSeleccionado(int mesSeleccionado) {
        if (mesSeleccionado < 1 || mesSeleccionado > 12) {
            throw new IllegalArgumentException("El mes seleccionado debe estar entre 1 y 12: " + mesSeleccionado);
        }
        this.mesSeleccionado = mesSeleccionado;
        this.estacionSeleccionada = EstacionAnual.desdeMes(mesSeleccionado);
    }

    public EstacionAnual getEstacionSeleccionada() {
        return estacionSeleccionada;
    }

    public void setEstacionSeleccionada(EstacionAnual estacionSeleccionada) {
        if (estacionSeleccionada == null) {
            throw new IllegalArgumentException("La estación seleccionada no puede ser nula.");
        }
        this.estacionSeleccionada = estacionSeleccionada;
    }

    public double getTemperaturaSuperficialMarTSM() {
        return temperaturaSuperficialMarTSM;
    }

    public void setTemperaturaSuperficialMarTSM(double temperaturaSuperficialMarTSM) {
        validarRango(temperaturaSuperficialMarTSM, 5.0, 40.0, "temperaturaSuperficialMarTSM");
        this.temperaturaSuperficialMarTSM = temperaturaSuperficialMarTSM;
    }

    public double getAnomaliaTSM() {
        return anomaliaTSM;
    }

    public void setAnomaliaTSM(double anomaliaTSM) {
        validarRango(anomaliaTSM, -10.0, 15.0, "anomaliaTSM");
        this.anomaliaTSM = anomaliaTSM;
    }

    public double getHumedadRelativa() {
        return humedadRelativa;
    }

    public void setHumedadRelativa(double humedadRelativa) {
        validarRango(humedadRelativa, 0.0, 100.0, "humedadRelativa");
        this.humedadRelativa = humedadRelativa;
    }

    public double getAguaPrecipitableMm() {
        return aguaPrecipitableMm;
    }

    public void setAguaPrecipitableMm(double aguaPrecipitableMm) {
        validarRango(aguaPrecipitableMm, 0.0, 200.0, "aguaPrecipitableMm");
        this.aguaPrecipitableMm = aguaPrecipitableMm;
    }

    public double getPresionAtmosfericaHpa() {
        return presionAtmosfericaHpa;
    }

    public void setPresionAtmosfericaHpa(double presionAtmosfericaHpa) {
        validarRango(presionAtmosfericaHpa, 500.0, 1100.0, "presionAtmosfericaHpa");
        this.presionAtmosfericaHpa = presionAtmosfericaHpa;
    }

    public double getTemperaturaAireC() {
        return temperaturaAireC;
    }

    public void setTemperaturaAireC(double temperaturaAireC) {
        validarRango(temperaturaAireC, -20.0, 55.0, "temperaturaAireC");
        this.temperaturaAireC = temperaturaAireC;
    }

    public double getEnergiaConvectivaCAPE() {
        return energiaConvectivaCAPE;
    }

    public void setEnergiaConvectivaCAPE(double energiaConvectivaCAPE) {
        validarRango(energiaConvectivaCAPE, 0.0, 10000.0, "energiaConvectivaCAPE");
        this.energiaConvectivaCAPE = energiaConvectivaCAPE;
    }

    public double getConvergenciaVientoMs() {
        return convergenciaVientoMs;
    }

    public void setConvergenciaVientoMs(double convergenciaVientoMs) {
        validarRango(convergenciaVientoMs, -50.0, 50.0, "convergenciaVientoMs");
        this.convergenciaVientoMs = convergenciaVientoMs;
    }

    public double getDireccionVientoGrados() {
        return direccionVientoGrados;
    }

    public void setDireccionVientoGrados(double direccionVientoGrados) {
        validarRango(direccionVientoGrados, 0.0, 360.0, "direccionVientoGrados");
        this.direccionVientoGrados = direccionVientoGrados;
    }

    public double getLatitudZCIT() {
        return latitudZCIT;
    }

    public void setLatitudZCIT(double latitudZCIT) {
        validarRango(latitudZCIT, -15.0, 15.0, "latitudZCIT");
        this.latitudZCIT = latitudZCIT;
    }

    public double getIndiceTrasvaseAmazonico() {
        return indiceTrasvaseAmazonico;
    }

    public void setIndiceTrasvaseAmazonico(double indiceTrasvaseAmazonico) {
        validarRango(indiceTrasvaseAmazonico, 0.0, 1.0, "indiceTrasvaseAmazonico");
        this.indiceTrasvaseAmazonico = indiceTrasvaseAmazonico;
    }

    public double getFactorOrograficoBase() {
        return factorOrograficoBase;
    }

    public void setFactorOrograficoBase(double factorOrograficoBase) {
        validarRango(factorOrograficoBase, 0.1, 10.0, "factorOrograficoBase");
        this.factorOrograficoBase = factorOrograficoBase;
    }

    public double getSaturacionAntecedenteSueloAPI() {
        return saturacionAntecedenteSueloAPI;
    }

    public void setSaturacionAntecedenteSueloAPI(double saturacionAntecedenteSueloAPI) {
        validarRango(saturacionAntecedenteSueloAPI, 0.0, 100.0, "saturacionAntecedenteSueloAPI");
        this.saturacionAntecedenteSueloAPI = saturacionAntecedenteSueloAPI;
    }

    public double getCaudalBaseCuencaM3s() {
        return caudalBaseCuencaM3s;
    }

    public void setCaudalBaseCuencaM3s(double caudalBaseCuencaM3s) {
        validarRango(caudalBaseCuencaM3s, 0.0, 50000.0, "caudalBaseCuencaM3s");
        this.caudalBaseCuencaM3s = caudalBaseCuencaM3s;
    }

    public double getPrecipitacionPromedioRegionalMm() {
        return precipitacionPromedioRegionalMm;
    }

    public void setPrecipitacionPromedioRegionalMm(double precipitacionPromedioRegionalMm) {
        if (Double.isNaN(precipitacionPromedioRegionalMm) || Double.isInfinite(precipitacionPromedioRegionalMm)
                || precipitacionPromedioRegionalMm < 0.0) {
            throw new IllegalArgumentException("La precipitación promedio regional no puede ser negativa.");
        }
        this.precipitacionPromedioRegionalMm = precipitacionPromedioRegionalMm;
    }

    public int getTotalAlertasRojasActivas() {
        return totalAlertasRojasActivas;
    }

    public void setTotalAlertasRojasActivas(int totalAlertasRojasActivas) {
        if (totalAlertasRojasActivas < 0) {
            throw new IllegalArgumentException("El total de alertas rojas no puede ser negativo.");
        }
        this.totalAlertasRojasActivas = totalAlertasRojasActivas;
    }

    public int getTotalAlertasNaranjasActivas() {
        return totalAlertasNaranjasActivas;
    }

    public void setTotalAlertasNaranjasActivas(int totalAlertasNaranjasActivas) {
        if (totalAlertasNaranjasActivas < 0) {
            throw new IllegalArgumentException("El total de alertas naranjas no puede ser negativo.");
        }
        this.totalAlertasNaranjasActivas = totalAlertasNaranjasActivas;
    }

    public String getMarcaTemporal() {
        return marcaTemporal;
    }

    public void setMarcaTemporal(String marcaTemporal) {
        if (marcaTemporal == null || marcaTemporal.trim().isEmpty()) {
            throw new IllegalArgumentException("La marca temporal no puede ser nula ni vacía.");
        }
        this.marcaTemporal = marcaTemporal.trim();
    }

    /**
     * Construye un {@link RegistroHidroClimatico} base a partir de los parámetros de entrada del escenario.
     *
     * @param anio año de referencia de la simulación.
     * @param dia día de referencia de la simulación.
     * @return registro listo para propagación territorial.
     */
    public RegistroHidroClimatico generarRegistroParametrosBase(int anio, int dia) {
        return new RegistroHidroClimatico(
                anio,
                mesSeleccionado,
                dia,
                temperaturaSuperficialMarTSM,
                anomaliaTSM,
                humedadRelativa,
                aguaPrecipitableMm,
                presionAtmosfericaHpa,
                temperaturaAireC,
                energiaConvectivaCAPE,
                convergenciaVientoMs,
                direccionVientoGrados,
                latitudZCIT,
                indiceTrasvaseAmazonico,
                factorOrograficoBase,
                saturacionAntecedenteSueloAPI,
                caudalBaseCuencaM3s,
                precipitacionPromedioRegionalMm
        );
    }

    @Override
    public String toString() {
        return "Escenario[" + nombreEscenario
                + " | Mes=" + EstacionAnual.obtenerNombreMes(mesSeleccionado)
                + " (" + estacionSeleccionada.getEtiqueta() + ")"
                + " | TSM=" + redondear(temperaturaSuperficialMarTSM) + "°C"
                + " (+" + redondear(anomaliaTSM) + "°C)"
                + " | LluviaProm=" + redondear(precipitacionPromedioRegionalMm) + "mm"
                + " | Rojas=" + totalAlertasRojasActivas
                + " | Naranjas=" + totalAlertasNaranjasActivas
                + " | Fecha=" + marcaTemporal + "]";
    }

    private static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
