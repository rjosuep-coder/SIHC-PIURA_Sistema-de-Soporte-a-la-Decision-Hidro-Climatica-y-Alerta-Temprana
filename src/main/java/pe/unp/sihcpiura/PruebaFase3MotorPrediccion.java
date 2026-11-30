package pe.unp.sihcpiura;

import pe.unp.sihcpiura.datos.CatalogoEscenariosReales;
import pe.unp.sihcpiura.estructuras.TablaHashNodos;
import pe.unp.sihcpiura.modelo.AlertaEmergencia;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.EscenarioSimulacion;
import pe.unp.sihcpiura.modelo.EstacionAnual;
import pe.unp.sihcpiura.modelo.NivelSeveridad;
import pe.unp.sihcpiura.modelo.TipoFenomenoAlerta;
import pe.unp.sihcpiura.motor.BalanceHidrologicoCuenca;
import pe.unp.sihcpiura.motor.ControladorSimulacionPiura;
import pe.unp.sihcpiura.motor.MotorPrediccionPluvial;
import pe.unp.sihcpiura.motor.ParametrosSimulacion;

/**
 * Banco de pruebas y benchmark multi-escenario de la Fase 3 del proyecto SIHC-PIURA:
 * verifica el motor predictivo multivariado, el tránsito hidrológico Postorden en las 4 cuencas,
 * la clasificación de los 5 fenómenos de alerta temprana con protocolos COER
 * y el control de historial LIFO con reversión completa.
 *
 * @author RJp
 */
public class PruebaFase3MotorPrediccion {

    /**
     * Punto de entrada del benchmark multi-escenario de la Fase 3.
     *
     * @param args argumentos de línea de comandos (no utilizados).
     */
    public static void main(String[] args) {
        System.out.println("===================================================================================");
        System.out.println("  SIHC-PIURA | VERIFICACIÓN FASE 3: MOTOR PREDICTIVO, CUENCAS Y ALERTAS TEMPRANAS");
        System.out.println("===================================================================================");

        ControladorSimulacionPiura controlador = new ControladorSimulacionPiura();
        controlador.inicializarSistemaCompleto();

        verificar(controlador.getArbolTerritorial().contarTotalNodos() == 74,
                "El árbol debe contener 74 nodos.");
        verificar(controlador.getArbolTerritorial().contarTotalRegistrosHistoricos() == 15600,
                "Deben existir 15,600 registros históricos cargados.");
        verificar(controlador.getPilaEscenarios().getTamanio() == 1,
                "La pila debe iniciar con 1 escenario base.");

        TablaHashNodos hash = controlador.getTablaHashNodos();
        EscenarioSimulacion[] presets = CatalogoEscenariosReales.obtenerEscenariosPredefinidos();

        // -------------------------------------------------------------------------
        // ESCENARIO 1: Mes de Marzo (mes = 3) bajo "El Niño Costero 2017"
        // -------------------------------------------------------------------------
        ParametrosSimulacion params2017 = ParametrosSimulacion.desdeEscenarioPorMes(presets[2], 3, 82.0);
        EscenarioSimulacion res2017 = controlador.ejecutarSimulacion(params2017);
        BalanceHidrologicoCuenca bal2017 = controlador.getBalanceCuencas();

        System.out.println("\n[ESCENARIO 1] Marzo - El Niño Costero 2017:");
        System.out.println("  Lluvia predicha distritos clave:");
        imprimirLluviaDistrito(hash, "200401"); // Chulucanas
        imprimirLluviaDistrito(hash, "200114"); // Tambogrande
        imprimirLluviaDistrito(hash, "200105"); // Catacaos
        imprimirLluviaDistrito(hash, "200101"); // Piura
        imprimirLluviaDistrito(hash, "200302"); // Canchaque

        verificar(obtenerLluvia(hash, "200401") > 80.0, "Chulucanas debe registrar lluvia extrema (>80 mm/día) en Niño 2017.");
        verificar(obtenerLluvia(hash, "200114") > 80.0, "Tambogrande debe registrar lluvia extrema (>80 mm/día) en Niño 2017.");
        verificar(obtenerLluvia(hash, "200105") > 45.0, "Catacaos debe registrar lluvia extrema (>45 mm/día) en Niño 2017.");
        verificar(obtenerLluvia(hash, "200101") > 45.0, "Piura debe registrar lluvia extrema (>45 mm/día) en Niño 2017.");
        verificar(obtenerLluvia(hash, "200302") > 110.0, "Canchaque debe registrar lluvia extrema (>110 mm/día) en Niño 2017.");

        verificarAlerta(hash, "200302", TipoFenomenoAlerta.HUAICO_ACTIVACION_QUEBRADA, NivelSeveridad.ROJO_EMERGENCIA_CRITICA);
        verificarAlerta(hash, "200306", TipoFenomenoAlerta.HUAICO_ACTIVACION_QUEBRADA, NivelSeveridad.ROJO_EMERGENCIA_CRITICA);
        verificarAlerta(hash, "200403", TipoFenomenoAlerta.HUAICO_ACTIVACION_QUEBRADA, NivelSeveridad.ROJO_EMERGENCIA_CRITICA);

        verificar(bal2017.getCaudalPuenteSanchezCerroM3s() > BalanceHidrologicoCuenca.UMBRAL_ROJO_RIO_PIURA,
                "El caudal en Puente Sánchez Cerro debe superar el umbral rojo (>2600 m³/s), obtenido: "
                        + bal2017.getCaudalPuenteSanchezCerroM3s());
        verificarAlerta(hash, "200105", TipoFenomenoAlerta.DESBORDE_FLUVIAL_CUENCA, NivelSeveridad.ROJO_EMERGENCIA_CRITICA);
        verificarAlerta(hash, "200101", TipoFenomenoAlerta.DESBORDE_FLUVIAL_CUENCA, NivelSeveridad.ROJO_EMERGENCIA_CRITICA);
        verificarAlerta(hash, "200107", TipoFenomenoAlerta.DESBORDE_FLUVIAL_CUENCA, NivelSeveridad.ROJO_EMERGENCIA_CRITICA);

        System.out.println("\n  Balance de las 4 Cuencas (m³/s):");
        System.out.print(bal2017.generarReporteCuencasTexto());

        System.out.println("  Top 10 Alertas en ColaPrioridadEmergencias:");
        AlertaEmergencia[] top10 = controlador.obtenerRankingDistritosCriticos(10);
        verificar(top10.length == 10, "Debe retornar exactamente 10 alertas.");
        for (int i = 0; i < top10.length; i++) {
            System.out.println("    #" + (i + 1) + " -> " + top10[i]);
        }
        verificar(res2017.getTotalAlertasRojasActivas() > 0, "Deben existir alertas rojas activas en Niño 2017.");

        // -------------------------------------------------------------------------
        // ESCENARIO 2: Estación Verano bajo "Ciclón Yaku + Niño Costero 2023" (1004 hPa)
        // -------------------------------------------------------------------------
        ParametrosSimulacion paramsYaku = ParametrosSimulacion.desdeEscenarioPorEstacion(
                presets[3], EstacionAnual.VERANO, 72.0);
        controlador.ejecutarSimulacion(paramsYaku);

        System.out.println("\n[ESCENARIO 2] Verano - Ciclón Yaku + Niño Costero 2023 (1004 hPa):");
        System.out.println(controlador.generarResumenEjecutivoTexto());

        verificarAlerta(hash, "200115", TipoFenomenoAlerta.ANEGAMIENTO_URBANO_CUENCA_CIEGA, null);
        verificarAlerta(hash, "200101", TipoFenomenoAlerta.ANEGAMIENTO_URBANO_CUENCA_CIEGA, null);
        verificarAlerta(hash, "200601", TipoFenomenoAlerta.ANEGAMIENTO_URBANO_CUENCA_CIEGA, null);
        verificarAlerta(hash, "200501", TipoFenomenoAlerta.ANEGAMIENTO_URBANO_CUENCA_CIEGA, null);

        // -------------------------------------------------------------------------
        // ESCENARIO 3: Estación Primavera bajo "Sequía / La Niña Costera"
        // -------------------------------------------------------------------------
        ParametrosSimulacion paramsNina = ParametrosSimulacion.desdeEscenarioPorEstacion(
                presets[4], EstacionAnual.PRIMAVERA, 28.0);
        controlador.ejecutarSimulacion(paramsNina);

        System.out.println("\n[ESCENARIO 3] Primavera - Sequía / La Niña Costera (Embalses 28%):");
        System.out.println(controlador.generarResumenEjecutivoTexto());

        verificarAlerta(hash, "200101", TipoFenomenoAlerta.DEFICIT_HIDRICO_AGRICOLA, null);
        verificarAlerta(hash, "200105", TipoFenomenoAlerta.DEFICIT_HIDRICO_AGRICOLA, null);
        verificarAlerta(hash, "200601", TipoFenomenoAlerta.DEFICIT_HIDRICO_AGRICOLA, null);
        verificarAlerta(hash, "200114", TipoFenomenoAlerta.DEFICIT_HIDRICO_AGRICOLA, null);
        verificarAlerta(hash, "200109", TipoFenomenoAlerta.DEFICIT_HIDRICO_AGRICOLA, null);

        // -------------------------------------------------------------------------
        // ESCENARIO 4: Reversión LIFO con deshacerUltimaSimulacion()
        // -------------------------------------------------------------------------
        verificar(controlador.getPilaEscenarios().getTamanio() == 4,
                "La pila debe tener 4 escenarios antes de deshacer.");
        EscenarioSimulacion restaurado = controlador.deshacerUltimaSimulacion();

        verificar(controlador.getPilaEscenarios().getTamanio() == 3,
                "Tras deshacer, la pila debe contener 3 escenarios.");
        verificar(restaurado != null && restaurado.getNombreEscenario().contains("Yaku"),
                "El escenario restaurado debe ser Ciclón Yaku + Niño Costero 2023.");
        verificar(controlador.getParametrosActuales().getNombreEscenario().contains("Yaku"),
                "Los parámetros activos deben haberse revertido a Ciclón Yaku 2023.");
        verificarAlerta(hash, "200115", TipoFenomenoAlerta.ANEGAMIENTO_URBANO_CUENCA_CIEGA, null);

        System.out.println("\n[ESCENARIO 4] Reversión LIFO (deshacerUltimaSimulacion):");
        System.out.println("  - Tamaño de pila tras deshacer: " + controlador.getPilaEscenarios().getTamanio());
        System.out.println("  - Escenario restaurado en cima: " + restaurado);
        System.out.println("  - Alerta restaurada en Veintiséis de Octubre (200115): "
                + hash.buscar("200115").getEntidad().getAlertaActiva());

        System.out.println("\n===================================================================================");
        System.out.println("  TODAS LAS VERIFICACIONES DE LA FASE 3 FINALIZARON EXITOSAMENTE (OK)");
        System.out.println("===================================================================================");
    }

    private static void imprimirLluviaDistrito(TablaHashNodos hash, String ubigeo) {
        EntidadTerritorial dist = hash.buscar(ubigeo).getEntidad();
        double lluvia = dist.getEstadoActualSimulado().getPrecipitacionPluvialMm();
        double[] ic95 = MotorPrediccionPluvial.calcularIntervaloConfianzaPrediccion(
                lluvia, dist.getEstadisticaActual());
        System.out.println("    - " + dist.getNombre() + " [" + ubigeo + "]: "
                + redondear(lluvia) + " mm (IC95=[" + redondear(ic95[0]) + ", " + redondear(ic95[1]) + "]) | "
                + dist.getAlertaActiva().getFenomeno().getEtiqueta() + " ["
                + dist.getAlertaActiva().getSeveridad().getEtiqueta() + "]");
    }

    private static double obtenerLluvia(TablaHashNodos hash, String ubigeo) {
        return hash.buscar(ubigeo).getEntidad().getEstadoActualSimulado().getPrecipitacionPluvialMm();
    }

    private static void verificarAlerta(
            TablaHashNodos hash,
            String ubigeo,
            TipoFenomenoAlerta fenomenoEsperado,
            NivelSeveridad severidadEsperada) {
        EntidadTerritorial dist = hash.buscar(ubigeo).getEntidad();
        AlertaEmergencia alerta = dist.getAlertaActiva();
        if (alerta.getFenomeno() != fenomenoEsperado) {
            throw new IllegalStateException("Fenómeno inesperado en " + dist.getNombre() + " (" + ubigeo
                    + "): se esperaba " + fenomenoEsperado + " pero resultó " + alerta.getFenomeno()
                    + " [" + alerta + "]");
        }
        if (severidadEsperada != null && alerta.getSeveridad() != severidadEsperada) {
            throw new IllegalStateException("Severidad inesperada en " + dist.getNombre() + " (" + ubigeo
                    + "): se esperaba " + severidadEsperada + " pero resultó " + alerta.getSeveridad()
                    + " [" + alerta + "]");
        }
    }

    private static void verificar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new IllegalStateException("FALLO DE VERIFICACIÓN FASE 3: " + mensaje);
        }
    }

    private static double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }
}
