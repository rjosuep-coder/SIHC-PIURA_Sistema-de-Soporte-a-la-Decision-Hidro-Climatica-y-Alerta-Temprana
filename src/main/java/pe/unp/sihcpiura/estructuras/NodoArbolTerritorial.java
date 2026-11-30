package pe.unp.sihcpiura.estructuras;

import pe.unp.sihcpiura.modelo.EntidadTerritorial;

/**
 * Nodo del árbol N-ario territorial de Piura implementado mediante la representación
 * clásica Primer Hijo / Siguiente Hermano ({@code primerHijo}, {@code siguienteHermano}, {@code padre})
 * con gestión directa de memoria mediante referencias entre nodos.
 *
 * @author RJp
 */
public class NodoArbolTerritorial {

    private EntidadTerritorial entidad;
    private NodoArbolTerritorial padre;
    private NodoArbolTerritorial primerHijo;
    private NodoArbolTerritorial siguienteHermano;

    /**
     * Crea un nodo territorial envolviendo a una entidad específica.
     *
     * @param entidad entidad territorial (Región, Provincia o Distrito).
     */
    public NodoArbolTerritorial(EntidadTerritorial entidad) {
        if (entidad == null) {
            throw new IllegalArgumentException("La entidad territorial del nodo no puede ser nula.");
        }
        this.entidad = entidad;
    }

    /**
     * Enlaza un nodo hijo al final de la cadena de hijos directos de este nodo.
     *
     * @param nuevoHijo nodo hijo a incorporar.
     */
    public void agregarHijo(NodoArbolTerritorial nuevoHijo) {
        if (nuevoHijo == null) {
            throw new IllegalArgumentException("El nodo hijo no puede ser nulo.");
        }
        nuevoHijo.setPadre(this);
        nuevoHijo.setSiguienteHermano(null);
        if (this.primerHijo == null) {
            this.primerHijo = nuevoHijo;
        } else {
            NodoArbolTerritorial actual = this.primerHijo;
            while (actual.getSiguienteHermano() != null) {
                actual = actual.getSiguienteHermano();
            }
            actual.setSiguienteHermano(nuevoHijo);
        }
    }

    /**
     * Indica si el nodo es una hoja del árbol (sin hijos directos).
     *
     * @return {@code true} si {@code primerHijo == null}.
     */
    public boolean esHoja() {
        return primerHijo == null;
    }

    /**
     * Cuenta el número de hijos directos que cuelgan inmediatamente de este nodo.
     *
     * @return cantidad de hijos directos.
     */
    public int contarHijosDirectos() {
        int conteo = 0;
        NodoArbolTerritorial actual = primerHijo;
        while (actual != null) {
            conteo++;
            actual = actual.getSiguienteHermano();
        }
        return conteo;
    }

    public EntidadTerritorial getEntidad() {
        return entidad;
    }

    public void setEntidad(EntidadTerritorial entidad) {
        if (entidad == null) {
            throw new IllegalArgumentException("La entidad territorial no puede ser nula.");
        }
        this.entidad = entidad;
    }

    public NodoArbolTerritorial getPadre() {
        return padre;
    }

    public void setPadre(NodoArbolTerritorial padre) {
        this.padre = padre;
    }

    public NodoArbolTerritorial getPrimerHijo() {
        return primerHijo;
    }

    public void setPrimerHijo(NodoArbolTerritorial primerHijo) {
        this.primerHijo = primerHijo;
    }

    public NodoArbolTerritorial getSiguienteHermano() {
        return siguienteHermano;
    }

    public void setSiguienteHermano(NodoArbolTerritorial siguienteHermano) {
        this.siguienteHermano = siguienteHermano;
    }

    @Override
    public String toString() {
        return entidad.toString();
    }
}
