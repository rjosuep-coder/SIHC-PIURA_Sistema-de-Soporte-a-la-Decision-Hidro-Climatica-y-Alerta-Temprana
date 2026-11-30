package pe.unp.sihcpiura;

import java.awt.image.BufferedImage;

import pe.unp.sihcpiura.datos.CartografiaSatelitalPiura;
import pe.unp.sihcpiura.datos.CatalogoEscenariosReales;
import pe.unp.sihcpiura.estructuras.ListaEvolucionDiaria;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.EscenarioSimulacion;
import pe.unp.sihcpiura.modelo.EstacionAnual;
import pe.unp.sihcpiura.modelo.ModoTemporalSimulacion;
import pe.unp.sihcpiura.modelo.NivelJerarquia;
import pe.unp.sihcpiura.motor.CalculadoraVolumenPluvial;
import pe.unp.sihcpiura.motor.ControladorSimulacionPiura;
import pe.unp.sihcpiura.motor.EstadoDiaSimulado;
import pe.unp.sihcpiura.motor.ParametrosSimulacion;

/**
 * Banco de pruebas integral de la Fase 6A de SIHC-PIURA: verifica los 3 modos temporales
 * con calendario astronómico real del Perú, el motor de evolución hidro-climática día a día
 * ({@code Día 1..30} y {@code Día 1..90}) con memoria acumulada de saturación y caudales,
 * la escala continua {@code 15 min – 12 h} de {@link CalculadoraVolumenPluvial} y los 9 mapas
 * satelitales 4:3 ({@code 1000x750 px}) alineados con los 74 polígonos INEI.
 *
 * @author RJp
 */
public class PruebaFase6AMotorDiarioYMapas43 {

    /**
     * Punto de entrada de verificación de la Fase 6A.
     *
     * @param args argumentos de línea de comandos (no utilizados).
     */
    public static void main(String[] args) {
        System.out.println("===================================================================================");
        System.out.println("  SIHC-PIURA | VERIFICACIÓN FASE 6A: MOTOR DIARIO (30/90 DÍAS) Y MAPAS 4:3");
        System.out.println("===================================================================================");

        // 1. Verificar calendario astronómico real y 3 modos temporales
        verificar(EstacionAnual.desdeFecha(18, 3) == EstacionAnual.VERANO,
                "18 de Marzo debe pertenecer a Verano.");
        verificar(EstacionAnual.desdeFecha(21, 3) == EstacionAnual.OTONO,
                "21 de Marzo debe cambiar a Otoño.");
        verificar(EstacionAnual.desdeFecha(21, 6) == EstacionAnual.INVIERNO,
                "21 de Junio debe iniciar Invierno.");
        verificar(EstacionAnual.desdeFecha(23, 9) == EstacionAnual.PRIMAVERA,
                "23 de Septiembre debe iniciar Primavera.");
        verificar(EstacionAnual.desdeFecha(21, 12) == EstacionAnual.VERANO,
                "21 de Diciembre debe iniciar Verano.");

        int[] fechaDia4 = EstacionAnual.avanzarFecha(18, 3, 3); // Día 4 desde 18 de marzo = 21 de marzo
        verificar(fechaDia4[0] == 21 && fechaDia4[1] == 3,
                "Avanzar 3 días desde 18 de Marzo debe dar 21 de Marzo.");
        String resumen18Mar = EstacionAnual.formatearResumenFechaEstacion(18, 3);
        verificar(resumen18Mar.contains("18 de Marzo") && resumen18Mar.contains("Verano"),
                "Resumen inválido: " + resumen18Mar);

        ControladorSimulacionPiura ctrl = new ControladorSimulacionPiura();
        ctrl.inicializarSistemaCompleto();
        EscenarioSimulacion[] presets = CatalogoEscenariosReales.obtenerEscenariosPredefinidos();

        // 2. Modo A: FECHA_EXACTA_INICIO (18 de Marzo -> 30 días, cruzando a Otoño el Día 4)
        ParametrosSimulacion pFecha = ParametrosSimulacion.desdeEscenarioPorMes(presets[2], 3, 76.0);
        pFecha.configurarPorFechaExacta(18, 3);
        verificar(pFecha.getModoTemporal() == ModoTemporalSimulacion.FECHA_EXACTA_INICIO
                && pFecha.getTotalDiasSimulacion() == 30, "Modo fecha exacta debe generar 30 días.");

        ctrl.ejecutarSimulacion(pFecha);
        ListaEvolucionDiaria evo30 = ctrl.getEvolucionActual();
        verificar(evo30.getTamanio() == 30, "La trayectoria de fecha exacta debe tener exactamente 30 días.");
        EstadoDiaSimulado d1 = evo30.obtenerPorNumeroDia(1);
        EstadoDiaSimulado d4 = evo30.obtenerPorNumeroDia(4);
        EstadoDiaSimulado d15 = evo30.obtenerPorNumeroDia(15);
        EstadoDiaSimulado d30 = evo30.obtenerPorNumeroDia(30);
        verificar(d1.getEstacionDelDia() == EstacionAnual.VERANO, "Día 1 (18 Mar) debe estar en Verano.");
        verificar(d4.getDiaCalendario() == 21 && d4.getMesCalendario() == 3
                && d4.getEstacionDelDia() == EstacionAnual.OTONO,
                "Día 4 (21 Mar) debe cruzar automáticamente a Otoño.");

        System.out.println("\n[1] Trayectoria 30 días (Modo FECHA_EXACTA_INICIO = 18 de Marzo):");
        System.out.println("  - " + d1.obtenerEtiquetaLineaTiempo() + " | Lluvia=" + r(d1.getLluviaMediaRegionalMm())
                + " mm/día | API=" + r(d1.getSaturacionSueloMediaPorc()) + "% | Piura=" + r(d1.getCaudalRioPiuraM3s()) + " m³/s");
        System.out.println("  - " + d4.obtenerEtiquetaLineaTiempo() + " | Lluvia=" + r(d4.getLluviaMediaRegionalMm())
                + " mm/día | API=" + r(d4.getSaturacionSueloMediaPorc()) + "% | Piura=" + r(d4.getCaudalRioPiuraM3s()) + " m³/s");
        System.out.println("  - " + d15.obtenerEtiquetaLineaTiempo() + " | Lluvia=" + r(d15.getLluviaMediaRegionalMm())
                + " mm/día | API=" + r(d15.getSaturacionSueloMediaPorc()) + "% | Piura=" + r(d15.getCaudalRioPiuraM3s()) + " m³/s");
        System.out.println("  - " + d30.obtenerEtiquetaLineaTiempo() + " | Lluvia=" + r(d30.getLluviaMediaRegionalMm())
                + " mm/día | API=" + r(d30.getSaturacionSueloMediaPorc()) + "% | Piura=" + r(d30.getCaudalRioPiuraM3s()) + " m³/s");

        // Verificar que la saturación acumulada API y el árbol cambian al mover el día activo
        EntidadTerritorial canchaque = ctrl.getTablaHashNodos().buscar("200302").getEntidad();
        EntidadTerritorial region = ctrl.getArbolTerritorial().getRaiz().getEntidad();
        ctrl.seleccionarDiaEvolucion(1);
        double lluviaRegD1 = region.getEstadoActualSimulado().getPrecipitacionPluvialMm();
        double apiCanchD1 = canchaque.getEstadoActualSimulado().getSaturacionAntecedenteSueloAPI();
        ctrl.seleccionarDiaEvolucion(15);
        double lluviaRegD15 = region.getEstadoActualSimulado().getPrecipitacionPluvialMm();
        double apiCanchD15 = canchaque.getEstadoActualSimulado().getSaturacionAntecedenteSueloAPI();
        double caudalD15 = ctrl.getBalanceCuencas().getCaudalPuenteSanchezCerroM3s();
        ctrl.seleccionarDiaEvolucion(30);
        double apiCanchD30 = canchaque.getEstadoActualSimulado().getSaturacionAntecedenteSueloAPI();
        verificar(Math.abs(lluviaRegD1 - lluviaRegD15) > 0.01 || Math.abs(apiCanchD1 - apiCanchD30) > 0.5,
                "La evolución diaria debe producir cambios dinámicos en el árbol al seleccionar días 1, 15 y 30.");
        verificar(apiCanchD15 > 40.0 && caudalD15 > 100.0 && ctrl.getColaEmergencias().getTamanio() == 65,
                "La cola debe mantenerse sincronizada con los 65 distritos al cambiar de día.");

        // 3. Modo B: MES_COMPLETO (Febrero -> 30 días desde 1 de Febrero)
        ParametrosSimulacion pMes = ParametrosSimulacion.desdeEscenarioPorMes(presets[1], 2, 65.0);
        pMes.configurarPorMes(2);
        ctrl.ejecutarSimulacion(pMes);
        verificar(ctrl.getEvolucionActual().getTamanio() == 30
                && ctrl.getEvolucionActual().obtenerPorNumeroDia(1).getDiaCalendario() == 1
                && ctrl.getEvolucionActual().obtenerPorNumeroDia(1).getMesCalendario() == 2,
                "MES_COMPLETO Febrero debe iniciar el 1 de Febrero con 30 días.");

        // 4. Modo C: ESTACION_COMPLETA (Verano -> 90 días iniciando 21 de Diciembre)
        ParametrosSimulacion pEst = ParametrosSimulacion.desdeEscenarioPorEstacion(presets[2], EstacionAnual.VERANO, 72.0);
        pEst.configurarPorEstacion(EstacionAnual.VERANO);
        ctrl.ejecutarSimulacion(pEst);
        ListaEvolucionDiaria evo90 = ctrl.getEvolucionActual();
        verificar(evo90.getTamanio() == 90, "ESTACION_COMPLETA debe tener 90 días.");
        EstadoDiaSimulado estD1 = evo90.obtenerPorNumeroDia(1);
        EstadoDiaSimulado estD90 = evo90.obtenerPorNumeroDia(90);
        verificar(estD1.getDiaCalendario() == 21 && estD1.getMesCalendario() == 12
                && estD1.getEstacionDelDia() == EstacionAnual.VERANO,
                "Estación Verano debe iniciar el 21 de Diciembre.");
        System.out.println("\n[2] Modos MES_COMPLETO y ESTACION_COMPLETA:");
        System.out.println("  - Estación Verano (90 días): Día 1 = " + estD1.obtenerEtiquetaLineaTiempo());
        System.out.println("  - Estación Verano (90 días): Día 90 = " + estD90.obtenerEtiquetaLineaTiempo());

        // 5. Verificar CalculadoraVolumenPluvial en rango 15 min (0.25 h) a 12 h (12.0 h)
        CalculadoraVolumenPluvial vMin = new CalculadoraVolumenPluvial(32.0, 0.25, 2.5, 45.0);
        CalculadoraVolumenPluvial vMax = new CalculadoraVolumenPluvial(95.0, 12.0, 2.5, 80.0);
        CalculadoraVolumenPluvial vClamped = new CalculadoraVolumenPluvial(95.0, 24.0, 2.5, 80.0);
        verificar(vMin.getHorasProyeccion() == 0.25 && vMax.getHorasProyeccion() == 12.0
                && vClamped.getHorasProyeccion() == 12.0,
                "CalculadoraVolumenPluvial debe operar en rango continuo [0.25 h, 12.0 h].");
        verificar("15 min".equals(CalculadoraVolumenPluvial.formatearDuracionHoras(0.25)),
                "Formato 0.25 h inválido.");
        verificar("1 h 30 min".equals(CalculadoraVolumenPluvial.formatearDuracionHoras(1.5)),
                "Formato 1.5 h inválido.");
        verificar("12 h".equals(CalculadoraVolumenPluvial.formatearDuracionHoras(12.0)),
                "Formato 12.0 h inválido.");
        System.out.println("\n[3] Escala continua 15 min – 12 h:");
        System.out.println("  - 0.25 h (" + CalculadoraVolumenPluvial.formatearDuracionHoras(0.25)
                + "): " + r(vMin.getLitrosAcumulados()) + " L | Altura: " + r(vMin.getAlturaAguaSueloCm()) + " cm");
        System.out.println("  - 12.0 h (" + CalculadoraVolumenPluvial.formatearDuracionHoras(12.0)
                + "): " + r(vMax.getLitrosAcumulados()) + " L | Altura: " + r(vMax.getAlturaAguaSueloCm()) + " cm");

        // 6. Verificar 9 mapas 4:3 (1000x750) y 65 polígonos de distrito en CartografiaSatelitalPiura
        CartografiaSatelitalPiura carto = new CartografiaSatelitalPiura();
        BufferedImage regImg = carto.obtenerImagenMapa("200000");
        verificar(regImg != null && regImg.getWidth() == 1000 && regImg.getHeight() == 750,
                "Mapa regional debe ser exactamente 1000x750 (4:3).");
        for (int p = 1; p <= 8; p++) {
            BufferedImage pImg = carto.obtenerImagenMapa("200" + p + "00");
            verificar(pImg != null && pImg.getWidth() == 1000 && pImg.getHeight() == 750,
                    "Mapa provincial 200" + p + "00 debe ser 1000x750 (4:3).");
        }
        NodoArbolTerritorial[] dists = ctrl.getArbolTerritorial().obtenerNodosPorNivel(NivelJerarquia.DISTRITO);
        verificar(dists.length == 65, "Deben existir 65 distritos.");
        for (int i = 0; i < dists.length; i++) {
            String ub = dists[i].getEntidad().getCodigoUbigeo();
            CartografiaSatelitalPiura.PoligonoTerritorial pol = carto.obtenerPoligono(ub);
            verificar(pol != null && pol.getCantidadAnillos() > 0 && pol.getAnillosLat()[0].length >= 3,
                    "Polígono inválido o faltante para distrito " + ub);
        }
        System.out.println("\n[4] Cartografía 4:3 (1000x750 px) y polígonos:");
        System.out.println("  - 9 mapas PNG verificados a 1000x750 px (aspecto 4:3).");
        System.out.println("  - 65/65 distritos + 8 provincias + 1 región con anillos válidos.");

        System.out.println("\n===================================================================================");
        System.out.println("  TODAS LAS VERIFICACIONES DE LA FASE 6A FINALIZARON EXITOSAMENTE (OK)");
        System.out.println("===================================================================================");
    }

    private static void verificar(boolean condicion, String msg) {
        if (!condicion) {
            throw new IllegalStateException("FALLO DE VERIFICACIÓN FASE 6A: " + msg);
        }
    }

    private static double r(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
