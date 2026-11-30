package pe.unp.sihcpiura;

import java.awt.Polygon;
import java.awt.image.BufferedImage;

import pe.unp.sihcpiura.datos.CartografiaSatelitalPiura;
import pe.unp.sihcpiura.datos.CatalogoEscenariosReales;
import pe.unp.sihcpiura.datos.ClienteTelemetriaOpenMeteo;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.EscenarioSimulacion;
import pe.unp.sihcpiura.modelo.EstacionAnual;
import pe.unp.sihcpiura.modelo.NivelSeveridad;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;
import pe.unp.sihcpiura.modelo.TipoFenomenoAlerta;
import pe.unp.sihcpiura.motor.CalculadoraVolumenPluvial;
import pe.unp.sihcpiura.motor.ControladorSimulacionPiura;
import pe.unp.sihcpiura.motor.ParametrosSimulacion;

/**
 * Verificación integral de la Fase 5A (Cartografía Satelital Esri + Polígonos INEI,
 * Calibración Real Open-Meteo vs. Simulador SENAMHI y Calculadora Volumétrica de 4 Escalas).
 *
 * @author RJp
 */
public class PruebaFase5ACartografiaYCalibracion {

    /**
     * Punto de entrada de la verificación Fase 5A.
     *
     * @param args argumentos de línea de comandos (no utilizados).
     */
    public static void main(String[] args) {
        System.out.println("===================================================================================");
        System.out.println("  SIHC-PIURA | VERIFICACIÓN FASE 5A: CARTOGRAFÍA SATELITAL, CALIBRACIÓN Y VOLUMEN");
        System.out.println("===================================================================================");

        // 1. Verificar carga real de Cartografía INEI + Imágenes Satelitales Esri
        CartografiaSatelitalPiura carto = new CartografiaSatelitalPiura();
        verificar(carto.contarPoligonosPorNivel("REGION") == 1, "Debe cargarse 1 polígono de Región.");
        verificar(carto.contarPoligonosPorNivel("PROVINCIA") == 8, "Deben cargarse 8 polígonos de Provincias.");
        verificar(carto.contarPoligonosPorNivel("DISTRITO") == 65, "Deben cargarse 65 polígonos de Distritos.");
        verificar(carto.contarPoligonosCargados() == 74, "Deben cargarse 74 polígonos en total.");
        verificar(carto.contarImagenesCargadas() == 9, "Deben cargarse 9 mapas satelitales PNG (1 Región + 8 Provincias).");

        BufferedImage imgRegion = carto.obtenerImagenMapa("200000");
        verificar(imgRegion != null && imgRegion.getWidth() == 1000 && imgRegion.getHeight() == 750,
                "Imagen satelital regional debe medir 1000x750 px (4:3).");
        for (int p = 1; p <= 8; p++) {
            String ubProv = "200" + p + "00";
            BufferedImage imgProv = carto.obtenerImagenMapa(ubProv);
            verificar(imgProv != null && imgProv.getWidth() == 1000 && imgProv.getHeight() == 750,
                    "Imagen provincial " + ubProv + " debe medir 1000x750 px (4:3).");
        }

        // Verificar proyección + hit-testing real sobre Paita, Piura y Canchaque
        ControladorSimulacionPiura ctrl = new ControladorSimulacionPiura();
        ctrl.inicializarSistemaCompleto();

        CartografiaSatelitalPiura.LimitesGeograficos limReg = carto.obtenerLimitesMapa("200000");
        String[] ubigeosPrueba = {"200501", "200101", "200302"};
        for (int i = 0; i < ubigeosPrueba.length; i++) {
            String ub = ubigeosPrueba[i];
            EntidadTerritorial ent = ctrl.getTablaHashNodos().buscar(ub).getEntidad();
            CartografiaSatelitalPiura.PoligonoTerritorial pol = carto.obtenerPoligono(ub);
            verificar(pol != null, "Falta polígono INEI para UBIGEO " + ub);
            Polygon[] polys = CartografiaSatelitalPiura.construirPoligonosPantalla(pol, limReg, 1000, 750);
            int[] px = CartografiaSatelitalPiura.latLonAPixel(
                    pol.obtenerLatCentroide(), pol.obtenerLonCentroide(),
                    limReg.getMinLat(), limReg.getMaxLat(),
                    limReg.getMinLon(), limReg.getMaxLon(), 1000, 750);
            verificar(CartografiaSatelitalPiura.contienePunto(polys, px[0], px[1]),
                    "El centroide de " + ent.getNombre() + " debe caer dentro de su polígono INEI real.");
        }
        System.out.println("\n[1] Cartografía Satelital Esri + Polígonos INEI:");
        System.out.println("  - Polígonos cargados: 74 (1 Región, 8 Provincias, 65 Distritos)");
        System.out.println("  - Imágenes PNG satelital+relieve 4:3: 9 (1000x750 px regional y 8 provinciales)");
        System.out.println("  - Hit-testing exacto validado en Paita, Piura y Canchaque.");

        // 2. Verificar Modo Telemetría en Vivo (0.0 mm real en Paita noviembre)
        String jsonPaitaSeco = "{"
                + "\"current\":{\"temperature_2m\":22.8,\"relative_humidity_2m\":74,"
                + "\"precipitation\":0.0,\"surface_pressure\":1012.8,"
                + "\"wind_speed_10m\":14.4,\"wind_direction_10m\":195,\"cape\":180.0}"
                + "}";
        EntidadTerritorial paita = ctrl.getTablaHashNodos().buscar("200501").getEntidad();
        RegistroHidroClimatico regVivo = ClienteTelemetriaOpenMeteo.parsearRespuestaClimaActual(
                jsonPaitaSeco, paita, 20.6);
        ParametrosSimulacion paramsVivo = ParametrosSimulacion.paraTiempoRealEnVivo("Paita", regVivo, 58.0);
        EscenarioSimulacion resVivo = ctrl.ejecutarSimulacion(paramsVivo);

        verificar(paita.getEstadoActualSimulado().getPrecipitacionPluvialMm() == 0.0,
                "Con telemetría Open-Meteo 0.0 mm, Paita debe reportar exactamente 0.0 mm.");
        verificar(paita.getAlertaActiva().getSeveridad() == NivelSeveridad.VERDE_NORMAL,
                "Con 0.0 mm en vivo, Paita debe estar en VERDE_NORMAL.");
        verificar(paita.getAlertaActiva().getFenomeno() == TipoFenomenoAlerta.NORMAL_SIN_RIESGO,
                "Con 0.0 mm en vivo, Paita debe estar en NORMAL_SIN_RIESGO.");
        verificar(resVivo.getTotalAlertasRojasActivas() == 0,
                "Con clima seco en vivo (0.0 mm), deben existir 0 alertas rojas.");

        CalculadoraVolumenPluvial calcSeco = new CalculadoraVolumenPluvial(
                paita.getEstadoActualSimulado().getPrecipitacionPluvialMm(),
                24.0, paita.getPendienteTerrenoPorcentaje(),
                paita.getEstadoActualSimulado().getSaturacionAntecedenteSueloAPI());
        verificar(calcSeco.getAlturaAguaSueloCm() == 0.0 && calcSeco.getLitrosAcumulados() == 0.0,
                "Con 0.0 mm, la altura de agua en calle y volumen deben ser 0.0.");

        // 3. Verificar Modo Simulador en Noviembre Normal y Verano Normal (0 alertas rojas)
        EscenarioSimulacion[] presets = CatalogoEscenariosReales.obtenerEscenariosPredefinidos();
        ParametrosSimulacion normalNov = ParametrosSimulacion.desdeEscenarioPorMes(presets[0], 11, 55.0);
        EscenarioSimulacion resNov = ctrl.ejecutarSimulacion(normalNov);
        double lluviaPaitaNov = paita.getEstadoActualSimulado().getPrecipitacionPluvialMm();
        verificar(lluviaPaitaNov < 1.5, "En noviembre normal, Paita debe tener < 1.5 mm/día, obtenido: " + lluviaPaitaNov);
        verificar(paita.getAlertaActiva().getSeveridad() == NivelSeveridad.VERDE_NORMAL,
                "En noviembre normal, Paita debe ser VERDE_NORMAL.");
        verificar(resNov.getTotalAlertasRojasActivas() == 0,
                "En noviembre normal, debe haber 0 alertas rojas.");

        ParametrosSimulacion normalVerano = ParametrosSimulacion.desdeEscenarioPorMes(presets[0], 2, 60.0);
        EscenarioSimulacion resVerano = ctrl.ejecutarSimulacion(normalVerano);
        verificar(resVerano.getTotalAlertasRojasActivas() == 0,
                "En verano normal, debe haber 0 alertas rojas en toda la región.");

        System.out.println("\n[2] Calibración Realista (En Vivo 0.0 mm + Noviembre/Verano Normal):");
        System.out.println("  - En vivo Paita (0.0 mm): lluvia=" + paita.getEstadoActualSimulado().getPrecipitacionPluvialMm()
                + " mm, severidad=" + paita.getAlertaActiva().getSeveridad().getEtiqueta()
                + ", aguaCalle=" + calcSeco.getAlturaAguaSueloCm() + " cm, rojas=" + resVivo.getTotalAlertasRojasActivas());
        System.out.println("  - Simulador Noviembre Normal: Paita=" + redondear(lluviaPaitaNov)
                + " mm/día, rojas=" + resNov.getTotalAlertasRojasActivas());
        System.out.println("  - Simulador Verano Normal: LluviaProm=" + redondear(resVerano.getPrecipitacionPromedioRegionalMm())
                + " mm/día, rojas=" + resVerano.getTotalAlertasRojasActivas());

        // 4. Verificar Escenario Extremo Niño Costero 2017 y cero duplicación en protocolo COER
        ParametrosSimulacion params2017 = ParametrosSimulacion.desdeEscenarioPorMes(presets[2], 3, 82.0);
        EscenarioSimulacion res2017 = ctrl.ejecutarSimulacion(params2017);
        EntidadTerritorial canch = ctrl.getTablaHashNodos().buscar("200302").getEntidad();
        EntidadTerritorial chul = ctrl.getTablaHashNodos().buscar("200401").getEntidad();
        verificar(canch.getAlertaActiva().getSeveridad() == NivelSeveridad.ROJO_EMERGENCIA_CRITICA,
                "Canchaque debe ser ROJO en Niño Costero 2017.");
        verificar(chul.getAlertaActiva().getSeveridad() == NivelSeveridad.ROJO_EMERGENCIA_CRITICA,
                "Chulucanas debe ser ROJO en Niño Costero 2017.");
        double rainCanch = canch.getEstadoActualSimulado().getPrecipitacionPluvialMm();
        verificar(rainCanch >= 80.0 && rainCanch <= 250.0,
                "Lluvia diaria realista de Canchaque en 2017 (80..250 mm/día), obtenida: " + rainCanch);

        String protRegion = ctrl.getArbolTerritorial().getRaiz().getEntidad().getAlertaActiva().getProtocoloRecomendadoCOER();
        verificar(!protRegion.contains("Consolidado territorial desde"),
                "El protocolo consolidado no debe repetir el prefijo 'Consolidado territorial desde': " + protRegion);

        System.out.println("\n[3] Calibración Extrema Niño Costero 2017 (Marzo):");
        System.out.println("  - Canchaque: " + redondear(rainCanch) + " mm/día (mensual="
                + redondear(canch.getEstadoActualSimulado().getPrecipitacionMensualAcumuladaMm()) + " mm)");
        System.out.println("  - Chulucanas: " + redondear(chul.getEstadoActualSimulado().getPrecipitacionPluvialMm())
                + " mm/día | Rojas totales=" + res2017.getTotalAlertasRojasActivas());
        System.out.println("  - Protocolo raíz limpio: " + protRegion);

        // 5. Verificar CalculadoraVolumenPluvial en las 4 escalas (1,000 -> 10,000 -> 100,000 -> 1,000,000 L)
        CalculadoraVolumenPluvial t1 = new CalculadoraVolumenPluvial(3.5, 1.0, 2.0, 20.0);
        CalculadoraVolumenPluvial t2 = new CalculadoraVolumenPluvial(12.0, 6.0, 2.0, 45.0);
        CalculadoraVolumenPluvial t3 = new CalculadoraVolumenPluvial(45.0, 12.0, 2.0, 65.0);
        CalculadoraVolumenPluvial t4 = new CalculadoraVolumenPluvial(180.0, 12.0, 2.0, 85.0);

        verificar(t1.getCapacidadTopeLitros() == 1000.0 && t1.getNivelEscala() == 1, "Debe ser Tier 1 (1,000 L).");
        verificar(t2.getCapacidadTopeLitros() == 10000.0 && t2.getNivelEscala() == 2, "Debe ser Tier 2 (10,000 L).");
        verificar(t3.getCapacidadTopeLitros() == 100000.0 && t3.getNivelEscala() == 3, "Debe ser Tier 3 (100,000 L).");
        verificar(t4.getCapacidadTopeLitros() == 1000000.0 && t4.getNivelEscala() == 4, "Debe ser Tier 4 (1,000,000 L).");

        System.out.println("\n[4] Calculadora Volumétrica de 4 Escalas:");
        imprimirVolumen(t1);
        imprimirVolumen(t2);
        imprimirVolumen(t3);
        imprimirVolumen(t4);

        System.out.println("\n===================================================================================");
        System.out.println("  TODAS LAS VERIFICACIONES DE LA FASE 5A FINALIZARON EXITOSAMENTE (OK)");
        System.out.println("===================================================================================");
    }

    private static void imprimirVolumen(CalculadoraVolumenPluvial c) {
        System.out.println("  - Nivel " + c.getNivelEscala() + " (" + c.getNombreTanqueNivel() + "): "
                + redondear(c.getLitrosAcumulados()) + " L (" + redondear(c.getAlturaAguaSueloCm()) + " cm calle) -> "
                + redondear(c.getEquivalenciaUnidades()) + " " + c.getEtiquetaUnidadAnalogia()
                + " [" + redondear(c.getPorcentajeLlenadoCilindro()) + "%]");
    }

    private static void verificar(boolean cond, String msg) {
        if (!cond) {
            throw new IllegalStateException("FALLO DE VERIFICACIÓN FASE 5A: " + msg);
        }
    }

    private static double redondear(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
