package pe.unp.sihcpiura.vista;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import pe.unp.sihcpiura.estructuras.ArbolJerarquicoPiura;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.NivelJerarquia;
import pe.unp.sihcpiura.modelo.NivelSeveridad;
import pe.unp.sihcpiura.motor.ControladorSimulacionPiura;

/**
 * Explorador visual en vivo de la estructura {@link ArbolJerarquicoPiura} en memoria.
 * Dibuja los tres niveles (Región Piura -> 8 Provincias -> Distritos de la provincia activa),
 * explicitando los punteros propios {@code primerHijo} (cian), {@code siguienteHermano} (ámbar discontinuo)
 * y la ruta {@code padre} del nodo seleccionado, además de un inspector de memoria inferior.
 *
 * @author RJp
 */
public final class PanelVisorArbolNario extends JPanel {

    private static final long serialVersionUID = 1L;

    private final transient ControladorSimulacionPiura controlador;
    private final transient EscuchaSeleccionTerritorio escuchaSeleccion;

    private transient NodoArbolTerritorial nodoSeleccionado;
    private transient NodoArbolTerritorial provinciaExpandida;

    // Cajas de impacto de cada nodo dibujado para clic directo
    private transient NodoArbolTerritorial[] nodosDibujados;
    private transient Rectangle[] cajasNodos;
    private int cantidadDibujados;

    /**
     * Inicializa el visor del árbol N-ario territorial.
     *
     * @param controlador controlador central de simulación.
     * @param escuchaSeleccion receptor para propagar la selección de un nodo a toda la ventana.
     */
    public PanelVisorArbolNario(
            ControladorSimulacionPiura controlador,
            EscuchaSeleccionTerritorio escuchaSeleccion) {
        this.controlador = controlador;
        this.escuchaSeleccion = escuchaSeleccion;
        this.nodosDibujados = new NodoArbolTerritorial[40];
        this.cajasNodos = new Rectangle[40];

        setBackground(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
        setOpaque(true);

        actualizarDatos();
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    for (int i = 0; i < cantidadDibujados; i++) {
                        if (cajasNodos[i] != null && cajasNodos[i].contains(e.getX(), e.getY())) {
                            NodoArbolTerritorial clicado = nodosDibujados[i];
                            seleccionarNodo(clicado);
                            if (escuchaSeleccion != null) {
                                escuchaSeleccion.alSeleccionarNodo(clicado);
                            }
                            break;
                        }
                    }
                }
            }
        });
    }

    /**
     * Actualiza la provincia expandida por defecto si aún no se ha elegido una y repinta el árbol.
     */
    public void actualizarDatos() {
        if (controlador != null && controlador.getArbolTerritorial() != null) {
            if (nodoSeleccionado == null) {
                nodoSeleccionado = controlador.getArbolTerritorial().getRaiz();
            }
            if (provinciaExpandida == null) {
                provinciaExpandida = controlador.getArbolTerritorial().getRaiz().getPrimerHijo();
            }
        }
        repaint();
    }

    /**
     * Selecciona un nodo territorial y expande automáticamente su provincia correspondiente.
     *
     * @param nodo nodo del árbol a enfocar.
     */
    public void seleccionarNodo(NodoArbolTerritorial nodo) {
        if (nodo == null) {
            return;
        }
        this.nodoSeleccionado = nodo;
        NivelJerarquia nivel = nodo.getEntidad().getNivel();
        if (nivel == NivelJerarquia.PROVINCIA) {
            this.provinciaExpandida = nodo;
        } else if (nivel == NivelJerarquia.DISTRITO && nodo.getPadre() != null) {
            this.provinciaExpandida = nodo.getPadre();
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        TemaVisualSIHC.activarAntialiasing(g2);

        int w = getWidth();
        int h = getHeight();
        cantidadDibujados = 0;

        g2.setColor(TemaVisualSIHC.FONDO_LIENZO_PROFUNDO);
        g2.fillRect(0, 0, w, h);

        dibujarEncabezadoYLeyendaPunteros(g2, w);

        ArbolJerarquicoPiura arbol = (controlador != null) ? controlador.getArbolTerritorial() : null;
        if (arbol == null || arbol.getRaiz() == null) {
            g2.dispose();
            return;
        }

        NodoArbolTerritorial raiz = arbol.getRaiz();
        if (provinciaExpandida == null) {
            provinciaExpandida = raiz.getPrimerHijo();
        }

        // 1. Nivel 0: Raíz Región Piura
        int anchoRaiz = 260;
        int altoRaiz = 58;
        Rectangle rectRaiz = new Rectangle((w - anchoRaiz) / 2, 68, anchoRaiz, altoRaiz);

        // 2. Nivel 1: 8 Provincias
        NodoArbolTerritorial[] provincias = new NodoArbolTerritorial[8];
        int totalProv = 0;
        NodoArbolTerritorial pActual = raiz.getPrimerHijo();
        while (pActual != null && totalProv < 8) {
            provincias[totalProv++] = pActual;
            pActual = pActual.getSiguienteHermano();
        }

        int margenH = 24;
        int espacioEntreProv = 10;
        int anchoProv = Math.max(90, (w - margenH * 2 - espacioEntreProv * Math.max(0, totalProv - 1)) / Math.max(1, totalProv));
        int altoProv = 64;
        int yProv = 178;
        Rectangle[] rectsProv = new Rectangle[totalProv];
        for (int i = 0; i < totalProv; i++) {
            int x = margenH + i * (anchoProv + espacioEntreProv);
            rectsProv[i] = new Rectangle(x, yProv, anchoProv, altoProv);
        }

        // 3. Nivel 2: Distritos de la provinciaExpandida
        int totalDist = (provinciaExpandida != null) ? provinciaExpandida.contarHijosDirectos() : 0;
        NodoArbolTerritorial[] distritos = new NodoArbolTerritorial[totalDist];
        Rectangle[] rectsDist = new Rectangle[totalDist];
        if (provinciaExpandida != null && totalDist > 0) {
            NodoArbolTerritorial dActual = provinciaExpandida.getPrimerHijo();
            int idx = 0;
            while (dActual != null && idx < totalDist) {
                distritos[idx++] = dActual;
                dActual = dActual.getSiguienteHermano();
            }

            int anchoDist = Math.max(82, (w - margenH * 2 - 8 * Math.max(0, totalDist - 1)) / totalDist);
            int altoDist = 66;
            int yDist = 312;
            int anchoFilaDist = totalDist * anchoDist + Math.max(0, totalDist - 1) * 8;
            int inicioXDist = Math.max(margenH, (w - anchoFilaDist) / 2);
            for (int i = 0; i < totalDist; i++) {
                rectsDist[i] = new Rectangle(inicioXDist + i * (anchoDist + 8), yDist, anchoDist, altoDist);
            }
        }

        // Dibujar enlaces padre->hijos e indicadores de punteros primerHijo / siguienteHermano
        if (totalProv > 0) {
            // Puntero primerHijo desde Región -> Provincia 0
            dibujarFlechaPuntero(g2,
                    rectRaiz.x + rectRaiz.width / 2, rectRaiz.y + rectRaiz.height,
                    rectsProv[0].x + rectsProv[0].width / 2, rectsProv[0].y,
                    TemaVisualSIHC.CIAN_TELEMETRIA, false, "primerHijo");

            // Punteros siguienteHermano entre provincias
            for (int i = 0; i < totalProv - 1; i++) {
                dibujarFlechaPuntero(g2,
                        rectsProv[i].x + rectsProv[i].width, rectsProv[i].y + rectsProv[i].height / 2,
                        rectsProv[i + 1].x, rectsProv[i + 1].y + rectsProv[i + 1].height / 2,
                        TemaVisualSIHC.COLOR_AMARILLO, true, (i == 0 ? "sigHermano" : null));
            }
        }

        // Enlace hacia distritos de la provincia expandida
        Rectangle rectProvExp = null;
        for (int i = 0; i < totalProv; i++) {
            if (provincias[i] == provinciaExpandida) {
                rectProvExp = rectsProv[i];
                break;
            }
        }
        if (rectProvExp != null && totalDist > 0) {
            dibujarFlechaPuntero(g2,
                    rectProvExp.x + rectProvExp.width / 2, rectProvExp.y + rectProvExp.height,
                    rectsDist[0].x + rectsDist[0].width / 2, rectsDist[0].y,
                    TemaVisualSIHC.CIAN_TELEMETRIA, false, "primerHijo");

            for (int i = 0; i < totalDist - 1; i++) {
                dibujarFlechaPuntero(g2,
                        rectsDist[i].x + rectsDist[i].width, rectsDist[i].y + rectsDist[i].height / 2,
                        rectsDist[i + 1].x, rectsDist[i + 1].y + rectsDist[i + 1].height / 2,
                        TemaVisualSIHC.COLOR_AMARILLO, true, (i == 0 ? "sigHermano" : null));
            }
        }

        // Resaltar ruta padre desde nodoSeleccionado hacia la raíz
        resaltarRutaPadre(g2, raiz, rectRaiz, provincias, rectsProv, totalProv, distritos, rectsDist, totalDist);

        // Dibujar tarjetas de nodos
        dibujarTarjetaNodo(g2, raiz, rectRaiz, true);
        for (int i = 0; i < totalProv; i++) {
            dibujarTarjetaNodo(g2, provincias[i], rectsProv[i], provincias[i] == provinciaExpandida);
        }
        for (int i = 0; i < totalDist; i++) {
            dibujarTarjetaNodo(g2, distritos[i], rectsDist[i], false);
        }

        // Franja inferior de inspección de memoria
        dibujarInspectorMemoria(g2, w, h);

        g2.dispose();
    }

    private void dibujarEncabezadoYLeyendaPunteros(Graphics2D g2, int w) {
        g2.setColor(TemaVisualSIHC.FONDO_PANEL);
        g2.fillRoundRect(14, 10, w - 28, 44, 10, 10);
        g2.setColor(TemaVisualSIHC.BORDE_SUTIL);
        g2.drawRoundRect(14, 10, w - 28, 44, 10, 10);

        g2.setFont(TemaVisualSIHC.FUENTE_SUBTITULO);
        g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
        g2.drawString("ÁRBOL N-ARIO EN MEMORIA (PRIMER HIJO / SIGUIENTE HERMANO — 74 NODOS)", 26, 30);

        g2.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
        g2.drawString("━▶ primerHijo", 26, 46);
        g2.setColor(TemaVisualSIHC.COLOR_AMARILLO);
        g2.drawString("┅▶ siguienteHermano", 130, 46);
        g2.setColor(TemaVisualSIHC.INDIGO_ACENTO);
        g2.drawString("━▶ Ruta padre", 275, 46);
        g2.setColor(TemaVisualSIHC.TEXTO_ATENUADO);
        g2.drawString("Clic en cualquier provincia o distrito para expandir e inspeccionar punteros", 385, 46);
    }

    private void resaltarRutaPadre(
            Graphics2D g2,
            NodoArbolTerritorial raiz,
            Rectangle rectRaiz,
            NodoArbolTerritorial[] provincias,
            Rectangle[] rectsProv,
            int totalProv,
            NodoArbolTerritorial[] distritos,
            Rectangle[] rectsDist,
            int totalDist) {
        if (nodoSeleccionado == null || nodoSeleccionado == raiz) {
            return;
        }
        g2.setColor(TemaVisualSIHC.colorConAlfa(TemaVisualSIHC.INDIGO_ACENTO, 190));
        g2.setStroke(new BasicStroke(2.2f));

        if (nodoSeleccionado.getEntidad().getNivel() == NivelJerarquia.PROVINCIA) {
            Rectangle rp = buscarRect(nodoSeleccionado, provincias, rectsProv, totalProv);
            if (rp != null) {
                g2.draw(new Line2D.Double(rp.getCenterX(), rp.y, rectRaiz.getCenterX(), rectRaiz.y + rectRaiz.height));
            }
        } else if (nodoSeleccionado.getEntidad().getNivel() == NivelJerarquia.DISTRITO) {
            Rectangle rd = buscarRect(nodoSeleccionado, distritos, rectsDist, totalDist);
            Rectangle rp = buscarRect(nodoSeleccionado.getPadre(), provincias, rectsProv, totalProv);
            if (rd != null && rp != null) {
                g2.draw(new Line2D.Double(rd.getCenterX(), rd.y, rp.getCenterX(), rp.y + rp.height));
                g2.draw(new Line2D.Double(rp.getCenterX(), rp.y, rectRaiz.getCenterX(), rectRaiz.y + rectRaiz.height));
            }
        }
        g2.setStroke(new BasicStroke(1.0f));
    }

    private static Rectangle buscarRect(
            NodoArbolTerritorial objetivo,
            NodoArbolTerritorial[] arreglo,
            Rectangle[] rects,
            int total) {
        for (int i = 0; i < total; i++) {
            if (arreglo[i] == objetivo) {
                return rects[i];
            }
        }
        return null;
    }

    private static void dibujarFlechaPuntero(
            Graphics2D g2,
            int x1,
            int y1,
            int x2,
            int y2,
            Color color,
            boolean discontinuo,
            String etiqueta) {
        g2.setColor(color);
        if (discontinuo) {
            float[] dash = {4f, 4f};
            g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, dash, 0f));
        } else {
            g2.setStroke(new BasicStroke(1.8f));
        }
        g2.drawLine(x1, y1, x2, y2);
        g2.setStroke(new BasicStroke(1.0f));

        double ang = Math.atan2(y2 - y1, x2 - x1);
        int ax1 = (int) Math.round(x2 - 7.0 * Math.cos(ang - 0.45));
        int ay1 = (int) Math.round(y2 - 7.0 * Math.sin(ang - 0.45));
        int ax2 = (int) Math.round(x2 - 7.0 * Math.cos(ang + 0.45));
        int ay2 = (int) Math.round(y2 - 7.0 * Math.sin(ang + 0.45));
        g2.fillPolygon(new int[]{x2, ax1, ax2}, new int[]{y2, ay1, ay2}, 3);

        if (etiqueta != null) {
            g2.setFont(TemaVisualSIHC.FUENTE_MONO);
            g2.drawString(etiqueta, (x1 + x2) / 2 + 4, (y1 + y2) / 2 - 4);
        }
    }

    private void dibujarTarjetaNodo(
            Graphics2D g2,
            NodoArbolTerritorial nodo,
            Rectangle r,
            boolean expandido) {
        registrarCaja(nodo, r);
        EntidadTerritorial ent = nodo.getEntidad();
        NivelSeveridad sev = ent.getAlertaActiva().getSeveridad();
        Color colorSev = TemaVisualSIHC.colorPorSeveridad(sev);
        boolean seleccionado = (nodo == nodoSeleccionado);

        g2.setColor(seleccionado ? TemaVisualSIHC.FONDO_TARJETA_ELEVADA : TemaVisualSIHC.FONDO_TARJETA);
        g2.fillRoundRect(r.x, r.y, r.width, r.height, 10, 10);

        g2.setColor(seleccionado ? Color.WHITE : (expandido ? TemaVisualSIHC.CIAN_TELEMETRIA : colorSev));
        g2.setStroke(new BasicStroke(seleccionado ? 2.2f : 1.4f));
        g2.drawRoundRect(r.x, r.y, r.width, r.height, 10, 10);
        g2.setStroke(new BasicStroke(1.0f));

        // Franja superior de severidad
        g2.setColor(colorSev);
        g2.fillRoundRect(r.x + 1, r.y + 1, r.width - 2, 5, 4, 4);

        g2.setFont(TemaVisualSIHC.FUENTE_ETIQUETA_NEGRITA);
        g2.setColor(TemaVisualSIHC.TEXTO_PRIMARIO);
        String titulo = recortarTexto(g2, ent.getNombre(), r.width - 10);
        g2.drawString(titulo, r.x + 6, r.y + 21);

        g2.setFont(TemaVisualSIHC.FUENTE_MONO);
        g2.setColor(TemaVisualSIHC.TEXTO_ATENUADO);
        g2.drawString("UBIGEO " + ent.getCodigoUbigeo(), r.x + 6, r.y + 36);

        g2.setFont(TemaVisualSIHC.FUENTE_PEQUENA);
        g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
        String infoExtra = (ent.getNivel() == NivelJerarquia.DISTRITO)
                ? (TemaVisualSIHC.formatearDecimal(ent.getEstadoActualSimulado().getPrecipitacionPluvialMm(), 1) + " mm")
                : ("Hijos:" + nodo.contarHijosDirectos() + " | "
                        + TemaVisualSIHC.formatearDecimal(ent.getEstadoActualSimulado().getPrecipitacionPluvialMm(), 0) + "mm");
        g2.drawString(recortarTexto(g2, infoExtra, r.width - 10), r.x + 6, r.y + 53);
    }

    private void registrarCaja(NodoArbolTerritorial nodo, Rectangle r) {
        if (cantidadDibujados >= nodosDibujados.length) {
            NodoArbolTerritorial[] nuevosN = new NodoArbolTerritorial[nodosDibujados.length * 2];
            Rectangle[] nuevasC = new Rectangle[cajasNodos.length * 2];
            for (int i = 0; i < nodosDibujados.length; i++) {
                nuevosN[i] = nodosDibujados[i];
                nuevasC[i] = cajasNodos[i];
            }
            nodosDibujados = nuevosN;
            cajasNodos = nuevasC;
        }
        nodosDibujados[cantidadDibujados] = nodo;
        cajasNodos[cantidadDibujados] = r;
        cantidadDibujados++;
    }

    private void dibujarInspectorMemoria(Graphics2D g2, int w, int h) {
        int yPanel = h - 92;
        if (yPanel < 390) {
            yPanel = Math.max(390, h - 86);
        }
        g2.setColor(TemaVisualSIHC.FONDO_PANEL);
        g2.fillRoundRect(14, yPanel, w - 28, 78, 10, 10);
        g2.setColor(TemaVisualSIHC.BORDE_SUTIL);
        g2.drawRoundRect(14, yPanel, w - 28, 78, 10, 10);

        if (nodoSeleccionado == null) {
            return;
        }
        EntidadTerritorial e = nodoSeleccionado.getEntidad();
        String nombrePadre = (nodoSeleccionado.getPadre() != null)
                ? nodoSeleccionado.getPadre().getEntidad().getNombre() + " ("
                        + nodoSeleccionado.getPadre().getEntidad().getCodigoUbigeo() + ")"
                : "null (Raíz)";
        String nombrePrimerHijo = (nodoSeleccionado.getPrimerHijo() != null)
                ? nodoSeleccionado.getPrimerHijo().getEntidad().getNombre()
                : "null (Hoja)";
        String nombreSigHermano = (nodoSeleccionado.getSiguienteHermano() != null)
                ? nodoSeleccionado.getSiguienteHermano().getEntidad().getNombre()
                : "null (Último)";

        g2.setFont(TemaVisualSIHC.FUENTE_SUBTITULO);
        g2.setColor(TemaVisualSIHC.CIAN_TELEMETRIA);
        g2.drawString("INSPECTOR DE MEMORIA DEL NODO: " + e.getNivel().getEtiqueta().toUpperCase()
                + " " + e.getNombre().toUpperCase() + " [" + e.getCodigoUbigeo() + "]", 26, yPanel + 22);

        g2.setFont(TemaVisualSIHC.FUENTE_MONO);
        g2.setColor(TemaVisualSIHC.TEXTO_PRIMARIO);
        g2.drawString("ZonaGeografica: " + e.getZona().getEtiqueta()
                + "  |  Cuenca: " + e.getNombreCuenca()
                + "  |  Registros en ListaSerieClimatica: " + e.getHistorialClimatico().getTamanio(),
                26, yPanel + 44);

        g2.setColor(TemaVisualSIHC.COLOR_AMARILLO);
        g2.drawString("Puntero padre -> " + nombrePadre
                + "  |  primerHijo -> " + nombrePrimerHijo
                + "  |  siguienteHermano -> " + nombreSigHermano,
                26, yPanel + 64);
    }

    private static String recortarTexto(Graphics2D g2, String texto, int anchoMax) {
        if (texto == null) {
            return "";
        }
        if (g2.getFontMetrics().stringWidth(texto) <= anchoMax) {
            return texto;
        }
        String t = texto;
        while (t.length() > 3 && g2.getFontMetrics().stringWidth(t + "...") > anchoMax) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "...";
    }
}
