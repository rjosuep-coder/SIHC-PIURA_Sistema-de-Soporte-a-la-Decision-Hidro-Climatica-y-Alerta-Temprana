package pe.unp.sihcpiura.vista;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.Timer;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.modelo.AlertaEmergencia;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.NivelSeveridad;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;
import pe.unp.sihcpiura.modelo.ZonaGeografica;
import pe.unp.sihcpiura.motor.CalculadoraVolumenPluvial;
import pe.unp.sihcpiura.motor.ControladorSimulacionPiura;

/**
 * Escena 3D de impacto local distrital para el Nivel 3 de SIHC-PIURA.
 * Representa el volumen de agua acumulado mediante proyección real en perspectiva de 1 punto sobre
 * el plano del suelo (calzada, sardineles de 15 cm, veredas y fachadas 3D o cauce de quebrada
 * andina), garantizando que el agua permanezca anclada por debajo del horizonte, junto al
 * cilindro volumétrico graduado de 4 escalas ({@code 1,000 L -> 1,000,000 L}).
 *
 * @author RJp
 */
public final class PanelEscenaImpactoLocal3D extends JPanel {

    private static final long serialVersionUID = 1L;
    private static final int MAX_GOTAS = 120;

    private final transient ControladorSimulacionPiura controlador;
    private transient NodoArbolTerritorial nodoDistrito;
    private transient Runnable accionCambioDuracion;
    private double horasProyeccion = 2.0;
    private double alturaPruebaForzadaCm = -1.0;
    private boolean actualizandoSlider = false;

    private final JLabel etiquetaMetadataSuperior;
    private final JLabel etiquetaDuracionValor;
    private final JSlider sliderDuracion;
    private final LienzoEscena3D lienzo;
    private final JLabel etiquetaResumenPie;
    private final Timer temporizador;

    private final double[] gotaX;
    private final double[] gotaY;
    private final double[] gotaVel;
    private double faseAnimacion = 0.0;
    private boolean animacionActiva = true;

    /**
     * Construye el panel 3D de impacto local y volumen captado con duración continua 15 min–12 h.
     *
     * @param controlador controlador principal de simulación de SIHC-PIURA.
     */
    public PanelEscenaImpactoLocal3D(ControladorSimulacionPiura controlador) {
        this.controlador = controlador;
        this.gotaX = new double[MAX_GOTAS];
        this.gotaY = new double[MAX_GOTAS];
        this.gotaVel = new double[MAX_GOTAS];
        inicializarGotasDeterministas();

        setLayout(new BorderLayout(0, 0));
        setBackground(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
        setOpaque(true);

        // Barra superior dedicada (NORTH) — holgada para evitar recortes "..."
        JPanel barraControlSuperior = new JPanel(new BorderLayout(10, 4));
        barraControlSuperior.setBackground(TemaVisualSIHC.FONDO_TARJETA);
        barraControlSuperior.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, TemaVisualSIHC.BORDE_SUTIL),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));

        this.etiquetaMetadataSuperior = new JLabel(
                "Piura  |  Alt: 29 m s. n. m.  |  Pendiente: 1.5%  |  Suelo: 22%");
        this.etiquetaMetadataSuperior.setFont(TemaVisualSIHC.FUENTE_ETIQUETA_NEGRITA);
        this.etiquetaMetadataSuperior.setForeground(TemaVisualSIHC.TEXTO_PRIMARIO);
        barraControlSuperior.add(etiquetaMetadataSuperior, BorderLayout.CENTER);

        JPanel panelDuracion = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        panelDuracion.setOpaque(false);

        this.etiquetaDuracionValor = new JLabel("Duración de la Lluvia: 2 h");
        this.etiquetaDuracionValor.setFont(TemaVisualSIHC.FUENTE_MONO_NEGRITA);
        this.etiquetaDuracionValor.setForeground(TemaVisualSIHC.CIAN_TELEMETRIA);

        this.sliderDuracion = new JSlider(15, 720, 120);
        TemaVisualSIHC.estilizarSlider(sliderDuracion);
        sliderDuracion.setPreferredSize(new Dimension(150, 24));
        sliderDuracion.setToolTipText("Duración de tormenta continua (15 min a 12 h)");
        sliderDuracion.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                if (actualizandoSlider) {
                    return;
                }
                horasProyeccion = sliderDuracion.getValue() / 60.0;
                actualizarEtiquetasDuracion();
                lienzo.repaint();
                if (accionCambioDuracion != null) {
                    accionCambioDuracion.run();
                }
            }
        });

        JLabel lblMin = new JLabel("15m");
        lblMin.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        lblMin.setForeground(TemaVisualSIHC.TEXTO_ATENUADO);
        JLabel lblMax = new JLabel("12h");
        lblMax.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        lblMax.setForeground(TemaVisualSIHC.TEXTO_ATENUADO);

        panelDuracion.add(etiquetaDuracionValor);
        panelDuracion.add(lblMin);
        panelDuracion.add(sliderDuracion);
        panelDuracion.add(lblMax);
        barraControlSuperior.add(panelDuracion, BorderLayout.EAST);

        add(barraControlSuperior, BorderLayout.NORTH);

        // Lienzo 3D despejado (CENTER)
        this.lienzo = new LienzoEscena3D();
        add(lienzo, BorderLayout.CENTER);

        // Pie fijo (SOUTH)
        JPanel barraPie = new JPanel(new BorderLayout());
        barraPie.setBackground(TemaVisualSIHC.FONDO_TARJETA);
        barraPie.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, TemaVisualSIHC.BORDE_SUTIL),
                BorderFactory.createEmptyBorder(5, 12, 5, 12)));

        this.etiquetaResumenPie = new JLabel(
                "Escena 3D | Área municipal de referencia: 1,500 m² (1 mm = 1,500 L)");
        this.etiquetaResumenPie.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        this.etiquetaResumenPie.setForeground(TemaVisualSIHC.TEXTO_SECUNDARIO);
        barraPie.add(etiquetaResumenPie, BorderLayout.CENTER);

        add(barraPie, BorderLayout.SOUTH);

        this.temporizador = new Timer(40, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                avanzarFotograma();
            }
        });
        this.temporizador.start();
        actualizarDatos();
    }

    /**
     * Registra una acción opcional ejecutada al mover el deslizador continuo de duración.
     *
     * @param accion callback ejecutado tras cambiar {@code horasProyeccion}.
     */
    public void setAccionCambioDuracion(Runnable accion) {
        this.accionCambioDuracion = accion;
    }

    /**
     * Asigna el distrito a visualizar en la escena 3D local.
     *
     * @param nodo nodo territorial de nivel distrito.
     */
    public void establecerDistrito(NodoArbolTerritorial nodo) {
        this.nodoDistrito = nodo;
        actualizarDatos();
    }

    /**
     * Permite fijar temporalmente una altura de agua específica (en cm) para verificación visual
     * determinista ({@code 0}, {@code 10}, {@code 35}, {@code 90} cm); pase {@code < 0} para
     * volver al cálculo físico automático.
     *
     * @param alturaCm altura forzada en centímetros, o valor negativo para modo automático.
     */
    public void establecerAlturaPruebaForzadaCm(double alturaCm) {
        this.alturaPruebaForzadaCm = alturaCm;
        lienzo.repaint();
    }

    /**
     * Ajusta continuamente la duración de tormenta en rango {@code [0.25 h, 12.0 h]}.
     *
     * @param horas duración proyectada en horas.
     */
    public void establecerHorasProyeccion(double horas) {
        double hAcotada = Math.max(
                CalculadoraVolumenPluvial.HORAS_MIN_PROYECCION,
                Math.min(CalculadoraVolumenPluvial.HORAS_MAX_PROYECCION, horas));
        this.horasProyeccion = hAcotada;
        this.actualizandoSlider = true;
        try {
            int mins = (int) Math.round(hAcotada * 60.0);
            sliderDuracion.setValue(Math.max(15, Math.min(720, mins)));
        } finally {
            this.actualizandoSlider = false;
        }
        actualizarEtiquetasDuracion();
        lienzo.repaint();
    }

    /**
     * Retorna la ventana actual de proyección en horas.
     *
     * @return duración entre {@code 0.25} y {@code 12.0} horas.
     */
    public double getHorasProyeccion() {
        return horasProyeccion;
    }

    /**
     * Retorna la unidad pluvial activa ({@code "mm/h"} en vivo, {@code "mm/día"} en simulador).
     *
     * @return unidad pluvial activa.
     */
    public String obtenerUnidadLluviaActiva() {
        return esModoEnVivo() ? "mm/h" : "mm/día";
    }

    /**
     * Retorna la etiqueta de cabecera técnica del panel 3D.
     *
     * @return instancia de {@link JLabel}.
     */
    public JLabel getEtiquetaMetadataSuperior() {
        return etiquetaMetadataSuperior;
    }

    /**
     * Retorna la etiqueta de resumen inferior del panel 3D.
     *
     * @return instancia de {@link JLabel}.
     */
    public JLabel getEtiquetaResumenPie() {
        return etiquetaResumenPie;
    }

    private boolean esModoEnVivo() {
        return controlador != null && controlador.esModoTiempoRealEnVivo();
    }

    /**
     * Sincroniza metadatos y escena cuando cambia la simulación o el día activo.
     */
    public void actualizarDatos() {
        actualizarEtiquetasDuracion();
        lienzo.repaint();
    }

    /**
     * Detiene la animación de lluvia y oleaje.
     */
    public void detenerAnimacion() {
        if (temporizador.isRunning()) {
            temporizador.stop();
        }
        animacionActiva = false;
    }

    /**
     * Reanuda la animación de lluvia y oleaje superficial.
     */
    public void iniciarAnimacion() {
        if (!temporizador.isRunning()) {
            temporizador.start();
        }
        animacionActiva = true;
    }

    private void inicializarGotasDeterministas() {
        long s = 73856093L;
        for (int i = 0; i < MAX_GOTAS; i++) {
            s ^= (s << 13);
            s ^= (s >>> 7);
            s ^= (s << 17);
            gotaX[i] = ((s & 0xFFFFL) / 65535.0);
            gotaY[i] = (((s >>> 16) & 0xFFFFL) / 65535.0);
            gotaVel[i] = 0.022 + (i % 6) * 0.005;
        }
    }

    private void avanzarFotograma() {
        if (!isShowing() || !animacionActiva) {
            return;
        }
        faseAnimacion += 0.14;
        if (faseAnimacion > Math.PI * 200.0) {
            faseAnimacion = 0.0;
        }
        for (int i = 0; i < MAX_GOTAS; i++) {
            gotaY[i] += gotaVel[i];
            gotaX[i] -= gotaVel[i] * 0.16;
            if (gotaY[i] > 1.0) {
                gotaY[i] -= 1.0;
            }
            if (gotaX[i] < 0.0) {
                gotaX[i] += 1.0;
            }
        }
        lienzo.repaint();
    }

    private NodoArbolTerritorial resolverNodoActivo() {
        if (nodoDistrito != null) {
            return nodoDistrito;
        }
        if (controlador != null && controlador.getTablaHashNodos() != null) {
            NodoArbolTerritorial piuraDist = controlador.getTablaHashNodos().buscar("200101");
            if (piuraDist != null) {
                return piuraDist;
            }
        }
        if (controlador != null && controlador.getArbolTerritorial() != null) {
            return controlador.getArbolTerritorial().getRaiz();
        }
        return null;
    }

    private void actualizarEtiquetasDuracion() {
        String durTxt = CalculadoraVolumenPluvial.formatearDuracionHoras(horasProyeccion);
        etiquetaDuracionValor.setText("Duración de la Lluvia: " + durTxt);

        NodoArbolTerritorial nodo = resolverNodoActivo();
        if (nodo == null) {
            return;
        }
        EntidadTerritorial ent = nodo.getEntidad();
        RegistroHidroClimatico reg = ent.getEstadoActualSimulado();
        double api = (reg != null) ? reg.getSaturacionAntecedenteSueloAPI() : 22.0;
        double lluvia = (reg != null) ? reg.getPrecipitacionPluvialMm() : 0.0;
        String nombreProv = (nodo.getPadre() != null) ? nodo.getPadre().getEntidad().getNombre() : "Piura";

        boolean enVivo = esModoEnVivo();
        String unidad = obtenerUnidadLluviaActiva();
        String sufijoMetaEnVivo = enVivo
                ? ("  |  Intensidad en vivo: " + TemaVisualSIHC.formatearDecimal(lluvia, 1) + " " + unidad)
                : "";
        etiquetaMetadataSuperior.setText(
                ent.getNombre() + " (" + nombreProv + ")"
                + "  |  Altitud: " + TemaVisualSIHC.formatearDecimal(ent.getAltitudMsnm(), 0) + " m s. n. m."
                + "  |  Pendiente: " + TemaVisualSIHC.formatearDecimal(ent.getPendienteTerrenoPorcentaje(), 1) + "%"
                + "  |  Suelo Saturado: " + TemaVisualSIHC.formatearDecimal(api, 0) + "%"
                + sufijoMetaEnVivo);

        boolean esMontana = esEscenaQuebradaMontana(ent);
        String modoEscena = esMontana
                ? "Quebrada Andina y Vía Carretera"
                : "Vía Urbana y Drenaje Pluvial";
        String textoIntensidadPie = enVivo
                ? ("Intensidad en vivo: " + (lluvia < 0.2
                        ? "Sin lluvia (0.0 " + unidad + ")"
                        : TemaVisualSIHC.formatearDecimal(lluvia, 1) + " " + unidad))
                : ("Intensidad: " + (lluvia < 0.2
                        ? "Sin lluvia"
                        : TemaVisualSIHC.formatearDecimal(lluvia, 1) + " " + unidad));
        etiquetaResumenPie.setText("Escena 3D: " + modoEscena
                + "  |  " + textoIntensidadPie
                + "  |  Duración: " + durTxt
                + "  |  Captación base: 1,500 m²");
    }

    private static boolean esEscenaQuebradaMontana(EntidadTerritorial ent) {
        if (ent == null) {
            return false;
        }
        ZonaGeografica zona = ent.getZona();
        if (zona == ZonaGeografica.SIERRA_ANDINA) {
            return true;
        }
        if (ent.getPendienteTerrenoPorcentaje() >= 12.0) {
            return true;
        }
        return zona == ZonaGeografica.PIEDEMONTE_VALLE_ALTO && ent.isTieneQuebradasCriticas();
    }

    /**
     * Proyector de perspectiva 3D de un punto sobre plano de suelo para garantizar que la lámina
     * de agua permanezca físicamente anclada a la calzada, veredas o quebrada bajo el horizonte.
     *
     * @author RJp
     */
    private static final class ProyectorSuelo3D {

        private final int vpX;
        private final int yHoriz;
        private final double hCam;
        private final double mitadAnchoCalzadaFg;
        private final double pxPorCmFg;

        private ProyectorSuelo3D(int x, int w, int yHoriz, int yBase) {
            this.vpX = x + (int) Math.round(w * 0.46);
            this.yHoriz = yHoriz;
            this.hCam = Math.max(80.0, yBase - yHoriz);
            this.mitadAnchoCalzadaFg = Math.max(45.0, w * 0.205);
            // A 150 cm en primer plano, alcanza ~63% de la altura suelo-horizonte: jamás cubre el cielo
            this.pxPorCmFg = (this.hCam * 0.42) / 100.0;
        }

        private int pxX(double xMundo, double zProf) {
            return (int) Math.round(vpX + xMundo * mitadAnchoCalzadaFg * zProf);
        }

        private int pxY(double alturaCm, double zProf) {
            return (int) Math.round(yHoriz + zProf * (hCam - alturaCm * pxPorCmFg));
        }
    }

    /**
     * Lienzo Graphics2D despejado para la maqueta 3D contextual y el cilindro volumétrico.
     *
     * @author RJp
     */
    private final class LienzoEscena3D extends JPanel {

        private static final long serialVersionUID = 1L;

        private LienzoEscena3D() {
            setBackground(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
            setOpaque(true);
            setPreferredSize(new Dimension(720, 440));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            TemaVisualSIHC.activarAntialiasing(g2);
            g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            int w = Math.max(320, getWidth());
            int h = Math.max(240, getHeight());

            Paint fondo = new GradientPaint(0, 0, new Color(7, 13, 25),
                    0, h, new Color(14, 24, 43));
            g2.setPaint(fondo);
            g2.fillRect(0, 0, w, h);

            NodoArbolTerritorial nodo = resolverNodoActivo();
            if (nodo == null) {
                g2.dispose();
                return;
            }

            EntidadTerritorial ent = nodo.getEntidad();
            RegistroHidroClimatico reg = ent.getEstadoActualSimulado();
            AlertaEmergencia alerta = ent.getAlertaActiva();

            double lluviaDiaria = (reg != null) ? Math.max(0.0, reg.getPrecipitacionPluvialMm()) : 0.0;
            double apiPorc = (reg != null) ? reg.getSaturacionAntecedenteSueloAPI() : 25.0;
            double pendiente = ent.getPendienteTerrenoPorcentaje();

            boolean enVivo = esModoEnVivo();
            CalculadoraVolumenPluvial calc = new CalculadoraVolumenPluvial(
                    lluviaDiaria, horasProyeccion, pendiente, apiPorc, enVivo);
            double alturaEfectivaCm = (alturaPruebaForzadaCm >= 0.0)
                    ? alturaPruebaForzadaCm
                    : calc.getAlturaAguaSueloCm();

            int wEscena = (int) Math.round(w * 0.68);
            int xCilindro = wEscena;
            int wCilindro = w - wEscena;

            boolean esMontana = esEscenaQuebradaMontana(ent);
            if (esMontana) {
                dibujarEscenaQuebradaMontana3D(g2, 0, 0, wEscena, h, ent, reg, alerta, alturaEfectivaCm);
            } else {
                dibujarEscenaCiudadUrbana3D(g2, 0, 0, wEscena, h, ent, reg, alerta, alturaEfectivaCm);
            }

            if ((lluviaDiaria >= 0.15 && calc.getAlturaAguaSueloCm() > 0.0001) || alturaPruebaForzadaCm > 1.0) {
                double lluviaEscaladoVisual = enVivo ? Math.min(180.0, lluviaDiaria * 12.0) : lluviaDiaria;
                double intensidadVisual = (alturaPruebaForzadaCm > 1.0)
                        ? Math.max(lluviaEscaladoVisual, 25.0)
                        : lluviaEscaladoVisual;
                dibujarLluviaAnimada(g2, 0, 0, wEscena, h, intensidadVisual);
            }

            // Leyenda técnica superior izquierda compacta
            String durTxt = CalculadoraVolumenPluvial.formatearDuracionHoras(calc.getHorasProyeccion());
            g2.setFont(TemaVisualSIHC.FUENTE_MONO_NEGRITA);
            String lecturaEscena = (alturaEfectivaCm < 0.1)
                    ? ("CALZADA SECA (" + durTxt + ")  ·  Lámina en suelo: 0.0 cm")
                    : ("LÁMINA EN SUELO (" + durTxt + "): " + TemaVisualSIHC.formatearDecimal(alturaEfectivaCm, 1)
                            + " cm  ·  " + descripcionNivelFisico(alturaEfectivaCm, esMontana));
            int anchoPill = g2.getFontMetrics().stringWidth(lecturaEscena) + 20;
            g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.FONDO_PANEL, 212));
            g2.fillRoundRect(10, 10, Math.min(wEscena - 20, anchoPill), 25, 8, 8);
            NivelSeveridad sev = (alerta != null) ? alerta.getSeveridad() : NivelSeveridad.VERDE_NORMAL;
            g2.setColor((alturaEfectivaCm < 0.1) ? TemaVisualSIHC.COLOR_VERDE : TemaVisualSIHC.colorPorSeveridad(sev));
            g2.drawRoundRect(10, 10, Math.min(wEscena - 20, anchoPill), 25, 8, 8);
            g2.drawString(lecturaEscena, 20, 27);

            // Separador vertical y Cilindro Volumétrico 1K -> 10K -> 100K -> 1M L
            g2.setColor(TemaVisualSIHC.BORDE_SUTIL);
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawLine(xCilindro, 10, xCilindro, h - 10);

            dibujarCilindroVolumetrico3D(g2, xCilindro, 0, wCilindro, h, calc, sev);
            g2.dispose();
        }

        private String descripcionNivelFisico(double cm, boolean esMontana) {
            if (cm < 1.0) {
                return esMontana ? "Cauce bajo" : "Humedad superficial";
            }
            if (cm <= 15.0) {
                return esMontana ? "Flujo en cauce" : "Agua en calzada (bajo sardinel)";
            }
            if (cm <= 50.0) {
                return esMontana ? "Desborde de quebrada" : "Sobrepasa vereda (15 cm)";
            }
            return "Inundación crítica en viviendas";
        }

        private void dibujarEscenaCiudadUrbana3D(
                Graphics2D g2, int x, int y, int w, int h,
                EntidadTerritorial ent, RegistroHidroClimatico reg, AlertaEmergencia alerta,
                double alturaCm) {

            int yHoriz = (int) Math.round(h * 0.36);
            int yBase = h - 14;
            double lluvia = (reg != null) ? reg.getPrecipitacionPluvialMm() : 0.0;
            ProyectorSuelo3D p3 = new ProyectorSuelo3D(x, w, yHoriz, yBase);

            // 1. Cielo por encima del horizonte (jamás tapado por agua)
            dibujarCieloYHorizonte(g2, x, y, w, yHoriz, lluvia);

            // Plano base del suelo urbano
            g2.setColor(new Color(22, 30, 44));
            g2.fillRect(x, yHoriz, w, h - yHoriz);

            double zLej = 0.22;
            double zCer = 1.00;

            // Zonas de terreno lateral detrás de edificios
            g2.setColor(new Color(30, 41, 59));
            g2.fillRect(x, yHoriz, w, 12);

            // 2. Veredas en perspectiva (elevadas 15 cm sobre calzada)
            Polygon veredaIzqTope = crearQuadSuelo(p3, -1.72, -1.00, 15.0, zLej, zCer);
            g2.setColor(new Color(92, 106, 126));
            g2.fillPolygon(veredaIzqTope);

            Polygon veredaDerTope = crearQuadSuelo(p3, 1.00, 1.72, 15.0, zLej, zCer);
            g2.setColor(new Color(84, 98, 118));
            g2.fillPolygon(veredaDerTope);

            // Sardineles verticales de 15 cm mirando hacia la calzada
            Polygon sardinelIzq = crearParedLateral(p3, -1.00, 0.0, 15.0, zLej, zCer);
            g2.setColor(new Color(148, 163, 184));
            g2.fillPolygon(sardinelIzq);

            Polygon sardinelDer = crearParedLateral(p3, 1.00, 0.0, 15.0, zLej, zCer);
            g2.setColor(new Color(130, 145, 165));
            g2.fillPolygon(sardinelDer);

            // Franja amarilla vial sobre bordes del sardinel
            g2.setColor(new Color(234, 179, 8, 210));
            g2.setStroke(new BasicStroke(2.0f));
            g2.drawLine(p3.pxX(-1.00, zLej), p3.pxY(15.0, zLej), p3.pxX(-1.00, zCer), p3.pxY(15.0, zCer));
            g2.drawLine(p3.pxX(1.00, zLej), p3.pxY(15.0, zLej), p3.pxX(1.00, zCer), p3.pxY(15.0, zCer));
            g2.setStroke(new BasicStroke(1.0f));

            // 3. Calzada asfáltica (cm = 0)
            Polygon calzada = crearQuadSuelo(p3, -1.00, 1.00, 0.0, zLej, zCer);
            g2.setColor(new Color(34, 43, 58));
            g2.fillPolygon(calzada);

            // Línea discontinua central, paso peatonal y alcantarilla sobre la calzada seca
            g2.setColor(new Color(250, 204, 21, 185));
            g2.setStroke(new BasicStroke(2.0f));
            double[] pasosCentro = {0.26, 0.36, 0.48, 0.62, 0.78};
            for (int i = 0; i < pasosCentro.length; i++) {
                double za = pasosCentro[i];
                double zb = za + 0.06;
                g2.drawLine(p3.pxX(0.0, za), p3.pxY(0.5, za), p3.pxX(0.0, zb), p3.pxY(0.5, zb));
            }
            g2.setStroke(new BasicStroke(1.0f));

            // Paso cebra en primer plano (z = 0.86..0.93)
            g2.setColor(new Color(226, 232, 240, 175));
            for (int f = -4; f <= 4; f++) {
                if (f % 2 == 0) {
                    Polygon cebra = crearQuadSuelo(p3, f * 0.18 - 0.06, f * 0.18 + 0.06, 0.5, 0.86, 0.93);
                    g2.fillPolygon(cebra);
                }
            }

            // Rejilla de alcantarilla municipal (cm = 0.5)
            Polygon rejilla = crearQuadSuelo(p3, 0.62, 0.90, 0.6, 0.68, 0.76);
            g2.setColor(new Color(15, 23, 42));
            g2.fillPolygon(rejilla);
            g2.setColor(new Color(148, 163, 184));
            g2.drawPolygon(rejilla);

            // 4. Vehículo compacto sobre calzada (ruedas apoyadas en 0 cm)
            dibujarVehiculo3D(g2, p3, -0.54, 0.66);

            // 5. Bloques de viviendas y edificios 3D en perspectiva (de atrás hacia adelante)
            dibujarEdificio3D(g2, p3, false, 0.28, 0.44, 210.0,
                    new Color(195, 205, 220), new Color(100, 116, 139));
            dibujarEdificio3D(g2, p3, true, 0.28, 0.46, 240.0,
                    new Color(210, 220, 232), new Color(146, 64, 14));
            dibujarArbolYPoste(g2, p3, -1.16, 0.50);
            dibujarArbolYPoste(g2, p3, 1.16, 0.50);

            dibujarEdificio3D(g2, p3, false, 0.56, 0.88, 250.0,
                    new Color(226, 232, 240), new Color(71, 85, 105));
            dibujarEdificio3D(g2, p3, true, 0.56, 0.90, 220.0,
                    new Color(235, 240, 248), new Color(180, 83, 9));
            dibujarArbolYPoste(g2, p3, -1.12, 0.93);
            dibujarArbolYPoste(g2, p3, 1.12, 0.93);

            // 6. Agua en verdadera perspectiva 3D sobre el plano del suelo (0 .. 150+ cm)
            if (alturaCm >= 0.15) {
                double aguaClampCm = Math.min(145.0, alturaCm);
                Color colorAguaBase = TemaVisualSIHC.interpolarColor(
                        new Color(14, 165, 233, 165),
                        new Color(161, 98, 45, 195),
                        Math.min(1.0, ((reg != null ? reg.getSaturacionAntecedenteSueloAPI() : 25.0) * 0.4
                                + ent.getPendienteTerrenoPorcentaje()) / 70.0));

                if (aguaClampCm <= 15.0) {
                    // Etapa 1..15 cm: confinada estrictamente a la calzada entre ambos sardineles
                    Polygon laminaCalzada = crearQuadSuelo(p3, -1.00, 1.00, aguaClampCm, zLej, zCer);
                    g2.setColor(colorAguaBase);
                    g2.fillPolygon(laminaCalzada);

                    // Frente transversal en zCer para dar volumen desde y(0) a y(aguaClampCm)
                    Polygon frenteAgua = crearFrenteTransversal(p3, -1.00, 1.00, 0.0, aguaClampCm, zCer);
                    g2.setColor(colorAguaBase.darker());
                    g2.fillPolygon(frenteAgua);

                    dibujarOndasSuperficie(g2, p3, -0.85, 0.85, aguaClampCm, zLej + 0.08, zCer - 0.05);
                } else {
                    // Etapa > 15 cm: desborda sobre ambas veredas hasta los cimientos de las casas (|x| <= 1.68)
                    double xIzqAgua = -1.68;
                    double xDerAgua = 1.68;
                    Polygon laminaAmplia = crearQuadSuelo(p3, xIzqAgua, xDerAgua, aguaClampCm, zLej, zCer);
                    g2.setColor(colorAguaBase);
                    g2.fillPolygon(laminaAmplia);

                    Polygon frenteVeredas = crearFrenteTransversal(p3, xIzqAgua, xDerAgua, 15.0, aguaClampCm, zCer);
                    g2.setColor(colorAguaBase.darker());
                    g2.fillPolygon(frenteVeredas);

                    // Agua en el tramo central bajo vereda (0..15 cm)
                    Polygon frenteCentro = crearFrenteTransversal(p3, -1.00, 1.00, 0.0, 15.0, zCer);
                    g2.setColor(colorAguaBase.darker());
                    g2.fillPolygon(frenteCentro);

                    dibujarOndasSuperficie(g2, p3, -1.45, 1.45, aguaClampCm, zLej + 0.08, zCer - 0.05);
                }
            }

            // 7. Regla métrica vertical acoplada 1:1 en el sardinel/fachada derecha en primer plano
            dibujarReglaPerspectivaSuelo(g2, p3, 1.72, 0.94, alturaCm,
                    alerta != null ? alerta.getSeveridad() : NivelSeveridad.VERDE_NORMAL, false);
        }

        private void dibujarEscenaQuebradaMontana3D(
                Graphics2D g2, int x, int y, int w, int h,
                EntidadTerritorial ent, RegistroHidroClimatico reg, AlertaEmergencia alerta,
                double alturaCm) {

            int yHoriz = (int) Math.round(h * 0.36);
            int yBase = h - 14;
            double lluvia = (reg != null) ? reg.getPrecipitacionPluvialMm() : 0.0;
            double api = (reg != null) ? reg.getSaturacionAntecedenteSueloAPI() : 25.0;
            ProyectorSuelo3D p3 = new ProyectorSuelo3D(x, w, yHoriz, yBase);

            dibujarCieloYHorizonte(g2, x, y, w, yHoriz, lluvia);

            // Cumbres andinas encima del horizonte
            Polygon sierra = new Polygon(
                    new int[]{x, x + w / 6, x + (int) (w * 0.36), x + (int) (w * 0.62), x + (int) (w * 0.84), x + w, x + w, x},
                    new int[]{yHoriz, yHoriz - 44, yHoriz - 12, yHoriz - 56, yHoriz - 20, yHoriz - 6, yHoriz + 2, yHoriz + 2},
                    8);
            g2.setColor(new Color(32, 48, 62));
            g2.fillPolygon(sierra);

            g2.setColor(new Color(28, 36, 48));
            g2.fillRect(x, yHoriz, w, h - yHoriz);

            double zLej = 0.22;
            double zCer = 1.00;

            // Ladera izquierda y carretera andina elevada (cm = 18 sobre cauce)
            Color colorTalud = TemaVisualSIHC.interpolarColor(
                    new Color(78, 92, 60), new Color(126, 62, 34), Math.min(1.0, api / 90.0));
            Polygon laderaIzq = crearQuadSuelo(p3, -1.95, -1.05, 55.0, zLej, zCer);
            g2.setColor(colorTalud);
            g2.fillPolygon(laderaIzq);

            Polygon pistaMontana = crearQuadSuelo(p3, -1.05, -0.05, 22.0, zLej, zCer);
            g2.setColor(new Color(45, 55, 72));
            g2.fillPolygon(pistaMontana);

            // Muro de contención / sardinel junto a quebrada (cm = 0..22)
            Polygon muro = crearParedLateral(p3, -0.05, 0.0, 24.0, zLej, zCer);
            g2.setColor(new Color(148, 163, 184));
            g2.fillPolygon(muro);

            // Fondo del cauce de la quebrada (cm = -18..0) y ladera derecha
            Polygon lechoQuebrada = crearQuadSuelo(p3, -0.05, 1.40, -10.0, zLej, zCer);
            g2.setColor(new Color(52, 56, 66));
            g2.fillPolygon(lechoQuebrada);

            Polygon taludDer = new Polygon(
                    new int[]{p3.pxX(1.40, zLej), p3.pxX(2.05, zLej), p3.pxX(2.05, zCer), p3.pxX(1.40, zCer)},
                    new int[]{p3.pxY(120.0, zLej), p3.pxY(150.0, zLej), p3.pxY(150.0, zCer), p3.pxY(-10.0, zCer)},
                    4);
            g2.setColor(colorTalud.darker());
            g2.fillPolygon(taludDer);

            // Vivienda rural sobre terraza segura izquierda (cm = 22)
            dibujarEdificio3D(g2, p3, false, 0.45, 0.72, 190.0,
                    new Color(226, 232, 240), new Color(180, 83, 9));

            // Puente carretero transversal en profundidad media (z = 0.44..0.52)
            Polygon tableroPuente = crearQuadSuelo(p3, -0.10, 1.48, 42.0, 0.44, 0.52);
            g2.setColor(new Color(148, 163, 184));
            g2.fillPolygon(tableroPuente);
            g2.setColor(new Color(250, 204, 21));
            g2.drawLine(p3.pxX(-0.08, 0.52), p3.pxY(46.0, 0.52), p3.pxX(1.46, 0.52), p3.pxY(46.0, 0.52));

            // Flujo de agua/huaico dentro de la quebrada, desbordando a la pista solo si alturaCm > 24 cm
            if (alturaCm >= 0.15) {
                double nivelTorrente = Math.min(135.0, alturaCm);
                Color colFlujo = TemaVisualSIHC.interpolarColor(
                        new Color(56, 189, 248, 175),
                        new Color(146, 64, 14, 215),
                        Math.min(1.0, (api + ent.getPendienteTerrenoPorcentaje()) / 95.0));

                double xMinFlujo = (nivelTorrente > 24.0) ? -1.05 : -0.05;
                Polygon laminaTorrente = crearQuadSuelo(p3, xMinFlujo, 1.42, nivelTorrente, zLej, zCer);
                g2.setColor(colFlujo);
                g2.fillPolygon(laminaTorrente);

                Polygon frenteTorrente = crearFrenteTransversal(p3, xMinFlujo, 1.42, -10.0, nivelTorrente, zCer);
                g2.setColor(colFlujo.darker());
                g2.fillPolygon(frenteTorrente);

                dibujarOndasSuperficie(g2, p3, 0.05, 1.25, nivelTorrente, zLej + 0.08, zCer - 0.04);
            }

            dibujarReglaPerspectivaSuelo(g2, p3, 1.48, 0.94, alturaCm,
                    alerta != null ? alerta.getSeveridad() : NivelSeveridad.VERDE_NORMAL, true);
        }

        private void dibujarCieloYHorizonte(Graphics2D g2, int x, int y, int w, int yHoriz, double lluvia) {
            Color cieloTop = (lluvia < 0.2)
                    ? new Color(16, 40, 74)
                    : TemaVisualSIHC.interpolarColor(new Color(22, 38, 60), new Color(18, 22, 34),
                            Math.min(1.0, lluvia / 120.0));
            Color cieloHoriz = (lluvia < 0.2)
                    ? new Color(38, 76, 118)
                    : TemaVisualSIHC.interpolarColor(new Color(38, 52, 72), new Color(36, 42, 56),
                            Math.min(1.0, lluvia / 120.0));
            g2.setPaint(new GradientPaint(x, y, cieloTop, x, yHoriz, cieloHoriz));
            g2.fillRect(x, y, w, yHoriz - y);

            if (lluvia < 0.2) {
                g2.setColor(TemaVisualSIHC.colorConAlfa(new Color(253, 224, 71), 45));
                g2.fillOval(x + w - 110, y + 18, 56, 56);
                g2.setColor(TemaVisualSIHC.colorConAlfa(new Color(253, 224, 71), 165));
                g2.fillOval(x + w - 95, y + 33, 26, 26);
            } else {
                int cantNubes = Math.min(6, 2 + (int) (lluvia / 25.0));
                g2.setColor(TemaVisualSIHC.colorConAlfa(new Color(51, 65, 85), 175));
                for (int c = 0; c < cantNubes; c++) {
                    int cx = x + (int) (w * (0.14 + c * 0.16));
                    int cy = y + 28 + (c % 2) * 14;
                    g2.fillOval(cx, cy, 80, 28);
                    g2.fillOval(cx + 20, cy - 10, 50, 26);
                }
            }
        }

        private static Polygon crearQuadSuelo(
                ProyectorSuelo3D p3, double xIzq, double xDer, double alturaCm, double zLej, double zCer) {
            return new Polygon(
                    new int[]{p3.pxX(xIzq, zLej), p3.pxX(xDer, zLej), p3.pxX(xDer, zCer), p3.pxX(xIzq, zCer)},
                    new int[]{p3.pxY(alturaCm, zLej), p3.pxY(alturaCm, zLej),
                            p3.pxY(alturaCm, zCer), p3.pxY(alturaCm, zCer)},
                    4);
        }

        private static Polygon crearParedLateral(
                ProyectorSuelo3D p3, double xPos, double altInfCm, double altSupCm, double zLej, double zCer) {
            return new Polygon(
                    new int[]{p3.pxX(xPos, zLej), p3.pxX(xPos, zCer), p3.pxX(xPos, zCer), p3.pxX(xPos, zLej)},
                    new int[]{p3.pxY(altSupCm, zLej), p3.pxY(altSupCm, zCer),
                            p3.pxY(altInfCm, zCer), p3.pxY(altInfCm, zLej)},
                    4);
        }

        private static Polygon crearFrenteTransversal(
                ProyectorSuelo3D p3, double xIzq, double xDer, double altInfCm, double altSupCm, double zPos) {
            return new Polygon(
                    new int[]{p3.pxX(xIzq, zPos), p3.pxX(xDer, zPos), p3.pxX(xDer, zPos), p3.pxX(xIzq, zPos)},
                    new int[]{p3.pxY(altSupCm, zPos), p3.pxY(altSupCm, zPos),
                            p3.pxY(altInfCm, zPos), p3.pxY(altInfCm, zPos)},
                    4);
        }

        private void dibujarEdificio3D(
                Graphics2D g2, ProyectorSuelo3D p3, boolean ladoDerecho,
                double zLej, double zCer, double alturaCm,
                Color colFachada, Color colTecho) {
            double xInterno = ladoDerecho ? 1.66 : -1.66;
            double xExterno = ladoDerecho ? 2.55 : -2.55;
            double baseCm = 15.0;
            double topeCm = baseCm + alturaCm;

            // Cara lateral orientada hacia la calle
            Polygon lateral = crearParedLateral(p3, xInterno, baseCm, topeCm, zLej, zCer);
            g2.setColor(colFachada.darker());
            g2.fillPolygon(lateral);
            g2.setColor(new Color(15, 23, 42, 85));
            g2.drawPolygon(lateral);

            // Zócalo inferior (15..42 cm)
            Polygon zocalo = crearParedLateral(p3, xInterno, baseCm, 42.0, zLej, zCer);
            g2.setColor(new Color(100, 116, 139));
            g2.fillPolygon(zocalo);

            // Cara frontal mirando al observador en zCer
            double xIzq = Math.min(xInterno, xExterno);
            double xDer = Math.max(xInterno, xExterno);
            Polygon frente = crearFrenteTransversal(p3, xIzq, xDer, baseCm, topeCm, zCer);
            g2.setColor(colFachada);
            g2.fillPolygon(frente);
            g2.setColor(new Color(15, 23, 42, 100));
            g2.drawPolygon(frente);

            // Techo en perspectiva
            Polygon techo = crearQuadSuelo(p3, xIzq, xDer, topeCm, zLej, zCer);
            g2.setColor(colTecho);
            g2.fillPolygon(techo);

            // Puerta en cara lateral (z medio) y ventanas superiores
            double zMidA = zLej + (zCer - zLej) * 0.35;
            double zMidB = zLej + (zCer - zLej) * 0.65;
            Polygon puerta = crearParedLateral(p3, xInterno, baseCm + 5.0, baseCm + 125.0, zMidA, zMidB);
            g2.setColor(new Color(71, 85, 105));
            g2.fillPolygon(puerta);

            if (alturaCm >= 210.0) {
                Polygon vent1 = crearParedLateral(p3, xInterno, baseCm + 145.0, baseCm + 205.0, zLej + 0.04, zMidA);
                Polygon vent2 = crearParedLateral(p3, xInterno, baseCm + 145.0, baseCm + 205.0, zMidB, zCer - 0.04);
                g2.setColor(new Color(56, 189, 248, 170));
                g2.fillPolygon(vent1);
                g2.fillPolygon(vent2);
            }
        }

        private void dibujarArbolYPoste(Graphics2D g2, ProyectorSuelo3D p3, double xPos, double zPos) {
            int gx = p3.pxX(xPos, zPos);
            int gyBase = p3.pxY(15.0, zPos);
            int altoPoste = Math.max(26, (int) Math.round(145.0 * p3.pxPorCmFg * zPos));
            g2.setColor(new Color(148, 163, 184));
            g2.setStroke(new BasicStroke(Math.max(1.2f, (float) (2.2 * zPos))));
            g2.drawLine(gx, gyBase, gx, gyBase - altoPoste);
            g2.setColor(new Color(254, 240, 138, 190));
            int radLuz = Math.max(3, (int) Math.round(6 * zPos));
            g2.fillOval(gx - radLuz / 2, gyBase - altoPoste - radLuz / 2, radLuz, radLuz);
            g2.setStroke(new BasicStroke(1.0f));
        }

        private void dibujarVehiculo3D(Graphics2D g2, ProyectorSuelo3D p3, double xCentro, double zPos) {
            int cx = p3.pxX(xCentro, zPos);
            int cy = p3.pxY(0.0, zPos);
            int vw = Math.max(28, (int) Math.round(64 * zPos));
            int vh = Math.max(12, (int) Math.round(24 * zPos));
            g2.setColor(new Color(226, 232, 240));
            g2.fillRoundRect(cx - vw / 2, cy - vh, vw, vh - 4, 6, 6);
            g2.setColor(new Color(56, 189, 248, 165));
            g2.fillRoundRect(cx - vw / 3, cy - vh - vh / 3, (vw * 2) / 3, vh / 2, 4, 4);
            g2.setColor(new Color(15, 23, 42));
            int rw = Math.max(6, (int) Math.round(11 * zPos));
            g2.fillOval(cx - vw / 2 + 5, cy - rw + 2, rw, rw);
            g2.fillOval(cx + vw / 2 - rw - 5, cy - rw + 2, rw, rw);
        }

        private void dibujarOndasSuperficie(
                Graphics2D g2, ProyectorSuelo3D p3,
                double xMin, double xMax, double alturaCm, double zLej, double zCer) {
            g2.setColor(new Color(224, 242, 254, 145));
            g2.setStroke(new BasicStroke(1.5f));
            for (int r = 0; r < 5; r++) {
                double z = zLej + ((r + 0.4) / 5.0) * (zCer - zLej);
                double dx = Math.sin(faseAnimacion + r * 1.1) * 0.08;
                int x1 = p3.pxX(xMin + dx, z);
                int x2 = p3.pxX(xMax + dx, z);
                int yPos = p3.pxY(alturaCm, z);
                g2.drawLine(x1, yPos, (x1 + x2) / 2 - 8, yPos);
                g2.drawLine((x1 + x2) / 2 + 8, yPos, x2, yPos);
            }
            g2.setStroke(new BasicStroke(1.0f));
        }

        private void dibujarReglaPerspectivaSuelo(
                Graphics2D g2, ProyectorSuelo3D p3,
                double xPos, double zPos, double alturaCm, NivelSeveridad sev, boolean esMontana) {
            int rx = p3.pxX(xPos, zPos);
            int yCero = p3.pxY(0.0, zPos);
            int y15 = p3.pxY(15.0, zPos);
            int y50 = p3.pxY(50.0, zPos);
            int y100 = p3.pxY(100.0, zPos);

            int alto = Math.max(60, yCero - y100);
            g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.FONDO_TARJETA, 232));
            g2.fillRoundRect(rx - 8, y100 - 20, 74, alto + 34, 8, 8);
            g2.setColor(TemaVisualSIHC.BORDE_SUTIL);
            g2.drawRoundRect(rx - 8, y100 - 20, 74, alto + 34, 8, 8);

            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 9));
            g2.setColor(TemaVisualSIHC.TEXTO_PRIMARIO);
            g2.drawString(esMontana ? "CAUCE (cm)" : "NIVEL VÍA", rx - 3, y100 - 6);

            g2.setColor(TemaVisualSIHC.COLOR_VERDE);
            g2.fillRect(rx, y15, 7, yCero - y15);
            g2.setColor(TemaVisualSIHC.COLOR_AMARILLO);
            g2.fillRect(rx, y50, 7, y15 - y50);
            g2.setColor(TemaVisualSIHC.COLOR_ROJO);
            g2.fillRect(rx, y100, 7, y50 - y100);

            g2.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 9));
            g2.setColor(TemaVisualSIHC.TEXTO_SECUNDARIO);
            g2.drawString("100 Crít.", rx + 10, y100 + 4);
            g2.drawString("50 Puerta", rx + 10, y50 + 4);
            g2.drawString("15 Vereda", rx + 10, y15 + 4);
            g2.drawString("0 Pista", rx + 10, yCero + 4);

            double alturaClamped = Math.max(0.0, Math.min(115.0, alturaCm));
            int yAguja = p3.pxY(alturaClamped, zPos);
            g2.setColor(TemaVisualSIHC.colorPorSeveridad(sev));
            g2.setStroke(new BasicStroke(2.2f));
            g2.drawLine(rx - 7, yAguja, rx + 10, yAguja);
            g2.fillOval(rx - 9, yAguja - 4, 8, 8);
            g2.setStroke(new BasicStroke(1.0f));
        }

        private void dibujarLluviaAnimada(Graphics2D g2, int x, int y, int w, int h, double lluviaMm) {
            int cantidad = Math.min(MAX_GOTAS, Math.max(8, (int) Math.round(lluviaMm * 0.9)));
            int alfa = Math.min(190, 70 + (int) Math.round(lluviaMm * 0.8));
            g2.setColor(new Color(125, 211, 252, alfa));
            g2.setStroke(new BasicStroke(1.3f));
            for (int i = 0; i < cantidad; i++) {
                int gx = x + (int) Math.round(gotaX[i] * (w - 16));
                int gy = y + (int) Math.round(gotaY[i] * (h - 20));
                g2.drawLine(gx, gy, gx - 4, gy + 14);
            }
            g2.setStroke(new BasicStroke(1.0f));
        }

        private void dibujarCilindroVolumetrico3D(
                Graphics2D g2, int x, int y, int w, int h,
                CalculadoraVolumenPluvial calc, NivelSeveridad sev) {

            int padX = 14;
            int centroX = x + w / 2;

            g2.setFont(TemaVisualSIHC.FUENTE_SUBTITULO);
            g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
            String titulo = "VOLUMEN CAPTADO";
            int tw = g2.getFontMetrics().stringWidth(titulo);
            g2.drawString(titulo, centroX - tw / 2, y + 26);

            String[] etiquetasEscala = {"1K L", "10K L", "100K L", "1M L"};
            int anchoPill = Math.max(36, (w - padX * 2 - 12) / 4);
            int xPills = centroX - (anchoPill * 4 + 12) / 2;
            int yPills = y + 36;
            for (int e = 0; e < 4; e++) {
                boolean activo = (calc.getNivelEscala() == (e + 1));
                int px = xPills + e * (anchoPill + 4);
                g2.setColor(activo ? TemaVisualSIHC.INDIGO_ACENTO : TemaVisualSIHC.FONDO_TARJETA);
                g2.fillRoundRect(px, yPills, anchoPill, 18, 6, 6);
                g2.setColor(activo ? TemaVisualSIHC.CIAN_TELEMETRIA : TemaVisualSIHC.BORDE_SUTIL);
                g2.drawRoundRect(px, yPills, anchoPill, 18, 6, 6);

                g2.setFont(new Font(Font.MONOSPACED, Font.BOLD, 10));
                g2.setColor(activo ? Color.WHITE : TemaVisualSIHC.TEXTO_ATENUADO);
                int sw = g2.getFontMetrics().stringWidth(etiquetasEscala[e]);
                g2.drawString(etiquetasEscala[e], px + (anchoPill - sw) / 2, yPills + 13);
            }

            g2.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
            g2.setColor(TemaVisualSIHC.TEXTO_PRIMARIO);
            String nombreNivel = "Escala: " + calc.getNombreTanqueNivel();
            int nw = g2.getFontMetrics().stringWidth(nombreNivel);
            g2.drawString(nombreNivel, centroX - nw / 2, y + 71);

            int cilW = Math.min(130, Math.max(76, w - 92));
            int cilX = centroX - cilW / 2 - 10;
            int cilTopY = y + 92;
            int lecturaH = 128;
            int cilH = Math.max(110, h - cilTopY - lecturaH);
            int cilBotY = cilTopY + cilH;
            int elipseH = 22;

            g2.setColor(new Color(2, 6, 17, 170));
            g2.fillOval(cilX - 6, cilBotY - elipseH / 2 + 6, cilW + 12, elipseH + 4);

            g2.setPaint(new GradientPaint(cilX, 0, new Color(30, 41, 59, 170),
                    cilX + cilW, 0, new Color(15, 23, 42, 200)));
            g2.fillRect(cilX, cilTopY, cilW, cilH);
            g2.fillOval(cilX, cilBotY - elipseH / 2, cilW, elipseH);

            double fracLleno = Math.max(0.0, Math.min(1.0, calc.getPorcentajeLlenadoCilindro() / 100.0));
            if (fracLleno > 0.002) {
                int altoLiquido = Math.max(4, (int) Math.round(fracLleno * cilH));
                int yLiquido = cilBotY - altoLiquido;

                Color colorBaseAgua = (sev == NivelSeveridad.ROJO_EMERGENCIA_CRITICA)
                        ? new Color(14, 165, 233)
                        : TemaVisualSIHC.CIAN_TELEMETRIA;
                Paint aguaGrad = new GradientPaint(
                        cilX, yLiquido, colorBaseAgua,
                        cilX + cilW, cilBotY, colorBaseAgua.darker().darker());
                g2.setPaint(aguaGrad);
                g2.fillRect(cilX + 2, yLiquido, cilW - 4, altoLiquido);
                g2.fillOval(cilX + 2, cilBotY - elipseH / 2, cilW - 4, elipseH);

                g2.setColor(colorBaseAgua.brighter());
                g2.fillOval(cilX + 2, yLiquido - elipseH / 2, cilW - 4, elipseH);
                g2.setColor(new Color(224, 242, 254, 190));
                g2.drawOval(cilX + 2, yLiquido - elipseH / 2, cilW - 4, elipseH);
            }

            g2.setPaint(new GradientPaint(cilX + 10, 0, new Color(255, 255, 255, 42),
                    cilX + 28, 0, new Color(255, 255, 255, 0)));
            g2.fillRect(cilX + 8, cilTopY + 4, 20, cilH - 4);

            g2.setColor(new Color(148, 163, 184, 190));
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawLine(cilX, cilTopY, cilX, cilBotY);
            g2.drawLine(cilX + cilW, cilTopY, cilX + cilW, cilBotY);
            g2.draw(new Arc2D.Double(cilX, cilBotY - elipseH / 2.0, cilW, elipseH, 180, 180, Arc2D.OPEN));
            g2.drawOval(cilX, cilTopY - elipseH / 2, cilW, elipseH);
            g2.setStroke(new BasicStroke(1.0f));

            double topeL = calc.getCapacidadTopeLitros();
            g2.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
            for (int t = 0; t <= 4; t++) {
                double fr = t / 4.0;
                int ty = cilBotY - (int) Math.round(fr * cilH);
                g2.setColor(TemaVisualSIHC.TEXTO_SECUNDARIO);
                g2.drawLine(cilX + cilW - 8, ty, cilX + cilW + 5, ty);
                double valorMarca = topeL * fr;
                String txtMarca = formatearLitrosCompactos(valorMarca);
                g2.drawString(txtMarca, cilX + cilW + 8, ty + 4);
            }

            int bx = x + padX;
            int by = cilBotY + 18;
            int bw = w - padX * 2;
            int bh = h - by - 10;
            g2.setColor(TemaVisualSIHC.FONDO_TARJETA);
            g2.fillRoundRect(bx, by, bw, Math.max(82, bh), 8, 8);
            g2.setColor(TemaVisualSIHC.BORDE_SUTIL);
            g2.drawRoundRect(bx, by, bw, Math.max(82, bh), 8, 8);

            g2.setFont(TemaVisualSIHC.FUENTE_MONO_NEGRITA);
            g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
            String litrosTexto = TemaVisualSIHC.formatearEntero((int) Math.round(calc.getLitrosAcumulados()))
                    + " L  |  " + TemaVisualSIHC.formatearDecimal(calc.getMetrosCubicosAcumulados(), 2) + " m³";
            int lw = g2.getFontMetrics().stringWidth(litrosTexto);
            g2.drawString(litrosTexto, x + w / 2 - lw / 2, by + 20);

            g2.setFont(TemaVisualSIHC.FUENTE_MONO);
            g2.setColor(TemaVisualSIHC.TEXTO_PRIMARIO);
            String m3Texto = "Llenado: "
                    + TemaVisualSIHC.formatearDecimal(calc.getPorcentajeLlenadoCilindro(), 0)
                    + "%  (Tope " + formatearLitrosCompactos(calc.getCapacidadTopeLitros()) + ")";
            int mw = g2.getFontMetrics().stringWidth(m3Texto);
            g2.drawString(m3Texto, x + w / 2 - mw / 2, by + 39);

            g2.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
            g2.setColor(TemaVisualSIHC.TEXTO_SECUNDARIO);
            String equiv = TemaVisualSIHC.formatearDecimal(calc.getEquivalenciaUnidades(), 2)
                    + " " + calc.getEtiquetaUnidadAnalogia();
            int ew = g2.getFontMetrics().stringWidth(equiv);
            g2.drawString(equiv, x + w / 2 - ew / 2, by + 58);

            dibujarMiniIconosTanques(g2, x + w / 2, by + 68, calc.getEquivalenciaUnidades());
        }

        private void dibujarMiniIconosTanques(Graphics2D g2, int centroX, int y, double unidades) {
            int maxIconos = 5;
            int anchoTot = maxIconos * 18 - 4;
            int sx = centroX - anchoTot / 2;
            for (int i = 0; i < maxIconos; i++) {
                double llenadoIcono = Math.max(0.0, Math.min(1.0, unidades - i));
                int ix = sx + i * 18;
                g2.setColor(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
                g2.fillRoundRect(ix, y, 14, 16, 4, 4);
                if (llenadoIcono > 0.02) {
                    int fillH = Math.max(2, (int) Math.round(llenadoIcono * 14));
                    g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
                    g2.fillRect(ix + 1, y + 15 - fillH, 12, fillH);
                }
                g2.setColor(TemaVisualSIHC.BORDE_SUTIL);
                g2.drawRoundRect(ix, y, 14, 16, 4, 4);
            }
        }

        private static String formatearLitrosCompactos(double litros) {
            if (litros >= 999999.0) {
                return "1M L";
            }
            if (litros >= 1000.0) {
                return TemaVisualSIHC.formatearEntero((int) Math.round(litros / 1000.0)) + "K L";
            }
            return TemaVisualSIHC.formatearEntero((int) Math.round(litros)) + " L";
        }
    }
}
