package pe.unp.sihcpiura;

import pe.unp.sihcpiura.estructuras.ArbolJerarquicoPiura;
import pe.unp.sihcpiura.estructuras.ColaPrioridadEmergencias;
import pe.unp.sihcpiura.estructuras.ListaSerieClimatica;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.estructuras.PilaEscenariosSimulados;
import pe.unp.sihcpiura.estructuras.TablaHashNodos;
import pe.unp.sihcpiura.estructuras.VisitanteNodoTerritorial;
import pe.unp.sihcpiura.modelo.AlertaEmergencia;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.EscenarioSimulacion;
import pe.unp.sihcpiura.modelo.EstacionAnual;
import pe.unp.sihcpiura.modelo.EstadisticaClimaticaNodo;
import pe.unp.sihcpiura.modelo.NivelJerarquia;
import pe.unp.sihcpiura.modelo.NivelSeveridad;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;
import pe.unp.sihcpiura.modelo.TipoFenomenoAlerta;
import pe.unp.sihcpiura.modelo.ZonaGeografica;

/**
 * Banco de pruebas y verificación de la Fase 1 del proyecto SIHC-PIURA:
 * valida el modelo hidro-climático de 10 variables y las 5 estructuras de datos
 * enlazadas implementadas desde cero con punteros propios.
 *
 * @author RJp
 */
public class PruebaFase1Nucleo {

    /**
     * Punto de entrada para la verificación integral del núcleo de la Fase 1.
     *
     * @param args argumentos de línea de comandos (no utilizados).
     */
    public static void main(String[] args) {
        System.out.println("=========================================================================");
        System.out.println("  SIHC-PIURA | VERIFICACIÓN FASE 1: NÚCLEO DE ESTRUCTURAS Y DOMINIO");
        System.out.println("=========================================================================");

        // 1. Inicializar estructuras personalizadas desde cero
        EntidadTerritorial regionPiura = new EntidadTerritorial(
                "200000", "Región Piura", NivelJerarquia.REGION,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Sistema Hidrográfico Piura-Chira-Huancabamba",
                -5.1945, -80.6328, 29.0, 1.5, 0.50, 0, true, true
        );
        ArbolJerarquicoPiura arbol = new ArbolJerarquicoPiura(regionPiura);
        TablaHashNodos tablaHash = new TablaHashNodos();
        ColaPrioridadEmergencias colaEmergencias = new ColaPrioridadEmergencias();
        PilaEscenariosSimulados pilaEscenarios = new PilaEscenariosSimulados();

        // 2. Insertar 3 provincias de prueba y 5 distritos de prueba
        EntidadTerritorial provPiura = new EntidadTerritorial(
                "200100", "Piura", NivelJerarquia.PROVINCIA,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Piura",
                -5.1945, -80.6328, 29.0, 1.2, 0.35, 0, false, true
        );
        EntidadTerritorial provPaita = new EntidadTerritorial(
                "200500", "Paita", NivelJerarquia.PROVINCIA,
                ZonaGeografica.LITORAL_COSTERO, "Intercuenca Litoral Paita",
                -5.0892, -81.1144, 3.0, 2.0, 0.90, 0, true, true
        );
        EntidadTerritorial provMorropon = new EntidadTerritorial(
                "200400", "Morropón", NivelJerarquia.PROVINCIA,
                ZonaGeografica.PIEDEMONTE_VALLE_ALTO, "Cuenca Alto Piura",
                -5.0956, -80.1625, 92.0, 8.5, 0.20, 0, true, false
        );

        NodoArbolTerritorial nodoProvPiura = arbol.insertarProvincia(provPiura);
        NodoArbolTerritorial nodoProvPaita = arbol.insertarProvincia(provPaita);
        NodoArbolTerritorial nodoProvMorropon = arbol.insertarProvincia(provMorropon);

        EntidadTerritorial distPiura = new EntidadTerritorial(
                "200101", "Piura", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Piura",
                -5.1945, -80.6328, 29.0, 0.8, 0.30, 168500, false, true
        );
        EntidadTerritorial distCatacaos = new EntidadTerritorial(
                "200105", "Catacaos", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Piura",
                -5.2667, -80.6833, 23.0, 0.6, 0.35, 78200, false, true
        );
        EntidadTerritorial distPaita = new EntidadTerritorial(
                "200501", "Paita", NivelJerarquia.DISTRITO,
                ZonaGeografica.LITORAL_COSTERO, "Intercuenca Litoral Paita",
                -5.0892, -81.1144, 3.0, 3.5, 0.92, 92400, true, true
        );
        EntidadTerritorial distChulucanas = new EntidadTerritorial(
                "200401", "Chulucanas", NivelJerarquia.DISTRITO,
                ZonaGeografica.PIEDEMONTE_VALLE_ALTO, "Cuenca Alto Piura",
                -5.0925, -80.1625, 92.0, 4.2, 0.22, 85300, true, false
        );
        EntidadTerritorial distCanchaque = new EntidadTerritorial(
                "200403", "Canchaque", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Subcuenca Serrán - Alto Piura",
                -5.3758, -79.6056, 1198.0, 28.5, 0.08, 8900, true, false
        );

        NodoArbolTerritorial nodoDistPiura = arbol.insertarDistrito("200100", distPiura);
        NodoArbolTerritorial nodoDistCatacaos = arbol.insertarDistrito("Piura", distCatacaos);
        NodoArbolTerritorial nodoDistPaita = arbol.insertarDistrito("200500", distPaita);
        NodoArbolTerritorial nodoDistChulucanas = arbol.insertarDistrito("Morropón", distChulucanas);
        NodoArbolTerritorial nodoDistCanchaque = arbol.insertarDistrito("200400", distCanchaque);

        verificar(arbol.contarTotalNodos() == 9, "El árbol debe contener 9 nodos (1 región + 3 provincias + 5 distritos).");
        verificar(arbol.contarPorNivel(NivelJerarquia.PROVINCIA) == 3, "Deben existir 3 provincias.");
        verificar(arbol.contarPorNivel(NivelJerarquia.DISTRITO) == 5, "Deben existir 5 distritos.");

        // 3. Indexar todos los nodos en TablaHashNodos (por UBIGEO y nombre)
        indexarNodo(tablaHash, arbol.getRaiz(), "Región Piura");
        indexarNodo(tablaHash, nodoProvPiura, "PROV:Piura");
        indexarNodo(tablaHash, nodoProvPaita, "PROV:Paita");
        indexarNodo(tablaHash, nodoProvMorropon, "Morropón");
        indexarNodo(tablaHash, nodoDistPiura, "Piura");
        indexarNodo(tablaHash, nodoDistCatacaos, "Catacaos");
        indexarNodo(tablaHash, nodoDistPaita, "Paita");
        indexarNodo(tablaHash, nodoDistChulucanas, "Chulucanas");
        indexarNodo(tablaHash, nodoDistCanchaque, "Canchaque");

        System.out.println("\n[1] Búsqueda O(1) en TablaHashNodos:");
        NodoArbolTerritorial buscadoPorUbigeo = tablaHash.buscar("200403");
        NodoArbolTerritorial buscadoPorNombreSinTilde = tablaHash.buscar("morropon");
        NodoArbolTerritorial buscadoInexistente = tablaHash.buscar("999999");

        verificar(buscadoPorUbigeo == nodoDistCanchaque, "Fallo en búsqueda hash por UBIGEO 200403.");
        verificar(buscadoPorNombreSinTilde == nodoProvMorropon, "Fallo en búsqueda hash normalizada 'morropon'.");
        verificar(buscadoInexistente == null, "Una clave inexistente debe devolver null.");

        System.out.println("  - UBIGEO 200403 -> " + buscadoPorUbigeo.getEntidad().getNombre()
                + " (Altitud " + buscadoPorUbigeo.getEntidad().getAltitudMsnm() + " m)");
        System.out.println("  - Nombre 'morropon' -> " + buscadoPorNombreSinTilde.getEntidad().getNombre()
                + " (" + buscadoPorNombreSinTilde.getEntidad().getNivel() + ")");
        System.out.println("  - Claves indexadas: " + tablaHash.getCantidadElementos()
                + " | Capacidad: " + tablaHash.getCapacidad()
                + " | Colisiones: " + tablaHash.getTotalColisiones()
                + " | Factor de carga: " + redondear(tablaHash.calcularFactorCarga()));

        // 4. Cargar 120 registros multivariados (10 años x 12 meses) en cada uno de los 5 distritos
        NodoArbolTerritorial[] distritos = arbol.obtenerNodosPorNivel(NivelJerarquia.DISTRITO);
        for (int d = 0; d < distritos.length; d++) {
            cargarSerie120Registros(distritos[d].getEntidad(), d + 1);
            EstadisticaClimaticaNodo stats = distritos[d].getEntidad().recalcularEstadisticas();
            verificar(stats.getCantidadMuestras() == 120,
                    "Cada distrito debe tener 120 muestras históricas.");
            verificar(stats.getIntervaloConfianza95Inferior() <= stats.getMediaPrecipitacionMm()
                    && stats.getMediaPrecipitacionMm() <= stats.getIntervaloConfianza95Superior(),
                    "El IC95 debe contener a la media muestral.");
            verificar(stats.getPercentil90PrecipitacionMm() <= stats.getPercentil95PrecipitacionMm()
                    && stats.getPercentil95PrecipitacionMm() <= stats.getMaximaPrecipitacionRegistradaMm(),
                    "Debe cumplirse P90 <= P95 <= Máxima.");
        }

        verificar(arbol.contarTotalRegistrosHistoricos() == 600,
                "El árbol completo debe sumar 600 registros históricos (5 distritos x 120).");

        // Verificar filtros de ListaSerieClimatica
        ListaSerieClimatica serieCanchaque = distCanchaque.getHistorialClimatico();
        ListaSerieClimatica soloMarzo = serieCanchaque.filtrarPorMes(3);
        ListaSerieClimatica soloVerano = serieCanchaque.filtrarPorEstacion(EstacionAnual.VERANO);
        verificar(soloMarzo.getTamanio() == 10, "El filtro por mes Marzo debe retornar 10 registros.");
        verificar(soloVerano.getTamanio() == 30, "El filtro por estación Verano debe retornar 30 registros.");

        System.out.println("\n[2] Estadísticas de ListaSerieClimatica (120 registros/distrito, total=600):");
        for (int d = 0; d < distritos.length; d++) {
            EntidadTerritorial ent = distritos[d].getEntidad();
            System.out.println("  - " + ent.getNombre() + ": " + ent.getEstadisticaActual());
        }
        System.out.println("  - Filtro Canchaque Marzo=" + soloMarzo.getTamanio()
                + " registros | Verano=" + soloVerano.getTamanio() + " registros");

        // 5. Propagación Preorden de escenario extremo Niño Costero y asignación de alertas distritales
        RegistroHidroClimatico escenarioRegional = new RegistroHidroClimatico(
                2025, 3, 18,
                28.6, 4.1, 88.0, 62.0, 1007.8, 32.5, 2450.0,
                6.4, 240.0, -2.5, 0.72, 1.0, 82.0, 140.0, 65.0
        );
        arbol.propagacionPreordenParametrosRegionales(escenarioRegional);

        // Asignar respuestas locales simuladas y alertas por distrito para probar Postorden y Cola
        asignarEstadoYAlertaDistrito(distCanchaque, 168.5, 420.0,
                "ALT-200403", "Morropón", TipoFenomenoAlerta.HUAICO_ACTIVACION_QUEBRADA,
                NivelSeveridad.ROJO_EMERGENCIA_CRITICA, 96.4, 91.5,
                "Evacuación inmediata de quebradas en Canchaque y cierre vial preventivo.");

        asignarEstadoYAlertaDistrito(distChulucanas, 124.0, 1180.0,
                "ALT-200401", "Morropón", TipoFenomenoAlerta.DESBORDE_FLUVIAL_CUENCA,
                NivelSeveridad.ROJO_EMERGENCIA_CRITICA, 89.2, 48.0,
                "Activación de compuertas y defensa ribereña en Cuenca Alto Piura.");

        asignarEstadoYAlertaDistrito(distPiura, 94.5, 1650.0,
                "ALT-200101", "Piura", TipoFenomenoAlerta.ANEGAMIENTO_URBANO_CUENCA_CIEGA,
                NivelSeveridad.NARANJA_PELIGRO, 78.6, 12.0,
                "Despliegue de motobombas en cuencas ciegas urbanas y vigilancia de puentes.");

        asignarEstadoYAlertaDistrito(distCatacaos, 88.0, 1790.0,
                "ALT-200105", "Piura", TipoFenomenoAlerta.DESBORDE_FLUVIAL_CUENCA,
                NivelSeveridad.NARANJA_PELIGRO, 81.3, 10.0,
                "Reforzamiento de diques en Bajo Piura y alerta a centros poblados.");

        asignarEstadoYAlertaDistrito(distPaita, 52.0, 185.0,
                "ALT-200501", "Paita", TipoFenomenoAlerta.TORMENTA_CONVECTIVA_ELECTRICA,
                NivelSeveridad.AMARILLO_PRECAUCION, 54.0, 26.0,
                "Vigilancia costera, limpieza de drenes pluviales y restricción portuaria menor.");

        // Ejecutar agregación ascendente Postorden (Distritos -> Provincias -> Región Piura)
        arbol.agregarResultadosPostorden();

        double lluviaMorroponEsperada = (168.5 + 124.0) / 2.0;
        double caudalMorroponEsperado = 420.0 + 1180.0;
        verificar(Math.abs(provMorropon.getEstadoActualSimulado().getPrecipitacionPluvialMm() - lluviaMorroponEsperada) < 0.01,
                "Error en promedio de lluvia agregado en Morropón.");
        verificar(Math.abs(provMorropon.getEstadoActualSimulado().getCaudalCuencaM3s() - caudalMorroponEsperado) < 0.01,
                "Error en suma de caudal agregado en Morropón.");
        verificar(regionPiura.getPoblacionEstimada() == (168500 + 78200 + 92400 + 85300 + 8900),
                "La población agregada en Región Piura no coincide con la suma distrital.");
        verificar(regionPiura.getAlertaActiva().getSeveridad() == NivelSeveridad.ROJO_EMERGENCIA_CRITICA,
                "La raíz regional debe escalar a severidad ROJA.");

        System.out.println("\n[3] Árbol Jerárquico tras propagación Preorden y agregación Postorden:");
        System.out.print(arbol.construirResumenJerarquico());

        // 6. Probar ColaPrioridadEmergencias insertando alertas en orden desordenado
        colaEmergencias.encolarConPrioridad(distPaita.getAlertaActiva());
        colaEmergencias.encolarConPrioridad(distPiura.getAlertaActiva());
        colaEmergencias.encolarConPrioridad(distChulucanas.getAlertaActiva());
        colaEmergencias.encolarConPrioridad(distCatacaos.getAlertaActiva());
        colaEmergencias.encolarConPrioridad(distCanchaque.getAlertaActiva());

        verificar(colaEmergencias.getTamanio() == 5, "La cola debe contener 5 alertas.");
        verificar(colaEmergencias.contarPorSeveridad(NivelSeveridad.ROJO_EMERGENCIA_CRITICA) == 2,
                "Deben existir 2 alertas rojas en la cola.");
        verificar(colaEmergencias.verFrente().getCodigoUbigeo().equals("200403"),
                "La alerta crítica de Huaico en Canchaque (200403) debe estar al frente.");

        System.out.println("\n[4] Despacho ordenado de ColaPrioridadEmergencias:");
        AlertaEmergencia[] ordenVisual = colaEmergencias.obtenerTodasEnOrden();
        verificar(ordenVisual.length == 5, "obtenerTodasEnOrden debe retornar 5 alertas.");

        int posicion = 1;
        AlertaEmergencia previa = null;
        while (!colaEmergencias.estaVacia()) {
            AlertaEmergencia actual = colaEmergencias.desencolarMayorRiesgo();
            if (previa != null) {
                verificar(!actual.esMasPrioritariaQue(previa),
                        "El orden de desencolado rompió la prioridad descendente.");
            }
            System.out.println("  #" + posicion + " -> " + actual);
            previa = actual;
            posicion++;
        }
        verificar(colaEmergencias.estaVacia(), "La cola debe quedar vacía tras desencolar todo.");

        // 7. Probar PilaEscenariosSimulados (LIFO)
        EscenarioSimulacion esc1 = new EscenarioSimulacion(
                "Condición Climática Neutra", 6,
                21.5, -0.3, 66.0, 28.0, 1013.0, 24.5, 320.0, 1.1, 195.0, 3.0, 0.20, 1.0, 18.0, 45.0,
                4.2, 0, 0, "2025-06-15 08:30:00"
        );
        EscenarioSimulacion esc2 = new EscenarioSimulacion(
                "Lluvias Moderadas Febrero", 2,
                26.4, 1.8, 80.0, 48.0, 1009.6, 30.2, 1450.0, 3.8, 225.0, -0.8, 0.55, 1.0, 58.0, 540.0,
                46.8, 0, 2, "2025-02-14 14:15:00"
        );
        EscenarioSimulacion esc3 = new EscenarioSimulacion(
                "Niño Costero Extremo Marzo", 3,
                28.6, 4.1, 88.0, 62.0, 1007.8, 32.5, 2450.0, 6.4, 240.0, -2.5, 0.72, 1.0, 82.0, 140.0,
                regionPiura.getEstadoActualSimulado().getPrecipitacionPluvialMm(),
                2, 2, "2025-03-18 19:45:00"
        );

        pilaEscenarios.apilar(esc1);
        pilaEscenarios.apilar(esc2);
        pilaEscenarios.apilar(esc3);

        verificar(pilaEscenarios.getTamanio() == 3, "La pila debe tener 3 escenarios.");
        verificar(pilaEscenarios.verCima() == esc3, "La cima debe ser el último escenario apilado.");

        System.out.println("\n[5] Historial LIFO de PilaEscenariosSimulados:");
        EscenarioSimulacion[] historialPila = pilaEscenarios.obtenerHistorialArreglo();
        for (int i = 0; i < historialPila.length; i++) {
            System.out.println("  [" + i + "] " + historialPila[i]);
        }

        verificar(pilaEscenarios.desapilar() == esc3, "Primer desapilado debe ser esc3.");
        verificar(pilaEscenarios.desapilar() == esc2, "Segundo desapilado debe ser esc2.");
        verificar(pilaEscenarios.desapilar() == esc1, "Tercer desapilado debe ser esc1.");
        verificar(pilaEscenarios.estaVacia(), "La pila debe quedar vacía tras desapilar todos los elementos.");

        // Verificación adicional de recorrido Preorden con VisitanteNodoTerritorial
        final int[] contadorVisitados = {0};
        arbol.recorrerPreorden(new VisitanteNodoTerritorial() {
            @Override
            public void visitar(NodoArbolTerritorial nodo) {
                contadorVisitados[0]++;
            }
        });
        verificar(contadorVisitados[0] == 9, "El recorrido preorden debe visitar exactamente 9 nodos.");

        System.out.println("\n=========================================================================");
        System.out.println("  TODAS LAS VERIFICACIONES DE LA FASE 1 FINALIZARON EXITOSAMENTE (OK)");
        System.out.println("=========================================================================");
    }

    private static void indexarNodo(TablaHashNodos tabla, NodoArbolTerritorial nodo, String claveNombre) {
        tabla.insertar(nodo.getEntidad().getCodigoUbigeo(), nodo);
        tabla.insertar(claveNombre, nodo);
    }

    private static void cargarSerie120Registros(EntidadTerritorial distrito, int semillaDistrito) {
        double factorZona = distrito.getZona().getFactorOrograficoBase();
        double factorMar = distrito.getFactorExposicionMarina();
        double baseAltitud = distrito.getAltitudMsnm();

        for (int anio = 2015; anio <= 2024; anio++) {
            boolean esAnioNino = (anio == 2017 || anio == 2023);
            for (int mes = 1; mes <= 12; mes++) {
                // Variación estacional determinista propia de Piura (pico en Febrero-Abril)
                double pesoEstacional = (mes >= 1 && mes <= 4)
                        ? (1.6 - Math.abs(mes - 2.5) * 0.35)
                        : (mes >= 7 && mes <= 10 ? 0.12 : 0.35);

                double anomalia = esAnioNino ? (2.4 + (mes <= 4 ? 1.2 : 0.2)) : (((anio + mes) % 5) - 2) * 0.25;
                double tsm = 20.5 + factorMar * 2.5 + anomalia + (mes <= 4 ? 2.8 : 0.0);
                double humedad = clamp(58.0 + pesoEstacional * 16.0 + (esAnioNino ? 8.0 : 0.0), 35.0, 98.0);
                double aguaPrecipitable = 22.0 + pesoEstacional * 18.0 + Math.max(0.0, anomalia) * 3.5;
                double presion = 1013.0 * Math.exp(-baseAltitud / 8400.0) - (esAnioNino ? 2.4 : 0.0);
                double tempAire = clamp(28.5 - (6.5 * baseAltitud / 1000.0) + anomalia * 0.6, 8.0, 39.0);
                double cape = 250.0 + pesoEstacional * 750.0 + Math.max(0.0, anomalia) * 280.0;
                double convergencia = 0.6 + pesoEstacional * 2.1 + (esAnioNino ? 1.5 : 0.0);
                double direccion = 195.0 + ((semillaDistrito * 17 + mes * 7) % 60);
                double latZCIT = 2.0 - pesoEstacional * 2.2 - (esAnioNino ? 1.5 : 0.0);
                double trasvase = clamp(0.18 + pesoEstacional * 0.28 + (1.0 - factorMar) * 0.15, 0.0, 1.0);
                double api = clamp(15.0 + pesoEstacional * 34.0 + (esAnioNino ? 22.0 : 0.0), 0.0, 100.0);

                double pseudoRuido = ((anio * 31 + mes * 13 + semillaDistrito * 7) % 11) * 0.7;
                double lluvia = Math.max(0.2,
                        (pesoEstacional * 28.0 * factorZona)
                                + (esAnioNino ? 52.0 * factorZona : 0.0)
                                + pseudoRuido);
                double caudal = Math.max(5.0, lluvia * (1.8 + semillaDistrito * 0.9));

                RegistroHidroClimatico reg = new RegistroHidroClimatico(
                        anio, mes, 15,
                        tsm, anomalia, humedad, aguaPrecipitable, presion,
                        tempAire, cape, convergencia, direccion, latZCIT,
                        trasvase, factorZona, api, caudal, lluvia
                );
                distrito.agregarRegistroHistorico(reg);
            }
        }
    }

    private static void asignarEstadoYAlertaDistrito(
            EntidadTerritorial distrito,
            double lluviaSimulada,
            double caudalSimulado,
            String idAlerta,
            String provincia,
            TipoFenomenoAlerta fenomeno,
            NivelSeveridad severidad,
            double indiceRiesgo,
            double probHuaico,
            String protocolo) {
        RegistroHidroClimatico estado = new RegistroHidroClimatico(distrito.getEstadoActualSimulado());
        estado.setPrecipitacionPluvialMm(lluviaSimulada);
        estado.setCaudalCuencaM3s(caudalSimulado);
        distrito.setEstadoActualSimulado(estado);

        AlertaEmergencia alerta = new AlertaEmergencia(
                idAlerta,
                distrito.getCodigoUbigeo(),
                distrito.getNombre(),
                provincia,
                fenomeno,
                severidad,
                indiceRiesgo,
                lluviaSimulada,
                caudalSimulado,
                probHuaico,
                protocolo
        );
        distrito.setAlertaActiva(alerta);
    }

    private static void verificar(boolean condicion, String mensajeError) {
        if (!condicion) {
            throw new IllegalStateException("FALLO DE VERIFICACIÓN: " + mensajeError);
        }
    }

    private static double clamp(double valor, double min, double max) {
        if (valor < min) {
            return min;
        }
        if (valor > max) {
            return max;
        }
        return valor;
    }

    private static double redondear(double valor) {
        return Math.round(valor * 1000.0) / 1000.0;
    }
}
