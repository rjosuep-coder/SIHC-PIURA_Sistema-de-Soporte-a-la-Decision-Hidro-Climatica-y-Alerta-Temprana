package pe.unp.sihcpiura.estructuras;

import pe.unp.sihcpiura.modelo.AlertaEmergencia;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.EstadisticaClimaticaNodo;
import pe.unp.sihcpiura.modelo.NivelJerarquia;
import pe.unp.sihcpiura.modelo.NivelSeveridad;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;

/**
 * Árbol jerárquico N-ario territorial de la Región Piura implementado desde cero
 * con punteros Primer Hijo / Siguiente Hermano implementados desde cero.
 * Soporta recorridos Preorden (propagación descendente de variables atmosféricas)
 * y Postorden (agregación ascendente de precipitación, caudales, población y alertas).
 *
 * @author RJp
 */
public class ArbolJerarquicoPiura {

    private NodoArbolTerritorial raiz;

    /**
     * Crea el árbol territorial inicializando la raíz con la entidad de nivel {@link NivelJerarquia#REGION}.
     *
     * @param entidadRegion entidad raíz correspondiente a la Región Piura.
     */
    public ArbolJerarquicoPiura(EntidadTerritorial entidadRegion) {
        if (entidadRegion == null) {
            throw new IllegalArgumentException("La entidad raíz del árbol no puede ser nula.");
        }
        if (entidadRegion.getNivel() != NivelJerarquia.REGION) {
            throw new IllegalArgumentException("La raíz debe tener nivel REGION.");
        }
        this.raiz = new NodoArbolTerritorial(entidadRegion);
    }

    /**
     * Obtiene el nodo raíz del árbol (Región Piura).
     *
     * @return nodo raíz territorial.
     */
    public NodoArbolTerritorial getRaiz() {
        return raiz;
    }

    /**
     * Inserta una provincia como hija directa de la raíz regional.
     *
     * @param provincia entidad territorial de nivel {@link NivelJerarquia#PROVINCIA}.
     * @return nodo creado e insertado en el árbol.
     */
    public NodoArbolTerritorial insertarProvincia(EntidadTerritorial provincia) {
        if (provincia == null) {
            throw new IllegalArgumentException("La provincia no puede ser nula.");
        }
        if (provincia.getNivel() != NivelJerarquia.PROVINCIA) {
            throw new IllegalArgumentException("La entidad debe tener nivel PROVINCIA: " + provincia.getNombre());
        }
        if (buscarPorUbigeo(provincia.getCodigoUbigeo()) != null) {
            throw new IllegalArgumentException("Ya existe un territorio con UBIGEO " + provincia.getCodigoUbigeo());
        }
        NodoArbolTerritorial nodoProvincia = new NodoArbolTerritorial(provincia);
        raiz.agregarHijo(nodoProvincia);
        return nodoProvincia;
    }

    /**
     * Inserta un distrito bajo una provincia localizada por su código UBIGEO o nombre.
     *
     * @param ubigeoONombreProvincia UBIGEO exacto o nombre de la provincia padre.
     * @param distrito entidad territorial de nivel {@link NivelJerarquia#DISTRITO}.
     * @return nodo distrital creado e insertado en el árbol.
     */
    public NodoArbolTerritorial insertarDistrito(String ubigeoONombreProvincia, EntidadTerritorial distrito) {
        if (ubigeoONombreProvincia == null || ubigeoONombreProvincia.trim().isEmpty()) {
            throw new IllegalArgumentException("Debe indicar el UBIGEO o nombre de la provincia padre.");
        }
        if (distrito == null) {
            throw new IllegalArgumentException("El distrito no puede ser nulo.");
        }
        if (distrito.getNivel() != NivelJerarquia.DISTRITO) {
            throw new IllegalArgumentException("La entidad debe tener nivel DISTRITO: " + distrito.getNombre());
        }
        if (buscarPorUbigeo(distrito.getCodigoUbigeo()) != null) {
            throw new IllegalArgumentException("Ya existe un territorio con UBIGEO " + distrito.getCodigoUbigeo());
        }

        NodoArbolTerritorial nodoProvincia = buscarProvincia(ubigeoONombreProvincia);
        if (nodoProvincia == null) {
            throw new IllegalArgumentException(
                    "No se encontró la provincia padre solicitada: " + ubigeoONombreProvincia);
        }
        NodoArbolTerritorial nodoDistrito = new NodoArbolTerritorial(distrito);
        nodoProvincia.agregarHijo(nodoDistrito);
        return nodoDistrito;
    }

    /**
     * Busca una provincia hija directa de la raíz por UBIGEO o por nombre normalizado.
     *
     * @param criterio UBIGEO o nombre de la provincia.
     * @return nodo provincial o {@code null} si no se encuentra.
     */
    public NodoArbolTerritorial buscarProvincia(String criterio) {
        if (criterio == null || criterio.trim().isEmpty()) {
            return null;
        }
        String buscado = normalizarTexto(criterio);
        NodoArbolTerritorial actual = raiz.getPrimerHijo();
        while (actual != null) {
            EntidadTerritorial ent = actual.getEntidad();
            if (normalizarTexto(ent.getCodigoUbigeo()).equals(buscado)
                    || normalizarTexto(ent.getNombre()).equals(buscado)) {
                return actual;
            }
            actual = actual.getSiguienteHermano();
        }
        return null;
    }

    /**
     * Busca recursivamente cualquier nodo del árbol por su código UBIGEO.
     *
     * @param codigoUbigeo código UBIGEO a localizar.
     * @return nodo coincidente o {@code null} si no existe.
     */
    public NodoArbolTerritorial buscarPorUbigeo(String codigoUbigeo) {
        if (codigoUbigeo == null || codigoUbigeo.trim().isEmpty()) {
            return null;
        }
        return buscarPorUbigeoRecursivo(raiz, codigoUbigeo.trim());
    }

    private NodoArbolTerritorial buscarPorUbigeoRecursivo(NodoArbolTerritorial actual, String ubigeo) {
        if (actual == null) {
            return null;
        }
        if (actual.getEntidad().getCodigoUbigeo().equalsIgnoreCase(ubigeo)) {
            return actual;
        }
        NodoArbolTerritorial encontradoEnHijo = buscarPorUbigeoRecursivo(actual.getPrimerHijo(), ubigeo);
        if (encontradoEnHijo != null) {
            return encontradoEnHijo;
        }
        return buscarPorUbigeoRecursivo(actual.getSiguienteHermano(), ubigeo);
    }

    /**
     * Busca recursivamente un nodo del árbol por nombre normalizado (insensible a mayúsculas y tildes).
     *
     * @param nombre nombre territorial a localizar.
     * @return primer nodo coincidente o {@code null} si no existe.
     */
    public NodoArbolTerritorial buscarPorNombre(String nombre) {
        if (nombre == null || nombre.trim().isEmpty()) {
            return null;
        }
        String objetivo = normalizarTexto(nombre);
        return buscarPorNombreRecursivo(raiz, objetivo);
    }

    private NodoArbolTerritorial buscarPorNombreRecursivo(NodoArbolTerritorial actual, String objetivo) {
        if (actual == null) {
            return null;
        }
        if (normalizarTexto(actual.getEntidad().getNombre()).equals(objetivo)) {
            return actual;
        }
        NodoArbolTerritorial encontradoEnHijo = buscarPorNombreRecursivo(actual.getPrimerHijo(), objetivo);
        if (encontradoEnHijo != null) {
            return encontradoEnHijo;
        }
        return buscarPorNombreRecursivo(actual.getSiguienteHermano(), objetivo);
    }

    /**
     * Cuenta recursivamente todos los nodos contenidos en el árbol (Región + Provincias + Distritos).
     *
     * @return cantidad total de nodos en el árbol.
     */
    public int contarTotalNodos() {
        return contarNodosRecursivo(raiz);
    }

    private int contarNodosRecursivo(NodoArbolTerritorial actual) {
        if (actual == null) {
            return 0;
        }
        return 1
                + contarNodosRecursivo(actual.getPrimerHijo())
                + contarNodosRecursivo(actual.getSiguienteHermano());
    }

    /**
     * Cuenta los nodos que pertenecen a un nivel jerárquico determinado.
     *
     * @param nivel nivel jerárquico objetivo.
     * @return cantidad de nodos en ese nivel.
     */
    public int contarPorNivel(NivelJerarquia nivel) {
        if (nivel == null) {
            return 0;
        }
        return contarPorNivelRecursivo(raiz, nivel);
    }

    private int contarPorNivelRecursivo(NodoArbolTerritorial actual, NivelJerarquia nivel) {
        if (actual == null) {
            return 0;
        }
        int suma = (actual.getEntidad().getNivel() == nivel) ? 1 : 0;
        suma += contarPorNivelRecursivo(actual.getPrimerHijo(), nivel);
        suma += contarPorNivelRecursivo(actual.getSiguienteHermano(), nivel);
        return suma;
    }

    /**
     * Cuenta la suma total de registros históricos almacenados en las listas enlazadas
     * de todos los nodos del árbol.
     *
     * @return cantidad acumulada de registros históricos.
     */
    public int contarTotalRegistrosHistoricos() {
        return contarRegistrosRecursivo(raiz);
    }

    private int contarRegistrosRecursivo(NodoArbolTerritorial actual) {
        if (actual == null) {
            return 0;
        }
        int registrosActual = actual.getEntidad().getHistorialClimatico().getTamanio();
        return registrosActual
                + contarRegistrosRecursivo(actual.getPrimerHijo())
                + contarRegistrosRecursivo(actual.getSiguienteHermano());
    }

    /**
     * Recorre el árbol en Preorden (Raíz -> Hijos de izquierda a derecha) invocando al visitante.
     *
     * @param visitante acción a ejecutar en cada nodo visitado.
     */
    public void recorrerPreorden(VisitanteNodoTerritorial visitante) {
        if (visitante == null) {
            throw new IllegalArgumentException("El visitante de recorrido preorden no puede ser nulo.");
        }
        recorrerPreordenRecursivo(raiz, visitante);
    }

    private void recorrerPreordenRecursivo(NodoArbolTerritorial actual, VisitanteNodoTerritorial visitante) {
        if (actual == null) {
            return;
        }
        visitante.visitar(actual);
        NodoArbolTerritorial hijo = actual.getPrimerHijo();
        while (hijo != null) {
            recorrerPreordenRecursivo(hijo, visitante);
            hijo = hijo.getSiguienteHermano();
        }
    }

    /**
     * Recorre el árbol en Postorden (Hijos de izquierda a derecha -> Padre) invocando al visitante.
     *
     * @param visitante acción a ejecutar en cada nodo visitado.
     */
    public void recorrerPostorden(VisitanteNodoTerritorial visitante) {
        if (visitante == null) {
            throw new IllegalArgumentException("El visitante de recorrido postorden no puede ser nulo.");
        }
        recorrerPostordenRecursivo(raiz, visitante);
    }

    private void recorrerPostordenRecursivo(NodoArbolTerritorial actual, VisitanteNodoTerritorial visitante) {
        if (actual == null) {
            return;
        }
        NodoArbolTerritorial hijo = actual.getPrimerHijo();
        while (hijo != null) {
            recorrerPostordenRecursivo(hijo, visitante);
            hijo = hijo.getSiguienteHermano();
        }
        visitante.visitar(actual);
    }

    /**
     * Propaga en recorrido Preorden los parámetros atmosféricos regionales hacia todas las provincias
     * y distritos, ajustando temperatura del aire y presión barométrica por gradiente altitudinal,
     * así como el factor orográfico local según la zona geográfica de cada territorio.
     *
     * @param parametrosRegionales estado sinóptico y oceánico base aplicado a la Región Piura.
     */
    public void propagacionPreordenParametrosRegionales(RegistroHidroClimatico parametrosRegionales) {
        if (parametrosRegionales == null) {
            throw new IllegalArgumentException("Los parámetros regionales a propagar no pueden ser nulos.");
        }
        recorrerPreorden(new VisitanteNodoTerritorial() {
            @Override
            public void visitar(NodoArbolTerritorial nodo) {
                EntidadTerritorial ent = nodo.getEntidad();
                RegistroHidroClimatico local = new RegistroHidroClimatico(parametrosRegionales);

                double altitudKm = ent.getAltitudMsnm() / 1000.0;
                // Gradiente térmico vertical estándar (~6.5 °C por km de elevación)
                double tempAjustada = clamp(parametrosRegionales.getTemperaturaAireC() - (6.5 * altitudKm), -15.0, 50.0);
                // Reducción barométrica aproximada con la altitud (~110 hPa por km en troposfera baja)
                double presionAjustada = clamp(
                        parametrosRegionales.getPresionAtmosfericaHpa() * Math.exp(-ent.getAltitudMsnm() / 8400.0),
                        550.0,
                        1060.0);

                double factorZona = ent.getZona().getFactorOrograficoBase();
                double factorPendiente = 1.0 + (ent.getPendienteTerrenoPorcentaje() / 100.0) * 0.25;
                double factorOroLocal = clamp(
                        parametrosRegionales.getFactorOrograficoLocal() * factorZona * factorPendiente,
                        0.5,
                        5.0);

                // Atenuación térmica marina hacia el interior y mayor trasvase en zonas altoandinas
                double exposicion = ent.getFactorExposicionMarina();
                double trasvaseLocal = clamp(
                        parametrosRegionales.getIndiceTrasvaseAmazonico() * (0.85 + 0.35 * (1.0 - exposicion)),
                        0.0,
                        1.0);

                local.setTemperaturaAireC(tempAjustada);
                local.setPresionAtmosfericaHpa(presionAjustada);
                local.setFactorOrograficoLocal(factorOroLocal);
                local.setIndiceTrasvaseAmazonico(trasvaseLocal);

                ent.setEstadoActualSimulado(local);
            }
        });
    }

    /**
     * Agrega en recorrido Postorden los resultados desde los distritos hacia las provincias
     * y finalmente hacia la raíz Región Piura:
     * - Suma la población estimada (cuando los hijos informan población) y el caudal de cuenca.
     * - Calcula el promedio de precipitación simulada y actualiza el estado agregado del padre.
     * - Consolida las métricas estadísticas de la sub-jerarquía y eleva la alerta de mayor severidad.
     */
    public void agregarResultadosPostorden() {
        recorrerPostorden(new VisitanteNodoTerritorial() {
            @Override
            public void visitar(NodoArbolTerritorial nodo) {
                if (nodo.esHoja()) {
                    EntidadTerritorial hoja = nodo.getEntidad();
                    if (hoja.getHistorialClimatico().getTamanio() > 0 && !hoja.getEstadisticaActual().tieneDatos()) {
                        hoja.recalcularEstadisticas();
                    }
                    return;
                }

                EntidadTerritorial padre = nodo.getEntidad();
                int cantidadHijos = 0;
                double sumaLluviaSimulada = 0.0;
                double sumaLluviaMensual = 0.0;
                double sumaCaudal = 0.0;
                int sumaPoblacion = 0;

                double sumaMediaHist = 0.0;
                double maxHist = 0.0;
                double maxP90Hist = 0.0;
                double maxP95Hist = 0.0;
                int sumaMuestrasHist = 0;
                int hijosConEstadistica = 0;
                double sumaMediaTSM = 0.0;
                double sumaMediaHR = 0.0;
                double sumaMediaConv = 0.0;
                double sumaMediaCaudalHist = 0.0;
                double sumaSigmaHist = 0.0;
                double sumaIcInf = 0.0;
                double sumaIcSup = 0.0;

                AlertaEmergencia alertaMasSevera = null;

                NodoArbolTerritorial hijoNodo = nodo.getPrimerHijo();
                while (hijoNodo != null) {
                    EntidadTerritorial hijo = hijoNodo.getEntidad();
                    cantidadHijos++;

                    RegistroHidroClimatico estadoHijo = hijo.getEstadoActualSimulado();
                    sumaLluviaSimulada += estadoHijo.getPrecipitacionPluvialMm();
                    sumaLluviaMensual += estadoHijo.getPrecipitacionMensualAcumuladaMm();
                    sumaCaudal += estadoHijo.getCaudalCuencaM3s();
                    sumaPoblacion += hijo.getPoblacionEstimada();

                    EstadisticaClimaticaNodo estHijo = hijo.getEstadisticaActual();
                    if (estHijo != null && estHijo.tieneDatos()) {
                        hijosConEstadistica++;
                        sumaMuestrasHist += estHijo.getCantidadMuestras();
                        sumaMediaHist += estHijo.getMediaPrecipitacionMm();
                        sumaSigmaHist += estHijo.getDesviacionEstandarPrecipitacion();
                        sumaIcInf += estHijo.getIntervaloConfianza95Inferior();
                        sumaIcSup += estHijo.getIntervaloConfianza95Superior();
                        sumaMediaTSM += estHijo.getMediaTSM();
                        sumaMediaHR += estHijo.getMediaHumedadRelativa();
                        sumaMediaConv += estHijo.getMediaConvergenciaVientoMs();
                        sumaMediaCaudalHist += estHijo.getMediaCaudalCuencaM3s();
                        if (estHijo.getMaximaPrecipitacionRegistradaMm() > maxHist) {
                            maxHist = estHijo.getMaximaPrecipitacionRegistradaMm();
                        }
                        if (estHijo.getPercentil90PrecipitacionMm() > maxP90Hist) {
                            maxP90Hist = estHijo.getPercentil90PrecipitacionMm();
                        }
                        if (estHijo.getPercentil95PrecipitacionMm() > maxP95Hist) {
                            maxP95Hist = estHijo.getPercentil95PrecipitacionMm();
                        }
                    }

                    AlertaEmergencia alertaHijo = hijo.getAlertaActiva();
                    if (alertaHijo != null && (alertaMasSevera == null || alertaHijo.esMasPrioritariaQue(alertaMasSevera))) {
                        alertaMasSevera = alertaHijo;
                    }

                    hijoNodo = hijoNodo.getSiguienteHermano();
                }

                if (cantidadHijos > 0) {
                    if (sumaPoblacion > 0) {
                        padre.setPoblacionEstimada(sumaPoblacion);
                    }

                    RegistroHidroClimatico estadoPadre = new RegistroHidroClimatico(padre.getEstadoActualSimulado());
                    estadoPadre.setPrecipitacionPluvialMm(sumaLluviaSimulada / cantidadHijos);
                    estadoPadre.setPrecipitacionMensualAcumuladaMm(sumaLluviaMensual / cantidadHijos);
                    estadoPadre.setCaudalCuencaM3s(sumaCaudal);
                    padre.setEstadoActualSimulado(estadoPadre);

                    if (hijosConEstadistica > 0) {
                        EstadisticaClimaticaNodo estPadre = new EstadisticaClimaticaNodo(
                                sumaMuestrasHist,
                                sumaMediaHist / hijosConEstadistica,
                                sumaSigmaHist / hijosConEstadistica,
                                maxP90Hist,
                                maxP95Hist,
                                sumaIcInf / hijosConEstadistica,
                                sumaIcSup / hijosConEstadistica,
                                sumaMediaTSM / hijosConEstadistica,
                                sumaMediaHR / hijosConEstadistica,
                                sumaMediaConv / hijosConEstadistica,
                                maxHist,
                                sumaMediaCaudalHist
                        );
                        padre.setEstadisticaActual(estPadre);
                    }

                    if (alertaMasSevera != null) {
                        NivelSeveridad sev = alertaMasSevera.getSeveridad();
                        String protocoloBase = limpiarPrefijosConsolidado(alertaMasSevera.getProtocoloRecomendadoCOER());
                        String etiquetaOrigen = limpiarOrigenConsolidado(alertaMasSevera);
                        AlertaEmergencia alertaConsolidada = new AlertaEmergencia(
                                "AGG-" + padre.getCodigoUbigeo(),
                                padre.getCodigoUbigeo(),
                                padre.getNombre(),
                                padre.getNombre(),
                                alertaMasSevera.getFenomeno(),
                                sev,
                                alertaMasSevera.getIndiceRiesgoCompuesto(),
                                estadoPadre.getPrecipitacionPluvialMm(),
                                sumaCaudal,
                                alertaMasSevera.getProbabilidadHuaicoPorcentaje(),
                                "Consolidado (" + etiquetaOrigen + "): " + protocoloBase
                        );
                        padre.setAlertaActiva(alertaConsolidada);
                    }
                }
            }
        });
    }

    /**
     * Obtiene todos los nodos del árbol en orden Preorden como arreglo primitivo.
     *
     * @return arreglo con todos los nodos territoriales del árbol.
     */
    public NodoArbolTerritorial[] obtenerTodosLosNodosArreglo() {
        int total = contarTotalNodos();
        final NodoArbolTerritorial[] arreglo = new NodoArbolTerritorial[total];
        final int[] indice = {0};
        recorrerPreorden(new VisitanteNodoTerritorial() {
            @Override
            public void visitar(NodoArbolTerritorial nodo) {
                arreglo[indice[0]] = nodo;
                indice[0]++;
            }
        });
        return arreglo;
    }

    /**
     * Obtiene en un arreglo primitivo todos los nodos pertenecientes a un nivel jerárquico dado.
     *
     * @param nivel nivel jerárquico buscado.
     * @return arreglo con los nodos de ese nivel en orden Preorden.
     */
    public NodoArbolTerritorial[] obtenerNodosPorNivel(final NivelJerarquia nivel) {
        int total = contarPorNivel(nivel);
        final NodoArbolTerritorial[] arreglo = new NodoArbolTerritorial[total];
        final int[] indice = {0};
        recorrerPreorden(new VisitanteNodoTerritorial() {
            @Override
            public void visitar(NodoArbolTerritorial nodo) {
                if (nodo.getEntidad().getNivel() == nivel) {
                    arreglo[indice[0]] = nodo;
                    indice[0]++;
                }
            }
        });
        return arreglo;
    }

    /**
     * Genera una representación textual indentada de toda la jerarquía territorial
     * para diagnóstico en consola o reportes.
     *
     * @return cadena multilínea con el árbol completo.
     */
    public String construirResumenJerarquico() {
        StringBuilder sb = new StringBuilder();
        construirResumenRecursivo(raiz, 0, sb);
        return sb.toString();
    }

    private void construirResumenRecursivo(NodoArbolTerritorial actual, int profundidad, StringBuilder sb) {
        if (actual == null) {
            return;
        }
        for (int i = 0; i < profundidad; i++) {
            sb.append("  ");
        }
        EntidadTerritorial e = actual.getEntidad();
        sb.append("- ").append(e.getNivel().getEtiqueta()).append(" ").append(e.getNombre())
                .append(" [").append(e.getCodigoUbigeo()).append("]")
                .append(" | Pob=").append(e.getPoblacionEstimada())
                .append(" | LluviaSim=").append(redondear(e.getEstadoActualSimulado().getPrecipitacionPluvialMm())).append("mm")
                .append(" | Caudal=").append(redondear(e.getEstadoActualSimulado().getCaudalCuencaM3s())).append("m3/s")
                .append(" | Alerta=").append(e.getAlertaActiva().getSeveridad().getEtiqueta())
                .append("\n");

        NodoArbolTerritorial hijo = actual.getPrimerHijo();
        while (hijo != null) {
            construirResumenRecursivo(hijo, profundidad + 1, sb);
            hijo = hijo.getSiguienteHermano();
        }
    }

    /**
     * Normaliza un texto eliminando espacios extremos, pasando a minúsculas y retirando tildes comunes.
     *
     * @param texto cadena de entrada.
     * @return cadena normalizada mediante algoritmo propio.
     */
    public static String normalizarTexto(String texto) {
        if (texto == null) {
            return "";
        }
        String limpio = texto.trim().toLowerCase();
        StringBuilder sb = new StringBuilder(limpio.length());
        for (int i = 0; i < limpio.length(); i++) {
            char c = limpio.charAt(i);
            switch (c) {
                case 'á':
                case 'à':
                case 'ä':
                    sb.append('a');
                    break;
                case 'é':
                case 'è':
                case 'ë':
                    sb.append('e');
                    break;
                case 'í':
                case 'ì':
                case 'ï':
                    sb.append('i');
                    break;
                case 'ó':
                case 'ò':
                case 'ö':
                    sb.append('o');
                    break;
                case 'ú':
                case 'ù':
                case 'ü':
                    sb.append('u');
                    break;
                case 'ñ':
                    sb.append('n');
                    break;
                default:
                    sb.append(c);
                    break;
            }
        }
        return sb.toString();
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
        return Math.round(valor * 100.0) / 100.0;
    }

    private static String limpiarPrefijosConsolidado(String protocolo) {
        if (protocolo == null) {
            return "";
        }
        String resultado = protocolo.trim();
        while (resultado.startsWith("Consolidado territorial desde ")
                || resultado.startsWith("Consolidado (")) {
            int dosPuntos = resultado.indexOf(": ");
            if (dosPuntos < 0) {
                break;
            }
            resultado = resultado.substring(dosPuntos + 2).trim();
        }
        return resultado;
    }

    private static String limpiarOrigenConsolidado(AlertaEmergencia alerta) {
        String protocolo = alerta.getProtocoloRecomendadoCOER();
        if (protocolo != null && protocolo.startsWith("Consolidado (")) {
            int cierre = protocolo.indexOf("): ");
            if (cierre > 13) {
                return protocolo.substring(13, cierre);
            }
        }
        return alerta.getNombreTerritorio();
    }
}
