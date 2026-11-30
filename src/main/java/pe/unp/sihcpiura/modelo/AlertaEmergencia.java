package pe.unp.sihcpiura.modelo;

/**
 * Representa una alerta temprana emitida para una entidad territorial de la Región Piura,
 * con indicadores cuantitativos de riesgo, fenómeno predominante y protocolo COER sugerido.
 *
 * @author RJp
 */
public class AlertaEmergencia {

    private String idAlerta;
    private String codigoUbigeo;
    private String nombreTerritorio;
    private String nombreProvincia;
    private TipoFenomenoAlerta fenomeno;
    private NivelSeveridad severidad;
    private double indiceRiesgoCompuesto;
    private double precipitacionEstimadaMm;
    private double caudalEstimadoM3s;
    private double probabilidadHuaicoPorcentaje;
    private String protocoloRecomendadoCOER;

    /**
     * Constructor por defecto con valores normales sin riesgo.
     */
    public AlertaEmergencia() {
        this.idAlerta = "ALT-000000";
        this.codigoUbigeo = "200000";
        this.nombreTerritorio = "Región Piura";
        this.nombreProvincia = "Región Piura";
        this.fenomeno = TipoFenomenoAlerta.NORMAL_SIN_RIESGO;
        this.severidad = NivelSeveridad.VERDE_NORMAL;
        this.indiceRiesgoCompuesto = 0.0;
        this.precipitacionEstimadaMm = 0.0;
        this.caudalEstimadoM3s = 0.0;
        this.probabilidadHuaicoPorcentaje = 0.0;
        this.protocoloRecomendadoCOER = "Monitoreo rutinario permanente.";
    }

    /**
     * Constructor completo con validación de rangos y campos obligatorios.
     *
     * @param idAlerta identificador único de la alerta.
     * @param codigoUbigeo código UBIGEO del territorio afectado.
     * @param nombreTerritorio nombre del distrito, provincia o región.
     * @param nombreProvincia nombre de la provincia de pertenencia.
     * @param fenomeno tipo de fenómeno de amenaza detectado.
     * @param severidad nivel de severidad cromática.
     * @param indiceRiesgoCompuesto índice compuesto de riesgo en escala [0, 100].
     * @param precipitacionEstimadaMm precipitación estimada en mm (&gt;= 0).
     * @param caudalEstimadoM3s caudal estimado en m³/s (&gt;= 0).
     * @param probabilidadHuaicoPorcentaje probabilidad de activación de quebrada en % [0, 100].
     * @param protocoloRecomendadoCOER acción operativa recomendada para el COER Piura.
     */
    public AlertaEmergencia(
            String idAlerta,
            String codigoUbigeo,
            String nombreTerritorio,
            String nombreProvincia,
            TipoFenomenoAlerta fenomeno,
            NivelSeveridad severidad,
            double indiceRiesgoCompuesto,
            double precipitacionEstimadaMm,
            double caudalEstimadoM3s,
            double probabilidadHuaicoPorcentaje,
            String protocoloRecomendadoCOER) {
        this.idAlerta = validarTextoNoVacio(idAlerta, "idAlerta");
        this.codigoUbigeo = validarTextoNoVacio(codigoUbigeo, "codigoUbigeo");
        this.nombreTerritorio = validarTextoNoVacio(nombreTerritorio, "nombreTerritorio");
        this.nombreProvincia = validarTextoNoVacio(nombreProvincia, "nombreProvincia");
        if (fenomeno == null) {
            throw new IllegalArgumentException("El fenómeno de alerta no puede ser nulo.");
        }
        this.fenomeno = fenomeno;
        if (severidad == null) {
            throw new IllegalArgumentException("El nivel de severidad no puede ser nulo.");
        }
        this.severidad = severidad;
        validarRango(indiceRiesgoCompuesto, 0.0, 100.0, "indiceRiesgoCompuesto");
        this.indiceRiesgoCompuesto = indiceRiesgoCompuesto;
        if (Double.isNaN(precipitacionEstimadaMm) || Double.isInfinite(precipitacionEstimadaMm)
                || precipitacionEstimadaMm < 0.0) {
            throw new IllegalArgumentException("La precipitación estimada no puede ser negativa.");
        }
        this.precipitacionEstimadaMm = precipitacionEstimadaMm;
        if (Double.isNaN(caudalEstimadoM3s) || Double.isInfinite(caudalEstimadoM3s)
                || caudalEstimadoM3s < 0.0) {
            throw new IllegalArgumentException("El caudal estimado no puede ser negativo.");
        }
        this.caudalEstimadoM3s = caudalEstimadoM3s;
        validarRango(probabilidadHuaicoPorcentaje, 0.0, 100.0, "probabilidadHuaicoPorcentaje");
        this.probabilidadHuaicoPorcentaje = probabilidadHuaicoPorcentaje;
        this.protocoloRecomendadoCOER = validarTextoNoVacio(protocoloRecomendadoCOER, "protocoloRecomendadoCOER");
    }

    private static String validarTextoNoVacio(String valor, String campo) {
        if (valor == null || valor.trim().isEmpty()) {
            throw new IllegalArgumentException("El campo '" + campo + "' no puede ser nulo ni vacío.");
        }
        return valor.trim();
    }

    private static void validarRango(double valor, double min, double max, String campo) {
        if (Double.isNaN(valor) || Double.isInfinite(valor) || valor < min || valor > max) {
            throw new IllegalArgumentException(
                    campo + " fuera de rango [" + min + ", " + max + "]: " + valor);
        }
    }

    public String getIdAlerta() {
        return idAlerta;
    }

    public void setIdAlerta(String idAlerta) {
        this.idAlerta = validarTextoNoVacio(idAlerta, "idAlerta");
    }

    public String getCodigoUbigeo() {
        return codigoUbigeo;
    }

    public void setCodigoUbigeo(String codigoUbigeo) {
        this.codigoUbigeo = validarTextoNoVacio(codigoUbigeo, "codigoUbigeo");
    }

    public String getNombreTerritorio() {
        return nombreTerritorio;
    }

    public void setNombreTerritorio(String nombreTerritorio) {
        this.nombreTerritorio = validarTextoNoVacio(nombreTerritorio, "nombreTerritorio");
    }

    public String getNombreProvincia() {
        return nombreProvincia;
    }

    public void setNombreProvincia(String nombreProvincia) {
        this.nombreProvincia = validarTextoNoVacio(nombreProvincia, "nombreProvincia");
    }

    public TipoFenomenoAlerta getFenomeno() {
        return fenomeno;
    }

    public void setFenomeno(TipoFenomenoAlerta fenomeno) {
        if (fenomeno == null) {
            throw new IllegalArgumentException("El fenómeno de alerta no puede ser nulo.");
        }
        this.fenomeno = fenomeno;
    }

    public NivelSeveridad getSeveridad() {
        return severidad;
    }

    public void setSeveridad(NivelSeveridad severidad) {
        if (severidad == null) {
            throw new IllegalArgumentException("El nivel de severidad no puede ser nulo.");
        }
        this.severidad = severidad;
    }

    public double getIndiceRiesgoCompuesto() {
        return indiceRiesgoCompuesto;
    }

    public void setIndiceRiesgoCompuesto(double indiceRiesgoCompuesto) {
        validarRango(indiceRiesgoCompuesto, 0.0, 100.0, "indiceRiesgoCompuesto");
        this.indiceRiesgoCompuesto = indiceRiesgoCompuesto;
    }

    public double getPrecipitacionEstimadaMm() {
        return precipitacionEstimadaMm;
    }

    public void setPrecipitacionEstimadaMm(double precipitacionEstimadaMm) {
        if (Double.isNaN(precipitacionEstimadaMm) || Double.isInfinite(precipitacionEstimadaMm)
                || precipitacionEstimadaMm < 0.0) {
            throw new IllegalArgumentException("La precipitación estimada no puede ser negativa.");
        }
        this.precipitacionEstimadaMm = precipitacionEstimadaMm;
    }

    public double getCaudalEstimadoM3s() {
        return caudalEstimadoM3s;
    }

    public void setCaudalEstimadoM3s(double caudalEstimadoM3s) {
        if (Double.isNaN(caudalEstimadoM3s) || Double.isInfinite(caudalEstimadoM3s)
                || caudalEstimadoM3s < 0.0) {
            throw new IllegalArgumentException("El caudal estimado no puede ser negativo.");
        }
        this.caudalEstimadoM3s = caudalEstimadoM3s;
    }

    public double getProbabilidadHuaicoPorcentaje() {
        return probabilidadHuaicoPorcentaje;
    }

    public void setProbabilidadHuaicoPorcentaje(double probabilidadHuaicoPorcentaje) {
        validarRango(probabilidadHuaicoPorcentaje, 0.0, 100.0, "probabilidadHuaicoPorcentaje");
        this.probabilidadHuaicoPorcentaje = probabilidadHuaicoPorcentaje;
    }

    public String getProtocoloRecomendadoCOER() {
        return protocoloRecomendadoCOER;
    }

    public void setProtocoloRecomendadoCOER(String protocoloRecomendadoCOER) {
        this.protocoloRecomendadoCOER = validarTextoNoVacio(protocoloRecomendadoCOER, "protocoloRecomendadoCOER");
    }

    /**
     * Determina si esta alerta tiene mayor prioridad operativa que otra en la cola de emergencias.
     * Se ordena primero por severidad descendente, luego por índice de riesgo compuesto,
     * después por precipitación estimada y finalmente por probabilidad de huaico.
     *
     * @param otra alerta contra la cual comparar.
     * @return {@code true} si la alerta actual debe atenderse antes que {@code otra}.
     */
    public boolean esMasPrioritariaQue(AlertaEmergencia otra) {
        if (otra == null) {
            return true;
        }
        int difSeveridad = this.severidad.getNivelNumerico() - otra.severidad.getNivelNumerico();
        if (difSeveridad != 0) {
            return difSeveridad > 0;
        }
        if (Double.compare(this.indiceRiesgoCompuesto, otra.indiceRiesgoCompuesto) != 0) {
            return this.indiceRiesgoCompuesto > otra.indiceRiesgoCompuesto;
        }
        if (Double.compare(this.precipitacionEstimadaMm, otra.precipitacionEstimadaMm) != 0) {
            return this.precipitacionEstimadaMm > otra.precipitacionEstimadaMm;
        }
        return this.probabilidadHuaicoPorcentaje > otra.probabilidadHuaicoPorcentaje;
    }

    @Override
    public String toString() {
        return "[" + severidad.getEtiqueta() + "] "
                + nombreTerritorio + " (" + nombreProvincia + ", UBIGEO " + codigoUbigeo + ") | "
                + fenomeno.getEtiqueta()
                + " | Riesgo=" + redondear(indiceRiesgoCompuesto) + "/100"
                + " | Lluvia=" + redondear(precipitacionEstimadaMm) + "mm"
                + " | Caudal=" + redondear(caudalEstimadoM3s) + "m3/s"
                + " | Huaico=" + redondear(probabilidadHuaicoPorcentaje) + "%";
    }

    private static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
