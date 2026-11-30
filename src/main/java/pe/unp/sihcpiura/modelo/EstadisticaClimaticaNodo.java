package pe.unp.sihcpiura.modelo;

/**
 * Almacena las métricas estadísticas de confiabilidad y dispersión calculadas
 * sobre la serie hidro-climática de un nodo territorial.
 *
 * @author RJp
 */
public class EstadisticaClimaticaNodo {

    private int cantidadMuestras;
    private double mediaPrecipitacionMm;
    private double desviacionEstandarPrecipitacion;
    private double percentil90PrecipitacionMm;
    private double percentil95PrecipitacionMm;
    private double intervaloConfianza95Inferior;
    private double intervaloConfianza95Superior;
    private double mediaTSM;
    private double mediaHumedadRelativa;
    private double mediaConvergenciaVientoMs;
    private double maximaPrecipitacionRegistradaMm;
    private double mediaCaudalCuencaM3s;

    /**
     * Constructor por defecto con métricas en cero.
     */
    public EstadisticaClimaticaNodo() {
    }

    /**
     * Constructor completo con todas las métricas estadísticas calculadas.
     *
     * @param cantidadMuestras número total de registros analizados (&gt;= 0).
     * @param mediaPrecipitacionMm promedio de precipitación en mm (&gt;= 0).
     * @param desviacionEstandarPrecipitacion desviación estándar muestral en mm (&gt;= 0).
     * @param percentil90PrecipitacionMm percentil 90 de precipitación en mm (&gt;= 0).
     * @param percentil95PrecipitacionMm percentil 95 de precipitación en mm (&gt;= 0).
     * @param intervaloConfianza95Inferior cota inferior del intervalo de confianza al 95% (&gt;= 0).
     * @param intervaloConfianza95Superior cota superior del intervalo de confianza al 95% (&gt;= 0).
     * @param mediaTSM promedio de temperatura superficial del mar en °C.
     * @param mediaHumedadRelativa promedio de humedad relativa en %.
     * @param mediaConvergenciaVientoMs promedio de convergencia de viento en m/s.
     * @param maximaPrecipitacionRegistradaMm valor máximo histórico de precipitación en mm (&gt;= 0).
     * @param mediaCaudalCuencaM3s promedio de caudal en m³/s (&gt;= 0).
     */
    public EstadisticaClimaticaNodo(
            int cantidadMuestras,
            double mediaPrecipitacionMm,
            double desviacionEstandarPrecipitacion,
            double percentil90PrecipitacionMm,
            double percentil95PrecipitacionMm,
            double intervaloConfianza95Inferior,
            double intervaloConfianza95Superior,
            double mediaTSM,
            double mediaHumedadRelativa,
            double mediaConvergenciaVientoMs,
            double maximaPrecipitacionRegistradaMm,
            double mediaCaudalCuencaM3s) {
        if (cantidadMuestras < 0) {
            throw new IllegalArgumentException("La cantidad de muestras no puede ser negativa: " + cantidadMuestras);
        }
        this.cantidadMuestras = cantidadMuestras;
        validarNoNegativo(mediaPrecipitacionMm, "mediaPrecipitacionMm");
        this.mediaPrecipitacionMm = mediaPrecipitacionMm;
        validarNoNegativo(desviacionEstandarPrecipitacion, "desviacionEstandarPrecipitacion");
        this.desviacionEstandarPrecipitacion = desviacionEstandarPrecipitacion;
        validarNoNegativo(percentil90PrecipitacionMm, "percentil90PrecipitacionMm");
        this.percentil90PrecipitacionMm = percentil90PrecipitacionMm;
        validarNoNegativo(percentil95PrecipitacionMm, "percentil95PrecipitacionMm");
        this.percentil95PrecipitacionMm = percentil95PrecipitacionMm;
        validarNoNegativo(intervaloConfianza95Inferior, "intervaloConfianza95Inferior");
        this.intervaloConfianza95Inferior = intervaloConfianza95Inferior;
        validarNoNegativo(intervaloConfianza95Superior, "intervaloConfianza95Superior");
        this.intervaloConfianza95Superior = intervaloConfianza95Superior;
        this.mediaTSM = mediaTSM;
        this.mediaHumedadRelativa = mediaHumedadRelativa;
        this.mediaConvergenciaVientoMs = mediaConvergenciaVientoMs;
        validarNoNegativo(maximaPrecipitacionRegistradaMm, "maximaPrecipitacionRegistradaMm");
        this.maximaPrecipitacionRegistradaMm = maximaPrecipitacionRegistradaMm;
        validarNoNegativo(mediaCaudalCuencaM3s, "mediaCaudalCuencaM3s");
        this.mediaCaudalCuencaM3s = mediaCaudalCuencaM3s;
    }

    private static void validarNoNegativo(double valor, String campo) {
        if (Double.isNaN(valor) || Double.isInfinite(valor) || valor < 0.0) {
            throw new IllegalArgumentException(campo + " no puede ser negativo ni inválido: " + valor);
        }
    }

    public int getCantidadMuestras() {
        return cantidadMuestras;
    }

    public void setCantidadMuestras(int cantidadMuestras) {
        if (cantidadMuestras < 0) {
            throw new IllegalArgumentException("La cantidad de muestras no puede ser negativa: " + cantidadMuestras);
        }
        this.cantidadMuestras = cantidadMuestras;
    }

    public double getMediaPrecipitacionMm() {
        return mediaPrecipitacionMm;
    }

    public void setMediaPrecipitacionMm(double mediaPrecipitacionMm) {
        validarNoNegativo(mediaPrecipitacionMm, "mediaPrecipitacionMm");
        this.mediaPrecipitacionMm = mediaPrecipitacionMm;
    }

    public double getDesviacionEstandarPrecipitacion() {
        return desviacionEstandarPrecipitacion;
    }

    public void setDesviacionEstandarPrecipitacion(double desviacionEstandarPrecipitacion) {
        validarNoNegativo(desviacionEstandarPrecipitacion, "desviacionEstandarPrecipitacion");
        this.desviacionEstandarPrecipitacion = desviacionEstandarPrecipitacion;
    }

    public double getPercentil90PrecipitacionMm() {
        return percentil90PrecipitacionMm;
    }

    public void setPercentil90PrecipitacionMm(double percentil90PrecipitacionMm) {
        validarNoNegativo(percentil90PrecipitacionMm, "percentil90PrecipitacionMm");
        this.percentil90PrecipitacionMm = percentil90PrecipitacionMm;
    }

    public double getPercentil95PrecipitacionMm() {
        return percentil95PrecipitacionMm;
    }

    public void setPercentil95PrecipitacionMm(double percentil95PrecipitacionMm) {
        validarNoNegativo(percentil95PrecipitacionMm, "percentil95PrecipitacionMm");
        this.percentil95PrecipitacionMm = percentil95PrecipitacionMm;
    }

    public double getIntervaloConfianza95Inferior() {
        return intervaloConfianza95Inferior;
    }

    public void setIntervaloConfianza95Inferior(double intervaloConfianza95Inferior) {
        validarNoNegativo(intervaloConfianza95Inferior, "intervaloConfianza95Inferior");
        this.intervaloConfianza95Inferior = intervaloConfianza95Inferior;
    }

    public double getIntervaloConfianza95Superior() {
        return intervaloConfianza95Superior;
    }

    public void setIntervaloConfianza95Superior(double intervaloConfianza95Superior) {
        validarNoNegativo(intervaloConfianza95Superior, "intervaloConfianza95Superior");
        this.intervaloConfianza95Superior = intervaloConfianza95Superior;
    }

    public double getMediaTSM() {
        return mediaTSM;
    }

    public void setMediaTSM(double mediaTSM) {
        this.mediaTSM = mediaTSM;
    }

    public double getMediaHumedadRelativa() {
        return mediaHumedadRelativa;
    }

    public void setMediaHumedadRelativa(double mediaHumedadRelativa) {
        this.mediaHumedadRelativa = mediaHumedadRelativa;
    }

    public double getMediaConvergenciaVientoMs() {
        return mediaConvergenciaVientoMs;
    }

    public void setMediaConvergenciaVientoMs(double mediaConvergenciaVientoMs) {
        this.mediaConvergenciaVientoMs = mediaConvergenciaVientoMs;
    }

    public double getMaximaPrecipitacionRegistradaMm() {
        return maximaPrecipitacionRegistradaMm;
    }

    public void setMaximaPrecipitacionRegistradaMm(double maximaPrecipitacionRegistradaMm) {
        validarNoNegativo(maximaPrecipitacionRegistradaMm, "maximaPrecipitacionRegistradaMm");
        this.maximaPrecipitacionRegistradaMm = maximaPrecipitacionRegistradaMm;
    }

    public double getMediaCaudalCuencaM3s() {
        return mediaCaudalCuencaM3s;
    }

    public void setMediaCaudalCuencaM3s(double mediaCaudalCuencaM3s) {
        validarNoNegativo(mediaCaudalCuencaM3s, "mediaCaudalCuencaM3s");
        this.mediaCaudalCuencaM3s = mediaCaudalCuencaM3s;
    }

    /**
     * Indica si existen muestras estadísticas válidas en este resumen.
     *
     * @return {@code true} si {@code cantidadMuestras > 0}.
     */
    public boolean tieneDatos() {
        return cantidadMuestras > 0;
    }

    @Override
    public String toString() {
        return "EstadisticaClimaticaNodo{"
                + "n=" + cantidadMuestras
                + ", media=" + redondear(mediaPrecipitacionMm) + "mm"
                + ", sigma=" + redondear(desviacionEstandarPrecipitacion) + "mm"
                + ", P90=" + redondear(percentil90PrecipitacionMm) + "mm"
                + ", P95=" + redondear(percentil95PrecipitacionMm) + "mm"
                + ", IC95=[" + redondear(intervaloConfianza95Inferior)
                + ", " + redondear(intervaloConfianza95Superior) + "]"
                + ", max=" + redondear(maximaPrecipitacionRegistradaMm) + "mm"
                + "}";
    }

    private static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
