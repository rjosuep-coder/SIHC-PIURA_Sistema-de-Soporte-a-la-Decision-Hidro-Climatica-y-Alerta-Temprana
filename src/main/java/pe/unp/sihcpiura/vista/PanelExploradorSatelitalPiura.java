package pe.unp.sihcpiura.vista;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Line2D;
import java.awt.image.BufferedImage;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.Timer;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;

import pe.unp.sihcpiura.datos.CartografiaSatelitalPiura;
import pe.unp.sihcpiura.estructuras.ListaEvolucionDiaria;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.modelo.AlertaEmergencia;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.EstacionAnual;
import pe.unp.sihcpiura.modelo.NivelJerarquia;
import pe.unp.sihcpiura.modelo.NivelSeveridad;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;
import pe.unp.sihcpiura.motor.ControladorSimulacionPiura;
import pe.unp.sihcpiura.motor.EstadoDiaSimulado;
import pe.unp.sihcpiura.motor.ParametrosSimulacion;

/**
 * Explorador cartográfico satelital 4:3 de 3 niveles limpios para la Región Piura:
 * <ul>
 *   <li><b>Nivel 1:</b> Mapa Satelital Regional de Piura (8 Provincias INEI).</li>
 *   <li><b>Nivel 2:</b> Mapa Satelital de la Provincia seleccionada y todos sus distritos sin solapamiento.</li>
 *   <li><b>Nivel 3:</b> Simulación 3D de la Ciudad/Distrito + Cilindro Volumétrico (1,000 L a 1,000,000 L).</li>
 * </ul>
 * En modo {@code Simulador Día a Día}, incluye una barra cronológica interactiva con selector
 * directo de {@code Día X} ({@code < Día Ant.}, {@code Ir al Día}, {@code Día Sig. >}, pista
 * clicable y reproducción con pausa sin reiniciar).
 *
 * @author RJp
 */
public final class PanelExploradorSatelitalPiura extends JPanel {

    private static final long serialVersionUID = 1L;

    public static final int NIVEL_REGIONAL = 1;
    public static final int NIVEL_PROVINCIAL = 2;
    public static final int NIVEL_DISTRITAL_3D = 3;

    private static final String TARJETA_MAPA_SATELITAL = "MAPA_SATELITAL";
    private static final String TARJETA_ESCENA_LOCAL_3D = "ESCENA_LOCAL_3D";

    private final transient ControladorSimulacionPiura controlador;
    private final transient EscuchaSeleccionTerritorio escuchaSeleccion;
    private final transient CartografiaSatelitalPiura cartografia;
    private transient Runnable escuchaCambioDia;
    private transient Runnable accionEditarDia1;

    private int nivelActual = NIVEL_REGIONAL;
    private transient NodoArbolTerritorial nodoProvinciaActual;

    // Fila 1 de encabezado (Navegación pura de 3 niveles)
    private final JButton botonVolver;
    private final JLabel etiquetaRuta;

    // Barra cronológica Día 1..30 / 90 con selector directo Día X
    private final JPanel barraLineaTiempo;
    private final JLabel etiquetaCronologiaDia;
    private final JLabel etiquetaResumenMetDia;
    private final JButton botonPlayPausa;
    private final JButton botonDiaAnterior;
    private final JComboBox<String> comboIrAlDia;
    private final JButton botonDiaSiguiente;
    private final JSlider sliderDiaEvolucion;
    private final JButton botonDia1;
    private final JButton botonEditarDia1;

    private final Timer temporizadorReproduccion;
    private boolean reproduccionActiva = false;
    private boolean actualizandoControlesDia = false;
    private int ultimoTamanioComboDias = -1;
    private String ultimaClavePeriodo = "";

    private final CardLayout cardLayout;
    private final JPanel panelTarjetas;
    private final LienzoMapaSatelital lienzoMapa;
    private final PanelEscenaImpactoLocal3D panelEscena3D;

    private final JPanel barraPieMapa;
    private final JLabel etiquetaEstadoHover;

    /**
     * Construye el explorador cartográfico satelital 4:3 de 3 niveles.
     *
     * @param controlador controlador central de simulación.
     * @param escuchaSeleccion receptor al seleccionar una provincia o distrito.
     */
    public PanelExploradorSatelitalPiura(
            ControladorSimulacionPiura controlador,
            EscuchaSeleccionTerritorio escuchaSeleccion) {
        this(controlador, escuchaSeleccion, new CartografiaSatelitalPiura());
    }

    /**
     * Construye el explorador compartiendo una instancia ya cargada de {@link CartografiaSatelitalPiura}.
     *
     * @param controlador controlador central de simulación.
     * @param escuchaSeleccion receptor al seleccionar una provincia o distrito.
     * @param cartografia cargador de mapas Esri 1000x750 y límites INEI.
     */
    public PanelExploradorSatelitalPiura(
            ControladorSimulacionPiura controlador,
            EscuchaSeleccionTerritorio escuchaSeleccion,
            CartografiaSatelitalPiura cartografia) {
        this.controlador = controlador;
        this.escuchaSeleccion = escuchaSeleccion;
        this.cartografia = (cartografia != null) ? cartografia : new CartografiaSatelitalPiura();

        setLayout(new BorderLayout(0, 0));
        setBackground(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
        setOpaque(true);

        JPanel panelEncabezado = new JPanel();
        panelEncabezado.setLayout(new BoxLayout(panelEncabezado, BoxLayout.Y_AXIS));
        panelEncabezado.setBackground(TemaVisualSIHC.FONDO_TARJETA);

        // Fila 1: Navegación 3 niveles (Nivel 1 Piura -> Nivel 2 Provincia -> Nivel 3 3D)
        JPanel barraNavegacion = new JPanel(new BorderLayout(10, 0));
        barraNavegacion.setBackground(TemaVisualSIHC.FONDO_TARJETA);
        barraNavegacion.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, TemaVisualSIHC.BORDE_SUTIL),
                BorderFactory.createEmptyBorder(6, 10, 6, 10)));

        this.botonVolver = new JButton("<- Volver al Mapa de Piura");
        TemaVisualSIHC.estilizarBoton(botonVolver, TemaVisualSIHC.INDIGO_ACENTO);
        botonVolver.setVisible(false);
        botonVolver.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                manejarVolver();
            }
        });
        barraNavegacion.add(botonVolver, BorderLayout.WEST);

        this.etiquetaRuta = new JLabel(
                "Nivel 1: Mapa Satelital Regional de Piura (8 Provincias)");
        this.etiquetaRuta.setFont(TemaVisualSIHC.FUENTE_SUBTITULO);
        this.etiquetaRuta.setForeground(TemaVisualSIHC.CIAN_TELEMETRIA);
        barraNavegacion.add(etiquetaRuta, BorderLayout.CENTER);

        panelEncabezado.add(barraNavegacion);

        // Barra cronológica interactiva (visible en Simulador Día a Día)
        this.barraLineaTiempo = new JPanel();
        this.barraLineaTiempo.setLayout(new BoxLayout(barraLineaTiempo, BoxLayout.Y_AXIS));
        this.barraLineaTiempo.setBackground(new Color(17, 27, 45));
        this.barraLineaTiempo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, TemaVisualSIHC.BORDE_SUTIL),
                BorderFactory.createEmptyBorder(5, 10, 5, 10)));

        // Sub-fila A: Banner cronológico claro
        JPanel filaBanner = new JPanel(new BorderLayout(8, 0));
        filaBanner.setOpaque(false);
        this.etiquetaCronologiaDia = new JLabel(
                "DÍA 1 DE 30  |  Fecha: 1 de Noviembre  |  Mes: Noviembre  |  Estación: Primavera");
        this.etiquetaCronologiaDia.setFont(TemaVisualSIHC.FUENTE_ETIQUETA_NEGRITA);
        this.etiquetaCronologiaDia.setForeground(TemaVisualSIHC.TEXTO_PRIMARIO);

        this.etiquetaResumenMetDia = new JLabel("Lluvia media: 0.0 mm/día  |  Suelo medio: 18%");
        this.etiquetaResumenMetDia.setFont(TemaVisualSIHC.FUENTE_MONO_NEGRITA);
        this.etiquetaResumenMetDia.setForeground(TemaVisualSIHC.CIAN_TELEMETRIA);

        filaBanner.add(etiquetaCronologiaDia, BorderLayout.WEST);
        filaBanner.add(etiquetaResumenMetDia, BorderLayout.EAST);

        // Sub-fila B: Reproducir/Pausar, < Día Ant., Ir al Día X, Día Sig. >, Pista clicable, |<< Día 1, Editar Día 1
        JPanel filaControlesDia = new JPanel(new BorderLayout(8, 0));
        filaControlesDia.setOpaque(false);

        JPanel grupoNavDia = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        grupoNavDia.setOpaque(false);

        this.botonPlayPausa = new JButton("Reproducir >");
        TemaVisualSIHC.estilizarBoton(botonPlayPausa, TemaVisualSIHC.INDIGO_ACENTO);
        botonPlayPausa.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                alternarReproduccionDiaria();
            }
        });

        this.botonDiaAnterior = new JButton("< Día Ant.");
        TemaVisualSIHC.estilizarBoton(botonDiaAnterior, TemaVisualSIHC.FONDO_TARJETA);
        botonDiaAnterior.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                retrocederUnDia();
            }
        });

        JLabel lblIrA = new JLabel("Ir al Día:");
        lblIrA.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        lblIrA.setForeground(TemaVisualSIHC.TEXTO_SECUNDARIO);

        this.comboIrAlDia = new JComboBox<String>(new String[]{"Día 1"});
        TemaVisualSIHC.estilizarCombo(comboIrAlDia);
        comboIrAlDia.setPreferredSize(new Dimension(136, 26));
        comboIrAlDia.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (actualizandoControlesDia) {
                    return;
                }
                int idx = comboIrAlDia.getSelectedIndex();
                if (idx >= 0) {
                    pausarReproduccion();
                    seleccionarDiaDesdeLineaTiempo(idx + 1);
                }
            }
        });

        this.botonDiaSiguiente = new JButton("Día Sig. >");
        TemaVisualSIHC.estilizarBoton(botonDiaSiguiente, TemaVisualSIHC.FONDO_TARJETA);
        botonDiaSiguiente.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                avanzarUnDia();
            }
        });

        grupoNavDia.add(botonPlayPausa);
        grupoNavDia.add(botonDiaAnterior);
        grupoNavDia.add(lblIrA);
        grupoNavDia.add(comboIrAlDia);
        grupoNavDia.add(botonDiaSiguiente);

        // Pista clicable Día 1..N
        this.sliderDiaEvolucion = new JSlider(1, 30, 1);
        TemaVisualSIHC.estilizarSlider(sliderDiaEvolucion);
        sliderDiaEvolucion.setPreferredSize(new Dimension(140, 26));
        sliderDiaEvolucion.setToolTipText("Haga clic o arrastre a cualquier Día X del período");
        sliderDiaEvolucion.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                pausarReproduccion();
                int min = sliderDiaEvolucion.getMinimum();
                int max = sliderDiaEvolucion.getMaximum();
                int pad = 10;
                int trackW = Math.max(20, sliderDiaEvolucion.getWidth() - pad * 2);
                double frac = Math.max(0.0, Math.min(1.0, (double) (e.getX() - pad) / trackW));
                int diaClic = min + (int) Math.round(frac * (max - min));
                if (diaClic != sliderDiaEvolucion.getValue()) {
                    sliderDiaEvolucion.setValue(diaClic);
                }
            }
        });
        sliderDiaEvolucion.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                if (actualizandoControlesDia) {
                    return;
                }
                pausarReproduccion();
                seleccionarDiaDesdeLineaTiempo(sliderDiaEvolucion.getValue());
            }
        });

        JPanel grupoAccionesDia = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 2));
        grupoAccionesDia.setOpaque(false);

        this.botonDia1 = new JButton("|<< Día 1");
        TemaVisualSIHC.estilizarBoton(botonDia1, TemaVisualSIHC.FONDO_TARJETA);
        botonDia1.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                pausarReproduccion();
                seleccionarDiaDesdeLineaTiempo(1);
            }
        });

        this.botonEditarDia1 = new JButton("Editar Día 1");
        TemaVisualSIHC.estilizarBoton(botonEditarDia1, TemaVisualSIHC.FONDO_TARJETA_ELEVADA);
        botonEditarDia1.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                pausarReproduccion();
                if (accionEditarDia1 != null) {
                    accionEditarDia1.run();
                }
            }
        });

        grupoAccionesDia.add(botonDia1);
        grupoAccionesDia.add(botonEditarDia1);

        filaControlesDia.add(grupoNavDia, BorderLayout.WEST);
        filaControlesDia.add(sliderDiaEvolucion, BorderLayout.CENTER);
        filaControlesDia.add(grupoAccionesDia, BorderLayout.EAST);

        barraLineaTiempo.add(filaBanner);
        barraLineaTiempo.add(filaControlesDia);
        panelEncabezado.add(barraLineaTiempo);
        add(panelEncabezado, BorderLayout.NORTH);

        // Tarjetas centrales (solo Nivel 1/2 Satelital y Nivel 3 Escena 3D)
        this.cardLayout = new CardLayout();
        this.panelTarjetas = new JPanel(cardLayout);
        this.panelTarjetas.setBackground(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);

        this.lienzoMapa = new LienzoMapaSatelital();
        this.panelEscena3D = new PanelEscenaImpactoLocal3D(controlador);

        panelTarjetas.add(lienzoMapa, TARJETA_MAPA_SATELITAL);
        panelTarjetas.add(panelEscena3D, TARJETA_ESCENA_LOCAL_3D);
        add(panelTarjetas, BorderLayout.CENTER);

        // Pie fijo para los niveles satelitales 1 y 2 (SOUTH)
        this.barraPieMapa = new JPanel(new BorderLayout(10, 0));
        this.barraPieMapa.setBackground(TemaVisualSIHC.FONDO_TARJETA);
        this.barraPieMapa.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, TemaVisualSIHC.BORDE_SUTIL),
                BorderFactory.createEmptyBorder(5, 12, 5, 12)));

        this.etiquetaEstadoHover = new JLabel(
                "Haga clic sobre una provincia en el mapa satelital para inspeccionar sus distritos.");
        this.etiquetaEstadoHover.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        this.etiquetaEstadoHover.setForeground(TemaVisualSIHC.TEXTO_SECUNDARIO);
        barraPieMapa.add(etiquetaEstadoHover, BorderLayout.CENTER);

        JLabel leyenda = new JLabel(
                "<html><span style='color:#22C55E'>● Normal</span>&nbsp;&nbsp;"
                + "<span style='color:#EAB308'>● Precaución</span>&nbsp;&nbsp;"
                + "<span style='color:#F97316'>● Peligro</span>&nbsp;&nbsp;"
                + "<span style='color:#EF4444'>● Emergencia</span></html>");
        leyenda.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        barraPieMapa.add(leyenda, BorderLayout.EAST);

        add(barraPieMapa, BorderLayout.SOUTH);

        this.temporizadorReproduccion = new Timer(450, new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                avanzarDiaReproduccion();
            }
        });

        mostrarNivelRegional();
        sincronizarBarraTemporal();
    }

    /**
     * Registra acción ejecutada cada vez que cambia el día activo desde la línea temporal.
     *
     * @param escucha callback de sincronización.
     */
    public void setEscuchaCambioDia(Runnable escucha) {
        this.escuchaCambioDia = escucha;
    }

    /**
     * Registra acción ejecutada al pulsar {@code Editar Día 1} en la línea temporal.
     *
     * @param accion callback para desbloquear los controles del Día 1.
     */
    public void setAccionEditarDia1(Runnable accion) {
        this.accionEditarDia1 = accion;
    }

    /**
     * Registra callback opcional al variar el slider continuo 15 min–12 h en Nivel 3.
     *
     * @param accion callback de duración.
     */
    public void setAccionCambioDuracion(Runnable accion) {
        this.panelEscena3D.setAccionCambioDuracion(accion);
    }

    /**
     * Cambia al Nivel 1: Mapa Satelital Regional de Piura (8 Provincias).
     */
    public void mostrarNivelRegional() {
        this.nivelActual = NIVEL_REGIONAL;
        this.nodoProvinciaActual = null;
        this.lienzoMapa.nodoHover = null;

        this.botonVolver.setVisible(false);
        this.etiquetaRuta.setText(
                "Nivel 1: Mapa Satelital Regional de Piura (8 Provincias) — Clic en una provincia para ver distritos");
        this.etiquetaEstadoHover.setText(
                "Pase el cursor sobre una provincia o haga clic para explorar sus distritos");

        this.barraPieMapa.setVisible(true);
        cardLayout.show(panelTarjetas, TARJETA_MAPA_SATELITAL);
        lienzoMapa.repaint();
    }

    /**
     * Cambia al Nivel 2: Mapa Satelital de la Provincia seleccionada y sus distritos.
     *
     * @param provincia nodo territorial de nivel provincia.
     */
    public void entrarProvincia(NodoArbolTerritorial provincia) {
        if (provincia == null || provincia.getEntidad().getNivel() != NivelJerarquia.PROVINCIA) {
            mostrarNivelRegional();
            return;
        }
        this.nivelActual = NIVEL_PROVINCIAL;
        this.nodoProvinciaActual = provincia;
        this.lienzoMapa.nodoHover = null;

        int cantDistritos = provincia.contarHijosDirectos();
        this.botonVolver.setText("<- Volver al Mapa de Piura");
        this.botonVolver.setVisible(true);
        this.etiquetaRuta.setText("Nivel 2: Provincia de " + provincia.getEntidad().getNombre()
                + " (" + cantDistritos + " Distritos) — Clic en un distrito para abrir Simulación 3D");
        this.etiquetaEstadoHover.setText(
                "Haga clic en un distrito de " + provincia.getEntidad().getNombre()
                + " para ver la simulación 3D de la ciudad y volumen");

        this.barraPieMapa.setVisible(true);
        cardLayout.show(panelTarjetas, TARJETA_MAPA_SATELITAL);
        lienzoMapa.repaint();
    }

    /**
     * Cambia al Nivel 3: Simulación 3D de la Ciudad/Distrito + Cilindro Volumétrico.
     *
     * @param distrito nodo territorial de nivel distrito.
     */
    public void entrarDistrito3D(NodoArbolTerritorial distrito) {
        if (distrito == null || distrito.getEntidad().getNivel() != NivelJerarquia.DISTRITO) {
            return;
        }
        this.nivelActual = NIVEL_DISTRITAL_3D;
        if (distrito.getPadre() != null
                && distrito.getPadre().getEntidad().getNivel() == NivelJerarquia.PROVINCIA) {
            this.nodoProvinciaActual = distrito.getPadre();
        }

        String nombreProv = (nodoProvinciaActual != null)
                ? nodoProvinciaActual.getEntidad().getNombre()
                : "Piura";
        this.botonVolver.setText("<- Volver a " + nombreProv);
        this.botonVolver.setVisible(true);
        this.etiquetaRuta.setText("Nivel 3: Simulación 3D — Distrito de "
                + distrito.getEntidad().getNombre() + " (Prov. " + nombreProv + ")");

        this.barraPieMapa.setVisible(false);
        panelEscena3D.establecerDistrito(distrito);
        panelEscena3D.actualizarDatos();
        cardLayout.show(panelTarjetas, TARJETA_ESCENA_LOCAL_3D);
    }

    /**
     * Retrocede un nivel desde el botón contextual o la barra derecha (Nivel 3 -> Nivel 2 -> Nivel 1).
     */
    public void volverNivelAnterior() {
        manejarVolver();
    }

    /**
     * Navega directamente al nivel apropiado para un nodo territorial.
     *
     * @param nodo nodo territorial (Región, Provincia o Distrito).
     */
    public void navegarANodo(NodoArbolTerritorial nodo) {
        if (nodo == null || nodo.getEntidad().getNivel() == NivelJerarquia.REGION) {
            mostrarNivelRegional();
        } else if (nodo.getEntidad().getNivel() == NivelJerarquia.PROVINCIA) {
            entrarProvincia(nodo);
        } else {
            entrarDistrito3D(nodo);
        }
    }

    /**
     * Retrocede exactamente 1 día en la línea temporal (pausando la reproducción si estaba activa).
     */
    public void retrocederUnDia() {
        pausarReproduccion();
        if (controlador == null || controlador.getEvolucionActual() == null) {
            return;
        }
        int diaActual = controlador.getDiaActivoSimulacion();
        if (diaActual > 1) {
            seleccionarDiaDesdeLineaTiempo(diaActual - 1);
        }
    }

    /**
     * Avanza exactamente 1 día en la línea temporal (pausando la reproducción si estaba activa).
     */
    public void avanzarUnDia() {
        pausarReproduccion();
        if (controlador == null || controlador.getEvolucionActual() == null) {
            return;
        }
        int total = controlador.getEvolucionActual().getTamanio();
        int diaActual = controlador.getDiaActivoSimulacion();
        if (diaActual < total) {
            seleccionarDiaDesdeLineaTiempo(diaActual + 1);
        }
    }

    /**
     * Pausa la reproducción automática diaria manteniendo el día actual visible.
     */
    public void pausarReproduccion() {
        detenerReproduccionDiaria();
    }

    /**
     * Salta directamente al Día {@code X} sin reiniciar la simulación y actualiza vistas + barra derecha.
     *
     * @param numeroDia número de día base 1 ({@code 1..totalDias}).
     */
    public void seleccionarDiaDesdeLineaTiempo(int numeroDia) {
        if (controlador == null || controlador.getEvolucionActual() == null
                || controlador.getEvolucionActual().estaVacia()) {
            return;
        }
        controlador.seleccionarDiaEvolucion(numeroDia);
        sincronizarBarraTemporal();
        lienzoMapa.repaint();
        panelEscena3D.actualizarDatos();
        if (escuchaCambioDia != null) {
            escuchaCambioDia.run();
        }
    }

    /**
     * Sincroniza la barra cronológica, el selector {@code Ir al Día} y la pista con el estado actual.
     */
    public void sincronizarBarraTemporal() {
        if (controlador == null) {
            barraLineaTiempo.setVisible(false);
            return;
        }
        ParametrosSimulacion params = controlador.getParametrosActuales();
        ListaEvolucionDiaria evo = controlador.getEvolucionActual();
        boolean mostrarBarra = (params != null) && !params.isModoTiempoRealEnVivo()
                && evo != null && evo.getTamanio() > 1;
        barraLineaTiempo.setVisible(mostrarBarra);

        if (!mostrarBarra) {
            detenerReproduccionDiaria();
            return;
        }

        int total = evo.getTamanio();
        int dia = Math.max(1, Math.min(total, controlador.getDiaActivoSimulacion()));
        EstadoDiaSimulado est = evo.obtenerPorNumeroDia(dia);
        String clavePeriodo = params.getDiaInicio() + "-" + params.getMesInicio() + "-" + total;

        this.actualizandoControlesDia = true;
        try {
            if (ultimoTamanioComboDias != total || !clavePeriodo.equals(ultimaClavePeriodo)) {
                EstadoDiaSimulado[] dias = evo.obtenerArregloDias();
                String[] opcionesDia = new String[dias.length];
                for (int i = 0; i < dias.length; i++) {
                    String mesCorto = EstacionAnual.obtenerNombreMes(dias[i].getMesCalendario());
                    if (mesCorto.length() > 3) {
                        mesCorto = mesCorto.substring(0, 3);
                    }
                    opcionesDia[i] = "Día " + dias[i].getNumeroDia()
                            + " (" + dias[i].getDiaCalendario() + " " + mesCorto + ")";
                }
                comboIrAlDia.setModel(new DefaultComboBoxModel<String>(opcionesDia));
                ultimoTamanioComboDias = total;
                ultimaClavePeriodo = clavePeriodo;
            }
            comboIrAlDia.setSelectedIndex(Math.min(dia - 1, comboIrAlDia.getItemCount() - 1));

            sliderDiaEvolucion.setMinimum(1);
            sliderDiaEvolucion.setMaximum(total);
            sliderDiaEvolucion.setValue(dia);
        } finally {
            this.actualizandoControlesDia = false;
        }

        botonDiaAnterior.setEnabled(dia > 1);
        botonDiaSiguiente.setEnabled(dia < total);

        if (est != null) {
            etiquetaCronologiaDia.setText("DÍA " + est.getNumeroDia() + " DE " + est.getTotalDiasPeriodo()
                    + "  |  Fecha: " + EstacionAnual.formatearFechaCorta(est.getDiaCalendario(), est.getMesCalendario())
                    + "  |  Mes: " + EstacionAnual.obtenerNombreMes(est.getMesCalendario())
                    + "  |  Estación: " + est.getEstacionDelDia().getEtiqueta());
            etiquetaResumenMetDia.setText(
                    "Lluvia media: " + TemaVisualSIHC.formatearDecimal(est.getLluviaMediaRegionalMm(), 1) + " mm/día"
                    + "  |  Suelo medio: " + TemaVisualSIHC.formatearDecimal(est.getSaturacionSueloMediaPorc(), 0) + "%");
        }
    }

    /**
     * Ajusta la duración de lluvia proyectada en horas para el Nivel 3 ({@code 0.25 .. 12.0 h}).
     *
     * @param horas duración en horas.
     */
    public void setHorasProyeccion(double horas) {
        panelEscena3D.establecerHorasProyeccion(horas);
    }

    /**
     * Retorna la duración actual configurada en horas para el Nivel 3.
     *
     * @return horas entre {@code 0.25} y {@code 12.0}.
     */
    public double getHorasProyeccion() {
        return panelEscena3D.getHorasProyeccion();
    }

    /**
     * Retorna el nivel actual activo ({@code 1..3}).
     *
     * @return constante de nivel actual.
     */
    public int getNivelActual() {
        return nivelActual;
    }

    /**
     * Retorna la unidad pluvial activa ({@code "mm/h"} en vivo, {@code "mm/día"} en simulador).
     *
     * @return unidad pluvial activa.
     */
    public String obtenerUnidadLluviaActiva() {
        return (controlador != null && controlador.esModoTiempoRealEnVivo()) ? "mm/h" : "mm/día";
    }

    /**
     * Retorna la provincia actualmente abierta en Nivel 2 o Nivel 3, si existe.
     *
     * @return nodo de provincia actual o {@code null} en Nivel 1.
     */
    public NodoArbolTerritorial getNodoProvinciaActual() {
        return nodoProvinciaActual;
    }

    /**
     * Refresca los datos meteorológicos y severidades en las vistas del explorador.
     */
    public void actualizarDatos() {
        sincronizarBarraTemporal();
        lienzoMapa.repaint();
        panelEscena3D.actualizarDatos();
    }

    /**
     * Detiene todos los temporizadores (reproducción diaria y escena 3D).
     */
    public void detenerAnimaciones() {
        detenerReproduccionDiaria();
        panelEscena3D.detenerAnimacion();
    }

    /**
     * Retorna el subpanel de escena 3D local del Nivel 3.
     *
     * @return instancia de {@link PanelEscenaImpactoLocal3D}.
     */
    public PanelEscenaImpactoLocal3D getPanelEscenaLocal3D() {
        return panelEscena3D;
    }

    /**
     * Retorna la altura actual en píxeles del lienzo satelital {@code 4:3}.
     *
     * @return alto del área visible del mapa.
     */
    public int getAltoLienzoMapa() {
        return lienzoMapa.getHeight();
    }

    /**
     * Calcula la precipitación máxima activa entre todos los distritos hijos de una provincia.
     * Permite evidenciar lluvias localizadas (como La Unión) aunque la media provincial sea baja.
     *
     * @param nodoProvincia nodo de nivel provincia.
     * @return máxima precipitación diaria entre sus distritos en {@code mm/día}.
     */
    public static double obtenerMaximaLluviaDistrito(NodoArbolTerritorial nodoProvincia) {
        if (nodoProvincia == null) {
            return 0.0;
        }
        double max = 0.0;
        NodoArbolTerritorial hijo = nodoProvincia.getPrimerHijo();
        while (hijo != null) {
            RegistroHidroClimatico reg = hijo.getEntidad().getEstadoActualSimulado();
            if (reg != null && reg.getPrecipitacionPluvialMm() > max) {
                max = reg.getPrecipitacionPluvialMm();
            }
            hijo = hijo.getSiguienteHermano();
        }
        return max;
    }

    private static String obtenerNombreDistritoMasLluvioso(NodoArbolTerritorial nodoProvincia) {
        if (nodoProvincia == null) {
            return "";
        }
        double max = -1.0;
        String nombre = "";
        NodoArbolTerritorial hijo = nodoProvincia.getPrimerHijo();
        while (hijo != null) {
            RegistroHidroClimatico reg = hijo.getEntidad().getEstadoActualSimulado();
            double ll = (reg != null) ? reg.getPrecipitacionPluvialMm() : 0.0;
            if (ll > max) {
                max = ll;
                nombre = hijo.getEntidad().getNombre();
            }
            hijo = hijo.getSiguienteHermano();
        }
        return nombre;
    }

    /**
     * Proyecta el centroide de un territorio INEI sobre las coordenadas visibles actuales del mapa {@code 4:3}
     * para comprobar encuadre completo sin recortes verticales ni horizontales.
     *
     * @param codigoUbigeo código UBIGEO del territorio a proyectar.
     * @return arreglo {@code [x, y]} dentro del lienzo del mapa, o {@code null} si no aplica.
     */
    public int[] proyectarCentroideTerritorio(String codigoUbigeo) {
        if (codigoUbigeo == null) {
            return null;
        }
        String claveMapa = (nivelActual == NIVEL_PROVINCIAL && nodoProvinciaActual != null)
                ? nodoProvinciaActual.getEntidad().getCodigoUbigeo()
                : "200000";
        BufferedImage img = cartografia.obtenerImagenMapa(claveMapa);
        CartografiaSatelitalPiura.LimitesGeograficos lim = cartografia.obtenerLimitesMapa(claveMapa);
        CartografiaSatelitalPiura.PoligonoTerritorial pol = cartografia.obtenerPoligono(codigoUbigeo);
        if (img == null || lim == null || pol == null) {
            return null;
        }
        int w = Math.max(200, lienzoMapa.getWidth());
        int h = Math.max(200, lienzoMapa.getHeight());
        int[] rect = calcularRectanguloMapa43(w, h, img.getWidth(), img.getHeight());
        int[] cPx = CartografiaSatelitalPiura.latLonAPixel(
                pol.obtenerLatCentroide(), pol.obtenerLonCentroide(),
                lim.getMinLat(), lim.getMaxLat(), lim.getMinLon(), lim.getMaxLon(),
                rect[2], rect[3]);
        return new int[]{rect[0] + cPx[0], rect[1] + cPx[1]};
    }

    static int[] calcularRectanguloMapa43(int w, int h, int imgOrigW, int imgOrigH) {
        int availW = Math.max(80, w - 16);
        int availH = Math.max(80, h - 12);
        double escala = Math.min((double) availW / imgOrigW, (double) availH / imgOrigH);
        int imgW = Math.max(80, (int) Math.round(imgOrigW * escala));
        int imgH = Math.max(80, (int) Math.round(imgOrigH * escala));
        int imgX = (w - imgW) / 2;
        int imgY = (h - imgH) / 2;
        return new int[]{imgX, imgY, imgW, imgH};
    }

    private void alternarReproduccionDiaria() {
        if (reproduccionActiva) {
            detenerReproduccionDiaria();
        } else {
            iniciarReproduccionDiaria();
        }
    }

    private void iniciarReproduccionDiaria() {
        ListaEvolucionDiaria evo = (controlador != null) ? controlador.getEvolucionActual() : null;
        if (evo == null || evo.getTamanio() <= 1) {
            return;
        }
        // Reanudar desde el día actual; solo reiniciar al Día 1 si ya está en el último día
        if (controlador.getDiaActivoSimulacion() >= evo.getTamanio()) {
            seleccionarDiaDesdeLineaTiempo(1);
        }
        reproduccionActiva = true;
        botonPlayPausa.setText("Pausar ||");
        if (!temporizadorReproduccion.isRunning()) {
            temporizadorReproduccion.start();
        }
    }

    private void detenerReproduccionDiaria() {
        reproduccionActiva = false;
        botonPlayPausa.setText("Reproducir >");
        if (temporizadorReproduccion.isRunning()) {
            temporizadorReproduccion.stop();
        }
    }

    private void avanzarDiaReproduccion() {
        if (!reproduccionActiva || controlador == null || controlador.getEvolucionActual() == null) {
            detenerReproduccionDiaria();
            return;
        }
        int total = controlador.getEvolucionActual().getTamanio();
        int actual = controlador.getDiaActivoSimulacion();
        if (actual >= total) {
            detenerReproduccionDiaria();
            return;
        }
        seleccionarDiaDesdeLineaTiempo(actual + 1);
    }

    private void manejarVolver() {
        if (nivelActual == NIVEL_DISTRITAL_3D) {
            if (nodoProvinciaActual != null) {
                entrarProvincia(nodoProvinciaActual);
                notificarSeleccion(nodoProvinciaActual);
            } else {
                mostrarNivelRegional();
                if (controlador != null && controlador.getArbolTerritorial() != null) {
                    notificarSeleccion(controlador.getArbolTerritorial().getRaiz());
                }
            }
        } else if (nivelActual == NIVEL_PROVINCIAL) {
            mostrarNivelRegional();
            if (controlador != null && controlador.getArbolTerritorial() != null) {
                notificarSeleccion(controlador.getArbolTerritorial().getRaiz());
            }
        }
    }

    private void notificarSeleccion(NodoArbolTerritorial nodo) {
        if (escuchaSeleccion != null && nodo != null) {
            escuchaSeleccion.alSeleccionarNodo(nodo);
        }
    }

    /**
     * Lienzo Graphics2D 4:3 a pantalla completa (cero bandas negras) para Niveles 1 y 2.
     *
     * @author RJp
     */
    private final class LienzoMapaSatelital extends JPanel {

        private static final long serialVersionUID = 1L;

        private transient NodoArbolTerritorial nodoHover;
        private transient NodoArbolTerritorial[] hitNodos = new NodoArbolTerritorial[0];
        private transient Polygon[][] hitPoligonos = new Polygon[0][];
        private transient Rectangle[] hitPills = new Rectangle[0];

        private LienzoMapaSatelital() {
            setBackground(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
            setOpaque(true);
            setPreferredSize(new Dimension(760, 570));

            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    NodoArbolTerritorial detectado = detectarTerritorioEnPunto(e.getX(), e.getY());
                    if (detectado != nodoHover) {
                        nodoHover = detectado;
                        setCursor((detectado != null)
                                ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
                                : Cursor.getDefaultCursor());
                        actualizarTextoHover();
                        repaint();
                    }
                }
            });

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseExited(MouseEvent e) {
                    if (nodoHover != null) {
                        nodoHover = null;
                        setCursor(Cursor.getDefaultCursor());
                        actualizarTextoHover();
                        repaint();
                    }
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getButton() != MouseEvent.BUTTON1) {
                        return;
                    }
                    NodoArbolTerritorial clicado = detectarTerritorioEnPunto(e.getX(), e.getY());
                    if (clicado == null) {
                        return;
                    }
                    if (nivelActual == NIVEL_REGIONAL) {
                        entrarProvincia(clicado);
                        notificarSeleccion(clicado);
                    } else if (nivelActual == NIVEL_PROVINCIAL) {
                        entrarDistrito3D(clicado);
                        notificarSeleccion(clicado);
                    }
                }
            });
        }

        private NodoArbolTerritorial detectarTerritorioEnPunto(int mx, int my) {
            for (int i = hitNodos.length - 1; i >= 0; i--) {
                if (hitPills[i] != null && hitPills[i].contains(mx, my)) {
                    return hitNodos[i];
                }
            }
            for (int i = hitNodos.length - 1; i >= 0; i--) {
                if (hitPoligonos[i] != null && CartografiaSatelitalPiura.contienePunto(hitPoligonos[i], mx, my)) {
                    return hitNodos[i];
                }
            }
            return null;
        }

        private void actualizarTextoHover() {
            if (nodoHover == null) {
                if (nivelActual == NIVEL_REGIONAL) {
                    etiquetaEstadoHover.setText(
                            "Pase el cursor sobre una provincia o haga clic para explorar sus distritos");
                } else if (nodoProvinciaActual != null) {
                    etiquetaEstadoHover.setText(
                            "Haga clic en un distrito de " + nodoProvinciaActual.getEntidad().getNombre()
                            + " para ver la simulación 3D de la ciudad y volumen");
                }
                return;
            }
            EntidadTerritorial ent = nodoHover.getEntidad();
            RegistroHidroClimatico reg = ent.getEstadoActualSimulado();
            AlertaEmergencia al = ent.getAlertaActiva();
            double lluvia = (reg != null) ? reg.getPrecipitacionPluvialMm() : 0.0;
            String unidad = obtenerUnidadLluviaActiva();
            String lluviaTxt;
            if (nivelActual == NIVEL_REGIONAL) {
                double maxDist = obtenerMaximaLluviaDistrito(nodoHover);
                String distMax = obtenerNombreDistritoMasLluvioso(nodoHover);
                if (maxDist >= 0.15 && Math.abs(maxDist - lluvia) >= 0.1) {
                    lluviaTxt = "Prom " + TemaVisualSIHC.formatearDecimal(lluvia, 1)
                            + " | Máx " + TemaVisualSIHC.formatearDecimal(maxDist, 1)
                            + " " + unidad + " (" + distMax + ")";
                } else {
                    lluviaTxt = (lluvia < 0.15)
                            ? "Sin lluvia (0.0 " + unidad + ")"
                            : TemaVisualSIHC.formatearDecimal(lluvia, 1) + " " + unidad;
                }
            } else {
                lluviaTxt = (lluvia < 0.15)
                        ? "Sin lluvia (0.0 " + unidad + ")"
                        : TemaVisualSIHC.formatearDecimal(lluvia, 1) + " " + unidad;
            }
            String accion = (nivelActual == NIVEL_REGIONAL)
                    ? "Clic para ver distritos"
                    : "Clic para Simulación 3D";
            etiquetaEstadoHover.setText(
                    ent.getNombre() + "  ·  " + lluviaTxt
                    + "  ·  " + ((al != null) ? al.getFenomeno().getEtiqueta() : "Condición Normal")
                    + "  ·  " + accion);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            TemaVisualSIHC.activarAntialiasing(g2);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            int w = Math.max(200, getWidth());
            int h = Math.max(200, getHeight());

            Paint fondoLienzo = new GradientPaint(0, 0, new Color(7, 17, 33),
                    0, h, new Color(13, 27, 46));
            g2.setPaint(fondoLienzo);
            g2.fillRect(0, 0, w, h);

            String claveMapa = "200000";
            if (nivelActual == NIVEL_PROVINCIAL && nodoProvinciaActual != null) {
                claveMapa = nodoProvinciaActual.getEntidad().getCodigoUbigeo();
            }

            BufferedImage img = cartografia.obtenerImagenMapa(claveMapa);
            CartografiaSatelitalPiura.LimitesGeograficos lim = cartografia.obtenerLimitesMapa(claveMapa);
            if (img == null || lim == null) {
                g2.setFont(TemaVisualSIHC.FUENTE_SUBTITULO);
                g2.setColor(TemaVisualSIHC.TEXTO_SECUNDARIO);
                g2.drawString("Cargando cartografía satelital oficial de Piura...", 24, 42);
                g2.dispose();
                return;
            }

            int[] rectMapa = calcularRectanguloMapa43(w, h, img.getWidth(), img.getHeight());
            int imgX = rectMapa[0];
            int imgY = rectMapa[1];
            int imgW = rectMapa[2];
            int imgH = rectMapa[3];

            // Retícula cartográfica sutil en márgenes laterales alrededor del encuadre 4:3 completo
            g2.setColor(new Color(51, 65, 85, 70));
            g2.setStroke(new BasicStroke(1.0f));
            for (int gy = 1; gy <= 3; gy++) {
                int yLinea = imgY + (imgH * gy) / 4;
                g2.drawLine(8, yLinea, w - 8, yLinea);
            }
            if (imgX > 18) {
                g2.drawLine(imgX / 2, imgY, imgX / 2, imgY + imgH);
                int derX = imgX + imgW + (w - (imgX + imgW)) / 2;
                g2.drawLine(derX, imgY, derX, imgY + imgH);
            }

            g2.drawImage(img, imgX, imgY, imgW, imgH, null);
            g2.setColor(TemaVisualSIHC.BORDE_SUTIL);
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRect(imgX, imgY, imgW, imgH);
            g2.setStroke(new BasicStroke(1.0f));

            if (nivelActual == NIVEL_REGIONAL) {
                dibujarReferenciasGeograficasRegionales(g2, imgX, imgY, imgW, imgH);
            }

            NodoArbolTerritorial[] nodosMostrar = obtenerNodosVisibles();
            int n = nodosMostrar.length;
            Polygon[][] pols = new Polygon[n][];
            int[] centroX = new int[n];
            int[] centroY = new int[n];
            int[] pillX = new int[n];
            int[] pillY = new int[n];
            int[] pillW = new int[n];
            int[] pillH = new int[n];
            Rectangle[] rects = new Rectangle[n];

            for (int i = 0; i < n; i++) {
                NodoArbolTerritorial nodo = nodosMostrar[i];
                EntidadTerritorial ent = nodo.getEntidad();
                CartografiaSatelitalPiura.PoligonoTerritorial polData =
                        cartografia.obtenerPoligono(ent.getCodigoUbigeo());
                if (polData == null) {
                    continue;
                }
                Polygon[] arr = CartografiaSatelitalPiura.construirPoligonosPantalla(polData, lim, imgW, imgH);
                for (int r = 0; r < arr.length; r++) {
                    arr[r].translate(imgX, imgY);
                }
                pols[i] = arr;

                int[] cPx = CartografiaSatelitalPiura.latLonAPixel(
                        polData.obtenerLatCentroide(), polData.obtenerLonCentroide(),
                        lim.getMinLat(), lim.getMaxLat(), lim.getMinLon(), lim.getMaxLon(),
                        imgW, imgH);
                centroX[i] = Math.max(imgX + 14, Math.min(imgX + imgW - 14, imgX + cPx[0]));
                centroY[i] = Math.max(imgY + 14, Math.min(imgY + imgH - 14, imgY + cPx[1]));

                NivelSeveridad sev = ent.getAlertaActiva().getSeveridad();
                double lluvia = ent.getEstadoActualSimulado().getPrecipitacionPluvialMm();
                double lluviaReferencia = (nivelActual == NIVEL_REGIONAL)
                        ? Math.max(lluvia, obtenerMaximaLluviaDistrito(nodo))
                        : lluvia;
                boolean esHover = (nodoHover == nodo);
                boolean esNormalSeco = (sev == NivelSeveridad.VERDE_NORMAL && lluviaReferencia < 0.2);

                Color colorSev = TemaVisualSIHC.colorPorSeveridad(sev);
                int alfaRelleno = esHover ? 76 : (esNormalSeco ? 20 : 52);
                g2.setColor(TemaVisualSIHC.colorConAlfa(colorSev, alfaRelleno));
                for (int r = 0; r < arr.length; r++) {
                    g2.fillPolygon(arr[r]);
                }

                g2.setColor(esHover
                        ? TemaVisualSIHC.CIAN_TELEMETRIA
                        : (nivelActual == NIVEL_REGIONAL
                                ? new Color(248, 250, 252, 215)
                                : new Color(241, 245, 249, 200)));
                g2.setStroke(new BasicStroke(esHover ? 3.4f : (nivelActual == NIVEL_REGIONAL ? 2.2f : 1.7f)));
                for (int r = 0; r < arr.length; r++) {
                    g2.drawPolygon(arr[r]);
                }
                g2.setStroke(new BasicStroke(1.0f));
            }

            Font fNombre = new Font(Font.SANS_SERIF, Font.BOLD, (nivelActual == NIVEL_REGIONAL) ? 11 : 10);
            Font fDato = new Font(Font.MONOSPACED, Font.PLAIN, (nivelActual == NIVEL_REGIONAL) ? 10 : 9);
            String[] datosTexto = new String[n];
            boolean[] datosActivos = new boolean[n];
            String unidad = obtenerUnidadLluviaActiva();
            for (int i = 0; i < n; i++) {
                if (pols[i] == null) {
                    continue;
                }
                EntidadTerritorial ent = nodosMostrar[i].getEntidad();
                String nombre = ent.getNombre();
                double lluvia = ent.getEstadoActualSimulado().getPrecipitacionPluvialMm();
                String dato;
                boolean hayLluviaActiva;
                if (nivelActual == NIVEL_REGIONAL) {
                    double maxDist = obtenerMaximaLluviaDistrito(nodosMostrar[i]);
                    if (maxDist < 0.2) {
                        dato = "Sin lluvia";
                        hayLluviaActiva = false;
                    } else if (maxDist >= 0.5 && lluvia < maxDist - 0.1) {
                        dato = TemaVisualSIHC.formatearDecimal(lluvia, 1)
                                + " " + unidad + " (Máx " + TemaVisualSIHC.formatearDecimal(maxDist, 1) + ")";
                        hayLluviaActiva = true;
                    } else {
                        dato = TemaVisualSIHC.formatearDecimal(lluvia, 1) + " " + unidad;
                        hayLluviaActiva = true;
                    }
                } else {
                    hayLluviaActiva = (lluvia >= 0.2);
                    dato = hayLluviaActiva
                            ? TemaVisualSIHC.formatearDecimal(lluvia, 1) + " " + unidad
                            : "0.0 " + unidad;
                }
                datosTexto[i] = dato;
                datosActivos[i] = hayLluviaActiva;

                g2.setFont(fNombre);
                int w1 = g2.getFontMetrics().stringWidth(nombre);
                g2.setFont(fDato);
                int w2 = g2.getFontMetrics().stringWidth(dato);
                pillW[i] = Math.max(w1, w2) + 12;
                pillH[i] = 24;
                pillX[i] = Math.max(imgX + 6, Math.min(imgX + imgW - pillW[i] - 6, centroX[i] - pillW[i] / 2));
                pillY[i] = Math.max(imgY + 6, Math.min(imgY + imgH - pillH[i] - 6, centroY[i] - pillH[i] / 2));
            }

            decolisionarPildoras(pillX, pillY, pillW, pillH,
                    imgX + 6, imgY + 6, imgX + imgW - 6, imgY + imgH - 6);

            for (int i = 0; i < n; i++) {
                if (pols[i] == null) {
                    continue;
                }
                rects[i] = new Rectangle(pillX[i], pillY[i], pillW[i], pillH[i]);
                EntidadTerritorial ent = nodosMostrar[i].getEntidad();
                NivelSeveridad sev = ent.getAlertaActiva().getSeveridad();
                boolean esHover = (nodoHover == nodosMostrar[i]);

                int cxPill = pillX[i] + pillW[i] / 2;
                int cyPill = pillY[i] + pillH[i] / 2;
                double distCentro = Math.hypot(cxPill - centroX[i], cyPill - centroY[i]);
                if (distCentro > 12.0) {
                    g2.setColor(new Color(226, 232, 240, 185));
                    g2.setStroke(new BasicStroke(1.1f));
                    g2.draw(new Line2D.Double(centroX[i], centroY[i], cxPill, cyPill));
                    g2.fillOval(centroX[i] - 2, centroY[i] - 2, 5, 5);
                    g2.setStroke(new BasicStroke(1.0f));
                }

                Color colSev = TemaVisualSIHC.colorPorSeveridad(sev);
                g2.setColor(esHover
                        ? TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.FONDO_TARJETA_ELEVADA, 245)
                        : TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.FONDO_PANEL, 222));
                g2.fillRoundRect(pillX[i], pillY[i], pillW[i], pillH[i], 7, 7);
                g2.setColor(esHover ? TemaVisualSIHC.CIAN_TELEMETRIA : TemaVisualSIHC.colorConAlfa(colSev, 200));
                g2.drawRoundRect(pillX[i], pillY[i], pillW[i], pillH[i], 7, 7);

                g2.setFont(fNombre);
                g2.setColor(TemaVisualSIHC.TEXTO_PRIMARIO);
                String nombre = ent.getNombre();
                int nw = g2.getFontMetrics().stringWidth(nombre);
                g2.drawString(nombre, pillX[i] + (pillW[i] - nw) / 2, pillY[i] + 11);

                g2.setFont(fDato);
                String dato = datosTexto[i];
                int dw = g2.getFontMetrics().stringWidth(dato);
                Color colorDato = (!datosActivos[i] && sev == NivelSeveridad.VERDE_NORMAL)
                        ? TemaVisualSIHC.TEXTO_SECUNDARIO
                        : (datosActivos[i] && sev == NivelSeveridad.VERDE_NORMAL
                                ? TemaVisualSIHC.CIAN_TELEMETRIA
                                : colSev);
                g2.setColor(colorDato);
                g2.drawString(dato, pillX[i] + (pillW[i] - dw) / 2, pillY[i] + 21);
            }

            this.hitNodos = nodosMostrar;
            this.hitPoligonos = pols;
            this.hitPills = rects;

            if (nodoHover != null) {
                dibujarTooltipCursor(g2, w, h);
            }
            g2.dispose();
        }

        private NodoArbolTerritorial[] obtenerNodosVisibles() {
            if (controlador == null || controlador.getArbolTerritorial() == null) {
                return new NodoArbolTerritorial[0];
            }
            if (nivelActual == NIVEL_REGIONAL) {
                return controlador.getArbolTerritorial().obtenerNodosPorNivel(NivelJerarquia.PROVINCIA);
            }
            if (nivelActual == NIVEL_PROVINCIAL && nodoProvinciaActual != null) {
                int cant = nodoProvinciaActual.contarHijosDirectos();
                NodoArbolTerritorial[] distritos = new NodoArbolTerritorial[cant];
                NodoArbolTerritorial hijo = nodoProvinciaActual.getPrimerHijo();
                int idx = 0;
                while (hijo != null && idx < cant) {
                    distritos[idx++] = hijo;
                    hijo = hijo.getSiguienteHermano();
                }
                return distritos;
            }
            return new NodoArbolTerritorial[0];
        }

        private void dibujarReferenciasGeograficasRegionales(
                Graphics2D g2, int imgX, int imgY, int imgW, int imgH) {
            Font fGeo = new Font(Font.SANS_SERIF, Font.BOLD, 10);
            g2.setFont(fGeo);
            g2.setColor(new Color(125, 211, 252, 185));
            int ox = Math.max(10, imgX - 4);
            g2.drawString("OCÉANO PACÍFICO", ox + 12, imgY + (int) (imgH * 0.50));
            g2.drawString("(MAR DE GRAU)", ox + 16, imgY + (int) (imgH * 0.50) + 13);

            g2.setColor(new Color(226, 232, 240, 175));
            g2.drawString("TUMBES / ECUADOR", imgX + (int) (imgW * 0.34), imgY + 16);
            g2.drawString("CAJAMARCA", imgX + imgW - 76, imgY + (int) (imgH * 0.62));
            g2.drawString("LAMBAYEQUE", imgX + (int) (imgW * 0.44), imgY + imgH - 10);
        }

        private void dibujarTooltipCursor(Graphics2D g2, int w, int h) {
            EntidadTerritorial ent = nodoHover.getEntidad();
            RegistroHidroClimatico reg = ent.getEstadoActualSimulado();
            AlertaEmergencia al = ent.getAlertaActiva();
            double lluvia = (reg != null) ? reg.getPrecipitacionPluvialMm() : 0.0;
            NivelSeveridad sev = (al != null) ? al.getSeveridad() : NivelSeveridad.VERDE_NORMAL;

            int boxW = 252;
            int boxH = 74;
            int tx = 14;
            int ty = Math.max(12, h - boxH - 14);

            g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.FONDO_TARJETA_ELEVADA, 238));
            g2.fillRoundRect(tx, ty, boxW, boxH, 10, 10);
            g2.setColor(TemaVisualSIHC.colorPorSeveridad(sev));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawRoundRect(tx, ty, boxW, boxH, 10, 10);
            g2.setStroke(new BasicStroke(1.0f));

            g2.setFont(TemaVisualSIHC.FUENTE_ETIQUETA_NEGRITA);
            g2.setColor(TemaVisualSIHC.TEXTO_PRIMARIO);
            g2.drawString(ent.getNombre() + "  ·  " + ent.getZona().getEtiqueta(), tx + 10, ty + 19);

            g2.setFont(TemaVisualSIHC.FUENTE_MONO);
            g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
            String unidad = obtenerUnidadLluviaActiva();
            String tipLluvia;
            if (nivelActual == NIVEL_REGIONAL) {
                double maxDist = obtenerMaximaLluviaDistrito(nodoHover);
                if (maxDist < 0.2) {
                    tipLluvia = "Sin lluvia (0.0 " + unidad + ")";
                } else if (maxDist >= 0.5 && lluvia < maxDist - 0.1) {
                    tipLluvia = "Prom " + TemaVisualSIHC.formatearDecimal(lluvia, 1)
                            + " | Máx " + TemaVisualSIHC.formatearDecimal(maxDist, 1) + " " + unidad;
                } else {
                    tipLluvia = TemaVisualSIHC.formatearDecimal(lluvia, 1) + " " + unidad;
                }
            } else {
                tipLluvia = (lluvia < 0.2
                        ? "Sin lluvia (0.0 " + unidad + ")"
                        : TemaVisualSIHC.formatearDecimal(lluvia, 1) + " " + unidad);
            }
            g2.drawString(tipLluvia + "  ·  " + TemaVisualSIHC.formatearDecimal(ent.getAltitudMsnm(), 0) + " m",
                    tx + 10, ty + 38);

            g2.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
            g2.setColor(TemaVisualSIHC.colorPorSeveridad(sev));
            String pieTip = (nivelActual == NIVEL_REGIONAL)
                    ? "Clic para explorar distritos"
                    : ((al != null ? al.getFenomeno().getEtiqueta() : "Normal") + "  ·  Clic 3D");
            g2.drawString(pieTip, tx + 10, ty + 58);
        }

        private static void decolisionarPildoras(
                int[] px, int[] py, int[] pw, int[] ph,
                int minX, int minY, int maxX, int maxY) {
            int n = px.length;
            int separacionMin = 5;
            for (int iter = 0; iter < 45; iter++) {
                boolean huboChoque = false;
                for (int i = 0; i < n; i++) {
                    if (pw[i] <= 0) {
                        continue;
                    }
                    for (int j = i + 1; j < n; j++) {
                        if (pw[j] <= 0) {
                            continue;
                        }
                        int ox = Math.min(px[i] + pw[i], px[j] + pw[j]) - Math.max(px[i], px[j]) + separacionMin;
                        int oy = Math.min(py[i] + ph[i], py[j] + ph[j]) - Math.max(py[i], py[j]) + separacionMin;
                        if (ox > 0 && oy > 0) {
                            huboChoque = true;
                            if (oy <= ox) {
                                int push = oy / 2 + 2;
                                if (py[i] <= py[j]) {
                                    py[i] -= push;
                                    py[j] += push;
                                } else {
                                    py[i] += push;
                                    py[j] -= push;
                                }
                            } else {
                                int push = ox / 2 + 2;
                                if (px[i] <= px[j]) {
                                    px[i] -= push;
                                    px[j] += push;
                                } else {
                                    px[i] += push;
                                    px[j] -= push;
                                }
                            }
                            px[i] = Math.max(minX, Math.min(maxX - pw[i], px[i]));
                            py[i] = Math.max(minY, Math.min(maxY - ph[i], py[i]));
                            px[j] = Math.max(minX, Math.min(maxX - pw[j], px[j]));
                            py[j] = Math.max(minY, Math.min(maxY - ph[j], py[j]));
                        }
                    }
                }
                if (!huboChoque) {
                    break;
                }
            }
        }
    }
}
