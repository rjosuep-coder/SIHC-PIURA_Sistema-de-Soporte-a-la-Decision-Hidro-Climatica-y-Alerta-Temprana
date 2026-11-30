package pe.unp.sihcpiura.vista;

import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicScrollBarUI;

import pe.unp.sihcpiura.modelo.NivelSeveridad;

/**
 * Paleta cromática oscura de estación hidrológica profesional, utilidades de formato numérico
 * en Java puro y métodos de estilización Swing para la interfaz gráfica de SIHC-PIURA.
 *
 * @author RJp
 */
public final class TemaVisualSIHC {

    // Superficies base de estación hidrológica oscura
    public static final Color FONDO_LIENZO_PROFUNDO = new Color(0x0B, 0x11, 0x20);
    public static final Color FONDO_PANEL = new Color(0x11, 0x18, 0x27);
    public static final Color FONDO_TARJETA = new Color(0x1E, 0x29, 0x3B);
    public static final Color FONDO_TARJETA_ELEVADA = new Color(0x26, 0x33, 0x48);
    public static final Color BORDE_SUTIL = new Color(0x33, 0x41, 0x55);

    // Tipografía y acentos
    public static final Color TEXTO_PRIMARIO = new Color(0xF8, 0xFA, 0xFC);
    public static final Color TEXTO_SECUNDARIO = new Color(0xCB, 0xD5, 0xE1);
    public static final Color TEXTO_ATENUADO = new Color(0x94, 0xA3, 0xB8);
    public static final Color CIAN_TELEMETRIA = new Color(0x38, 0xBD, 0xF8);
    public static final Color INDIGO_ACENTO = new Color(0x63, 0x66, 0xF1);

    // Colores oficiales de severidad
    public static final Color COLOR_VERDE = new Color(0x10, 0xB9, 0x81);
    public static final Color COLOR_AMARILLO = new Color(0xF5, 0x9E, 0x0B);
    public static final Color COLOR_NARANJA = new Color(0xF9, 0x73, 0x16);
    public static final Color COLOR_ROJO = new Color(0xEF, 0x44, 0x44);

    // Fuentes estándar
    public static final Font FUENTE_TITULO = new Font("Segoe UI", Font.BOLD, 16);
    public static final Font FUENTE_SUBTITULO = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FUENTE_ETIQUETA = new Font("Segoe UI", Font.PLAIN, 12);
    public static final Font FUENTE_ETIQUETA_NEGRITA = new Font("Segoe UI", Font.BOLD, 12);
    public static final Font FUENTE_PEQUENA = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FUENTE_MONO = new Font("Consolas", Font.PLAIN, 11);
    public static final Font FUENTE_MONO_NEGRITA = new Font("Consolas", Font.BOLD, 12);

    private TemaVisualSIHC() {
    }

    /**
     * Devuelve el color oficial asociado al nivel de severidad de alerta temprana.
     *
     * @param severidad nivel de severidad cromática.
     * @return instancia {@link Color} correspondiente.
     */
    public static Color colorPorSeveridad(NivelSeveridad severidad) {
        if (severidad == null) {
            return COLOR_VERDE;
        }
        switch (severidad) {
            case ROJO_EMERGENCIA_CRITICA:
                return COLOR_ROJO;
            case NARANJA_PELIGRO:
                return COLOR_NARANJA;
            case AMARILLO_PRECAUCION:
                return COLOR_AMARILLO;
            default:
                return COLOR_VERDE;
        }
    }

    /**
     * Devuelve un color de fondo 100% opaco ({@code alpha = 255}) para banners de severidad,
     * evitando artefactos de texto fantasma en Swing.
     *
     * @param severidad nivel de severidad cromática.
     * @return color RGB sólido correspondiente.
     */
    public static Color fondoSolidoSeveridad(NivelSeveridad severidad) {
        if (severidad == null) {
            return new Color(0x06, 0x4E, 0x3B);
        }
        switch (severidad) {
            case ROJO_EMERGENCIA_CRITICA:
                return new Color(0x7F, 0x1D, 0x1D);
            case NARANJA_PELIGRO:
                return new Color(0x7C, 0x2D, 0x12);
            case AMARILLO_PRECAUCION:
                return new Color(0x78, 0x35, 0x0F);
            default:
                return new Color(0x06, 0x4E, 0x3B);
        }
    }

    /**
     * Devuelve el color sólido del borde para banners de severidad.
     *
     * @param severidad nivel de severidad cromática.
     * @return color de borde sólido correspondiente.
     */
    public static Color bordeSolidoSeveridad(NivelSeveridad severidad) {
        if (severidad == null) {
            return new Color(0x34, 0xD3, 0x99);
        }
        switch (severidad) {
            case ROJO_EMERGENCIA_CRITICA:
                return new Color(0xF8, 0x71, 0x71);
            case NARANJA_PELIGRO:
                return new Color(0xFB, 0x92, 0x3C);
            case AMARILLO_PRECAUCION:
                return new Color(0xFB, 0xBF, 0x24);
            default:
                return new Color(0x34, 0xD3, 0x99);
        }
    }

    /**
     * Devuelve el color de texto de alto contraste sobre el banner sólido de severidad.
     *
     * @param severidad nivel de severidad cromática.
     * @return color legible claro correspondiente.
     */
    public static Color textoSobreFondoSeveridad(NivelSeveridad severidad) {
        if (severidad == null) {
            return new Color(0xEC, 0xFD, 0xF5);
        }
        switch (severidad) {
            case ROJO_EMERGENCIA_CRITICA:
                return new Color(0xFE, 0xE2, 0xE2);
            case NARANJA_PELIGRO:
                return new Color(0xFF, 0xED, 0xD5);
            case AMARILLO_PRECAUCION:
                return new Color(0xFE, 0xF3, 0xC7);
            default:
                return new Color(0xEC, 0xFD, 0xF5);
        }
    }

    /**
     * Crea una copia de un color con transparencia alfa específica (0..255).
     *
     * @param base color original.
     * @param alfa canal alfa (0 a 255).
     * @return color con alfa aplicado.
     */
    public static Color colorConAlfa(Color base, int alfa) {
        int a = Math.max(0, Math.min(255, alfa));
        return new Color(base.getRed(), base.getGreen(), base.getBlue(), a);
    }

    /**
     * Interpola linealmente dos colores según un factor {@code t} en {@code [0, 1]}.
     *
     * @param inicio color inicial ({@code t = 0}).
     * @param fin color final ({@code t = 1}).
     * @param t parámetro de interpolación.
     * @return color interpolado.
     */
    public static Color interpolarColor(Color inicio, Color fin, double t) {
        double f = Math.max(0.0, Math.min(1.0, t));
        int r = (int) Math.round(inicio.getRed() + (fin.getRed() - inicio.getRed()) * f);
        int g = (int) Math.round(inicio.getGreen() + (fin.getGreen() - inicio.getGreen()) * f);
        int b = (int) Math.round(inicio.getBlue() + (fin.getBlue() - inicio.getBlue()) * f);
        return new Color(r, g, b);
    }

    /**
     * Formatea un número decimal en Java puro usando punto decimal y cantidad fija de decimales.
     *
     * @param valor número real a formatear.
     * @param decimales cantidad de cifras decimales (0 a 6).
     * @return cadena formateada de forma determinista.
     */
    public static String formatearDecimal(double valor, int decimales) {
        if (Double.isNaN(valor) || Double.isInfinite(valor)) {
            return "0.0";
        }
        int dec = Math.max(0, Math.min(6, decimales));
        if (dec == 0) {
            long entero = Math.round(valor);
            if (entero == 0L) {
                return "0";
            }
            return Long.toString(entero);
        }

        double factor = 1.0;
        for (int i = 0; i < dec; i++) {
            factor *= 10.0;
        }
        long escalado = Math.round(Math.abs(valor) * factor);
        if (escalado == 0L) {
            StringBuilder cero = new StringBuilder("0.");
            for (int i = 0; i < dec; i++) {
                cero.append('0');
            }
            return cero.toString();
        }

        long divisor = (long) factor;
        long parteEntera = escalado / divisor;
        long parteDecimal = escalado % divisor;

        StringBuilder sb = new StringBuilder();
        if (valor < 0.0) {
            sb.append('-');
        }
        sb.append(parteEntera).append('.');
        String decStr = Long.toString(parteDecimal);
        for (int i = decStr.length(); i < dec; i++) {
            sb.append('0');
        }
        sb.append(decStr);
        return sb.toString();
    }

    /**
     * Formatea un entero con separador de miles por coma sin depender de configuraciones regionales.
     *
     * @param valor número entero.
     * @return cadena legible (ej. {@code 2,025,700}).
     */
    public static String formatearEntero(int valor) {
        boolean negativo = valor < 0;
        String crudo = Long.toString(Math.abs((long) valor));
        int len = crudo.length();
        if (len <= 3) {
            return negativo ? ("-" + crudo) : crudo;
        }
        StringBuilder sb = new StringBuilder(len + 4);
        if (negativo) {
            sb.append('-');
        }
        int resto = len % 3;
        if (resto == 0) {
            resto = 3;
        }
        sb.append(crudo, 0, resto);
        for (int i = resto; i < len; i += 3) {
            sb.append(',').append(crudo, i, i + 3);
        }
        return sb.toString();
    }

    /**
     * Configura valores base de {@link UIManager} coherentes con la estética oscura de SIHC-PIURA.
     */
    public static void configurarLookAndFeelOscuro() {
        UIManager.put("Panel.background", FONDO_PANEL);
        UIManager.put("Panel.foreground", TEXTO_PRIMARIO);
        UIManager.put("Label.foreground", TEXTO_PRIMARIO);
        UIManager.put("TabbedPane.background", FONDO_PANEL);
        UIManager.put("TabbedPane.foreground", TEXTO_PRIMARIO);
        UIManager.put("TabbedPane.selected", FONDO_TARJETA_ELEVADA);
        UIManager.put("TabbedPane.contentAreaColor", FONDO_PANEL);
        UIManager.put("TabbedPane.focus", CIAN_TELEMETRIA);
        UIManager.put("SplitPane.background", FONDO_LIENZO_PROFUNDO);
        UIManager.put("SplitPaneDivider.border", BorderFactory.createLineBorder(BORDE_SUTIL, 1));
        UIManager.put("OptionPane.background", FONDO_PANEL);
        UIManager.put("OptionPane.messageForeground", TEXTO_PRIMARIO);
        UIManager.put("ToolTip.background", FONDO_TARJETA_ELEVADA);
        UIManager.put("ToolTip.foreground", TEXTO_PRIMARIO);
        UIManager.put("ToolTip.border", BorderFactory.createLineBorder(CIAN_TELEMETRIA, 1));
        UIManager.put("ComboBox.background", FONDO_TARJETA);
        UIManager.put("ComboBox.foreground", TEXTO_PRIMARIO);
        UIManager.put("ComboBox.selectionBackground", new Color(0x02, 0x84, 0xC7));
        UIManager.put("ComboBox.selectionForeground", TEXTO_PRIMARIO);
        UIManager.put("ComboBox.disabledBackground", FONDO_TARJETA);
        UIManager.put("ComboBox.disabledForeground", TEXTO_SECUNDARIO);
        UIManager.put("ComboBox.buttonBackground", FONDO_TARJETA_ELEVADA);
    }

    /**
     * Crea un borde compuesto de tarjeta oscura con margen interno.
     *
     * @param margenVertical margen superior/inferior en píxeles.
     * @param margenHorizontal margen izquierdo/derecho en píxeles.
     * @return borde configurado.
     */
    public static Border crearBordeTarjeta(int margenVertical, int margenHorizontal) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE_SUTIL, 1),
                BorderFactory.createEmptyBorder(margenVertical, margenHorizontal, margenVertical, margenHorizontal)
        );
    }

    /**
     * Estiliza un botón Swing en estilo plano oscuro con color de acento configurable.
     *
     * @param boton botón a estilizar.
     * @param colorFondo color de fondo principal del botón.
     */
    public static void estilizarBoton(JButton boton, Color colorFondo) {
        boton.setBackground(colorFondo);
        boton.setForeground(TEXTO_PRIMARIO);
        boton.setFont(FUENTE_ETIQUETA_NEGRITA);
        boton.setFocusPainted(false);
        boton.setOpaque(true);
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(colorFondo.brighter(), 1),
                BorderFactory.createEmptyBorder(6, 12, 6, 12)
        ));
    }

    /**
     * Aplica estilo oscuro a un deslizador {@link JSlider}.
     *
     * @param slider componente deslizador.
     */
    public static void estilizarSlider(JSlider slider) {
        slider.setBackground(FONDO_TARJETA);
        slider.setForeground(CIAN_TELEMETRIA);
        slider.setFocusable(false);
        slider.setOpaque(true);
    }

    /**
     * Aplica estilo oscuro de alto contraste a un selector {@link JComboBox}, tanto en estado activo
     * como deshabilitado y dentro de su lista desplegable.
     *
     * @param combo componente desplegable tipado.
     */
    public static void estilizarCombo(JComboBox<String> combo) {
        combo.setUI(new ComboBoxOscuroUI());
        combo.setRenderer(new RenderizadorComboOscuro());
        combo.setOpaque(true);
        combo.setBackground(FONDO_TARJETA);
        combo.setForeground(TEXTO_PRIMARIO);
        combo.setFont(FUENTE_ETIQUETA);
        combo.setBorder(BorderFactory.createLineBorder(BORDE_SUTIL, 1));
        combo.setFocusable(false);
    }

    /**
     * Verifica si un {@link JComboBox} tiene asignado el renderizador oscuro de alto contraste.
     *
     * @param combo componente desplegable a inspeccionar.
     * @return {@code true} si utiliza {@link RenderizadorComboOscuro}.
     */
    public static boolean usaRenderizadorComboOscuro(JComboBox<?> combo) {
        return combo != null && (combo.getRenderer() instanceof RenderizadorComboOscuro);
    }

    /**
     * Aplica estilo oscuro a un campo de texto {@link JTextField}.
     *
     * @param campo campo de entrada textual.
     */
    public static void estilizarCampoTexto(JTextField campo) {
        campo.setBackground(FONDO_LIENZO_PROFUNDO);
        campo.setForeground(TEXTO_PRIMARIO);
        campo.setCaretColor(CIAN_TELEMETRIA);
        campo.setFont(FUENTE_ETIQUETA);
        campo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDE_SUTIL, 1),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)
        ));
    }

    /**
     * Aplica estilo oscuro minimalista a un {@link JScrollPane} y sus barras de desplazamiento.
     *
     * @param scroll panel con desplazamiento.
     */
    public static void estilizarScrollPane(JScrollPane scroll) {
        scroll.setBorder(BorderFactory.createLineBorder(BORDE_SUTIL, 1));
        scroll.getViewport().setBackground(FONDO_PANEL);
        scroll.setBackground(FONDO_PANEL);
        scroll.getVerticalScrollBar().setUI(new ScrollBarOscuraUI());
        scroll.getHorizontalScrollBar().setUI(new ScrollBarOscuraUI());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
    }

    /**
     * Activa suavizado vectorial y tipográfico estándar sobre un contexto {@link Graphics2D}.
     *
     * @param g2 contexto gráfico 2D.
     */
    public static void activarAntialiasing(Graphics2D g2) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
    }

    private static final class ScrollBarOscuraUI extends BasicScrollBarUI {

        @Override
        protected void configureScrollBarColors() {
            this.thumbColor = BORDE_SUTIL;
            this.trackColor = FONDO_PANEL;
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return crearBotonVacio();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return crearBotonVacio();
        }

        private JButton crearBotonVacio() {
            JButton btn = new JButton();
            btn.setPreferredSize(new Dimension(0, 0));
            btn.setMinimumSize(new Dimension(0, 0));
            btn.setMaximumSize(new Dimension(0, 0));
            return btn;
        }

        @Override
        protected void paintThumb(Graphics g, JComponent c, java.awt.Rectangle thumbBounds) {
            if (thumbBounds.isEmpty() || !scrollbar.isEnabled()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(thumbColor);
            g2.fillRoundRect(thumbBounds.x + 2, thumbBounds.y + 2,
                    Math.max(4, thumbBounds.width - 4), Math.max(4, thumbBounds.height - 4), 6, 6);
            g2.dispose();
        }

        @Override
        protected void paintTrack(Graphics g, JComponent c, java.awt.Rectangle trackBounds) {
            g.setColor(trackColor);
            g.fillRect(trackBounds.x, trackBounds.y, trackBounds.width, trackBounds.height);
        }
    }

    /**
     * Renderizador oscuro de alto contraste para celdas y elemento seleccionado en {@link JComboBox}.
     *
     * @author RJp
     */
    private static final class RenderizadorComboOscuro extends DefaultListCellRenderer {

        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(
                JList<?> list,
                Object value,
                int index,
                boolean isSelected,
                boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            setOpaque(true);
            setFont(FUENTE_ETIQUETA);
            setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
            if (isSelected) {
                setBackground(new Color(0x02, 0x84, 0xC7));
                setForeground(TEXTO_PRIMARIO);
            } else {
                setBackground(FONDO_TARJETA);
                boolean habilitado = (list == null) || list.isEnabled();
                setForeground(habilitado ? TEXTO_PRIMARIO : TEXTO_SECUNDARIO);
            }
            return this;
        }
    }

    /**
     * Interfaz UI oscura personalizada para impedir fondos blancos nativos en {@link JComboBox}
     * bajo Windows Look &amp; Feel, incluso cuando el selector está deshabilitado.
     *
     * @author RJp
     */
    private static final class ComboBoxOscuroUI extends BasicComboBoxUI {

        @Override
        protected JButton createArrowButton() {
            return new BotonFlechaCombo();
        }

        @Override
        public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {
            g.setColor(FONDO_TARJETA);
            g.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
        }

        @Override
        public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
            Graphics2D g2 = (Graphics2D) g.create();
            activarAntialiasing(g2);
            g2.setColor(FONDO_TARJETA);
            g2.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
            Object sel = comboBox.getSelectedItem();
            if (sel != null) {
                g2.setFont(FUENTE_ETIQUETA);
                g2.setColor(comboBox.isEnabled() ? TEXTO_PRIMARIO : TEXTO_SECUNDARIO);
                String txt = sel.toString();
                int yTxt = bounds.y + ((bounds.height - g2.getFontMetrics().getHeight()) / 2)
                        + g2.getFontMetrics().getAscent();
                g2.drawString(txt, bounds.x + 8, yTxt);
            }
            g2.dispose();
        }
    }

    /**
     * Botón plano oscuro con flecha vectorial para {@link ComboBoxOscuroUI}.
     *
     * @author RJp
     */
    private static final class BotonFlechaCombo extends JButton {

        private static final long serialVersionUID = 1L;

        private BotonFlechaCombo() {
            setOpaque(true);
            setFocusPainted(false);
            setBackground(FONDO_TARJETA_ELEVADA);
            setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, BORDE_SUTIL));
            setPreferredSize(new Dimension(24, 24));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            activarAntialiasing(g2);
            g2.setColor(FONDO_TARJETA_ELEVADA);
            g2.fillRect(0, 0, getWidth(), getHeight());
            int cx = getWidth() / 2;
            int cy = getHeight() / 2 + 1;
            Polygon tri = new Polygon(
                    new int[]{cx - 4, cx + 4, cx},
                    new int[]{cy - 3, cy - 3, cy + 3},
                    3);
            g2.setColor(isEnabled() ? CIAN_TELEMETRIA : TEXTO_SECUNDARIO);
            g2.fillPolygon(tri);
            g2.dispose();
        }
    }

    /**
     * Utilidad auxiliar para mantener coherencia visual en componentes hijos.
     *
     * @param componente componente Swing a configurar.
     */
    public static void aplicarFondoPanel(Component componente) {
        componente.setBackground(FONDO_PANEL);
        componente.setForeground(TEXTO_PRIMARIO);
    }
}
