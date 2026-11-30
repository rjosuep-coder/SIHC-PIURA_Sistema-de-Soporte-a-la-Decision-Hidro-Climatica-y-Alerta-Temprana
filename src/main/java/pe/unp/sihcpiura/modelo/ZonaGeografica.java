package pe.unp.sihcpiura.modelo;

/**
 * Clasificación fisiográfica y climática de las zonas territoriales de la Región Piura,
 * con factores base de amplificación orográfica y exposición térmica marina.
 *
 * @author RJp
 */
public enum ZonaGeografica {

    LITORAL_COSTERO("Litoral Costero", 1.00, 0.85),
    PLANICIE_DESERTICA("Planicie Desértica", 1.05, 0.45),
    VALLE_BAJO_CUENCA("Valle Bajo de Cuenca", 1.15, 0.35),
    PIEDEMONTE_VALLE_ALTO("Piedemonte / Valle Alto", 1.35, 0.20),
    SIERRA_ANDINA("Sierra Andina", 1.60, 0.10);

    private final String etiqueta;
    private final double factorOrograficoBase;
    private final double factorExposicionMarinaBase;

    ZonaGeografica(String etiqueta, double factorOrograficoBase, double factorExposicionMarinaBase) {
        this.etiqueta = etiqueta;
        this.factorOrograficoBase = factorOrograficoBase;
        this.factorExposicionMarinaBase = factorExposicionMarinaBase;
    }

    /**
     * Obtiene la descripción legible de la zona geográfica.
     *
     * @return nombre descriptivo de la zona.
     */
    public String getEtiqueta() {
        return etiqueta;
    }

    /**
     * Obtiene el multiplicador orográfico base asociado al relieve de la zona.
     *
     * @return factor orográfico adimensional mayor o igual a 1.0.
     */
    public double getFactorOrograficoBase() {
        return factorOrograficoBase;
    }

    /**
     * Obtiene el índice base de exposición directa a la influencia térmica del Océano Pacífico.
     *
     * @return factor de exposición marina entre 0.0 y 1.0.
     */
    public double getFactorExposicionMarinaBase() {
        return factorExposicionMarinaBase;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
