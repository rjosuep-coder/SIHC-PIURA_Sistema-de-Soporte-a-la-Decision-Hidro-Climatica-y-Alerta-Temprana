package pe.unp.sihcpiura.motor;

import pe.unp.sihcpiura.datos.CatalogoEscenariosReales;
import pe.unp.sihcpiura.datos.CatalogoGeograficoPiura;
import pe.unp.sihcpiura.datos.ClienteTelemetriaOpenMeteo;
import pe.unp.sihcpiura.datos.GeneradorSeriesHistoricasPiura;
import pe.unp.sihcpiura.estructuras.ArbolJerarquicoPiura;
import pe.unp.sihcpiura.estructuras.ColaPrioridadEmergencias;
import pe.unp.sihcpiura.estructuras.ListaEvolucionDiaria;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.estructuras.PilaEscenariosSimulados;
import pe.unp.sihcpiura.estructuras.TablaHashNodos;
import pe.unp.sihcpiura.estructuras.VisitanteNodoTerritorial;
import pe.unp.sihcpiura.modelo.AlertaEmergencia;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.EscenarioSimulacion;
import pe.unp.sihcpiura.modelo.NivelJerarquia;
import pe.unp.sihcpiura.modelo.NivelSeveridad;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;
import pe.unp.sihcpiura.modelo.TipoFenomenoAlerta;
import pe.unp.sihcpiura.modelo.ZonaGeografica;

/**
 * Orquestador central del motor hidro-climático SIHC-PIURA.
 * Conecta el árbol N-ario territorial de 74 nodos, la tabla hash O(1),
 * las series históricas de 15,600 registros, el modelo físico de predicción pluvial,
 * el tránsito de cuencas hidrográficas, el clasificador de 5 fenómenos de alerta temprana,
 * la cola de prioridad de emergencias y la pila LIFO de escenarios simulados.
 *
 * @author RJp
 */
public class ControladorSimulacionPiura {

    /**
     * Pila enlazada interna para conservar los {@link ParametrosSimulacion} exactos
     * paralelos a {@link PilaEscenariosSimulados} y permitir reversión LIFO completa.
     *
     * @author RJp
     */
    private static final class NodoParametrosPila {

        private final ParametrosSimulacion parametros;
        private NodoParametrosPila siguiente;

        NodoParametrosPila(ParametrosSimulacion parametros) {
            this.parametros = parametros;
        }
    }

    private ArbolJerarquicoPiura arbolTerritorial;
    private TablaHashNodos tablaHashNodos;
    private final ColaPrioridadEmergencias colaEmergencias;
    private final PilaEscenariosSimulados pilaEscenarios;
    private BalanceHidrologicoCuenca balanceCuencas;
    private ParametrosSimulacion parametrosActuales;

    private final MotorPrediccionPluvial motorPrediccion;
    private final ClasificadorAlertasHuaicos clasificadorAlertas;
    private final SimuladorEvolucionDiaria simuladorDiario;
    private ListaEvolucionDiaria evolucionActual;
    private int diaActivoSimulacion;
    private NodoParametrosPila cimaParametros;

    /**
     * Crea el controlador de simulación inicializando estructuras vacías y módulos de cálculo.
     */
    public ControladorSimulacionPiura() {
        this.colaEmergencias = new ColaPrioridadEmergencias();
        this.pilaEscenarios = new PilaEscenariosSimulados();
        this.balanceCuencas = new BalanceHidrologicoCuenca();
        this.parametrosActuales = new ParametrosSimulacion();
        this.motorPrediccion = new MotorPrediccionPluvial();
        this.clasificadorAlertas = new ClasificadorAlertasHuaicos();
        this.simuladorDiario = new SimuladorEvolucionDiaria();
        this.evolucionActual = new ListaEvolucionDiaria();
        this.diaActivoSimulacion = 1;
        this.cimaParametros = null;
    }

    /**
     * Inicializa el sistema completo: carga los 74 nodos oficiales de la Región Piura,
     * genera los 15,600 registros históricos (2007-2026) y ejecuta una simulación base neutra.
     */
    public void inicializarSistemaCompleto() {
        this.tablaHashNodos = CatalogoGeograficoPiura.crearTablaHashOptima();
        this.arbolTerritorial = CatalogoGeograficoPiura.construirArbolCompleto(tablaHashNodos);
        GeneradorSeriesHistoricasPiura.poblarSeries20Anios(arbolTerritorial);

        this.colaEmergencias.limpiar();
        this.pilaEscenarios.limpiar();
        this.cimaParametros = null;

        EscenarioSimulacion[] presets = CatalogoEscenariosReales.obtenerEscenariosPredefinidos();
        ParametrosSimulacion baseInicial = ParametrosSimulacion.desdeEscenario(presets[0]);
        ejecutarSimulacion(baseInicial);
    }

    /**
     * Ejecuta una corrida completa de simulación hidro-climática y alerta temprana:
     * A) Propagación Preorden de parámetros regionales.
     * B) Predicción multivariada por distrito en los 65 nodos hoja.
     * C) Tránsito hidrológico Postorden hacia las 4 macrocuencas y nodos padre.
     * D) Clasificación de los 5 fenómenos y encolado en {@link ColaPrioridadEmergencias}.
     * E) Registro de instantánea en la pila LIFO {@link PilaEscenariosSimulados}.
     *
     * @param parametros configuración física y ventana temporal de simulación.
     * @return instantánea {@link EscenarioSimulacion} resultante.
     */
    public EscenarioSimulacion ejecutarSimulacion(ParametrosSimulacion parametros) {
        if (arbolTerritorial == null) {
            throw new IllegalStateException("Debe llamar a inicializarSistemaCompleto() antes de simular.");
        }
        if (parametros == null) {
            throw new IllegalArgumentException("Los parámetros de simulación no pueden ser nulos.");
        }

        ParametrosSimulacion copiaParams = new ParametrosSimulacion(parametros);
        EscenarioSimulacion instantanea = ejecutarNucleoSimulacion(copiaParams);

        pilaEscenarios.apilar(instantanea);
        NodoParametrosPila nodoParam = new NodoParametrosPila(copiaParams);
        nodoParam.siguiente = cimaParametros;
        cimaParametros = nodoParam;

        return instantanea;
    }

    /**
     * Aplica la telemetría real individual de los 65 distritos de Piura en Modo En Vivo,
     * diferenciando celdas ERA5/IFS clonadas en la misma provincia, clasificando alertas
     * por distrito y consolidando de abajo hacia arriba mediante {@code agregarResultadosPostorden()}.
     *
     * @param ubigeos arreglo paralelo de códigos UBIGEO distritales.
     * @param registros arreglo paralelo de mediciones reales o de respaldo por distrito.
     * @param porcentajeEmbalses nivel actual de referencia de embalses (10 a 100%).
     * @return instantánea del escenario resultante tras la agregación Postorden.
     */
    public EscenarioSimulacion aplicarTelemetriaEnVivo65Distritos(
            String[] ubigeos,
            RegistroHidroClimatico[] registros,
            double porcentajeEmbalses) {
        if (arbolTerritorial == null) {
            throw new IllegalStateException("Debe llamar a inicializarSistemaCompleto() antes de aplicar telemetría.");
        }
        ClienteTelemetriaOpenMeteo.diferenciarMicroclimaSiClonado(arbolTerritorial, ubigeos, registros);
        ParametrosSimulacion params = ParametrosSimulacion.paraTiempoRealEnVivo65Distritos(
                ubigeos, registros, porcentajeEmbalses);
        return ejecutarSimulacion(params);
    }

    /**
     * Revierte la última simulación desapilando la cima de {@link PilaEscenariosSimulados}
     * y restaurando por completo el estado previo del árbol, cuencas y cola de emergencias.
     *
     * @return escenario restaurado actualmente activo, o {@code null} si no existe escenario previo.
     */
    public EscenarioSimulacion deshacerUltimaSimulacion() {
        if (pilaEscenarios.getTamanio() <= 1 || cimaParametros == null || cimaParametros.siguiente == null) {
            return pilaEscenarios.verCima();
        }
        pilaEscenarios.desapilar();
        cimaParametros = cimaParametros.siguiente;

        ParametrosSimulacion paramsRestaurados = new ParametrosSimulacion(cimaParametros.parametros);
        ejecutarNucleoSimulacion(paramsRestaurados);
        return pilaEscenarios.verCima();
    }

    private EscenarioSimulacion ejecutarNucleoSimulacion(final ParametrosSimulacion params) {
        this.parametrosActuales = params;
        RegistroHidroClimatico sinopticoBase = params.aRegistroSinopticoRegional();

        // Calcular trayectoria completa Día 1..30/90 (o 1 día en vivo) y aplicar el Día 1 al árbol
        this.evolucionActual = simuladorDiario.simularPeriodo(
                arbolTerritorial, params, motorPrediccion, clasificadorAlertas);
        aplicarEstadoDiaAlArbol(1);

        // Construir instantánea del escenario resultante (Día 1) para la pila LIFO
        EntidadTerritorial raizRegion = arbolTerritorial.getRaiz().getEntidad();
        double lluviaPromRegional = raizRegion.getEstadoActualSimulado().getPrecipitacionPluvialMm();
        int totalRojas = colaEmergencias.contarPorSeveridad(NivelSeveridad.ROJO_EMERGENCIA_CRITICA);
        int totalNaranjas = colaEmergencias.contarPorSeveridad(NivelSeveridad.NARANJA_PELIGRO);

        return new EscenarioSimulacion(
                params.getNombreEscenario(),
                params.getMesObjetivo(),
                params.getTsmCostaC(),
                params.getAnomaliaTsmC(),
                params.getHumedadRelativaBasePorc(),
                sinopticoBase.getAguaPrecipitableMm(),
                params.getPresionAtmosfericaHpa(),
                params.getTemperaturaAireCostaC(),
                params.getEnergiaConvectivaBaseCAPE(),
                params.getConvergenciaVientoMs(),
                params.getDireccionVientoGrados(),
                params.getLatitudZCIT(),
                params.getIndiceTrasvaseAmazonico(),
                params.getMultiplicadorOrografico(),
                params.getSaturacionAntecedenteSueloAPI(),
                balanceCuencas.getCaudalPuenteSanchezCerroM3s(),
                lluviaPromRegional,
                totalRojas,
                totalNaranjas,
                null
        );
    }

    /**
     * Aplica un día específico ({@code 1..N}) de la evolución diaria calculada sobre los 65
     * distritos del árbol territorial, recalculando en milisegundos el balance de cuencas,
     * la agregación Postorden y la cola de prioridades.
     *
     * @param numeroDia número de día dentro de la evolución actual (base 1).
     * @return estado del día aplicado, o {@code null} si el día no existe.
     */
    public EstadoDiaSimulado aplicarEstadoDiaAlArbol(int numeroDia) {
        if (arbolTerritorial == null || evolucionActual == null || evolucionActual.estaVacia()) {
            return null;
        }
        int diaObjetivo = Math.max(1, Math.min(evolucionActual.getTamanio(), numeroDia));
        EstadoDiaSimulado estDia = evolucionActual.obtenerPorNumeroDia(diaObjetivo);
        if (estDia == null) {
            return null;
        }
        this.diaActivoSimulacion = diaObjetivo;

        String[] ubigeos = estDia.getUbigeosDistritos();
        String[] provincias = estDia.getProvinciasDistritos();
        double[] lluvias = estDia.getPrecipitacionDiariaMm();
        double[] lluviasMes = estDia.getPrecipitacionMensualEqMm();
        double[] apis = estDia.getSaturacionSueloAPI();
        double[] caudales = estDia.getCaudalLocalM3s();
        double[] temps = estDia.getTemperaturaAireDistritoC();
        double[] hums = estDia.getHumedadDistritoPorc();
        double[] presiones = estDia.getPresionDistritoHpa();
        NivelSeveridad[] sevs = estDia.getSeveridadDistrito();
        TipoFenomenoAlerta[] fens = estDia.getFenomenoDistrito();
        double[] riesgos = estDia.getIndiceRiesgoDistrito();
        double[] huaicos = estDia.getProbabilidadHuaicoPorc();
        String[] protos = estDia.getProtocoloDistritoCOER();

        colaEmergencias.limpiar();
        for (int i = 0; i < ubigeos.length; i++) {
            NodoArbolTerritorial nodo = tablaHashNodos.buscar(ubigeos[i]);
            if (nodo == null) {
                continue;
            }
            EntidadTerritorial dist = nodo.getEntidad();
            RegistroHidroClimatico reg = dist.getEstadoActualSimulado();
            reg.setMes(estDia.getMesCalendario());
            reg.setDia(estDia.getDiaCalendario());
            reg.setEstacion(estDia.getEstacionDelDia());
            reg.setTemperaturaSuperficialMarTSM(estDia.getTsmDiaC());
            reg.setAnomaliaTSM(estDia.getAnomaliaTsmDiaC());
            reg.setHumedadRelativa(hums[i]);
            reg.setPresionAtmosfericaHpa(presiones[i]);
            reg.setTemperaturaAireC(temps[i]);
            reg.setPrecipitacionPluvialMm(lluvias[i]);
            reg.setPrecipitacionMensualAcumuladaMm(lluviasMes[i]);
            reg.setSaturacionAntecedenteSueloAPI(apis[i]);
            reg.setCaudalCuencaM3s(caudales[i]);

            AlertaEmergencia alerta = new AlertaEmergencia(
                    "ALT-" + ubigeos[i],
                    ubigeos[i],
                    dist.getNombre(),
                    provincias[i],
                    fens[i],
                    sevs[i],
                    riesgos[i],
                    lluvias[i],
                    (fens[i] == TipoFenomenoAlerta.DESBORDE_FLUVIAL_CUENCA)
                            ? obtenerCaudalReferenciaCuencaDia(estDia, dist)
                            : caudales[i],
                    huaicos[i],
                    protos[i]
            );
            dist.setAlertaActiva(alerta);
            colaEmergencias.encolarConPrioridad(alerta);
        }

        BalanceHidrologicoCuenca bal = new BalanceHidrologicoCuenca();
        bal.setCaudalAltoMedioPiuraM3s(estDia.getCaudalAltoMedioPiuraM3s());
        bal.setCaudalPuenteSanchezCerroM3s(estDia.getCaudalRioPiuraM3s());
        bal.setLluviaPromedioCuencaPiuraMm(estDia.getLluviaPromPiuraMm());
        bal.setSeveridadCuencaPiura(estDia.getSeveridadPiura());

        bal.setCaudalAfluentePoechosM3s(estDia.getCaudalAfluentePoechosM3s());
        bal.setNivelEmbalsePoechosPorc(estDia.getNivelRepresaPoechosPorc());
        bal.setCaudalAliviaderoPoechosM3s(estDia.getCaudalRioChiraM3s());
        bal.setLluviaPromedioCuencaChiraMm(estDia.getLluviaPromChiraMm());
        bal.setSeveridadCuencaChira(estDia.getSeveridadChira());

        bal.setCaudalTorrenteMontaniaM3s(estDia.getCaudalHuancabambaM3s());
        bal.setNivelEmbalseSanLorenzoPorc(estDia.getNivelRepresaSanLorenzoPorc());
        bal.setLluviaPromedioHuancabambaQuirozMm(estDia.getLluviaPromHuancabambaMm());
        bal.setSeveridadHuancabambaQuiroz(estDia.getSeveridadHuancabamba());

        bal.setCaudalEscorrentiaLitoralM3s(estDia.getCaudalQuebradasLitoralM3s());
        bal.setLluviaPromedioLitoralMm(estDia.getLluviaPromLitoralMm());
        bal.setSeveridadLitoral(estDia.getSeveridadLitoral());
        this.balanceCuencas = bal;

        arbolTerritorial.agregarResultadosPostorden();
        return estDia;
    }

    /**
     * Cambia el día activo de inspección sobre la evolución diaria calculada.
     *
     * @param numeroDia número de día (1 a total de días).
     * @return estado diario aplicado.
     */
    public EstadoDiaSimulado seleccionarDiaEvolucion(int numeroDia) {
        return aplicarEstadoDiaAlArbol(numeroDia);
    }

    private static double obtenerCaudalReferenciaCuencaDia(EstadoDiaSimulado estDia, EntidadTerritorial dist) {
        String c = dist.getNombreCuenca();
        if (c.contains("Chira")) {
            return estDia.getCaudalRioChiraM3s();
        }
        if (c.contains("Piura")) {
            return estDia.getCaudalRioPiuraM3s();
        }
        if (c.contains("Huancabamba") || c.contains("Quiroz")) {
            return estDia.getCaudalHuancabambaM3s();
        }
        return estDia.getCaudalQuebradasLitoralM3s();
    }

    static BalanceHidrologicoCuenca calcularBalanceCuencasConEmbalses(
            ArbolJerarquicoPiura arbol,
            final ParametrosSimulacion params,
            double nivelInicialPoechos,
            double nivelInicialSanLorenzo) {
        final double[] sumasCaudal = new double[5];
        final double[] sumasLluvia = new double[4];
        final int[] conteos = new int[4];

        arbol.recorrerPostorden(new VisitanteNodoTerritorial() {
            @Override
            public void visitar(NodoArbolTerritorial nodo) {
                EntidadTerritorial ent = nodo.getEntidad();
                if (ent.getNivel() != NivelJerarquia.DISTRITO) {
                    return;
                }
                double lluvia = ent.getEstadoActualSimulado().getPrecipitacionPluvialMm();
                double aporteM3s = ent.getEstadoActualSimulado().getCaudalCuencaM3s();
                String cuenca = ent.getNombreCuenca();

                if (cuenca.contains("Piura")) {
                    if (ent.getZona() == ZonaGeografica.SIERRA_ANDINA
                            || ent.getZona() == ZonaGeografica.PIEDEMONTE_VALLE_ALTO) {
                        sumasCaudal[0] += aporteM3s;
                    } else {
                        sumasCaudal[1] += aporteM3s;
                    }
                    sumasLluvia[0] += lluvia;
                    conteos[0]++;
                } else if (cuenca.contains("Chira")) {
                    sumasCaudal[2] += aporteM3s;
                    sumasLluvia[1] += lluvia;
                    conteos[1]++;
                } else if (cuenca.contains("Huancabamba") || cuenca.contains("Quiroz")) {
                    sumasCaudal[3] += aporteM3s;
                    sumasLluvia[2] += lluvia;
                    conteos[2]++;
                } else {
                    sumasCaudal[4] += aporteM3s;
                    sumasLluvia[3] += lluvia;
                    conteos[3]++;
                }
            }
        });

        BalanceHidrologicoCuenca balance = new BalanceHidrologicoCuenca();
        double lluviaPromPiura = (conteos[0] > 0) ? (sumasLluvia[0] / conteos[0]) : 0.0;
        double lluviaPromChira = (conteos[1] > 0) ? (sumasLluvia[1] / conteos[1]) : 0.0;
        double lluviaPromHq = (conteos[2] > 0) ? (sumasLluvia[2] / conteos[2]) : 0.0;
        double lluviaPromLitoral = (conteos[3] > 0) ? (sumasLluvia[3] / conteos[3]) : 0.0;

        double caudalAltoMedioPiura = sumasCaudal[0];
        double caudalPuenteSanchezCerro = caudalAltoMedioPiura + sumasCaudal[1];
        balance.setCaudalAltoMedioPiuraM3s(caudalAltoMedioPiura);
        balance.setCaudalPuenteSanchezCerroM3s(caudalPuenteSanchezCerro);
        balance.setLluviaPromedioCuencaPiuraMm(lluviaPromPiura);
        balance.setSeveridadCuencaPiura(evaluarSeveridadCaudal(
                caudalPuenteSanchezCerro,
                BalanceHidrologicoCuenca.UMBRAL_NARANJA_RIO_PIURA,
                BalanceHidrologicoCuenca.UMBRAL_ROJO_RIO_PIURA));

        double afluentePoechos = sumasCaudal[2] * 1.15;
        double incrementoPoechos = (afluentePoechos / 180.0) - (params.getAnomaliaTsmC() < -0.5 ? 8.0 : 0.0);
        double nivelFinalPoechos = clamp(nivelInicialPoechos + incrementoPoechos, 8.0, 100.0);
        double factorDescargaPoechos = (nivelFinalPoechos > 82.0)
                ? (0.95 + (nivelFinalPoechos - 82.0) * 0.02)
                : (0.42 + (nivelFinalPoechos / 100.0) * 0.45);
        double aliviaderoPoechos = afluentePoechos * factorDescargaPoechos;

        balance.setCaudalAfluentePoechosM3s(afluentePoechos);
        balance.setNivelEmbalsePoechosPorc(nivelFinalPoechos);
        balance.setCaudalAliviaderoPoechosM3s(aliviaderoPoechos);
        balance.setLluviaPromedioCuencaChiraMm(lluviaPromChira);
        balance.setSeveridadCuencaChira(evaluarSeveridadCaudal(
                aliviaderoPoechos,
                BalanceHidrologicoCuenca.UMBRAL_NARANJA_RIO_CHIRA,
                BalanceHidrologicoCuenca.UMBRAL_ROJO_RIO_CHIRA));

        double caudalHq = sumasCaudal[3];
        double nivelSanLorenzo = clamp(
                nivelInicialSanLorenzo + (caudalHq / 130.0) - (params.getAnomaliaTsmC() < -0.5 ? 6.0 : 0.0),
                10.0,
                100.0);
        balance.setCaudalTorrenteMontaniaM3s(caudalHq);
        balance.setNivelEmbalseSanLorenzoPorc(nivelSanLorenzo);
        balance.setLluviaPromedioHuancabambaQuirozMm(lluviaPromHq);
        balance.setSeveridadHuancabambaQuiroz(evaluarSeveridadCaudal(
                caudalHq,
                BalanceHidrologicoCuenca.UMBRAL_NARANJA_HUANCABAMBA_QUIROZ,
                BalanceHidrologicoCuenca.UMBRAL_ROJO_HUANCABAMBA_QUIROZ));

        double caudalLitoral = sumasCaudal[4];
        balance.setCaudalEscorrentiaLitoralM3s(caudalLitoral);
        balance.setLluviaPromedioLitoralMm(lluviaPromLitoral);
        balance.setSeveridadLitoral(evaluarSeveridadCaudal(
                caudalLitoral,
                BalanceHidrologicoCuenca.UMBRAL_NARANJA_LITORAL,
                BalanceHidrologicoCuenca.UMBRAL_ROJO_LITORAL));

        return balance;
    }

    private static NivelSeveridad evaluarSeveridadCaudal(
            double caudal,
            double umbralNaranja,
            double umbralRojo) {
        if (caudal >= umbralRojo) {
            return NivelSeveridad.ROJO_EMERGENCIA_CRITICA;
        }
        if (caudal >= umbralNaranja) {
            return NivelSeveridad.NARANJA_PELIGRO;
        }
        if (caudal >= umbralNaranja * 0.65) {
            return NivelSeveridad.AMARILLO_PRECAUCION;
        }
        return NivelSeveridad.VERDE_NORMAL;
    }

    /**
     * Obtiene las {@code limite} alertas de mayor criticidad desde {@link ColaPrioridadEmergencias}.
     *
     * @param limite cantidad máxima de alertas a devolver.
     * @return arreglo ordenado de mayor a menor prioridad.
     */
    public AlertaEmergencia[] obtenerRankingDistritosCriticos(int limite) {
        AlertaEmergencia[] todas = colaEmergencias.obtenerTodasEnOrden();
        if (limite <= 0 || todas.length == 0) {
            return new AlertaEmergencia[0];
        }
        int cantidad = Math.min(limite, todas.length);
        AlertaEmergencia[] top = new AlertaEmergencia[cantidad];
        for (int i = 0; i < cantidad; i++) {
            top[i] = todas[i];
        }
        return top;
    }

    /**
     * Genera un boletín técnico ejecutivo en español con el resumen regional,
     * conteo por semáforo de alertas, balance de las 4 cuencas y los 5 distritos más críticos.
     *
     * @return texto formateado listo para consola o panel de reportes.
     */
    public String generarResumenEjecutivoTexto() {
        if (arbolTerritorial == null) {
            return "Sistema no inicializado.";
        }
        EntidadTerritorial region = arbolTerritorial.getRaiz().getEntidad();
        int rojas = colaEmergencias.contarPorSeveridad(NivelSeveridad.ROJO_EMERGENCIA_CRITICA);
        int naranjas = colaEmergencias.contarPorSeveridad(NivelSeveridad.NARANJA_PELIGRO);
        int amarillas = colaEmergencias.contarPorSeveridad(NivelSeveridad.AMARILLO_PRECAUCION);
        int verdes = colaEmergencias.contarPorSeveridad(NivelSeveridad.VERDE_NORMAL);

        StringBuilder sb = new StringBuilder();
        sb.append("-----------------------------------------------------------------------------------\n");
        sb.append("BOLETÍN HIDRO-CLIMÁTICO SIHC-PIURA | Escenario: ")
                .append(parametrosActuales.getNombreEscenario()).append("\n");
        sb.append("Ventana Evaluada: ").append(parametrosActuales.obtenerDescripcionTemporal())
                .append(" | TSM Costa: ").append(redondear(parametrosActuales.getTsmCostaC())).append(" °C (anom ")
                .append(redondear(parametrosActuales.getAnomaliaTsmC())).append(" °C) | Presión: ")
                .append(redondear(parametrosActuales.getPresionAtmosfericaHpa())).append(" hPa\n");
        sb.append("Lluvia Promedio Regional: ")
                .append(redondear(region.getEstadoActualSimulado().getPrecipitacionPluvialMm()))
                .append(" mm | Severidad Máxima Regional: ")
                .append(region.getAlertaActiva().getSeveridad().getEtiqueta()).append("\n");
        sb.append("Distribución de Alertas (65 distritos): ")
                .append("ROJAS=").append(rojas)
                .append(" | NARANJAS=").append(naranjas)
                .append(" | AMARILLAS=").append(amarillas)
                .append(" | VERDES=").append(verdes).append("\n");
        sb.append("Balance Hidrológico de Cuencas:\n");
        sb.append(balanceCuencas.generarReporteCuencasTexto());
        sb.append("Top 5 Distritos Prioritarios (ColaPrioridadEmergencias):\n");
        AlertaEmergencia[] top5 = obtenerRankingDistritosCriticos(5);
        for (int i = 0; i < top5.length; i++) {
            sb.append("  #").append(i + 1).append(" ").append(top5[i]).append("\n");
            sb.append("      Protocolo: ").append(top5[i].getProtocoloRecomendadoCOER()).append("\n");
        }
        sb.append("-----------------------------------------------------------------------------------");
        return sb.toString();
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
        return Math.round(valor * 100.0) / 100.0;
    }

    public ArbolJerarquicoPiura getArbolTerritorial() {
        return arbolTerritorial;
    }

    public TablaHashNodos getTablaHashNodos() {
        return tablaHashNodos;
    }

    public ColaPrioridadEmergencias getColaEmergencias() {
        return colaEmergencias;
    }

    public PilaEscenariosSimulados getPilaEscenarios() {
        return pilaEscenarios;
    }

    public BalanceHidrologicoCuenca getBalanceCuencas() {
        return balanceCuencas;
    }

    public ParametrosSimulacion getParametrosActuales() {
        return parametrosActuales;
    }

    /**
     * Indica si el controlador se encuentra actualmente en Modo Clima de Hoy (En Vivo, {@code mm/h}).
     *
     * @return {@code true} si está activo el modo en vivo.
     */
    public boolean esModoTiempoRealEnVivo() {
        return parametrosActuales != null && parametrosActuales.isModoTiempoRealEnVivo();
    }

    public ListaEvolucionDiaria getEvolucionActual() {
        return evolucionActual;
    }

    public int getDiaActivoSimulacion() {
        return diaActivoSimulacion;
    }

    public EstadoDiaSimulado getEstadoDiaActivo() {
        if (evolucionActual == null || evolucionActual.estaVacia()) {
            return null;
        }
        return evolucionActual.obtenerPorNumeroDia(diaActivoSimulacion);
    }
}
