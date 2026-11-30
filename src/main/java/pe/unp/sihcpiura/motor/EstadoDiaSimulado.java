package pe.unp.sihcpiura.motor;

import pe.unp.sihcpiura.modelo.EstacionAnual;
import pe.unp.sihcpiura.modelo.NivelSeveridad;
import pe.unp.sihcpiura.modelo.TipoFenomenoAlerta;

/**
 * Instantánea hidro-climática diaria completa (Día {@code 1..90}) generada por
 * {@link SimuladorEvolucionDiaria}, conservando la telemetría regional evolucionada,
 * el balance de las 4 macrocuencas y embalses, y los arreglos paralelos de los 65 distritos.
 *
 * @author RJp
 */
public final class EstadoDiaSimulado {

    private final int numeroDia;
    private final int totalDiasPeriodo;
    private final int diaCalendario;
    private final int mesCalendario;
    private final EstacionAnual estacionDelDia;

    // Telemetría regional evolucionada del día
    private final double tsmDiaC;
    private final double anomaliaTsmDiaC;
    private final double humedadDiaPorc;
    private final double presionDiaHpa;
    private final double vientoDiaMs;
    private final double saturacionSueloMediaPorc;
    private final double lluviaMediaRegionalMm;
    private final double lluviaMaximaDistritalMm;
    private final int alertasRojasActivas;
    private final int alertasNaranjasActivas;

    // Balance hidrológico de las 4 macrocuencas y embalses
    private final double caudalAltoMedioPiuraM3s;
    private final double caudalRioPiuraM3s;
    private final double lluviaPromPiuraMm;
    private final NivelSeveridad severidadPiura;

    private final double caudalAfluentePoechosM3s;
    private final double caudalRioChiraM3s;
    private final double nivelRepresaPoechosPorc;
    private final double lluviaPromChiraMm;
    private final NivelSeveridad severidadChira;

    private final double caudalHuancabambaM3s;
    private final double nivelRepresaSanLorenzoPorc;
    private final double lluviaPromHuancabambaMm;
    private final NivelSeveridad severidadHuancabamba;

    private final double caudalQuebradasLitoralM3s;
    private final double lluviaPromLitoralMm;
    private final NivelSeveridad severidadLitoral;

    // Arreglos paralelos de los 65 distritos en orden del árbol
    private final String[] ubigeosDistritos;
    private final String[] nombresDistritos;
    private final String[] provinciasDistritos;
    private final double[] precipitacionDiariaMm;
    private final double[] precipitacionMensualEqMm;
    private final double[] saturacionSueloAPI;
    private final double[] caudalLocalM3s;
    private final double[] temperaturaAireDistritoC;
    private final double[] humedadDistritoPorc;
    private final double[] presionDistritoHpa;
    private final NivelSeveridad[] severidadDistrito;
    private final TipoFenomenoAlerta[] fenomenoDistrito;
    private final double[] indiceRiesgoDistrito;
    private final double[] probabilidadHuaicoPorc;
    private final String[] protocoloDistritoCOER;

    /**
     * Construye un estado diario simulado inmutable.
     */
    public EstadoDiaSimulado(
            int numeroDia,
            int totalDiasPeriodo,
            int diaCalendario,
            int mesCalendario,
            EstacionAnual estacionDelDia,
            double tsmDiaC,
            double anomaliaTsmDiaC,
            double humedadDiaPorc,
            double presionDiaHpa,
            double vientoDiaMs,
            double saturacionSueloMediaPorc,
            double lluviaMediaRegionalMm,
            double lluviaMaximaDistritalMm,
            int alertasRojasActivas,
            int alertasNaranjasActivas,
            double caudalAltoMedioPiuraM3s,
            double caudalRioPiuraM3s,
            double lluviaPromPiuraMm,
            NivelSeveridad severidadPiura,
            double caudalAfluentePoechosM3s,
            double caudalRioChiraM3s,
            double nivelRepresaPoechosPorc,
            double lluviaPromChiraMm,
            NivelSeveridad severidadChira,
            double caudalHuancabambaM3s,
            double nivelRepresaSanLorenzoPorc,
            double lluviaPromHuancabambaMm,
            NivelSeveridad severidadHuancabamba,
            double caudalQuebradasLitoralM3s,
            double lluviaPromLitoralMm,
            NivelSeveridad severidadLitoral,
            String[] ubigeosDistritos,
            String[] nombresDistritos,
            String[] provinciasDistritos,
            double[] precipitacionDiariaMm,
            double[] precipitacionMensualEqMm,
            double[] saturacionSueloAPI,
            double[] caudalLocalM3s,
            double[] temperaturaAireDistritoC,
            double[] humedadDistritoPorc,
            double[] presionDistritoHpa,
            NivelSeveridad[] severidadDistrito,
            TipoFenomenoAlerta[] fenomenoDistrito,
            double[] indiceRiesgoDistrito,
            double[] probabilidadHuaicoPorc,
            String[] protocoloDistritoCOER) {
        this.numeroDia = numeroDia;
        this.totalDiasPeriodo = totalDiasPeriodo;
        this.diaCalendario = diaCalendario;
        this.mesCalendario = mesCalendario;
        this.estacionDelDia = estacionDelDia;
        this.tsmDiaC = tsmDiaC;
        this.anomaliaTsmDiaC = anomaliaTsmDiaC;
        this.humedadDiaPorc = humedadDiaPorc;
        this.presionDiaHpa = presionDiaHpa;
        this.vientoDiaMs = vientoDiaMs;
        this.saturacionSueloMediaPorc = saturacionSueloMediaPorc;
        this.lluviaMediaRegionalMm = lluviaMediaRegionalMm;
        this.lluviaMaximaDistritalMm = lluviaMaximaDistritalMm;
        this.alertasRojasActivas = alertasRojasActivas;
        this.alertasNaranjasActivas = alertasNaranjasActivas;
        this.caudalAltoMedioPiuraM3s = caudalAltoMedioPiuraM3s;
        this.caudalRioPiuraM3s = caudalRioPiuraM3s;
        this.lluviaPromPiuraMm = lluviaPromPiuraMm;
        this.severidadPiura = severidadPiura;
        this.caudalAfluentePoechosM3s = caudalAfluentePoechosM3s;
        this.caudalRioChiraM3s = caudalRioChiraM3s;
        this.nivelRepresaPoechosPorc = nivelRepresaPoechosPorc;
        this.lluviaPromChiraMm = lluviaPromChiraMm;
        this.severidadChira = severidadChira;
        this.caudalHuancabambaM3s = caudalHuancabambaM3s;
        this.nivelRepresaSanLorenzoPorc = nivelRepresaSanLorenzoPorc;
        this.lluviaPromHuancabambaMm = lluviaPromHuancabambaMm;
        this.severidadHuancabamba = severidadHuancabamba;
        this.caudalQuebradasLitoralM3s = caudalQuebradasLitoralM3s;
        this.lluviaPromLitoralMm = lluviaPromLitoralMm;
        this.severidadLitoral = severidadLitoral;
        this.ubigeosDistritos = ubigeosDistritos;
        this.nombresDistritos = nombresDistritos;
        this.provinciasDistritos = provinciasDistritos;
        this.precipitacionDiariaMm = precipitacionDiariaMm;
        this.precipitacionMensualEqMm = precipitacionMensualEqMm;
        this.saturacionSueloAPI = saturacionSueloAPI;
        this.caudalLocalM3s = caudalLocalM3s;
        this.temperaturaAireDistritoC = temperaturaAireDistritoC;
        this.humedadDistritoPorc = humedadDistritoPorc;
        this.presionDistritoHpa = presionDistritoHpa;
        this.severidadDistrito = severidadDistrito;
        this.fenomenoDistrito = fenomenoDistrito;
        this.indiceRiesgoDistrito = indiceRiesgoDistrito;
        this.probabilidadHuaicoPorc = probabilidadHuaicoPorc;
        this.protocoloDistritoCOER = protocoloDistritoCOER;
    }

    /**
     * Construye una etiqueta legible para la línea temporal diaria de la simulación.
     *
     * @return texto con formato {@code "Día 12 de 30  —  29 de Marzo  |  Mes: Marzo  |  Estación: Otoño"}.
     */
    public String obtenerEtiquetaLineaTiempo() {
        return "Día " + numeroDia + " de " + totalDiasPeriodo
                + "  —  " + EstacionAnual.formatearFechaCorta(diaCalendario, mesCalendario)
                + "  |  Mes: " + EstacionAnual.obtenerNombreMes(mesCalendario)
                + "  |  Estación: " + estacionDelDia.getEtiqueta();
    }

    public int getNumeroDia() {
        return numeroDia;
    }

    public int getTotalDiasPeriodo() {
        return totalDiasPeriodo;
    }

    public int getDiaCalendario() {
        return diaCalendario;
    }

    public int getMesCalendario() {
        return mesCalendario;
    }

    public EstacionAnual getEstacionDelDia() {
        return estacionDelDia;
    }

    public double getTsmDiaC() {
        return tsmDiaC;
    }

    public double getAnomaliaTsmDiaC() {
        return anomaliaTsmDiaC;
    }

    public double getHumedadDiaPorc() {
        return humedadDiaPorc;
    }

    public double getPresionDiaHpa() {
        return presionDiaHpa;
    }

    public double getVientoDiaMs() {
        return vientoDiaMs;
    }

    public double getSaturacionSueloMediaPorc() {
        return saturacionSueloMediaPorc;
    }

    public double getLluviaMediaRegionalMm() {
        return lluviaMediaRegionalMm;
    }

    public double getLluviaMaximaDistritalMm() {
        return lluviaMaximaDistritalMm;
    }

    public int getAlertasRojasActivas() {
        return alertasRojasActivas;
    }

    public int getAlertasNaranjasActivas() {
        return alertasNaranjasActivas;
    }

    public double getCaudalAltoMedioPiuraM3s() {
        return caudalAltoMedioPiuraM3s;
    }

    public double getCaudalRioPiuraM3s() {
        return caudalRioPiuraM3s;
    }

    public double getLluviaPromPiuraMm() {
        return lluviaPromPiuraMm;
    }

    public NivelSeveridad getSeveridadPiura() {
        return severidadPiura;
    }

    public double getCaudalAfluentePoechosM3s() {
        return caudalAfluentePoechosM3s;
    }

    public double getCaudalRioChiraM3s() {
        return caudalRioChiraM3s;
    }

    public double getNivelRepresaPoechosPorc() {
        return nivelRepresaPoechosPorc;
    }

    public double getLluviaPromChiraMm() {
        return lluviaPromChiraMm;
    }

    public NivelSeveridad getSeveridadChira() {
        return severidadChira;
    }

    public double getCaudalHuancabambaM3s() {
        return caudalHuancabambaM3s;
    }

    public double getNivelRepresaSanLorenzoPorc() {
        return nivelRepresaSanLorenzoPorc;
    }

    public double getLluviaPromHuancabambaMm() {
        return lluviaPromHuancabambaMm;
    }

    public NivelSeveridad getSeveridadHuancabamba() {
        return severidadHuancabamba;
    }

    public double getCaudalQuebradasLitoralM3s() {
        return caudalQuebradasLitoralM3s;
    }

    public double getLluviaPromLitoralMm() {
        return lluviaPromLitoralMm;
    }

    public NivelSeveridad getSeveridadLitoral() {
        return severidadLitoral;
    }

    public String[] getUbigeosDistritos() {
        return ubigeosDistritos;
    }

    public String[] getNombresDistritos() {
        return nombresDistritos;
    }

    public String[] getProvinciasDistritos() {
        return provinciasDistritos;
    }

    public double[] getPrecipitacionDiariaMm() {
        return precipitacionDiariaMm;
    }

    public double[] getPrecipitacionMensualEqMm() {
        return precipitacionMensualEqMm;
    }

    public double[] getSaturacionSueloAPI() {
        return saturacionSueloAPI;
    }

    public double[] getCaudalLocalM3s() {
        return caudalLocalM3s;
    }

    public double[] getTemperaturaAireDistritoC() {
        return temperaturaAireDistritoC;
    }

    public double[] getHumedadDistritoPorc() {
        return humedadDistritoPorc;
    }

    public double[] getPresionDistritoHpa() {
        return presionDistritoHpa;
    }

    public NivelSeveridad[] getSeveridadDistrito() {
        return severidadDistrito;
    }

    public TipoFenomenoAlerta[] getFenomenoDistrito() {
        return fenomenoDistrito;
    }

    public double[] getIndiceRiesgoDistrito() {
        return indiceRiesgoDistrito;
    }

    public double[] getProbabilidadHuaicoPorc() {
        return probabilidadHuaicoPorc;
    }

    public String[] getProtocoloDistritoCOER() {
        return protocoloDistritoCOER;
    }
}
