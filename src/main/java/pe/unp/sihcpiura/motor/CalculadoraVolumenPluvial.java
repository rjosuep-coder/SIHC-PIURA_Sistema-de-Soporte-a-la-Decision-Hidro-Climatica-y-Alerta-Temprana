package pe.unp.sihcpiura.motor;

/**
 * Calculadora volumétrica multiescala de 4 niveles ({@code 1,000 L -> 10,000 L -> 100,000 L -> 1,000,000 L})
 * para proyectar acumulación pluvial en altura de agua sobre suelo ({@code cm}) y volumen captado
 * sobre un área de referencia municipal ({@code 1,500 m²}) en rango continuo desde
 * {@code 15 min} ({@code 0.25 h}) hasta {@code 12 h} ({@code 12.0 h}).
 *
 * @author RJp
 */
public final class CalculadoraVolumenPluvial {

    /** Área de captación municipal de referencia en metros cuadrados (1 mm = 1,500 L). */
    public static final double AREA_CAPTACION_REFERENCIA_M2 = 1500.0;

    /** Duraciones límite de la ventana continua de tormenta en horas (15 min a 12 h). */
    public static final double HORAS_MIN_PROYECCION = 0.25;
    public static final double HORAS_MAX_PROYECCION = 12.0;

    /** Capacidades tope oficiales de los 4 niveles del medidor cilíndrico en litros. */
    public static final double TOPE_NIVEL_1_LITROS = 1000.0;
    public static final double TOPE_NIVEL_2_LITROS = 10000.0;
    public static final double TOPE_NIVEL_3_LITROS = 100000.0;
    public static final double TOPE_NIVEL_4_LITROS = 1000000.0;

    private final double intensidadDiariaMm;
    private final double horasProyeccion;
    private final double pendientePorcentaje;
    private final double saturacionApiPorcentaje;
    private final boolean modoIntensidadHoraria;

    private final double lluviaVentanaMm;
    private final double alturaAguaSueloCm;
    private final double litrosAcumulados;
    private final double metrosCubicosAcumulados;
    private final int nivelEscala;
    private final double capacidadTopeLitros;
    private final double porcentajeLlenadoCilindro;
    private final double equivalenciaUnidades;
    private final String nombreTanqueNivel;
    private final String etiquetaUnidadAnalogia;

    /**
     * Calcula todas las métricas volumétricas para una intensidad diaria ({@code mm/día}) y duración dadas.
     *
     * @param intensidadDiariaMm intensidad de lluvia en {@code mm/día} (&gt;= 0).
     * @param horasProyeccion duración de la ventana proyectada en horas ({@code 0.25..12.0}).
     * @param pendientePorcentaje pendiente del terreno en porcentaje (&gt;= 0).
     * @param saturacionApiPorcentaje saturación antecedente del suelo en porcentaje (0 a 100).
     */
    public CalculadoraVolumenPluvial(
            double intensidadDiariaMm,
            double horasProyeccion,
            double pendientePorcentaje,
            double saturacionApiPorcentaje) {
        this(intensidadDiariaMm, horasProyeccion, pendientePorcentaje, saturacionApiPorcentaje, false);
    }

    /**
     * Calcula todas las métricas volumétricas interpretando la intensidad como {@code mm/h} en
     * Modo En Vivo o como {@code mm/día} en Modo Simulador.
     *
     * @param intensidadLluviaMm intensidad en {@code mm/h} (en vivo) o {@code mm/día} (simulador).
     * @param horasProyeccion duración de la ventana proyectada en horas ({@code 0.25..12.0}).
     * @param pendientePorcentaje pendiente del terreno en porcentaje (&gt;= 0).
     * @param saturacionApiPorcentaje saturación antecedente del suelo en porcentaje (0 a 100).
     * @param esIntensidadHorariaEnVivo {@code true} si {@code intensidadLluviaMm} ya representa {@code mm/h}.
     */
    public CalculadoraVolumenPluvial(
            double intensidadLluviaMm,
            double horasProyeccion,
            double pendientePorcentaje,
            double saturacionApiPorcentaje,
            boolean esIntensidadHorariaEnVivo) {
        this.intensidadDiariaMm = Math.max(0.0, intensidadLluviaMm);
        this.horasProyeccion = (horasProyeccion <= 0.0001)
                ? 0.0
                : Math.max(HORAS_MIN_PROYECCION, Math.min(HORAS_MAX_PROYECCION, horasProyeccion));
        this.pendientePorcentaje = Math.max(0.0, pendientePorcentaje);
        this.saturacionApiPorcentaje = Math.max(0.0, Math.min(100.0, saturacionApiPorcentaje));
        this.modoIntensidadHoraria = esIntensidadHorariaEnVivo;

        if (this.intensidadDiariaMm < 0.15 || this.horasProyeccion <= 0.0001) {
            this.lluviaVentanaMm = 0.0;
            this.alturaAguaSueloCm = 0.0;
            this.litrosAcumulados = 0.0;
        } else {
            if (esIntensidadHorariaEnVivo) {
                // En Modo En Vivo la intensidad ya está en mm/h: multiplicar directo por horas sin dividir entre 24
                this.lluviaVentanaMm = this.intensidadDiariaMm * this.horasProyeccion;
            } else {
                // En Simulador Diario se escala la tormenta diaria mm/día con la curva IDF
                double factorDuracion = Math.pow(this.horasProyeccion / 24.0, 0.72);
                this.lluviaVentanaMm = this.intensidadDiariaMm * factorDuracion;
            }

            // Altura de lámina acumulada en vía urbana/suelo (cm): mayor en zonas planas y suelo saturado
            double retencionPlanicie = Math.max(0.28, 1.15 - Math.min(0.82, this.pendientePorcentaje / 30.0));
            double factorSaturacion = 0.45 + 0.65 * (this.saturacionApiPorcentaje / 100.0);
            this.alturaAguaSueloCm = (this.lluviaVentanaMm / 10.0) * retencionPlanicie * factorSaturacion * 2.4;

            // 1 mm de lluvia equivale exactamente a 1 L/m²
            this.litrosAcumulados = this.lluviaVentanaMm * AREA_CAPTACION_REFERENCIA_M2;
        }

        this.metrosCubicosAcumulados = this.litrosAcumulados / 1000.0;
        this.capacidadTopeLitros = obtenerCapacidadTopeCilindro(this.litrosAcumulados);

        if (this.capacidadTopeLitros <= TOPE_NIVEL_1_LITROS) {
            this.nivelEscala = 1;
            this.nombreTanqueNivel = "Tanque Estándar 1,000 L";
            this.etiquetaUnidadAnalogia = "× Tanques 1,000 L";
            this.equivalenciaUnidades = this.litrosAcumulados / TOPE_NIVEL_1_LITROS;
        } else if (this.capacidadTopeLitros <= TOPE_NIVEL_2_LITROS) {
            this.nivelEscala = 2;
            this.nombreTanqueNivel = "Cisterna Mayor 10,000 L";
            this.etiquetaUnidadAnalogia = "× Cisternas 10,000 L";
            this.equivalenciaUnidades = this.litrosAcumulados / TOPE_NIVEL_2_LITROS;
        } else if (this.capacidadTopeLitros <= TOPE_NIVEL_3_LITROS) {
            this.nivelEscala = 3;
            this.nombreTanqueNivel = "Reservorio Municipal 100,000 L";
            this.etiquetaUnidadAnalogia = "× Reservorios 100,000 L";
            this.equivalenciaUnidades = this.litrosAcumulados / TOPE_NIVEL_3_LITROS;
        } else {
            this.nivelEscala = 4;
            this.nombreTanqueNivel = "Macro-Reservorio 1,000,000 L / 1,000 m³";
            this.etiquetaUnidadAnalogia = "× Macro-Reservorios 1M L";
            this.equivalenciaUnidades = this.litrosAcumulados / TOPE_NIVEL_4_LITROS;
        }

        this.porcentajeLlenadoCilindro = Math.min(100.0,
                (this.litrosAcumulados / this.capacidadTopeLitros) * 100.0);
    }

    /**
     * Determina automáticamente el tope de capacidad del cilindro en 4 escalas logarítmicas:
     * {@code 1,000 L -> 10,000 L -> 100,000 L -> 1,000,000 L}.
     *
     * @param litros volumen acumulado en litros.
     * @return capacidad tope del nivel correspondiente.
     */
    public static double obtenerCapacidadTopeCilindro(double litros) {
        if (litros <= TOPE_NIVEL_1_LITROS) {
            return TOPE_NIVEL_1_LITROS;
        }
        if (litros <= TOPE_NIVEL_2_LITROS) {
            return TOPE_NIVEL_2_LITROS;
        }
        if (litros <= TOPE_NIVEL_3_LITROS) {
            return TOPE_NIVEL_3_LITROS;
        }
        return TOPE_NIVEL_4_LITROS;
    }

    public double getIntensidadDiariaMm() {
        return intensidadDiariaMm;
    }

    public boolean isModoIntensidadHoraria() {
        return modoIntensidadHoraria;
    }

    public double getHorasProyeccion() {
        return horasProyeccion;
    }

    public double getPendientePorcentaje() {
        return pendientePorcentaje;
    }

    public double getSaturacionApiPorcentaje() {
        return saturacionApiPorcentaje;
    }

    public double getLluviaVentanaMm() {
        return lluviaVentanaMm;
    }

    public double getAlturaAguaSueloCm() {
        return alturaAguaSueloCm;
    }

    public double getLitrosAcumulados() {
        return litrosAcumulados;
    }

    public double getMetrosCubicosAcumulados() {
        return metrosCubicosAcumulados;
    }

    public int getNivelEscala() {
        return nivelEscala;
    }

    public double getCapacidadTopeLitros() {
        return capacidadTopeLitros;
    }

    public double getPorcentajeLlenadoCilindro() {
        return porcentajeLlenadoCilindro;
    }

    public double getEquivalenciaUnidades() {
        return equivalenciaUnidades;
    }

    public String getNombreTanqueNivel() {
        return nombreTanqueNivel;
    }

    /**
     * Formatea en español una duración continua de tormenta entre {@code 0.25 h} ({@code 15 min})
     * y {@code 12.0 h} ({@code 12 h}).
     *
     * @param horas duración proyectada en horas.
     * @return etiqueta compacta legible (ej. {@code "15 min"}, {@code "1 h"}, {@code "1 h 30 min"}, {@code "12 h"}).
     */
    public static String formatearDuracionHoras(double horas) {
        double hAcotada = Math.max(HORAS_MIN_PROYECCION, Math.min(HORAS_MAX_PROYECCION, horas));
        int totalMinutos = (int) Math.round(hAcotada * 60.0);
        if (totalMinutos < 60) {
            return totalMinutos + " min";
        }
        int hrs = totalMinutos / 60;
        int mins = totalMinutos % 60;
        if (mins == 0) {
            return hrs + " h";
        }
        return hrs + " h " + mins + " min";
    }

    public String getEtiquetaUnidadAnalogia() {
        return etiquetaUnidadAnalogia;
    }
}
