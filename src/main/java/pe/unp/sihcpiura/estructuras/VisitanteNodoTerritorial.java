package pe.unp.sihcpiura.estructuras;

/**
 * Interfaz funcional propia de patrón visitante
 * para ejecutar acciones sobre cada nodo durante recorridos preorden y postorden
 * del árbol territorial N-ario.
 *
 * @author RJp
 */
public interface VisitanteNodoTerritorial {

    /**
     * Ejecuta una operación de procesamiento o lectura sobre el nodo territorial visitado.
     *
     * @param nodo nodo actual del recorrido en el árbol.
     */
    void visitar(NodoArbolTerritorial nodo);
}
