package pe.unp.sihcpiura.estructuras;

import pe.unp.sihcpiura.motor.EstadoDiaSimulado;

/**
 * Lista enlazada propia para almacenar la secuencia diaria completa ({@code Día 1..30} o
 * {@code Día 1..90}) de una simulación hidro-climática, sin emplear colecciones estándar.
 *
 * @author RJp
 */
public final class ListaEvolucionDiaria {

    /**
     * Nodo enlazado interno de {@link ListaEvolucionDiaria}.
     *
     * @author RJp
     */
    private static final class NodoDia {

        private final EstadoDiaSimulado estado;
        private NodoDia siguiente;

        private NodoDia(EstadoDiaSimulado estado) {
            this.estado = estado;
        }
    }

    private NodoDia cabeza;
    private NodoDia cola;
    private int tamanio;

    /**
     * Crea una lista vacía de evolución diaria.
     */
    public ListaEvolucionDiaria() {
        this.cabeza = null;
        this.cola = null;
        this.tamanio = 0;
    }

    /**
     * Inserta un estado diario al final de la trayectoria temporal en tiempo constante.
     *
     * @param estado instantánea del día simulado.
     */
    public void insertarAlFinal(EstadoDiaSimulado estado) {
        if (estado == null) {
            throw new IllegalArgumentException("El estado del día simulado no puede ser nulo.");
        }
        NodoDia nuevo = new NodoDia(estado);
        if (cola == null) {
            cabeza = nuevo;
            cola = nuevo;
        } else {
            cola.siguiente = nuevo;
            cola = nuevo;
        }
        tamanio++;
    }

    /**
     * Busca y retorna el estado correspondiente al número de día solicitado ({@code 1..tamanio}).
     *
     * @param numeroDia número de día base 1.
     * @return estado del día solicitado, o {@code null} si está fuera de rango.
     */
    public EstadoDiaSimulado obtenerPorNumeroDia(int numeroDia) {
        if (numeroDia < 1 || numeroDia > tamanio) {
            return null;
        }
        NodoDia actual = cabeza;
        while (actual != null) {
            if (actual.estado.getNumeroDia() == numeroDia) {
                return actual.estado;
            }
            actual = actual.siguiente;
        }
        return null;
    }

    /**
     * Retorna todos los días almacenados como arreglo primitivo ordenado cronológicamente.
     *
     * @return arreglo de {@link EstadoDiaSimulado}.
     */
    public EstadoDiaSimulado[] obtenerArregloDias() {
        EstadoDiaSimulado[] resultado = new EstadoDiaSimulado[tamanio];
        NodoDia actual = cabeza;
        int idx = 0;
        while (actual != null && idx < tamanio) {
            resultado[idx++] = actual.estado;
            actual = actual.siguiente;
        }
        return resultado;
    }

    /**
     * Vacía la lista enlazada de días.
     */
    public void limpiar() {
        this.cabeza = null;
        this.cola = null;
        this.tamanio = 0;
    }

    /**
     * Indica si no existen días simulados registrados.
     *
     * @return {@code true} si {@code tamanio == 0}.
     */
    public boolean estaVacia() {
        return tamanio == 0;
    }

    /**
     * Obtiene la cantidad total de días almacenados en la lista.
     *
     * @return número de días.
     */
    public int getTamanio() {
        return tamanio;
    }
}
