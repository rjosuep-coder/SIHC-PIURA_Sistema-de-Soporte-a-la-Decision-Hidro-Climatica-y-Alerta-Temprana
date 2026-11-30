package pe.unp.sihcpiura.estructuras;

import pe.unp.sihcpiura.modelo.EscenarioSimulacion;

/**
 * Pila LIFO enlazada implementada desde cero con punteros propios para mantener
 * el historial cronológico inverso de escenarios simulados en SIHC-PIURA.
 *
 * @author RJp
 */
public class PilaEscenariosSimulados {

    /**
     * Nodo interno enlazado de la pila LIFO.
     *
     * @author RJp
     */
    private static class NodoPila {

        private EscenarioSimulacion escenario;
        private NodoPila siguiente;

        NodoPila(EscenarioSimulacion escenario) {
            this.escenario = escenario;
        }
    }

    private NodoPila cima;
    private int tamanio;

    /**
     * Inicializa una pila de escenarios vacía.
     */
    public PilaEscenariosSimulados() {
        this.cima = null;
        this.tamanio = 0;
    }

    /**
     * Coloca un nuevo escenario simulado en la cima de la pila en tiempo O(1).
     *
     * @param escenario escenario a apilar.
     */
    public void apilar(EscenarioSimulacion escenario) {
        if (escenario == null) {
            throw new IllegalArgumentException("No se puede apilar un escenario nulo.");
        }
        NodoPila nuevo = new NodoPila(escenario);
        nuevo.siguiente = cima;
        cima = nuevo;
        tamanio++;
    }

    /**
     * Retira y devuelve el escenario más reciente de la cima de la pila.
     *
     * @return escenario retirado, o {@code null} si la pila está vacía.
     */
    public EscenarioSimulacion desapilar() {
        if (cima == null) {
            return null;
        }
        EscenarioSimulacion resultado = cima.escenario;
        NodoPila antiguaCima = cima;
        cima = cima.siguiente;
        antiguaCima.siguiente = null;
        tamanio--;
        return resultado;
    }

    /**
     * Consulta el escenario ubicado en la cima sin retirarlo de la pila.
     *
     * @return escenario más reciente, o {@code null} si está vacía.
     */
    public EscenarioSimulacion verCima() {
        return (cima != null) ? cima.escenario : null;
    }

    /**
     * Indica si la pila no contiene escenarios registrados.
     *
     * @return {@code true} si la pila está vacía.
     */
    public boolean estaVacia() {
        return tamanio == 0;
    }

    /**
     * Obtiene la cantidad de escenarios almacenados en la pila.
     *
     * @return tamaño actual de la pila.
     */
    public int getTamanio() {
        return tamanio;
    }

    /**
     * Vacía todos los elementos de la pila liberando referencias.
     */
    public void limpiar() {
        NodoPila actual = cima;
        while (actual != null) {
            NodoPila siguiente = actual.siguiente;
            actual.siguiente = null;
            actual.escenario = null;
            actual = siguiente;
        }
        cima = null;
        tamanio = 0;
    }

    /**
     * Devuelve el historial completo de escenarios desde el más reciente (cima) hasta el más antiguo.
     *
     * @return arreglo de {@link EscenarioSimulacion} en orden LIFO.
     */
    public EscenarioSimulacion[] obtenerHistorialArreglo() {
        EscenarioSimulacion[] arreglo = new EscenarioSimulacion[tamanio];
        NodoPila actual = cima;
        int i = 0;
        while (actual != null) {
            arreglo[i] = actual.escenario;
            i++;
            actual = actual.siguiente;
        }
        return arreglo;
    }
}
