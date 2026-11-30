package pe.unp.sihcpiura.estructuras;

import pe.unp.sihcpiura.modelo.AlertaEmergencia;
import pe.unp.sihcpiura.modelo.NivelSeveridad;

/**
 * Cola de prioridad enlazada ordenada implementada desde cero con punteros propios
 * para despachar alertas tempranas en orden estricto de criticidad operativa:
 * primero por severidad descendente, luego por índice de riesgo compuesto y precipitación estimada.
 *
 * @author RJp
 */
public class ColaPrioridadEmergencias {

    /**
     * Nodo interno enlazado de la cola de prioridad.
     *
     * @author RJp
     */
    private static class NodoAlerta {

        private AlertaEmergencia alerta;
        private NodoAlerta siguiente;

        NodoAlerta(AlertaEmergencia alerta) {
            this.alerta = alerta;
        }
    }

    private NodoAlerta frente;
    private int tamanio;

    /**
     * Inicializa una cola de prioridad vacía.
     */
    public ColaPrioridadEmergencias() {
        this.frente = null;
        this.tamanio = 0;
    }

    /**
     * Inserta una alerta manteniendo el orden descendente de prioridad.
     *
     * @param alerta alerta temprana a encolar.
     */
    public void encolarConPrioridad(AlertaEmergencia alerta) {
        if (alerta == null) {
            throw new IllegalArgumentException("No se puede encolar una alerta nula.");
        }
        NodoAlerta nuevo = new NodoAlerta(alerta);

        if (frente == null || alerta.esMasPrioritariaQue(frente.alerta)) {
            nuevo.siguiente = frente;
            frente = nuevo;
        } else {
            NodoAlerta actual = frente;
            while (actual.siguiente != null && !alerta.esMasPrioritariaQue(actual.siguiente.alerta)) {
                actual = actual.siguiente;
            }
            nuevo.siguiente = actual.siguiente;
            actual.siguiente = nuevo;
        }
        tamanio++;
    }

    /**
     * Extrae y devuelve la alerta de mayor riesgo en el frente de la cola.
     *
     * @return alerta de mayor prioridad, o {@code null} si la cola está vacía.
     */
    public AlertaEmergencia desencolarMayorRiesgo() {
        if (frente == null) {
            return null;
        }
        AlertaEmergencia resultado = frente.alerta;
        NodoAlerta antiguoFrente = frente;
        frente = frente.siguiente;
        antiguoFrente.siguiente = null;
        tamanio--;
        return resultado;
    }

    /**
     * Consulta sin extraer la alerta de mayor prioridad al frente de la cola.
     *
     * @return alerta prioritaria o {@code null} si la cola está vacía.
     */
    public AlertaEmergencia verFrente() {
        return (frente != null) ? frente.alerta : null;
    }

    /**
     * Indica si no existen alertas pendientes en la cola.
     *
     * @return {@code true} si la cola está vacía.
     */
    public boolean estaVacia() {
        return tamanio == 0;
    }

    /**
     * Obtiene la cantidad total de alertas encoladas.
     *
     * @return tamaño actual de la cola.
     */
    public int getTamanio() {
        return tamanio;
    }

    /**
     * Vacía por completo la cola de prioridad liberando sus nodos.
     */
    public void limpiar() {
        NodoAlerta actual = frente;
        while (actual != null) {
            NodoAlerta siguiente = actual.siguiente;
            actual.siguiente = null;
            actual.alerta = null;
            actual = siguiente;
        }
        frente = null;
        tamanio = 0;
    }

    /**
     * Cuenta cuántas alertas en la cola corresponden a un nivel de severidad específico.
     *
     * @param severidad nivel de severidad a contabilizar.
     * @return cantidad de alertas coincidentes.
     */
    public int contarPorSeveridad(NivelSeveridad severidad) {
        if (severidad == null) {
            return 0;
        }
        int conteo = 0;
        NodoAlerta actual = frente;
        while (actual != null) {
            if (actual.alerta.getSeveridad() == severidad) {
                conteo++;
            }
            actual = actual.siguiente;
        }
        return conteo;
    }

    /**
     * Devuelve todas las alertas ordenadas de mayor a menor riesgo en un arreglo fijo
     * para renderizado directo en tablas de interfaz sin modificar la cola.
     *
     * @return arreglo de alertas en orden de prioridad.
     */
    public AlertaEmergencia[] obtenerTodasEnOrden() {
        AlertaEmergencia[] arreglo = new AlertaEmergencia[tamanio];
        NodoAlerta actual = frente;
        int i = 0;
        while (actual != null) {
            arreglo[i] = actual.alerta;
            i++;
            actual = actual.siguiente;
        }
        return arreglo;
    }
}
