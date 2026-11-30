package pe.unp.sihcpiura.motor;

import pe.unp.sihcpiura.modelo.AlertaEmergencia;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.EstadisticaClimaticaNodo;
import pe.unp.sihcpiura.modelo.NivelSeveridad;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;
import pe.unp.sihcpiura.modelo.TipoFenomenoAlerta;
import pe.unp.sihcpiura.modelo.ZonaGeografica;

/**
 * Clasificador multiamenaza de alerta temprana para los 65 distritos de la Región Piura
 * calibrado en intensidad diaria SENAMHI ({@code mm/día}) y caudales de cuenca ({@code m³/s}).
 * Evalúa los 5 fenómenos de riesgo (Huaicos, Desborde Fluvial, Anegamiento Urbano en Cuenca Ciega,
 * Tormenta Convectiva Eléctrica y Déficit Hídrico Agrícola) y respeta condiciones secas reales
 * ({@code 0.0 mm}) en telemetría en vivo.
 *
 * @author RJp
 */
public class ClasificadorAlertasHuaicos {

    /**
     * Evalúa el riesgo hidro-climático y geotécnico de un distrito tras el tránsito de cuencas,
     * determina el fenómeno predominante y construye su {@link AlertaEmergencia}.
     *
     * @param distrito distrito evaluado con {@code estadoActualSimulado} y {@code estadisticaActual}.
     * @param nombreProvincia nombre de la provincia padre.
     * @param params parámetros de entrada de la simulación.
     * @param balance balance hidrológico agregado de las 4 cuencas de Piura.
     * @return alerta temprana generada para el distrito.
     */
    public AlertaEmergencia clasificarDistrito(
            EntidadTerritorial distrito,
            String nombreProvincia,
            ParametrosSimulacion params,
            BalanceHidrologicoCuenca balance) {
        if (distrito == null || params == null || balance == null) {
            throw new IllegalArgumentException("Los argumentos del clasificador de alertas no pueden ser nulos.");
        }

        RegistroHidroClimatico estado = distrito.getEstadoActualSimulado();
        EstadisticaClimaticaNodo base = distrito.getEstadisticaActual();

        double lluviaMm = estado.getPrecipitacionPluvialMm();
        double apiSuelo = estado.getSaturacionAntecedenteSueloAPI();
        double pendiente = distrito.getPendienteTerrenoPorcentaje();
        double caudalCuenca = balance.obtenerCaudalCuencaParaDistrito(distrito);
        double nivelEmbalse = balance.obtenerNivelEmbalseParaDistrito(distrito);

        // Modo En Vivo evalúa intensidad horaria real en mm/h
        if (params.isModoTiempoRealEnVivo()) {
            return clasificarDistritoPorIntensidadHoraria(
                    distrito, nombreProvincia, estado, lluviaMm, apiSuelo, pendiente, caudalCuenca);
        }

        double intensidadDiariaEq = lluviaMm + Math.max(0.0, 1007.5 - params.getPresionAtmosfericaHpa()) * 4.2;

        // 1. Riesgo de Huaico / Activación de Quebrada
        double probHuaico = calcularProbabilidadHuaico(distrito, lluviaMm, apiSuelo, pendiente);
        double indiceHuaico = (pendiente >= 12.0 || distrito.isTieneQuebradasCriticas())
                ? probHuaico * (pendiente >= 18.0 ? 1.05 : 0.86)
                : 0.0;
        indiceHuaico = clamp(indiceHuaico, 0.0, 100.0);

        // 2. Riesgo de Desborde Fluvial de Cuenca
        double indiceDesborde = calcularIndiceDesbordeFluvial(distrito, caudalCuenca, lluviaMm, params);

        // 3. Riesgo de Anegamiento Urbano en Cuenca Ciega
        double indiceAnegamiento = calcularIndiceAnegamientoUrbano(
                distrito, lluviaMm, intensidadDiariaEq, pendiente, params);

        // 4. Riesgo de Tormenta Convectiva Eléctrica
        double indiceTormenta = calcularIndiceTormentaConvectiva(lluviaMm, params);

        // 5. Riesgo de Déficit Hídrico Agrícola
        double indiceDeficit = calcularIndiceDeficitHidrico(distrito, lluviaMm, base, nivelEmbalse, params);

        TipoFenomenoAlerta fenomenoDominante = TipoFenomenoAlerta.NORMAL_SIN_RIESGO;
        double indiceDominante = 8.0;

        if (indiceHuaico > indiceDominante) {
            indiceDominante = indiceHuaico;
            fenomenoDominante = TipoFenomenoAlerta.HUAICO_ACTIVACION_QUEBRADA;
        }
        if (indiceDesborde > indiceDominante) {
            indiceDominante = indiceDesborde;
            fenomenoDominante = TipoFenomenoAlerta.DESBORDE_FLUVIAL_CUENCA;
        }
        if (indiceAnegamiento > indiceDominante) {
            indiceDominante = indiceAnegamiento;
            fenomenoDominante = TipoFenomenoAlerta.ANEGAMIENTO_URBANO_CUENCA_CIEGA;
        }
        if (indiceTormenta > indiceDominante) {
            indiceDominante = indiceTormenta;
            fenomenoDominante = TipoFenomenoAlerta.TORMENTA_CONVECTIVA_ELECTRICA;
        }
        if (indiceDeficit > indiceDominante) {
            indiceDominante = indiceDeficit;
            fenomenoDominante = TipoFenomenoAlerta.DEFICIT_HIDRICO_AGRICOLA;
        }

        if (indiceDominante < 28.0) {
            fenomenoDominante = TipoFenomenoAlerta.NORMAL_SIN_RIESGO;
        }

        NivelSeveridad severidad = determinarSeveridad(indiceDominante);
        String protocolo = construirProtocoloCOER(
                distrito, nombreProvincia, fenomenoDominante, severidad,
                lluviaMm, caudalCuenca, probHuaico, nivelEmbalse);

        double caudalReportado = (fenomenoDominante == TipoFenomenoAlerta.DESBORDE_FLUVIAL_CUENCA)
                ? caudalCuenca
                : estado.getCaudalCuencaM3s();

        AlertaEmergencia alerta = new AlertaEmergencia(
                "ALT-" + distrito.getCodigoUbigeo(),
                distrito.getCodigoUbigeo(),
                distrito.getNombre(),
                nombreProvincia,
                fenomenoDominante,
                severidad,
                Math.round(indiceDominante * 100.0) / 100.0,
                lluviaMm,
                Math.round(caudalReportado * 100.0) / 100.0,
                Math.round(probHuaico * 100.0) / 100.0,
                protocolo
        );
        distrito.setAlertaActiva(alerta);
        return alerta;
    }

    private static double calcularProbabilidadHuaico(
            EntidadTerritorial distrito,
            double lluviaMm,
            double apiSuelo,
            double pendiente) {
        if (lluviaMm <= 0.5) {
            return 0.0;
        }
        if (pendiente < 12.0 && !distrito.isTieneQuebradasCriticas()) {
            return clamp((lluviaMm / 95.0) * 14.0, 0.0, 20.0);
        }
        double factorPendiente = clamp(pendiente / 25.0, 0.25, 1.30);
        double factorLluvia = clamp(lluviaMm / 105.0, 0.0, 1.35);
        double factorSaturacion = clamp(apiSuelo / 82.0, 0.15, 1.15);
        double bonoQuebrada = distrito.isTieneQuebradasCriticas() ? 8.0 : 0.0;

        double prob = (factorPendiente * 24.0) + (factorLluvia * 44.0) + (factorSaturacion * 24.0) + bonoQuebrada;
        if (lluviaMm < 52.0) {
            prob *= clamp(lluviaMm / 55.0, 0.05, 1.0);
        }
        return clamp(prob, 0.0, 99.5);
    }

    private static double calcularIndiceDesbordeFluvial(
            EntidadTerritorial distrito,
            double caudalCuenca,
            double lluviaMm,
            ParametrosSimulacion params) {
        String cuenca = distrito.getNombreCuenca();
        String ubigeo = distrito.getCodigoUbigeo();
        boolean enLlanuraAluvial = distrito.getPendienteTerrenoPorcentaje() < 4.5
                && (cuenca.contains("Piura") || cuenca.contains("Chira"));
        if (!enLlanuraAluvial) {
            return 0.0;
        }

        double umbralRojo = cuenca.contains("Chira")
                ? BalanceHidrologicoCuenca.UMBRAL_ROJO_RIO_CHIRA
                : BalanceHidrologicoCuenca.UMBRAL_ROJO_RIO_PIURA;

        double ratioCaudal = caudalCuenca / umbralRojo;
        if (ratioCaudal < 0.35 && lluviaMm < 15.0) {
            return ratioCaudal * 40.0;
        }

        double indice = ratioCaudal * 78.0 + clamp(lluviaMm / 90.0, 0.0, 0.25) * 18.0;

        boolean riberaCritica = "200105".equals(ubigeo) // Catacaos
                || "200107".equals(ubigeo) // Cura Mori
                || "200101".equals(ubigeo) // Piura
                || "200104".equals(ubigeo) // Castilla
                || "200109".equals(ubigeo) // La Arena
                || "200110".equals(ubigeo) // La Unión
                || "200601".equals(ubigeo) // Sullana
                || "200607".equals(ubigeo) // Querecotillo
                || "200605".equals(ubigeo) // Marcavelica
                || "200502".equals(ubigeo) // Amotape
                || "200507".equals(ubigeo); // Vichayal

        if (riberaCritica) {
            indice += 12.0;
        } else {
            indice *= 0.82;
        }
        indice = clamp(indice, 0.0, 99.0);

        if (params.getPresionAtmosfericaHpa() <= 1005.5 && distrito.isTieneCuencasCiegasUrbanas()) {
            indice = Math.min(82.0, indice - 16.0);
        }
        return clamp(indice, 0.0, 99.0);
    }

    private static double calcularIndiceAnegamientoUrbano(
            EntidadTerritorial distrito,
            double lluviaMm,
            double intensidadDiariaEq,
            double pendiente,
            ParametrosSimulacion params) {
        if (!distrito.isTieneCuencasCiegasUrbanas() || pendiente >= 4.5 || lluviaMm <= 1.0) {
            return 0.0;
        }
        double pesoIntensidad = clamp((intensidadDiariaEq - 12.0) / 52.0, 0.0, 1.3);
        double pesoLluvia = clamp(lluviaMm / 68.0, 0.0, 1.2);
        double bonoUrbano = (distrito.getPoblacionEstimada() >= 80000) ? 10.0 : 4.0;
        double bonoBajaPresion = Math.max(0.0, 1007.0 - params.getPresionAtmosfericaHpa()) * 7.5;

        double indice = (pesoIntensidad * 44.0) + (pesoLluvia * 32.0) + bonoUrbano + bonoBajaPresion;
        if (lluviaMm < 18.0) {
            indice *= clamp(lluviaMm / 20.0, 0.05, 1.0);
        }
        double tope = (params.getPresionAtmosfericaHpa() <= 1005.5) ? 99.0 : 94.0;
        return clamp(indice, 0.0, tope);
    }

    private static double calcularIndiceTormentaConvectiva(double lluviaMm, ParametrosSimulacion params) {
        double cape = params.getEnergiaConvectivaBaseCAPE();
        if (cape < 1500.0 || lluviaMm < 15.0) {
            return clamp((cape / 2200.0) * 18.0, 0.0, 22.0);
        }
        double pesoCape = clamp((cape - 1200.0) / 1600.0, 0.0, 1.2);
        double pesoTemp = clamp((params.getTemperaturaAireCostaC() - 26.0) / 8.0, 0.0, 1.0);
        double pesoPresion = clamp((1011.0 - params.getPresionAtmosfericaHpa()) / 7.0, 0.0, 1.1);
        return clamp(pesoCape * 45.0 + pesoTemp * 22.0 + pesoPresion * 22.0, 0.0, 92.0);
    }

    private static double calcularIndiceDeficitHidrico(
            EntidadTerritorial distrito,
            double lluviaMm,
            EstadisticaClimaticaNodo base,
            double nivelEmbalse,
            ParametrosSimulacion params) {
        if (params.isModoTiempoRealEnVivo() && params.getAnomaliaTsmC() > -0.8) {
            return 0.0;
        }
        double mediaNorma = (base != null && base.tieneDatos()) ? Math.max(0.5, base.getMediaPrecipitacionMm()) : 6.0;
        double ratioLluvia = lluviaMm / mediaNorma;

        if (ratioLluvia >= 0.60 && params.getAnomaliaTsmC() > -0.8 && nivelEmbalse > 42.0) {
            return 0.0;
        }

        double deficitPluvial = clamp((0.65 - ratioLluvia) / 0.55, 0.0, 1.2);
        double deficitTermicoMar = clamp((-0.6 - params.getAnomaliaTsmC()) / 1.8, 0.0, 1.1);
        double deficitEmbalse = clamp((50.0 - nivelEmbalse) / 35.0, 0.0, 1.1);
        double bonoAgricola = (distrito.getZona() == ZonaGeografica.VALLE_BAJO_CUENCA
                || distrito.getZona() == ZonaGeografica.PIEDEMONTE_VALLE_ALTO) ? 14.0 : 4.0;

        double indice = deficitPluvial * 34.0 + deficitTermicoMar * 24.0 + deficitEmbalse * 26.0 + bonoAgricola;
        return clamp(indice, 0.0, 94.0);
    }

    private static NivelSeveridad determinarSeveridad(double indice) {
        if (indice >= 78.0) {
            return NivelSeveridad.ROJO_EMERGENCIA_CRITICA;
        }
        if (indice >= 55.0) {
            return NivelSeveridad.NARANJA_PELIGRO;
        }
        if (indice >= 30.0) {
            return NivelSeveridad.AMARILLO_PRECAUCION;
        }
        return NivelSeveridad.VERDE_NORMAL;
    }

    private static String construirProtocoloCOER(
            EntidadTerritorial distrito,
            String nombreProvincia,
            TipoFenomenoAlerta fenomeno,
            NivelSeveridad severidad,
            double lluviaMm,
            double caudalCuenca,
            double probHuaico,
            double nivelEmbalse) {
        String nombre = distrito.getNombre();
        String ubigeo = distrito.getCodigoUbigeo();

        switch (fenomeno) {
            case HUAICO_ACTIVACION_QUEBRADA:
                if ("200302".equals(ubigeo) || "200306".equals(ubigeo)) {
                    return "COER Piura (" + severidad.getEtiqueta() + "): Cierre preventivo de la carretera "
                            + "Canchaque-Huancabamba (km 65-120) por activación de quebradas Limón y Pusmalca "
                            + "(prob. " + redondear(probHuaico) + "%); evacuación hacia zonas altas y maquinaria MTC.";
                }
                if ("200403".equals(ubigeo) || "200409".equals(ubigeo) || "200410".equals(ubigeo)) {
                    return "COER Piura (" + severidad.getEtiqueta() + "): Alerta en subcuencas serranas de "
                            + nombreProvincia + " (" + nombre + "); evacuar viviendas en márgenes de quebradas "
                            + "activas y habilitar albergues temporales con stock INDECI.";
                }
                return "COER Piura (" + severidad.getEtiqueta() + "): Activación de quebradas en " + nombre
                        + " (" + nombreProvincia + ") con saturación crítica; restringir tránsito en badenes "
                        + "y desplegar brigadas de primera respuesta.";

            case DESBORDE_FLUVIAL_CUENCA:
                if (distrito.getNombreCuenca().contains("Chira")) {
                    return "COER Piura (" + severidad.getEtiqueta() + "): Operación controlada de compuertas "
                            + "radiales de Presa Poechos (nivel " + redondear(nivelEmbalse) + "%, descarga "
                            + redondear(caudalCuenca) + " m³/s); evacuar riberas del Bajo Chira en " + nombre + ".";
                }
                return "COER Piura (" + severidad.getEtiqueta() + "): Caudal en Río Piura (Puente Sánchez Cerro / "
                        + "Cáceres) alcanza " + redondear(caudalCuenca) + " m³/s; reforzar diques del Bajo Piura "
                        + "en " + nombre + " (Catacaos/Cura Mori/Piura) y evacuar zonas bajas inundables.";

            case ANEGAMIENTO_URBANO_CUENCA_CIEGA:
                return "COER Piura (" + severidad.getEtiqueta() + "): Activar motobombas de alto caudal y cisternas "
                        + "en cuencas ciegas urbanas de " + nombre + " (sectores críticos como Ignacio Merino, "
                        + "El Chilcal y Los Polvorines / drenes pluviales); corte preventivo de energía en zonas anegadas.";

            case TORMENTA_CONVECTIVA_ELECTRICA:
                return "COER Piura (" + severidad.getEtiqueta() + "): Tormenta convectiva intensa en " + nombre
                        + " (intensidad " + redondear(lluviaMm) + " mm/día); suspender faenas al aire libre, "
                        + "proteger subestaciones eléctricas y monitorear drenaje rápido.";

            case DEFICIT_HIDRICO_AGRICOLA:
                return "COER / ANA Piura (" + severidad.getEtiqueta() + "): Déficit hídrico severo en " + nombre
                        + " (embalses al " + redondear(nivelEmbalse) + "%); priorizar consumo poblacional, "
                        + "reprogramar turnos de riego regulado en juntas de usuarios y activar pozos de contingencia.";

            default:
                return "COER Piura (Verde - Normal): Vigilancia hidro-climática rutinaria en " + nombre
                        + " (" + nombreProvincia + ") sin requerimiento de medidas restrictivas.";
        }
    }

    private static AlertaEmergencia clasificarDistritoPorIntensidadHoraria(
            EntidadTerritorial distrito,
            String nombreProvincia,
            RegistroHidroClimatico estado,
            double intensidadMmh,
            double apiSuelo,
            double pendiente,
            double caudalCuenca) {
        if (intensidadMmh < 0.2) {
            AlertaEmergencia alertaSeca = new AlertaEmergencia(
                    "ALT-" + distrito.getCodigoUbigeo(),
                    distrito.getCodigoUbigeo(),
                    distrito.getNombre(),
                    nombreProvincia,
                    TipoFenomenoAlerta.NORMAL_SIN_RIESGO,
                    NivelSeveridad.VERDE_NORMAL,
                    0.0,
                    intensidadMmh,
                    estado.getCaudalCuencaM3s(),
                    0.0,
                    "Telemetría en vivo (Open-Meteo): Sin lluvia activa (0.0 mm/h) en "
                            + distrito.getNombre() + ". Monitoreo rutinario."
            );
            distrito.setAlertaActiva(alertaSeca);
            return alertaSeca;
        }

        boolean esZonaQuebrada = (pendiente >= 12.0 || distrito.isTieneQuebradasCriticas());
        boolean esCuencaCiega = distrito.isTieneCuencasCiegasUrbanas() && pendiente < 4.5;

        NivelSeveridad severidad;
        TipoFenomenoAlerta fenomeno;
        double indiceRiesgo;
        String resumenIntensidad;

        if (intensidadMmh < 2.5) {
            severidad = NivelSeveridad.VERDE_NORMAL;
            fenomeno = TipoFenomenoAlerta.NORMAL_SIN_RIESGO;
            indiceRiesgo = clamp(8.0 + ((intensidadMmh - 0.2) / 2.3) * 18.0, 8.0, 26.0);
            resumenIntensidad = "Lluvia ligera";
        } else if (intensidadMmh < 7.5) {
            severidad = NivelSeveridad.AMARILLO_PRECAUCION;
            fenomeno = esZonaQuebrada
                    ? TipoFenomenoAlerta.HUAICO_ACTIVACION_QUEBRADA
                    : (esCuencaCiega
                            ? TipoFenomenoAlerta.ANEGAMIENTO_URBANO_CUENCA_CIEGA
                            : TipoFenomenoAlerta.TORMENTA_CONVECTIVA_ELECTRICA);
            indiceRiesgo = clamp(32.0 + ((intensidadMmh - 2.5) / 5.0) * 20.0, 30.0, 54.0);
            resumenIntensidad = "Lluvia moderada";
        } else if (intensidadMmh < 15.0) {
            severidad = NivelSeveridad.NARANJA_PELIGRO;
            fenomeno = esZonaQuebrada
                    ? TipoFenomenoAlerta.HUAICO_ACTIVACION_QUEBRADA
                    : (esCuencaCiega
                            ? TipoFenomenoAlerta.ANEGAMIENTO_URBANO_CUENCA_CIEGA
                            : TipoFenomenoAlerta.DESBORDE_FLUVIAL_CUENCA);
            indiceRiesgo = clamp(58.0 + ((intensidadMmh - 7.5) / 7.5) * 20.0, 56.0, 78.0);
            resumenIntensidad = "Lluvia fuerte / Anegamiento";
        } else {
            severidad = NivelSeveridad.ROJO_EMERGENCIA_CRITICA;
            fenomeno = esZonaQuebrada
                    ? TipoFenomenoAlerta.HUAICO_ACTIVACION_QUEBRADA
                    : (esCuencaCiega
                            ? TipoFenomenoAlerta.ANEGAMIENTO_URBANO_CUENCA_CIEGA
                            : TipoFenomenoAlerta.DESBORDE_FLUVIAL_CUENCA);
            indiceRiesgo = clamp(82.0 + ((intensidadMmh - 15.0) / 15.0) * 16.0, 80.0, 99.0);
            resumenIntensidad = "Aguacero torrencial / Huaico o Inundación";
        }

        double probHuaico = esZonaQuebrada
                ? calcularProbabilidadHuaico(distrito, intensidadMmh * 6.5, apiSuelo, pendiente)
                : clamp((intensidadMmh / 20.0) * 14.0, 0.0, 18.0);

        String protocolo = "Telemetría en vivo (" + redondear(intensidadMmh) + " mm/h) — "
                + resumenIntensidad + ". "
                + construirProtocoloCOER(distrito, nombreProvincia, fenomeno, severidad,
                        intensidadMmh, caudalCuenca, probHuaico, 50.0)
                        .replace("mm/día", "mm/h");

        double caudalRep = (fenomeno == TipoFenomenoAlerta.DESBORDE_FLUVIAL_CUENCA)
                ? caudalCuenca
                : estado.getCaudalCuencaM3s();

        AlertaEmergencia alerta = new AlertaEmergencia(
                "ALT-" + distrito.getCodigoUbigeo(),
                distrito.getCodigoUbigeo(),
                distrito.getNombre(),
                nombreProvincia,
                fenomeno,
                severidad,
                Math.round(indiceRiesgo * 100.0) / 100.0,
                intensidadMmh,
                Math.round(caudalRep * 100.0) / 100.0,
                Math.round(probHuaico * 100.0) / 100.0,
                protocolo
        );
        distrito.setAlertaActiva(alerta);
        return alerta;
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

    private static double redondear(double valor) {
        return Math.round(valor * 10.0) / 10.0;
    }
}
