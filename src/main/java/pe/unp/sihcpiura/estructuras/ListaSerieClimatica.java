package pe.unp.sihcpiura.estructuras;

import pe.unp.sihcpiura.modelo.EstacionAnual;
import pe.unp.sihcpiura.modelo.EstadisticaClimaticaNodo;
import pe.unp.sihcpiura.modelo.RegistroHidroClimatico;

/**
 * Lista doblemente enlazada implementada desde cero con punteros propios
 * para almacenar y analizar series temporales de registros hidro-climáticos.
 *
 * @author RJp
 */
public class ListaSerieClimatica {

    /**
     * Nodo interno de la lista enlazada de registros hidro-climáticos.
     *
     * @author RJp
     */
    public static class NodoRegistro {

        private RegistroHidroClimatico dato;
        private NodoRegistro siguiente;
        private NodoRegistro anterior;

        /**
         * Crea un nuevo nodo para almacenar un registro hidro-climático.
         *
         * @param dato registro almacenado en el nodo.
         */
        public NodoRegistro(RegistroHidroClimatico dato) {
            this.dato = dato;
        }

        public RegistroHidroClimatico getDato() {
            return dato;
        }

        public void setDato(RegistroHidroClimatico dato) {
            this.dato = dato;
        }

        public NodoRegistro getSiguiente() {
            return siguiente;
        }

        public void setSiguiente(NodoRegistro siguiente) {
            this.siguiente = siguiente;
        }

        public NodoRegistro getAnterior() {
            return anterior;
        }

        public void setAnterior(NodoRegistro anterior) {
            this.anterior = anterior;
        }
    }

    private NodoRegistro cabeza;
    private NodoRegistro cola;
    private int tamanio;

    /**
     * Inicializa una lista enlazada vacía.
     */
    public ListaSerieClimatica() {
        this.cabeza = null;
        this.cola = null;
        this.tamanio = 0;
    }

    /**
     * Inserta un registro al final de la lista en tiempo O(1).
     *
     * @param registro observación hidro-climática a agregar.
     */
    public void insertarAlFinal(RegistroHidroClimatico registro) {
        if (registro == null) {
            throw new IllegalArgumentException("No se puede insertar un registro nulo en ListaSerieClimatica.");
        }
        NodoRegistro nuevo = new NodoRegistro(registro);
        if (cabeza == null) {
            cabeza = nuevo;
            cola = nuevo;
        } else {
            cola.setSiguiente(nuevo);
            nuevo.setAnterior(cola);
            cola = nuevo;
        }
        tamanio++;
    }

    /**
     * Devuelve la cantidad actual de registros almacenados.
     *
     * @return número entero de nodos en la lista.
     */
    public int getTamanio() {
        return tamanio;
    }

    /**
     * Indica si la lista no contiene elementos.
     *
     * @return {@code true} si está vacía.
     */
    public boolean estaVacia() {
        return tamanio == 0;
    }

    /**
     * Elimina todos los nodos de la lista y reinicia sus punteros.
     */
    public void limpiar() {
        NodoRegistro actual = cabeza;
        while (actual != null) {
            NodoRegistro siguienteNodo = actual.getSiguiente();
            actual.setAnterior(null);
            actual.setSiguiente(null);
            actual.setDato(null);
            actual = siguienteNodo;
        }
        cabeza = null;
        cola = null;
        tamanio = 0;
    }

    /**
     * Obtiene el nodo inicial de la lista para recorrido directo por punteros.
     *
     * @return primer nodo o {@code null} si está vacía.
     */
    public NodoRegistro getCabeza() {
        return cabeza;
    }

    /**
     * Obtiene el nodo final de la lista.
     *
     * @return último nodo o {@code null} si está vacía.
     */
    public NodoRegistro getCola() {
        return cola;
    }

    /**
     * Obtiene el registro ubicado en una posición específica (0..tamanio-1).
     *
     * @param indice posición basada en cero.
     * @return registro almacenado en esa posición.
     */
    public RegistroHidroClimatico obtenerEnIndice(int indice) {
        if (indice < 0 || indice >= tamanio) {
            throw new IndexOutOfBoundsException("Índice fuera de rango: " + indice + " (tamaño=" + tamanio + ")");
        }
        NodoRegistro actual;
        if (indice < tamanio / 2) {
            actual = cabeza;
            for (int i = 0; i < indice; i++) {
                actual = actual.getSiguiente();
            }
        } else {
            actual = cola;
            for (int i = tamanio - 1; i > indice; i--) {
                actual = actual.getAnterior();
            }
        }
        return actual.getDato();
    }

    /**
     * Convierte la lista enlazada en un arreglo primitivo de registros.
     *
     * @return arreglo de tamaño exacto con los registros en orden secuencial.
     */
    public RegistroHidroClimatico[] convertirAArreglo() {
        RegistroHidroClimatico[] arreglo = new RegistroHidroClimatico[tamanio];
        NodoRegistro actual = cabeza;
        int i = 0;
        while (actual != null) {
            arreglo[i] = actual.getDato();
            i++;
            actual = actual.getSiguiente();
        }
        return arreglo;
    }

    /**
     * Filtra los registros correspondientes a un mes específico (1 a 12) en una nueva lista enlazada.
     *
     * @param mes número de mes entre 1 y 12.
     * @return nueva {@link ListaSerieClimatica} con los registros coincidentes.
     */
    public ListaSerieClimatica filtrarPorMes(int mes) {
        if (mes < 1 || mes > 12) {
            throw new IllegalArgumentException("El mes de filtrado debe estar entre 1 y 12: " + mes);
        }
        ListaSerieClimatica filtrada = new ListaSerieClimatica();
        NodoRegistro actual = cabeza;
        while (actual != null) {
            RegistroHidroClimatico reg = actual.getDato();
            if (reg.getMes() == mes) {
                filtrada.insertarAlFinal(reg);
            }
            actual = actual.getSiguiente();
        }
        return filtrada;
    }

    /**
     * Filtra los registros pertenecientes a una estación anual específica en una nueva lista enlazada.
     *
     * @param estacion estación del año a filtrar.
     * @return nueva {@link ListaSerieClimatica} con los registros coincidentes.
     */
    public ListaSerieClimatica filtrarPorEstacion(EstacionAnual estacion) {
        if (estacion == null) {
            throw new IllegalArgumentException("La estación de filtrado no puede ser nula.");
        }
        ListaSerieClimatica filtrada = new ListaSerieClimatica();
        NodoRegistro actual = cabeza;
        while (actual != null) {
            RegistroHidroClimatico reg = actual.getDato();
            if (reg.getEstacion() == estacion) {
                filtrada.insertarAlFinal(reg);
            }
            actual = actual.getSiguiente();
        }
        return filtrada;
    }

    /**
     * Calcula directamente las métricas estadísticas de la serie enlazada:
     * media, desviación estándar muestral, percentiles 90 y 95 (mediante Merge Sort propio),
     * intervalo de confianza al 95% y promedios de TSM, humedad, convergencia de viento y caudal.
     *
     * @return instancia de {@link EstadisticaClimaticaNodo} con los resultados calculados.
     */
    public EstadisticaClimaticaNodo calcularEstadisticas() {
        if (tamanio == 0) {
            return new EstadisticaClimaticaNodo();
        }

        int n = tamanio;
        double[] precipitaciones = new double[n];
        double sumaLluvia = 0.0;
        double sumaTSM = 0.0;
        double sumaHumedad = 0.0;
        double sumaConvergencia = 0.0;
        double sumaCaudal = 0.0;
        double maxLluvia = 0.0;

        NodoRegistro actual = cabeza;
        int idx = 0;
        while (actual != null) {
            RegistroHidroClimatico reg = actual.getDato();
            double lluvia = reg.getPrecipitacionPluvialMm();
            precipitaciones[idx] = lluvia;
            sumaLluvia += lluvia;
            sumaTSM += reg.getTemperaturaSuperficialMarTSM();
            sumaHumedad += reg.getHumedadRelativa();
            sumaConvergencia += reg.getConvergenciaVientoMs();
            sumaCaudal += reg.getCaudalCuencaM3s();
            if (idx == 0 || lluvia > maxLluvia) {
                maxLluvia = lluvia;
            }
            idx++;
            actual = actual.getSiguiente();
        }

        double mediaLluvia = sumaLluvia / n;
        double sumaCuadrados = 0.0;
        for (int i = 0; i < n; i++) {
            double diferencia = precipitaciones[i] - mediaLluvia;
            sumaCuadrados += diferencia * diferencia;
        }
        double desviacionEstandar = (n > 1) ? Math.sqrt(sumaCuadrados / (n - 1)) : 0.0;

        // Ordenamiento propio con Merge Sort en O(n log n) sobre arreglo primitivo
        double[] auxiliar = new double[n];
        ordenarMergeSort(precipitaciones, auxiliar, 0, n - 1);

        double percentil90 = calcularPercentilOrdenado(precipitaciones, 90.0);
        double percentil95 = calcularPercentilOrdenado(precipitaciones, 95.0);

        double margenError = 1.96 * (desviacionEstandar / Math.sqrt(n));
        double icInferior = Math.max(0.0, mediaLluvia - margenError);
        double icSuperior = mediaLluvia + margenError;

        return new EstadisticaClimaticaNodo(
                n,
                mediaLluvia,
                desviacionEstandar,
                percentil90,
                percentil95,
                icInferior,
                icSuperior,
                sumaTSM / n,
                sumaHumedad / n,
                sumaConvergencia / n,
                maxLluvia,
                sumaCaudal / n
        );
    }

    private static void ordenarMergeSort(double[] datos, double[] auxiliar, int izquierda, int derecha) {
        if (izquierda >= derecha) {
            return;
        }
        int medio = izquierda + (derecha - izquierda) / 2;
        ordenarMergeSort(datos, auxiliar, izquierda, medio);
        ordenarMergeSort(datos, auxiliar, medio + 1, derecha);
        mezclar(datos, auxiliar, izquierda, medio, derecha);
    }

    private static void mezclar(double[] datos, double[] auxiliar, int izquierda, int medio, int derecha) {
        for (int i = izquierda; i <= derecha; i++) {
            auxiliar[i] = datos[i];
        }
        int i = izquierda;
        int j = medio + 1;
        int k = izquierda;
        while (i <= medio && j <= derecha) {
            if (auxiliar[i] <= auxiliar[j]) {
                datos[k] = auxiliar[i];
                i++;
            } else {
                datos[k] = auxiliar[j];
                j++;
            }
            k++;
        }
        while (i <= medio) {
            datos[k] = auxiliar[i];
            i++;
            k++;
        }
    }

    private static double calcularPercentilOrdenado(double[] ordenado, double percentil) {
        int n = ordenado.length;
        if (n == 0) {
            return 0.0;
        }
        if (n == 1) {
            return ordenado[0];
        }
        double posicion = (percentil / 100.0) * (n - 1);
        int indiceInferior = (int) Math.floor(posicion);
        int indiceSuperior = (int) Math.ceil(posicion);
        if (indiceInferior == indiceSuperior) {
            return ordenado[indiceInferior];
        }
        double fraccion = posicion - indiceInferior;
        return ordenado[indiceInferior] + fraccion * (ordenado[indiceSuperior] - ordenado[indiceInferior]);
    }
}
