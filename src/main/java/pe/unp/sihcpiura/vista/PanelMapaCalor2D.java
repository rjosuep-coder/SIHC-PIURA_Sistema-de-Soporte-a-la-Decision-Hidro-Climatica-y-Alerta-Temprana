package pe.unp.sihcpiura.vista;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

import pe.unp.sihcpiura.datos.CartografiaSatelitalPiura;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.modelo.AlertaEmergencia;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.NivelJerarquia;
import pe.unp.sihcpiura.modelo.NivelSeveridad;
import pe.unp.sihcpiura.motor.ControladorSimulacionPiura;
import pe.unp.sihcpiura.motor.ParametrosSimulacion;

/**
 * Mapa satelital 2D interactivo de la Región Piura y sus 8 provincias.
 * Renderiza las imágenes reales Esri (World Imagery + Hillshade) en {@code src/main/resources/mapas/},
 * superpone los 74 polígonos oficiales del INEI con sombreado por nivel de severidad,
 * gradientes calorimétricos de precipitación, red hidrográfica, franja ZCIT y vectores de viento.
 *
 * @author RJp
 */
public final class PanelMapaCalor2D extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient ControladorSimulacionPiura controlador;
    private final transient EscuchaSeleccionTerritorio escuchaSeleccion;
    private final transient CartografiaSatelitalPiura cartografia;

    private transient NodoArbolTerritorial nodoSeleccionado;
    private transient NodoArbolTerritorial nodoHover;
    private transient NodoArbolTerritorial[] distritosCache;
    private transient NodoArbolTerritorial[] provinciasCache;

    private String claveVistaActual = "200000";
    private int mapX;
    private int mapY;
    private int mapW;
    private int mapH;

    private transient double[] distPantallaX;
    private transient double[] distPantallaY;
    private transient Polygon[][] poligonosDistritosCache;

    private final Timer temporizadorViento;
    private double faseViento = 0.0;
    private final JButton botonVistaRegional;

    /**
     * Inicializa el mapa satelital 2D cargando la cartografía oficial por defecto.
     *
     * @param controlador controlador de simulación.
     * @param escuchaSeleccion receptor de selección territorial.
     */
    public PanelMapaCalor2D(
            ControladorSimulacionPiura controlador,
            EscuchaSeleccionTerritorio escuchaSeleccion) {
        this(controlador, escuchaSeleccion, new CartografiaSatelitalPiura());
    }

    /**
     * Inicializa el mapa satelital 2D reutilizando una instancia compartida de cartografía.
     *
     * @param controlador controlador de simulación.
     * @param escuchaSeleccion receptor de selección territorial.
     * @param cartografia cargador de mapas satelitales y polígonos INEI.
     */
    public PanelMapaCalor2D(
            ControladorSimulacionPiura controlador,
            EscuchaSeleccionTerritorio escuchaSeleccion,
            CartografiaSatelitalPiura cartografia) {
        this.controlador = controlador;
        this.escuchaSeleccion = escuchaSeleccion;
        this.cartografia = (cartografia != null) ? cartografia : new CartografiaSatelitalPiura();

        setBackground(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
        setOpaque(true);
        setLayout(new FlowLayout(FlowLayout.RIGHT, 10, 10));

        this.botonVistaRegional = new JButton("Vista Regional Piura");
        TemaVisualSIHC.estilizarBoton(botonVistaRegional, TemaVisualSIHC.FONDO_TARJETA_ELEVADA);
        botonVistaRegional.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                alternarVistaZoom();
            }
        });
        add(botonVistaRegional);

        actualizarDatos();
        registrarEventosRaton();

        this.temporizadorViento = new Timer(50, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                faseViento += 0.12;
                if (faseViento > 1000.0) {
                    faseViento = 0.0;
                }
                repaint();
            }
        });
        this.temporizadorViento.start();
    }

    /**
     * Sincroniza los arreglos en caché de distritos y provincias y redibuja el mapa.
     */
    public void actualizarDatos() {
        if (controlador != null && controlador.getArbolTerritorial() != null) {
            this.distritosCache = controlador.getArbolTerritorial().obtenerNodosPorNivel(NivelJerarquia.DISTRITO);
            this.provinciasCache = controlador.getArbolTerritorial().obtenerNodosPorNivel(NivelJerarquia.PROVINCIA);
            this.distPantallaX = new double[distritosCache.length];
            this.distPantallaY = new double[distritosCache.length];
            this.poligonosDistritosCache = new Polygon[distritosCache.length][];
        } else {
            this.distritosCache = new NodoArbolTerritorial[0];
            this.provinciasCache = new NodoArbolTerritorial[0];
            this.distPantallaX = new double[0];
            this.distPantallaY = new double[0];
            this.poligonosDistritosCache = new Polygon[0][];
        }
        repaint();
    }

    /**
     * Resalta un nodo territorial específico en el mapa 2D y actualiza el botón de zoom provincial.
     *
     * @param nodo nodo territorial seleccionado.
     */
    public void seleccionarNodo(NodoArbolTerritorial nodo) {
        this.nodoSeleccionado = nodo;
        actualizarTextoBotonZoom();
        repaint();
    }

    /**
     * Cambia el mapa satelital activo a la vista regional ({@code 200000}) o a una provincia específica.
     *
     * @param claveUbigeo UBIGEO de la región ({@code 200000}) o provincia ({@code 200100..200800}).
     */
    public void establecerVistaSatelital(String claveUbigeo) {
        if (claveUbigeo != null && cartografia.obtenerImagenMapa(claveUbigeo) != null) {
            this.claveVistaActual = claveUbigeo;
            actualizarTextoBotonZoom();
            repaint();
        }
    }

    /**
     * Detiene el temporizador de animación de vectores de viento.
     */
    public void detenerAnimacion() {
        if (temporizadorViento.isRunning()) {
            temporizadorViento.stop();
        }
    }

    private void alternarVistaZoom() {
        if (!"200000".equals(claveVistaActual)) {
            claveVistaActual = "200000";
        } else if (nodoSeleccionado != null) {
            String ubProv = obtenerUbigeoProvinciaNodo(nodoSeleccionado);
            if (ubProv != null && cartografia.obtenerImagenMapa(ubProv) != null) {
                claveVistaActual = ubProv;
            }
        }
        actualizarTextoBotonZoom();
        repaint();
    }

    private void actualizarTextoBotonZoom() {
        if (!"200000".equals(claveVistaActual)) {
            botonVistaRegional.setText("Volver a Vista Regional");
        } else if (nodoSeleccionado != null && nodoSeleccionado.getEntidad().getNivel() != NivelJerarquia.REGION) {
            botonVistaRegional.setText("Zoom Satelital Provincia");
        } else {
            botonVistaRegional.setText("Vista Regional Piura");
        }
    }

    private static String obtenerUbigeoProvinciaNodo(NodoArbolTerritorial nodo) {
        if (nodo == null) {
            return null;
        }
        if (nodo.getEntidad().getNivel() == NivelJerarquia.PROVINCIA) {
            return nodo.getEntidad().getCodigoUbigeo();
        }
        if (nodo.getEntidad().getNivel() == NivelJerarquia.DISTRITO && nodo.getPadre() != null) {
            return nodo.getPadre().getEntidad().getCodigoUbigeo();
        }
        return null;
    }

    private void registrarEventosRaton() {
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    NodoArbolTerritorial nodo = buscarDistritoEnPunto(e.getX(), e.getY());
                    if (nodo != null) {
                        nodoSeleccionado = nodo;
                        if (e.getClickCount() >= 2) {
                            String ubProv = obtenerUbigeoProvinciaNodo(nodo);
                            if (ubProv != null && cartografia.obtenerImagenMapa(ubProv) != null) {
                                claveVistaActual = ubProv;
                            }
                        }
                        actualizarTextoBotonZoom();
                        if (escuchaSeleccion != null) {
                            escuchaSeleccion.alSeleccionarNodo(nodo);
                        }
                        repaint();
                    }
                }
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                NodoArbolTerritorial nuevo = buscarDistritoEnPunto(e.getX(), e.getY());
                if (nuevo != nodoHover) {
                    nodoHover = nuevo;
                    repaint();
                }
            }
        });
    }

    private NodoArbolTerritorial buscarDistritoEnPunto(int mx, int my) {
        if (distritosCache == null) {
            return null;
        }
        // 1. Verificar contención exacta dentro del polígono oficial INEI del distrito
        for (int i = 0; i < distritosCache.length; i++) {
            if (poligonosDistritosCache != null && i < poligonosDistritosCache.length
                    && poligonosDistritosCache[i] != null) {
                if (CartografiaSatelitalPiura.contienePunto(poligonosDistritosCache[i], mx, my)) {
                    return distritosCache[i];
                }
            }
        }
        // 2. Respaldo por proximidad al centroide
        NodoArbolTerritorial mejor = null;
        double mejorDist2 = 18.0 * 18.0;
        for (int i = 0; i < distritosCache.length; i++) {
            double dx = mx - distPantallaX[i];
            double dy = my - distPantallaY[i];
            double d2 = dx * dx + dy * dy;
            if (d2 < mejorDist2) {
                mejorDist2 = d2;
                mejor = distritosCache[i];
            }
        }
        return mejor;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        TemaVisualSIHC.activarAntialiasing(g2);

        int w = getWidth();
        int h = getHeight();

        g2.setColor(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
        g2.fillRect(0, 0, w, h);

        BufferedImage imgMapa = cartografia.obtenerImagenMapa(claveVistaActual);
        CartografiaSatelitalPiura.LimitesGeograficos lim = cartografia.obtenerLimitesMapa(claveVistaActual);
        if (imgMapa == null || lim == null) {
            imgMapa = cartografia.obtenerImagenMapa("200000");
            lim = cartografia.obtenerLimitesMapa("200000");
        }
        if (lim == null) {
            lim = new CartografiaSatelitalPiura.LimitesGeograficos(-6.45, -4.00, -81.45, -79.10);
        }

        calcularRectanguloMapa(imgMapa, w, h);

        if (imgMapa != null) {
            g2.drawImage(imgMapa, mapX, mapY, mapW, mapH, null);
            // Velo sutil de contraste para resaltar capas vectoriales y alertas
            g2.setColor(new Color(8, 14, 28, 52));
            g2.fillRect(mapX, mapY, mapW, mapH);
        }

        dibujarPoligonosINEI(g2, lim);
        dibujarCalorPluvial(g2, lim);
        dibujarRedHidrografica(g2, lim);
        dibujarGraticulaYZcit(g2, lim, w, h);
        dibujarVectoresVientoAnimados(g2);
        dibujarNodosYEtiquetas(g2, lim, w, h);
        dibujarLeyendaSuperior(g2);

        if (nodoHover != null) {
            dibujarTarjetaHover2D(g2, lim, w, h);
        }
        g2.dispose();
    }

    private void calcularRectanguloMapa(BufferedImage imgMapa, int w, int h) {
        int dispX = 10;
        int dispY = 62;
        int dispW = Math.max(120, w - 20);
        int dispH = Math.max(120, h - 72);

        double ratioImg = (imgMapa != null && imgMapa.getHeight() > 0)
                ? ((double) imgMapa.getWidth() / (double) imgMapa.getHeight())
                : (1200.0 / 1050.0);
        double ratioDisp = (double) dispW / (double) dispH;

        if (ratioDisp > ratioImg) {
            this.mapH = dispH;
            this.mapW = (int) Math.round(dispH * ratioImg);
            this.mapX = dispX + (dispW - mapW) / 2;
            this.mapY = dispY;
        } else {
            this.mapW = dispW;
            this.mapH = (int) Math.round(dispW / ratioImg);
            this.mapX = dispX;
            this.mapY = dispY + (dispH - mapH) / 2;
        }
    }

    private void dibujarPoligonosINEI(Graphics2D g2, CartografiaSatelitalPiura.LimitesGeograficos lim) {
        if (distritosCache != null) {
            for (int i = 0; i < distritosCache.length; i++) {
                NodoArbolTerritorial nodo = distritosCache[i];
                EntidadTerritorial d = nodo.getEntidad();
                CartografiaSatelitalPiura.PoligonoTerritorial pol = cartografia.obtenerPoligono(d.getCodigoUbigeo());
                if (pol == null) {
                    poligonosDistritosCache[i] = null;
                    continue;
                }
                Polygon[] polys = CartografiaSatelitalPiura.construirPoligonosPantalla(pol, lim, mapW, mapH);
                for (int a = 0; a < polys.length; a++) {
                    polys[a].translate(mapX, mapY);
                }
                poligonosDistritosCache[i] = polys;

                boolean enProvinciaActiva = "200000".equals(claveVistaActual)
                        || (nodo.getPadre() != null
                                && claveVistaActual.equals(nodo.getPadre().getEntidad().getCodigoUbigeo()));
                if (!enProvinciaActiva) {
                    continue;
                }

                NivelSeveridad sev = d.getAlertaActiva().getSeveridad();
                Color cSev = TemaVisualSIHC.colorPorSeveridad(sev);
                boolean seleccionado = (nodo == nodoSeleccionado) || (nodo == nodoHover);

                int alfaRelleno = (sev == NivelSeveridad.VERDE_NORMAL) ? 28 : 68;
                if (seleccionado) {
                    alfaRelleno = 115;
                }

                for (int a = 0; a < polys.length; a++) {
                    g2.setColor(TemaVisualSIHC.colorConAlfa(cSev, alfaRelleno));
                    g2.fillPolygon(polys[a]);

                    g2.setColor(seleccionado ? Color.WHITE : TemaVisualSIHC.colorConAlfa(cSev, 165));
                    g2.setStroke(new BasicStroke(seleccionado ? 2.2f : 0.9f));
                    g2.drawPolygon(polys[a]);
                }
            }
        }

        // Contornos provinciales oficiales INEI
        if (provinciasCache != null) {
            for (int i = 0; i < provinciasCache.length; i++) {
                EntidadTerritorial prov = provinciasCache[i].getEntidad();
                CartografiaSatelitalPiura.PoligonoTerritorial polProv = cartografia.obtenerPoligono(prov.getCodigoUbigeo());
                if (polProv == null) {
                    continue;
                }
                boolean esProvEnfoco = prov.getCodigoUbigeo().equals(claveVistaActual);
                if (!"200000".equals(claveVistaActual) && !esProvEnfoco) {
                    continue;
                }
                Polygon[] polysProv = CartografiaSatelitalPiura.construirPoligonosPantalla(polProv, lim, mapW, mapH);
                g2.setColor(esProvEnfoco ? TemaVisualSIHC.CIAN_TELEMETRIA : new Color(248, 250, 252, 180));
                g2.setStroke(new BasicStroke(esProvEnfoco ? 2.4f : 1.5f));
                for (int a = 0; a < polysProv.length; a++) {
                    polysProv[a].translate(mapX, mapY);
                    g2.drawPolygon(polysProv[a]);
                }
            }
        }
        g2.setStroke(new BasicStroke(1.0f));
    }

    private void dibujarGraticulaYZcit(
            Graphics2D g2,
            CartografiaSatelitalPiura.LimitesGeograficos lim,
            int w,
            int h) {
        g2.setFont(TemaVisualSIHC.FUENTE_MONO);
        g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.BORDE_SUTIL, 120));
        g2.drawRect(mapX, mapY, mapW, mapH);

        ParametrosSimulacion params = (controlador != null) ? controlador.getParametrosActuales() : null;
        if (params != null) {
            double zcit = params.getLatitudZCIT();
            if (zcit >= lim.getMinLat() && zcit <= lim.getMaxLat()) {
                int[] pt = CartografiaSatelitalPiura.latLonAPixel(
                        zcit, lim.getMinLon(),
                        lim.getMinLat(), lim.getMaxLat(),
                        lim.getMinLon(), lim.getMaxLon(), mapW, mapH);
                int yZcit = mapY + pt[1];
                g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.COLOR_AMARILLO, 140));
                float[] guion = {8f, 6f};
                g2.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, guion, 0f));
                g2.draw(new Line2D.Double(mapX, yZcit, mapX + mapW, yZcit));
                g2.setStroke(new BasicStroke(1.0f));
                g2.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
                g2.setColor(TemaVisualSIHC.COLOR_AMARILLO);
                g2.drawString("Franja ZCIT (" + TemaVisualSIHC.formatearDecimal(zcit, 1) + "°)",
                        mapX + mapW - 155, Math.max(mapY + 16, yZcit - 6));
            }
        }
    }

    private void dibujarCalorPluvial(Graphics2D g2, CartografiaSatelitalPiura.LimitesGeograficos lim) {
        if (distritosCache == null) {
            return;
        }
        float[] fracciones = {0.0f, 0.55f, 1.0f};
        for (int i = 0; i < distritosCache.length; i++) {
            EntidadTerritorial d = distritosCache[i].getEntidad();
            double latC = d.getLatitud();
            double lonC = d.getLongitud();
            CartografiaSatelitalPiura.PoligonoTerritorial pol = cartografia.obtenerPoligono(d.getCodigoUbigeo());
            if (pol != null) {
                latC = pol.obtenerLatCentroide();
                lonC = pol.obtenerLonCentroide();
            }
            int[] pt = CartografiaSatelitalPiura.latLonAPixel(
                    latC, lonC,
                    lim.getMinLat(), lim.getMaxLat(),
                    lim.getMinLon(), lim.getMaxLon(), mapW, mapH);
            double px = mapX + pt[0];
            double py = mapY + pt[1];
            distPantallaX[i] = px;
            distPantallaY[i] = py;

            if (px < mapX || px > mapX + mapW || py < mapY || py > mapY + mapH) {
                continue;
            }
            double lluvia = d.getEstadoActualSimulado().getPrecipitacionPluvialMm();
            if (lluvia <= 0.1) {
                continue;
            }
            float radio = (float) Math.max(18.0, Math.min(72.0, 14.0 + Math.sqrt(lluvia) * 3.8));
            Color cBase = TemaVisualSIHC.colorPorSeveridad(d.getAlertaActiva().getSeveridad());
            int alfaCentro = (int) Math.max(30, Math.min(130, 30 + lluvia * 0.65));

            Color[] colores = {
                TemaVisualSIHC.colorConAlfa(cBase, alfaCentro),
                TemaVisualSIHC.colorConAlfa(cBase, alfaCentro / 2),
                TemaVisualSIHC.colorConAlfa(cBase, 0)
            };
            RadialGradientPaint rgp = new RadialGradientPaint((float) px, (float) py, radio, fracciones, colores);
            g2.setPaint(rgp);
            g2.fill(new Ellipse2D.Double(px - radio, py - radio, radio * 2.0, radio * 2.0));
        }
    }

    private void dibujarRedHidrografica(Graphics2D g2, CartografiaSatelitalPiura.LimitesGeograficos lim) {
        double[][] rioPiura = {
            {-79.52, -5.56}, {-79.60, -5.37}, {-79.96, -5.18}, {-80.16, -5.09},
            {-80.34, -4.92}, {-80.63, -5.19}, {-80.68, -5.27}, {-80.78, -5.45}, {-80.86, -5.56}
        };
        double[][] rioChira = {
            {-80.00, -4.51}, {-80.44, -4.64}, {-80.68, -4.90}, {-80.87, -4.85},
            {-81.02, -4.88}, {-81.10, -4.89}
        };
        double[][] rioHuancabamba = {
            {-79.35, -5.13}, {-79.45, -5.24}, {-79.43, -5.34}, {-79.52, -5.57}
        };
        double[][] rioQuiroz = {
            {-79.67, -4.99}, {-79.71, -4.64}, {-79.84, -4.63}, {-79.95, -4.63}, {-80.24, -4.65}
        };

        g2.setClip(mapX, mapY, mapW, mapH);
        dibujarCurvaRio(g2, lim, rioPiura, 2.8f);
        dibujarCurvaRio(g2, lim, rioChira, 2.8f);
        dibujarCurvaRio(g2, lim, rioHuancabamba, 2.0f);
        dibujarCurvaRio(g2, lim, rioQuiroz, 2.0f);
        g2.setClip(null);
    }

    private void dibujarCurvaRio(
            Graphics2D g2,
            CartografiaSatelitalPiura.LimitesGeograficos lim,
            double[][] coords,
            float grosor) {
        GeneralPath camino = new GeneralPath();
        int[] p0 = CartografiaSatelitalPiura.latLonAPixel(
                coords[0][1], coords[0][0],
                lim.getMinLat(), lim.getMaxLat(),
                lim.getMinLon(), lim.getMaxLon(), mapW, mapH);
        camino.moveTo(mapX + p0[0], mapY + p0[1]);
        for (int i = 1; i < coords.length; i++) {
            int[] pt = CartografiaSatelitalPiura.latLonAPixel(
                    coords[i][1], coords[i][0],
                    lim.getMinLat(), lim.getMaxLat(),
                    lim.getMinLon(), lim.getMaxLon(), mapW, mapH);
            camino.lineTo(mapX + pt[0], mapY + pt[1]);
        }
        g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.CIAN_TELEMETRIA, 85));
        g2.setStroke(new BasicStroke(grosor + 3.0f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(camino);

        g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
        g2.setStroke(new BasicStroke(grosor, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(camino);
        g2.setStroke(new BasicStroke(1.0f));
    }

    private void dibujarVectoresVientoAnimados(Graphics2D g2) {
        ParametrosSimulacion params = (controlador != null) ? controlador.getParametrosActuales() : null;
        double dirGrados = (params != null) ? params.getDireccionVientoGrados() : 210.0;
        double velMs = (params != null) ? params.getConvergenciaVientoMs() : 2.0;

        double rad = Math.toRadians(dirGrados - 90.0);
        double ux = Math.cos(rad);
        double uy = Math.sin(rad);
        double largo = Math.max(12.0, Math.min(32.0, 12.0 + velMs * 2.0));
        double desplazamiento = (faseViento * (0.8 + velMs * 0.25)) % 22.0;

        g2.setClip(mapX, mapY, mapW, mapH);
        g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.TEXTO_PRIMARIO, 125));
        g2.setStroke(new BasicStroke(1.2f));

        int pasoX = Math.max(90, mapW / 8);
        int pasoY = Math.max(80, mapH / 7);
        for (int gx = mapX + pasoX / 2; gx < mapX + mapW - 20; gx += pasoX) {
            for (int gy = mapY + pasoY / 2; gy < mapY + mapH - 20; gy += pasoY) {
                double sx = gx + ux * desplazamiento;
                double sy = gy + uy * desplazamiento;
                double ex = sx + ux * largo;
                double ey = sy + uy * largo;
                g2.draw(new Line2D.Double(sx, sy, ex, ey));

                double angPunta1 = rad + Math.toRadians(150.0);
                double angPunta2 = rad - Math.toRadians(150.0);
                g2.draw(new Line2D.Double(ex, ey, ex + Math.cos(angPunta1) * 5.0, ey + Math.sin(angPunta1) * 5.0));
                g2.draw(new Line2D.Double(ex, ey, ex + Math.cos(angPunta2) * 5.0, ey + Math.sin(angPunta2) * 5.0));
            }
        }
        g2.setStroke(new BasicStroke(1.0f));
        g2.setClip(null);
    }

    private void dibujarNodosYEtiquetas(
            Graphics2D g2,
            CartografiaSatelitalPiura.LimitesGeograficos lim,
            int w,
            int h) {
        if (distritosCache == null) {
            return;
        }
        AlertaEmergencia[] top5 = (controlador != null)
                ? controlador.obtenerRankingDistritosCriticos(5)
                : new AlertaEmergencia[0];

        for (int i = 0; i < distritosCache.length; i++) {
            NodoArbolTerritorial nodo = distritosCache[i];
            EntidadTerritorial d = nodo.getEntidad();
            double px = distPantallaX[i];
            double py = distPantallaY[i];

            if (px < mapX || px > mapX + mapW || py < mapY || py > mapY + mapH) {
                continue;
            }

            NivelSeveridad sev = d.getAlertaActiva().getSeveridad();
            Color cSev = TemaVisualSIHC.colorPorSeveridad(sev);
            boolean esCapital = esCapitalProvincial(d.getCodigoUbigeo());
            boolean esSel = (nodo == nodoSeleccionado) || (nodo == nodoHover);
            boolean vistaProvincial = !"200000".equals(claveVistaActual);

            double radio = esSel ? 7.0 : (esCapital ? 5.5 : 3.8);
            g2.setColor(cSev);
            g2.fill(new Ellipse2D.Double(px - radio, py - radio, radio * 2.0, radio * 2.0));
            g2.setColor(esSel ? Color.WHITE : TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
            g2.setStroke(new BasicStroke(esSel ? 2.0f : 1.0f));
            g2.draw(new Ellipse2D.Double(px - radio, py - radio, radio * 2.0, radio * 2.0));

            boolean mostrarEtiqueta = esSel || esCapital || vistaProvincial || estaEnTop(d.getCodigoUbigeo(), top5);
            if (mostrarEtiqueta) {
                g2.setFont(esSel ? TemaVisualSIHC.FUENTE_ETIQUETA_NEGRITA : TemaVisualSIHC.FUENTE_PEQUENA);
                String texto = d.getNombre();
                int anchoTxt = g2.getFontMetrics().stringWidth(texto);
                int lx = (int) Math.min(w - anchoTxt - 12, px + 7);
                int ly = (int) Math.max(mapY + 14, py + 4);

                g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO, 200));
                g2.fillRoundRect(lx - 3, ly - 11, anchoTxt + 6, 14, 4, 4);
                g2.setColor(esSel ? TemaVisualSIHC.CIAN_TELEMETRIA : TemaVisualSIHC.TEXTO_PRIMARIO);
                g2.drawString(texto, lx, ly);
            }
        }
        g2.setStroke(new BasicStroke(1.0f));
    }

    private static boolean esCapitalProvincial(String ubigeo) {
        return "200101".equals(ubigeo) || "200201".equals(ubigeo) || "200301".equals(ubigeo)
                || "200401".equals(ubigeo) || "200501".equals(ubigeo) || "200601".equals(ubigeo)
                || "200701".equals(ubigeo) || "200801".equals(ubigeo);
    }

    private static boolean estaEnTop(String ubigeo, AlertaEmergencia[] top) {
        for (int i = 0; i < top.length; i++) {
            if (top[i].getCodigoUbigeo().equals(ubigeo)) {
                return true;
            }
        }
        return false;
    }

    private void dibujarLeyendaSuperior(Graphics2D g2) {
        g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.FONDO_PANEL, 225));
        g2.fillRoundRect(10, 8, 520, 48, 10, 10);
        g2.setColor(TemaVisualSIHC.BORDE_SUTIL);
        g2.drawRoundRect(10, 8, 520, 48, 10, 10);

        String nombreVista = "REGIÓN PIURA (ESRI SATELITAL + RELIEVE + INEI)";
        if (!"200000".equals(claveVistaActual) && controlador != null && controlador.getTablaHashNodos() != null) {
            NodoArbolTerritorial prov = controlador.getTablaHashNodos().buscar(claveVistaActual);
            if (prov != null) {
                nombreVista = "PROVINCIA DE " + prov.getEntidad().getNombre().toUpperCase() + " (ZOOM SATELITAL INEI)";
            }
        }

        g2.setFont(TemaVisualSIHC.FUENTE_SUBTITULO);
        g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
        g2.drawString(nombreVista, 22, 27);

        ParametrosSimulacion p = (controlador != null) ? controlador.getParametrosActuales() : null;
        String descViento = (p != null)
                ? ("Viento: " + TemaVisualSIHC.formatearDecimal(p.getConvergenciaVientoMs(), 1)
                        + " m/s (" + TemaVisualSIHC.formatearDecimal(p.getDireccionVientoGrados(), 0) + "°)")
                : "Viento activo";
        g2.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        g2.setColor(TemaVisualSIHC.TEXTO_SECUNDARIO);
        g2.drawString(descViento + " | Clic: seleccionar distrito | Doble clic: zoom provincial", 22, 46);
    }

    private void dibujarTarjetaHover2D(
            Graphics2D g2,
            CartografiaSatelitalPiura.LimitesGeograficos lim,
            int w,
            int h) {
        EntidadTerritorial d = nodoHover.getEntidad();
        AlertaEmergencia al = d.getAlertaActiva();
        int[] pt = CartografiaSatelitalPiura.latLonAPixel(
                d.getLatitud(), d.getLongitud(),
                lim.getMinLat(), lim.getMaxLat(),
                lim.getMinLon(), lim.getMaxLon(), mapW, mapH);

        int tx = Math.min(w - 260, Math.max(16, mapX + pt[0] + 14));
        int ty = Math.min(h - 96, Math.max(66, mapY + pt[1] - 24));

        g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.FONDO_TARJETA_ELEVADA, 240));
        g2.fillRoundRect(tx, ty, 248, 76, 10, 10);
        g2.setColor(TemaVisualSIHC.colorPorSeveridad(al.getSeveridad()));
        g2.drawRoundRect(tx, ty, 248, 76, 10, 10);

        g2.setFont(TemaVisualSIHC.FUENTE_ETIQUETA_NEGRITA);
        g2.setColor(TemaVisualSIHC.TEXTO_PRIMARIO);
        g2.drawString(d.getNombre() + " [" + d.getCodigoUbigeo() + "]", tx + 10, ty + 19);

        g2.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
        g2.drawString("Lluvia: " + TemaVisualSIHC.formatearDecimal(d.getEstadoActualSimulado().getPrecipitacionPluvialMm(), 1)
                + " mm/día | API: " + TemaVisualSIHC.formatearDecimal(d.getEstadoActualSimulado().getSaturacionAntecedenteSueloAPI(), 0) + "%",
                tx + 10, ty + 38);

        g2.setColor(TemaVisualSIHC.colorPorSeveridad(al.getSeveridad()));
        g2.drawString(al.getFenomeno().getEtiqueta(), tx + 10, ty + 58);
    }
}
