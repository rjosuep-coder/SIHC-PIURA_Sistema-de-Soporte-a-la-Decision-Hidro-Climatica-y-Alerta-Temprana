package pe.unp.sihcpiura.vista;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.geom.Line2D;
import javax.swing.JPanel;

import pe.unp.sihcpiura.estructuras.ListaSerieClimatica;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.EstacionAnual;
import pe.unp.sihcpiura.modelo.EstadisticaClimaticaNodo;
import pe.unp.sihcpiura.modelo.NivelJerarquia;
import pe.unp.sihcpiura.modelo.NivelSeveridad;
import pe.unp.sihcpiura.motor.BalanceHidrologicoCuenca;
import pe.unp.sihcpiura.motor.ControladorSimulacionPiura;
import pe.unp.sihcpiura.motor.ParametrosSimulacion;

/**
 * Panel inferior de análisis cuantitativo dividido en dos vistas sincronizadas:
 * Izquierda (65%): serie histórica de 12 meses ({@code Ene..Dic}) con banda de confianza al 95%,
 * umbral {@code P90} y comparación directa contra la precipitación simulada actual.
 * Derecha (35%): medidores en tiempo real de las 4 macrocuencas y embalses de Piura.
 *
 * @author RJp
 */
public final class PanelGraficoSeriesHidrologicas extends JPanel {

    private static final long serialVersionUID = 1L;

    private static final String[] MESES_CORTOS = {
        "Ene", "Feb", "Mar", "Abr", "May", "Jun",
        "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
    };

    private final transient ControladorSimulacionPiura controlador;
    private transient NodoArbolTerritorial nodoSeleccionado;

    // Serie mensual cacheada para el nodo actual (12 meses)
    private final double[] mediaMensual = new double[12];
    private final double[] ic95InfMensual = new double[12];
    private final double[] ic95SupMensual = new double[12];
    private final double[] p90Mensual = new double[12];

    /**
     * Inicializa el panel de gráficos mensuales y medidores de cuencas.
     *
     * @param controlador controlador central de simulación.
     */
    public PanelGraficoSeriesHidrologicas(ControladorSimulacionPiura controlador) {
        this.controlador = controlador;
        setBackground(TemaVisualSIHC.FONDO_PANEL);
        setPreferredSize(new Dimension(1000, 215));
        setMinimumSize(new Dimension(600, 185));
        setOpaque(true);
        actualizarDatos();
    }

    /**
     * Recalcula los 12 meses del nodo actualmente seleccionado y repinta el panel.
     */
    public void actualizarDatos() {
        if (nodoSeleccionado == null && controlador != null && controlador.getArbolTerritorial() != null) {
            nodoSeleccionado = controlador.getArbolTerritorial().getRaiz();
        }
        recalcularSerieMensual();
        repaint();
    }

    /**
     * Cambia el nodo territorial inspeccionado en el gráfico de 12 meses.
     *
     * @param nodo nodo territorial seleccionado.
     */
    public void seleccionarNodo(NodoArbolTerritorial nodo) {
        if (nodo != null) {
            this.nodoSeleccionado = nodo;
            recalcularSerieMensual();
            repaint();
        }
    }

    private void recalcularSerieMensual() {
        for (int m = 0; m < 12; m++) {
            mediaMensual[m] = 0.0;
            ic95InfMensual[m] = 0.0;
            ic95SupMensual[m] = 0.0;
            p90Mensual[m] = 0.0;
        }
        if (nodoSeleccionado == null) {
            return;
        }

        int[] conteoHojas = {0};
        acumularMesesRecursivo(nodoSeleccionado, conteoHojas);
        if (conteoHojas[0] > 0) {
            for (int m = 0; m < 12; m++) {
                mediaMensual[m] /= conteoHojas[0];
                ic95InfMensual[m] /= conteoHojas[0];
                ic95SupMensual[m] /= conteoHojas[0];
                p90Mensual[m] /= conteoHojas[0];
            }
        }
    }

    private void acumularMesesRecursivo(NodoArbolTerritorial nodo, int[] conteoHojas) {
        if (nodo == null) {
            return;
        }
        EntidadTerritorial ent = nodo.getEntidad();
        if (ent.getNivel() == NivelJerarquia.DISTRITO || nodo.esHoja()) {
            ListaSerieClimatica historial = ent.getHistorialClimatico();
            if (!historial.estaVacia()) {
                conteoHojas[0]++;
                for (int m = 1; m <= 12; m++) {
                    EstadisticaClimaticaNodo est = historial.filtrarPorMes(m).calcularEstadisticas();
                    mediaMensual[m - 1] += est.getMediaPrecipitacionMm();
                    ic95InfMensual[m - 1] += est.getIntervaloConfianza95Inferior();
                    ic95SupMensual[m - 1] += est.getIntervaloConfianza95Superior();
                    p90Mensual[m - 1] += est.getPercentil90PrecipitacionMm();
                }
            }
            return;
        }
        NodoArbolTerritorial hijo = nodo.getPrimerHijo();
        while (hijo != null) {
            acumularMesesRecursivo(hijo, conteoHojas);
            hijo = hijo.getSiguienteHermano();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        TemaVisualSIHC.activarAntialiasing(g2);

        int w = getWidth();
        int h = getHeight();

        g2.setColor(TemaVisualSIHC.FONDO_PANEL);
        g2.fillRect(0, 0, w, h);

        int anchoGrafico = (int) (w * 0.65);
        int anchoCuencas = w - anchoGrafico;

        dibujarGraficoMensual(g2, 10, 8, anchoGrafico - 16, h - 16);
        dibujarMedidoresCuencas(g2, anchoGrafico, 8, anchoCuencas - 10, h - 16);

        g2.dispose();
    }

    private void dibujarGraficoMensual(Graphics2D g2, int x, int y, int w, int h) {
        g2.setColor(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
        g2.fillRoundRect(x, y, w, h, 10, 10);
        g2.setColor(TemaVisualSIHC.BORDE_SUTIL);
        g2.drawRoundRect(x, y, w, h, 10, 10);

        String nombreNodo = (nodoSeleccionado != null) ? nodoSeleccionado.getEntidad().getNombre() : "Región Piura";
        double lluviaSim = (nodoSeleccionado != null)
                ? nodoSeleccionado.getEntidad().getEstadoActualSimulado().getPrecipitacionPluvialMm()
                : 0.0;
        NivelSeveridad sev = (nodoSeleccionado != null)
                ? nodoSeleccionado.getEntidad().getAlertaActiva().getSeveridad()
                : NivelSeveridad.VERDE_NORMAL;
        ParametrosSimulacion params = (controlador != null) ? controlador.getParametrosActuales() : null;

        // Título y leyenda del gráfico
        g2.setFont(TemaVisualSIHC.FUENTE_SUBTITULO);
        g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
        g2.drawString("LLUVIA HISTÓRICA MENSUAL (20 AÑOS) — " + nombreNodo.toUpperCase(), x + 14, y + 20);

        g2.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        g2.setColor(TemaVisualSIHC.TEXTO_SECUNDARIO);
        g2.drawString("━ Promedio Histórico   ░ Rango Normal (IC 95%)   ┅ Umbral de Alerta (P90)   ▮ Nivel Actual / Simulado",
                x + 14, y + 36);

        // Área de trazado
        int plotX = x + 52;
        int plotY = y + 48;
        int plotW = Math.max(120, w - 70);
        int plotH = Math.max(60, h - 76);

        // Calcular escala máxima Y
        double maxY = 40.0;
        for (int m = 0; m < 12; m++) {
            maxY = Math.max(maxY, p90Mensual[m]);
            maxY = Math.max(maxY, ic95SupMensual[m]);
            maxY = Math.max(maxY, mediaMensual[m]);
        }
        double simVisual = (params != null && !params.isModoPorMes()) ? (lluviaSim / 1.0) : lluviaSim;
        maxY = Math.max(maxY, Math.min(maxY * 2.2, simVisual)) * 1.12;
        if (maxY < 10.0) {
            maxY = 10.0;
        }

        // Líneas guía horizontales y etiquetas del eje Y (mm)
        g2.setFont(TemaVisualSIHC.FUENTE_MONO);
        for (int gIdx = 0; gIdx <= 4; gIdx++) {
            double frac = gIdx / 4.0;
            int gy = (int) Math.round(plotY + plotH - frac * plotH);
            g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.BORDE_SUTIL, 110));
            g2.drawLine(plotX, gy, plotX + plotW, gy);
            g2.setColor(TemaVisualSIHC.TEXTO_ATENUADO);
            g2.drawString(TemaVisualSIHC.formatearDecimal(frac * maxY, 0), x + 8, gy + 4);
        }

        // Posiciones X de los 12 meses
        int[] xs = new int[12];
        int[] ysMedia = new int[12];
        int[] ysP90 = new int[12];
        int[] ysIcInf = new int[12];
        int[] ysIcSup = new int[12];

        for (int m = 0; m < 12; m++) {
            xs[m] = plotX + (int) Math.round(((m + 0.5) / 12.0) * plotW);
            ysMedia[m] = valorAY(mediaMensual[m], maxY, plotY, plotH);
            ysP90[m] = valorAY(p90Mensual[m], maxY, plotY, plotH);
            ysIcInf[m] = valorAY(ic95InfMensual[m], maxY, plotY, plotH);
            ysIcSup[m] = valorAY(ic95SupMensual[m], maxY, plotY, plotH);
        }

        // Polígono sombreado IC 95%
        Polygon bandaIc = new Polygon();
        for (int m = 0; m < 12; m++) {
            bandaIc.addPoint(xs[m], ysIcSup[m]);
        }
        for (int m = 11; m >= 0; m--) {
            bandaIc.addPoint(xs[m], ysIcInf[m]);
        }
        g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.CIAN_TELEMETRIA, 45));
        g2.fillPolygon(bandaIc);

        // Curva P90 discontinua
        float[] guion = {5f, 4f};
        g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, guion, 0f));
        g2.setColor(TemaVisualSIHC.COLOR_AMARILLO);
        for (int m = 0; m < 11; m++) {
            g2.drawLine(xs[m], ysP90[m], xs[m + 1], ysP90[m + 1]);
        }

        // Curva Media histórica
        g2.setStroke(new BasicStroke(2.2f));
        g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
        for (int m = 0; m < 11; m++) {
            g2.drawLine(xs[m], ysMedia[m], xs[m + 1], ysMedia[m + 1]);
        }
        g2.setStroke(new BasicStroke(1.0f));

        // Destacar mes o estación simulada actual y dibujar barra de simulación
        Color colorSim = TemaVisualSIHC.colorPorSeveridad(sev);
        boolean modoPorMes = (params == null) || params.isModoPorMes();
        int mesActivo = (params != null) ? params.getMesObjetivo() : 2;
        EstacionAnual estActiva = (params != null) ? params.getEstacionObjetivo() : EstacionAnual.VERANO;

        for (int m = 0; m < 12; m++) {
            int mesNum = m + 1;
            boolean mesDestacado = modoPorMes ? (mesNum == mesActivo) : estActiva.contieneMes(mesNum);
            if (mesDestacado) {
                double valBarra = Math.min(maxY, simVisual);
                int yBarra = valorAY(valBarra, maxY, plotY, plotH);
                int anchoBarra = Math.max(12, plotW / 28);
                g2.setColor(TemaVisualSIHC.colorConAlfa(colorSim, 185));
                g2.fillRoundRect(xs[m] - anchoBarra / 2, yBarra, anchoBarra, (plotY + plotH) - yBarra, 4, 4);
                g2.setColor(colorSim.brighter());
                g2.drawRoundRect(xs[m] - anchoBarra / 2, yBarra, anchoBarra, (plotY + plotH) - yBarra, 4, 4);
            }

            // Punto de media mensual
            g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
            g2.fillOval(xs[m] - 3, ysMedia[m] - 3, 6, 6);

            // Etiqueta de mes en eje X
            g2.setFont(mesDestacado ? TemaVisualSIHC.FUENTE_ETIQUETA_NEGRITA : TemaVisualSIHC.FUENTE_PEQUENA);
            g2.setColor(mesDestacado ? colorSim : TemaVisualSIHC.TEXTO_ATENUADO);
            g2.drawString(MESES_CORTOS[m], xs[m] - 10, plotY + plotH + 15);
        }

        // Anotación clara de valor actual o simulado (mm/día)
        boolean enVivo = (params != null) && params.isModoTiempoRealEnVivo();
        String prefijoValor = enVivo ? "En vivo: " : "Simulado: ";
        String notaSim = prefijoValor + TemaVisualSIHC.formatearDecimal(lluviaSim, 1) + " mm/día"
                + (modoPorMes ? "" : " (" + estActiva.getEtiqueta() + ")");
        g2.setFont(TemaVisualSIHC.FUENTE_ETIQUETA_NEGRITA);
        int anchoNota = g2.getFontMetrics().stringWidth(notaSim);
        g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.FONDO_TARJETA_ELEVADA, 230));
        g2.fillRoundRect(plotX + plotW - anchoNota - 14, y + 10, anchoNota + 10, 20, 6, 6);
        g2.setColor(colorSim);
        g2.drawString(notaSim, plotX + plotW - anchoNota - 9, y + 24);
    }

    private void dibujarMedidoresCuencas(Graphics2D g2, int x, int y, int w, int h) {
        g2.setColor(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
        g2.fillRoundRect(x, y, w, h, 10, 10);
        g2.setColor(TemaVisualSIHC.BORDE_SUTIL);
        g2.drawRoundRect(x, y, w, h, 10, 10);

        g2.setFont(TemaVisualSIHC.FUENTE_SUBTITULO);
        g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
        g2.drawString("CAUDAL DE RÍOS Y EMBALSES DE PIURA", x + 12, y + 20);

        BalanceHidrologicoCuenca bal = (controlador != null) ? controlador.getBalanceCuencas() : null;
        if (bal == null) {
            return;
        }

        int altoTarjeta = Math.max(32, (h - 36) / 4);
        int yCursor = y + 28;

        dibujarBarraCuenca(g2, x + 10, yCursor, w - 20, altoTarjeta - 4,
                "Río Piura - Pte. Sánchez Cerro",
                bal.getCaudalPuenteSanchezCerroM3s(),
                BalanceHidrologicoCuenca.UMBRAL_ROJO_RIO_PIURA,
                TemaVisualSIHC.formatearDecimal(bal.getCaudalPuenteSanchezCerroM3s(), 0) + " / 2600 m³/s",
                bal.getSeveridadCuencaPiura());

        yCursor += altoTarjeta;
        dibujarBarraCuenca(g2, x + 10, yCursor, w - 20, altoTarjeta - 4,
                "Río Chira - Represa Poechos (" + TemaVisualSIHC.formatearDecimal(bal.getNivelEmbalsePoechosPorc(), 0) + "%)",
                bal.getCaudalAliviaderoPoechosM3s(),
                BalanceHidrologicoCuenca.UMBRAL_ROJO_RIO_CHIRA,
                TemaVisualSIHC.formatearDecimal(bal.getCaudalAliviaderoPoechosM3s(), 0) + " / 3200 m³/s",
                bal.getSeveridadCuencaChira());

        yCursor += altoTarjeta;
        dibujarBarraCuenca(g2, x + 10, yCursor, w - 20, altoTarjeta - 4,
                "Huancabamba - Represa San Lorenzo (" + TemaVisualSIHC.formatearDecimal(bal.getNivelEmbalseSanLorenzoPorc(), 0) + "%)",
                bal.getCaudalTorrenteMontaniaM3s(),
                BalanceHidrologicoCuenca.UMBRAL_ROJO_HUANCABAMBA_QUIROZ,
                TemaVisualSIHC.formatearDecimal(bal.getCaudalTorrenteMontaniaM3s(), 0) + " / 1050 m³/s",
                bal.getSeveridadHuancabambaQuiroz());

        yCursor += altoTarjeta;
        dibujarBarraCuenca(g2, x + 10, yCursor, w - 20, altoTarjeta - 4,
                "Quebradas del Litoral (Talara-Paita-Sechura)",
                bal.getCaudalEscorrentiaLitoralM3s(),
                BalanceHidrologicoCuenca.UMBRAL_ROJO_LITORAL,
                TemaVisualSIHC.formatearDecimal(bal.getCaudalEscorrentiaLitoralM3s(), 0) + " / 480 m³/s",
                bal.getSeveridadLitoral());
    }

    private static void dibujarBarraCuenca(
            Graphics2D g2,
            int x,
            int y,
            int w,
            int h,
            String titulo,
            double valor,
            double umbralRojo,
            String lectura,
            NivelSeveridad severidad) {
        g2.setColor(TemaVisualSIHC.FONDO_TARJETA);
        g2.fillRoundRect(x, y, w, h, 8, 8);
        Color colorSev = TemaVisualSIHC.colorPorSeveridad(severidad);
        g2.setColor(TemaVisualSIHC.colorConAlfa(colorSev, 110));
        g2.drawRoundRect(x, y, w, h, 8, 8);

        g2.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        g2.setColor(TemaVisualSIHC.TEXTO_PRIMARIO);
        g2.drawString(titulo, x + 8, y + 14);

        int anchoLect = g2.getFontMetrics().stringWidth(lectura);
        g2.setColor(colorSev);
        g2.drawString(lectura, x + w - anchoLect - 8, y + 14);

        int bx = x + 8;
        int by = y + h - 12;
        int bw = Math.max(40, w - 16);
        int bh = 7;

        g2.setColor(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
        g2.fillRoundRect(bx, by, bw, bh, 4, 4);

        double ratio = Math.max(0.02, Math.min(1.0, valor / (umbralRojo * 1.15)));
        int relleno = (int) Math.round(bw * ratio);
        g2.setColor(colorSev);
        g2.fillRoundRect(bx, by, relleno, bh, 4, 4);

        // Marca vertical del umbral rojo oficial
        int xUmbral = bx + (int) Math.round(bw * (1.0 / 1.15));
        g2.setColor(TemaVisualSIHC.TEXTO_PRIMARIO);
        g2.draw(new Line2D.Double(xUmbral, by - 2, xUmbral, by + bh + 2));
    }

    private static int valorAY(double val, double maxY, int plotY, int plotH) {
        double ratio = Math.max(0.0, Math.min(1.0, val / maxY));
        return (int) Math.round(plotY + plotH - ratio * plotH);
    }
}
