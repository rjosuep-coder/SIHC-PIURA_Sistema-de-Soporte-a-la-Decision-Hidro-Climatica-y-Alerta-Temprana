package pe.unp.sihcpiura.datos;

import pe.unp.sihcpiura.modelo.EscenarioSimulacion;

/**
 * Catálogo de perfiles oceánico-atmosféricos históricos basados en registros ICEN (Niño 1+2)
 * del IGP / ENFEN para la costa de Piura (2007-2026) y escenarios de simulación predefinidos
 * listos para análisis comparativo en el sistema SIHC-PIURA.
 *
 * @author RJp
 */
public final class CatalogoEscenariosReales {

    /**
     * Perfil histórico anual con parámetros de forzamiento oceánico y sinóptico observados en Piura.
     *
     * @author RJp
     */
    public static final class PerfilClimaticoAnual {

        private final int anio;
        private final String clasificacionEnfen;
        private final double anomaliaTsmVerano;
        private final double factorPluvial;
        private final double caidaBarometricaHpa;
        private final double desplazamientoZcitGrados;
        private final double factorTrasvase;

        /**
         * Construye un perfil climático anual calibrado.
         *
         * @param anio año calendario (2007 a 2026).
         * @param clasificacionEnfen categoría oficial ENFEN/ICEN de referencia.
         * @param anomaliaTsmVerano anomalía pico de verano en región Niño 1+2 (°C).
         * @param factorPluvial multiplicador pluvial regional respecto a climatología neutra.
         * @param caidaBarometricaHpa caída barométrica máxima en verano (hPa).
         * @param desplazamientoZcitGrados corrimiento hacia el sur de la ZCIT en grados.
         * @param factorTrasvase refuerzo de humedad trasandina (0.0 a 0.4).
         */
        public PerfilClimaticoAnual(
                int anio,
                String clasificacionEnfen,
                double anomaliaTsmVerano,
                double factorPluvial,
                double caidaBarometricaHpa,
                double desplazamientoZcitGrados,
                double factorTrasvase) {
            this.anio = anio;
            this.clasificacionEnfen = clasificacionEnfen;
            this.anomaliaTsmVerano = anomaliaTsmVerano;
            this.factorPluvial = factorPluvial;
            this.caidaBarometricaHpa = caidaBarometricaHpa;
            this.desplazamientoZcitGrados = desplazamientoZcitGrados;
            this.factorTrasvase = factorTrasvase;
        }

        public int getAnio() {
            return anio;
        }

        public String getClasificacionEnfen() {
            return clasificacionEnfen;
        }

        public double getAnomaliaTsmVerano() {
            return anomaliaTsmVerano;
        }

        public double getFactorPluvial() {
            return factorPluvial;
        }

        public double getCaidaBarometricaHpa() {
            return caidaBarometricaHpa;
        }

        public double getDesplazamientoZcitGrados() {
            return desplazamientoZcitGrados;
        }

        public double getFactorTrasvase() {
            return factorTrasvase;
        }
    }

    private static final PerfilClimaticoAnual[] PERFILES_2007_2026 = {
        new PerfilClimaticoAnual(2007, "La Niña Costera Débil", -1.1, 0.52, 0.0, 0.8, 0.02),
        new PerfilClimaticoAnual(2008, "El Niño Moderado", 1.3, 1.55, 1.5, -1.1, 0.12),
        new PerfilClimaticoAnual(2009, "Transición Neutra / Cálida", 0.7, 1.15, 0.7, -0.4, 0.06),
        new PerfilClimaticoAnual(2010, "La Niña Costera Moderada", -1.4, 0.46, 0.0, 1.0, 0.01),
        new PerfilClimaticoAnual(2011, "Condición Neutra", -0.2, 0.92, 0.2, 0.2, 0.03),
        new PerfilClimaticoAnual(2012, "El Niño Costero Moderado", 1.4, 1.62, 1.8, -1.2, 0.10),
        new PerfilClimaticoAnual(2013, "Condición Neutra", -0.3, 0.88, 0.1, 0.3, 0.04),
        new PerfilClimaticoAnual(2014, "Condición Neutra", 0.3, 1.04, 0.4, -0.2, 0.05),
        new PerfilClimaticoAnual(2015, "El Niño Global / Costero Moderado", 1.8, 1.75, 2.2, -1.5, 0.14),
        new PerfilClimaticoAnual(2016, "El Niño Moderado (Fin de evento)", 1.5, 1.68, 1.9, -1.3, 0.11),
        new PerfilClimaticoAnual(2017, "El Niño Costero Extraordinario 2017", 3.8, 4.10, 4.8, -3.8, 0.25),
        new PerfilClimaticoAnual(2018, "Condición Neutra", -0.4, 0.86, 0.1, 0.3, 0.03),
        new PerfilClimaticoAnual(2019, "Condición Neutra / Cálida Débil", 0.4, 1.10, 0.5, -0.3, 0.06),
        new PerfilClimaticoAnual(2020, "Condición Neutra", 0.0, 0.96, 0.2, 0.0, 0.04),
        new PerfilClimaticoAnual(2021, "La Niña Costera Fría", -1.2, 0.54, 0.0, 0.9, 0.02),
        new PerfilClimaticoAnual(2022, "La Niña Costera Seca", -1.5, 0.42, 0.0, 1.1, 0.01),
        new PerfilClimaticoAnual(2023, "Ciclón Yaku + El Niño Costero 2023", 3.4, 3.85, 7.6, -3.5, 0.28),
        new PerfilClimaticoAnual(2024, "Condición Neutra Post-Niño", 0.2, 1.02, 0.3, -0.1, 0.05),
        new PerfilClimaticoAnual(2025, "Condición Neutra Estacional", 0.1, 1.00, 0.2, 0.0, 0.05),
        new PerfilClimaticoAnual(2026, "Condición Neutra Estacional", 0.2, 1.03, 0.3, -0.1, 0.05)
    };

    private CatalogoEscenariosReales() {
    }

    /**
     * Obtiene el perfil histórico ENFEN para un año entre 2007 y 2026.
     *
     * @param anio año consultado.
     * @return perfil anual correspondiente (o perfil neutro por defecto fuera de rango).
     */
    public static PerfilClimaticoAnual obtenerPerfilAnual(int anio) {
        for (int i = 0; i < PERFILES_2007_2026.length; i++) {
            if (PERFILES_2007_2026[i].getAnio() == anio) {
                return PERFILES_2007_2026[i];
            }
        }
        return new PerfilClimaticoAnual(anio, "Referencia Neutra", 0.0, 1.0, 0.2, 0.0, 0.04);
    }

    /**
     * Calcula la anomalía ICEN mensual realista considerando que los eventos extremos
     * de 2017 y 2023 alcanzaron su máximo térmico entre febrero y abril (+2.8 °C a +4.2 °C).
     *
     * @param anio año del registro.
     * @param mes mes (1 a 12).
     * @return anomalía mensual de TSM en grados Celsius.
     */
    public static double calcularAnomaliaIcenMensual(int anio, int mes) {
        PerfilClimaticoAnual perfil = obtenerPerfilAnual(anio);
        double base = perfil.getAnomaliaTsmVerano();

        if (anio == 2017) {
            if (mes == 2) {
                return 3.4;
            }
            if (mes == 3) {
                return 4.1;
            }
            if (mes == 4) {
                return 2.9;
            }
            if (mes == 1 || mes == 5) {
                return 2.1;
            }
            return 0.6 + (mes <= 7 ? 0.4 : -0.3);
        }

        if (anio == 2023) {
            if (mes == 2) {
                return 2.6;
            }
            if (mes == 3) {
                return 3.5;
            }
            if (mes == 4) {
                return 3.8;
            }
            if (mes >= 5 && mes <= 8) {
                return 3.1;
            }
            return 2.2;
        }

        // Modulación estacional estándar para años normales, moderados o La Niña
        double pesoMes = (mes >= 1 && mes <= 4) ? 1.0 : (mes == 5 || mes == 12 ? 0.68 : 0.45);
        return base * pesoMes;
    }

    /**
     * Calcula la caída barométrica mensual respecto a la presión estándar costera (1012.0 hPa),
     * incorporando el mínimo barométrico excepcional de marzo-abril 2023 asociado al Ciclón Yaku.
     *
     * @param anio año del registro.
     * @param mes mes (1 a 12).
     * @return descenso de presión en hPa (&gt;= 0).
     */
    public static double calcularCaidaBarometricaMensual(int anio, int mes) {
        PerfilClimaticoAnual perfil = obtenerPerfilAnual(anio);
        if (anio == 2023 && (mes == 3 || mes == 4)) {
            return (mes == 3) ? 8.0 : 6.2; // Lleva 1012 hPa a ~1004 hPa en costa
        }
        if (anio == 2017 && (mes == 2 || mes == 3)) {
            return 4.8;
        }
        double peso = (mes >= 1 && mes <= 4) ? 1.0 : 0.25;
        return perfil.getCaidaBarometricaHpa() * peso;
    }

    /**
     * Construye el catálogo de 5 escenarios predefinidos listos para selección en la interfaz
     * y ejecución en el motor de simulación.
     *
     * @return arreglo de 5 escenarios preconfigurados.
     */
    public static EscenarioSimulacion[] obtenerEscenariosPredefinidos() {
        EscenarioSimulacion[] escenarios = new EscenarioSimulacion[5];

        escenarios[0] = new EscenarioSimulacion(
                "Condición Normal Estacional",
                2,
                24.8, 0.1, 70.0, 34.0, 1011.5, 28.0, 520.0, 1.8, 210.0, 1.2, 0.28, 1.0, 26.0, 65.0,
                0.0, 0, 0, "Referencia Climatológica"
        );

        escenarios[1] = new EscenarioSimulacion(
                "El Niño Extraordinario 1983/1998",
                3,
                29.6, 4.6, 91.0, 68.0, 1005.5, 33.4, 2950.0, 7.2, 250.0, -4.2, 0.78, 1.0, 88.0, 320.0,
                0.0, 0, 0, "Referencia Histórica 1983/1998"
        );

        escenarios[2] = new EscenarioSimulacion(
                "El Niño Costero 2017",
                3,
                29.1, 4.1, 89.0, 64.0, 1007.2, 32.8, 2650.0, 6.5, 240.0, -3.5, 0.72, 1.0, 84.0, 260.0,
                0.0, 0, 0, "Evento Feb-Mar 2017"
        );

        escenarios[3] = new EscenarioSimulacion(
                "Ciclón Yaku + Niño Costero 2023",
                3,
                29.2, 3.5, 92.0, 66.0, 1004.0, 32.2, 2780.0, 7.6, 265.0, -3.2, 0.80, 1.0, 86.0, 240.0,
                0.0, 0, 0, "Evento Mar-Abr 2023"
        );

        escenarios[4] = new EscenarioSimulacion(
                "Sequía / La Niña Costera",
                8,
                19.4, -1.6, 61.0, 20.0, 1014.8, 22.8, 180.0, 0.6, 185.0, 3.8, 0.12, 1.0, 10.0, 18.0,
                0.0, 0, 0, "Referencia Déficit Hídrico"
        );

        return escenarios;
    }
}
