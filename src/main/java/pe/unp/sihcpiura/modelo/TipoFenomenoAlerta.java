package pe.unp.sihcpiura.modelo;

/**
 * Tipología de amenazas y fenómenos hidro-climáticos monitoreados en la Región Piura
 * para la emisión de alertas tempranas y protocolos de respuesta.
 *
 * @author RJp
 */
public enum TipoFenomenoAlerta {

    NORMAL_SIN_RIESGO("Condición Normal sin Riesgo",
            "Parámetros atmosféricos e hidrológicos dentro de rangos climáticos estables."),
    HUAICO_ACTIVACION_QUEBRADA("Huaico / Activación de Quebrada",
            "Saturación crítica en suelo con pendiente pronunciada y riesgo de flujo de detritos."),
    DESBORDE_FLUVIAL_CUENCA("Desborde Fluvial de Cuenca",
            "Incremento extremo del caudal de escorrentía con amenaza de inundación ribereña."),
    ANEGAMIENTO_URBANO_CUENCA_CIEGA("Anegamiento Urbano en Cuenca Ciega",
            "Acumulación pluvial severa en zonas urbanas de escaso drenaje natural."),
    TORMENTA_CONVECTIVA_ELECTRICA("Tormenta Convectiva Eléctrica",
            "Inestabilidad atmosférica intensa con elevada energía CAPE y convergencia de vientos."),
    DEFICIT_HIDRICO_AGRICOLA("Déficit Hídrico Agrícola",
            "Escasez prolongada de precipitación y reducción de caudales disponibles para riego.");

    private final String etiqueta;
    private final String descripcion;

    TipoFenomenoAlerta(String etiqueta, String descripcion) {
        this.etiqueta = etiqueta;
        this.descripcion = descripcion;
    }

    /**
     * Obtiene el título corto del fenómeno hidro-climático.
     *
     * @return etiqueta del fenómeno.
     */
    public String getEtiqueta() {
        return etiqueta;
    }

    /**
     * Obtiene la descripción técnica del fenómeno y su mecanismo de impacto.
     *
     * @return descripción técnica en español.
     */
    public String getDescripcion() {
        return descripcion;
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
