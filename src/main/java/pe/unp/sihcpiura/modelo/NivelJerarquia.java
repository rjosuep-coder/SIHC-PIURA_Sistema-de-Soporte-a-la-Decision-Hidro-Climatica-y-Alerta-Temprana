package pe.unp.sihcpiura.modelo;

/**
 * Enumeración que define los niveles jerárquicos del territorio de la Región Piura
 * dentro del árbol N-ario institucional del sistema SIHC-PIURA.
 *
 * @author RJp
 */
public enum NivelJerarquia {

    REGION("Región", 0),
    PROVINCIA("Provincia", 1),
    DISTRITO("Distrito", 2);

    private final String etiqueta;
    private final int profundidad;

    NivelJerarquia(String etiqueta, int profundidad) {
        this.etiqueta = etiqueta;
        this.profundidad = profundidad;
    }

    /**
     * Obtiene la etiqueta legible en español del nivel jerárquico.
     *
     * @return etiqueta descriptiva del nivel.
     */
    public String getEtiqueta() {
        return etiqueta;
    }

    /**
     * Obtiene la profundidad esperada del nivel en el árbol territorial (0 = raíz).
     *
     * @return profundidad numérica en la jerarquía.
     */
    public int getProfundidad() {
        return profundidad;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
