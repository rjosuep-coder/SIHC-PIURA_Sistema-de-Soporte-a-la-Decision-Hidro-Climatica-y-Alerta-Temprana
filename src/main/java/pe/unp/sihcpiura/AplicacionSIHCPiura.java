package pe.unp.sihcpiura;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.swing.SwingUtilities;

import pe.unp.sihcpiura.datos.CartografiaSatelitalPiura;
import pe.unp.sihcpiura.datos.CatalogoEscenariosReales;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.modelo.EscenarioSimulacion;
import pe.unp.sihcpiura.motor.ControladorSimulacionPiura;
import pe.unp.sihcpiura.motor.ParametrosSimulacion;
import pe.unp.sihcpiura.vista.EscuchaSeleccionTerritorio;
import pe.unp.sihcpiura.vista.PanelExploradorSatelitalPiura;
import pe.unp.sihcpiura.vista.TemaVisualSIHC;
import pe.unp.sihcpiura.vista.VentanaPrincipalSIHC;

/**
 * Punto de entrada principal de la aplicación de escritorio **SIHC-PIURA**
 * (Centro de Monitoreo Pluvial, Cuencas y Alerta Temprana para la Región Piura).
 * Soporta ejecución gráfica interactiva en Swing y modo de verificación headless mediante
 * {@code --prueba-headless} o {@code --verificar-ui}.
 *
 * @author RJp
 */
public final class AplicacionSIHCPiura {

    private AplicacionSIHCPiura() {
    }

    /**
     * Inicia la aplicación de escritorio SIHC-PIURA o ejecuta la verificación headless de paneles.
     *
     * @param args argumentos opcionales ({@code --prueba-headless} o {@code --verificar-ui}).
     */
    public static void main(String[] args) {
        boolean modoHeadless = false;
        if (args != null) {
            for (int i = 0; i < args.length; i++) {
                if ("--prueba-headless".equalsIgnoreCase(args[i])
                        || "--verificar-ui".equalsIgnoreCase(args[i])) {
                    modoHeadless = true;
                    break;
                }
            }
        }

        if (modoHeadless) {
            ejecutarVerificacionHeadless();
            return;
        }

        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                TemaVisualSIHC.configurarLookAndFeelOscuro();
                ControladorSimulacionPiura controlador = new ControladorSimulacionPiura();
                controlador.inicializarSistemaCompleto();
                VentanaPrincipalSIHC ventana = new VentanaPrincipalSIHC(controlador);
                ventana.setVisible(true);
                ventana.sincronizarTelemetriaEnVivoSilenciosa();
            }
        });
    }

    private static void ejecutarVerificacionHeadless() {
        CartografiaSatelitalPiura cartografia = new CartografiaSatelitalPiura();
        int poligonos = cartografia.contarPoligonosCargados();
        int mapas = cartografia.contarImagenesCargadas();
        if (poligonos != 74 || mapas != 9) {
            throw new IllegalStateException("Recursos cartográficos incompletos desde classpath/JAR: polígonos="
                    + poligonos + ", mapas=" + mapas);
        }
        try (InputStream flujoIcono = AplicacionSIHCPiura.class.getResourceAsStream("/icono_sihc.png")) {
            if (flujoIcono == null) {
                throw new IllegalStateException("No se encontró /icono_sihc.png dentro del classpath/JAR.");
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Error verificando /icono_sihc.png: " + ex.getMessage(), ex);
        }

        ControladorSimulacionPiura controlador = new ControladorSimulacionPiura();
        controlador.inicializarSistemaCompleto();

        EscenarioSimulacion[] presets = CatalogoEscenariosReales.obtenerEscenariosPredefinidos();
        ParametrosSimulacion params = ParametrosSimulacion.desdeEscenarioPorMes(presets[2], 3, 82.0);
        params.configurarPorFechaExacta(18, 3);
        controlador.ejecutarSimulacion(params);

        EscuchaSeleccionTerritorio escucha = new EscuchaSeleccionTerritorio() {
            @Override
            public void alSeleccionarNodo(NodoArbolTerritorial nodo) {
                // Sin acción requerida en verificación headless
            }
        };

        PanelExploradorSatelitalPiura explorador = new PanelExploradorSatelitalPiura(controlador, escucha);

        NodoArbolTerritorial piuraProv = controlador.getTablaHashNodos().buscar("200100");
        NodoArbolTerritorial canchaque = controlador.getTablaHashNodos().buscar("200302");

        explorador.mostrarNivelRegional();
        renderizarOffscreen(explorador, 800, 600);

        explorador.entrarProvincia(piuraProv);
        renderizarOffscreen(explorador, 800, 600);

        NodoArbolTerritorial sullanaProv = controlador.getTablaHashNodos().buscar("200600");
        if (sullanaProv != null) {
            explorador.entrarProvincia(sullanaProv);
            renderizarOffscreen(explorador, 800, 600);
        }

        explorador.entrarDistrito3D(canchaque);
        explorador.setHorasProyeccion(0.25);
        renderizarOffscreen(explorador, 800, 600);
        explorador.setHorasProyeccion(2.0);
        renderizarOffscreen(explorador, 800, 600);
        explorador.setHorasProyeccion(12.0);
        renderizarOffscreen(explorador, 800, 600);

        explorador.detenerAnimaciones();
        System.out.println("SIHC-PIURA [Verificación UI Headless OK]: " + poligonos + " polígonos, "
                + mapas + " mapas 4:3, icono classpath y Escena 3D (15m-12h) verificados.");
    }

    private static void renderizarOffscreen(Container contenedor, int ancho, int alto) {
        contenedor.setSize(ancho, alto);
        forzarLayoutRecursivo(contenedor);
        BufferedImage img = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        contenedor.paint(g2);
        g2.dispose();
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
}
