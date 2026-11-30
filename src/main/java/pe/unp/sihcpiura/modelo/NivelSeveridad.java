package pe.unp.sihcpiura.modelo;

/**
 * Escala oficial de severidad de alertas tempranas del sistema SIHC-PIURA,
 * alineada con los umbrales de semaforización operativa de defensa civil.
 *
 * @author RJp
 */
public enum NivelSeveridad {

    VERDE_NORMAL(1, "Verde - Normal", "#2E7D32"),
    AMARILLO_PRECAUCION(2, "Amarillo - Precaución", "#F9A825"),
    NARANJA_PELIGRO(3, "Naranja - Peligro", "#EF6C00"),
    ROJO_EMERGENCIA_CRITICA(4, "Rojo - Emergencia Crítica", "#C62828");

    private final int nivelNumerico;
    private final String etiqueta;
    private final String codigoColorHex;

    NivelSeveridad(int nivelNumerico, String etiqueta, String codigoColorHex) {
        this.nivelNumerico = nivelNumerico;
        this.etiqueta = etiqueta;
        this.codigoColorHex = codigoColorHex;
    }

    /**
     * Obtiene la jerarquía numérica de severidad (1 = menor riesgo, 4 = emergencia crítica).
     *
     * @return entero entre 1 y 4.
     */
    public int getNivelNumerico() {
        return nivelNumerico;
    }

    /**
     * Obtiene la etiqueta legible del nivel de alerta.
     *
     * @return nombre del nivel de severidad.
     */
    public String getEtiqueta() {
        return etiqueta;
    }

    /**
     * Obtiene el color hexadecimal sugerido para representación visual.
     *
     * @return cadena hexadecimal en formato {@code #RRGGBB}.
     */
    public String getCodigoColorHex() {
        return codigoColorHex;
    }

    /**
     * Compara si este nivel representa mayor criticidad que otro nivel dado.
     *
     * @param otro nivel de severidad a comparar.
     * @return {@code true} si la severidad actual es estrictamente mayor.
     */
    public boolean esMasSeveroQue(NivelSeveridad otro) {
        if (otro == null) {
            return true;
        }
        return this.nivelNumerico > otro.nivelNumerico;
    }

    /**
     * Resuelve el {@link NivelSeveridad} correspondiente a un valor numérico (1 a 4).
     *
     * @param nivel valor entero de severidad.
     * @return instancia correspondiente de {@link NivelSeveridad}.
     */
    public static NivelSeveridad desdeNivelNumerico(int nivel) {
        NivelSeveridad[] valores = values();
        for (int i = 0; i < valores.length; i++) {
            if (valores[i].nivelNumerico == nivel) {
                return valores[i];
            }
        }
        throw new IllegalArgumentException("Nivel numérico de severidad inválido (debe ser 1 a 4): " + nivel);
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
