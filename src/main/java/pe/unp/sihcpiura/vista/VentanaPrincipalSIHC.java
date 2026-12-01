package pe.unp.sihcpiura.vista;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.time.LocalDate;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import pe.unp.sihcpiura.datos.CartografiaSatelitalPiura;
import pe.unp.sihcpiura.datos.ClienteTelemetriaOpenMeteo;
import pe.unp.sihcpiura.datos.GestorArchivosCsvPiura;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.modelo.AlertaEmergencia;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.EstacionAnual;
import pe.unp.sihcpiura.modelo.ModoTemporalSimulacion;
import pe.unp.sihcpiura.modelo.NivelJerarquia;
import pe.unp.sihcpiura.modelo.NivelSeveridad;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;
import pe.unp.sihcpiura.modelo.TipoFenomenoAlerta;
import pe.unp.sihcpiura.motor.BalanceHidrologicoCuenca;
import pe.unp.sihcpiura.motor.CalculadoraVolumenPluvial;
import pe.unp.sihcpiura.motor.ControladorSimulacionPiura;
import pe.unp.sihcpiura.motor.EstadoDiaSimulado;
import pe.unp.sihcpiura.motor.ParametrosSimulacion;

/**
 * Ventana principal ciudadana y operativa de SIHC-PIURA en diseño amplio (barra izquierda + área derecha):
 * <ul>
 *   <li><b>Barra Izquierda (~375 px, sin desplazamiento horizontal):</b> conmutador
 *       {@code Clima de Hoy (En Vivo)} vs. {@code Simulador Día a Día}, 3 modos temporales de inicio
 *       con climatología normal real del mes seleccionado, y deslizadores climáticos bloqueados con
 *       movimiento automático día a día durante la simulación activa.</li>
 *   <li><b>Superior Derecho (~66%):</b> explorador satelital 4:3 de 3 niveles ({@link PanelExploradorSatelitalPiura})
 *       con barra cronológica directa {@code < Día Ant. / Ir al Día X / Día Sig. >}.</li>
 *   <li><b>Fila Inferior (~34%, 3 tarjetas horizontales):</b> diagnóstico territorial contextual,
 *       estado de ríos y represas de Piura y tabla de 3 columnas de alertas por distrito.</li>
 * </ul>
 *
 * @author RJp
 */
public final class VentanaPrincipalSIHC extends JFrame implements EscuchaSeleccionTerritorio {

    private static final long serialVersionUID = 1L;

    private final transient ControladorSimulacionPiura controlador;
    private final transient ClienteTelemetriaOpenMeteo clienteTelemetria;
    private final transient CartografiaSatelitalPiura cartografia;
    private transient NodoArbolTerritorial nodoSeleccionado;
    private transient String[] ultimaTelemetria65Ubigeos;
    private transient RegistroHidroClimatico[] ultimaTelemetria65Registros;
    private transient ParametrosSimulacion parametrosDia1Configurados;

    private boolean actualizandoControlesPorDia = false;
    private boolean simulacionActivaBloqueada = false;
    private boolean avanzadosVisibles = false;

    // Cabecera
    private final JTextField campoBusqueda;
    private final JLabel etiquetaKpiModo;
    private final JLabel etiquetaKpiLluvia;
    private final JLabel etiquetaKpiAlertas;

    // Barra izquierda: 1. Modo de operación
    private final JScrollPane scrollBarraIzquierda;
    private final JToggleButton botonModoEnVivo;
    private final JToggleButton botonModoSimulador;
    private JPanel panelEnVivoInfo;
    private JPanel panelControlesSimulador;
    private final JButton botonTelemetria;
    private final JButton botonImportarCsv;
    private final JLabel etiquetaEstadoTelemetria;

    // Barra izquierda: 2. 3 Modos temporales de inicio
    private final JComboBox<String> comboModoTemporal;
    private final JComboBox<String> comboDiaFecha;
    private final JComboBox<String> comboMesFecha;
    private final JComboBox<String> comboMesCompleto;
    private final JComboBox<String> comboEstacionCompleta;
    private JPanel panelSelectorFechaExacta;
    private JPanel panelSelectorMesCompleto;
    private JPanel panelSelectorEstacionCompleta;
    private final JLabel etiquetaResumenCalendario;

    // Barra izquierda: 3. Condiciones del período (bloqueadas y auto-animadas en simulación activa)
    private final JLabel etiquetaEstadoSliders;
    private final JSlider sliderTsm;
    private final JSlider sliderHumedad;
    private final JSlider sliderVientoVel;
    private final JSlider sliderPresion;
    private final JSlider sliderApiSuelo;
    private final JSlider sliderEmbalses;

    private final JSlider sliderAnomaliaTsm;
    private final JSlider sliderTempAire;
    private final JSlider sliderCape;
    private final JSlider sliderVientoDir;
    private final JSlider sliderZcit;
    private final JSlider sliderTrasvase;
    private final JSlider sliderOrografico;

    private final JLabel lblValTsm;
    private final JLabel lblValHumedad;
    private final JLabel lblValVientoVel;
    private final JLabel lblValPresion;
    private final JLabel lblValApiSuelo;
    private final JLabel lblValEmbalses;

    private final JLabel lblValAnomalia;
    private final JLabel lblValTempAire;
    private final JLabel lblValCape;
    private final JLabel lblValVientoDir;
    private final JLabel lblValZcit;
    private final JLabel lblValTrasvase;
    private final JLabel lblValOrografico;

    private final JButton botonAlternarAvanzados;
    private JPanel panelParametrosAvanzados;
    private final JButton botonIniciarOModificarSim;
    private final JButton botonRestaurarAnterior;

    // Superior Derecho: Explorador satelital 3 niveles
    private final PanelExploradorSatelitalPiura exploradorSatelital;

    // Fila Inferior (3 paneles horizontales): Diagnóstico + Estado de Ríos y Represas + Alertas Activas
    private final JPanel panelFilaInferior;
    private final JLabel lblFichaTitulo;
    private final JLabel lblFichaUbicacion;
    private final JLabel lblFichaSeveridad;
    private final JLabel lblFichaMetricasDia;
    private final JLabel lblFichaMetricasLinea2;
    private final JTextArea areaRecomendacionCoer;
    private final JButton botonAccionMapaFicha;
    private JPanel seccionCuencas;
    private String tituloSeccionCuencasActual = "ESCORRENTÍA ESTIMADA EN CUENCAS (REFERENCIA)";
    private final JLabel lblNotaCuencas;
    private final PanelEstadoRiosYRepresas panelRiosYRepresas;
    private final ModeloTablaDistritos modeloTablaDistritos;
    private final JTable tablaDistritos;

    /**
     * Construye la estación de monitoreo SIHC-PIURA iniciando en Modo Clima de Hoy (En Vivo).
     *
     * @param controlador controlador central de simulación.
     */
    public VentanaPrincipalSIHC(ControladorSimulacionPiura controlador) {
        super("SIHC-PIURA — Centro de Monitoreo Pluvial, Cuencas y Alerta Temprana");
        this.controlador = controlador;
        if (this.controlador.getArbolTerritorial() == null) {
            this.controlador.inicializarSistemaCompleto();
        }
        this.clienteTelemetria = new ClienteTelemetriaOpenMeteo();
        this.cartografia = new CartografiaSatelitalPiura();
        this.nodoSeleccionado = this.controlador.getArbolTerritorial().getRaiz();

        // Iniciar por defecto en Modo Clima de Hoy (En Vivo) con perfil realista diferenciado de 8 provincias
        ParametrosSimulacion paramsInicio = crearParametrosClimaActualBase();
        this.controlador.ejecutarSimulacion(paramsInicio);

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        configurarIconoVentana();
        setPreferredSize(new Dimension(1480, 900));
        setMinimumSize(new Dimension(1260, 760));
        getContentPane().setBackground(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
        setLayout(new BorderLayout(8, 6));

        // 1. Cabecera (NORTH)
        this.campoBusqueda = new JTextField(18);
        this.etiquetaKpiModo = crearBadgeKpi("Modo: Clima de Hoy", TemaVisualSIHC.COLOR_VERDE);
        this.etiquetaKpiLluvia = crearBadgeKpi("Lluvia Media: 0.0 mm/h", TemaVisualSIHC.CIAN_TELEMETRIA);
        this.etiquetaKpiAlertas = crearBadgeKpi("Alertas Activas: 0", TemaVisualSIHC.COLOR_VERDE);
        add(construirBarraSuperior(), BorderLayout.NORTH);

        // 2. Barra Izquierda (~375 px, sin scrollbar horizontal)
        this.botonModoEnVivo = new JToggleButton("Clima de Hoy (En Vivo)", true);
        this.botonModoSimulador = new JToggleButton("Simulador Día a Día", false);
        this.botonTelemetria = new JButton("Actualizar Datos de Hoy (Open-Meteo)");
        this.botonImportarCsv = new JButton("Importar Datos de Estación (CSV)");
        this.etiquetaEstadoTelemetria = new JLabel("Observaciones reales activas (línea base del día)");

        this.comboModoTemporal = new JComboBox<String>(new String[]{
            ModoTemporalSimulacion.FECHA_EXACTA_INICIO.getEtiqueta(),
            ModoTemporalSimulacion.MES_COMPLETO.getEtiqueta(),
            ModoTemporalSimulacion.ESTACION_COMPLETA.getEtiqueta()
        });
        this.comboDiaFecha = new JComboBox<String>();
        String[] nombresMeses = new String[12];
        for (int m = 1; m <= 12; m++) {
            nombresMeses[m - 1] = EstacionAnual.obtenerNombreMes(m);
        }
        this.comboMesFecha = new JComboBox<String>(nombresMeses);
        this.comboMesCompleto = new JComboBox<String>(nombresMeses);
        this.comboEstacionCompleta = new JComboBox<String>(new String[]{
            "Verano", "Otoño", "Invierno", "Primavera"
        });
        this.etiquetaResumenCalendario = new JLabel("Inicio (Día 1): 29 de Noviembre | Mes: Noviembre | Primavera");

        this.etiquetaEstadoSliders = new JLabel("Estado: Configurando condiciones iniciales (Día 1)");

        this.sliderTsm = new JSlider(170, 310, 214);
        this.sliderHumedad = new JSlider(35, 100, 67);
        this.sliderVientoVel = new JSlider(0, 250, 30);
        this.sliderPresion = new JSlider(995, 1018, 1013);
        this.sliderApiSuelo = new JSlider(0, 100, 18);
        this.sliderEmbalses = new JSlider(10, 100, 46);

        this.sliderAnomaliaTsm = new JSlider(-30, 60, 0);
        this.sliderTempAire = new JSlider(140, 380, 242);
        this.sliderCape = new JSlider(0, 4000, 180);
        this.sliderVientoDir = new JSlider(0, 360, 210);
        this.sliderZcit = new JSlider(-65, 50, 22);
        this.sliderTrasvase = new JSlider(0, 100, 20);
        this.sliderOrografico = new JSlider(50, 200, 100);

        this.lblValTsm = crearLabelValor();
        this.lblValHumedad = crearLabelValor();
        this.lblValVientoVel = crearLabelValor();
        this.lblValPresion = crearLabelValor();
        this.lblValApiSuelo = crearLabelValor();
        this.lblValEmbalses = crearLabelValor();
        this.lblValAnomalia = crearLabelValor();
        this.lblValTempAire = crearLabelValor();
        this.lblValCape = crearLabelValor();
        this.lblValVientoDir = crearLabelValor();
        this.lblValZcit = crearLabelValor();
        this.lblValTrasvase = crearLabelValor();
        this.lblValOrografico = crearLabelValor();

        this.botonAlternarAvanzados = new JButton("+ Parámetros Avanzados");
        this.botonIniciarOModificarSim = new JButton("Iniciar Simulación del Periodo >");
        this.botonRestaurarAnterior = new JButton("Restaurar Valores Anteriores");

        this.scrollBarraIzquierda = construirBarraLateralIzquierda();
        add(scrollBarraIzquierda, BorderLayout.WEST);

        // 3. Área Derecha Principal: Mapa arriba + Fila inferior de 3 paneles abajo
        this.exploradorSatelital = new PanelExploradorSatelitalPiura(
                this.controlador, this, this.cartografia);
        this.exploradorSatelital.setEscuchaCambioDia(new Runnable() {
            @Override
            public void run() {
                alCambiarDiaEnLineaTiempo();
            }
        });
        this.exploradorSatelital.setAccionEditarDia1(new Runnable() {
            @Override
            public void run() {
                desbloquearEdicionDia1();
            }
        });
        this.exploradorSatelital.setAccionCambioDuracion(new Runnable() {
            @Override
            public void run() {
                actualizarFichaTecnicaNodo(nodoSeleccionado);
            }
        });

        this.lblFichaTitulo = new JLabel("Región Piura");
        this.lblFichaUbicacion = new JLabel("Región Piura  |  8 Provincias  |  65 Distritos");
        this.lblFichaSeveridad = new JLabel("SIN LLUVIA / CONDICIÓN NORMAL");
        this.lblFichaSeveridad.setBackground(TemaVisualSIHC.fondoSolidoSeveridad(NivelSeveridad.VERDE_NORMAL));
        this.lblFichaSeveridad.setForeground(TemaVisualSIHC.textoSobreFondoSeveridad(NivelSeveridad.VERDE_NORMAL));
        this.lblFichaMetricasDia = new JLabel("Intensidad Actual: 0.0 mm/h  |  Suelo: 16%");
        this.lblFichaMetricasLinea2 = new JLabel("Riesgo de Huaico: 0%  |  Altitud: 29 m");
        this.areaRecomendacionCoer = new JTextArea(3, 24);
        this.botonAccionMapaFicha = new JButton("Seleccione una Provincia en el Mapa");
        this.lblNotaCuencas = new JLabel(
                "Estimación hidrológica desde lluvia en vivo (no mide compuertas físicas).");
        this.lblNotaCuencas.setFont(new Font(Font.SANS_SERIF, Font.ITALIC, 9));
        this.lblNotaCuencas.setForeground(TemaVisualSIHC.TEXTO_ATENUADO);
        this.lblNotaCuencas.setBorder(BorderFactory.createEmptyBorder(2, 4, 1, 4));
        this.panelRiosYRepresas = new PanelEstadoRiosYRepresas();
        this.modeloTablaDistritos = new ModeloTablaDistritos();
        this.tablaDistritos = new JTable(modeloTablaDistritos);
        this.panelFilaInferior = construirFilaInferiorDecision();

        JPanel panelDerechoPrincipal = new JPanel(new BorderLayout(0, 8));
        panelDerechoPrincipal.setBackground(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
        panelDerechoPrincipal.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 8));
        panelDerechoPrincipal.add(exploradorSatelital, BorderLayout.CENTER);
        panelDerechoPrincipal.add(panelFilaInferior, BorderLayout.SOUTH);
        add(panelDerechoPrincipal, BorderLayout.CENTER);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                detenerAnimaciones();
            }
        });

        LocalDate hoy = LocalDate.now();
        poblarComboDiasMes(hoy.getMonthValue());
        cargarClimatologiaNormalDelMes(hoy.getMonthValue());
        actualizarVisibilidadSegunModo(true);
        refrescarTodaLaInterfaz();
        pack();
        setLocationRelativeTo(null);
    }

    /**
     * Detiene todas las animaciones y temporizadores activos de la interfaz.
     */
    public void detenerAnimaciones() {
        exploradorSatelital.detenerAnimaciones();
    }

    /**
     * Retorna el explorador cartográfico central de 3 niveles.
     *
     * @return instancia de {@link PanelExploradorSatelitalPiura}.
     */
    public PanelExploradorSatelitalPiura getExploradorSatelital() {
        return exploradorSatelital;
    }

    /**
     * Retorna el contenedor deslizable de la barra lateral izquierda.
     *
     * @return instancia de {@link JScrollPane} izquierdo.
     */
    public JScrollPane getScrollBarraIzquierda() {
        return scrollBarraIzquierda;
    }

    /**
     * Retorna la fila inferior de 3 tarjetas situada debajo del mapa.
     *
     * @return instancia de {@link JPanel} inferior.
     */
    public JPanel getPanelFilaInferior() {
        return panelFilaInferior;
    }

    /**
     * Retorna el botón contextual de navegación dentro de {@code DIAGNÓSTICO DEL TERRITORIO SELECCIONADO}.
     *
     * @return instancia de {@link JButton} contextual.
     */
    public JButton getBotonAccionMapaFicha() {
        return botonAccionMapaFicha;
    }

    /**
     * Retorna la etiqueta de severidad del panel de diagnóstico inferior.
     *
     * @return instancia de {@link JLabel} con color de fondo 100% sólido.
     */
    public JLabel getEtiquetaFichaSeveridad() {
        return lblFichaSeveridad;
    }

    /**
     * Retorna la unidad pluvial activa según el modo ({@code "mm/h"} en vivo, {@code "mm/día"} en simulador).
     *
     * @return cadena de unidad pluvial activa.
     */
    public String obtenerUnidadLluviaActiva() {
        return (controlador != null && controlador.esModoTiempoRealEnVivo()) ? "mm/h" : "mm/día";
    }

    /**
     * Retorna el badge superior de precipitación media regional.
     *
     * @return instancia de {@link JLabel}.
     */
    public JLabel getEtiquetaKpiLluvia() {
        return etiquetaKpiLluvia;
    }

    /**
     * Retorna la línea métrica de intensidad/lluvia en la tarjeta de diagnóstico.
     *
     * @return instancia de {@link JLabel}.
     */
    public JLabel getEtiquetaFichaMetricasDia() {
        return lblFichaMetricasDia;
    }

    /**
     * Retorna la tabla de alertas activas por distrito.
     *
     * @return instancia de {@link JTable}.
     */
    public JTable getTablaDistritos() {
        return tablaDistritos;
    }

    /**
     * Retorna el título actual de la tarjeta de cuencas y represas.
     *
     * @return título de sección vigente según el modo activo.
     */
    public String getTituloSeccionCuencas() {
        return tituloSeccionCuencasActual;
    }

    /**
     * Retorna la nota aclaratoria inferior del panel de cuencas y represas.
     *
     * @return instancia de {@link JLabel}.
     */
    public JLabel getEtiquetaNotaCuencas() {
        return lblNotaCuencas;
    }

    /**
     * Retorna el resumen textual actualmente renderizado en las barras de cuencas/represas.
     *
     * @return texto concatenado de las 4 barras.
     */
    public String getResumenCuencasVisible() {
        return panelRiosYRepresas.obtenerResumenTextoVisible();
    }

    /**
     * Sincroniza en segundo plano la telemetría multipunto de las 8 provincias de Piura
     * sin mostrar ventanas emergentes al iniciar en modo gráfico interactivo.
     */
    public void sincronizarTelemetriaEnVivoSilenciosa() {
        consultarTelemetriaEnVivo(false);
    }

    /**
     * Activa programáticamente el modo Clima de Hoy (En Vivo).
     */
    public void activarModoEnVivo() {
        exploradorSatelital.pausarReproduccion();
        botonModoEnVivo.setSelected(true);
        this.simulacionActivaBloqueada = false;
        actualizarVisibilidadSegunModo(true);
        ParametrosSimulacion params = crearParametrosClimaActualBase();
        controlador.ejecutarSimulacion(params);
        refrescarTodaLaInterfaz();
    }

    /**
     * Activa programáticamente el modo Simulador Día a Día con climatología normal del mes
     * seleccionado e inicia la simulación bloqueando los deslizadores para seguimiento diario.
     */
    public void activarModoSimuladorDiario() {
        botonModoSimulador.setSelected(true);
        actualizarVisibilidadSegunModo(false);
        int mesSel = obtenerMesInicioActual();
        cargarClimatologiaNormalDelMes(mesSel);
        iniciarSimulacionPeriodoActual();
    }

    /**
     * Ejecuta la simulación del período configurado y bloquea los deslizadores climáticos para que
     * avancen automáticamente conforme se recorren los días {@code 1..30/90}.
     */
    public void iniciarSimulacionPeriodoActual() {
        if (!botonModoSimulador.isSelected()) {
            botonModoSimulador.setSelected(true);
            actualizarVisibilidadSegunModo(false);
        }
        ParametrosSimulacion params = leerParametrosDesdeControles();
        this.parametrosDia1Configurados = new ParametrosSimulacion(params);
        controlador.ejecutarSimulacion(params);
        this.simulacionActivaBloqueada = true;
        establecerControlesSimuladorHabilitados(false);
        sincronizarSlidersConEstadoDia(controlador.getEstadoDiaActivo());
        refrescarTodaLaInterfaz();
    }

    /**
     * Desbloquea los controles y restaura los valores iniciales del Día 1 para que el usuario
     * pueda modificar parámetros antes de iniciar una nueva simulación.
     */
    public void desbloquearEdicionDia1() {
        exploradorSatelital.pausarReproduccion();
        this.simulacionActivaBloqueada = false;
        establecerControlesSimuladorHabilitados(true);
        if (this.parametrosDia1Configurados != null) {
            aplicarParametrosASlidersSinDisparo(this.parametrosDia1Configurados);
        }
        if (controlador.getEvolucionActual() != null && !controlador.getEvolucionActual().estaVacia()) {
            controlador.seleccionarDiaEvolucion(1);
        }
        refrescarTodaLaInterfaz();
    }

    /**
     * Selecciona uno de los 3 modos temporales del simulador.
     *
     * @param modo modo temporal de inicio ({@link ModoTemporalSimulacion}).
     */
    public void seleccionarModoTemporal(ModoTemporalSimulacion modo) {
        if (modo == null) {
            return;
        }
        comboModoTemporal.setSelectedIndex(modo.ordinal());
        actualizarVisibilidadModoTemporal();
        int mesSel = obtenerMesInicioActual();
        cargarClimatologiaNormalDelMes(mesSel);
        if (botonModoSimulador.isSelected()) {
            iniciarSimulacionPeriodoActual();
        }
    }

    /**
     * Configura una fecha exacta de inicio ({@code Día + Mes}), carga la climatología normal real
     * de ese mes e inicia la simulación del período de 30 días.
     *
     * @param dia día exacto (1..31).
     * @param mes mes (1..12).
     */
    public void seleccionarFechaInicioExacta(int dia, int mes) {
        int m = Math.max(1, Math.min(12, mes));
        int d = Math.max(1, Math.min(EstacionAnual.diasEnMes(m), dia));
        this.actualizandoControlesPorDia = true;
        try {
            comboModoTemporal.setSelectedIndex(0);
            comboMesFecha.setSelectedIndex(m - 1);
            poblarComboDiasMes(m);
            comboDiaFecha.setSelectedIndex(d - 1);
            actualizarVisibilidadModoTemporal();
        } finally {
            this.actualizandoControlesPorDia = false;
        }
        cargarClimatologiaNormalDelMes(m);
        iniciarSimulacionPeriodoActual();
    }

    /**
     * Indica si el modo Clima de Hoy (En Vivo) se encuentra activo.
     *
     * @return {@code true} si está en modo En Vivo.
     */
    public boolean isModoEnVivoActivo() {
        return botonModoEnVivo.isSelected();
    }

    /**
     * Indica si los deslizadores del simulador están actualmente bloqueados durante una corrida activa.
     *
     * @return {@code true} si están bloqueados y en movimiento automático día a día.
     */
    public boolean isSlidersSimuladorBloqueados() {
        return simulacionActivaBloqueada && !sliderTsm.isEnabled();
    }

    public double getValorSliderTsmC() {
        return sliderTsm.getValue() / 10.0;
    }

    public double getValorSliderHumedadPorc() {
        return sliderHumedad.getValue();
    }

    public double getValorSliderSueloApiPorc() {
        return sliderApiSuelo.getValue();
    }

    public double getValorSliderEmbalsesPorc() {
        return sliderEmbalses.getValue();
    }

    @Override
    public void alSeleccionarNodo(NodoArbolTerritorial nodo) {
        if (nodo == null) {
            return;
        }
        this.nodoSeleccionado = nodo;
        actualizarFichaTecnicaNodo(nodo);
    }

    private void alCambiarDiaEnLineaTiempo() {
        if (botonModoSimulador.isSelected() && simulacionActivaBloqueada) {
            sincronizarSlidersConEstadoDia(controlador.getEstadoDiaActivo());
        }
        refrescarIndicadoresYBarraDerecha();
    }

    private void sincronizarSlidersConEstadoDia(EstadoDiaSimulado estDia) {
        if (estDia == null) {
            return;
        }
        this.actualizandoControlesPorDia = true;
        try {
            sliderTsm.setValue(clampInt((int) Math.round(estDia.getTsmDiaC() * 10.0), 170, 310));
            sliderAnomaliaTsm.setValue(clampInt((int) Math.round(estDia.getAnomaliaTsmDiaC() * 10.0), -30, 60));
            sliderHumedad.setValue(clampInt((int) Math.round(estDia.getHumedadDiaPorc()), 35, 100));
            sliderVientoVel.setValue(clampInt((int) Math.round(estDia.getVientoDiaMs() * 10.0), 0, 250));
            sliderPresion.setValue(clampInt((int) Math.round(estDia.getPresionDiaHpa()), 995, 1018));
            sliderApiSuelo.setValue(clampInt((int) Math.round(estDia.getSaturacionSueloMediaPorc()), 0, 100));
            sliderEmbalses.setValue(clampInt((int) Math.round(estDia.getNivelRepresaPoechosPorc()), 10, 100));
        } finally {
            this.actualizandoControlesPorDia = false;
        }
    }

    private void cargarClimatologiaNormalDelMes(int mes) {
        this.actualizandoControlesPorDia = true;
        try {
            int tsm10;
            int anom10 = 0;
            int hr;
            int viento10;
            int pres;
            int api;
            int emb;
            int tempAire10;
            int cape;
            int zcit10;
            int trasv100;

            if (mes == 2 || mes == 3) {
                tsm10 = 252;
                hr = 72;
                viento10 = 26;
                pres = 1011;
                api = 32;
                emb = 60;
                tempAire10 = 284;
                cape = 650;
                zcit10 = -2;
                trasv100 = 32;
            } else if (mes == 1 || mes == 4) {
                tsm10 = 244;
                hr = 69;
                viento10 = 25;
                pres = 1012;
                api = 24;
                emb = 54;
                tempAire10 = 274;
                cape = 450;
                zcit10 = 6;
                trasv100 = 26;
            } else if (mes == 11 || mes == 12) {
                tsm10 = (mes == 12) ? 224 : 214;
                hr = 67;
                viento10 = 30;
                pres = 1013;
                api = 18;
                emb = 46;
                tempAire10 = (mes == 12) ? 256 : 242;
                cape = 180;
                zcit10 = 22;
                trasv100 = 20;
            } else {
                tsm10 = 204;
                hr = 65;
                viento10 = 32;
                pres = 1014;
                api = 14;
                emb = 44;
                tempAire10 = 230;
                cape = 140;
                zcit10 = 28;
                trasv100 = 15;
            }

            sliderTsm.setValue(tsm10);
            sliderAnomaliaTsm.setValue(anom10);
            sliderHumedad.setValue(hr);
            sliderVientoVel.setValue(viento10);
            sliderPresion.setValue(pres);
            sliderApiSuelo.setValue(api);
            sliderEmbalses.setValue(emb);
            sliderTempAire.setValue(tempAire10);
            sliderCape.setValue(cape);
            sliderVientoDir.setValue(210);
            sliderZcit.setValue(zcit10);
            sliderTrasvase.setValue(trasv100);
            sliderOrografico.setValue(100);
        } finally {
            this.actualizandoControlesPorDia = false;
        }
    }

    private ParametrosSimulacion crearParametrosClimaActualBase() {
        NodoArbolTerritorial[] nodosDist = controlador.getArbolTerritorial()
                .obtenerNodosPorNivel(NivelJerarquia.DISTRITO);
        String[] ubigeos = new String[nodosDist.length];
        for (int i = 0; i < nodosDist.length; i++) {
            ubigeos[i] = nodosDist[i].getEntidad().getCodigoUbigeo();
        }
        if (this.ultimaTelemetria65Ubigeos != null && this.ultimaTelemetria65Registros != null) {
            return ParametrosSimulacion.paraTiempoRealEnVivo65Distritos(
                    this.ultimaTelemetria65Ubigeos, this.ultimaTelemetria65Registros, 46.0);
        }
        RegistroHidroClimatico[] respaldo65 = ClienteTelemetriaOpenMeteo.construirRespaldo65Distritos(nodosDist, 21.4);
        return ParametrosSimulacion.paraTiempoRealEnVivo65Distritos(ubigeos, respaldo65, 46.0);
    }

    private void configurarIconoVentana() {
        try (InputStream flujo = VentanaPrincipalSIHC.class.getResourceAsStream("/icono_sihc.png")) {
            if (flujo != null) {
                BufferedImage icono = ImageIO.read(flujo);
                if (icono != null) {
                    setIconImage(icono);
                    return;
                }
            }
        } catch (Exception ex) {
            // Ignorar si no existe el icono en classpath y probar respaldo local
        }
        File archivoLocal = new File("src/main/resources/icono_sihc.png");
        if (archivoLocal.isFile()) {
            try (InputStream flujoLocal = new FileInputStream(archivoLocal)) {
                BufferedImage iconoLocal = ImageIO.read(flujoLocal);
                if (iconoLocal != null) {
                    setIconImage(iconoLocal);
                }
            } catch (Exception ex) {
                // Continuar sin icono personalizado si el archivo no puede leerse
            }
        }
    }

    private JPanel construirBarraSuperior() {
        JPanel barra = new JPanel(new BorderLayout(10, 6));
        barra.setBackground(TemaVisualSIHC.FONDO_PANEL);
        barra.setBorder(TemaVisualSIHC.crearBordeTarjeta(8, 12));

        JPanel izq = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 2));
        izq.setOpaque(false);
        JLabel titulo = new JLabel("SIHC-PIURA");
        titulo.setFont(TemaVisualSIHC.FUENTE_TITULO);
        titulo.setForeground(TemaVisualSIHC.CIAN_TELEMETRIA);
        JLabel sub = new JLabel("Centro de Monitoreo Pluvial, Cuencas y Alerta Temprana");
        sub.setFont(TemaVisualSIHC.FUENTE_ETIQUETA);
        sub.setForeground(TemaVisualSIHC.TEXTO_SECUNDARIO);
        izq.add(titulo);
        izq.add(sub);

        JPanel centro = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        centro.setOpaque(false);
        TemaVisualSIHC.estilizarCampoTexto(campoBusqueda);
        campoBusqueda.setToolTipText("Escriba provincia, distrito o UBIGEO (ej. Paita, Canchaque o 200501)");
        campoBusqueda.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ejecutarBusquedaRapida();
            }
        });
        JButton btnBuscar = new JButton("Ir");
        TemaVisualSIHC.estilizarBoton(btnBuscar, TemaVisualSIHC.INDIGO_ACENTO);
        btnBuscar.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ejecutarBusquedaRapida();
            }
        });
        centro.add(crearEtiquetaTenue("Buscar lugar:"));
        centro.add(campoBusqueda);
        centro.add(btnBuscar);

        JPanel der = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        der.setOpaque(false);
        der.add(etiquetaKpiModo);
        der.add(etiquetaKpiLluvia);
        der.add(etiquetaKpiAlertas);

        JPanel contenedor = new JPanel(new BorderLayout(10, 0));
        contenedor.setOpaque(false);
        contenedor.add(izq, BorderLayout.WEST);
        contenedor.add(centro, BorderLayout.CENTER);
        contenedor.add(der, BorderLayout.EAST);

        barra.add(contenedor, BorderLayout.CENTER);
        return barra;
    }

    private JScrollPane construirBarraLateralIzquierda() {
        final PanelColumnaAjustable columna = new PanelColumnaAjustable();
        columna.setLayout(new BoxLayout(columna, BoxLayout.Y_AXIS));
        columna.setBackground(TemaVisualSIHC.FONDO_PANEL);
        columna.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        // 1. MODO DE OPERACIÓN
        JPanel tarjetaModo = crearTarjetaSeccion("1. MODO DE OPERACIÓN");
        tarjetaModo.setLayout(new GridLayout(1, 2, 8, 4));
        ButtonGroup grupoModo = new ButtonGroup();
        grupoModo.add(botonModoEnVivo);
        grupoModo.add(botonModoSimulador);
        estilizarToggleModo(botonModoEnVivo);
        estilizarToggleModo(botonModoSimulador);

        botonModoEnVivo.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                activarModoEnVivo();
            }
        });
        botonModoSimulador.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                activarModoSimuladorDiario();
            }
        });
        tarjetaModo.add(botonModoEnVivo);
        tarjetaModo.add(botonModoSimulador);
        tarjetaModo.setMaximumSize(new Dimension(440, 74));

        // Tarjeta informativa para Clima de Hoy (En Vivo)
        this.panelEnVivoInfo = crearTarjetaSeccion("OBSERVACIONES REALES DE HOY");
        panelEnVivoInfo.setLayout(new BoxLayout(panelEnVivoInfo, BoxLayout.Y_AXIS));
        JTextArea notaVivo = new JTextArea(
                "Se muestran las condiciones meteorológicas reales de las 8 provincias de Piura. "
                + "En días sin lluvia, el acumulado costero y urbano permanece en 0.0 mm. "
                + "Cambie a \"Simulador Día a Día\" para explorar la evolución de 30 o 90 días.");
        notaVivo.setEditable(false);
        notaVivo.setLineWrap(true);
        notaVivo.setWrapStyleWord(true);
        notaVivo.setOpaque(false);
        notaVivo.setForeground(TemaVisualSIHC.TEXTO_SECUNDARIO);
        notaVivo.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        notaVivo.setBorder(BorderFactory.createEmptyBorder(2, 2, 8, 2));
        notaVivo.setMaximumSize(new Dimension(422, 92));
        alinearIzquierda(notaVivo);

        TemaVisualSIHC.estilizarBoton(botonTelemetria, new Color(0x0E, 0x74, 0x90));
        TemaVisualSIHC.estilizarBoton(botonImportarCsv, TemaVisualSIHC.FONDO_PANEL);
        botonTelemetria.setMaximumSize(new Dimension(422, 34));
        botonImportarCsv.setMaximumSize(new Dimension(422, 34));
        alinearIzquierda(botonTelemetria);
        alinearIzquierda(botonImportarCsv);

        botonTelemetria.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                consultarTelemetriaEnVivo(true);
            }
        });
        botonImportarCsv.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                importarCsvEstacion();
            }
        });

        etiquetaEstadoTelemetria.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        etiquetaEstadoTelemetria.setForeground(TemaVisualSIHC.CIAN_TELEMETRIA);
        etiquetaEstadoTelemetria.setMaximumSize(new Dimension(422, 22));
        alinearIzquierda(etiquetaEstadoTelemetria);

        panelEnVivoInfo.add(notaVivo);
        panelEnVivoInfo.add(botonTelemetria);
        panelEnVivoInfo.add(Box.createVerticalStrut(6));
        panelEnVivoInfo.add(botonImportarCsv);
        panelEnVivoInfo.add(Box.createVerticalStrut(6));
        panelEnVivoInfo.add(etiquetaEstadoTelemetria);
        panelEnVivoInfo.setMaximumSize(new Dimension(440, 224));

        // Contenedor del Simulador (Secciones 2 y 3)
        this.panelControlesSimulador = new JPanel();
        panelControlesSimulador.setLayout(new BoxLayout(panelControlesSimulador, BoxLayout.Y_AXIS));
        panelControlesSimulador.setOpaque(false);
        panelControlesSimulador.setMaximumSize(new Dimension(440, Integer.MAX_VALUE));

        // 2. PERIODO DE INICIO DE LA SIMULACIÓN
        JPanel tarjetaPeriodo = crearTarjetaSeccion("2. PERIODO DE INICIO DE LA SIMULACIÓN");
        tarjetaPeriodo.setLayout(new BoxLayout(tarjetaPeriodo, BoxLayout.Y_AXIS));
        tarjetaPeriodo.setMaximumSize(new Dimension(440, 182));

        TemaVisualSIHC.estilizarCombo(comboModoTemporal);
        TemaVisualSIHC.estilizarCombo(comboDiaFecha);
        TemaVisualSIHC.estilizarCombo(comboMesFecha);
        TemaVisualSIHC.estilizarCombo(comboMesCompleto);
        TemaVisualSIHC.estilizarCombo(comboEstacionCompleta);
        comboModoTemporal.setMaximumSize(new Dimension(422, 30));

        LocalDate hoy = LocalDate.now();
        comboMesFecha.setSelectedIndex(hoy.getMonthValue() - 1);
        comboMesCompleto.setSelectedIndex(hoy.getMonthValue() - 1);
        poblarComboDiasMes(hoy.getMonthValue());
        comboDiaFecha.setSelectedIndex(Math.min(hoy.getDayOfMonth() - 1, comboDiaFecha.getItemCount() - 1));
        comboEstacionCompleta.setSelectedIndex(
                EstacionAnual.desdeFecha(hoy.getDayOfMonth(), hoy.getMonthValue()).ordinal());

        this.panelSelectorFechaExacta = new JPanel(new GridLayout(1, 2, 10, 0));
        panelSelectorFechaExacta.setOpaque(false);
        panelSelectorFechaExacta.setMaximumSize(new Dimension(422, 48));
        panelSelectorFechaExacta.add(envolverConEtiqueta("Día inicio:", comboDiaFecha));
        panelSelectorFechaExacta.add(envolverConEtiqueta("Mes inicio:", comboMesFecha));

        this.panelSelectorMesCompleto = new JPanel(new BorderLayout(4, 2));
        panelSelectorMesCompleto.setOpaque(false);
        panelSelectorMesCompleto.setMaximumSize(new Dimension(422, 48));
        panelSelectorMesCompleto.add(envolverConEtiqueta("Mes completo (30 días):", comboMesCompleto),
                BorderLayout.CENTER);

        this.panelSelectorEstacionCompleta = new JPanel(new BorderLayout(4, 2));
        panelSelectorEstacionCompleta.setOpaque(false);
        panelSelectorEstacionCompleta.setMaximumSize(new Dimension(422, 48));
        panelSelectorEstacionCompleta.add(envolverConEtiqueta("Estación peruana (90 días):", comboEstacionCompleta),
                BorderLayout.CENTER);

        etiquetaResumenCalendario.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        etiquetaResumenCalendario.setForeground(TemaVisualSIHC.CIAN_TELEMETRIA);
        etiquetaResumenCalendario.setOpaque(true);
        etiquetaResumenCalendario.setBackground(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
        etiquetaResumenCalendario.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TemaVisualSIHC.BORDE_SUTIL, 1),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)));
        etiquetaResumenCalendario.setMaximumSize(new Dimension(422, 30));

        comboModoTemporal.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (actualizandoControlesPorDia) {
                    return;
                }
                actualizarVisibilidadModoTemporal();
                cargarClimatologiaNormalDelMes(obtenerMesInicioActual());
            }
        });
        comboMesFecha.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (actualizandoControlesPorDia) {
                    return;
                }
                int mesSel = comboMesFecha.getSelectedIndex() + 1;
                poblarComboDiasMes(mesSel);
                cargarClimatologiaNormalDelMes(mesSel);
                actualizarBadgeCalendario();
            }
        });
        ActionListener listenerFechaCambio = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (actualizandoControlesPorDia) {
                    return;
                }
                cargarClimatologiaNormalDelMes(obtenerMesInicioActual());
                actualizarBadgeCalendario();
            }
        };
        comboDiaFecha.addActionListener(listenerFechaCambio);
        comboMesCompleto.addActionListener(listenerFechaCambio);
        comboEstacionCompleta.addActionListener(listenerFechaCambio);

        alinearIzquierda(comboModoTemporal);
        alinearIzquierda(panelSelectorFechaExacta);
        alinearIzquierda(panelSelectorMesCompleto);
        alinearIzquierda(panelSelectorEstacionCompleta);
        alinearIzquierda(etiquetaResumenCalendario);

        tarjetaPeriodo.add(comboModoTemporal);
        tarjetaPeriodo.add(Box.createVerticalStrut(6));
        tarjetaPeriodo.add(panelSelectorFechaExacta);
        tarjetaPeriodo.add(panelSelectorMesCompleto);
        tarjetaPeriodo.add(panelSelectorEstacionCompleta);
        tarjetaPeriodo.add(Box.createVerticalStrut(6));
        tarjetaPeriodo.add(etiquetaResumenCalendario);

        // 3. CONDICIONES INICIALES / EVOLUCIÓN DIARIA (BLOQUEABLES Y AUTO-ANIMADAS)
        JPanel tarjetaCondiciones = crearTarjetaSeccion("3. CONDICIONES DEL CLIMA Y SUELO");
        tarjetaCondiciones.setLayout(new BoxLayout(tarjetaCondiciones, BoxLayout.Y_AXIS));
        tarjetaCondiciones.setMaximumSize(new Dimension(440, 350));

        etiquetaEstadoSliders.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        etiquetaEstadoSliders.setForeground(TemaVisualSIHC.COLOR_AMARILLO);
        etiquetaEstadoSliders.setMaximumSize(new Dimension(422, 20));
        alinearIzquierda(etiquetaEstadoSliders);
        tarjetaCondiciones.add(etiquetaEstadoSliders);
        tarjetaCondiciones.add(Box.createVerticalStrut(4));

        tarjetaCondiciones.add(crearFilaSlider("Temperatura del Mar - TSM (°C)", sliderTsm, lblValTsm, 10.0, " °C"));
        tarjetaCondiciones.add(crearFilaSlider("Humedad del Aire (%)", sliderHumedad, lblValHumedad, 1.0, " %"));
        tarjetaCondiciones.add(crearFilaSlider("Velocidad del Viento (m/s)", sliderVientoVel, lblValVientoVel, 10.0, " m/s"));
        tarjetaCondiciones.add(crearFilaSlider("Presión Atmosférica (hPa)", sliderPresion, lblValPresion, 1.0, " hPa"));
        tarjetaCondiciones.add(crearFilaSlider("Humedad del Suelo (%)", sliderApiSuelo, lblValApiSuelo, 1.0, " %"));
        tarjetaCondiciones.add(crearFilaSlider("Nivel de Represas (%)", sliderEmbalses, lblValEmbalses, 1.0, " %"));

        TemaVisualSIHC.estilizarBoton(botonAlternarAvanzados, TemaVisualSIHC.FONDO_TARJETA);
        botonAlternarAvanzados.setMaximumSize(new Dimension(440, 32));
        alinearIzquierda(botonAlternarAvanzados);
        botonAlternarAvanzados.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                avanzadosVisibles = !avanzadosVisibles;
                panelParametrosAvanzados.setVisible(avanzadosVisibles);
                botonAlternarAvanzados.setText(avanzadosVisibles
                        ? "- Ocultar Parámetros Avanzados"
                        : "+ Parámetros Avanzados");
                columna.revalidate();
                columna.repaint();
            }
        });

        this.panelParametrosAvanzados = crearTarjetaSeccion("PARÁMETROS SECUNDARIOS");
        panelParametrosAvanzados.setLayout(new BoxLayout(panelParametrosAvanzados, BoxLayout.Y_AXIS));
        panelParametrosAvanzados.setMaximumSize(new Dimension(440, 365));
        panelParametrosAvanzados.add(crearFilaSlider("Calentamiento Oceánico (°C)", sliderAnomaliaTsm, lblValAnomalia, 10.0, " °C"));
        panelParametrosAvanzados.add(crearFilaSlider("Temperatura del Aire Costa (°C)", sliderTempAire, lblValTempAire, 10.0, " °C"));
        panelParametrosAvanzados.add(crearFilaSlider("Inestabilidad Atmosférica (CAPE)", sliderCape, lblValCape, 1.0, " J/kg"));
        panelParametrosAvanzados.add(crearFilaSlider("Dirección del Viento (°)", sliderVientoDir, lblValVientoDir, 1.0, "°"));
        panelParametrosAvanzados.add(crearFilaSlider("Posición Zona Lluvias (ZCIT)", sliderZcit, lblValZcit, 10.0, "°"));
        panelParametrosAvanzados.add(crearFilaSlider("Humedad Amazónica", sliderTrasvase, lblValTrasvase, 100.0, ""));
        panelParametrosAvanzados.add(crearFilaSlider("Amplificación de Montaña", sliderOrografico, lblValOrografico, 100.0, "x"));
        panelParametrosAvanzados.setVisible(false);

        JPanel panelBotonesSim = new JPanel(new GridLayout(2, 1, 6, 6));
        panelBotonesSim.setOpaque(false);
        panelBotonesSim.setMaximumSize(new Dimension(440, 74));
        TemaVisualSIHC.estilizarBoton(botonIniciarOModificarSim, TemaVisualSIHC.INDIGO_ACENTO);
        TemaVisualSIHC.estilizarBoton(botonRestaurarAnterior, TemaVisualSIHC.FONDO_TARJETA_ELEVADA);
        botonIniciarOModificarSim.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (simulacionActivaBloqueada) {
                    desbloquearEdicionDia1();
                } else {
                    iniciarSimulacionPeriodoActual();
                }
            }
        });
        botonRestaurarAnterior.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                deshacerUltimaSimulacion();
            }
        });
        panelBotonesSim.add(botonIniciarOModificarSim);
        panelBotonesSim.add(botonRestaurarAnterior);
        alinearIzquierda(panelBotonesSim);

        alinearIzquierda(tarjetaPeriodo);
        alinearIzquierda(tarjetaCondiciones);
        alinearIzquierda(panelParametrosAvanzados);

        panelControlesSimulador.add(tarjetaPeriodo);
        panelControlesSimulador.add(Box.createVerticalStrut(6));
        panelControlesSimulador.add(tarjetaCondiciones);
        panelControlesSimulador.add(Box.createVerticalStrut(6));
        panelControlesSimulador.add(botonAlternarAvanzados);
        panelControlesSimulador.add(Box.createVerticalStrut(4));
        panelControlesSimulador.add(panelParametrosAvanzados);
        panelControlesSimulador.add(Box.createVerticalStrut(8));
        panelControlesSimulador.add(panelBotonesSim);

        alinearIzquierda(tarjetaModo);
        alinearIzquierda(panelEnVivoInfo);
        alinearIzquierda(panelControlesSimulador);

        columna.add(tarjetaModo);
        columna.add(Box.createVerticalStrut(6));
        columna.add(panelEnVivoInfo);
        columna.add(panelControlesSimulador);

        JScrollPane scroll = new JScrollPane(columna,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setPreferredSize(new Dimension(470, 760));
        scroll.setMinimumSize(new Dimension(470, 420));
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        TemaVisualSIHC.estilizarScrollPane(scroll);
        actualizarVisibilidadModoTemporal();
        return scroll;
    }

    private JPanel construirFilaInferiorDecision() {
        JPanel fila = new JPanel(new GridLayout(1, 3, 12, 0));
        fila.setOpaque(false);
        fila.setPreferredSize(new Dimension(980, 272));
        fila.setMinimumSize(new Dimension(760, 252));

        // Tarjeta 1: DIAGNÓSTICO DEL TERRITORIO SELECCIONADO
        JPanel ficha = crearTarjetaSeccion("DIAGNÓSTICO DEL TERRITORIO SELECCIONADO");
        ficha.setLayout(new BorderLayout(0, 5));

        JPanel cabeceraFicha = new JPanel();
        cabeceraFicha.setOpaque(false);
        cabeceraFicha.setLayout(new BoxLayout(cabeceraFicha, BoxLayout.Y_AXIS));

        lblFichaTitulo.setFont(TemaVisualSIHC.FUENTE_SUBTITULO);
        lblFichaTitulo.setForeground(TemaVisualSIHC.TEXTO_PRIMARIO);
        lblFichaUbicacion.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        lblFichaUbicacion.setForeground(TemaVisualSIHC.CIAN_TELEMETRIA);

        lblFichaSeveridad.setFont(TemaVisualSIHC.FUENTE_ETIQUETA_NEGRITA);
        lblFichaSeveridad.setOpaque(true);
        lblFichaSeveridad.setHorizontalAlignment(JLabel.CENTER);
        lblFichaSeveridad.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));

        lblFichaMetricasDia.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        lblFichaMetricasDia.setForeground(TemaVisualSIHC.TEXTO_PRIMARIO);
        lblFichaMetricasLinea2.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        lblFichaMetricasLinea2.setForeground(TemaVisualSIHC.TEXTO_SECUNDARIO);

        alinearIzquierda(lblFichaTitulo);
        alinearIzquierda(lblFichaUbicacion);
        alinearIzquierda(lblFichaSeveridad);
        alinearIzquierda(lblFichaMetricasDia);
        alinearIzquierda(lblFichaMetricasLinea2);

        cabeceraFicha.add(lblFichaTitulo);
        cabeceraFicha.add(Box.createVerticalStrut(2));
        cabeceraFicha.add(lblFichaUbicacion);
        cabeceraFicha.add(Box.createVerticalStrut(4));
        cabeceraFicha.add(lblFichaSeveridad);
        cabeceraFicha.add(Box.createVerticalStrut(4));
        cabeceraFicha.add(lblFichaMetricasDia);
        cabeceraFicha.add(Box.createVerticalStrut(1));
        cabeceraFicha.add(lblFichaMetricasLinea2);

        areaRecomendacionCoer.setEditable(false);
        areaRecomendacionCoer.setLineWrap(true);
        areaRecomendacionCoer.setWrapStyleWord(true);
        areaRecomendacionCoer.setBackground(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
        areaRecomendacionCoer.setForeground(TemaVisualSIHC.TEXTO_PRIMARIO);
        areaRecomendacionCoer.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        areaRecomendacionCoer.setBorder(BorderFactory.createEmptyBorder(5, 7, 5, 7));
        JScrollPane scrollRec = new JScrollPane(areaRecomendacionCoer,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        TemaVisualSIHC.estilizarScrollPane(scrollRec);

        TemaVisualSIHC.estilizarBoton(botonAccionMapaFicha, TemaVisualSIHC.INDIGO_ACENTO);
        botonAccionMapaFicha.setPreferredSize(new Dimension(250, 30));
        botonAccionMapaFicha.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ejecutarAccionContextualFicha();
            }
        });

        ficha.add(cabeceraFicha, BorderLayout.NORTH);
        ficha.add(scrollRec, BorderLayout.CENTER);
        ficha.add(botonAccionMapaFicha, BorderLayout.SOUTH);

        // Tarjeta 2: ESCORRENTÍA ESTIMADA EN CUENCAS (En Vivo) / ESTADO SIMULADO DE RÍOS Y REPRESAS (Simulador)
        this.seccionCuencas = crearTarjetaSeccion(tituloSeccionCuencasActual);
        this.seccionCuencas.setLayout(new BorderLayout(0, 2));
        this.seccionCuencas.add(panelRiosYRepresas, BorderLayout.CENTER);
        this.seccionCuencas.add(lblNotaCuencas, BorderLayout.SOUTH);

        // Tarjeta 3: ALERTAS ACTIVAS POR DISTRITO (3 columnas proporcionadas sin truncamientos)
        JPanel seccionAlertas = crearTarjetaSeccion("ALERTAS ACTIVAS POR DISTRITO");
        seccionAlertas.setLayout(new BorderLayout(4, 4));

        tablaDistritos.setBackground(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
        tablaDistritos.setForeground(TemaVisualSIHC.TEXTO_PRIMARIO);
        tablaDistritos.setGridColor(TemaVisualSIHC.BORDE_SUTIL);
        tablaDistritos.setRowHeight(22);
        tablaDistritos.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        tablaDistritos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablaDistritos.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        tablaDistritos.getTableHeader().setBackground(TemaVisualSIHC.FONDO_TARJETA);
        tablaDistritos.getTableHeader().setForeground(TemaVisualSIHC.CIAN_TELEMETRIA);
        tablaDistritos.getTableHeader().setFont(TemaVisualSIHC.FUENTE_PEQUENA);

        RenderizadorSeveridadTabla renderSev = new RenderizadorSeveridadTabla();
        for (int c = 0; c < tablaDistritos.getColumnCount(); c++) {
            tablaDistritos.getColumnModel().getColumn(c).setCellRenderer(renderSev);
        }
        tablaDistritos.getColumnModel().getColumn(0).setPreferredWidth(115);
        tablaDistritos.getColumnModel().getColumn(1).setPreferredWidth(68);
        tablaDistritos.getColumnModel().getColumn(2).setPreferredWidth(156);

        tablaDistritos.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int fila = tablaDistritos.getSelectedRow();
                AlertaEmergencia alerta = modeloTablaDistritos.obtenerAlertaEn(fila);
                if (alerta != null) {
                    NodoArbolTerritorial nodo = controlador.getTablaHashNodos().buscar(alerta.getCodigoUbigeo());
                    if (nodo != null) {
                        if (e.getClickCount() >= 2) {
                            exploradorSatelital.entrarDistrito3D(nodo);
                        }
                        alSeleccionarNodo(nodo);
                    }
                }
            }
        });

        JScrollPane scrollTabla = new JScrollPane(tablaDistritos);
        TemaVisualSIHC.estilizarScrollPane(scrollTabla);
        seccionAlertas.add(scrollTabla, BorderLayout.CENTER);

        fila.add(ficha);
        fila.add(seccionCuencas);
        fila.add(seccionAlertas);
        return fila;
    }

    private void ejecutarAccionContextualFicha() {
        int nivel = exploradorSatelital.getNivelActual();
        if (nivel == PanelExploradorSatelitalPiura.NIVEL_DISTRITAL_3D) {
            exploradorSatelital.volverNivelAnterior();
            if (exploradorSatelital.getNodoProvinciaActual() != null) {
                this.nodoSeleccionado = exploradorSatelital.getNodoProvinciaActual();
            }
        } else if (nivel == PanelExploradorSatelitalPiura.NIVEL_PROVINCIAL) {
            if (nodoSeleccionado != null
                    && nodoSeleccionado.getEntidad().getNivel() == NivelJerarquia.DISTRITO) {
                exploradorSatelital.entrarDistrito3D(nodoSeleccionado);
            } else {
                exploradorSatelital.mostrarNivelRegional();
                this.nodoSeleccionado = controlador.getArbolTerritorial().getRaiz();
            }
        } else {
            if (nodoSeleccionado != null
                    && nodoSeleccionado.getEntidad().getNivel() == NivelJerarquia.PROVINCIA) {
                exploradorSatelital.entrarProvincia(nodoSeleccionado);
            } else if (nodoSeleccionado != null
                    && nodoSeleccionado.getEntidad().getNivel() == NivelJerarquia.DISTRITO) {
                exploradorSatelital.entrarDistrito3D(nodoSeleccionado);
            }
        }
        actualizarFichaTecnicaNodo(nodoSeleccionado);
    }

    private JPanel crearFilaSlider(
            String nombre,
            final JSlider slider,
            final JLabel etiquetaValor,
            final double divisor,
            final String sufijo) {
        JPanel contenedor = new JPanel(new BorderLayout(4, 0));
        contenedor.setOpaque(false);
        contenedor.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        contenedor.setMaximumSize(new Dimension(422, 46));

        JPanel cabecera = new JPanel(new BorderLayout());
        cabecera.setOpaque(false);
        cabecera.add(crearEtiquetaTenue(nombre), BorderLayout.WEST);
        cabecera.add(etiquetaValor, BorderLayout.EAST);

        TemaVisualSIHC.estilizarSlider(slider);
        slider.setPreferredSize(new Dimension(410, 22));
        slider.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                int decimales = (divisor > 1.0) ? (divisor >= 100.0 ? 2 : 1) : 0;
                etiquetaValor.setText(TemaVisualSIHC.formatearDecimal(slider.getValue() / divisor, decimales) + sufijo);
            }
        });
        int decimalesIni = (divisor > 1.0) ? (divisor >= 100.0 ? 2 : 1) : 0;
        etiquetaValor.setText(TemaVisualSIHC.formatearDecimal(slider.getValue() / divisor, decimalesIni) + sufijo);

        contenedor.add(cabecera, BorderLayout.NORTH);
        contenedor.add(slider, BorderLayout.CENTER);
        return contenedor;
    }

    private static JPanel envolverConEtiqueta(String titulo, Component comp) {
        JPanel p = new JPanel(new BorderLayout(2, 2));
        p.setOpaque(false);
        p.add(crearEtiquetaTenue(titulo), BorderLayout.NORTH);
        p.add(comp, BorderLayout.CENTER);
        return p;
    }

    private void actualizarVisibilidadSegunModo(boolean enVivo) {
        this.panelEnVivoInfo.setVisible(enVivo);
        this.panelControlesSimulador.setVisible(!enVivo);
        Color cInactivo = TemaVisualSIHC.FONDO_TARJETA;
        botonModoEnVivo.setBackground(enVivo ? new Color(0x0E, 0x74, 0x90) : cInactivo);
        botonModoSimulador.setBackground(!enVivo ? TemaVisualSIHC.INDIGO_ACENTO : cInactivo);
    }

    private void establecerControlesSimuladorHabilitados(boolean habilitados) {
        comboModoTemporal.setEnabled(habilitados);
        comboDiaFecha.setEnabled(habilitados);
        comboMesFecha.setEnabled(habilitados);
        comboMesCompleto.setEnabled(habilitados);
        comboEstacionCompleta.setEnabled(habilitados);

        sliderTsm.setEnabled(habilitados);
        sliderHumedad.setEnabled(habilitados);
        sliderVientoVel.setEnabled(habilitados);
        sliderPresion.setEnabled(habilitados);
        sliderApiSuelo.setEnabled(habilitados);
        sliderEmbalses.setEnabled(habilitados);
        sliderAnomaliaTsm.setEnabled(habilitados);
        sliderTempAire.setEnabled(habilitados);
        sliderCape.setEnabled(habilitados);
        sliderVientoDir.setEnabled(habilitados);
        sliderZcit.setEnabled(habilitados);
        sliderTrasvase.setEnabled(habilitados);
        sliderOrografico.setEnabled(habilitados);

        if (habilitados) {
            botonIniciarOModificarSim.setText("Iniciar Simulación del Periodo >");
            botonIniciarOModificarSim.setBackground(TemaVisualSIHC.INDIGO_ACENTO);
            etiquetaEstadoSliders.setText("Configurando Día 1 (controles editables)");
            etiquetaEstadoSliders.setForeground(TemaVisualSIHC.COLOR_AMARILLO);
        } else {
            botonIniciarOModificarSim.setText("Modificar Condiciones Iniciales (Día 1)");
            botonIniciarOModificarSim.setBackground(new Color(0x0E, 0x74, 0x90));
            etiquetaEstadoSliders.setText("Simulación activa (seguimiento automático Día X)");
            etiquetaEstadoSliders.setForeground(TemaVisualSIHC.CIAN_TELEMETRIA);
        }
    }

    private void actualizarVisibilidadModoTemporal() {
        int idx = comboModoTemporal.getSelectedIndex();
        panelSelectorFechaExacta.setVisible(idx == 0);
        panelSelectorMesCompleto.setVisible(idx == 1);
        panelSelectorEstacionCompleta.setVisible(idx == 2);
        actualizarBadgeCalendario();
    }

    private int obtenerMesInicioActual() {
        int idx = comboModoTemporal.getSelectedIndex();
        if (idx == 0) {
            return comboMesFecha.getSelectedIndex() + 1;
        }
        if (idx == 1) {
            return comboMesCompleto.getSelectedIndex() + 1;
        }
        EstacionAnual est = EstacionAnual.values()[Math.max(0, comboEstacionCompleta.getSelectedIndex())];
        return EstacionAnual.fechaInicioPorEstacion(est)[1];
    }

    private void poblarComboDiasMes(int mes) {
        int maxDias = EstacionAnual.diasEnMes(mes);
        int selPrev = Math.max(0, comboDiaFecha.getSelectedIndex());
        String[] items = new String[maxDias];
        for (int d = 1; d <= maxDias; d++) {
            items[d - 1] = Integer.toString(d);
        }
        this.actualizandoControlesPorDia = true;
        try {
            comboDiaFecha.setModel(new DefaultComboBoxModel<String>(items));
            comboDiaFecha.setSelectedIndex(Math.min(selPrev, maxDias - 1));
        } finally {
            this.actualizandoControlesPorDia = false;
        }
    }

    private void actualizarBadgeCalendario() {
        int idx = comboModoTemporal.getSelectedIndex();
        if (idx == 0) {
            int dia = comboDiaFecha.getSelectedIndex() + 1;
            int mes = comboMesFecha.getSelectedIndex() + 1;
            etiquetaResumenCalendario.setText(
                    EstacionAnual.formatearResumenFechaEstacion(dia, mes) + " (30 días)");
        } else if (idx == 1) {
            int mes = comboMesCompleto.getSelectedIndex() + 1;
            etiquetaResumenCalendario.setText(
                    EstacionAnual.formatearResumenFechaEstacion(1, mes) + " (30 días)");
        } else {
            EstacionAnual est = EstacionAnual.values()[Math.max(0, comboEstacionCompleta.getSelectedIndex())];
            int[] inicio = EstacionAnual.fechaInicioPorEstacion(est);
            etiquetaResumenCalendario.setText(
                    EstacionAnual.formatearResumenFechaEstacion(inicio[0], inicio[1]) + " (90 días)");
        }
    }

    private ParametrosSimulacion leerParametrosDesdeControles() {
        int idxModo = comboModoTemporal.getSelectedIndex();
        int mesBase = 2;
        EstacionAnual estBase = EstacionAnual.VERANO;
        if (idxModo == 0) {
            mesBase = comboMesFecha.getSelectedIndex() + 1;
            estBase = EstacionAnual.desdeFecha(comboDiaFecha.getSelectedIndex() + 1, mesBase);
        } else if (idxModo == 1) {
            mesBase = comboMesCompleto.getSelectedIndex() + 1;
            estBase = EstacionAnual.desdeFecha(1, mesBase);
        } else {
            estBase = EstacionAnual.values()[Math.max(0, comboEstacionCompleta.getSelectedIndex())];
            mesBase = estBase.getMesCentral();
        }

        ParametrosSimulacion params = new ParametrosSimulacion(
                "Simulación Día a Día",
                idxModo != 2,
                mesBase,
                estBase,
                sliderTsm.getValue() / 10.0,
                sliderAnomaliaTsm.getValue() / 10.0,
                sliderHumedad.getValue(),
                sliderPresion.getValue(),
                sliderTempAire.getValue() / 10.0,
                sliderCape.getValue(),
                sliderVientoVel.getValue() / 10.0,
                sliderVientoDir.getValue(),
                sliderZcit.getValue() / 10.0,
                sliderTrasvase.getValue() / 100.0,
                sliderOrografico.getValue() / 100.0,
                sliderApiSuelo.getValue(),
                sliderEmbalses.getValue()
        );
        if (idxModo == 0) {
            params.configurarPorFechaExacta(comboDiaFecha.getSelectedIndex() + 1, mesBase);
        } else if (idxModo == 1) {
            params.configurarPorMes(mesBase);
        } else {
            params.configurarPorEstacion(estBase);
        }
        return params;
    }

    private void aplicarParametrosASlidersSinDisparo(ParametrosSimulacion p) {
        if (p == null) {
            return;
        }
        this.actualizandoControlesPorDia = true;
        try {
            ModoTemporalSimulacion mt = p.getModoTemporal();
            if (mt == ModoTemporalSimulacion.FECHA_EXACTA_INICIO) {
                comboModoTemporal.setSelectedIndex(0);
                comboMesFecha.setSelectedIndex(p.getMesInicio() - 1);
                poblarComboDiasMes(p.getMesInicio());
                comboDiaFecha.setSelectedIndex(Math.min(p.getDiaInicio() - 1, comboDiaFecha.getItemCount() - 1));
            } else if (mt == ModoTemporalSimulacion.ESTACION_COMPLETA) {
                comboModoTemporal.setSelectedIndex(2);
                comboEstacionCompleta.setSelectedIndex(p.getEstacionObjetivo().ordinal());
            } else {
                comboModoTemporal.setSelectedIndex(1);
                comboMesCompleto.setSelectedIndex(p.getMesInicio() - 1);
            }
            actualizarVisibilidadModoTemporal();

            sliderTsm.setValue((int) Math.round(p.getTsmCostaC() * 10.0));
            sliderHumedad.setValue((int) Math.round(p.getHumedadRelativaBasePorc()));
            sliderVientoVel.setValue((int) Math.round(p.getConvergenciaVientoMs() * 10.0));
            sliderPresion.setValue((int) Math.round(p.getPresionAtmosfericaHpa()));
            sliderApiSuelo.setValue((int) Math.round(p.getSaturacionAntecedenteSueloAPI()));
            sliderEmbalses.setValue((int) Math.round(p.getPorcentajeLlenadoEmbalses()));

            sliderAnomaliaTsm.setValue((int) Math.round(p.getAnomaliaTsmC() * 10.0));
            sliderTempAire.setValue((int) Math.round(p.getTemperaturaAireCostaC() * 10.0));
            sliderCape.setValue((int) Math.round(p.getEnergiaConvectivaBaseCAPE()));
            sliderVientoDir.setValue((int) Math.round(p.getDireccionVientoGrados()));
            sliderZcit.setValue((int) Math.round(p.getLatitudZCIT() * 10.0));
            sliderTrasvase.setValue((int) Math.round(p.getIndiceTrasvaseAmazonico() * 100.0));
            sliderOrografico.setValue((int) Math.round(p.getMultiplicadorOrografico() * 100.0));
        } finally {
            this.actualizandoControlesPorDia = false;
        }
    }

    private void deshacerUltimaSimulacion() {
        if (controlador.getPilaEscenarios().getTamanio() <= 1) {
            JOptionPane.showMessageDialog(this,
                    "No hay valores anteriores guardados para restaurar.",
                    "Historial de Simulaciones", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        controlador.deshacerUltimaSimulacion();
        ParametrosSimulacion pRestaurado = controlador.getParametrosActuales();
        aplicarParametrosASlidersSinDisparo(pRestaurado);
        this.simulacionActivaBloqueada = !pRestaurado.isModoTiempoRealEnVivo();
        if (pRestaurado.isModoTiempoRealEnVivo()) {
            botonModoEnVivo.setSelected(true);
            actualizarVisibilidadSegunModo(true);
        } else {
            botonModoSimulador.setSelected(true);
            actualizarVisibilidadSegunModo(false);
            establecerControlesSimuladorHabilitados(false);
        }
        refrescarTodaLaInterfaz();
    }

    private void ejecutarBusquedaRapida() {
        String criterio = campoBusqueda.getText();
        if (criterio == null || criterio.trim().isEmpty()) {
            return;
        }
        NodoArbolTerritorial encontrado = controlador.getTablaHashNodos().buscar(criterio);
        if (encontrado == null) {
            encontrado = controlador.getArbolTerritorial().buscarPorNombre(criterio);
        }
        if (encontrado == null) {
            JOptionPane.showMessageDialog(this,
                    "No se encontró ninguna provincia o distrito para '" + criterio.trim() + "'.",
                    "Buscador Territorial", JOptionPane.WARNING_MESSAGE);
            return;
        }
        exploradorSatelital.navegarANodo(encontrado);
        alSeleccionarNodo(encontrado);
    }

    private void consultarTelemetriaEnVivo(final boolean mostrarDialogo) {
        botonTelemetria.setEnabled(false);
        etiquetaEstadoTelemetria.setText("Sincronizando 65 distritos Open-Meteo...");
        etiquetaEstadoTelemetria.setForeground(TemaVisualSIHC.CIAN_TELEMETRIA);

        final NodoArbolTerritorial[] nodosDist = controlador.getArbolTerritorial()
                .obtenerNodosPorNivel(NivelJerarquia.DISTRITO);
        final String[] ubigeos65 = new String[nodosDist.length];
        for (int i = 0; i < nodosDist.length; i++) {
            ubigeos65[i] = nodosDist[i].getEntidad().getCodigoUbigeo();
        }

        Thread hilo = new Thread(new Runnable() {
            @Override
            public void run() {
                final double tsm = clienteTelemetria.consultarTsmMarinaCostaPiura();
                final RegistroHidroClimatico[] registros65 = clienteTelemetria.consultarClimaActual65Distritos(
                        nodosDist, tsm);
                final boolean enVivo = clienteTelemetria.isUltimaConsultaEnVivo();
                final String estado = clienteTelemetria.getUltimoMensajeEstado();

                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run() {
                        botonTelemetria.setEnabled(true);
                        etiquetaEstadoTelemetria.setText(enVivo
                                ? "65 distritos sincronizados en vivo (Open-Meteo)"
                                : "Perfil local de 65 distritos (sin red)");
                        etiquetaEstadoTelemetria.setForeground(
                                enVivo ? TemaVisualSIHC.COLOR_VERDE : TemaVisualSIHC.COLOR_AMARILLO);

                        ultimaTelemetria65Ubigeos = ubigeos65;
                        ultimaTelemetria65Registros = registros65;
                        if (botonModoEnVivo.isSelected() || mostrarDialogo) {
                            botonModoEnVivo.setSelected(true);
                            simulacionActivaBloqueada = false;
                            actualizarVisibilidadSegunModo(true);
                            controlador.aplicarTelemetriaEnVivo65Distritos(
                                    ubigeos65, registros65, sliderEmbalses.getValue());
                            refrescarTodaLaInterfaz();
                        }

                        if (mostrarDialogo) {
                            EntidadTerritorial paita = controlador.getTablaHashNodos().buscar("200501").getEntidad();
                            EntidadTerritorial piura = controlador.getTablaHashNodos().buscar("200101").getEntidad();
                            EntidadTerritorial laUnion = controlador.getTablaHashNodos().buscar("200110").getEntidad();
                            EntidadTerritorial sullana = controlador.getTablaHashNodos().buscar("200601").getEntidad();
                            EntidadTerritorial lancones = controlador.getTablaHashNodos().buscar("200604").getEntidad();
                            JOptionPane.showMessageDialog(VentanaPrincipalSIHC.this,
                                    estado + "\nTemperatura del Mar (Paita): "
                                            + TemaVisualSIHC.formatearDecimal(tsm, 1) + " °C"
                                            + "\n- Paita: "
                                            + TemaVisualSIHC.formatearDecimal(paita.getEstadoActualSimulado().getPrecipitacionPluvialMm(), 1)
                                            + " mm | " + TemaVisualSIHC.formatearDecimal(paita.getEstadoActualSimulado().getTemperaturaAireC(), 1) + " °C"
                                            + "\n- Piura: "
                                            + TemaVisualSIHC.formatearDecimal(piura.getEstadoActualSimulado().getPrecipitacionPluvialMm(), 1)
                                            + " mm | La Unión: "
                                            + TemaVisualSIHC.formatearDecimal(laUnion.getEstadoActualSimulado().getPrecipitacionPluvialMm(), 1) + " mm"
                                            + "\n- Sullana: "
                                            + TemaVisualSIHC.formatearDecimal(sullana.getEstadoActualSimulado().getPrecipitacionPluvialMm(), 1)
                                            + " mm | Lancones: "
                                            + TemaVisualSIHC.formatearDecimal(lancones.getEstadoActualSimulado().getPrecipitacionPluvialMm(), 1) + " mm",
                                    "Clima de Hoy (65 Distritos) — Open-Meteo",
                                    enVivo ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
                        }
                    }
                });
            }
        }, "Hilo-Telemetria-OpenMeteo");
        hilo.setDaemon(true);
        hilo.start();
    }

    private void importarCsvEstacion() {
        JFileChooser selector = new JFileChooser(new File("."));
        selector.setDialogTitle("Seleccionar archivo CSV de estación meteorológica");
        selector.setFileFilter(new FileNameExtensionFilter("Archivos CSV (*.csv)", "csv"));
        int opcion = selector.showOpenDialog(this);
        if (opcion != JFileChooser.APPROVE_OPTION) {
            return;
        }
        final File archivo = selector.getSelectedFile();
        botonImportarCsv.setEnabled(false);
        etiquetaEstadoTelemetria.setText("Importando datos CSV...");

        Thread hilo = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final int importados = GestorArchivosCsvPiura.importarRegistrosEstacionCsv(
                            controlador.getArbolTerritorial(),
                            controlador.getTablaHashNodos(),
                            archivo.getAbsolutePath());
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            botonImportarCsv.setEnabled(true);
                            etiquetaEstadoTelemetria.setText("Datos importados (+" + importados + " reg.)");
                            etiquetaEstadoTelemetria.setForeground(TemaVisualSIHC.COLOR_VERDE);
                            controlador.ejecutarSimulacion(controlador.getParametrosActuales());
                            refrescarTodaLaInterfaz();
                            JOptionPane.showMessageDialog(VentanaPrincipalSIHC.this,
                                    "Se incorporaron " + importados + " mediciones desde " + archivo.getName() + ".",
                                    "Importación Exitosa", JOptionPane.INFORMATION_MESSAGE);
                        }
                    });
                } catch (final Exception ex) {
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            botonImportarCsv.setEnabled(true);
                            etiquetaEstadoTelemetria.setText("Error al leer CSV");
                            etiquetaEstadoTelemetria.setForeground(TemaVisualSIHC.COLOR_ROJO);
                            JOptionPane.showMessageDialog(VentanaPrincipalSIHC.this,
                                    "No se pudo importar el archivo CSV:\n" + ex.getMessage(),
                                    "Error de Importación", JOptionPane.ERROR_MESSAGE);
                        }
                    });
                }
            }
        }, "Hilo-Importacion-CSV");
        hilo.setDaemon(true);
        hilo.start();
    }

    private void refrescarTodaLaInterfaz() {
        exploradorSatelital.actualizarDatos();
        refrescarIndicadoresYBarraDerecha();
    }

    private void refrescarIndicadoresYBarraDerecha() {
        ParametrosSimulacion params = controlador.getParametrosActuales();
        EntidadTerritorial raiz = controlador.getArbolTerritorial().getRaiz().getEntidad();
        double lluviaReg = raiz.getEstadoActualSimulado().getPrecipitacionPluvialMm();
        int rojas = controlador.getColaEmergencias().contarPorSeveridad(NivelSeveridad.ROJO_EMERGENCIA_CRITICA);
        int naranjas = controlador.getColaEmergencias().contarPorSeveridad(NivelSeveridad.NARANJA_PELIGRO);
        int alertasActivas = rojas + naranjas;

        boolean enVivo = (params != null && params.isModoTiempoRealEnVivo());
        String unidadLluvia = obtenerUnidadLluviaActiva();
        EstadoDiaSimulado estDia = controlador.getEstadoDiaActivo();
        String modoTxt = enVivo
                ? "Modo: Clima de Hoy"
                : ("Modo: Día " + (estDia != null ? estDia.getNumeroDia() + "/" + estDia.getTotalDiasPeriodo() : "1"));
        etiquetaKpiModo.setText(modoTxt);
        Color colModo = enVivo ? TemaVisualSIHC.COLOR_VERDE : TemaVisualSIHC.INDIGO_ACENTO;
        etiquetaKpiModo.setForeground(colModo);
        etiquetaKpiModo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TemaVisualSIHC.interpolarColor(colModo, TemaVisualSIHC.FONDO_TARJETA, 0.35), 1),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));

        etiquetaKpiLluvia.setText("Lluvia Media: " + TemaVisualSIHC.formatearDecimal(lluviaReg, 1) + " " + unidadLluvia);
        etiquetaKpiAlertas.setText("Alertas Activas: " + alertasActivas);
        Color colAl = (rojas > 0)
                ? TemaVisualSIHC.COLOR_ROJO
                : (naranjas > 0 ? TemaVisualSIHC.COLOR_NARANJA : TemaVisualSIHC.COLOR_VERDE);
        etiquetaKpiAlertas.setForeground(colAl);
        etiquetaKpiAlertas.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TemaVisualSIHC.interpolarColor(colAl, TemaVisualSIHC.FONDO_TARJETA, 0.35), 1),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));

        AlertaEmergencia[] alertasOrdenadas = controlador.getColaEmergencias().obtenerTodasEnOrden();
        String[] provincias = new String[alertasOrdenadas.length];
        for (int i = 0; i < alertasOrdenadas.length; i++) {
            NodoArbolTerritorial n = controlador.getTablaHashNodos().buscar(alertasOrdenadas[i].getCodigoUbigeo());
            provincias[i] = (n != null && n.getPadre() != null)
                    ? n.getPadre().getEntidad().getNombre()
                    : "Piura";
        }
        modeloTablaDistritos.actualizarAlertas(alertasOrdenadas, provincias, enVivo);
        if (tablaDistritos.getColumnModel().getColumnCount() > 1) {
            tablaDistritos.getColumnModel().getColumn(1).setHeaderValue("Lluvia (" + unidadLluvia + ")");
            tablaDistritos.getTableHeader().repaint();
        }
        String tituloCuencas = enVivo
                ? "ESCORRENTÍA ESTIMADA EN CUENCAS (REFERENCIA)"
                : "ESTADO SIMULADO DE RÍOS Y REPRESAS DE PIURA";
        this.tituloSeccionCuencasActual = tituloCuencas;
        if (seccionCuencas != null) {
            actualizarTituloTarjetaSeccion(seccionCuencas, tituloCuencas);
        }
        lblNotaCuencas.setVisible(enVivo);
        panelRiosYRepresas.actualizarBalance(controlador.getBalanceCuencas(), enVivo);

        if (nodoSeleccionado == null) {
            nodoSeleccionado = controlador.getArbolTerritorial().getRaiz();
        }
        actualizarFichaTecnicaNodo(nodoSeleccionado);
    }

    private void actualizarFichaTecnicaNodo(NodoArbolTerritorial nodo) {
        if (nodo == null) {
            return;
        }
        EntidadTerritorial ent = nodo.getEntidad();
        AlertaEmergencia al = ent.getAlertaActiva();
        double lluvia = ent.getEstadoActualSimulado().getPrecipitacionPluvialMm();
        double api = ent.getEstadoActualSimulado().getSaturacionAntecedenteSueloAPI();
        double probHuaico = (al != null) ? al.getProbabilidadHuaicoPorcentaje() : 0.0;
        double horas = exploradorSatelital.getHorasProyeccion();
        boolean enVivo = (controlador != null && controlador.esModoTiempoRealEnVivo());
        String unidadLluvia = obtenerUnidadLluviaActiva();
        CalculadoraVolumenPluvial vol = new CalculadoraVolumenPluvial(
                lluvia, horas, ent.getPendienteTerrenoPorcentaje(), api, enVivo);

        String tituloTerritorio = ent.getNombre();
        if (ent.getNivel() == NivelJerarquia.PROVINCIA) {
            tituloTerritorio = "Provincia de " + ent.getNombre();
        } else if (ent.getNivel() == NivelJerarquia.DISTRITO) {
            tituloTerritorio = "Distrito de " + ent.getNombre();
        }
        lblFichaTitulo.setText(tituloTerritorio);

        String provincia = (ent.getNivel() == NivelJerarquia.DISTRITO && nodo.getPadre() != null)
                ? nodo.getPadre().getEntidad().getNombre()
                : ent.getNombre();
        String subGeo;
        if (ent.getNivel() == NivelJerarquia.DISTRITO) {
            subGeo = "Prov. " + provincia + "  |  " + ent.getZona().getEtiqueta();
        } else if (ent.getNivel() == NivelJerarquia.PROVINCIA) {
            subGeo = "Provincia  |  " + acortarNombreCuenca(ent.getNombreCuenca());
        } else {
            subGeo = "Región Piura  |  8 Provincias  |  65 Distritos";
        }
        lblFichaUbicacion.setText(subGeo);

        NivelSeveridad sev = (al != null) ? al.getSeveridad() : NivelSeveridad.VERDE_NORMAL;
        String textoSev = (sev == NivelSeveridad.VERDE_NORMAL && lluvia < 0.15)
                ? "SIN LLUVIA / CONDICIÓN NORMAL"
                : sev.getEtiqueta().toUpperCase();
        lblFichaSeveridad.setText(textoSev);
        lblFichaSeveridad.setBackground(TemaVisualSIHC.fondoSolidoSeveridad(sev));
        lblFichaSeveridad.setForeground(TemaVisualSIHC.textoSobreFondoSeveridad(sev));
        lblFichaSeveridad.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TemaVisualSIHC.bordeSolidoSeveridad(sev), 1),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));

        double lluviaVisual = (lluvia < 0.15 && vol.getLitrosAcumulados() <= 0.0001) ? 0.0 : lluvia;
        String prefijoLluvia = enVivo ? "Intensidad Actual: " : "Lluvia del Día: ";
        lblFichaMetricasDia.setText(
                prefijoLluvia + TemaVisualSIHC.formatearDecimal(lluviaVisual, 1) + " " + unidadLluvia
                + "  |  Suelo: " + TemaVisualSIHC.formatearDecimal(api, 0) + "%");
        lblFichaMetricasLinea2.setText(
                "Riesgo de Huaico: " + TemaVisualSIHC.formatearDecimal(probHuaico, 0) + "%"
                + "  |  Altitud: " + TemaVisualSIHC.formatearDecimal(ent.getAltitudMsnm(), 0) + " m");

        if (lluvia < 0.15 && sev == NivelSeveridad.VERDE_NORMAL) {
            areaRecomendacionCoer.setText(
                    "Condición estable sin precipitaciones activas en " + ent.getNombre()
                    + ". Vías transitables y cauces sin escorrentía anormal.");
        } else if (al != null) {
            areaRecomendacionCoer.setText(
                    al.getProtocoloRecomendadoCOER()
                    + " (Acumulado " + CalculadoraVolumenPluvial.formatearDuracionHoras(horas)
                    + ": " + TemaVisualSIHC.formatearDecimal(vol.getAlturaAguaSueloCm(), 1) + " cm).");
        }
        areaRecomendacionCoer.setCaretPosition(0);

        int nivelMapa = exploradorSatelital.getNivelActual();
        if (nivelMapa == PanelExploradorSatelitalPiura.NIVEL_DISTRITAL_3D) {
            String provActual = (ent.getNivel() == NivelJerarquia.DISTRITO && nodo.getPadre() != null)
                    ? nodo.getPadre().getEntidad().getNombre()
                    : ((exploradorSatelital.getNodoProvinciaActual() != null)
                            ? exploradorSatelital.getNodoProvinciaActual().getEntidad().getNombre()
                            : "la Provincia");
            botonAccionMapaFicha.setText("<- Volver al Mapa de " + provActual);
            botonAccionMapaFicha.setEnabled(true);
        } else if (nivelMapa == PanelExploradorSatelitalPiura.NIVEL_PROVINCIAL) {
            if (ent.getNivel() == NivelJerarquia.DISTRITO) {
                botonAccionMapaFicha.setText("Abrir Simulación 3D de " + ent.getNombre() + " ->");
            } else {
                botonAccionMapaFicha.setText("<- Volver al Mapa Regional de Piura");
            }
            botonAccionMapaFicha.setEnabled(true);
        } else {
            if (ent.getNivel() == NivelJerarquia.PROVINCIA) {
                botonAccionMapaFicha.setText("Explorar Distritos de " + ent.getNombre() + " ->");
                botonAccionMapaFicha.setEnabled(true);
            } else if (ent.getNivel() == NivelJerarquia.DISTRITO) {
                botonAccionMapaFicha.setText("Abrir Simulación 3D de " + ent.getNombre() + " ->");
                botonAccionMapaFicha.setEnabled(true);
            } else {
                botonAccionMapaFicha.setText("Seleccione una Provincia en el Mapa");
                botonAccionMapaFicha.setEnabled(false);
            }
        }
    }

    private static String acortarNombreCuenca(String nombreCuenca) {
        if (nombreCuenca == null) {
            return "Cuenca Piura";
        }
        if (nombreCuenca.contains("Piura")) {
            return "Cuenca Río Piura";
        }
        if (nombreCuenca.contains("Chira")) {
            return "Cuenca Chira / Poechos";
        }
        if (nombreCuenca.contains("Huancabamba") || nombreCuenca.contains("Quiroz")) {
            return "Cuenca Huancabamba";
        }
        if (nombreCuenca.contains("Litoral") || nombreCuenca.contains("Intercuenca")) {
            return "Cuenca Litoral";
        }
        return nombreCuenca;
    }

    private static int clampInt(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    private static JPanel crearTarjetaSeccion(String titulo) {
        JPanel p = new JPanel();
        p.setBackground(TemaVisualSIHC.FONDO_TARJETA);
        actualizarTituloTarjetaSeccion(p, titulo);
        return p;
    }

    private static void actualizarTituloTarjetaSeccion(JPanel panel, String titulo) {
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(
                        BorderFactory.createLineBorder(TemaVisualSIHC.BORDE_SUTIL, 1),
                        titulo,
                        0, 0,
                        TemaVisualSIHC.FUENTE_PEQUENA,
                        TemaVisualSIHC.CIAN_TELEMETRIA),
                BorderFactory.createEmptyBorder(4, 6, 6, 6)));
        panel.repaint();
    }

    private static JLabel crearBadgeKpi(String texto, Color color) {
        JLabel lbl = new JLabel(texto);
        lbl.setFont(TemaVisualSIHC.FUENTE_ETIQUETA_NEGRITA);
        lbl.setForeground(color);
        lbl.setBackground(TemaVisualSIHC.FONDO_TARJETA);
        lbl.setOpaque(true);
        lbl.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TemaVisualSIHC.interpolarColor(color, TemaVisualSIHC.FONDO_TARJETA, 0.35), 1),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)));
        return lbl;
    }

    private static JLabel crearLabelValor() {
        JLabel lbl = new JLabel("0");
        lbl.setFont(TemaVisualSIHC.FUENTE_MONO_NEGRITA);
        lbl.setForeground(TemaVisualSIHC.CIAN_TELEMETRIA);
        return lbl;
    }

    private static JLabel crearEtiquetaTenue(String texto) {
        JLabel lbl = new JLabel(texto);
        lbl.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        lbl.setForeground(TemaVisualSIHC.TEXTO_SECUNDARIO);
        return lbl;
    }

    private static void estilizarToggleModo(JToggleButton btn) {
        btn.setFocusPainted(false);
        btn.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        btn.setForeground(TemaVisualSIHC.TEXTO_PRIMARIO);
        btn.setBackground(TemaVisualSIHC.FONDO_TARJETA);
        btn.setOpaque(true);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(TemaVisualSIHC.BORDE_SUTIL, 1),
                BorderFactory.createEmptyBorder(6, 6, 6, 6)));
    }

    private static void alinearIzquierda(Component c) {
        if (c instanceof JComponent) {
            ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
        }
    }

    /**
     * Contenedor vertical adaptable al ancho exacto del viewport para impedir
     * barras de desplazamiento horizontales en la columna lateral izquierda.
     *
     * @author RJp
     */
    private static final class PanelColumnaAjustable extends JPanel implements Scrollable {

        private static final long serialVersionUID = 1L;

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 16;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 64;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /**
     * Panel compacto de barras de progreso de alto contraste para los 4 ríos y represas principales
     * de la Región Piura.
     *
     * @author RJp
     */
    private static final class PanelEstadoRiosYRepresas extends JPanel {

        private static final long serialVersionUID = 1L;
        private transient BalanceHidrologicoCuenca balance;
        private boolean modoEnVivo = true;

        private PanelEstadoRiosYRepresas() {
            setBackground(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
            setOpaque(true);
            setPreferredSize(new Dimension(300, 210));
            setMinimumSize(new Dimension(240, 175));
        }

        void actualizarBalance(BalanceHidrologicoCuenca balance, boolean enVivo) {
            this.balance = balance;
            this.modoEnVivo = enVivo;
            setToolTipText(enVivo
                    ? "Estimación hidrológica desde lluvia en vivo (no mide compuertas físicas)."
                    : "Niveles simulados de embalses y caudales según parámetros del Día 1.");
            repaint();
        }

        String obtenerResumenTextoVisible() {
            if (balance == null) {
                return "";
            }
            if (modoEnVivo) {
                return "Río Piura (Sánchez Cerro): Est. modelo: "
                        + TemaVisualSIHC.formatearDecimal(balance.getCaudalPuenteSanchezCerroM3s(), 0) + " m³/s | "
                        + "Río Chira — Poechos: Est. modelo: "
                        + TemaVisualSIHC.formatearDecimal(balance.getCaudalAliviaderoPoechosM3s(), 0)
                        + " m³/s (Sin sensor PECHP) | "
                        + "Represa San Lorenzo: Est. modelo: "
                        + TemaVisualSIHC.formatearDecimal(balance.getCaudalTorrenteMontaniaM3s(), 0)
                        + " m³/s (Sin sensor PECHP) | "
                        + "Quebradas del Litoral: Est. modelo: "
                        + TemaVisualSIHC.formatearDecimal(balance.getCaudalEscorrentiaLitoralM3s(), 0) + " m³/s";
            }
            return "Río Piura: "
                    + TemaVisualSIHC.formatearDecimal(balance.getCaudalPuenteSanchezCerroM3s(), 0) + " m³/s | "
                    + "Poechos: " + TemaVisualSIHC.formatearDecimal(balance.getNivelEmbalsePoechosPorc(), 0) + "% · "
                    + TemaVisualSIHC.formatearDecimal(balance.getCaudalAliviaderoPoechosM3s(), 0) + " m³/s | "
                    + "San Lorenzo: " + TemaVisualSIHC.formatearDecimal(balance.getNivelEmbalseSanLorenzoPorc(), 0)
                    + "% · " + TemaVisualSIHC.formatearDecimal(balance.getCaudalTorrenteMontaniaM3s(), 0) + " m³/s | "
                    + "Litoral: " + TemaVisualSIHC.formatearDecimal(balance.getCaudalEscorrentiaLitoralM3s(), 0) + " m³/s";
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            TemaVisualSIHC.activarAntialiasing(g2);

            int w = Math.max(200, getWidth());
            int h = Math.max(120, getHeight());
            g2.setColor(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
            g2.fillRect(0, 0, w, h);

            if (balance == null) {
                g2.dispose();
                return;
            }

            int filaH = Math.max(34, (h - 8) / 4);
            int y = 4;

            if (modoEnVivo) {
                dibujarMedidor(g2, 4, y, w - 8, filaH - 4,
                        "Río Piura (Sánchez Cerro)",
                        null,
                        balance.getCaudalPuenteSanchezCerroM3s(),
                        BalanceHidrologicoCuenca.UMBRAL_ROJO_RIO_PIURA,
                        "Est. modelo: "
                                + TemaVisualSIHC.formatearDecimal(balance.getCaudalPuenteSanchezCerroM3s(), 0)
                                + " m³/s",
                        balance.getSeveridadCuencaPiura());

                y += filaH;
                dibujarMedidor(g2, 4, y, w - 8, filaH - 4,
                        "Río Chira — Poechos",
                        "Sin sensor físico PECHP (referencia por lluvia)",
                        balance.getCaudalAliviaderoPoechosM3s(),
                        BalanceHidrologicoCuenca.UMBRAL_ROJO_RIO_CHIRA,
                        "Est. modelo: "
                                + TemaVisualSIHC.formatearDecimal(balance.getCaudalAliviaderoPoechosM3s(), 0)
                                + " m³/s",
                        balance.getSeveridadCuencaChira());

                y += filaH;
                dibujarMedidor(g2, 4, y, w - 8, filaH - 4,
                        "Represa San Lorenzo",
                        "Sin sensor físico PECHP (referencia por lluvia)",
                        balance.getCaudalTorrenteMontaniaM3s(),
                        BalanceHidrologicoCuenca.UMBRAL_ROJO_HUANCABAMBA_QUIROZ,
                        "Est. modelo: "
                                + TemaVisualSIHC.formatearDecimal(balance.getCaudalTorrenteMontaniaM3s(), 0)
                                + " m³/s",
                        balance.getSeveridadHuancabambaQuiroz());

                y += filaH;
                dibujarMedidor(g2, 4, y, w - 8, filaH - 4,
                        "Quebradas del Litoral",
                        null,
                        balance.getCaudalEscorrentiaLitoralM3s(),
                        BalanceHidrologicoCuenca.UMBRAL_ROJO_LITORAL,
                        "Est. modelo: "
                                + TemaVisualSIHC.formatearDecimal(balance.getCaudalEscorrentiaLitoralM3s(), 0)
                                + " m³/s",
                        balance.getSeveridadLitoral());
            } else {
                dibujarMedidor(g2, 4, y, w - 8, filaH - 4,
                        "Río Piura (Sánchez Cerro)",
                        null,
                        balance.getCaudalPuenteSanchezCerroM3s(),
                        BalanceHidrologicoCuenca.UMBRAL_ROJO_RIO_PIURA,
                        TemaVisualSIHC.formatearDecimal(balance.getCaudalPuenteSanchezCerroM3s(), 0) + " m³/s",
                        balance.getSeveridadCuencaPiura());

                y += filaH;
                dibujarMedidor(g2, 4, y, w - 8, filaH - 4,
                        "Río Chira — Poechos",
                        null,
                        balance.getNivelEmbalsePoechosPorc(),
                        100.0,
                        TemaVisualSIHC.formatearDecimal(balance.getNivelEmbalsePoechosPorc(), 0) + "% · "
                                + TemaVisualSIHC.formatearDecimal(balance.getCaudalAliviaderoPoechosM3s(), 0) + " m³/s",
                        balance.getSeveridadCuencaChira());

                y += filaH;
                dibujarMedidor(g2, 4, y, w - 8, filaH - 4,
                        "Represa San Lorenzo",
                        null,
                        balance.getNivelEmbalseSanLorenzoPorc(),
                        100.0,
                        TemaVisualSIHC.formatearDecimal(balance.getNivelEmbalseSanLorenzoPorc(), 0) + "% · "
                                + TemaVisualSIHC.formatearDecimal(balance.getCaudalTorrenteMontaniaM3s(), 0) + " m³/s",
                        balance.getSeveridadHuancabambaQuiroz());

                y += filaH;
                dibujarMedidor(g2, 4, y, w - 8, filaH - 4,
                        "Quebradas del Litoral",
                        null,
                        balance.getCaudalEscorrentiaLitoralM3s(),
                        BalanceHidrologicoCuenca.UMBRAL_ROJO_LITORAL,
                        TemaVisualSIHC.formatearDecimal(balance.getCaudalEscorrentiaLitoralM3s(), 0) + " m³/s",
                        balance.getSeveridadLitoral());
            }

            g2.dispose();
        }

        private static void dibujarMedidor(
                Graphics2D g2, int x, int y, int w, int h,
                String titulo, String subtitulo,
                double valor, double escalaMax, String lectura, NivelSeveridad sev) {

            g2.setColor(TemaVisualSIHC.FONDO_TARJETA);
            g2.fillRoundRect(x, y, w, h, 7, 7);
            Color col = TemaVisualSIHC.colorPorSeveridad(sev);
            g2.setColor(TemaVisualSIHC.interpolarColor(col, TemaVisualSIHC.FONDO_TARJETA, 0.45));
            g2.drawRoundRect(x, y, w, h, 7, 7);

            String estadoTxt = estadoCorto(sev);
            g2.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
            g2.setColor(TemaVisualSIHC.TEXTO_PRIMARIO);
            g2.drawString(titulo, x + 7, y + 12);

            String der = lectura + " [" + estadoTxt + "]";
            int dw = g2.getFontMetrics().stringWidth(der);
            g2.setColor(col);
            g2.drawString(der, x + w - dw - 7, y + 12);

            if (subtitulo != null && h >= 32) {
                g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 9));
                g2.setColor(TemaVisualSIHC.TEXTO_ATENUADO);
                g2.drawString(subtitulo, x + 7, y + 23);
            }

            int bx = x + 7;
            int by = y + h - 8;
            int bw = Math.max(40, w - 14);
            int bh = 5;
            g2.setColor(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
            g2.fillRoundRect(bx, by, bw, bh, 3, 3);

            double frac = Math.max(0.02, Math.min(1.0, valor / Math.max(1.0, escalaMax)));
            g2.setColor(col);
            g2.fillRoundRect(bx, by, (int) Math.round(bw * frac), bh, 3, 3);
        }

        private static String estadoCorto(NivelSeveridad sev) {
            if (sev == NivelSeveridad.ROJO_EMERGENCIA_CRITICA) {
                return "Crítico";
            }
            if (sev == NivelSeveridad.NARANJA_PELIGRO || sev == NivelSeveridad.AMARILLO_PRECAUCION) {
                return "Alto";
            }
            return "Normal";
        }
    }

    /**
     * Modelo de tabla propio de 3 columnas legibles ({@code Distrito | Lluvia | Estado / Fenómeno})
     * respaldado por arreglos primitivos.
     *
     * @author RJp
     */
    private static final class ModeloTablaDistritos extends AbstractTableModel {

        private static final long serialVersionUID = 1L;
        private static final String[] COLUMNAS = {"Distrito", "Lluvia", "Estado / Fenómeno"};
        private transient AlertaEmergencia[] filas = new AlertaEmergencia[0];
        private String[] provincias = new String[0];
        private boolean modoEnVivo = true;

        void actualizarAlertas(AlertaEmergencia[] nuevasFilas, String[] nuevasProvincias, boolean enVivo) {
            this.filas = (nuevasFilas != null) ? nuevasFilas : new AlertaEmergencia[0];
            this.provincias = (nuevasProvincias != null) ? nuevasProvincias : new String[0];
            this.modoEnVivo = enVivo;
            fireTableDataChanged();
        }

        String obtenerUnidadLluvia() {
            return modoEnVivo ? "mm/h" : "mm/día";
        }

        AlertaEmergencia obtenerAlertaEn(int fila) {
            if (fila < 0 || fila >= filas.length) {
                return null;
            }
            return filas[fila];
        }

        String obtenerProvinciaEn(int fila) {
            if (fila < 0 || fila >= provincias.length) {
                return "Piura";
            }
            return provincias[fila];
        }

        @Override
        public int getRowCount() {
            return filas.length;
        }

        @Override
        public int getColumnCount() {
            return COLUMNAS.length;
        }

        @Override
        public String getColumnName(int column) {
            if (column == 1) {
                return "Lluvia (" + obtenerUnidadLluvia() + ")";
            }
            return COLUMNAS[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            AlertaEmergencia al = filas[rowIndex];
            switch (columnIndex) {
                case 0:
                    return al.getNombreTerritorio();
                case 1:
                    double mm = al.getPrecipitacionEstimadaMm();
                    String sufijo = " " + obtenerUnidadLluvia();
                    return (mm < 0.15)
                            ? "0.0" + sufijo
                            : TemaVisualSIHC.formatearDecimal(mm, 1) + sufijo;
                case 2:
                    return etiquetaCortaFenomeno(
                            al.getFenomeno(), al.getSeveridad(), al.getPrecipitacionEstimadaMm());
                default:
                    return "";
            }
        }

        private static String etiquetaCortaFenomeno(
                TipoFenomenoAlerta fen,
                NivelSeveridad sev,
                double mm) {
            if ((sev == NivelSeveridad.VERDE_NORMAL && mm < 0.15)
                    || fen == null
                    || fen == TipoFenomenoAlerta.NORMAL_SIN_RIESGO) {
                return "Normal (Sin Riesgo)";
            }
            switch (fen) {
                case HUAICO_ACTIVACION_QUEBRADA:
                    return "Huaico / Quebrada";
                case DESBORDE_FLUVIAL_CUENCA:
                    return "Desborde de Río";
                case ANEGAMIENTO_URBANO_CUENCA_CIEGA:
                    return "Anegamiento Urbano";
                case TORMENTA_CONVECTIVA_ELECTRICA:
                    return "Tormenta Eléctrica";
                case DEFICIT_HIDRICO_AGRICOLA:
                    return "Déficit Hídrico";
                default:
                    return "Normal (Sin Riesgo)";
            }
        }
    }

    /**
     * Renderizador cromático de filas con tooltip completo de provincia y fenómeno.
     *
     * @author RJp
     */
    private static final class RenderizadorSeveridadTabla extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            ModeloTablaDistritos modelo = (ModeloTablaDistritos) table.getModel();
            AlertaEmergencia al = modelo.obtenerAlertaEn(row);
            Color colorSev = (al != null)
                    ? TemaVisualSIHC.colorPorSeveridad(al.getSeveridad())
                    : TemaVisualSIHC.TEXTO_PRIMARIO;

            if (isSelected) {
                c.setBackground(TemaVisualSIHC.FONDO_TARJETA_ELEVADA);
                c.setForeground(Color.WHITE);
            } else {
                c.setBackground(row % 2 == 0 ? TemaVisualSIHC.FONDO_LIENZO_PROFUNDO : TemaVisualSIHC.FONDO_PANEL);
                c.setForeground(column == 2 ? colorSev : TemaVisualSIHC.TEXTO_PRIMARIO);
            }
            if (al != null && c instanceof JComponent) {
                ((JComponent) c).setToolTipText(al.getNombreTerritorio()
                        + " (Prov. " + modelo.obtenerProvinciaEn(row) + ") — "
                        + al.getFenomeno().getEtiqueta()
                        + " (" + TemaVisualSIHC.formatearDecimal(al.getPrecipitacionEstimadaMm(), 1)
                        + " " + modelo.obtenerUnidadLluvia() + ")");
            }
            return c;
        }
    }
}
