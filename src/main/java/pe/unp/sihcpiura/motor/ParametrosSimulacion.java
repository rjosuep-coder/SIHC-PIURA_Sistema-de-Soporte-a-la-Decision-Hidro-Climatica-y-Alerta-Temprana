package pe.unp.sihcpiura.motor;

import pe.unp.sihcpiura.datos.ClienteTelemetriaOpenMeteo;
import pe.unp.sihcpiura.modelo.EscenarioSimulacion;
import pe.unp.sihcpiura.modelo.EstacionAnual;
import pe.unp.sihcpiura.modelo.ModoTemporalSimulacion;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;

/**
 * Encapsula la configuración completa de una corrida de simulación hidro-climática
 * (por mes específico o por estación anual) junto con los controles de las 10 variables físicas
 * y el estado inicial de almacenamiento de embalses regionales.
 *
 * @author RJp
 */
public class ParametrosSimulacion {

    private String nombreEscenario;
    private boolean modoPorMes;
    private ModoTemporalSimulacion modoTemporal;
    private int diaInicio;
    private int mesInicio;
    private int totalDiasSimulacion;
    private boolean modoTiempoRealEnVivo;
    private double precipitacionObservadaEnVivoMm;
    private RegistroHidroClimatico[] telemetriaEnVivoPorProvincia;
    private String[] ubigeosTelemetria65;
    private RegistroHidroClimatico[] registrosTelemetria65;
    private int mesObjetivo;
    private EstacionAnual estacionObjetivo;

    // 10 controles físicos de entrada
    private double tsmCostaC;
    private double anomaliaTsmC;
    private double humedadRelativaBasePorc;
    private double presionAtmosfericaHpa;
    private double temperaturaAireCostaC;
    private double energiaConvectivaBaseCAPE;
    private double convergenciaVientoMs;
    private double direccionVientoGrados;
    private double latitudZCIT;
    private double indiceTrasvaseAmazonico;
    private double multiplicadorOrografico;
    private double saturacionAntecedenteSueloAPI;
    private double porcentajeLlenadoEmbalses;

    /**
     * Constructor por defecto con parámetros neutros estacionales para el mes de febrero.
     */
    public ParametrosSimulacion() {
        this.nombreEscenario = "Condición Normal Estacional";
        this.modoPorMes = true;
        this.modoTemporal = ModoTemporalSimulacion.MES_COMPLETO;
        this.diaInicio = 1;
        this.mesInicio = 2;
        this.totalDiasSimulacion = 30;
        this.mesObjetivo = 2;
        this.estacionObjetivo = EstacionAnual.VERANO;
        this.tsmCostaC = 24.8;
        this.anomaliaTsmC = 0.1;
        this.humedadRelativaBasePorc = 70.0;
        this.presionAtmosfericaHpa = 1011.5;
        this.temperaturaAireCostaC = 28.0;
        this.energiaConvectivaBaseCAPE = 520.0;
        this.convergenciaVientoMs = 1.8;
        this.direccionVientoGrados = 210.0;
        this.latitudZCIT = 1.2;
        this.indiceTrasvaseAmazonico = 0.28;
        this.multiplicadorOrografico = 1.0;
        this.saturacionAntecedenteSueloAPI = 26.0;
        this.porcentajeLlenadoEmbalses = 62.0;
    }

    /**
     * Constructor completo con validación estricta de rangos físicos.
     *
     * @param nombreEscenario nombre descriptivo del escenario.
     * @param modoPorMes {@code true} para filtrar línea base por mes; {@code false} por estación anual.
     * @param mesObjetivo mes objetivo (1 a 12).
     * @param estacionObjetivo estación objetivo (si {@code modoPorMes == false}).
     * @param tsmCostaC temperatura superficial del mar en costa Piura (17 a 31 °C).
     * @param anomaliaTsmC anomalía térmica ICEN Niño 1+2 (-3 a +6 °C).
     * @param humedadRelativaBasePorc humedad relativa base (35 a 100 %).
     * @param presionAtmosfericaHpa presión atmosférica en costa (995 a 1018 hPa).
     * @param temperaturaAireCostaC temperatura superficial del aire en costa (14 a 38 °C).
     * @param energiaConvectivaBaseCAPE CAPE base regional (0 a 4000 J/kg).
     * @param convergenciaVientoMs velocidad de convergencia de viento (0 a 25 m/s).
     * @param direccionVientoGrados dirección azimutal del viento (0 a 360°).
     * @param latitudZCIT latitud sinóptica de la ZCIT (-6.5 a +5.0°).
     * @param indiceTrasvaseAmazonico aporte de humedad amazónica (0.0 a 1.0).
     * @param multiplicadorOrografico multiplicador de forzamiento orográfico (0.5 a 2.0).
     * @param saturacionAntecedenteSueloAPI saturación antecedente del suelo API (0 a 100 %).
     * @param porcentajeLlenadoEmbalses nivel inicial de Poechos/San Lorenzo (10 a 100 %).
     */
    public ParametrosSimulacion(
            String nombreEscenario,
            boolean modoPorMes,
            int mesObjetivo,
            EstacionAnual estacionObjetivo,
            double tsmCostaC,
            double anomaliaTsmC,
            double humedadRelativaBasePorc,
            double presionAtmosfericaHpa,
            double temperaturaAireCostaC,
            double energiaConvectivaBaseCAPE,
            double convergenciaVientoMs,
            double direccionVientoGrados,
            double latitudZCIT,
            double indiceTrasvaseAmazonico,
            double multiplicadorOrografico,
            double saturacionAntecedenteSueloAPI,
            double porcentajeLlenadoEmbalses) {
        if (nombreEscenario == null || nombreEscenario.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del escenario no puede ser nulo ni vacío.");
        }
        this.nombreEscenario = nombreEscenario.trim();
        this.modoPorMes = modoPorMes;
        if (mesObjetivo < 1 || mesObjetivo > 12) {
            throw new IllegalArgumentException("El mes objetivo debe estar entre 1 y 12: " + mesObjetivo);
        }
        this.mesObjetivo = mesObjetivo;
        this.estacionObjetivo = (estacionObjetivo != null) ? estacionObjetivo : EstacionAnual.desdeMes(mesObjetivo);
        if (modoPorMes) {
            this.modoTemporal = ModoTemporalSimulacion.MES_COMPLETO;
            this.diaInicio = 1;
            this.mesInicio = this.mesObjetivo;
            this.totalDiasSimulacion = 30;
        } else {
            this.modoTemporal = ModoTemporalSimulacion.ESTACION_COMPLETA;
            int[] inicioEst = EstacionAnual.fechaInicioPorEstacion(this.estacionObjetivo);
            this.diaInicio = inicioEst[0];
            this.mesInicio = inicioEst[1];
            this.totalDiasSimulacion = 90;
        }

        validarRango(tsmCostaC, 17.0, 31.0, "tsmCostaC");
        this.tsmCostaC = tsmCostaC;
        validarRango(anomaliaTsmC, -3.0, 6.0, "anomaliaTsmC");
        this.anomaliaTsmC = anomaliaTsmC;
        validarRango(humedadRelativaBasePorc, 35.0, 100.0, "humedadRelativaBasePorc");
        this.humedadRelativaBasePorc = humedadRelativaBasePorc;
        validarRango(presionAtmosfericaHpa, 995.0, 1018.0, "presionAtmosfericaHpa");
        this.presionAtmosfericaHpa = presionAtmosfericaHpa;
        validarRango(temperaturaAireCostaC, 14.0, 38.0, "temperaturaAireCostaC");
        this.temperaturaAireCostaC = temperaturaAireCostaC;
        validarRango(energiaConvectivaBaseCAPE, 0.0, 4000.0, "energiaConvectivaBaseCAPE");
        this.energiaConvectivaBaseCAPE = energiaConvectivaBaseCAPE;
        validarRango(convergenciaVientoMs, 0.0, 25.0, "convergenciaVientoMs");
        this.convergenciaVientoMs = convergenciaVientoMs;
        validarRango(direccionVientoGrados, 0.0, 360.0, "direccionVientoGrados");
        this.direccionVientoGrados = direccionVientoGrados;
        validarRango(latitudZCIT, -6.5, 5.0, "latitudZCIT");
        this.latitudZCIT = latitudZCIT;
        validarRango(indiceTrasvaseAmazonico, 0.0, 1.0, "indiceTrasvaseAmazonico");
        this.indiceTrasvaseAmazonico = indiceTrasvaseAmazonico;
        validarRango(multiplicadorOrografico, 0.5, 2.0, "multiplicadorOrografico");
        this.multiplicadorOrografico = multiplicadorOrografico;
        validarRango(saturacionAntecedenteSueloAPI, 0.0, 100.0, "saturacionAntecedenteSueloAPI");
        this.saturacionAntecedenteSueloAPI = saturacionAntecedenteSueloAPI;
        validarRango(porcentajeLlenadoEmbalses, 10.0, 100.0, "porcentajeLlenadoEmbalses");
        this.porcentajeLlenadoEmbalses = porcentajeLlenadoEmbalses;
    }

    /**
     * Constructor de copia independiente.
     *
     * @param origen parámetros origen a clonar.
     */
    public ParametrosSimulacion(ParametrosSimulacion origen) {
        if (origen == null) {
            throw new IllegalArgumentException("Los parámetros origen no pueden ser nulos.");
        }
        this.nombreEscenario = origen.nombreEscenario;
        this.modoPorMes = origen.modoPorMes;
        this.modoTemporal = origen.modoTemporal;
        this.diaInicio = origen.diaInicio;
        this.mesInicio = origen.mesInicio;
        this.totalDiasSimulacion = origen.totalDiasSimulacion;
        this.modoTiempoRealEnVivo = origen.modoTiempoRealEnVivo;
        this.precipitacionObservadaEnVivoMm = origen.precipitacionObservadaEnVivoMm;
        if (origen.telemetriaEnVivoPorProvincia != null) {
            this.telemetriaEnVivoPorProvincia =
                    new RegistroHidroClimatico[origen.telemetriaEnVivoPorProvincia.length];
            for (int i = 0; i < origen.telemetriaEnVivoPorProvincia.length; i++) {
                if (origen.telemetriaEnVivoPorProvincia[i] != null) {
                    this.telemetriaEnVivoPorProvincia[i] =
                            new RegistroHidroClimatico(origen.telemetriaEnVivoPorProvincia[i]);
                }
            }
        }
        if (origen.ubigeosTelemetria65 != null && origen.registrosTelemetria65 != null) {
            this.ubigeosTelemetria65 = new String[origen.ubigeosTelemetria65.length];
            this.registrosTelemetria65 = new RegistroHidroClimatico[origen.registrosTelemetria65.length];
            for (int i = 0; i < origen.ubigeosTelemetria65.length; i++) {
                this.ubigeosTelemetria65[i] = origen.ubigeosTelemetria65[i];
                if (i < origen.registrosTelemetria65.length && origen.registrosTelemetria65[i] != null) {
                    this.registrosTelemetria65[i] = new RegistroHidroClimatico(origen.registrosTelemetria65[i]);
                }
            }
        }
        this.mesObjetivo = origen.mesObjetivo;
        this.estacionObjetivo = origen.estacionObjetivo;
        this.tsmCostaC = origen.tsmCostaC;
        this.anomaliaTsmC = origen.anomaliaTsmC;
        this.humedadRelativaBasePorc = origen.humedadRelativaBasePorc;
        this.presionAtmosfericaHpa = origen.presionAtmosfericaHpa;
        this.temperaturaAireCostaC = origen.temperaturaAireCostaC;
        this.energiaConvectivaBaseCAPE = origen.energiaConvectivaBaseCAPE;
        this.convergenciaVientoMs = origen.convergenciaVientoMs;
        this.direccionVientoGrados = origen.direccionVientoGrados;
        this.latitudZCIT = origen.latitudZCIT;
        this.indiceTrasvaseAmazonico = origen.indiceTrasvaseAmazonico;
        this.multiplicadorOrografico = origen.multiplicadorOrografico;
        this.saturacionAntecedenteSueloAPI = origen.saturacionAntecedenteSueloAPI;
        this.porcentajeLlenadoEmbalses = origen.porcentajeLlenadoEmbalses;
    }

    /**
     * Construye parámetros de simulación en modo mensual directamente desde un {@link EscenarioSimulacion} predefinido.
     *
     * @param preset escenario base del catálogo real.
     * @return parámetros listos para ejecutar en el controlador.
     */
    public static ParametrosSimulacion desdeEscenario(EscenarioSimulacion preset) {
        if (preset == null) {
            throw new IllegalArgumentException("El escenario predefinido no puede ser nulo.");
        }
        double embalsesSugerido = clamp(32.0 + preset.getSaturacionAntecedenteSueloAPI() * 0.65, 15.0, 96.0);
        return desdeEscenarioPorMes(preset, preset.getMesSeleccionado(), embalsesSugerido);
    }

    /**
     * Construye parámetros en modo mensual ({@code modoPorMes = true}) a partir de un escenario predefinido.
     *
     * @param preset escenario de referencia.
     * @param mesObjetivo mes (1 a 12).
     * @param porcentajeEmbalses porcentaje inicial de llenado en Poechos y San Lorenzo (10 a 100).
     * @return parámetros configurados para consulta mensual.
     */
    public static ParametrosSimulacion desdeEscenarioPorMes(
            EscenarioSimulacion preset,
            int mesObjetivo,
            double porcentajeEmbalses) {
        if (preset == null) {
            throw new IllegalArgumentException("El escenario predefinido no puede ser nulo.");
        }
        return new ParametrosSimulacion(
                preset.getNombreEscenario(),
                true,
                mesObjetivo,
                EstacionAnual.desdeMes(mesObjetivo),
                clamp(preset.getTemperaturaSuperficialMarTSM(), 17.0, 31.0),
                clamp(preset.getAnomaliaTSM(), -3.0, 6.0),
                clamp(preset.getHumedadRelativa(), 35.0, 100.0),
                clamp(preset.getPresionAtmosfericaHpa(), 995.0, 1018.0),
                clamp(preset.getTemperaturaAireC(), 14.0, 38.0),
                clamp(preset.getEnergiaConvectivaCAPE(), 0.0, 4000.0),
                clamp(preset.getConvergenciaVientoMs(), 0.0, 25.0),
                clamp(preset.getDireccionVientoGrados(), 0.0, 360.0),
                clamp(preset.getLatitudZCIT(), -6.5, 5.0),
                clamp(preset.getIndiceTrasvaseAmazonico(), 0.0, 1.0),
                clamp(preset.getFactorOrograficoBase(), 0.5, 2.0),
                clamp(preset.getSaturacionAntecedenteSueloAPI(), 0.0, 100.0),
                clamp(porcentajeEmbalses, 10.0, 100.0)
        );
    }

    /**
     * Construye parámetros en modo estacional ({@code modoPorMes = false}) a partir de un escenario predefinido.
     *
     * @param preset escenario de referencia.
     * @param estacionObjetivo estación anual a evaluar.
     * @param porcentajeEmbalses porcentaje inicial de llenado en Poechos y San Lorenzo (10 a 100).
     * @return parámetros configurados para consulta estacional.
     */
    public static ParametrosSimulacion desdeEscenarioPorEstacion(
            EscenarioSimulacion preset,
            EstacionAnual estacionObjetivo,
            double porcentajeEmbalses) {
        if (preset == null) {
            throw new IllegalArgumentException("El escenario predefinido no puede ser nulo.");
        }
        if (estacionObjetivo == null) {
            throw new IllegalArgumentException("La estación objetivo no puede ser nula.");
        }
        int mesCentral = estacionObjetivo.getMesCentral();
        return new ParametrosSimulacion(
                preset.getNombreEscenario(),
                false,
                mesCentral,
                estacionObjetivo,
                clamp(preset.getTemperaturaSuperficialMarTSM(), 17.0, 31.0),
                clamp(preset.getAnomaliaTSM(), -3.0, 6.0),
                clamp(preset.getHumedadRelativa(), 35.0, 100.0),
                clamp(preset.getPresionAtmosfericaHpa(), 995.0, 1018.0),
                clamp(preset.getTemperaturaAireC(), 14.0, 38.0),
                clamp(preset.getEnergiaConvectivaCAPE(), 0.0, 4000.0),
                clamp(preset.getConvergenciaVientoMs(), 0.0, 25.0),
                clamp(preset.getDireccionVientoGrados(), 0.0, 360.0),
                clamp(preset.getLatitudZCIT(), -6.5, 5.0),
                clamp(preset.getIndiceTrasvaseAmazonico(), 0.0, 1.0),
                clamp(preset.getFactorOrograficoBase(), 0.5, 2.0),
                clamp(preset.getSaturacionAntecedenteSueloAPI(), 0.0, 100.0),
                clamp(porcentajeEmbalses, 10.0, 100.0)
        );
    }

    /**
     * Convierte los parámetros regionales en un {@link RegistroHidroClimatico} sinóptico
     * listo para propagación descendente en recorrido Preorden.
     *
     * @return registro base regional.
     */
    public RegistroHidroClimatico aRegistroSinopticoRegional() {
        double aguaPrecipitableEstimada = clamp(
                14.0 + humedadRelativaBasePorc * 0.42 + Math.max(0.0, anomaliaTsmC) * 4.5,
                10.0,
                95.0);
        return new RegistroHidroClimatico(
                2026,
                mesObjetivo,
                15,
                tsmCostaC,
                anomaliaTsmC,
                humedadRelativaBasePorc,
                aguaPrecipitableEstimada,
                presionAtmosfericaHpa,
                temperaturaAireCostaC,
                energiaConvectivaBaseCAPE,
                convergenciaVientoMs,
                direccionVientoGrados,
                latitudZCIT,
                indiceTrasvaseAmazonico,
                multiplicadorOrografico,
                saturacionAntecedenteSueloAPI,
                0.0,
                0.0
        );
    }

    /**
     * Configura la simulación en el modo de fecha exacta de inicio ({@code Día + Mes}),
     * calculando automáticamente el mes y la estación real para un horizonte de 30 días.
     *
     * @param dia día exacto de inicio (1..31).
     * @param mes mes exacto de inicio (1..12).
     */
    public void configurarPorFechaExacta(int dia, int mes) {
        int m = Math.max(1, Math.min(12, mes));
        int maxD = EstacionAnual.diasEnMes(m);
        int d = Math.max(1, Math.min(maxD, dia));
        this.modoTemporal = ModoTemporalSimulacion.FECHA_EXACTA_INICIO;
        this.modoTiempoRealEnVivo = false;
        this.modoPorMes = true;
        this.diaInicio = d;
        this.mesInicio = m;
        this.mesObjetivo = m;
        this.estacionObjetivo = EstacionAnual.desdeFecha(d, m);
        this.totalDiasSimulacion = 30;
    }

    /**
     * Configura la simulación para un mes completo (30 días a partir del día 1).
     *
     * @param mes mes objetivo (1..12).
     */
    public void configurarPorMes(int mes) {
        int m = Math.max(1, Math.min(12, mes));
        this.modoTemporal = ModoTemporalSimulacion.MES_COMPLETO;
        this.modoTiempoRealEnVivo = false;
        this.modoPorMes = true;
        this.diaInicio = 1;
        this.mesInicio = m;
        this.mesObjetivo = m;
        this.estacionObjetivo = EstacionAnual.desdeFecha(1, m);
        this.totalDiasSimulacion = 30;
    }

    /**
     * Configura la simulación para una estación completa (90 días desde la fecha astronómica oficial).
     *
     * @param estacion estación objetivo del Hemisferio Sur / Perú.
     */
    public void configurarPorEstacion(EstacionAnual estacion) {
        EstacionAnual est = (estacion != null) ? estacion : EstacionAnual.VERANO;
        int[] inicio = EstacionAnual.fechaInicioPorEstacion(est);
        this.modoTemporal = ModoTemporalSimulacion.ESTACION_COMPLETA;
        this.modoTiempoRealEnVivo = false;
        this.modoPorMes = false;
        this.diaInicio = inicio[0];
        this.mesInicio = inicio[1];
        this.mesObjetivo = est.getMesCentral();
        this.estacionObjetivo = est;
        this.totalDiasSimulacion = 90;
    }

    /**
     * Devuelve una descripción legible de la ventana temporal simulada (fecha exacta, mes o estación).
     *
     * @return descripción temporal en español.
     */
    public String obtenerDescripcionTemporal() {
        if (modoTiempoRealEnVivo) {
            return "Tiempo Real (" + EstacionAnual.formatearFechaCorta(diaInicio, mesInicio) + ")";
        }
        if (modoTemporal == ModoTemporalSimulacion.FECHA_EXACTA_INICIO) {
            return EstacionAnual.formatearResumenFechaEstacion(diaInicio, mesInicio)
                    + " (" + totalDiasSimulacion + " días)";
        }
        if (modoPorMes || modoTemporal == ModoTemporalSimulacion.MES_COMPLETO) {
            return "Mes de " + EstacionAnual.obtenerNombreMes(mesObjetivo)
                    + " (" + EstacionAnual.desdeFecha(1, mesObjetivo).getEtiqueta()
                    + ", " + totalDiasSimulacion + " días)";
        }
        return "Estación " + estacionObjetivo.getEtiqueta()
                + " (inicio " + EstacionAnual.formatearFechaCorta(diaInicio, mesInicio)
                + ", " + totalDiasSimulacion + " días)";
    }

    public ModoTemporalSimulacion getModoTemporal() {
        return modoTemporal;
    }

    public void setModoTemporal(ModoTemporalSimulacion modoTemporal) {
        this.modoTemporal = (modoTemporal != null) ? modoTemporal : ModoTemporalSimulacion.MES_COMPLETO;
    }

    public int getDiaInicio() {
        return diaInicio;
    }

    public void setDiaInicio(int diaInicio) {
        int maxD = EstacionAnual.diasEnMes(this.mesInicio);
        this.diaInicio = Math.max(1, Math.min(maxD, diaInicio));
    }

    public int getMesInicio() {
        return mesInicio;
    }

    public void setMesInicio(int mesInicio) {
        int m = Math.max(1, Math.min(12, mesInicio));
        this.mesInicio = m;
        int maxD = EstacionAnual.diasEnMes(m);
        if (this.diaInicio > maxD) {
            this.diaInicio = maxD;
        }
    }

    public int getTotalDiasSimulacion() {
        return totalDiasSimulacion;
    }

    public void setTotalDiasSimulacion(int totalDiasSimulacion) {
        this.totalDiasSimulacion = Math.max(1, Math.min(90, totalDiasSimulacion));
    }

    private static void validarRango(double valor, double min, double max, String campo) {
        if (Double.isNaN(valor) || Double.isInfinite(valor) || valor < min || valor > max) {
            throw new IllegalArgumentException(campo + " fuera de rango [" + min + ", " + max + "]: " + valor);
        }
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

    public String getNombreEscenario() {
        return nombreEscenario;
    }

    public void setNombreEscenario(String nombreEscenario) {
        if (nombreEscenario == null || nombreEscenario.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del escenario no puede ser vacío.");
        }
        this.nombreEscenario = nombreEscenario.trim();
    }

    public boolean isModoPorMes() {
        return modoPorMes;
    }

    public void setModoPorMes(boolean modoPorMes) {
        this.modoPorMes = modoPorMes;
    }

    public int getMesObjetivo() {
        return mesObjetivo;
    }

    public void setMesObjetivo(int mesObjetivo) {
        if (mesObjetivo < 1 || mesObjetivo > 12) {
            throw new IllegalArgumentException("El mes objetivo debe estar entre 1 y 12.");
        }
        this.mesObjetivo = mesObjetivo;
    }

    public EstacionAnual getEstacionObjetivo() {
        return estacionObjetivo;
    }

    public void setEstacionObjetivo(EstacionAnual estacionObjetivo) {
        if (estacionObjetivo == null) {
            throw new IllegalArgumentException("La estación objetivo no puede ser nula.");
        }
        this.estacionObjetivo = estacionObjetivo;
    }

    public double getTsmCostaC() {
        return tsmCostaC;
    }

    public void setTsmCostaC(double tsmCostaC) {
        validarRango(tsmCostaC, 17.0, 31.0, "tsmCostaC");
        this.tsmCostaC = tsmCostaC;
    }

    public double getAnomaliaTsmC() {
        return anomaliaTsmC;
    }

    public void setAnomaliaTsmC(double anomaliaTsmC) {
        validarRango(anomaliaTsmC, -3.0, 6.0, "anomaliaTsmC");
        this.anomaliaTsmC = anomaliaTsmC;
    }

    public double getHumedadRelativaBasePorc() {
        return humedadRelativaBasePorc;
    }

    public void setHumedadRelativaBasePorc(double humedadRelativaBasePorc) {
        validarRango(humedadRelativaBasePorc, 35.0, 100.0, "humedadRelativaBasePorc");
        this.humedadRelativaBasePorc = humedadRelativaBasePorc;
    }

    public double getPresionAtmosfericaHpa() {
        return presionAtmosfericaHpa;
    }

    public void setPresionAtmosfericaHpa(double presionAtmosfericaHpa) {
        validarRango(presionAtmosfericaHpa, 995.0, 1018.0, "presionAtmosfericaHpa");
        this.presionAtmosfericaHpa = presionAtmosfericaHpa;
    }

    public double getTemperaturaAireCostaC() {
        return temperaturaAireCostaC;
    }

    public void setTemperaturaAireCostaC(double temperaturaAireCostaC) {
        validarRango(temperaturaAireCostaC, 14.0, 38.0, "temperaturaAireCostaC");
        this.temperaturaAireCostaC = temperaturaAireCostaC;
    }

    public double getEnergiaConvectivaBaseCAPE() {
        return energiaConvectivaBaseCAPE;
    }

    public void setEnergiaConvectivaBaseCAPE(double energiaConvectivaBaseCAPE) {
        validarRango(energiaConvectivaBaseCAPE, 0.0, 4000.0, "energiaConvectivaBaseCAPE");
        this.energiaConvectivaBaseCAPE = energiaConvectivaBaseCAPE;
    }

    public double getConvergenciaVientoMs() {
        return convergenciaVientoMs;
    }

    public void setConvergenciaVientoMs(double convergenciaVientoMs) {
        validarRango(convergenciaVientoMs, 0.0, 25.0, "convergenciaVientoMs");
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
        validarRango(latitudZCIT, -6.5, 5.0, "latitudZCIT");
        this.latitudZCIT = latitudZCIT;
    }

    public double getIndiceTrasvaseAmazonico() {
        return indiceTrasvaseAmazonico;
    }

    public void setIndiceTrasvaseAmazonico(double indiceTrasvaseAmazonico) {
        validarRango(indiceTrasvaseAmazonico, 0.0, 1.0, "indiceTrasvaseAmazonico");
        this.indiceTrasvaseAmazonico = indiceTrasvaseAmazonico;
    }

    public double getMultiplicadorOrografico() {
        return multiplicadorOrografico;
    }

    public void setMultiplicadorOrografico(double multiplicadorOrografico) {
        validarRango(multiplicadorOrografico, 0.5, 2.0, "multiplicadorOrografico");
        this.multiplicadorOrografico = multiplicadorOrografico;
    }

    public double getSaturacionAntecedenteSueloAPI() {
        return saturacionAntecedenteSueloAPI;
    }

    public void setSaturacionAntecedenteSueloAPI(double saturacionAntecedenteSueloAPI) {
        validarRango(saturacionAntecedenteSueloAPI, 0.0, 100.0, "saturacionAntecedenteSueloAPI");
        this.saturacionAntecedenteSueloAPI = saturacionAntecedenteSueloAPI;
    }

    public boolean isModoTiempoRealEnVivo() {
        return modoTiempoRealEnVivo;
    }

    public void setModoTiempoRealEnVivo(boolean modoTiempoRealEnVivo) {
        this.modoTiempoRealEnVivo = modoTiempoRealEnVivo;
    }

    public double getPrecipitacionObservadaEnVivoMm() {
        return precipitacionObservadaEnVivoMm;
    }

    public void setPrecipitacionObservadaEnVivoMm(double precipitacionObservadaEnVivoMm) {
        this.precipitacionObservadaEnVivoMm = Math.max(0.0, precipitacionObservadaEnVivoMm);
    }

    public RegistroHidroClimatico[] getTelemetriaEnVivoPorProvincia() {
        return telemetriaEnVivoPorProvincia;
    }

    public void setTelemetriaEnVivoPorProvincia(RegistroHidroClimatico[] telemetriaEnVivoPorProvincia) {
        if (telemetriaEnVivoPorProvincia == null) {
            this.telemetriaEnVivoPorProvincia = null;
            return;
        }
        this.telemetriaEnVivoPorProvincia = new RegistroHidroClimatico[telemetriaEnVivoPorProvincia.length];
        for (int i = 0; i < telemetriaEnVivoPorProvincia.length; i++) {
            if (telemetriaEnVivoPorProvincia[i] != null) {
                this.telemetriaEnVivoPorProvincia[i] = new RegistroHidroClimatico(telemetriaEnVivoPorProvincia[i]);
            }
        }
    }

    /**
     * Obtiene la telemetría en vivo asignada a la provincia del distrito consultado,
     * o {@code null} si la corrida actual es de punto único o simulador predictivo.
     *
     * @param codigoUbigeo código UBIGEO del distrito.
     * @return registro provincial correspondiente o {@code null}.
     */
    public RegistroHidroClimatico obtenerTelemetriaEnVivoParaDistrito(String codigoUbigeo) {
        if (telemetriaEnVivoPorProvincia == null || telemetriaEnVivoPorProvincia.length == 0) {
            return null;
        }
        int idx = ClienteTelemetriaOpenMeteo.indiceProvinciaPorUbigeo(codigoUbigeo);
        if (idx >= 0 && idx < telemetriaEnVivoPorProvincia.length) {
            return telemetriaEnVivoPorProvincia[idx];
        }
        return null;
    }

    /**
     * Construye parámetros en modo telemetría en vivo multipunto ({@code 8 provincias})
     * para que cada provincia y sus distritos reflejen su clima observado propio de hoy.
     *
     * @param telemetria8Prov arreglo de 8 registros (uno por cada provincia de Piura).
     * @param porcentajeEmbalses porcentaje actual de llenado de embalses (10 a 100).
     * @return parámetros listos para evaluación multipunto en tiempo real.
     */
    public static ParametrosSimulacion paraTiempoRealEnVivo8Provincias(
            RegistroHidroClimatico[] telemetria8Prov,
            double porcentajeEmbalses) {
        if (telemetria8Prov == null || telemetria8Prov.length != 8) {
            throw new IllegalArgumentException("Se requieren exactamente 8 registros provinciales.");
        }
        RegistroHidroClimatico refPiura = (telemetria8Prov[0] != null) ? telemetria8Prov[0] : telemetria8Prov[4];
        RegistroHidroClimatico refCosta = (telemetria8Prov[4] != null) ? telemetria8Prov[4] : refPiura;
        if (refPiura == null) {
            throw new IllegalArgumentException("La telemetría provincial base no puede ser nula.");
        }
        RegistroHidroClimatico ref = new RegistroHidroClimatico(refPiura);
        ref.setTemperaturaSuperficialMarTSM(refCosta.getTemperaturaSuperficialMarTSM());
        ParametrosSimulacion p = paraTiempoRealEnVivo("Región Piura (8 Provincias)", ref, porcentajeEmbalses);
        p.setNombreEscenario("Clima de Hoy (En Vivo)");
        p.setTelemetriaEnVivoPorProvincia(telemetria8Prov);
        return p;
    }

    /**
     * Indica si existen mediciones reales individuales asignadas para los 65 distritos.
     *
     * @return {@code true} si la corrida actual usa telemetría individual por distrito.
     */
    public boolean tieneTelemetria65Distritos() {
        return ubigeosTelemetria65 != null && registrosTelemetria65 != null
                && ubigeosTelemetria65.length > 0
                && ubigeosTelemetria65.length == registrosTelemetria65.length;
    }

    /**
     * Asigna los arreglos paralelos de telemetría individual para los 65 distritos de Piura.
     *
     * @param ubigeos arreglo de códigos UBIGEO distritales.
     * @param registros arreglo paralelo de registros observados.
     */
    public void setTelemetria65Distritos(String[] ubigeos, RegistroHidroClimatico[] registros) {
        if (ubigeos == null || registros == null || ubigeos.length != registros.length) {
            this.ubigeosTelemetria65 = null;
            this.registrosTelemetria65 = null;
            return;
        }
        this.ubigeosTelemetria65 = new String[ubigeos.length];
        this.registrosTelemetria65 = new RegistroHidroClimatico[registros.length];
        for (int i = 0; i < ubigeos.length; i++) {
            this.ubigeosTelemetria65[i] = ubigeos[i];
            if (registros[i] != null) {
                this.registrosTelemetria65[i] = new RegistroHidroClimatico(registros[i]);
            }
        }
    }

    /**
     * Busca la telemetría individual exacta asignada a un código UBIGEO distrital.
     *
     * @param codigoUbigeo UBIGEO del distrito objetivo.
     * @return registro individual clonado o {@code null} si no está cargado.
     */
    public RegistroHidroClimatico obtenerTelemetriaEnVivoExactaDistrito(String codigoUbigeo) {
        if (!tieneTelemetria65Distritos() || codigoUbigeo == null) {
            return null;
        }
        for (int i = 0; i < ubigeosTelemetria65.length; i++) {
            if (codigoUbigeo.equals(ubigeosTelemetria65[i])) {
                return registrosTelemetria65[i];
            }
        }
        return null;
    }

    /**
     * Construye parámetros en modo telemetría en vivo individual para los 65 distritos de Piura.
     *
     * @param ubigeos arreglo paralelo de UBIGEO distritales.
     * @param registros arreglo paralelo de mediciones individuales de hoy.
     * @param porcentajeEmbalses porcentaje actual de llenado de embalses (10 a 100).
     * @return parámetros listos para evaluación en vivo por distrito + agregación Postorden.
     */
    public static ParametrosSimulacion paraTiempoRealEnVivo65Distritos(
            String[] ubigeos,
            RegistroHidroClimatico[] registros,
            double porcentajeEmbalses) {
        if (ubigeos == null || registros == null || ubigeos.length == 0 || ubigeos.length != registros.length) {
            throw new IllegalArgumentException("Se requieren arreglos paralelos no vacíos de telemetría distrital.");
        }
        RegistroHidroClimatico refBase = null;
        for (int i = 0; i < registros.length; i++) {
            if (registros[i] != null) {
                if ("200101".equals(ubigeos[i]) || refBase == null) {
                    refBase = registros[i];
                    if ("200101".equals(ubigeos[i])) {
                        break;
                    }
                }
            }
        }
        if (refBase == null) {
            throw new IllegalArgumentException("Todos los registros distritales son nulos.");
        }
        ParametrosSimulacion p = paraTiempoRealEnVivo("Región Piura (65 Distritos)", refBase, porcentajeEmbalses);
        p.setNombreEscenario("Clima de Hoy (En Vivo)");
        p.setTelemetria65Distritos(ubigeos, registros);
        return p;
    }

    /**
     * Construye parámetros en modo telemetría en vivo ({@code modoTiempoRealEnVivo = true})
     * respetando fielmente la precipitación observada actual devuelta por Open-Meteo (p. ej. {@code 0.0 mm}).
     *
     * @param nombreTerritorio nombre del distrito consultado.
     * @param telemetriaViva registro hidro-climático observado en vivo.
     * @param porcentajeEmbalses porcentaje actual de llenado de embalses (10 a 100).
     * @return parámetros listos para evaluación en tiempo real sin amplificaciones sintéticas.
     */
    public static ParametrosSimulacion paraTiempoRealEnVivo(
            String nombreTerritorio,
            RegistroHidroClimatico telemetriaViva,
            double porcentajeEmbalses) {
        if (telemetriaViva == null) {
            throw new IllegalArgumentException("La telemetría viva no puede ser nula.");
        }
        String etiqueta = (nombreTerritorio == null || nombreTerritorio.trim().isEmpty())
                ? "Región Piura"
                : nombreTerritorio.trim();
        ParametrosSimulacion p = new ParametrosSimulacion(
                "En Vivo Open-Meteo (" + etiqueta + ")",
                true,
                telemetriaViva.getMes(),
                telemetriaViva.getEstacion(),
                clamp(telemetriaViva.getTemperaturaSuperficialMarTSM(), 17.0, 31.0),
                clamp(telemetriaViva.getAnomaliaTSM(), -3.0, 6.0),
                clamp(telemetriaViva.getHumedadRelativa(), 35.0, 100.0),
                clamp(telemetriaViva.getPresionAtmosfericaHpa(), 995.0, 1018.0),
                clamp(telemetriaViva.getTemperaturaAireC(), 14.0, 38.0),
                clamp(telemetriaViva.getEnergiaConvectivaCAPE(), 0.0, 4000.0),
                clamp(Math.abs(telemetriaViva.getConvergenciaVientoMs()), 0.0, 25.0),
                clamp(telemetriaViva.getDireccionVientoGrados(), 0.0, 360.0),
                clamp(telemetriaViva.getLatitudZCIT(), -6.5, 5.0),
                clamp(telemetriaViva.getIndiceTrasvaseAmazonico(), 0.0, 1.0),
                1.0,
                clamp(telemetriaViva.getSaturacionAntecedenteSueloAPI(), 0.0, 100.0),
                clamp(porcentajeEmbalses, 10.0, 100.0)
        );
        p.setModoTiempoRealEnVivo(true);
        p.setPrecipitacionObservadaEnVivoMm(telemetriaViva.getPrecipitacionPluvialMm());
        p.setMesInicio(telemetriaViva.getMes());
        p.setDiaInicio(telemetriaViva.getDia());
        p.setTotalDiasSimulacion(1);
        return p;
    }

    public double getPorcentajeLlenadoEmbalses() {
        return porcentajeLlenadoEmbalses;
    }

    public void setPorcentajeLlenadoEmbalses(double porcentajeLlenadoEmbalses) {
        validarRango(porcentajeLlenadoEmbalses, 10.0, 100.0, "porcentajeLlenadoEmbalses");
        this.porcentajeLlenadoEmbalses = porcentajeLlenadoEmbalses;
    }
}
