package pe.unp.sihcpiura.modelo;

/**
 * Representa una observación histórica o un estado simulado con las 10 variables físicas
 * del modelo hidro-climático para la Región Piura (variables oceánicas, termodinámicas,
 * barométricas, convectivas, dinámicas, sinópticas, andinas, orográficas, geotécnicas e hidrológicas).
 *
 * @author RJp
 */
public class RegistroHidroClimatico {

    // Metadatos temporales
    private int anio;
    private int mes;
    private int dia;
    private EstacionAnual estacion;

    // Variable 1 (Oceánica)
    private double temperaturaSuperficialMarTSM;
    private double anomaliaTSM;

    // Variable 2 (Termodinámica)
    private double humedadRelativa;
    private double aguaPrecipitableMm;

    // Variable 3 (Barométrica)
    private double presionAtmosfericaHpa;

    // Variable 4 (Convectiva)
    private double temperaturaAireC;
    private double energiaConvectivaCAPE;

    // Variable 5 (Viento Dinámico)
    private double convergenciaVientoMs;
    private double direccionVientoGrados;

    // Variable 6 (Sinóptica ZCIT)
    private double latitudZCIT;

    // Variable 7 (Humedad Andina)
    private double indiceTrasvaseAmazonico;

    // Variable 8 (Orografía Local)
    private double factorOrograficoLocal;

    // Variable 9 (Geotecnia de Suelo)
    private double saturacionAntecedenteSueloAPI;

    // Variable 10 (Hidrológica)
    private double caudalCuencaM3s;
    private double precipitacionPluvialMm;
    private double precipitacionMensualAcumuladaMm;

    /**
     * Constructor por defecto que inicializa un registro con condiciones neutras de referencia para Piura.
     */
    public RegistroHidroClimatico() {
        this.anio = 2025;
        this.mes = 1;
        this.dia = 1;
        this.estacion = EstacionAnual.VERANO;
        this.temperaturaSuperficialMarTSM = 23.0;
        this.anomaliaTSM = 0.0;
        this.humedadRelativa = 68.0;
        this.aguaPrecipitableMm = 32.0;
        this.presionAtmosfericaHpa = 1011.5;
        this.temperaturaAireC = 27.0;
        this.energiaConvectivaCAPE = 450.0;
        this.convergenciaVientoMs = 1.5;
        this.direccionVientoGrados = 210.0;
        this.latitudZCIT = 1.5;
        this.indiceTrasvaseAmazonico = 0.25;
        this.factorOrograficoLocal = 1.0;
        this.saturacionAntecedenteSueloAPI = 20.0;
        this.caudalCuencaM3s = 35.0;
        this.precipitacionPluvialMm = 2.0;
        this.precipitacionMensualAcumuladaMm = 16.0;
    }

    /**
     * Constructor completo con las 10 variables físicas y metadatos temporales validados.
     *
     * @param anio año de observación (1900 a 2100).
     * @param mes mes del año (1 a 12).
     * @param dia día del mes (1 a 31).
     * @param temperaturaSuperficialMarTSM TSM en grados Celsius (5 a 40).
     * @param anomaliaTSM anomalía térmica ICEN Niño 1+2 en grados Celsius (-10 a 15).
     * @param humedadRelativa humedad relativa superficial en porcentaje (0 a 100).
     * @param aguaPrecipitableMm columna total de agua precipitable en mm (&gt;= 0).
     * @param presionAtmosfericaHpa presión atmosférica en hPa (500 a 1100).
     * @param temperaturaAireC temperatura superficial del aire en °C (-20 a 55).
     * @param energiaConvectivaCAPE energía potencial convectiva disponible en J/kg (&gt;= 0).
     * @param convergenciaVientoMs convergencia horizontal de viento en m/s (-50 a 50).
     * @param direccionVientoGrados dirección azimutal del viento en grados (0 a 360).
     * @param latitudZCIT latitud media de la Zona de Convergencia Intertropical (-15 a 15).
     * @param indiceTrasvaseAmazonico índice adimensional de humedad amazónica (0.0 a 1.0).
     * @param factorOrograficoLocal factor de amplificación orográfica local (&gt; 0).
     * @param saturacionAntecedenteSueloAPI índice de saturación antecedente del suelo en % (0 a 100).
     * @param caudalCuencaM3s caudal hidrológico de cuenca en m³/s (&gt;= 0).
     * @param precipitacionPluvialMm precipitación pluvial en mm (&gt;= 0).
     */
    public RegistroHidroClimatico(
            int anio,
            int mes,
            int dia,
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
            double factorOrograficoLocal,
            double saturacionAntecedenteSueloAPI,
            double caudalCuencaM3s,
            double precipitacionPluvialMm) {
        if (anio < 1900 || anio > 2100) {
            throw new IllegalArgumentException("El año debe estar entre 1900 y 2100: " + anio);
        }
        this.anio = anio;
        if (mes < 1 || mes > 12) {
            throw new IllegalArgumentException("El mes debe estar entre 1 y 12: " + mes);
        }
        this.mes = mes;
        this.estacion = EstacionAnual.desdeMes(mes);
        if (dia < 1 || dia > 31) {
            throw new IllegalArgumentException("El día debe estar entre 1 y 31: " + dia);
        }
        this.dia = dia;
        validarRango(temperaturaSuperficialMarTSM, 5.0, 40.0, "temperaturaSuperficialMarTSM");
        this.temperaturaSuperficialMarTSM = temperaturaSuperficialMarTSM;
        validarRango(anomaliaTSM, -10.0, 15.0, "anomaliaTSM");
        this.anomaliaTSM = anomaliaTSM;
        validarRango(humedadRelativa, 0.0, 100.0, "humedadRelativa");
        this.humedadRelativa = humedadRelativa;
        validarNoNegativo(aguaPrecipitableMm, "aguaPrecipitableMm");
        this.aguaPrecipitableMm = aguaPrecipitableMm;
        validarRango(presionAtmosfericaHpa, 500.0, 1100.0, "presionAtmosfericaHpa");
        this.presionAtmosfericaHpa = presionAtmosfericaHpa;
        validarRango(temperaturaAireC, -20.0, 55.0, "temperaturaAireC");
        this.temperaturaAireC = temperaturaAireC;
        validarNoNegativo(energiaConvectivaCAPE, "energiaConvectivaCAPE");
        this.energiaConvectivaCAPE = energiaConvectivaCAPE;
        validarRango(convergenciaVientoMs, -50.0, 50.0, "convergenciaVientoMs");
        this.convergenciaVientoMs = convergenciaVientoMs;
        validarRango(direccionVientoGrados, 0.0, 360.0, "direccionVientoGrados");
        this.direccionVientoGrados = direccionVientoGrados;
        validarRango(latitudZCIT, -15.0, 15.0, "latitudZCIT");
        this.latitudZCIT = latitudZCIT;
        validarRango(indiceTrasvaseAmazonico, 0.0, 1.0, "indiceTrasvaseAmazonico");
        this.indiceTrasvaseAmazonico = indiceTrasvaseAmazonico;
        validarRango(factorOrograficoLocal, 0.1, 10.0, "factorOrograficoLocal");
        this.factorOrograficoLocal = factorOrograficoLocal;
        validarRango(saturacionAntecedenteSueloAPI, 0.0, 100.0, "saturacionAntecedenteSueloAPI");
        this.saturacionAntecedenteSueloAPI = saturacionAntecedenteSueloAPI;
        validarNoNegativo(caudalCuencaM3s, "caudalCuencaM3s");
        this.caudalCuencaM3s = caudalCuencaM3s;
        validarNoNegativo(precipitacionPluvialMm, "precipitacionPluvialMm");
        this.precipitacionPluvialMm = precipitacionPluvialMm;
        this.precipitacionMensualAcumuladaMm = precipitacionPluvialMm * 6.5;
    }

    /**
     * Constructor de copia para crear un duplicado independiente de un registro existente.
     *
     * @param origen registro fuente a clonar.
     */
    public RegistroHidroClimatico(RegistroHidroClimatico origen) {
        if (origen == null) {
            throw new IllegalArgumentException("El registro origen para copiar no puede ser nulo.");
        }
        this.anio = origen.anio;
        this.mes = origen.mes;
        this.dia = origen.dia;
        this.estacion = origen.estacion;
        this.temperaturaSuperficialMarTSM = origen.temperaturaSuperficialMarTSM;
        this.anomaliaTSM = origen.anomaliaTSM;
        this.humedadRelativa = origen.humedadRelativa;
        this.aguaPrecipitableMm = origen.aguaPrecipitableMm;
        this.presionAtmosfericaHpa = origen.presionAtmosfericaHpa;
        this.temperaturaAireC = origen.temperaturaAireC;
        this.energiaConvectivaCAPE = origen.energiaConvectivaCAPE;
        this.convergenciaVientoMs = origen.convergenciaVientoMs;
        this.direccionVientoGrados = origen.direccionVientoGrados;
        this.latitudZCIT = origen.latitudZCIT;
        this.indiceTrasvaseAmazonico = origen.indiceTrasvaseAmazonico;
        this.factorOrograficoLocal = origen.factorOrograficoLocal;
        this.saturacionAntecedenteSueloAPI = origen.saturacionAntecedenteSueloAPI;
        this.caudalCuencaM3s = origen.caudalCuencaM3s;
        this.precipitacionPluvialMm = origen.precipitacionPluvialMm;
        this.precipitacionMensualAcumuladaMm = origen.precipitacionMensualAcumuladaMm;
    }

    private static void validarRango(double valor, double minimo, double maximo, String nombreCampo) {
        if (Double.isNaN(valor) || Double.isInfinite(valor) || valor < minimo || valor > maximo) {
            throw new IllegalArgumentException(
                    nombreCampo + " fuera de rango [" + minimo + ", " + maximo + "]: " + valor);
        }
    }

    private static void validarNoNegativo(double valor, String nombreCampo) {
        if (Double.isNaN(valor) || Double.isInfinite(valor) || valor < 0.0) {
            throw new IllegalArgumentException(nombreCampo + " no puede ser negativo ni inválido: " + valor);
        }
    }

    public int getAnio() {
        return anio;
    }

    public void setAnio(int anio) {
        if (anio < 1900 || anio > 2100) {
            throw new IllegalArgumentException("El año debe estar entre 1900 y 2100: " + anio);
        }
        this.anio = anio;
    }

    public int getMes() {
        return mes;
    }

    public void setMes(int mes) {
        if (mes < 1 || mes > 12) {
            throw new IllegalArgumentException("El mes debe estar entre 1 y 12: " + mes);
        }
        this.mes = mes;
        this.estacion = EstacionAnual.desdeMes(mes);
    }

    public int getDia() {
        return dia;
    }

    public void setDia(int dia) {
        if (dia < 1 || dia > 31) {
            throw new IllegalArgumentException("El día debe estar entre 1 y 31: " + dia);
        }
        this.dia = dia;
    }

    public EstacionAnual getEstacion() {
        return estacion;
    }

    public void setEstacion(EstacionAnual estacion) {
        if (estacion == null) {
            throw new IllegalArgumentException("La estación anual no puede ser nula.");
        }
        this.estacion = estacion;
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
        validarNoNegativo(aguaPrecipitableMm, "aguaPrecipitableMm");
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
        validarNoNegativo(energiaConvectivaCAPE, "energiaConvectivaCAPE");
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

    public double getFactorOrograficoLocal() {
        return factorOrograficoLocal;
    }

    public void setFactorOrograficoLocal(double factorOrograficoLocal) {
        validarRango(factorOrograficoLocal, 0.1, 10.0, "factorOrograficoLocal");
        this.factorOrograficoLocal = factorOrograficoLocal;
    }

    public double getSaturacionAntecedenteSueloAPI() {
        return saturacionAntecedenteSueloAPI;
    }

    public void setSaturacionAntecedenteSueloAPI(double saturacionAntecedenteSueloAPI) {
        validarRango(saturacionAntecedenteSueloAPI, 0.0, 100.0, "saturacionAntecedenteSueloAPI");
        this.saturacionAntecedenteSueloAPI = saturacionAntecedenteSueloAPI;
    }

    public double getCaudalCuencaM3s() {
        return caudalCuencaM3s;
    }

    public void setCaudalCuencaM3s(double caudalCuencaM3s) {
        validarNoNegativo(caudalCuencaM3s, "caudalCuencaM3s");
        this.caudalCuencaM3s = caudalCuencaM3s;
    }

    public double getPrecipitacionPluvialMm() {
        return precipitacionPluvialMm;
    }

    public void setPrecipitacionPluvialMm(double precipitacionPluvialMm) {
        validarNoNegativo(precipitacionPluvialMm, "precipitacionPluvialMm");
        this.precipitacionPluvialMm = precipitacionPluvialMm;
    }

    public double getPrecipitacionMensualAcumuladaMm() {
        return precipitacionMensualAcumuladaMm;
    }

    public void setPrecipitacionMensualAcumuladaMm(double precipitacionMensualAcumuladaMm) {
        validarNoNegativo(precipitacionMensualAcumuladaMm, "precipitacionMensualAcumuladaMm");
        this.precipitacionMensualAcumuladaMm = precipitacionMensualAcumuladaMm;
    }

    /**
     * Devuelve la fecha del registro en formato ISO simplificado {@code AAAA-MM-DD}.
     *
     * @return fecha formateada sin depender de utilidades externas.
     */
    public String obtenerFechaFormateada() {
        String mesTexto = (mes < 10 ? "0" : "") + mes;
        String diaTexto = (dia < 10 ? "0" : "") + dia;
        return anio + "-" + mesTexto + "-" + diaTexto;
    }

    @Override
    public String toString() {
        return "RegistroHidroClimatico{"
                + "fecha=" + obtenerFechaFormateada()
                + ", estacion=" + estacion
                + ", TSM=" + redondear(temperaturaSuperficialMarTSM) + "°C"
                + " (anom=" + redondear(anomaliaTSM) + "°C)"
                + ", HR=" + redondear(humedadRelativa) + "%"
                + ", presion=" + redondear(presionAtmosfericaHpa) + "hPa"
                + ", CAPE=" + redondear(energiaConvectivaCAPE) + "J/kg"
                + ", lluvia=" + redondear(precipitacionPluvialMm) + "mm"
                + ", caudal=" + redondear(caudalCuencaM3s) + "m3/s"
                + "}";
    }

    private static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
