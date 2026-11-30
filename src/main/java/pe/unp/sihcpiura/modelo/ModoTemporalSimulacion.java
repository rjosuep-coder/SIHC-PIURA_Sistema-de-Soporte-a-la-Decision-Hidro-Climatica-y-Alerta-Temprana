package pe.unp.sihcpiura.modelo;

/**
 * Modos temporales de inicio y horizonte de evolución diaria admitidos por el simulador
 * hidro-climático SIHC-PIURA.
 *
 * @author RJp
 */
public enum ModoTemporalSimulacion {

    FECHA_EXACTA_INICIO("Por Día Exacto de Inicio (30 días)", 30),
    MES_COMPLETO("Por Mes Completo (30 días)", 30),
    ESTACION_COMPLETA("Por Estación Completa (90 días)", 90);

    private final String etiqueta;
    private final int diasPorDefecto;

    ModoTemporalSimulacion(String etiqueta, int diasPorDefecto) {
        this.etiqueta = etiqueta;
        this.diasPorDefecto = diasPorDefecto;
    }

    /**
     * Obtiene la etiqueta descriptiva en español del modo temporal.
     *
     * @return etiqueta legible para usuario.
     */
    public String getEtiqueta() {
        return etiqueta;
    }

    /**
     * Obtiene el horizonte estándar en días para el modo seleccionado ({@code 30} o {@code 90}).
     *
     * @return número total de días de simulación.
     */
    public int getDiasPorDefecto() {
        return diasPorDefecto;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
