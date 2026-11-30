package pe.unp.sihcpiura.motor;

import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.NivelSeveridad;

/**
 * Consolida el balance hidrológico simulado de los 4 sistemas hidrográficos principales
 * de la Región Piura tras el tránsito de escorrentías en recorrido Postorden:
 * Cuenca Río Piura, Cuenca Río Chira - Poechos, Cuenca Río Huancabamba - Quiroz
 * e Intercuenca Litoral Talara - Paita - Sechura.
 *
 * @author RJp
 */
public class BalanceHidrologicoCuenca {

    /** Umbrales oficiales de caudal para Cuenca Río Piura (Puente Sánchez Cerro / Cáceres). */
    public static final double UMBRAL_NARANJA_RIO_PIURA = 1800.0;
    public static final double UMBRAL_ROJO_RIO_PIURA = 2600.0;

    /** Umbrales oficiales de caudal para Cuenca Río Chira - Poechos. */
    public static final double UMBRAL_NARANJA_RIO_CHIRA = 2200.0;
    public static final double UMBRAL_ROJO_RIO_CHIRA = 3200.0;

    /** Umbrales referenciales de torrentes de montaña en Cuenca Huancabamba - Quiroz. */
    public static final double UMBRAL_NARANJA_HUANCABAMBA_QUIROZ = 650.0;
    public static final double UMBRAL_ROJO_HUANCABAMBA_QUIROZ = 1050.0;

    /** Umbrales de escorrentía súbita en quebradas de la Intercuenca Litoral. */
    public static final double UMBRAL_NARANJA_LITORAL = 250.0;
    public static final double UMBRAL_ROJO_LITORAL = 480.0;

    // 1. Cuenca Río Piura
    private double caudalAltoMedioPiuraM3s;
    private double caudalPuenteSanchezCerroM3s;
    private double lluviaPromedioCuencaPiuraMm;
    private NivelSeveridad severidadCuencaPiura;

    // 2. Cuenca Río Chira - Poechos
    private double caudalAfluentePoechosM3s;
    private double nivelEmbalsePoechosPorc;
    private double caudalAliviaderoPoechosM3s;
    private double lluviaPromedioCuencaChiraMm;
    private NivelSeveridad severidadCuencaChira;

    // 3. Cuenca Río Huancabamba - Quiroz
    private double caudalTorrenteMontaniaM3s;
    private double nivelEmbalseSanLorenzoPorc;
    private double lluviaPromedioHuancabambaQuirozMm;
    private NivelSeveridad severidadHuancabambaQuiroz;

    // 4. Intercuenca Litoral Talara - Paita - Sechura
    private double caudalEscorrentiaLitoralM3s;
    private double lluviaPromedioLitoralMm;
    private NivelSeveridad severidadLitoral;

    /**
     * Inicializa el balance hidrológico con valores en estado normal.
     */
    public BalanceHidrologicoCuenca() {
        this.severidadCuencaPiura = NivelSeveridad.VERDE_NORMAL;
        this.severidadCuencaChira = NivelSeveridad.VERDE_NORMAL;
        this.severidadHuancabambaQuiroz = NivelSeveridad.VERDE_NORMAL;
        this.severidadLitoral = NivelSeveridad.VERDE_NORMAL;
        this.nivelEmbalsePoechosPorc = 55.0;
        this.nivelEmbalseSanLorenzoPorc = 55.0;
    }

    /**
     * Devuelve el caudal consolidado de la cuenca a la que pertenece un distrito dado.
     *
     * @param distrito entidad territorial consultada.
     * @return caudal de cuenca principal en m³/s.
     */
    public double obtenerCaudalCuencaParaDistrito(EntidadTerritorial distrito) {
        if (distrito == null) {
            return 0.0;
        }
        String cuenca = distrito.getNombreCuenca();
        if (cuenca.contains("Chira")) {
            return caudalAliviaderoPoechosM3s;
        }
        if (cuenca.contains("Piura")) {
            return caudalPuenteSanchezCerroM3s;
        }
        if (cuenca.contains("Huancabamba") || cuenca.contains("Quiroz")) {
            return caudalTorrenteMontaniaM3s;
        }
        return caudalEscorrentiaLitoralM3s;
    }

    /**
     * Devuelve el porcentaje de llenado del embalse asociado a la cuenca del distrito.
     *
     * @param distrito entidad territorial consultada.
     * @return nivel de embalse entre 0 y 100 %.
     */
    public double obtenerNivelEmbalseParaDistrito(EntidadTerritorial distrito) {
        if (distrito == null) {
            return nivelEmbalsePoechosPorc;
        }
        String cuenca = distrito.getNombreCuenca();
        if (cuenca.contains("Quiroz") || cuenca.contains("Huancabamba")
                || "200114".equals(distrito.getCodigoUbigeo())
                || "200111".equals(distrito.getCodigoUbigeo())) {
            return nivelEmbalseSanLorenzoPorc;
        }
        return nivelEmbalsePoechosPorc;
    }

    /**
     * Genera un reporte tabular en español con el estado de las 4 macrocuencas de Piura.
     *
     * @return cadena multilínea formateada.
     */
    public String generarReporteCuencasTexto() {
        StringBuilder sb = new StringBuilder();
        sb.append("  1) Cuenca Río Piura: Caudal Puente Sánchez Cerro = ")
                .append(redondear(caudalPuenteSanchezCerroM3s)).append(" m³/s (Alto/Medio = ")
                .append(redondear(caudalAltoMedioPiuraM3s)).append(" m³/s) | Lluvia prom = ")
                .append(redondear(lluviaPromedioCuencaPiuraMm)).append(" mm | Estado: ")
                .append(severidadCuencaPiura.getEtiqueta()).append("\n");

        sb.append("  2) Cuenca Río Chira - Poechos: Descarga/Aliviadero = ")
                .append(redondear(caudalAliviaderoPoechosM3s)).append(" m³/s (Afluente = ")
                .append(redondear(caudalAfluentePoechosM3s)).append(" m³/s, Embalse Poechos = ")
                .append(redondear(nivelEmbalsePoechosPorc)).append("%) | Lluvia prom = ")
                .append(redondear(lluviaPromedioCuencaChiraMm)).append(" mm | Estado: ")
                .append(severidadCuencaChira.getEtiqueta()).append("\n");

        sb.append("  3) Cuenca Río Huancabamba - Quiroz: Torrente montaña = ")
                .append(redondear(caudalTorrenteMontaniaM3s)).append(" m³/s (Embalse San Lorenzo = ")
                .append(redondear(nivelEmbalseSanLorenzoPorc)).append("%) | Lluvia prom = ")
                .append(redondear(lluviaPromedioHuancabambaQuirozMm)).append(" mm | Estado: ")
                .append(severidadHuancabambaQuiroz.getEtiqueta()).append("\n");

        sb.append("  4) Intercuenca Litoral Talara - Paita - Sechura: Escorrentía = ")
                .append(redondear(caudalEscorrentiaLitoralM3s)).append(" m³/s | Lluvia prom = ")
                .append(redondear(lluviaPromedioLitoralMm)).append(" mm | Estado: ")
                .append(severidadLitoral.getEtiqueta()).append("\n");
        return sb.toString();
    }

    private static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }

    public double getCaudalAltoMedioPiuraM3s() {
        return caudalAltoMedioPiuraM3s;
    }

    public void setCaudalAltoMedioPiuraM3s(double caudalAltoMedioPiuraM3s) {
        this.caudalAltoMedioPiuraM3s = Math.max(0.0, caudalAltoMedioPiuraM3s);
    }

    public double getCaudalPuenteSanchezCerroM3s() {
        return caudalPuenteSanchezCerroM3s;
    }

    public void setCaudalPuenteSanchezCerroM3s(double caudalPuenteSanchezCerroM3s) {
        this.caudalPuenteSanchezCerroM3s = Math.max(0.0, caudalPuenteSanchezCerroM3s);
    }

    public double getLluviaPromedioCuencaPiuraMm() {
        return lluviaPromedioCuencaPiuraMm;
    }

    public void setLluviaPromedioCuencaPiuraMm(double lluviaPromedioCuencaPiuraMm) {
        this.lluviaPromedioCuencaPiuraMm = Math.max(0.0, lluviaPromedioCuencaPiuraMm);
    }

    public NivelSeveridad getSeveridadCuencaPiura() {
        return severidadCuencaPiura;
    }

    public void setSeveridadCuencaPiura(NivelSeveridad severidadCuencaPiura) {
        this.severidadCuencaPiura = (severidadCuencaPiura != null) ? severidadCuencaPiura : NivelSeveridad.VERDE_NORMAL;
    }

    public double getCaudalAfluentePoechosM3s() {
        return caudalAfluentePoechosM3s;
    }

    public void setCaudalAfluentePoechosM3s(double caudalAfluentePoechosM3s) {
        this.caudalAfluentePoechosM3s = Math.max(0.0, caudalAfluentePoechosM3s);
    }

    public double getNivelEmbalsePoechosPorc() {
        return nivelEmbalsePoechosPorc;
    }

    public void setNivelEmbalsePoechosPorc(double nivelEmbalsePoechosPorc) {
        this.nivelEmbalsePoechosPorc = Math.max(0.0, Math.min(100.0, nivelEmbalsePoechosPorc));
    }

    public double getCaudalAliviaderoPoechosM3s() {
        return caudalAliviaderoPoechosM3s;
    }

    public void setCaudalAliviaderoPoechosM3s(double caudalAliviaderoPoechosM3s) {
        this.caudalAliviaderoPoechosM3s = Math.max(0.0, caudalAliviaderoPoechosM3s);
    }

    public double getLluviaPromedioCuencaChiraMm() {
        return lluviaPromedioCuencaChiraMm;
    }

    public void setLluviaPromedioCuencaChiraMm(double lluviaPromedioCuencaChiraMm) {
        this.lluviaPromedioCuencaChiraMm = Math.max(0.0, lluviaPromedioCuencaChiraMm);
    }

    public NivelSeveridad getSeveridadCuencaChira() {
        return severidadCuencaChira;
    }

    public void setSeveridadCuencaChira(NivelSeveridad severidadCuencaChira) {
        this.severidadCuencaChira = (severidadCuencaChira != null) ? severidadCuencaChira : NivelSeveridad.VERDE_NORMAL;
    }

    public double getCaudalTorrenteMontaniaM3s() {
        return caudalTorrenteMontaniaM3s;
    }

    public void setCaudalTorrenteMontaniaM3s(double caudalTorrenteMontaniaM3s) {
        this.caudalTorrenteMontaniaM3s = Math.max(0.0, caudalTorrenteMontaniaM3s);
    }

    public double getNivelEmbalseSanLorenzoPorc() {
        return nivelEmbalseSanLorenzoPorc;
    }

    public void setNivelEmbalseSanLorenzoPorc(double nivelEmbalseSanLorenzoPorc) {
        this.nivelEmbalseSanLorenzoPorc = Math.max(0.0, Math.min(100.0, nivelEmbalseSanLorenzoPorc));
    }

    public double getLluviaPromedioHuancabambaQuirozMm() {
        return lluviaPromedioHuancabambaQuirozMm;
    }

    public void setLluviaPromedioHuancabambaQuirozMm(double lluviaPromedioHuancabambaQuirozMm) {
        this.lluviaPromedioHuancabambaQuirozMm = Math.max(0.0, lluviaPromedioHuancabambaQuirozMm);
    }

    public NivelSeveridad getSeveridadHuancabambaQuiroz() {
        return severidadHuancabambaQuiroz;
    }

    public void setSeveridadHuancabambaQuiroz(NivelSeveridad severidadHuancabambaQuiroz) {
        this.severidadHuancabambaQuiroz = (severidadHuancabambaQuiroz != null)
                ? severidadHuancabambaQuiroz
                : NivelSeveridad.VERDE_NORMAL;
    }

    public double getCaudalEscorrentiaLitoralM3s() {
        return caudalEscorrentiaLitoralM3s;
    }

    public void setCaudalEscorrentiaLitoralM3s(double caudalEscorrentiaLitoralM3s) {
        this.caudalEscorrentiaLitoralM3s = Math.max(0.0, caudalEscorrentiaLitoralM3s);
    }

    public double getLluviaPromedioLitoralMm() {
        return lluviaPromedioLitoralMm;
    }

    public void setLluviaPromedioLitoralMm(double lluviaPromedioLitoralMm) {
        this.lluviaPromedioLitoralMm = Math.max(0.0, lluviaPromedioLitoralMm);
    }

    public NivelSeveridad getSeveridadLitoral() {
        return severidadLitoral;
    }

    public void setSeveridadLitoral(NivelSeveridad severidadLitoral) {
        this.severidadLitoral = (severidadLitoral != null) ? severidadLitoral : NivelSeveridad.VERDE_NORMAL;
    }
}
