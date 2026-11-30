package pe.unp.sihcpiura.modelo;

import pe.unp.sihcpiura.estructuras.ListaSerieClimatica;

/**
 * Modela una unidad territorial dentro de la jerarquía político-geográfica de Piura
 * (Región, Provincia o Distrito), integrando sus parámetros geotécnicos, su serie
 * histórica enlazada y su estado actual de simulación y alerta.
 *
 * @author RJp
 */
public class EntidadTerritorial {

    private String codigoUbigeo;
    private String nombre;
    private NivelJerarquia nivel;
    private ZonaGeografica zona;
    private String nombreCuenca;

    // Parámetros geográficos y geotécnicos reales
    private double latitud;
    private double longitud;
    private double altitudMsnm;
    private double pendienteTerrenoPorcentaje;
    private double factorExposicionMarina;
    private int poblacionEstimada;
    private boolean tieneQuebradasCriticas;
    private boolean tieneCuencasCiegasUrbanas;

    // Serie histórica enlazada personalizada con nodos propios
    private ListaSerieClimatica historialClimatico;

    // Estado actual de simulación
    private RegistroHidroClimatico estadoActualSimulado;
    private EstadisticaClimaticaNodo estadisticaActual;
    private AlertaEmergencia alertaActiva;

    /**
     * Constructor completo para inicializar una entidad territorial con validación estricta.
     *
     * @param codigoUbigeo código UBIGEO oficial (6 dígitos o identificador único).
     * @param nombre nombre oficial del territorio.
     * @param nivel nivel jerárquico ({@link NivelJerarquia}).
     * @param zona clasificación fisiográfica ({@link ZonaGeografica}).
     * @param nombreCuenca cuenca o intercuenca hidrográfica principal.
     * @param latitud latitud geográfica en grados decimales (-90 a 90).
     * @param longitud longitud geográfica en grados decimales (-180 a 180).
     * @param altitudMsnm altitud media sobre el nivel del mar en metros (&gt;= 0).
     * @param pendienteTerrenoPorcentaje pendiente media del terreno en porcentaje (&gt;= 0).
     * @param factorExposicionMarina exposición al mar entre 0.0 y 1.0.
     * @param poblacionEstimada población referencial (&gt;= 0).
     * @param tieneQuebradasCriticas indica presencia de quebradas activas propensas a huaicos.
     * @param tieneCuencasCiegasUrbanas indica presencia de depresiones urbanas sin drenaje natural.
     */
    public EntidadTerritorial(
            String codigoUbigeo,
            String nombre,
            NivelJerarquia nivel,
            ZonaGeografica zona,
            String nombreCuenca,
            double latitud,
            double longitud,
            double altitudMsnm,
            double pendienteTerrenoPorcentaje,
            double factorExposicionMarina,
            int poblacionEstimada,
            boolean tieneQuebradasCriticas,
            boolean tieneCuencasCiegasUrbanas) {
        this.codigoUbigeo = validarTexto(codigoUbigeo, "codigoUbigeo");
        this.nombre = validarTexto(nombre, "nombre");
        if (nivel == null) {
            throw new IllegalArgumentException("El nivel de jerarquía no puede ser nulo.");
        }
        this.nivel = nivel;
        if (zona == null) {
            throw new IllegalArgumentException("La zona geográfica no puede ser nula.");
        }
        this.zona = zona;
        this.nombreCuenca = validarTexto(nombreCuenca, "nombreCuenca");
        validarRango(latitud, -90.0, 90.0, "latitud");
        this.latitud = latitud;
        validarRango(longitud, -180.0, 180.0, "longitud");
        this.longitud = longitud;
        validarRango(altitudMsnm, 0.0, 7000.0, "altitudMsnm");
        this.altitudMsnm = altitudMsnm;
        validarRango(pendienteTerrenoPorcentaje, 0.0, 200.0, "pendienteTerrenoPorcentaje");
        this.pendienteTerrenoPorcentaje = pendienteTerrenoPorcentaje;
        validarRango(factorExposicionMarina, 0.0, 1.0, "factorExposicionMarina");
        this.factorExposicionMarina = factorExposicionMarina;
        if (poblacionEstimada < 0) {
            throw new IllegalArgumentException("La población estimada no puede ser negativa: " + poblacionEstimada);
        }
        this.poblacionEstimada = poblacionEstimada;
        this.tieneQuebradasCriticas = tieneQuebradasCriticas;
        this.tieneCuencasCiegasUrbanas = tieneCuencasCiegasUrbanas;
        this.historialClimatico = new ListaSerieClimatica();
        this.estadoActualSimulado = new RegistroHidroClimatico();
        this.estadisticaActual = new EstadisticaClimaticaNodo();
        this.alertaActiva = new AlertaEmergencia();
        this.alertaActiva.setCodigoUbigeo(this.codigoUbigeo);
        this.alertaActiva.setNombreTerritorio(this.nombre);
    }

    private static String validarTexto(String texto, String campo) {
        if (texto == null || texto.trim().isEmpty()) {
            throw new IllegalArgumentException("El campo '" + campo + "' no puede ser nulo ni vacío.");
        }
        return texto.trim();
    }

    private static void validarRango(double valor, double min, double max, String campo) {
        if (Double.isNaN(valor) || Double.isInfinite(valor) || valor < min || valor > max) {
            throw new IllegalArgumentException(campo + " fuera de rango [" + min + ", " + max + "]: " + valor);
        }
    }

    public String getCodigoUbigeo() {
        return codigoUbigeo;
    }

    public void setCodigoUbigeo(String codigoUbigeo) {
        this.codigoUbigeo = validarTexto(codigoUbigeo, "codigoUbigeo");
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = validarTexto(nombre, "nombre");
    }

    public NivelJerarquia getNivel() {
        return nivel;
    }

    public void setNivel(NivelJerarquia nivel) {
        if (nivel == null) {
            throw new IllegalArgumentException("El nivel de jerarquía no puede ser nulo.");
        }
        this.nivel = nivel;
    }

    public ZonaGeografica getZona() {
        return zona;
    }

    public void setZona(ZonaGeografica zona) {
        if (zona == null) {
            throw new IllegalArgumentException("La zona geográfica no puede ser nula.");
        }
        this.zona = zona;
    }

    public String getNombreCuenca() {
        return nombreCuenca;
    }

    public void setNombreCuenca(String nombreCuenca) {
        this.nombreCuenca = validarTexto(nombreCuenca, "nombreCuenca");
    }

    public double getLatitud() {
        return latitud;
    }

    public void setLatitud(double latitud) {
        validarRango(latitud, -90.0, 90.0, "latitud");
        this.latitud = latitud;
    }

    public double getLongitud() {
        return longitud;
    }

    public void setLongitud(double longitud) {
        validarRango(longitud, -180.0, 180.0, "longitud");
        this.longitud = longitud;
    }

    public double getAltitudMsnm() {
        return altitudMsnm;
    }

    public void setAltitudMsnm(double altitudMsnm) {
        validarRango(altitudMsnm, 0.0, 7000.0, "altitudMsnm");
        this.altitudMsnm = altitudMsnm;
    }

    public double getPendienteTerrenoPorcentaje() {
        return pendienteTerrenoPorcentaje;
    }

    public void setPendienteTerrenoPorcentaje(double pendienteTerrenoPorcentaje) {
        validarRango(pendienteTerrenoPorcentaje, 0.0, 200.0, "pendienteTerrenoPorcentaje");
        this.pendienteTerrenoPorcentaje = pendienteTerrenoPorcentaje;
    }

    public double getFactorExposicionMarina() {
        return factorExposicionMarina;
    }

    public void setFactorExposicionMarina(double factorExposicionMarina) {
        validarRango(factorExposicionMarina, 0.0, 1.0, "factorExposicionMarina");
        this.factorExposicionMarina = factorExposicionMarina;
    }

    public int getPoblacionEstimada() {
        return poblacionEstimada;
    }

    public void setPoblacionEstimada(int poblacionEstimada) {
        if (poblacionEstimada < 0) {
            throw new IllegalArgumentException("La población estimada no puede ser negativa: " + poblacionEstimada);
        }
        this.poblacionEstimada = poblacionEstimada;
    }

    public boolean isTieneQuebradasCriticas() {
        return tieneQuebradasCriticas;
    }

    public void setTieneQuebradasCriticas(boolean tieneQuebradasCriticas) {
        this.tieneQuebradasCriticas = tieneQuebradasCriticas;
    }

    public boolean isTieneCuencasCiegasUrbanas() {
        return tieneCuencasCiegasUrbanas;
    }

    public void setTieneCuencasCiegasUrbanas(boolean tieneCuencasCiegasUrbanas) {
        this.tieneCuencasCiegasUrbanas = tieneCuencasCiegasUrbanas;
    }

    public ListaSerieClimatica getHistorialClimatico() {
        return historialClimatico;
    }

    public void setHistorialClimatico(ListaSerieClimatica historialClimatico) {
        if (historialClimatico == null) {
            throw new IllegalArgumentException("La serie climática no puede ser nula.");
        }
        this.historialClimatico = historialClimatico;
    }

    public RegistroHidroClimatico getEstadoActualSimulado() {
        return estadoActualSimulado;
    }

    public void setEstadoActualSimulado(RegistroHidroClimatico estadoActualSimulado) {
        if (estadoActualSimulado == null) {
            throw new IllegalArgumentException("El estado actual simulado no puede ser nulo.");
        }
        this.estadoActualSimulado = estadoActualSimulado;
    }

    public EstadisticaClimaticaNodo getEstadisticaActual() {
        return estadisticaActual;
    }

    public void setEstadisticaActual(EstadisticaClimaticaNodo estadisticaActual) {
        if (estadisticaActual == null) {
            throw new IllegalArgumentException("La estadística actual no puede ser nula.");
        }
        this.estadisticaActual = estadisticaActual;
    }

    public AlertaEmergencia getAlertaActiva() {
        return alertaActiva;
    }

    public void setAlertaActiva(AlertaEmergencia alertaActiva) {
        if (alertaActiva == null) {
            throw new IllegalArgumentException("La alerta activa no puede ser nula.");
        }
        this.alertaActiva = alertaActiva;
    }

    /**
     * Inserta un registro histórico al final de la lista enlazada de la entidad.
     *
     * @param registro observación hidro-climática a incorporar.
     */
    public void agregarRegistroHistorico(RegistroHidroClimatico registro) {
        this.historialClimatico.insertarAlFinal(registro);
    }

    /**
     * Recalcula las métricas estadísticas del historial completo de la entidad y actualiza {@code estadisticaActual}.
     *
     * @return objeto {@link EstadisticaClimaticaNodo} actualizado.
     */
    public EstadisticaClimaticaNodo recalcularEstadisticas() {
        this.estadisticaActual = this.historialClimatico.calcularEstadisticas();
        return this.estadisticaActual;
    }

    @Override
    public String toString() {
        return nivel.getEtiqueta() + " " + nombre
                + " [UBIGEO=" + codigoUbigeo
                + ", Zona=" + zona.getEtiqueta()
                + ", Cuenca=" + nombreCuenca
                + ", Altitud=" + altitudMsnm + "m"
                + ", Pob=" + poblacionEstimada
                + ", Registros=" + historialClimatico.getTamanio() + "]";
    }
}
