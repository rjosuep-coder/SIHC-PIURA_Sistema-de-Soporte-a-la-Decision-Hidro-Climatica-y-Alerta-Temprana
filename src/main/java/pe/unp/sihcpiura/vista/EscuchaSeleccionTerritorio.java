package pe.unp.sihcpiura.vista;

import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;

/**
 * Interfaz de escucha propia para sincronizar la selección de cualquier nodo territorial
 * (Región, Provincia o Distrito) entre el Mapa 3D, Mapa 2D, Visor del Árbol N-ario,
 * buscador rápido O(1) y tabla de la cola de prioridad de emergencias.
 *
 * @author RJp
 */
public interface EscuchaSeleccionTerritorio {

    /**
     * Se invoca cuando el usuario selecciona un territorio desde cualquier panel de la interfaz.
     *
     * @param nodo nodo territorial seleccionado en {@code ArbolJerarquicoPiura}.
     */
    void alSeleccionarNodo(NodoArbolTerritorial nodo);
}
