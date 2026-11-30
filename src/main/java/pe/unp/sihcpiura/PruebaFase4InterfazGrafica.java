package pe.unp.sihcpiura;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.swing.SwingUtilities;

import pe.unp.sihcpiura.datos.CatalogoEscenariosReales;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.modelo.EscenarioSimulacion;
import pe.unp.sihcpiura.modelo.EstacionAnual;
import pe.unp.sihcpiura.modelo.NivelSeveridad;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;
import pe.unp.sihcpiura.motor.ControladorSimulacionPiura;
import pe.unp.sihcpiura.motor.ParametrosSimulacion;
import pe.unp.sihcpiura.vista.EscuchaSeleccionTerritorio;
import pe.unp.sihcpiura.vista.PanelEscenaImpactoLocal3D;
import pe.unp.sihcpiura.vista.PanelExploradorSatelitalPiura;
import pe.unp.sihcpiura.vista.PanelMapaTopografico3D;
import pe.unp.sihcpiura.vista.TemaVisualSIHC;
import pe.unp.sihcpiura.vista.VentanaPrincipalSIHC;

/**
 * Banco de pruebas de renderizado fuera de pantalla (offscreen {@link BufferedImage})
 * para verificar la Fase 4 y Fase 6C de SIHC-PIURA: comprueba el explorador satelital 4:3
 * (Nivel 1 Regional Piura, Nivel 2 Provincial Paita/Huancabamba/Piura/Sullana y Nivel 3 Escena 3D
 * Urbana y Quebrada + Cilindro 1K–1M L en rango 15 min–12 h) y la ventana principal de 3 columnas.
 *
 * @author RJp
 */
public class PruebaFase4InterfazGrafica {

    /**
     * Punto de entrada de la verificación gráfica fuera de pantalla.
     *
     * @param args argumentos de línea de comandos (no utilizados).
     */
    public static void main(String[] args) {
        final Throwable[] fallo = {null};
        try {
            SwingUtilities.invokeAndWait(new Runnable() {
                @Override
                public void run() {
                    try {
                        ejecutarVerificacionEnEdt();
                    } catch (Throwable ex) {
                        fallo[0] = ex;
                    }
                }
            });
        } catch (Throwable ex) {
            throw new IllegalStateException("Error ejecutando PruebaFase4InterfazGrafica en EDT: " + ex.getMessage(), ex);
        }
        if (fallo[0] != null) {
            if (fallo[0] instanceof RuntimeException) {
                throw (RuntimeException) fallo[0];
            }
            throw new IllegalStateException("Fallo en PruebaFase4InterfazGrafica: " + fallo[0].getMessage(), fallo[0]);
        }
        System.exit(0);
    }

    private static void ejecutarVerificacionEnEdt() {
        System.out.println("===================================================================================");
        System.out.println("  SIHC-PIURA | VERIFICACIÓN UI FASE 4/6C: EXPLORADOR 4:3 Y ESCENA 3D (15m-12h)");
        System.out.println("===================================================================================");

        ControladorSimulacionPiura controlador = new ControladorSimulacionPiura();
        controlador.inicializarSistemaCompleto();

        final NodoArbolTerritorial[] ultimoSeleccionado = {null};
        EscuchaSeleccionTerritorio escucha = new EscuchaSeleccionTerritorio() {
            @Override
            public void alSeleccionarNodo(NodoArbolTerritorial nodo) {
                ultimoSeleccionado[0] = nodo;
            }
        };

        PanelExploradorSatelitalPiura explorador = new PanelExploradorSatelitalPiura(controlador, escucha);
        PanelMapaTopografico3D panel3DAuxiliar = new PanelMapaTopografico3D(controlador, escucha);
        PanelEscenaImpactoLocal3D panelEscena = explorador.getPanelEscenaLocal3D();

        int totalRenders = 0;

        try {
            // 1. Verificar Modo Clima de Hoy (0.0 mm en vivo -> Paita urbano seco)
            RegistroHidroClimatico telemetriaSeca = new RegistroHidroClimatico();
            telemetriaSeca.setMes(11);
            telemetriaSeca.setDia(29);
            telemetriaSeca.setEstacion(EstacionAnual.PRIMAVERA);
            telemetriaSeca.setPrecipitacionPluvialMm(0.0);
            telemetriaSeca.setTemperaturaAireC(24.2);
            telemetriaSeca.setHumedadRelativa(68.0);
            telemetriaSeca.setTemperaturaSuperficialMarTSM(21.8);
            telemetriaSeca.setAnomaliaTSM(0.0);
            telemetriaSeca.setEnergiaConvectivaCAPE(180.0);
            telemetriaSeca.setConvergenciaVientoMs(2.0);
            telemetriaSeca.setLatitudZCIT(2.2);
            telemetriaSeca.setSaturacionAntecedenteSueloAPI(22.0);

            controlador.ejecutarSimulacion(ParametrosSimulacion.paraTiempoRealEnVivo("Paita", telemetriaSeca, 46.0));
            explorador.actualizarDatos();

            NodoArbolTerritorial paitaProv = controlador.getTablaHashNodos().buscar("200500");
            NodoArbolTerritorial paitaDist = controlador.getTablaHashNodos().buscar("200501");
            NodoArbolTerritorial huancabambaProv = controlador.getTablaHashNodos().buscar("200300");
            NodoArbolTerritorial canchaqueDist = controlador.getTablaHashNodos().buscar("200302");
            verificar(paitaProv != null && paitaDist != null && huancabambaProv != null && canchaqueDist != null,
                    "Faltan nodos territoriales clave para la prueba UI.");

            explorador.mostrarNivelRegional();
            verificarRenderNoVacio(explorador, 800, 600, "Nivel 1 Regional 4:3 (Clima Actual)");
            explorador.entrarProvincia(paitaProv);
            verificarRenderNoVacio(explorador, 800, 600, "Nivel 2 Provincial Paita 4:3");
            explorador.entrarDistrito3D(paitaDist);
            verificarRenderNoVacio(explorador, 800, 600, "Nivel 3 Urbano Seco Paita 0.0 mm");
            totalRenders += 3;
            System.out.println("  [OK] Modo Clima de Hoy (0.0 mm) verificado en Niveles 1, 2 y 3 (Paita).");

            // 2. Verificar escenarios ENFEN en Niveles 1-3 y duraciones 15m..12h
            EscenarioSimulacion[] presets = CatalogoEscenariosReales.obtenerEscenariosPredefinidos();
            ParametrosSimulacion[] escenariosPrueba = {
                ParametrosSimulacion.desdeEscenarioPorMes(presets[2], 3, 82.0),
                ParametrosSimulacion.desdeEscenarioPorEstacion(presets[3], EstacionAnual.VERANO, 72.0),
                ParametrosSimulacion.desdeEscenarioPorEstacion(presets[4], EstacionAnual.PRIMAVERA, 28.0)
            };
            double[] duracionesHoras = {0.25, 0.75, 2.0, 6.0, 12.0};

            for (int e = 0; e < escenariosPrueba.length; e++) {
                controlador.ejecutarSimulacion(escenariosPrueba[e]);
                explorador.actualizarDatos();

                explorador.mostrarNivelRegional();
                verificarRenderNoVacio(explorador, 800, 600, "Nivel 1 Regional 4:3");
                explorador.entrarProvincia(huancabambaProv);
                verificarRenderNoVacio(explorador, 800, 600, "Nivel 2 Huancabamba 4:3");
                explorador.entrarDistrito3D(canchaqueDist);
                verificarRenderNoVacio(explorador, 800, 600, "Nivel 3 Quebrada Canchaque");
                totalRenders += 3;

                for (int v = 0; v < duracionesHoras.length; v++) {
                    explorador.entrarDistrito3D(paitaDist);
                    explorador.setHorasProyeccion(duracionesHoras[v]);
                    verificarRenderNoVacio(panelEscena, 800, 560, "Escena3D Paita " + duracionesHoras[v] + "h");
                    totalRenders++;
                }
                System.out.println("  [OK] Escenario '" + escenariosPrueba[e].getNombreEscenario()
                        + "' renderizado en Niveles 1–3 y 5 duraciones (15m–12h).");
            }

            // Verificar compatibilidad del panel auxiliar de topografía 3D sin errores
            panel3DAuxiliar.actualizarDatos();
            verificarRenderNoVacio(panel3DAuxiliar, 800, 600, "PanelMapaTopografico3D");
            totalRenders++;

            // 3. Verificar VentanaPrincipalSIHC de 3 columnas limpias
            VentanaPrincipalSIHC ventana = new VentanaPrincipalSIHC(new ControladorSimulacionPiura());
            try {
                verificar(ventana.isModoEnVivoActivo(), "La ventana debe iniciar en Modo Clima de Hoy (En Vivo).");
                verificar(ventana.getExploradorSatelital().getNivelActual() == PanelExploradorSatelitalPiura.NIVEL_REGIONAL,
                        "La ventana debe iniciar en Nivel 1 (Mapa Satelital de Piura).");
                ventana.setSize(1480, 880);
                ventana.validate();
                forzarLayoutRecursivo(ventana.getContentPane());
                BufferedImage imgVentana = new BufferedImage(1480, 880, BufferedImage.TYPE_INT_ARGB);
                Graphics2D gVent = imgVentana.createGraphics();
                ventana.getContentPane().paint(gVent);
                gVent.dispose();
                totalRenders++;
                System.out.println("  [OK] VentanaPrincipalSIHC (3 columnas limpias) renderizada sin errores.");
            } finally {
                ventana.detenerAnimaciones();
                ventana.dispose();
            }

            // 4. Probar formateadores propios en TemaVisualSIHC
            verificar(TemaVisualSIHC.formatearDecimal(29.156, 2).equals("29.16"), "Fallo formatearDecimal(29.156, 2)");
            verificar(TemaVisualSIHC.formatearDecimal(-0.0001, 1).equals("0.0"), "Fallo formatearDecimal(-0.0001, 1)");
            verificar(TemaVisualSIHC.formatearEntero(2025700).equals("2,025,700"), "Fallo formatearEntero(2025700)");
            verificar(NivelSeveridad.VERDE_NORMAL.getNivelNumerico() == 1, "Nivel severidad normal inesperado.");

            // 5. Probar modo headless oficial del lanzador principal
            AplicacionSIHCPiura.main(new String[]{"--verificar-ui"});

            System.out.println("\n  Total de renderizados offscreen verificados: " + totalRenders + " (0 excepciones)");
            System.out.println("===================================================================================");
            System.out.println("  TODAS LAS VERIFICACIONES UI FASE 4/6C FINALIZARON EXITOSAMENTE (OK)");
            System.out.println("===================================================================================");
        } finally {
            explorador.detenerAnimaciones();
            panel3DAuxiliar.detenerAnimacion();
        }
    }

    private static void verificarRenderNoVacio(Container panel, int ancho, int alto, String nombrePanel) {
        panel.setSize(ancho, alto);
        forzarLayoutRecursivo(panel);
        BufferedImage imagen = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = imagen.createGraphics();
        panel.paint(g2);
        g2.dispose();

        int primerPixel = imagen.getRGB(10, 10);
        boolean hayVariacion = false;
        for (int y = 20; y < alto - 20 && !hayVariacion; y += 28) {
            for (int x = 20; x < ancho - 20; x += 36) {
                if (imagen.getRGB(x, y) != primerPixel) {
                    hayVariacion = true;
                    break;
                }
            }
        }
        verificar(hayVariacion, "El panel " + nombrePanel + " produjo una imagen sin contenido visual.");
    }

    private static void forzarLayoutRecursivo(Container contenedor) {
        contenedor.doLayout();
        Component[] hijos = contenedor.getComponents();
        for (int i = 0; i < hijos.length; i++) {
            if (hijos[i] instanceof Container) {
                forzarLayoutRecursivo((Container) hijos[i]);
            }
        }
    }

    private static void verificar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new IllegalStateException("FALLO DE VERIFICACIÓN UI FASE 4/6B: " + mensaje);
        }
    }
}
