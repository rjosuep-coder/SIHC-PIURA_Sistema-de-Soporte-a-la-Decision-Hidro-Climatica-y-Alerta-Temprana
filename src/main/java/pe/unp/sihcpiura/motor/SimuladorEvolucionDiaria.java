package pe.unp.sihcpiura.motor;

import pe.unp.sihcpiura.estructuras.ArbolJerarquicoPiura;
import pe.unp.sihcpiura.estructuras.ListaEvolucionDiaria;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.modelo.AlertaEmergencia;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.EstacionAnual;
import pe.unp.sihcpiura.modelo.NivelJerarquia;
import pe.unp.sihcpiura.modelo.NivelSeveridad;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;
import pe.unp.sihcpiura.modelo.TipoFenomenoAlerta;
import pe.unp.sihcpiura.modelo.ZonaGeografica;

/**
 * Motor de evolución hidro-climática día a día ({@code Día 1..30} o {@code Día 1..90}).
 * Parte en el Día 1 exactamente desde las condiciones iniciales elegidas y hace evolucionar
 * orgánicamente la atmósfera (ondas convectivas y deriva estacional), la humedad acumulada del
 * suelo ({@code API}), los caudales fluviales y el almacenamiento de los embalses Poechos y
 * San Lorenzo.
 *
 * @author RJp
 */
public final class SimuladorEvolucionDiaria {

    /**
     * Ejecuta la simulación completa de un período ({@code 1}, {@code 30} o {@code 90} días)
     * devolviendo la lista enlazada cronológica de instantáneas diarias.
     *
     * @param arbol árbol territorial completo de Piura (74 nodos).
     * @param paramsBase parámetros configurados para el Día 1 de inicio.
     * @param motor motor físico multivariado por distrito.
     * @param clasificador clasificador de amenazas y protocolos COER.
     * @return lista enlazada {@link ListaEvolucionDiaria} con cada día del período.
     */
    public ListaEvolucionDiaria simularPeriodo(
            ArbolJerarquicoPiura arbol,
            ParametrosSimulacion paramsBase,
            MotorPrediccionPluvial motor,
            ClasificadorAlertasHuaicos clasificador) {
        if (arbol == null || paramsBase == null || motor == null || clasificador == null) {
            throw new IllegalArgumentException("Los componentes de simulación diaria no pueden ser nulos.");
        }

        ListaEvolucionDiaria trayectoria = new ListaEvolucionDiaria();
        NodoArbolTerritorial[] nodosDistritos = arbol.obtenerNodosPorNivel(NivelJerarquia.DISTRITO);
        int n = nodosDistritos.length;

        double[] apiPrevio = new double[n];
        double[] caudalPrevio = new double[n];
        double embalsePoechos = paramsBase.getPorcentajeLlenadoEmbalses();
        double embalseSanLorenzo = paramsBase.getPorcentajeLlenadoEmbalses();

        int totalDias = paramsBase.isModoTiempoRealEnVivo()
                ? 1
                : Math.max(1, Math.min(90, paramsBase.getTotalDiasSimulacion()));

        for (int dia = 1; dia <= totalDias; dia++) {
            int[] fecha = EstacionAnual.avanzarFecha(
                    paramsBase.getDiaInicio(), paramsBase.getMesInicio(), dia - 1);
            int diaCal = fecha[0];
            int mesCal = fecha[1];
            EstacionAnual estDia = EstacionAnual.desdeFecha(diaCal, mesCal);

            ParametrosSimulacion paramsDia = construirParametrosDelDia(
                    paramsBase, dia, totalDias, mesCal, estDia);

            RegistroHidroClimatico sinoptico = paramsDia.aRegistroSinopticoRegional();
            arbol.propagacionPreordenParametrosRegionales(sinoptico);

            // Predicción diaria por distrito + memoria acumulada de API y caudal a partir del Día 2
            double ondaSinoptica = calcularFactorSinopticoDiario(dia, mesCal, totalDias);
            for (int i = 0; i < n; i++) {
                EntidadTerritorial dist = nodosDistritos[i].getEntidad();
                motor.predecirDistrito(dist, paramsDia);
                RegistroHidroClimatico reg = dist.getEstadoActualSimulado();

                if (dia > 1 && !paramsBase.isModoTiempoRealEnVivo()) {
                    aplicarMemoriaHidrologicaDiaria(
                            dist, reg, dia, i, ondaSinoptica, apiPrevio[i], caudalPrevio[i]);
                }
                apiPrevio[i] = reg.getSaturacionAntecedenteSueloAPI();
                caudalPrevio[i] = reg.getCaudalCuencaM3s();
            }

            // Tránsito de cuencas usando memoria acumulada de embalses desde Día 2
            double poechosBaseDia = (dia == 1)
                    ? paramsBase.getPorcentajeLlenadoEmbalses()
                    : actualizarNivelEmbalseDiario(embalsePoechos, caudalPrevio, nodosDistritos, true, paramsDia);
            double sanLorenzoBaseDia = (dia == 1)
                    ? paramsBase.getPorcentajeLlenadoEmbalses()
                    : actualizarNivelEmbalseDiario(embalseSanLorenzo, caudalPrevio, nodosDistritos, false, paramsDia);

            BalanceHidrologicoCuenca balanceDia = ControladorSimulacionPiura.calcularBalanceCuencasConEmbalses(
                    arbol, paramsDia, poechosBaseDia, sanLorenzoBaseDia);
            embalsePoechos = balanceDia.getNivelEmbalsePoechosPorc();
            embalseSanLorenzo = balanceDia.getNivelEmbalseSanLorenzoPorc();

            // Clasificación de los 65 distritos e integración de instantánea del día
            String[] ubigeos = new String[n];
            String[] nombres = new String[n];
            String[] provincias = new String[n];
            double[] lluvias = new double[n];
            double[] lluviasMensuales = new double[n];
            double[] apis = new double[n];
            double[] caudales = new double[n];
            double[] temps = new double[n];
            double[] humedades = new double[n];
            double[] presiones = new double[n];
            NivelSeveridad[] severidades = new NivelSeveridad[n];
            TipoFenomenoAlerta[] fenomenos = new TipoFenomenoAlerta[n];
            double[] riesgos = new double[n];
            double[] probHuaicos = new double[n];
            String[] protocolos = new String[n];

            double sumaLluvia = 0.0;
            double maxLluvia = 0.0;
            double sumaApi = 0.0;
            int rojas = 0;
            int naranjas = 0;

            for (int i = 0; i < n; i++) {
                NodoArbolTerritorial nodoDist = nodosDistritos[i];
                EntidadTerritorial dist = nodoDist.getEntidad();
                String provNombre = (nodoDist.getPadre() != null)
                        ? nodoDist.getPadre().getEntidad().getNombre()
                        : "Piura";
                AlertaEmergencia alerta = clasificador.clasificarDistrito(
                        dist, provNombre, paramsDia, balanceDia);
                RegistroHidroClimatico reg = dist.getEstadoActualSimulado();

                ubigeos[i] = dist.getCodigoUbigeo();
                nombres[i] = dist.getNombre();
                provincias[i] = provNombre;
                lluvias[i] = reg.getPrecipitacionPluvialMm();
                lluviasMensuales[i] = reg.getPrecipitacionMensualAcumuladaMm();
                apis[i] = reg.getSaturacionAntecedenteSueloAPI();
                caudales[i] = reg.getCaudalCuencaM3s();
                temps[i] = reg.getTemperaturaAireC();
                humedades[i] = reg.getHumedadRelativa();
                presiones[i] = reg.getPresionAtmosfericaHpa();
                severidades[i] = alerta.getSeveridad();
                fenomenos[i] = alerta.getFenomeno();
                riesgos[i] = alerta.getIndiceRiesgoCompuesto();
                probHuaicos[i] = alerta.getProbabilidadHuaicoPorcentaje();
                protocolos[i] = alerta.getProtocoloRecomendadoCOER();

                sumaLluvia += lluvias[i];
                if (lluvias[i] > maxLluvia) {
                    maxLluvia = lluvias[i];
                }
                sumaApi += apis[i];
                if (severidades[i] == NivelSeveridad.ROJO_EMERGENCIA_CRITICA) {
                    rojas++;
                } else if (severidades[i] == NivelSeveridad.NARANJA_PELIGRO) {
                    naranjas++;
                }
            }

            double mediaLluvia = (n > 0) ? (Math.round((sumaLluvia / n) * 100.0) / 100.0) : 0.0;
            double mediaApi = (n > 0) ? (Math.round((sumaApi / n) * 100.0) / 100.0) : 0.0;

            EstadoDiaSimulado estadoDia = new EstadoDiaSimulado(
                    dia,
                    totalDias,
                    diaCal,
                    mesCal,
                    estDia,
                    paramsDia.getTsmCostaC(),
                    paramsDia.getAnomaliaTsmC(),
                    paramsDia.getHumedadRelativaBasePorc(),
                    paramsDia.getPresionAtmosfericaHpa(),
                    paramsDia.getConvergenciaVientoMs(),
                    mediaApi,
                    mediaLluvia,
                    maxLluvia,
                    rojas,
                    naranjas,
                    balanceDia.getCaudalAltoMedioPiuraM3s(),
                    balanceDia.getCaudalPuenteSanchezCerroM3s(),
                    balanceDia.getLluviaPromedioCuencaPiuraMm(),
                    balanceDia.getSeveridadCuencaPiura(),
                    balanceDia.getCaudalAfluentePoechosM3s(),
                    balanceDia.getCaudalAliviaderoPoechosM3s(),
                    balanceDia.getNivelEmbalsePoechosPorc(),
                    balanceDia.getLluviaPromedioCuencaChiraMm(),
                    balanceDia.getSeveridadCuencaChira(),
                    balanceDia.getCaudalTorrenteMontaniaM3s(),
                    balanceDia.getNivelEmbalseSanLorenzoPorc(),
                    balanceDia.getLluviaPromedioHuancabambaQuirozMm(),
                    balanceDia.getSeveridadHuancabambaQuiroz(),
                    balanceDia.getCaudalEscorrentiaLitoralM3s(),
                    balanceDia.getLluviaPromedioLitoralMm(),
                    balanceDia.getSeveridadLitoral(),
                    ubigeos,
                    nombres,
                    provincias,
                    lluvias,
                    lluviasMensuales,
                    apis,
                    caudales,
                    temps,
                    humedades,
                    presiones,
                    severidades,
                    fenomenos,
                    riesgos,
                    probHuaicos,
                    protocolos
            );
            trayectoria.insertarAlFinal(estadoDia);
        }
        return trayectoria;
    }

    private static ParametrosSimulacion construirParametrosDelDia(
            ParametrosSimulacion base,
            int dia,
            int totalDias,
            int mesCal,
            EstacionAnual estDia) {
        ParametrosSimulacion p = new ParametrosSimulacion(base);
        if (dia == 1 || base.isModoTiempoRealEnVivo()) {
            return p;
        }

        double progress = (double) (dia - 1) / Math.max(1, totalDias - 1);
        double onda7 = Math.sin((2.0 * Math.PI * (dia - 1)) / 7.0 + 0.35);
        double onda13 = Math.sin((2.0 * Math.PI * (dia - 1)) / 13.0 - 0.55);
        double pulso = (onda7 > 0.25 && onda13 > -0.1)
                ? (onda7 * 0.62 + onda13 * 0.38)
                : (onda7 * 0.28 + onda13 * 0.22);

        // Deriva estacional suave en Piura (lluvias Jan-Apr, descenso gradual May-Nov)
        double sesgoMes = (mesCal <= 4) ? 0.22 : (mesCal >= 6 && mesCal <= 10 ? -0.35 : -0.12);
        double anomBase = base.getAnomaliaTsmC();

        p.setTsmCostaC(clamp(
                base.getTsmCostaC() + 0.32 * onda13 + sesgoMes * progress * 1.1,
                17.0, 31.0));
        p.setAnomaliaTsmC(clamp(
                anomBase + 0.22 * onda13 + (sesgoMes * 0.15 * progress),
                -3.0, 6.0));
        p.setHumedadRelativaBasePorc(clamp(
                base.getHumedadRelativaBasePorc() + pulso * 7.8 + sesgoMes * 6.0 * progress,
                35.0, 100.0));
        p.setPresionAtmosfericaHpa(clamp(
                base.getPresionAtmosfericaHpa() - pulso * 1.9,
                995.0, 1018.0));
        p.setConvergenciaVientoMs(clamp(
                base.getConvergenciaVientoMs() + pulso * 2.2,
                0.0, 25.0));
        p.setEnergiaConvectivaBaseCAPE(clamp(
                base.getEnergiaConvectivaBaseCAPE() * (1.0 + pulso * 0.34),
                0.0, 4000.0));
        p.setLatitudZCIT(clamp(
                base.getLatitudZCIT() - Math.max(-0.4, pulso * 0.75),
                -6.5, 5.0));
        p.setMesObjetivo(mesCal);
        p.setEstacionObjetivo(estDia);
        return p;
    }

    private static double calcularFactorSinopticoDiario(int dia, int mesCal, int totalDias) {
        double onda7 = Math.sin((2.0 * Math.PI * (dia - 1)) / 7.0 + 0.35);
        double onda13 = Math.sin((2.0 * Math.PI * (dia - 1)) / 13.0 - 0.55);
        double env = (mesCal <= 4) ? 1.06 : ((mesCal >= 6 && mesCal <= 10) ? 0.84 : 0.94);
        double ciclo = 0.96 + 0.26 * Math.max(-0.65, onda7 * 0.58 + onda13 * 0.42);
        return clamp(env * ciclo + 0.04 * Math.sin(dia * 0.25 / Math.max(1.0, totalDias / 30.0)), 0.48, 1.48);
    }

    private static void aplicarMemoriaHidrologicaDiaria(
            EntidadTerritorial dist,
            RegistroHidroClimatico reg,
            int dia,
            int idxDist,
            double ondaSinoptica,
            double apiAnterior,
            double caudalAnterior) {

        double modDist = 1.0 + 0.22 * Math.sin(dia * 0.82 + idxDist * 0.41);
        double lluviaDia = Math.max(0.0, Math.round(
                reg.getPrecipitacionPluvialMm() * clamp(ondaSinoptica * modDist, 0.35, 1.55) * 100.0) / 100.0);

        // Drenaje + evapotranspiración diaria natural (4% a 11% por día según pendiente y temperatura)
        double drenajeNatural = 4.0
                + Math.min(4.2, dist.getPendienteTerrenoPorcentaje() * 0.14)
                + Math.max(0.0, (reg.getTemperaturaAireC() - 18.0) * 0.16);
        drenajeNatural = clamp(drenajeNatural, 4.0, 11.0);

        // Infiltración acumulada de la lluvia del día (mayor retención en suelo menos empinado)
        double coefInfiltracion = 0.46 - Math.min(0.20, dist.getPendienteTerrenoPorcentaje() / 130.0);
        double apiAcumulada = clamp(apiAnterior - drenajeNatural + lluviaDia * coefInfiltracion, 2.0, 100.0);

        reg.setPrecipitacionPluvialMm(lluviaDia);
        reg.setSaturacionAntecedenteSueloAPI(Math.round(apiAcumulada * 100.0) / 100.0);

        double factorCuenca = obtenerFactorCuencaDistrito(dist);
        double coefEscorrentia = 0.20 + 0.56 * (apiAcumulada / 100.0)
                + Math.min(0.25, dist.getPendienteTerrenoPorcentaje() / 120.0);
        double caudalDirecto = lluviaDia * coefEscorrentia * factorCuenca;
        double caudalConInercia = Math.max(0.5, caudalDirecto + caudalAnterior * 0.26);
        reg.setCaudalCuencaM3s(Math.round(caudalConInercia * 100.0) / 100.0);
    }

    private static double actualizarNivelEmbalseDiario(
            double nivelAnterior,
            double[] caudalesDia,
            NodoArbolTerritorial[] distritos,
            boolean esPoechos,
            ParametrosSimulacion paramsDia) {
        double aporteSum = 0.0;
        for (int i = 0; i < distritos.length; i++) {
            String c = distritos[i].getEntidad().getNombreCuenca();
            if (esPoechos ? c.contains("Chira") : (c.contains("Huancabamba") || c.contains("Quiroz"))) {
                aporteSum += caudalesDia[i];
            }
        }
        double descargaNatural = nivelAnterior * 0.032 + (paramsDia.getAnomaliaTsmC() < -0.5 ? 1.2 : 0.0);
        double recarga = aporteSum / (esPoechos ? 420.0 : 280.0);
        return clamp(nivelAnterior - descargaNatural + recarga, 8.0, 96.0);
    }

    private static double obtenerFactorCuencaDistrito(EntidadTerritorial distrito) {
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
