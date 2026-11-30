package pe.unp.sihcpiura.motor;

import pe.unp.sihcpiura.estructuras.ListaSerieClimatica;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.EstadisticaClimaticaNodo;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;
import pe.unp.sihcpiura.modelo.ZonaGeografica;

/**
 * Motor físico multivariado de predicción pluvial y generación de escorrentía
 * para cada uno de los 65 distritos de la Región Piura.
 * Distingue estrictamente entre el modo de telemetría en vivo ({@code modoTiempoRealEnVivo = true},
 * preservando valores observados como {@code 0.0 mm} sin amplificaciones sintéticas)
 * y el modo simulador predictivo (calibrado a intensidad diaria SENAMHI Piura {@code mm/día}
 * y acumulado mensual {@code mm/mes}).
 *
 * @author RJp
 */
public class MotorPrediccionPluvial {

    /**
     * Ejecuta la predicción o evaluación en tiempo real para un distrito específico y actualiza
     * su {@code estadisticaActual} (línea base filtrada) y su {@code estadoActualSimulado}.
     *
     * @param distrito entidad territorial de nivel distrital.
     * @param params parámetros regionales de la simulación actual.
     */
    public void predecirDistrito(EntidadTerritorial distrito, ParametrosSimulacion params) {
        if (distrito == null || params == null) {
            throw new IllegalArgumentException("El distrito y los parámetros de simulación no pueden ser nulos.");
        }

        // 1. Extraer línea base estadística filtrada por Mes o por Estación Anual
        ListaSerieClimatica historial = distrito.getHistorialClimatico();
        ListaSerieClimatica serieFiltrada = params.isModoPorMes()
                ? historial.filtrarPorMes(params.getMesObjetivo())
                : historial.filtrarPorEstacion(params.getEstacionObjetivo());

        if (serieFiltrada.estaVacia()) {
            serieFiltrada = historial;
        }
        EstadisticaClimaticaNodo estBase = serieFiltrada.calcularEstadisticas();
        distrito.setEstadisticaActual(estBase);

        double altitudKm = distrito.getAltitudMsnm() / 1000.0;
        double exposicion = distrito.getFactorExposicionMarina();
        ZonaGeografica zona = distrito.getZona();

        double tempLocalC = clamp(
                params.getTemperaturaAireCostaC() - (6.5 * altitudKm) + (1.0 - exposicion) * 0.6,
                -15.0,
                48.0);
        double presionLocalHpa = clamp(
                params.getPresionAtmosfericaHpa() * Math.exp(-distrito.getAltitudMsnm() / 8400.0),
                550.0,
                1050.0);
        double tsmEfectiva = params.getTsmCostaC() - 0.6 * (1.0 - exposicion);
        double humedadLocal = clamp(params.getHumedadRelativaBasePorc(), 15.0, 100.0);
        double vientoLocal = params.getConvergenciaVientoMs();
        double dirVientoLocal = params.getDireccionVientoGrados();
        double capeLocal = params.getEnergiaConvectivaBaseCAPE();
        double zcitLocal = params.getLatitudZCIT();

        double lluviaPredichaMm;
        double lluviaMensualMm;
        double apiFinal;
        double aporteEscorrentiaM3s;
        double escalaCuencaDistrito = obtenerFactorAreaCuenca(distrito);

        if (params.isModoTiempoRealEnVivo()) {
            // MODO TELEMETRÍA EN VIVO INDIVIDUAL (65 distritos), por provincia o punto único
            RegistroHidroClimatico regExacto = params.obtenerTelemetriaEnVivoExactaDistrito(
                    distrito.getCodigoUbigeo());
            if (regExacto != null) {
                tempLocalC = clamp(regExacto.getTemperaturaAireC(), -15.0, 48.0);
                presionLocalHpa = clamp(regExacto.getPresionAtmosfericaHpa(), 550.0, 1050.0);
                humedadLocal = clamp(regExacto.getHumedadRelativa(), 15.0, 100.0);
                vientoLocal = regExacto.getConvergenciaVientoMs();
                dirVientoLocal = regExacto.getDireccionVientoGrados();
                capeLocal = regExacto.getEnergiaConvectivaCAPE();
                zcitLocal = regExacto.getLatitudZCIT();

                double lluviaObs = Math.max(0.0, regExacto.getPrecipitacionPluvialMm());
                double baseApi = regExacto.getSaturacionAntecedenteSueloAPI();
                if (lluviaObs < 0.05) {
                    lluviaPredichaMm = 0.0;
                    lluviaMensualMm = 0.0;
                    apiFinal = clamp(baseApi * 0.92, 4.0, 26.0);
                    aporteEscorrentiaM3s = 0.5;
                } else {
                    lluviaPredichaMm = Math.round(lluviaObs * 100.0) / 100.0;
                    lluviaMensualMm = lluviaPredichaMm;
                    apiFinal = clamp(baseApi * 0.85 + lluviaPredichaMm * 2.2, 8.0, 96.0);
                    double coefEsc = 0.18 + 0.45 * (apiFinal / 100.0);
                    aporteEscorrentiaM3s = Math.max(0.5, lluviaPredichaMm * 4.5 * coefEsc * escalaCuencaDistrito);
                }
            } else {
                RegistroHidroClimatico regProv = params.obtenerTelemetriaEnVivoParaDistrito(distrito.getCodigoUbigeo());
                double lluviaObs = (regProv != null)
                        ? Math.max(0.0, regProv.getPrecipitacionPluvialMm())
                        : Math.max(0.0, params.getPrecipitacionObservadaEnVivoMm());
                double baseApi = (regProv != null)
                        ? regProv.getSaturacionAntecedenteSueloAPI()
                        : params.getSaturacionAntecedenteSueloAPI();

                if (regProv != null) {
                    int idxProv = pe.unp.sihcpiura.datos.ClienteTelemetriaOpenMeteo.indiceProvinciaPorUbigeo(
                            distrito.getCodigoUbigeo());
                    double altRefProv = pe.unp.sihcpiura.datos.ClienteTelemetriaOpenMeteo.ALTITUDES_PROVINCIAS[idxProv];
                    double deltaAltKm = (distrito.getAltitudMsnm() - altRefProv) / 1000.0;
                    tempLocalC = clamp(regProv.getTemperaturaAireC() - (6.5 * deltaAltKm), -15.0, 48.0);
                    presionLocalHpa = clamp(
                            regProv.getPresionAtmosfericaHpa() * Math.exp(-(distrito.getAltitudMsnm() - altRefProv) / 8400.0),
                            550.0,
                            1050.0);
                    humedadLocal = clamp(regProv.getHumedadRelativa(), 15.0, 100.0);
                    vientoLocal = regProv.getConvergenciaVientoMs();
                    dirVientoLocal = regProv.getDireccionVientoGrados();
                    capeLocal = regProv.getEnergiaConvectivaCAPE();
                    zcitLocal = regProv.getLatitudZCIT();
                }

                // Trazas de niebla marina < 0.15 mm en costa/valle equivalen a calzada seca (0.0 mm)
                if ((zona == ZonaGeografica.LITORAL_COSTERO
                        || zona == ZonaGeografica.PLANICIE_DESERTICA
                        || zona == ZonaGeografica.VALLE_BAJO_CUENCA)
                        && lluviaObs < 0.15) {
                    lluviaObs = 0.0;
                }

                if (lluviaObs < 0.15) {
                    lluviaPredichaMm = 0.0;
                    lluviaMensualMm = 0.0;
                    apiFinal = clamp(baseApi * 0.90, 4.0, 26.0);
                    aporteEscorrentiaM3s = 0.5;
                } else {
                    double ajusteOro = 0.88 + 0.12 * zona.getFactorOrograficoBase();
                    lluviaPredichaMm = Math.round(lluviaObs * ajusteOro * 100.0) / 100.0;
                    lluviaMensualMm = lluviaPredichaMm;
                    apiFinal = clamp(baseApi * 0.80 + lluviaPredichaMm * 0.45, 5.0, 95.0);
                    double coefEsc = 0.18 + 0.45 * (apiFinal / 100.0);
                    aporteEscorrentiaM3s = Math.max(0.5, lluviaPredichaMm * coefEsc * escalaCuencaDistrito);
                }
            }
        } else {
            // MODO SIMULADOR PREDICTIVO: intensidad diaria de tormenta (mm/día) + acumulado mensual
            double mediaBaseMm = Math.max(0.05, estBase.getMediaPrecipitacionMm());

            // A) Factor Oceánico Convectivo (respuesta exponencial sobre TSM > 26 °C + anomalía ICEN)
            double factorOceanico = 1.0;
            if (tsmEfectiva > 26.0) {
                double excesoTsm = tsmEfectiva - 26.0;
                factorOceanico += 0.42 * (Math.exp(0.34 * excesoTsm) - 1.0) * (0.65 + 0.50 * exposicion);
            }
            if (params.getAnomaliaTsmC() > 0.0) {
                factorOceanico += params.getAnomaliaTsmC() * 0.28;
            } else if (params.getAnomaliaTsmC() < -0.4) {
                factorOceanico = Math.max(0.24, 1.0 + params.getAnomaliaTsmC() * 0.38);
            }

            // B) Factor Sinóptico Barométrico y descenso de ZCIT
            double deficitPresion = Math.max(0.0, 1009.0 - params.getPresionAtmosfericaHpa());
            double bonoCiclonal = 0.0;
            if (deficitPresion > 0.0) {
                double pesoCostero = 0.72 + 0.62 * exposicion;
                bonoCiclonal = deficitPresion * 0.16 * pesoCostero;
            }
            double supresionAltaPresion = Math.max(0.0, params.getPresionAtmosfericaHpa() - 1012.5) * 0.06;
            double bonoZcit = Math.max(0.0, -2.0 - params.getLatitudZCIT()) * 0.24;
            double supresionZcitNorte = Math.max(0.0, params.getLatitudZCIT() - 1.5) * 0.06;
            double factorSinoptico = clamp(
                    1.0 + bonoCiclonal + bonoZcit - supresionAltaPresion - supresionZcitNorte,
                    0.45,
                    3.00);

            // C) Factor Orográfico, Convergencia de Vientos y Trasvase Amazónico
            double pesoElevacionOro = clamp((distrito.getAltitudMsnm() - 35.0) / 850.0, 0.25, 1.0);
            double factorVientoOro = 1.0 + Math.max(0.0, params.getConvergenciaVientoMs() - 1.5)
                    * 0.085 * (0.60 + 0.65 * pesoElevacionOro);
            double bonoTrasvase = (distrito.getAltitudMsnm() > 1200.0)
                    ? params.getIndiceTrasvaseAmazonico() * 0.42
                    : params.getIndiceTrasvaseAmazonico() * 0.12;
            double factorOrograficoDinamico = params.getMultiplicadorOrografico()
                    * factorVientoOro
                    * (1.0 + bonoTrasvase);

            // D) Factor Termodinámico (Humedad Relativa y CAPE)
            double ajusteHumedad = (params.getHumedadRelativaBasePorc() >= 75.0)
                    ? (params.getHumedadRelativaBasePorc() - 75.0) * 0.022
                    : -(75.0 - params.getHumedadRelativaBasePorc()) * 0.012;
            double ajusteCape = (params.getEnergiaConvectivaBaseCAPE() >= 1400.0)
                    ? ((params.getEnergiaConvectivaBaseCAPE() - 1400.0) / 1800.0) * 0.34
                    : (params.getEnergiaConvectivaBaseCAPE() < 300.0 ? -0.10 : 0.0);
            double factorTermodinamico = clamp(1.0 + ajusteHumedad + ajusteCape, 0.45, 2.35);

            double multiplicadorCompuesto = factorOceanico * factorSinoptico * factorOrograficoDinamico * factorTermodinamico;
            if (multiplicadorCompuesto > 1.0) {
                multiplicadorCompuesto = Math.pow(multiplicadorCompuesto, 0.72);
            }
            if (params.getAnomaliaTsmC() <= 0.4 && params.getTsmCostaC() <= 26.0
                    && params.getPresionAtmosfericaHpa() >= 1010.0) {
                // En condiciones neutras, descontar sesgo de años extremos 2017/2023 sobre la media de 20 años
                multiplicadorCompuesto *= 0.78;
            }
            if (params.getAnomaliaTsmC() <= -0.8) {
                multiplicadorCompuesto = Math.min(multiplicadorCompuesto, 0.38);
            }

            lluviaPredichaMm = mediaBaseMm * multiplicadorCompuesto;
            if (deficitPresion >= 3.5 && zona != ZonaGeografica.SIERRA_ANDINA) {
                // Aporte convectivo directo de tormentas ciclónicas costeras tipo Yaku (1004 hPa)
                lluviaPredichaMm += deficitPresion * 7.2 * (0.75 + 0.45 * exposicion);
            }
            lluviaPredichaMm = Math.max(0.0, Math.round(lluviaPredichaMm * 100.0) / 100.0);
            double factorMensual = (zona == ZonaGeografica.SIERRA_ANDINA)
                    ? 9.0
                    : ((params.getMesObjetivo() >= 1 && params.getMesObjetivo() <= 4) ? 6.5 : 3.2);
            lluviaMensualMm = Math.round(lluviaPredichaMm * factorMensual * 100.0) / 100.0;

            apiFinal = clamp(
                    params.getSaturacionAntecedenteSueloAPI() * 0.68
                            + (lluviaPredichaMm * 0.42) * (0.85 + 0.25 * (1.0 - exposicion)),
                    2.0,
                    100.0);

            double coefEscorrentia = 0.20 + 0.56 * (apiFinal / 100.0)
                    + Math.min(0.25, distrito.getPendienteTerrenoPorcentaje() / 120.0);
            aporteEscorrentiaM3s = Math.max(
                    0.5,
                    lluviaPredichaMm * coefEscorrentia * escalaCuencaDistrito);
        }

        double aguaPrecipitableLocal = clamp(
                14.0 + params.getHumedadRelativaBasePorc() * 0.42
                        + Math.max(0.0, params.getAnomaliaTsmC()) * 4.5 - altitudKm * 5.0,
                6.0,
                95.0);

        double factorOroLocal = clamp(
                params.getMultiplicadorOrografico() * zona.getFactorOrograficoBase()
                        * (1.0 + (distrito.getPendienteTerrenoPorcentaje() / 100.0) * 0.22),
                0.5,
                5.0);

        RegistroHidroClimatico estadoSimulado = new RegistroHidroClimatico(
                2026,
                params.getMesObjetivo(),
                15,
                tsmEfectiva,
                params.getAnomaliaTsmC(),
                clamp(humedadLocal + (lluviaPredichaMm > 25.0 ? 5.0 : 0.0), 15.0, 100.0),
                aguaPrecipitableLocal,
                presionLocalHpa,
                tempLocalC,
                capeLocal,
                vientoLocal,
                dirVientoLocal,
                zcitLocal,
                clamp(params.getIndiceTrasvaseAmazonico() * (altitudKm > 1.0 ? 1.15 : 0.85), 0.0, 1.0),
                factorOroLocal,
                apiFinal,
                Math.round(aporteEscorrentiaM3s * 100.0) / 100.0,
                lluviaPredichaMm
        );
        estadoSimulado.setPrecipitacionMensualAcumuladaMm(lluviaMensualMm);
        distrito.setEstadoActualSimulado(estadoSimulado);
    }

    /**
     * Calcula el intervalo de confianza al 95% alrededor de la precipitación predicha
     * anclado en la desviación estándar histórica del nodo territorial.
     *
     * @param lluviaPredichaMm lluvia predicha puntual en mm/día.
     * @param base estadística histórica filtrada del distrito.
     * @return arreglo de 2 elementos {@code [limiteInferior, limiteSuperior]}.
     */
    public static double[] calcularIntervaloConfianzaPrediccion(
            double lluviaPredichaMm,
            EstadisticaClimaticaNodo base) {
        if (lluviaPredichaMm <= 0.01) {
            return new double[]{0.0, 0.0};
        }
        if (base == null || !base.tieneDatos()) {
            double margen = lluviaPredichaMm * 0.25;
            return new double[]{Math.max(0.0, lluviaPredichaMm - margen), lluviaPredichaMm + margen};
        }
        double sigma = base.getDesviacionEstandarPrecipitacion();
        double factorEscala = Math.max(1.0, lluviaPredichaMm / Math.max(0.5, base.getMediaPrecipitacionMm()));
        double margen = 1.96 * (sigma / Math.sqrt(base.getCantidadMuestras())) * Math.sqrt(factorEscala);
        return new double[]{
            Math.max(0.0, Math.round((lluviaPredichaMm - margen) * 100.0) / 100.0),
            Math.round((lluviaPredichaMm + margen) * 100.0) / 100.0
        };
    }

    private static double obtenerFactorAreaCuenca(EntidadTerritorial distrito) {
        String cuenca = distrito.getNombreCuenca();
        if (cuenca.contains("Chira")) {
            return 1.55;
        }
        if (cuenca.contains("Piura")) {
            return (distrito.getZona() == ZonaGeografica.SIERRA_ANDINA) ? 1.05 : 1.45;
        }
        if (cuenca.contains("Huancabamba") || cuenca.contains("Quiroz")) {
            return 0.75;
        }
        return 0.55;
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
