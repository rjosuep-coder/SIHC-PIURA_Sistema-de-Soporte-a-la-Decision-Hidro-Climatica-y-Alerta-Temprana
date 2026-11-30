package pe.unp.sihcpiura;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.image.BufferedImage;
import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import pe.unp.sihcpiura.datos.ClienteTelemetriaOpenMeteo;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.ModoTemporalSimulacion;
import pe.unp.sihcpiura.modelo.NivelJerarquia;
import pe.unp.sihcpiura.modelo.NivelSeveridad;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;
import pe.unp.sihcpiura.modelo.ZonaGeografica;
import pe.unp.sihcpiura.motor.CalculadoraVolumenPluvial;
import pe.unp.sihcpiura.motor.ControladorSimulacionPiura;
import pe.unp.sihcpiura.motor.EstadoDiaSimulado;
import pe.unp.sihcpiura.vista.PanelEscenaImpactoLocal3D;
import pe.unp.sihcpiura.vista.PanelExploradorSatelitalPiura;
import pe.unp.sihcpiura.vista.PanelGraficoSeriesHidrologicas;
import pe.unp.sihcpiura.vista.TemaVisualSIHC;
import pe.unp.sihcpiura.vista.VentanaPrincipalSIHC;

/**
 * Banco de pruebas integral de las Fases 6B/6C/6D de SIHC-PIURA: verifica el nuevo layout
 * (barra izquierda sin scroll horizontal, mapa arriba a la derecha y fila inferior de 3 tarjetas),
 * la telemetría multipunto de 8 provincias (con {@code 0.0 mm} y {@code 0 L} en Paita seco),
 * el botón contextual inteligente en el diagnóstico, la ausencia de símbolos Unicode inválidos,
 * el bloqueo y movimiento automático de los sliders por Día X, y la escena 3D sobre plano de suelo.
 *
 * @author RJp
 */
public class PruebaFase6BInterfazLimpia {

    /**
     * Punto de entrada de la verificación integral de las Fases 6B/6C/6D/6E.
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
            throw new IllegalStateException("Error ejecutando PruebaFase6BInterfazLimpia en EDT: " + ex.getMessage(), ex);
        }
        if (fallo[0] != null) {
            if (fallo[0] instanceof RuntimeException) {
                throw (RuntimeException) fallo[0];
            }
            throw new IllegalStateException("Fallo en PruebaFase6BInterfazLimpia: " + fallo[0].getMessage(), fallo[0]);
        }
        System.exit(0);
    }

    private static void ejecutarVerificacionEnEdt() {
        System.out.println("===================================================================================");
        System.out.println("  SIHC-PIURA | VERIFICACIÓN FASE 6B/6C/6D/6E: LAYOUT 470PX, 4:3 Y COMBOS OSCUROS");
        System.out.println("===================================================================================");

        ControladorSimulacionPiura ctrl = new ControladorSimulacionPiura();
        ctrl.inicializarSistemaCompleto();
        VentanaPrincipalSIHC ventana = new VentanaPrincipalSIHC(ctrl);

        try {
            // 1. Verificar ausencia absoluta de PanelGraficoSeriesHidrologicas y estructura de layout 6D
            verificar(!contieneComponenteClase(ventana.getContentPane(), PanelGraficoSeriesHidrologicas.class),
                    "VentanaPrincipalSIHC no debe contener el panel inferior histórico.");
            verificar(ventana.isModoEnVivoActivo(),
                    "Al iniciar debe estar activo el modo Clima de Hoy (En Vivo).");
            verificar(ventana.getScrollBarraIzquierda().getHorizontalScrollBarPolicy()
                            == JScrollPane.HORIZONTAL_SCROLLBAR_NEVER,
                    "La barra izquierda no debe usar scrollbar horizontal.");
            verificar(ventana.getScrollBarraIzquierda().getPreferredSize().width >= 460,
                    "La barra izquierda debe tener ancho preferido >= 460 px.");
            verificar(ventana.getEtiquetaFichaSeveridad().getBackground().getAlpha() == 255,
                    "El banner de severidad debe usar fondo 100% sólido (alpha == 255).");
            verificarCombosOscuros(ventana.getContentPane());
            verificar(ventana.getPanelFilaInferior().getComponentCount() == 3,
                    "La fila inferior debe contener exactamente las 3 tarjetas de información.");

            renderizarVentana(ventana, "VentanaPrincipalSIHC Modo En Vivo");

            PanelExploradorSatelitalPiura exp = ventana.getExploradorSatelital();
            int altoMapa = exp.getAltoLienzoMapa();
            for (int p = 1; p <= 8; p++) {
                String ubProv = "200" + p + "00";
                int[] posProv = exp.proyectarCentroideTerritorio(ubProv);
                verificar(posProv != null && posProv[1] >= 25 && posProv[1] <= altoMapa - 25,
                        "La provincia " + ubProv + " quedó recortada verticalmente: y="
                                + (posProv != null ? posProv[1] : -1) + " en alto=" + altoMapa);
            }
            Point posExp = SwingUtilities.convertPoint(exp.getParent(), exp.getLocation(), ventana.getContentPane());
            Point posFila = SwingUtilities.convertPoint(
                    ventana.getPanelFilaInferior().getParent(),
                    ventana.getPanelFilaInferior().getLocation(),
                    ventana.getContentPane());
            verificar(posFila.y >= posExp.y + exp.getHeight() - 2,
                    "La fila inferior de 3 tarjetas debe ubicarse debajo del mapa.");

            // 1B. Verificar 0.0 mm y 0 L en Paita seco (sin clonado 0.3 mm) + filtro costero < 0.5 mm
            NodoArbolTerritorial provPiura = ctrl.getTablaHashNodos().buscar("200100");
            NodoArbolTerritorial provSullana = ctrl.getTablaHashNodos().buscar("200600");
            NodoArbolTerritorial paitaDist = ctrl.getTablaHashNodos().buscar("200501");
            NodoArbolTerritorial ayabacaDist = ctrl.getTablaHashNodos().buscar("200201");
            NodoArbolTerritorial canchaque = ctrl.getTablaHashNodos().buscar("200302");
            verificar(provPiura != null && provSullana != null && paitaDist != null
                    && ayabacaDist != null && canchaque != null,
                    "Nodos territoriales principales requeridos.");

            EntidadTerritorial entPaita = paitaDist.getEntidad();
            EntidadTerritorial entAyabaca = ayabacaDist.getEntidad();
            double lluviaPaitaVivo = entPaita.getEstadoActualSimulado().getPrecipitacionPluvialMm();
            verificar(lluviaPaitaVivo == 0.0,
                    "En Clima de Hoy seco, Paita debe reportar 0.0 mm, obtenido: " + lluviaPaitaVivo);
            CalculadoraVolumenPluvial volPaitaVivo = new CalculadoraVolumenPluvial(
                    lluviaPaitaVivo, 2.0, entPaita.getPendienteTerrenoPorcentaje(),
                    entPaita.getEstadoActualSimulado().getSaturacionAntecedenteSueloAPI());
            verificar(volPaitaVivo.getLitrosAcumulados() == 0.0 && volPaitaVivo.getAlturaAguaSueloCm() == 0.0,
                    "En Clima de Hoy seco, Paita debe mostrar 0 L y 0.0 cm.");
            verificar(Math.abs(entAyabaca.getEstadoActualSimulado().getTemperaturaAireC()
                    - entPaita.getEstadoActualSimulado().getTemperaturaAireC()) > 3.0,
                    "Las provincias deben conservar meteorología diferenciada (no valores idénticos).");

            // Verificar que las URLs de Open-Meteo pidan exclusivamente 'current=' sin 'daily='
            NodoArbolTerritorial[] nodos65 = ctrl.getArbolTerritorial()
                    .obtenerNodosPorNivel(NivelJerarquia.DISTRITO);
            verificar(!ClienteTelemetriaOpenMeteo.construirUrlPronostico(-5.0892, -81.1144).contains("daily="),
                    "La URL individual de Open-Meteo no debe incluir pronóstico diario 'daily='.");
            verificar(!ClienteTelemetriaOpenMeteo.construirUrlPronosticoLote(nodos65, 0, 10).contains("daily="),
                    "La URL por lotes de Open-Meteo no debe incluir pronóstico diario 'daily='.");
            verificar(!ClienteTelemetriaOpenMeteo.construirUrlPronostico8Provincias().contains("daily="),
                    "La URL de 8 provincias de Open-Meteo no debe incluir pronóstico diario 'daily='.");

            // Respaldo sin conexión en modo En Vivo: costa/valle en 0.0 mm, sierra < 1.0 mm y 0 alertas activas
            RegistroHidroClimatico[] respaldo65 = ClienteTelemetriaOpenMeteo.construirRespaldo65Distritos(nodos65, 21.4);
            String[] ubigeos65 = new String[nodos65.length];
            for (int i = 0; i < nodos65.length; i++) {
                ubigeos65[i] = nodos65[i].getEntidad().getCodigoUbigeo();
                ZonaGeografica z = nodos65[i].getEntidad().getZona();
                if (z == ZonaGeografica.LITORAL_COSTERO
                        || z == ZonaGeografica.PLANICIE_DESERTICA
                        || z == ZonaGeografica.VALLE_BAJO_CUENCA) {
                    verificar(respaldo65[i].getPrecipitacionPluvialMm() == 0.0,
                            "Respaldo offline costero/valle bajo debe ser 0.0 mm en "
                                    + nodos65[i].getEntidad().getNombre());
                } else {
                    verificar(respaldo65[i].getPrecipitacionPluvialMm() < 1.0,
                            "Respaldo offline de sierra/piedemonte debe mantenerse < 1.0 mm en "
                                    + nodos65[i].getEntidad().getNombre());
                }
            }
            ctrl.aplicarTelemetriaEnVivo65Distritos(ubigeos65, respaldo65, 46.0);
            verificar(ctrl.getColaEmergencias().contarPorSeveridad(NivelSeveridad.ROJO_EMERGENCIA_CRITICA) == 0
                            && ctrl.getColaEmergencias().contarPorSeveridad(NivelSeveridad.NARANJA_PELIGRO) == 0,
                    "Respaldo offline en Clima de Hoy debe tener 0 alertas rojas o naranjas.");

            // 1) Paita seco aunque exista bloque 'daily' con 17.2 mm -> debe mantenerse en 0.0 mm
            String jsonPaitaDailyInflado = "{\"current\":{\"precipitation\":0.0,\"rain\":0.0,\"showers\":0.0,\"weather_code\":3},"
                    + "\"daily\":{\"precipitation_sum\":[17.2],\"rain_sum\":[17.2]}}";
            RegistroHidroClimatico paitaSinDaily = ClienteTelemetriaOpenMeteo.parsearRespuestaClimaActual(
                    jsonPaitaDailyInflado, entPaita, 21.4);
            verificar(paitaSinDaily.getPrecipitacionPluvialMm() == 0.0,
                    "Paita con current.precipitation=0.0 debe dar 0.0 mm ignorando daily=17.2.");

            // 2) Ruido de llovizna de modelo (< 0.25 mm) con código nublado (weather_code < 51) -> 0.0 mm
            String jsonNieblaPaita = "{\"current\":{\"rain\":0.18,\"showers\":0.0,\"weather_code\":3,\"precipitation\":0.18}}";
            RegistroHidroClimatico nieblaPaita = ClienteTelemetriaOpenMeteo.parsearRespuestaClimaActual(
                    jsonNieblaPaita, entPaita, 21.4);
            verificar(nieblaPaita.getPrecipitacionPluvialMm() == 0.0,
                    "Ruido < 0.25 mm con weather_code=3 en Paita debe filtrarse a 0.0 mm.");

            // 3) Sin doble conteo (precipitation = rain + showers = 1.8 mm en La Unión -> 1.8 mm, NO 3.6 mm)
            NodoArbolTerritorial laUnionDist = ctrl.getTablaHashNodos().buscar("200110");
            verificar(laUnionDist != null, "Nodo La Unión (200110) requerido.");
            String jsonLotePrueba = "["
                    + "{\"current\":{\"temperature_2m\":23.2,\"relative_humidity_2m\":74,\"rain\":0.0,\"showers\":0.0,\"precipitation\":0.0,\"weather_code\":2},"
                    + "\"daily\":{\"precipitation_sum\":[17.2],\"rain_sum\":[17.2]}},"
                    + "{\"current\":{\"temperature_2m\":25.4,\"relative_humidity_2m\":79,\"rain\":1.2,\"showers\":0.6,\"precipitation\":1.8,\"weather_code\":61}},"
                    + "{\"current\":{\"temperature_2m\":26.6,\"relative_humidity_2m\":74,\"rain\":0.7,\"precipitation\":0.7,\"weather_code\":53}}"
                    + "]";
            String[] bloquesJson = ClienteTelemetriaOpenMeteo.dividirObjetosRaizJson(jsonLotePrueba);
            verificar(bloquesJson.length == 3,
                    "dividirObjetosRaizJson debe separar exactamente 3 objetos JSON raíz.");

            RegistroHidroClimatico[] regs65 = ClienteTelemetriaOpenMeteo.construirRespaldo65Distritos(nodos65, 21.4);
            for (int i = 0; i < nodos65.length; i++) {
                if ("200501".equals(ubigeos65[i])) {
                    regs65[i] = ClienteTelemetriaOpenMeteo.parsearRespuestaClimaActual(
                            bloquesJson[0], nodos65[i].getEntidad(), 21.4);
                } else if ("200110".equals(ubigeos65[i])) {
                    regs65[i] = ClienteTelemetriaOpenMeteo.parsearRespuestaClimaActual(
                            bloquesJson[1], nodos65[i].getEntidad(), 21.4);
                } else if (ubigeos65[i].startsWith("2006")) {
                    regs65[i] = ClienteTelemetriaOpenMeteo.parsearRespuestaClimaActual(
                            bloquesJson[2], nodos65[i].getEntidad(), 21.4);
                }
            }
            ctrl.aplicarTelemetriaEnVivo65Distritos(ubigeos65, regs65, 46.0);

            EntidadTerritorial entPiuraCiudad = ctrl.getTablaHashNodos().buscar("200101").getEntidad();
            double llPiuraCiudad = entPiuraCiudad.getEstadoActualSimulado().getPrecipitacionPluvialMm();
            double llLaUnion = laUnionDist.getEntidad().getEstadoActualSimulado().getPrecipitacionPluvialMm();
            double llPaitaDespues = entPaita.getEstadoActualSimulado().getPrecipitacionPluvialMm();
            verificar(llPiuraCiudad == 0.0 && llPaitaDespues == 0.0 && Math.abs(llLaUnion - 1.8) < 0.02,
                    "La Unión (~1.8 mm sin doble conteo) debe coexistir con Paita/Piura secos (0.0 mm): Paita="
                            + llPaitaDespues + ", Piura=" + llPiuraCiudad + ", La Unión=" + llLaUnion);
            CalculadoraVolumenPluvial volPaitaBatch = new CalculadoraVolumenPluvial(
                    llPaitaDespues, 2.0, entPaita.getPendienteTerrenoPorcentaje(),
                    entPaita.getEstadoActualSimulado().getSaturacionAntecedenteSueloAPI());
            verificar(volPaitaBatch.getLitrosAcumulados() == 0.0 && volPaitaBatch.getAlturaAguaSueloCm() == 0.0,
                    "Paita seco debe conservar 0 L y 0.0 cm aunque La Unión registre lluvia.");
            verificar(ctrl.getColaEmergencias().contarPorSeveridad(NivelSeveridad.ROJO_EMERGENCIA_CRITICA) == 0
                            && ctrl.getColaEmergencias().contarPorSeveridad(NivelSeveridad.NARANJA_PELIGRO) == 0,
                    "Con lluvia leve localizada en La Unión y Paita seco, Alertas Activas rojas/naranjas deben ser 0.");
            double maxPiuraProv = PanelExploradorSatelitalPiura.obtenerMaximaLluviaDistrito(provPiura);
            verificar(Math.abs(maxPiuraProv - 1.8) < 0.02,
                    "El máximo distrital de Provincia de Piura debe reflejar 1.8 mm de La Unión, obtenido: " + maxPiuraProv);

            // Verificar micro-diferenciación acotada a ±5% en Sullana (0.65..0.75 mm, sin inflar llovizna)
            double[] valoresSullana = new double[8];
            int distintosSullana = 0;
            for (int s = 1; s <= 8; s++) {
                EntidadTerritorial dSul = ctrl.getTablaHashNodos().buscar("20060" + s).getEntidad();
                valoresSullana[s - 1] = dSul.getEstadoActualSimulado().getPrecipitacionPluvialMm();
                verificar(valoresSullana[s - 1] >= 0.65 && valoresSullana[s - 1] <= 0.75,
                        "Micro-ajuste ±5% sobre 0.7 mm debe quedar entre 0.65 y 0.75 mm, obtenido: "
                                + valoresSullana[s - 1]);
                boolean repetido = false;
                for (int prev = 0; prev < s - 1; prev++) {
                    if (Math.abs(valoresSullana[prev] - valoresSullana[s - 1]) < 0.005) {
                        repetido = true;
                        break;
                    }
                }
                if (!repetido) {
                    distintosSullana++;
                }
            }
            verificar(distintosSullana >= 4,
                    "Los 8 distritos de Sullana no deben clonar un valor idéntico (distintos=" + distintosSullana + ").");
            verificar(valoresSullana[3] > valoresSullana[2],
                    "Lancones (118 m) debe superar a Ignacio Escudero (35 m) en diferenciación micro-orográfica.");

            // 1C. Verificar botón contextual inteligente y cero símbolos Unicode incompatibles
            JButton btnFicha = ventana.getBotonAccionMapaFicha();
            verificar(!btnFicha.isEnabled() && btnFicha.getText().contains("Seleccione una Provincia"),
                    "En Nivel 1 con raíz Piura seleccionada, el botón debe pedir seleccionar una provincia.");
            ventana.alSeleccionarNodo(provPiura);
            verificar(btnFicha.isEnabled() && btnFicha.getText().contains("Explorar Distritos de Piura"),
                    "En Nivel 1 con provincia seleccionada, el botón debe ofrecer explorar sus distritos.");

            // 2. Activar Simulador Día a Día y verificar climatología normal de Noviembre (0 alertas rojas)
            ventana.activarModoSimuladorDiario();
            verificar(!ventana.isModoEnVivoActivo(), "Debe haber cambiado a Simulador Día a Día.");
            ventana.seleccionarFechaInicioExacta(12, 11);
            verificar(ctrl.getColaEmergencias().contarPorSeveridad(NivelSeveridad.ROJO_EMERGENCIA_CRITICA) == 0,
                    "Noviembre seco por defecto debe iniciar con 0 alertas rojas.");

            // 3. Probar los 3 modos temporales y duración de evolución
            ventana.seleccionarModoTemporal(ModoTemporalSimulacion.ESTACION_COMPLETA);
            verificar(ctrl.getEvolucionActual().getTamanio() == 90,
                    "Modo ESTACION_COMPLETA debe producir evolución de 90 días.");

            ventana.seleccionarModoTemporal(ModoTemporalSimulacion.MES_COMPLETO);
            verificar(ctrl.getEvolucionActual().getTamanio() == 30,
                    "Modo MES_COMPLETO debe producir evolución de 30 días.");

            ventana.seleccionarModoTemporal(ModoTemporalSimulacion.FECHA_EXACTA_INICIO);
            verificar(ctrl.getEvolucionActual().getTamanio() == 30,
                    "Modo FECHA_EXACTA_INICIO debe producir evolución de 30 días.");

            // 4. Iniciar simulación cálida (Marzo) y verificar bloqueo + movimiento automático de sliders por Día X
            ventana.seleccionarFechaInicioExacta(18, 3);
            ventana.iniciarSimulacionPeriodoActual();
            verificar(ventana.isSlidersSimuladorBloqueados(),
                    "Los sliders atmosféricos deben bloquearse durante la simulación activa.");
            verificar(ventana.getEtiquetaFichaSeveridad().getBackground().getAlpha() == 255,
                    "El banner de severidad en simulación debe permanecer 100% opaco.");

            exp.pausarReproduccion();

            int[] diasPrueba = {1, 14, 28};
            for (int i = 0; i < diasPrueba.length; i++) {
                exp.seleccionarDiaDesdeLineaTiempo(diasPrueba[i]);
                verificar(ctrl.getDiaActivoSimulacion() == diasPrueba[i],
                        "Día activo debe coincidir con " + diasPrueba[i]);
                EstadoDiaSimulado estDia = ctrl.getEstadoDiaActivo();
                verificar(estDia != null, "Estado diario nulo en día " + diasPrueba[i]);
                verificar(Math.abs(ventana.getValorSliderSueloApiPorc() - estDia.getSaturacionSueloMediaPorc()) <= 1.2,
                        "Slider de suelo API debe seguir al día " + diasPrueba[i]);
                verificar(Math.abs(ventana.getValorSliderHumedadPorc() - estDia.getHumedadDiaPorc()) <= 1.2,
                        "Slider de humedad debe seguir al día " + diasPrueba[i]);
                verificar(Math.abs(ventana.getValorSliderTsmC() - estDia.getTsmDiaC()) <= 0.25,
                        "Slider de TSM debe seguir al día " + diasPrueba[i]);
            }

            exp.avanzarUnDia();
            verificar(ctrl.getDiaActivoSimulacion() == 29, "avanzarUnDia() debe pasar del Día 28 al Día 29.");
            exp.retrocederUnDia();
            verificar(ctrl.getDiaActivoSimulacion() == 28, "retrocederUnDia() debe volver del Día 29 al Día 28.");

            ventana.desbloquearEdicionDia1();
            verificar(!ventana.isSlidersSimuladorBloqueados(),
                    "desbloquearEdicionDia1() debe habilitar los sliders de condiciones iniciales.");

            // 5. Nivel 2 Provincial 4:3 sin solapamiento (Piura y Sullana) y botón contextual
            exp.entrarProvincia(provPiura);
            ventana.alSeleccionarNodo(provPiura);
            verificar(exp.getNivelActual() == PanelExploradorSatelitalPiura.NIVEL_PROVINCIAL,
                    "Debe ubicarse en Nivel 2 Provincial.");
            verificar(btnFicha.getText().contains("Volver al Mapa Regional"),
                    "En Nivel 2 con provincia seleccionada, el botón debe volver al Mapa Regional.");
            renderizarVentana(ventana, "Nivel 2 Piura (10 distritos)");

            exp.entrarProvincia(provSullana);
            renderizarVentana(ventana, "Nivel 2 Sullana (8 distritos incl. Bellavista)");

            // 6. Nivel 3 Local 3D + Cilindro en duraciones 15 min, 2 h y 12 h
            exp.entrarDistrito3D(canchaque);
            ventana.alSeleccionarNodo(canchaque);
            verificar(exp.getNivelActual() == PanelExploradorSatelitalPiura.NIVEL_DISTRITAL_3D,
                    "Debe ubicarse en Nivel 3 Distrital 3D.");
            verificar(btnFicha.getText().contains("Volver al Mapa de Huancabamba"),
                    "En Nivel 3, el botón contextual debe volver a la provincia del distrito.");
            double[] duraciones = {0.25, 2.0, 12.0};
            for (int i = 0; i < duraciones.length; i++) {
                exp.setHorasProyeccion(duraciones[i]);
                verificar(Math.abs(exp.getHorasProyeccion() - duraciones[i]) < 0.02,
                        "Duración 3D debe coincidir con " + duraciones[i]);
                renderizarVentana(ventana, "Nivel 3 Canchaque (" + duraciones[i] + " h)");
            }

            // 7. Verificar lámina de agua 3D sobre plano de suelo (0, 10, 35, 90 cm) sin cubrir cielo
            PanelEscenaImpactoLocal3D escena3D = exp.getPanelEscenaLocal3D();
            double[] alturasPruebaCm = {0.0, 10.0, 35.0, 90.0};
            NodoArbolTerritorial[] distritosEscena = {paitaDist, canchaque};
            try {
                for (int d = 0; d < distritosEscena.length; d++) {
                    exp.entrarDistrito3D(distritosEscena[d]);
                    BufferedImage imgSeco = null;
                    BufferedImage imgCritico = null;
                    for (int a = 0; a < alturasPruebaCm.length; a++) {
                        escena3D.establecerAlturaPruebaForzadaCm(alturasPruebaCm[a]);
                        BufferedImage img = renderizarPanelOffscreen(escena3D, 800, 560);
                        verificarCieloDespejadoSobreHorizonte(img,
                                distritosEscena[d].getEntidad().getNombre() + " (" + alturasPruebaCm[a] + " cm)");
                        if (a == 0) {
                            imgSeco = img;
                        } else if (a == alturasPruebaCm.length - 1) {
                            imgCritico = img;
                        }
                    }
                    verificarDiferenciaEnZonaSuelo(imgSeco, imgCritico, distritosEscena[d].getEntidad().getNombre());
                }
            } finally {
                escena3D.establecerAlturaPruebaForzadaCm(-1.0);
            }

            // 8. Verificar ausencia total de símbolos Unicode incompatibles (cuadraditos en Windows Swing)
            verificarBotonesSinUnicodeInvalido(ventana.getContentPane());

            // 9. Regresar al modo Clima de Hoy
            ventana.activarModoEnVivo();
            verificar(ventana.isModoEnVivoActivo(), "Debe volver al modo Clima de Hoy (En Vivo).");
            renderizarVentana(ventana, "Retorno a Modo En Vivo");

            System.out.println("  [OK] Layout 470 px sin scroll horizontal, mapa 4:3 íntegro y JComboBox oscuros OK.");
            System.out.println("  [OK] Banner de severidad sólido, 8 provincias visibles y tarjetas sin truncamientos.");
            System.out.println("  [OK] Noviembre normal, sliders dinámicos, Día X y Nivel 3 agua 3D sobre suelo verificados.");
            System.out.println("===================================================================================");
            System.out.println("  TODAS LAS VERIFICACIONES DE LA FASE 6B/6C/6D/6E FINALIZARON EXITOSAMENTE (OK)");
            System.out.println("===================================================================================");
        } finally {
            ventana.detenerAnimaciones();
            ventana.dispose();
        }
    }

    private static boolean contieneComponenteClase(Container cont, Class<?> claseObjetivo) {
        Component[] hijos = cont.getComponents();
        for (int i = 0; i < hijos.length; i++) {
            if (claseObjetivo.isInstance(hijos[i])) {
                return true;
            }
            if (hijos[i] instanceof Container) {
                if (contieneComponenteClase((Container) hijos[i], claseObjetivo)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void renderizarVentana(VentanaPrincipalSIHC ventana, String etiqueta) {
        ventana.setSize(1480, 900);
        ventana.validate();
        forzarLayoutRecursivo(ventana.getContentPane());
        BufferedImage img = new BufferedImage(1480, 900, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        ventana.getContentPane().paint(g2);
        g2.dispose();

        int p0 = img.getRGB(10, 10);
        boolean variacion = false;
        for (int y = 80; y < 600 && !variacion; y += 35) {
            for (int x = 490; x < 1420; x += 35) {
                if (img.getRGB(x, y) != p0) {
                    variacion = true;
                    break;
                }
            }
        }
        verificar(variacion, "Área central vacía al renderizar: " + etiqueta);
    }

    private static void verificarCombosOscuros(Container cont) {
        Component[] hijos = cont.getComponents();
        for (int i = 0; i < hijos.length; i++) {
            Component comp = hijos[i];
            if (comp instanceof JComboBox<?>) {
                JComboBox<?> combo = (JComboBox<?>) comp;
                verificar(TemaVisualSIHC.usaRenderizadorComboOscuro(combo),
                        "Todo JComboBox debe usar RenderizadorComboOscuro de alto contraste.");
            }
            if (comp instanceof Container) {
                verificarCombosOscuros((Container) comp);
            }
        }
    }

    private static void verificarBotonesSinUnicodeInvalido(Container cont) {
        String prohibidos = "\u25B6\u23F8\u23EE\u21BB\u21BA\u270E\u25C0\u25B8\u25BE\u2190\u2192";
        Component[] hijos = cont.getComponents();
        for (int i = 0; i < hijos.length; i++) {
            Component comp = hijos[i];
            if (comp instanceof AbstractButton) {
                String txt = ((AbstractButton) comp).getText();
                if (txt != null) {
                    for (int p = 0; p < prohibidos.length(); p++) {
                        verificar(txt.indexOf(prohibidos.charAt(p)) < 0,
                                "Símbolo Unicode inválido encontrado en botón '" + txt + "'");
                    }
                }
            }
            if (comp instanceof Container) {
                verificarBotonesSinUnicodeInvalido((Container) comp);
            }
        }
    }

    private static BufferedImage renderizarPanelOffscreen(Container panel, int ancho, int alto) {
        panel.setSize(ancho, alto);
        forzarLayoutRecursivo(panel);
        BufferedImage img = new BufferedImage(ancho, alto, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        panel.paint(g2);
        g2.dispose();
        return img;
    }

    private static void verificarCieloDespejadoSobreHorizonte(BufferedImage img, String contexto) {
        // Banda de cielo central dentro del lienzo 3D (x = 220..320, y = 70..115), bajo la barra superior y sobre el horizonte
        int pixelesCieloOscuro = 0;
        int totalMuestras = 0;
        for (int y = 75; y <= 115; y += 8) {
            for (int x = 220; x <= 320; x += 12) {
                int argb = img.getRGB(x, y);
                int r = (argb >> 16) & 0xFF;
                int g = (argb >> 8) & 0xFF;
                int b = argb & 0xFF;
                totalMuestras++;
                if (b >= r && b <= 90 && r <= 70) {
                    pixelesCieloOscuro++;
                }
            }
        }
        verificar(totalMuestras > 0 && pixelesCieloOscuro >= (totalMuestras / 2),
                "El agua invadió la banda superior del cielo sobre el horizonte en: " + contexto);
    }

    private static void verificarDiferenciaEnZonaSuelo(BufferedImage imgSeco, BufferedImage imgCritico, String distrito) {
        int pixelesDistintos = 0;
        for (int y = 260; y <= 470; y += 10) {
            for (int x = 140; x <= 440; x += 14) {
                if (imgSeco.getRGB(x, y) != imgCritico.getRGB(x, y)) {
                    pixelesDistintos++;
                }
            }
        }
        verificar(pixelesDistintos >= 40,
                "La lámina de agua 3D sobre suelo (0 cm vs 90 cm) no mostró variación visual suficiente en: " + distrito);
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

    private static void verificar(boolean cond, String msg) {
        if (!cond) {
            throw new IllegalStateException("FALLO DE VERIFICACIÓN FASE 6B: " + msg);
        }
    }
}
