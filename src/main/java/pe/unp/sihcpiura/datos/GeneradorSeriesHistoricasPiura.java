package pe.unp.sihcpiura.datos;

import pe.unp.sihcpiura.estructuras.ArbolJerarquicoPiura;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.NivelJerarquia;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;
import pe.unp.sihcpiura.modelo.ZonaGeografica;

/**
 * Motor generador de series históricas de 20 años (2007-2026, 240 meses por distrito = 15,600 registros)
 * calibrado con las características geográficas de Piura y las anomalías históricas ICEN/ENFEN
 * (incluyendo El Niño Costero 2017 y Ciclón Yaku 2023). Utiliza un generador determinista propio
 * Xorshift64 sembrado por UBIGEO.
 *
 * @author RJp
 */
public final class GeneradorSeriesHistoricasPiura {

    /** Año inicial de la serie histórica de 20 años. */
    public static final int ANIO_INICIO = 2007;

    /** Año final de la serie histórica de 20 años. */
    public static final int ANIO_FIN = 2026;

    /**
     * Generador pseudoaleatorio determinista Xorshift64 implementado desde cero.
     *
     * @author RJp
     */
    private static final class GeneradorXorshift64 {

        private long estado;

        GeneradorXorshift64(long semilla) {
            this.estado = (semilla == 0L) ? 0x9E3779B97F4A7C15L : semilla;
        }

        long siguienteLong() {
            long x = estado;
            x ^= (x << 13);
            x ^= (x >>> 7);
            x ^= (x << 17);
            estado = x;
            return x;
        }

        double siguienteUnitario() {
            long positivo = siguienteLong() & 0x7FFFFFFFFFFFFFFFL;
            return (double) positivo / (double) Long.MAX_VALUE;
        }

        double siguienteRango(double min, double max) {
            return min + (max - min) * siguienteUnitario();
        }
    }

    private GeneradorSeriesHistoricasPiura() {
    }

    /**
     * Genera e inserta 240 registros mensuales (2007 a 2026) en cada uno de los 65 distritos
     * del árbol territorial de Piura (15,600 registros en total), recalcula estadísticas por nodo
     * y ejecuta la agregación postorden hacia provincias y región.
     *
     * @param arbol árbol jerárquico completo de Piura.
     * @return cantidad total de registros generados en todo el árbol.
     */
    public static int poblarSeries20Anios(ArbolJerarquicoPiura arbol) {
        if (arbol == null) {
            throw new IllegalArgumentException("El árbol territorial no puede ser nulo.");
        }

        NodoArbolTerritorial[] distritos = arbol.obtenerNodosPorNivel(NivelJerarquia.DISTRITO);
        int totalGenerados = 0;

        for (int i = 0; i < distritos.length; i++) {
            EntidadTerritorial distrito = distritos[i].getEntidad();
            distrito.getHistorialClimatico().limpiar();
            totalGenerados += poblarDistrito20Anios(distrito);
            distrito.recalcularEstadisticas();
        }

        arbol.agregarResultadosPostorden();
        return totalGenerados;
    }

    private static int poblarDistrito20Anios(EntidadTerritorial distrito) {
        long semilla = Long.parseLong(distrito.getCodigoUbigeo()) * 6364136223846793005L + 1442695040888963407L;
        GeneradorXorshift64 rng = new GeneradorXorshift64(semilla);

        ZonaGeografica zona = distrito.getZona();
        double altitud = distrito.getAltitudMsnm();
        double factorOrografico = zona.getFactorOrograficoBase()
                * (1.0 + (distrito.getPendienteTerrenoPorcentaje() / 100.0) * 0.18);
        double exposicionMar = distrito.getFactorExposicionMarina();
        double ajusteLatitudNorte = clamp((-4.0 - distrito.getLatitud()) * -0.5, -0.4, 0.8);

        double saturacionPreviaApi = 18.0;
        int generados = 0;

        for (int anio = ANIO_INICIO; anio <= ANIO_FIN; anio++) {
            CatalogoEscenariosReales.PerfilClimaticoAnual perfil = CatalogoEscenariosReales.obtenerPerfilAnual(anio);

            for (int mes = 1; mes <= 12; mes++) {
                // Ciclo térmico oceánico estacional en Paita/Talara (~25.5°C en Feb-Mar, ~19.5°C en Ago-Sep)
                double tsmClimatica = 22.3 + 2.9 * Math.cos(((mes - 2.4) / 12.0) * 2.0 * Math.PI);
                double anomaliaIcen = CatalogoEscenariosReales.calcularAnomaliaIcenMensual(anio, mes)
                        + rng.siguienteRango(-0.22, 0.22);
                anomaliaIcen = clamp(anomaliaIcen, -3.5, 5.0);

                double tsmLocal = clamp(tsmClimatica + anomaliaIcen + ajusteLatitudNorte * 0.6, 15.0, 32.5);

                // Estacionalidad pluviométrica de Piura: pico Feb-Mar, transición Ene/Abr, seco Jun-Nov
                double pesoEstacional = calcularPesoEstacionalLluvia(mes, zona);
                double caidaBaro = CatalogoEscenariosReales.calcularCaidaBarometricaMensual(anio, mes);

                // Presión atmosférica ajustada por altitud y depresión ciclónica (1004 hPa en costa en 2023)
                double presionNivelMar = 1012.2 + (mes >= 6 && mes <= 10 ? 2.2 : -0.6) - caidaBaro
                        + rng.siguienteRango(-0.5, 0.5);
                double presionLocal = clamp(presionNivelMar * Math.exp(-altitud / 8400.0), 580.0, 1025.0);

                // Temperatura del aire con gradiente vertical de -6.5 °C por km de altitud
                double tempBaseCosta = 25.5 + 3.2 * Math.cos(((mes - 2.5) / 12.0) * 2.0 * Math.PI)
                        + anomaliaIcen * 0.55 * (0.4 + 0.6 * exposicionMar);
                double tempAire = clamp(tempBaseCosta - (6.5 * altitud / 1000.0) + rng.siguienteRango(-0.7, 0.7),
                        7.0, 39.5);

                // Humedad relativa y trasvase amazónico (Oct-Abr en zonas andinas)
                double trasvaseBase = (mes >= 10 || mes <= 4) ? 0.42 : 0.14;
                if (zona == ZonaGeografica.SIERRA_ANDINA) {
                    trasvaseBase += 0.28;
                } else if (zona == ZonaGeografica.PIEDEMONTE_VALLE_ALTO) {
                    trasvaseBase += 0.16;
                }
                trasvaseBase += (mes >= 1 && mes <= 4) ? perfil.getFactorTrasvase() : perfil.getFactorTrasvase() * 0.3;
                double trasvase = clamp(trasvaseBase + rng.siguienteRango(-0.04, 0.04), 0.0, 1.0);

                double humedadBase = 62.0 + 18.0 * pesoEstacional + 8.0 * exposicionMar
                        + (zona == ZonaGeografica.SIERRA_ANDINA ? 9.0 : 0.0)
                        + Math.max(0.0, anomaliaIcen) * 2.4;
                double humedad = clamp(humedadBase + rng.siguienteRango(-3.0, 3.0), 32.0, 99.0);

                double aguaPrecipitable = clamp(
                        20.0 + 24.0 * pesoEstacional + Math.max(0.0, anomaliaIcen) * 5.2
                                - (altitud / 1000.0) * 4.5 + rng.siguienteRango(-2.0, 2.0),
                        8.0, 82.0);

                // Energía convectiva y dinámica de viento
                double cape = clamp(
                        180.0 + 1150.0 * pesoEstacional + Math.max(0.0, anomaliaIcen) * 340.0
                                + caidaBaro * 95.0 + rng.siguienteRango(-70.0, 90.0),
                        40.0, 4200.0);

                double convergencia = clamp(
                        0.4 + 2.8 * pesoEstacional + Math.max(0.0, anomaliaIcen) * 0.85
                                + caidaBaro * 0.35 + rng.siguienteRango(-0.3, 0.3),
                        -2.0, 14.0);

                double dirViento = (mes >= 1 && mes <= 4 && anomaliaIcen > 1.5)
                        ? rng.siguienteRango(225.0, 305.0)
                        : rng.siguienteRango(175.0, 235.0);

                double latZcit = clamp(
                        2.5 - 3.6 * pesoEstacional + perfil.getDesplazamientoZcitGrados() * (pesoEstacional > 0.3 ? 1.0 : 0.3),
                        -6.5, 6.0);

                // Precipitación máxima diaria representativa (mm/día) calibrada según SENAMHI Piura
                double lluvia = calcularLluviaDiariaCalibrada(
                        anio, mes, zona, distrito, factorOrografico,
                        pesoEstacional, anomaliaIcen, caidaBaro, trasvase, rng
                );
                double factorMensual = (zona == ZonaGeografica.SIERRA_ANDINA)
                        ? 9.2
                        : ((mes >= 1 && mes <= 4) ? 6.8 : 3.5);
                double lluviaMensual = lluvia * factorMensual;

                // Saturación antecedente del suelo (API) con memoria del mes previo
                double saturacionApi = clamp(
                        saturacionPreviaApi * 0.42 + (lluvia * 0.58) + (humedad * 0.12),
                        4.0, 99.0);
                saturacionPreviaApi = saturacionApi;

                // Caudal de cuenca asociado (m3/s)
                double escalaCuenca = obtenerEscalaCuenca(distrito);
                double caudal = Math.max(1.5,
                        escalaCuenca * (0.20 + 0.12 * lluvia + 0.015 * saturacionApi)
                                * (1.0 + rng.siguienteRango(-0.08, 0.08)));

                RegistroHidroClimatico reg = new RegistroHidroClimatico(
                        anio, mes, 15,
                        tsmLocal, anomaliaIcen, humedad, aguaPrecipitable, presionLocal,
                        tempAire, cape, convergencia, dirViento, latZcit,
                        trasvase, factorOrografico, saturacionApi, caudal, lluvia
                );
                reg.setPrecipitacionMensualAcumuladaMm(lluviaMensual);
                distrito.agregarRegistroHistorico(reg);
                generados++;
            }
        }
        return generados;
    }

    private static double calcularPesoEstacionalLluvia(int mes, ZonaGeografica zona) {
        double base;
        switch (mes) {
            case 2:
                base = 0.95;
                break;
            case 3:
                base = 1.00;
                break;
            case 1:
                base = 0.65;
                break;
            case 4:
                base = 0.58;
                break;
            case 12:
                base = 0.28;
                break;
            case 5:
                base = 0.22;
                break;
            case 11:
                base = 0.14;
                break;
            case 10:
                base = 0.12;
                break;
            default:
                base = 0.04;
                break;
        }
        if (zona == ZonaGeografica.SIERRA_ANDINA) {
            // La sierra mantiene lluvias convectivas de octubre a abril
            if (mes >= 10 || mes <= 4) {
                base = Math.max(base, 0.48);
            } else {
                base = Math.max(base, 0.14);
            }
        } else if (zona == ZonaGeografica.PIEDEMONTE_VALLE_ALTO && (mes >= 12 || mes <= 4)) {
            base = Math.max(base, 0.24);
        }
        return base;
    }

    private static double calcularLluviaDiariaCalibrada(
            int anio,
            int mes,
            ZonaGeografica zona,
            EntidadTerritorial distrito,
            double factorOrografico,
            double pesoEstacional,
            double anomaliaIcen,
            double caidaBaro,
            double trasvase,
            GeneradorXorshift64 rng) {

        double baseZona;
        switch (zona) {
            case LITORAL_COSTERO:
                baseZona = 2.6;
                break;
            case PLANICIE_DESERTICA:
                baseZona = 3.2;
                break;
            case VALLE_BAJO_CUENCA:
                baseZona = 4.2;
                break;
            case PIEDEMONTE_VALLE_ALTO:
                baseZona = 7.5;
                break;
            case SIERRA_ANDINA:
                baseZona = 10.5;
                break;
            default:
                baseZona = 4.0;
                break;
        }

        double multiplicadorElNino = 1.0;
        if (anomaliaIcen > 0.5) {
            multiplicadorElNino += anomaliaIcen * 0.68 + caidaBaro * 0.14;
        } else if (anomaliaIcen < -0.5) {
            multiplicadorElNino = Math.max(0.22, 1.0 + anomaliaIcen * 0.35);
        }

        // Eventos documentados extremos en Piura: Niño Costero 2017 y Ciclón Yaku 2023
        String ubigeo = distrito.getCodigoUbigeo();
        boolean esDistritoFocoExtremo = "200401".equals(ubigeo) // Chulucanas
                || "200114".equals(ubigeo) // Tambogrande
                || "200105".equals(ubigeo) // Catacaos
                || "200101".equals(ubigeo) // Piura
                || "200302".equals(ubigeo) // Canchaque
                || "200104".equals(ubigeo) // Castilla
                || "200405".equals(ubigeo); // Morropón

        double refuerzoEvento = 1.0;
        if (anio == 2017 && (mes == 2 || mes == 3)) {
            refuerzoEvento = esDistritoFocoExtremo ? 2.15 : 1.70;
        } else if (anio == 2023 && (mes == 3 || mes == 4)) {
            refuerzoEvento = esDistritoFocoExtremo ? 2.05 : 1.65;
        }

        double lluvia = baseZona * pesoEstacional * factorOrografico * multiplicadorElNino * refuerzoEvento
                * (0.85 + 0.30 * trasvase) + rng.siguienteRango(0.0, 1.4 * pesoEstacional);

        // En temporada seca de Piura (mayo-noviembre) lluvias casi nulas en costa/valle fuera de Niño
        if (zona != ZonaGeografica.SIERRA_ANDINA && mes >= 5 && mes <= 11 && anomaliaIcen < 1.0) {
            lluvia = rng.siguienteRango(0.0, (zona == ZonaGeografica.PIEDEMONTE_VALLE_ALTO) ? 2.6 : 0.85);
        }
        return Math.max(0.0, lluvia);
    }

    private static double obtenerEscalaCuenca(EntidadTerritorial distrito) {
        String cuenca = distrito.getNombreCuenca();
        if (cuenca.contains("Chira")) {
            return 85.0;
        }
        if (cuenca.contains("Piura")) {
            return (distrito.getZona() == ZonaGeografica.SIERRA_ANDINA) ? 28.0 : 65.0;
        }
        if (cuenca.contains("Huancabamba") || cuenca.contains("Quiroz")) {
            return 34.0;
        }
        return 14.0;
    }

    private static double clamp(double valor, double min, double max) {
        if (valor < min) {
            return min;
        }
        if (valor > max) {
            return max;
        }
        return valor;
    }
}
