package pe.unp.sihcpiura.vista;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Polygon;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import pe.unp.sihcpiura.datos.CartografiaSatelitalPiura;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.modelo.AlertaEmergencia;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.NivelJerarquia;
import pe.unp.sihcpiura.modelo.NivelSeveridad;
import pe.unp.sihcpiura.motor.BalanceHidrologicoCuenca;
import pe.unp.sihcpiura.motor.ControladorSimulacionPiura;
import pe.unp.sihcpiura.motor.ParametrosSimulacion;

/**
 * Visor topográfico 3D satelital de la Región Piura con malla DEM de alta resolución
 * ({@code 72 x 58}) texturizada mediante muestreo RGB directo de {@code satelital_region_piura.png}
 * e iluminación direccional 3D sobre relieve real, con alternancia limpia entre vista de
 * 8 Provincias o 65 Distritos y doble clic para abrir la escena local 3D.
 *
 * @author RJp
 */
public final class PanelMapaTopografico3D extends JPanel {

    private static final long serialVersionUID = 1L;

    // Límites geográficos de Piura
    private static final double LON_MIN = -81.45;
    private static final double LON_MAX = -79.16;
    private static final double LAT_SUR = -6.40;
    private static final double LAT_NORTE = -4.02;

    // Malla topográfica 3D de alta resolución
    private static final int MALLA_X = 72;
    private static final int MALLA_Z = 58;
    private static final int CANTIDAD_GOTAS = 90;

    private final transient ControladorSimulacionPiura controlador;
    private final transient EscuchaSeleccionTerritorio escuchaSeleccion;
    private transient EscuchaSeleccionTerritorio escuchaDobleClic;
    private final transient CartografiaSatelitalPiura cartografia;

    private transient NodoArbolTerritorial nodoSeleccionado;
    private transient NodoArbolTerritorial nodoHover;
    private transient NodoArbolTerritorial[] provinciasCache;
    private transient NodoArbolTerritorial[] distritosCache;
    private boolean modoDistritosDetallado = false; // Inicia en 8 Provincias (Limpio)

    // Geometría de terreno precalculada y textura satelital Esri con sombreado direccional
    private final double[][] mallaAltitudNorm;
    private final boolean[][] mallaEsOceano;
    private final boolean[][] mallaDentroPiura;
    private final Color[][] mallaColorSombreado;

    // Partículas deterministas de lluvia 3D
    private final double[] gotaX;
    private final double[] gotaY;
    private final double[] gotaZ;
    private final double[] gotaVel;

    // Estado de cámara 3D interactiva
    private double yawRadianes = -0.58;
    private double pitchRadianes = 0.56;
    private double zoomEscala = 1.05;
    private double panX = 0.0;
    private double panY = 10.0;

    private transient Point ultimoArrastre;
    private boolean arrastrePan;

    // Caché de hit-testing 2D de marcadores activos (8 provincias o 65 distritos)
    private transient double[] colPantallaX;
    private transient double[] colPantallaYBase;
    private transient double[] colPantallaYTope;

    private final Timer temporizadorAnimacion;
    private boolean animacionActiva = true;
    private double fasePulso = 0.0;

    private final LienzoTopografico3D lienzo3D;
    private final JLabel etiquetaTituloBarra;
    private final JButton botonModoVista;
    private final JButton botonPausaAnimacion;
    private final JButton botonRestablecerCamara;

    /**
     * Crea el visor topográfico 3D conectado al controlador central de simulación.
     *
     * @param controlador controlador de simulación de SIHC-PIURA.
     * @param escuchaSeleccion receptor de eventos al hacer clic sobre un territorio.
     */
    public PanelMapaTopografico3D(
            ControladorSimulacionPiura controlador,
            EscuchaSeleccionTerritorio escuchaSeleccion) {
        this(controlador, escuchaSeleccion, new CartografiaSatelitalPiura());
    }

    /**
     * Crea el visor topográfico 3D compartiendo una instancia cargada de {@link CartografiaSatelitalPiura}.
     *
     * @param controlador controlador de simulación de SIHC-PIURA.
     * @param escuchaSeleccion receptor de eventos al hacer clic sobre un territorio.
     * @param cartografia cargador de mapas satelitales y polígonos INEI.
     */
    public PanelMapaTopografico3D(
            ControladorSimulacionPiura controlador,
            EscuchaSeleccionTerritorio escuchaSeleccion,
            CartografiaSatelitalPiura cartografia) {
        this.controlador = controlador;
        this.escuchaSeleccion = escuchaSeleccion;
        this.cartografia = (cartografia != null) ? cartografia : new CartografiaSatelitalPiura();

        this.mallaAltitudNorm = new double[MALLA_X + 1][MALLA_Z + 1];
        this.mallaEsOceano = new boolean[MALLA_X + 1][MALLA_Z + 1];
        this.mallaDentroPiura = new boolean[MALLA_X + 1][MALLA_Z + 1];
        this.mallaColorSombreado = new Color[MALLA_X][MALLA_Z];
        this.gotaX = new double[CANTIDAD_GOTAS];
        this.gotaY = new double[CANTIDAD_GOTAS];
        this.gotaZ = new double[CANTIDAD_GOTAS];
        this.gotaVel = new double[CANTIDAD_GOTAS];

        setBackground(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
        setOpaque(true);
        setLayout(new BorderLayout(0, 0));

        // Sub-barra superior fija (NORTH) — sin botones duplicados de retorno
        JPanel barraSuperior = new JPanel(new BorderLayout(10, 0));
        barraSuperior.setBackground(TemaVisualSIHC.FONDO_TARJETA);
        barraSuperior.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, TemaVisualSIHC.BORDE_SUTIL),
                BorderFactory.createEmptyBorder(5, 12, 5, 12)));

        this.etiquetaTituloBarra = new JLabel("Modelo Digital 3D Satelital — Vista por 8 Provincias");
        this.etiquetaTituloBarra.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        this.etiquetaTituloBarra.setForeground(TemaVisualSIHC.TEXTO_SECUNDARIO);
        barraSuperior.add(etiquetaTituloBarra, BorderLayout.WEST);

        JPanel derBarra = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        derBarra.setOpaque(false);

        this.botonModoVista = new JButton("Modo: 8 Provincias (Limpio)");
        TemaVisualSIHC.estilizarBoton(botonModoVista, TemaVisualSIHC.INDIGO_ACENTO);
        botonModoVista.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                setModoDistritosDetallado(!modoDistritosDetallado);
            }
        });

        this.botonPausaAnimacion = new JButton("Pausar Lluvia 3D");
        TemaVisualSIHC.estilizarBoton(botonPausaAnimacion, TemaVisualSIHC.FONDO_TARJETA_ELEVADA);
        botonPausaAnimacion.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                alternarAnimacion();
            }
        });

        this.botonRestablecerCamara = new JButton("Restablecer Cámara 3D");
        TemaVisualSIHC.estilizarBoton(botonRestablecerCamara, TemaVisualSIHC.FONDO_PANEL);
        botonRestablecerCamara.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                restablecerCamara();
            }
        });

        derBarra.add(botonModoVista);
        derBarra.add(botonPausaAnimacion);
        derBarra.add(botonRestablecerCamara);
        barraSuperior.add(derBarra, BorderLayout.EAST);

        add(barraSuperior, BorderLayout.NORTH);

        this.lienzo3D = new LienzoTopografico3D();
        add(lienzo3D, BorderLayout.CENTER);

        // Pie fijo (SOUTH)
        JPanel barraInferior = new JPanel(new BorderLayout(12, 0));
        barraInferior.setBackground(TemaVisualSIHC.FONDO_TARJETA);
        barraInferior.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, TemaVisualSIHC.BORDE_SUTIL),
                BorderFactory.createEmptyBorder(5, 12, 5, 12)));

        JLabel leyendaHtml = new JLabel(
                "<html><span style='color:#22C55E'>● Normal</span>&nbsp;&nbsp;"
                + "<span style='color:#EAB308'>● Precaución</span>&nbsp;&nbsp;"
                + "<span style='color:#F97316'>● Peligro</span>&nbsp;&nbsp;"
                + "<span style='color:#EF4444'>● Emergencia</span>&nbsp;&nbsp;"
                + "<span style='color:#38BDF8'>━ Ríos Chira / Piura</span></html>");
        leyendaHtml.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        barraInferior.add(leyendaHtml, BorderLayout.WEST);

        JLabel pistaRaton = new JLabel(
                "Arrastre izq.: Rotar 3D  |  Der./Shift: Desplazar  |  Rueda: Zoom  |  Doble clic: Abrir vista");
        pistaRaton.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        pistaRaton.setForeground(TemaVisualSIHC.TEXTO_ATENUADO);
        barraInferior.add(pistaRaton, BorderLayout.EAST);

        add(barraInferior, BorderLayout.SOUTH);

        inicializarGotasLluvia();
        actualizarDatos();
        construirMallaTerreno();
        registrarEventosRaton();

        this.temporizadorAnimacion = new Timer(40, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                avanzarFotograma();
            }
        });
        this.temporizadorAnimacion.start();
    }

    /**
     * Registra un receptor para doble clic sobre marcadores 3D (p. ej. abrir Escena Local 3D).
     *
     * @param escucha receptor de doble clic.
     */
    public void setEscuchaDobleClic(EscuchaSeleccionTerritorio escucha) {
        this.escuchaDobleClic = escucha;
    }

    /**
     * Alterna entre el modo limpio (8 provincias) y el modo detallado (65 distritos).
     *
     * @param detallado {@code true} para mostrar los 65 distritos; {@code false} para 8 provincias.
     */
    public void setModoDistritosDetallado(boolean detallado) {
        this.modoDistritosDetallado = detallado;
        this.nodoHover = null;
        this.botonModoVista.setText(detallado
                ? "Modo: 65 Distritos (Detallado)"
                : "Modo: 8 Provincias (Limpio)");
        actualizarDatos();
    }

    /**
     * Indica si está activo el modo detallado de 65 distritos.
     *
     * @return {@code true} si muestra 65 distritos.
     */
    public boolean isModoDistritosDetallado() {
        return modoDistritosDetallado;
    }

    /**
     * Sincroniza cachés de provincias y distritos desde el árbol territorial y repinta el relieve.
     */
    public void actualizarDatos() {
        if (controlador != null && controlador.getArbolTerritorial() != null) {
            this.provinciasCache = controlador.getArbolTerritorial().obtenerNodosPorNivel(NivelJerarquia.PROVINCIA);
            this.distritosCache = controlador.getArbolTerritorial().obtenerNodosPorNivel(NivelJerarquia.DISTRITO);
            NodoArbolTerritorial[] activos = obtenerMarcadoresActivos();
            int n = activos.length;
            this.colPantallaX = new double[n];
            this.colPantallaYBase = new double[n];
            this.colPantallaYTope = new double[n];
        } else {
            this.provinciasCache = new NodoArbolTerritorial[0];
            this.distritosCache = new NodoArbolTerritorial[0];
            this.colPantallaX = new double[0];
            this.colPantallaYBase = new double[0];
            this.colPantallaYTope = new double[0];
        }
        ParametrosSimulacion params = (controlador != null) ? controlador.getParametrosActuales() : null;
        String modoTxt = modoDistritosDetallado ? "65 Distritos" : "8 Provincias";
        if (params != null) {
            etiquetaTituloBarra.setText("Relieve 3D (" + modoTxt + ")  ·  "
                    + params.obtenerDescripcionTemporal()
                    + "  ·  TSM " + TemaVisualSIHC.formatearDecimal(params.getTsmCostaC(), 1) + " °C");
        } else {
            etiquetaTituloBarra.setText("Modelo Digital 3D Satelital — Vista por " + modoTxt);
        }
        lienzo3D.repaint();
    }

    /**
     * Resalta un nodo específico en la escena 3D.
     *
     * @param nodo nodo territorial seleccionado.
     */
    public void seleccionarNodo(NodoArbolTerritorial nodo) {
        this.nodoSeleccionado = nodo;
        lienzo3D.repaint();
    }

    /**
     * Restaura los ángulos, zoom y desplazamiento predeterminados de la cámara isométrica.
     */
    public void restablecerCamara() {
        this.yawRadianes = -0.58;
        this.pitchRadianes = 0.56;
        this.zoomEscala = 1.05;
        this.panX = 0.0;
        this.panY = 10.0;
        lienzo3D.repaint();
    }

    /**
     * Detiene el temporizador de animación.
     */
    public void detenerAnimacion() {
        if (temporizadorAnimacion.isRunning()) {
            temporizadorAnimacion.stop();
        }
        animacionActiva = false;
        botonPausaAnimacion.setText("Reanudar Lluvia 3D");
    }

    /**
     * Inicia o reanuda la animación de lluvia y anillos de emergencia.
     */
    public void iniciarAnimacion() {
        if (!temporizadorAnimacion.isRunning()) {
            temporizadorAnimacion.start();
        }
        animacionActiva = true;
        botonPausaAnimacion.setText("Pausar Lluvia 3D");
    }

    private void alternarAnimacion() {
        if (animacionActiva) {
            detenerAnimacion();
        } else {
            iniciarAnimacion();
        }
    }

    private void avanzarFotograma() {
        if (!isShowing()) {
            return;
        }
        fasePulso += 0.16;
        if (fasePulso > Math.PI * 200.0) {
            fasePulso = 0.0;
        }
        for (int i = 0; i < CANTIDAD_GOTAS; i++) {
            gotaY[i] -= gotaVel[i];
            if (gotaY[i] < 0.0) {
                gotaY[i] = 1.65;
            }
        }
        lienzo3D.repaint();
    }

    private void inicializarGotasLluvia() {
        long semilla = 20260318L;
        for (int i = 0; i < CANTIDAD_GOTAS; i++) {
            semilla ^= (semilla << 13);
            semilla ^= (semilla >>> 7);
            semilla ^= (semilla << 17);
            double u1 = ((semilla & 0xFFFFL) / 65535.0) * 2.0 - 1.0;
            double u2 = (((semilla >>> 16) & 0xFFFFL) / 65535.0) * 1.65;
            double u3 = (((semilla >>> 32) & 0xFFFFL) / 65535.0) * 2.0 - 1.0;
            gotaX[i] = u1 * 1.05;
            gotaY[i] = u2;
            gotaZ[i] = u3 * 0.95;
            gotaVel[i] = 0.045 + ((i % 7) * 0.008);
        }
    }

    private NodoArbolTerritorial[] obtenerMarcadoresActivos() {
        if (modoDistritosDetallado) {
            return (distritosCache != null) ? distritosCache : new NodoArbolTerritorial[0];
        }
        return (provinciasCache != null) ? provinciasCache : new NodoArbolTerritorial[0];
    }

    private void construirMallaTerreno() {
        CartografiaSatelitalPiura.PoligonoTerritorial polRegion = cartografia.obtenerPoligono("200000");
        CartografiaSatelitalPiura.LimitesGeograficos limSat = cartografia.obtenerLimitesMapa("200000");
        Polygon[] mascaraPiura = null;
        if (polRegion != null) {
            CartografiaSatelitalPiura.LimitesGeograficos limMascara =
                    (limSat != null) ? limSat : polRegion.getLimites();
            mascaraPiura = CartografiaSatelitalPiura.construirPoligonosPantalla(
                    polRegion, limMascara, 1000, 750);
        }

        for (int ix = 0; ix <= MALLA_X; ix++) {
            double fx = (double) ix / MALLA_X;
            double lon = LON_MIN + fx * (LON_MAX - LON_MIN);
            for (int iz = 0; iz <= MALLA_Z; iz++) {
                double fz = (double) iz / MALLA_Z;
                double lat = LAT_NORTE - fz * (LAT_NORTE - LAT_SUR);

                boolean dentroPiura = false;
                if (mascaraPiura != null && limSat != null) {
                    int[] pxM = CartografiaSatelitalPiura.latLonAPixel(
                            lat, lon,
                            limSat.getMinLat(), limSat.getMaxLat(),
                            limSat.getMinLon(), limSat.getMaxLon(),
                            1000, 750);
                    dentroPiura = CartografiaSatelitalPiura.contienePunto(mascaraPiura, pxM[0], pxM[1]);
                } else {
                    dentroPiura = lon >= calcularLongitudCosta(lat);
                }
                mallaDentroPiura[ix][iz] = dentroPiura;

                double lonCosta = calcularLongitudCosta(lat);
                boolean esOceano = !dentroPiura && (lon < lonCosta + 0.14);
                if (esOceano) {
                    mallaEsOceano[ix][iz] = true;
                    mallaAltitudNorm[ix][iz] = 0.0;
                } else {
                    mallaEsOceano[ix][iz] = false;
                    double alt = interpolarAltitudTerreno(lon, lat);
                    mallaAltitudNorm[ix][iz] = dentroPiura ? alt : (alt * 0.22);
                }
            }
        }

        // Muestrear RGB de satelital_region_piura.png y combinar con sombreado direccional 3D
        BufferedImage imgSat = cartografia.obtenerImagenMapa("200000");
        double lx = -0.45;
        double ly = 0.78;
        double lz = -0.42;
        double lLen = Math.sqrt(lx * lx + ly * ly + lz * lz);
        lx /= lLen;
        ly /= lLen;
        lz /= lLen;

        double dxPaso = 2.0 / MALLA_X;
        double dzPaso = 1.75 / MALLA_Z;

        for (int ix = 0; ix < MALLA_X; ix++) {
            double lonC = LON_MIN + (((double) ix + 0.5) / MALLA_X) * (LON_MAX - LON_MIN);
            for (int iz = 0; iz < MALLA_Z; iz++) {
                double latC = LAT_NORTE - (((double) iz + 0.5) / MALLA_Z) * (LAT_NORTE - LAT_SUR);

                Color rgbSat;
                if (imgSat != null && limSat != null) {
                    int imgW = imgSat.getWidth();
                    int imgH = imgSat.getHeight();
                    int[] px = CartografiaSatelitalPiura.latLonAPixel(
                            latC, lonC,
                            limSat.getMinLat(), limSat.getMaxLat(),
                            limSat.getMinLon(), limSat.getMaxLon(),
                            imgW, imgH);
                    int sx = Math.max(0, Math.min(imgW - 1, px[0]));
                    int sy = Math.max(0, Math.min(imgH - 1, px[1]));
                    rgbSat = new Color(imgSat.getRGB(sx, sy));
                } else {
                    rgbSat = new Color(54, 72, 92);
                }

                // Normal de superficie por diferencias finitas para sombreado 3D realista
                double h00 = mallaAltitudNorm[ix][iz];
                double h10 = mallaAltitudNorm[ix + 1][iz];
                double h01 = mallaAltitudNorm[ix][iz + 1];
                double dhdx = (h10 - h00) / dxPaso;
                double dhdz = (h01 - h00) / dzPaso;

                double nx = -dhdx;
                double ny = 1.0;
                double nz = -dhdz;
                double nLen = Math.sqrt(nx * nx + ny * ny + nz * nz);
                double dot = Math.max(0.0, (nx * lx + ny * ly + nz * lz) / Math.max(1e-6, nLen));
                double shade = 0.68 + dot * 0.48;

                int r = (int) Math.max(0, Math.min(255, Math.round(rgbSat.getRed() * shade)));
                int g = (int) Math.max(0, Math.min(255, Math.round(rgbSat.getGreen() * shade)));
                int b = (int) Math.max(0, Math.min(255, Math.round(rgbSat.getBlue() * shade)));
                Color colorIluminado = new Color(r, g, b);

                boolean esPiura = mallaDentroPiura[ix][iz] || mallaDentroPiura[ix + 1][iz]
                        || mallaDentroPiura[ix][iz + 1] || mallaDentroPiura[ix + 1][iz + 1];
                boolean esMar = mallaEsOceano[ix][iz] && mallaEsOceano[ix + 1][iz];
                if (!esMar && !esPiura) {
                    colorIluminado = TemaVisualSIHC.interpolarColor(
                            colorIluminado, TemaVisualSIHC.FONDO_LIENZO_PROFUNDO, 0.70);
                }
                mallaColorSombreado[ix][iz] = colorIluminado;
            }
        }
    }

    private static double calcularLongitudCosta(double lat) {
        if (lat > -4.55) {
            return -81.27 + (lat + 4.55) * 0.42;
        }
        if (lat > -5.10) {
            return -81.27 + (-4.55 - lat) * 0.28;
        }
        return -81.11 + (-5.10 - lat) * 0.34;
    }

    private double interpolarAltitudTerreno(double lon, double lat) {
        if (distritosCache == null || distritosCache.length == 0) {
            double progresoEste = Math.max(0.0, (lon - (-80.8)) / (LON_MAX - (-80.8)));
            return Math.min(1.0, Math.pow(progresoEste, 1.4)) * 0.62;
        }
        double sumaPonderada = 0.0;
        double sumaPesos = 0.0;
        for (int i = 0; i < distritosCache.length; i++) {
            EntidadTerritorial d = distritosCache[i].getEntidad();
            double dLon = lon - d.getLongitud();
            double dLat = lat - d.getLatitud();
            double dist2 = dLon * dLon + dLat * dLat + 0.018;
            double peso = 1.0 / (dist2 * dist2);
            sumaPonderada += peso * (d.getAltitudMsnm() / 2800.0);
            sumaPesos += peso;
        }
        double alt = (sumaPesos > 0.0) ? (sumaPonderada / sumaPesos) : 0.0;
        return Math.max(0.008, Math.min(1.0, alt)) * 0.62;
    }

    private void registrarEventosRaton() {
        lienzo3D.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                ultimoArrastre = e.getPoint();
                arrastrePan = SwingUtilities.isRightMouseButton(e) || e.isShiftDown();
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    NodoArbolTerritorial detectado = detectarColumnaEnPunto(e.getX(), e.getY());
                    if (detectado != null) {
                        nodoSeleccionado = detectado;
                        if (escuchaSeleccion != null) {
                            escuchaSeleccion.alSeleccionarNodo(detectado);
                        }
                        if (e.getClickCount() >= 2 && escuchaDobleClic != null) {
                            escuchaDobleClic.alSeleccionarNodo(detectado);
                        }
                        lienzo3D.repaint();
                    }
                }
            }
        });

        lienzo3D.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (ultimoArrastre == null) {
                    ultimoArrastre = e.getPoint();
                    return;
                }
                int dx = e.getX() - ultimoArrastre.x;
                int dy = e.getY() - ultimoArrastre.y;
                if (arrastrePan) {
                    panX += dx;
                    panY += dy;
                } else {
                    yawRadianes += dx * 0.0085;
                    pitchRadianes = Math.max(0.22, Math.min(1.22, pitchRadianes + dy * 0.0075));
                }
                ultimoArrastre = e.getPoint();
                lienzo3D.repaint();
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                NodoArbolTerritorial nuevoHover = detectarColumnaEnPunto(e.getX(), e.getY());
                if (nuevoHover != nodoHover) {
                    nodoHover = nuevoHover;
                    lienzo3D.repaint();
                }
            }
        });

        lienzo3D.addMouseWheelListener(new MouseWheelListener() {
            @Override
            public void mouseWheelMoved(MouseWheelEvent e) {
                double factor = (e.getWheelRotation() < 0) ? 1.10 : 0.90;
                zoomEscala = Math.max(0.55, Math.min(2.35, zoomEscala * factor));
                lienzo3D.repaint();
            }
        });
    }

    private NodoArbolTerritorial detectarColumnaEnPunto(int mx, int my) {
        NodoArbolTerritorial[] activos = obtenerMarcadoresActivos();
        if (activos.length == 0 || colPantallaX == null) {
            return null;
        }
        int limite = Math.min(activos.length, colPantallaX.length);
        NodoArbolTerritorial mejor = null;
        double mejorDist = modoDistritosDetallado ? 18.0 : 28.0;
        for (int i = 0; i < limite; i++) {
            double x = colPantallaX[i];
            double yMin = Math.min(colPantallaYTope[i], colPantallaYBase[i]) - 14.0;
            double yMax = Math.max(colPantallaYTope[i], colPantallaYBase[i]) + 14.0;
            if (my >= yMin && my <= yMax) {
                double dx = Math.abs(mx - x);
                if (dx < mejorDist) {
                    mejorDist = dx;
                    mejor = activos[i];
                }
            }
        }
        return mejor;
    }

    private final class LienzoTopografico3D extends JPanel {

        private static final long serialVersionUID = 1L;

        private LienzoTopografico3D() {
            setBackground(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
            setOpaque(true);
            setPreferredSize(new Dimension(680, 460));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            TemaVisualSIHC.activarAntialiasing(g2);

            int w = Math.max(300, getWidth());
            int h = Math.max(240, getHeight());

            g2.setColor(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
            g2.fillRect(0, 0, w, h);

            dibujarMallaTerreno3D(g2, w, h);
            dibujarContornosINEI3D(g2, w, h);
            dibujarRiosBrillantes3D(g2, w, h);
            dibujarMarcadores3D(g2, w, h);
            dibujarLluviaAnimada3D(g2, w, h);
            dibujarBrujulaCompacta(g2, w);

            if (nodoHover != null) {
                dibujarTarjetaHover(g2, w, h);
            }
            g2.dispose();
        }
    }

    private void dibujarMallaTerreno3D(Graphics2D g2, int w, int h) {
        int totalCeldas = MALLA_X * MALLA_Z;
        int[] indiceX = new int[totalCeldas];
        int[] indiceZ = new int[totalCeldas];
        double[] profundidad = new double[totalCeldas];

        int k = 0;
        for (int ix = 0; ix < MALLA_X; ix++) {
            for (int iz = 0; iz < MALLA_Z; iz++) {
                double xCentro = normX(((double) ix + 0.5) / MALLA_X);
                double zCentro = normZ(((double) iz + 0.5) / MALLA_Z);
                double yCentro = 0.25 * (mallaAltitudNorm[ix][iz] + mallaAltitudNorm[ix + 1][iz]
                        + mallaAltitudNorm[ix][iz + 1] + mallaAltitudNorm[ix + 1][iz + 1]);
                indiceX[k] = ix;
                indiceZ[k] = iz;
                profundidad[k] = calcularProfundidadCamara(xCentro, yCentro, zCentro);
                k++;
            }
        }

        ordenarPorProfundidadDesc(profundidad, indiceX, indiceZ);

        double tsm = (controlador != null && controlador.getParametrosActuales() != null)
                ? controlador.getParametrosActuales().getTsmCostaC()
                : 23.0;
        Color colorMarCalido = calcularColorOceano(tsm);

        double[] p1 = new double[2];
        double[] p2 = new double[2];
        double[] p3 = new double[2];
        double[] p4 = new double[2];

        for (int i = 0; i < totalCeldas; i++) {
            int ix = indiceX[i];
            int iz = indiceZ[i];

            proyectar(normX((double) ix / MALLA_X), mallaAltitudNorm[ix][iz], normZ((double) iz / MALLA_Z), w, h, p1);
            proyectar(normX((double) (ix + 1) / MALLA_X), mallaAltitudNorm[ix + 1][iz], normZ((double) iz / MALLA_Z), w, h, p2);
            proyectar(normX((double) (ix + 1) / MALLA_X), mallaAltitudNorm[ix + 1][iz + 1], normZ((double) (iz + 1) / MALLA_Z), w, h, p3);
            proyectar(normX((double) ix / MALLA_X), mallaAltitudNorm[ix][iz + 1], normZ((double) (iz + 1) / MALLA_Z), w, h, p4);

            Polygon quad = new Polygon();
            quad.addPoint((int) Math.round(p1[0]), (int) Math.round(p1[1]));
            quad.addPoint((int) Math.round(p2[0]), (int) Math.round(p2[1]));
            quad.addPoint((int) Math.round(p3[0]), (int) Math.round(p3[1]));
            quad.addPoint((int) Math.round(p4[0]), (int) Math.round(p4[1]));

            boolean esMar = mallaEsOceano[ix][iz] && mallaEsOceano[ix + 1][iz];
            Color cBase = mallaColorSombreado[ix][iz];
            Color colorFinal;
            if (esMar) {
                colorFinal = (tsm >= 26.5)
                        ? TemaVisualSIHC.interpolarColor(cBase, colorMarCalido, Math.min(0.62, (tsm - 26.0) / 4.5))
                        : cBase;
            } else {
                colorFinal = cBase;
            }
            g2.setColor(colorFinal);
            g2.fillPolygon(quad);
            // Borde del mismo tono para eliminar costuras sub-píxel sin crear grilla wireframe
            g2.drawPolygon(quad);
        }
    }

    private void dibujarContornosINEI3D(Graphics2D g2, int w, int h) {
        double[] pA = new double[2];
        double[] pB = new double[2];

        CartografiaSatelitalPiura.PoligonoTerritorial polRegion = cartografia.obtenerPoligono("200000");
        if (polRegion != null) {
            g2.setColor(new Color(56, 189, 248, 220));
            g2.setStroke(new BasicStroke(2.0f));
            for (int a = 0; a < polRegion.getCantidadAnillos(); a++) {
                double[] lats = polRegion.getAnillosLat()[a];
                double[] lons = polRegion.getAnillosLon()[a];
                for (int i = 0; i < lats.length - 1; i++) {
                    double x1 = lonAMundo(lons[i]);
                    double z1 = latAMundo(lats[i]);
                    double y1 = interpolarAltitudTerreno(lons[i], lats[i]) + 0.012;
                    double x2 = lonAMundo(lons[i + 1]);
                    double z2 = latAMundo(lats[i + 1]);
                    double y2 = interpolarAltitudTerreno(lons[i + 1], lats[i + 1]) + 0.012;
                    proyectar(x1, y1, z1, w, h, pA);
                    proyectar(x2, y2, z2, w, h, pB);
                    g2.draw(new Line2D.Double(pA[0], pA[1], pB[0], pB[1]));
                }
            }
        }

        g2.setColor(new Color(248, 250, 252, 165));
        g2.setStroke(new BasicStroke(1.2f));
        for (int p = 1; p <= 8; p++) {
            CartografiaSatelitalPiura.PoligonoTerritorial pol = cartografia.obtenerPoligono("200" + p + "00");
            if (pol == null) {
                continue;
            }
            for (int a = 0; a < pol.getCantidadAnillos(); a++) {
                double[] lats = pol.getAnillosLat()[a];
                double[] lons = pol.getAnillosLon()[a];
                for (int i = 0; i < lats.length - 1; i++) {
                    double x1 = lonAMundo(lons[i]);
                    double z1 = latAMundo(lats[i]);
                    double y1 = interpolarAltitudTerreno(lons[i], lats[i]) + 0.010;
                    double x2 = lonAMundo(lons[i + 1]);
                    double z2 = latAMundo(lats[i + 1]);
                    double y2 = interpolarAltitudTerreno(lons[i + 1], lats[i + 1]) + 0.010;
                    proyectar(x1, y1, z1, w, h, pA);
                    proyectar(x2, y2, z2, w, h, pB);
                    g2.draw(new Line2D.Double(pA[0], pA[1], pB[0], pB[1]));
                }
            }
        }
        g2.setStroke(new BasicStroke(1.0f));
    }

    private static Color calcularColorOceano(double tsm) {
        if (tsm <= 25.0) {
            return new Color(0x0C, 0x4A, 0x6E);
        }
        if (tsm <= 27.5) {
            double t = (tsm - 25.0) / 2.5;
            return TemaVisualSIHC.interpolarColor(new Color(0x0C, 0x4A, 0x6E), new Color(0xD9, 0x77, 0x06), t);
        }
        double t = Math.min(1.0, (tsm - 27.5) / 3.0);
        return TemaVisualSIHC.interpolarColor(new Color(0xD9, 0x77, 0x06), new Color(0xDC, 0x26, 0x26), t);
    }

    private void dibujarRiosBrillantes3D(Graphics2D g2, int w, int h) {
        BalanceHidrologicoCuenca bal = (controlador != null) ? controlador.getBalanceCuencas() : null;
        double caudalPiura = (bal != null) ? bal.getCaudalPuenteSanchezCerroM3s() : 60.0;
        double caudalChira = (bal != null) ? bal.getCaudalAliviaderoPoechosM3s() : 90.0;

        double[][] rioPiuraCoords = {
            {-79.60, -5.37}, {-79.96, -5.18}, {-80.16, -5.09}, {-80.34, -4.92},
            {-80.63, -5.19}, {-80.68, -5.27}, {-80.78, -5.45}, {-80.86, -5.56}
        };
        double[][] rioChiraCoords = {
            {-80.02, -4.51}, {-80.44, -4.64}, {-80.68, -4.90}, {-80.87, -4.85},
            {-81.02, -4.88}, {-81.10, -4.89}
        };

        dibujarTrazoRio3D(g2, w, h, rioPiuraCoords, caudalPiura, 2600.0);
        dibujarTrazoRio3D(g2, w, h, rioChiraCoords, caudalChira, 3200.0);
    }

    private void dibujarTrazoRio3D(
            Graphics2D g2,
            int w,
            int h,
            double[][] puntosGeo,
            double caudalM3s,
            double umbralCritico) {
        float grosor = (float) Math.max(1.8, Math.min(6.2, 1.8 + (caudalM3s / umbralCritico) * 4.0));
        int alfaGlow = (int) Math.max(55, Math.min(180, 55 + (caudalM3s / umbralCritico) * 120));

        double[] pA = new double[2];
        double[] pB = new double[2];
        for (int i = 0; i < puntosGeo.length - 1; i++) {
            double x1 = lonAMundo(puntosGeo[i][0]);
            double z1 = latAMundo(puntosGeo[i][1]);
            double y1 = interpolarAltitudTerreno(puntosGeo[i][0], puntosGeo[i][1]) + 0.015;

            double x2 = lonAMundo(puntosGeo[i + 1][0]);
            double z2 = latAMundo(puntosGeo[i + 1][1]);
            double y2 = interpolarAltitudTerreno(puntosGeo[i + 1][0], puntosGeo[i + 1][1]) + 0.015;

            proyectar(x1, y1, z1, w, h, pA);
            proyectar(x2, y2, z2, w, h, pB);

            g2.setStroke(new BasicStroke(grosor + 4.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.CIAN_TELEMETRIA, alfaGlow / 2));
            g2.draw(new Line2D.Double(pA[0], pA[1], pB[0], pB[1]));

            g2.setStroke(new BasicStroke(grosor, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
            g2.draw(new Line2D.Double(pA[0], pA[1], pB[0], pB[1]));
        }
        g2.setStroke(new BasicStroke(1.0f));
    }

    private void dibujarMarcadores3D(Graphics2D g2, int w, int h) {
        NodoArbolTerritorial[] activos = obtenerMarcadoresActivos();
        if (activos.length == 0) {
            return;
        }
        int n = activos.length;
        if (colPantallaX == null || colPantallaX.length != n) {
            colPantallaX = new double[n];
            colPantallaYBase = new double[n];
            colPantallaYTope = new double[n];
        }

        int[] orden = new int[n];
        double[] prof = new double[n];

        for (int i = 0; i < n; i++) {
            EntidadTerritorial d = activos[i].getEntidad();
            double x = lonAMundo(d.getLongitud());
            double z = latAMundo(d.getLatitud());
            double y = interpolarAltitudTerreno(d.getLongitud(), d.getLatitud());
            orden[i] = i;
            prof[i] = calcularProfundidadCamara(x, y, z);
        }

        for (int i = 1; i < n; i++) {
            double keyProf = prof[i];
            int keyIdx = orden[i];
            int j = i - 1;
            while (j >= 0 && prof[j] < keyProf) {
                prof[j + 1] = prof[j];
                orden[j + 1] = orden[j];
                j--;
            }
            prof[j + 1] = keyProf;
            orden[j + 1] = keyIdx;
        }

        double[] pBase = new double[2];
        double[] pTope = new double[2];
        Font fEtiqueta = new Font(Font.SANS_SERIF, Font.BOLD, 10);

        for (int k = 0; k < n; k++) {
            int idx = orden[k];
            NodoArbolTerritorial nodo = activos[idx];
            EntidadTerritorial d = nodo.getEntidad();

            double x = lonAMundo(d.getLongitud());
            double z = latAMundo(d.getLatitud());
            double yBase = interpolarAltitudTerreno(d.getLongitud(), d.getLatitud()) + 0.01;

            double lluvia = d.getEstadoActualSimulado().getPrecipitacionPluvialMm();
            double alturaLluvia = (lluvia < 0.2)
                    ? (modoDistritosDetallado ? 0.025 : 0.055)
                    : Math.max(0.05, Math.min(0.80, Math.sqrt(Math.max(0.0, lluvia)) * 0.038));

            proyectar(x, yBase, z, w, h, pBase);
            proyectar(x, yBase + alturaLluvia, z, w, h, pTope);

            colPantallaX[idx] = pTope[0];
            colPantallaYBase[idx] = pBase[1];
            colPantallaYTope[idx] = pTope[1];

            NivelSeveridad sev = d.getAlertaActiva().getSeveridad();
            Color colorSev = TemaVisualSIHC.colorPorSeveridad(sev);

            if (sev == NivelSeveridad.ROJO_EMERGENCIA_CRITICA) {
                double pulso = 0.5 + 0.5 * Math.sin(fasePulso + idx * 0.4);
                double radio = ((modoDistritosDetallado ? 8.0 : 12.0) + pulso * 12.0) * zoomEscala;
                int alfa = (int) (185 - pulso * 120);
                g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.COLOR_ROJO, alfa));
                g2.setStroke(new BasicStroke(2.0f));
                g2.draw(new Ellipse2D.Double(pBase[0] - radio, pBase[1] - radio * 0.45,
                        radio * 2.0, radio * 0.9));
            }

            double baseAncho = modoDistritosDetallado ? 7.0 : 12.0;
            double anchoCol = Math.max(5.0, baseAncho * zoomEscala);
            boolean esSeleccionado = (nodoSeleccionado == nodo) || (nodoHover == nodo);
            if (esSeleccionado) {
                anchoCol += 3.0;
            }

            int xIzq = (int) Math.round(pBase[0] - anchoCol * 0.5);
            int yTop = (int) Math.round(pTope[1]);
            int altoPx = Math.max(4, (int) Math.round(pBase[1] - pTope[1]));
            int anchoPx = (int) Math.round(anchoCol);

            g2.setColor(colorSev.darker());
            g2.fillRect(xIzq + anchoPx / 2, yTop, Math.max(2, anchoPx / 2), altoPx);

            g2.setColor(colorSev);
            g2.fillRect(xIzq, yTop, Math.max(2, anchoPx / 2 + 1), altoPx);

            g2.setColor(colorSev.brighter());
            g2.fillOval(xIzq, yTop - 3, anchoPx, 6);

            if (esSeleccionado) {
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(1.8f));
                g2.drawRect(xIzq - 1, yTop - 2, anchoPx + 2, altoPx + 3);
            }

            // En modo 8 Provincias (limpio), dibujar etiqueta clara sobre cada columna provincial
            if (!modoDistritosDetallado) {
                g2.setFont(fEtiqueta);
                String txt = d.getNombre() + " ("
                        + (lluvia < 0.2 ? "0 mm" : TemaVisualSIHC.formatearDecimal(lluvia, 0) + " mm") + ")";
                int tw = g2.getFontMetrics().stringWidth(txt);
                int px = (int) Math.round(pTope[0] - tw * 0.5) - 6;
                int py = yTop - 22;
                g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.FONDO_PANEL, 215));
                g2.fillRoundRect(px, py, tw + 12, 17, 6, 6);
                g2.setColor(TemaVisualSIHC.colorConAlfa(colorSev, 200));
                g2.drawRoundRect(px, py, tw + 12, 17, 6, 6);
                g2.setColor(TemaVisualSIHC.TEXTO_PRIMARIO);
                g2.drawString(txt, px + 6, py + 12);
            }
        }
        g2.setStroke(new BasicStroke(1.0f));
    }

    private void dibujarLluviaAnimada3D(Graphics2D g2, int w, int h) {
        double lluviaRegional = 0.0;
        if (controlador != null && controlador.getArbolTerritorial() != null) {
            lluviaRegional = controlador.getArbolTerritorial().getRaiz()
                    .getEntidad().getEstadoActualSimulado().getPrecipitacionPluvialMm();
        }
        if (lluviaRegional < 0.2) {
            return;
        }
        int gotasVisibles = (int) Math.min(CANTIDAD_GOTAS, Math.max(6, (lluviaRegional / 2.2)));

        g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.CIAN_TELEMETRIA, 130));
        g2.setStroke(new BasicStroke(1.1f));
        double[] p1 = new double[2];
        double[] p2 = new double[2];
        for (int i = 0; i < gotasVisibles; i++) {
            proyectar(gotaX[i], gotaY[i], gotaZ[i], w, h, p1);
            proyectar(gotaX[i], gotaY[i] - 0.09, gotaZ[i], w, h, p2);
            g2.draw(new Line2D.Double(p1[0], p1[1], p2[0], p2[1]));
        }
        g2.setStroke(new BasicStroke(1.0f));
    }

    private void dibujarBrujulaCompacta(Graphics2D g2, int w) {
        int cx = w - 42;
        int cy = 42;
        g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.FONDO_PANEL, 210));
        g2.fillOval(cx - 26, cy - 26, 52, 52);
        g2.setColor(TemaVisualSIHC.BORDE_SUTIL);
        g2.drawOval(cx - 26, cy - 26, 52, 52);

        double sinY = Math.sin(yawRadianes);
        double cosY = Math.cos(yawRadianes);
        int nx = (int) Math.round(cx + sinY * 16);
        int ny = (int) Math.round(cy - cosY * 16);
        int ex = (int) Math.round(cx + cosY * 15);
        int ey = (int) Math.round(cy + sinY * 15);

        g2.setStroke(new BasicStroke(2.0f));
        g2.setColor(TemaVisualSIHC.COLOR_ROJO);
        g2.drawLine(cx, cy, nx, ny);
        g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
        g2.drawLine(cx, cy, ex, ey);
        g2.setStroke(new BasicStroke(1.0f));

        g2.setFont(TemaVisualSIHC.FUENTE_MONO_NEGRITA);
        g2.setColor(TemaVisualSIHC.COLOR_ROJO);
        g2.drawString("N", nx - 4, ny - 2);
        g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
        g2.drawString("E", ex + 2, ey + 4);
    }

    private void dibujarTarjetaHover(Graphics2D g2, int w, int h) {
        NodoArbolTerritorial[] activos = obtenerMarcadoresActivos();
        EntidadTerritorial d = nodoHover.getEntidad();
        AlertaEmergencia al = d.getAlertaActiva();
        int idxHover = -1;
        for (int i = 0; i < activos.length; i++) {
            if (activos[i] == nodoHover) {
                idxHover = i;
                break;
            }
        }
        if (idxHover < 0 || idxHover >= colPantallaX.length) {
            return;
        }
        int tx = (int) Math.min(w - 270, Math.max(14, colPantallaX[idxHover] + 14));
        int ty = (int) Math.min(h - 102, Math.max(14, colPantallaYTope[idxHover] - 42));

        g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.FONDO_TARJETA_ELEVADA, 238));
        g2.fillRoundRect(tx, ty, 256, 84, 10, 10);
        g2.setColor(TemaVisualSIHC.colorPorSeveridad(al.getSeveridad()));
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(tx, ty, 256, 84, 10, 10);
        g2.setStroke(new BasicStroke(1.0f));

        g2.setFont(TemaVisualSIHC.FUENTE_ETIQUETA_NEGRITA);
        g2.setColor(TemaVisualSIHC.TEXTO_PRIMARIO);
        g2.drawString(d.getNombre() + "  ·  " + d.getNivel().getEtiqueta(), tx + 10, ty + 20);

        g2.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
        g2.drawString("Lluvia: " + TemaVisualSIHC.formatearDecimal(d.getEstadoActualSimulado().getPrecipitacionPluvialMm(), 1)
                + " mm/día  |  Alt: " + TemaVisualSIHC.formatearDecimal(d.getAltitudMsnm(), 0) + " m", tx + 10, ty + 38);

        g2.setColor(TemaVisualSIHC.TEXTO_SECUNDARIO);
        g2.drawString(al.getFenomeno().getEtiqueta(), tx + 10, ty + 56);

        g2.setColor(TemaVisualSIHC.colorPorSeveridad(al.getSeveridad()));
        String tipAccion = (d.getNivel() == NivelJerarquia.DISTRITO)
                ? "Doble clic: Simulación 3D Local"
                : "Doble clic: Explorar distritos";
        g2.drawString(al.getSeveridad().getEtiqueta() + "  ·  " + tipAccion, tx + 10, ty + 73);
    }

    private static double lonAMundo(double lon) {
        double fx = (lon - LON_MIN) / (LON_MAX - LON_MIN);
        return (fx - 0.5) * 2.0;
    }

    private static double latAMundo(double lat) {
        double fz = (LAT_NORTE - lat) / (LAT_NORTE - LAT_SUR);
        return (fz - 0.5) * 1.75;
    }

    private static double normX(double fx) {
        return (fx - 0.5) * 2.0;
    }

    private static double normZ(double fz) {
        return (fz - 0.5) * 1.75;
    }

    private double calcularProfundidadCamara(double x, double y, double z) {
        double cosY = Math.cos(yawRadianes);
        double sinY = Math.sin(yawRadianes);
        double cosP = Math.cos(pitchRadianes);
        double sinP = Math.sin(pitchRadianes);
        double zr = -x * sinY + z * cosY;
        return y * sinP + zr * cosP;
    }

    private void proyectar(double x, double y, double z, int w, int h, double[] salida) {
        double cosY = Math.cos(yawRadianes);
        double sinY = Math.sin(yawRadianes);
        double cosP = Math.cos(pitchRadianes);
        double sinP = Math.sin(pitchRadianes);

        double xr = x * cosY + z * sinY;
        double zr = -x * sinY + z * cosY;
        double yr = y * cosP - zr * sinP;
        double zCam = y * sinP + zr * cosP;

        double distanciaCam = 4.6;
        double persp = distanciaCam / Math.max(0.8, distanciaCam + zCam);
        double escalaBase = Math.min(w, h) * 0.44 * zoomEscala;

        salida[0] = (w * 0.5) + panX + xr * escalaBase * persp;
        salida[1] = (h * 0.53) + panY - yr * escalaBase * persp;
    }

    private static void ordenarPorProfundidadDesc(double[] prof, int[] idxX, int[] idxZ) {
        int n = prof.length;
        for (int i = 1; i < n; i++) {
            double kp = prof[i];
            int kx = idxX[i];
            int kz = idxZ[i];
            int j = i - 1;
            while (j >= 0 && prof[j] < kp) {
                prof[j + 1] = prof[j];
                idxX[j + 1] = idxX[j];
                idxZ[j + 1] = idxZ[j];
                j--;
            }
            prof[j + 1] = kp;
            idxX[j + 1] = kx;
            idxZ[j + 1] = kz;
        }
    }
}
