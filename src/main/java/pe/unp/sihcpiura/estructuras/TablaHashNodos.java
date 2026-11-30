package pe.unp.sihcpiura.estructuras;

/**
 * Tabla Hash implementada desde cero con encadenamiento separado y cubetas propias
 * para búsqueda en tiempo esperado O(1) de nodos del árbol territorial de Piura
 * por código UBIGEO o nombre normalizado.
 *
 * @author RJp
 */
public class TablaHashNodos {

    private static final int CAPACIDAD_POR_DEFECTO = 151;

    /**
     * Nodo interno de lista enlazada para resolución de colisiones en cada cubeta.
     *
     * @author RJp
     */
    private static class NodoHash {

        private final String claveNormalizada;
        private final String claveOriginal;
        private NodoArbolTerritorial valor;
        private NodoHash siguiente;

        NodoHash(String claveNormalizada, String claveOriginal, NodoArbolTerritorial valor) {
            this.claveNormalizada = claveNormalizada;
            this.claveOriginal = claveOriginal;
            this.valor = valor;
        }
    }

    private final NodoHash[] cubetas;
    private final int capacidad;
    private int cantidadElementos;
    private int totalColisiones;

    /**
     * Crea una tabla hash con capacidad prima por defecto de 151 cubetas.
     */
    public TablaHashNodos() {
        this(CAPACIDAD_POR_DEFECTO);
    }

    /**
     * Crea una tabla hash con una capacidad de cubetas personalizada.
     *
     * @param capacidad número de cubetas del arreglo interno (mayor que 0).
     */
    public TablaHashNodos(int capacidad) {
        if (capacidad <= 0) {
            throw new IllegalArgumentException("La capacidad de la tabla hash debe ser positiva: " + capacidad);
        }
        this.capacidad = capacidad;
        this.cubetas = new NodoHash[capacidad];
        this.cantidadElementos = 0;
        this.totalColisiones = 0;
    }

    /**
     * Calcula el índice de cubeta mediante una función hash polinomial propia sobre cadena normalizada.
     *
     * @param clave clave de búsqueda o inserción.
     * @return índice entero válido dentro de {@code [0, capacidad - 1]}.
     */
    public int calcularHash(String clave) {
        String normalizada = ArbolJerarquicoPiura.normalizarTexto(clave);
        long hash = 0L;
        long base = 31L;
        for (int i = 0; i < normalizada.length(); i++) {
            hash = (hash * base + normalizada.charAt(i)) & 0x7FFFFFFFL;
        }
        return (int) (hash % capacidad);
    }

    /**
     * Inserta o actualiza la asociación entre una clave (UBIGEO o nombre) y un nodo territorial.
     *
     * @param clave clave única de indexación.
     * @param nodo nodo del árbol territorial a indexar.
     */
    public void insertar(String clave, NodoArbolTerritorial nodo) {
        if (clave == null || clave.trim().isEmpty()) {
            throw new IllegalArgumentException("La clave de la tabla hash no puede ser nula ni vacía.");
        }
        if (nodo == null) {
            throw new IllegalArgumentException("El nodo territorial asociado no puede ser nulo.");
        }

        String claveNorm = ArbolJerarquicoPiura.normalizarTexto(clave);
        int indice = calcularHash(claveNorm);
        NodoHash actual = cubetas[indice];

        if (actual != null) {
            while (actual != null) {
                if (actual.claveNormalizada.equals(claveNorm)) {
                    actual.valor = nodo;
                    return;
                }
                actual = actual.siguiente;
            }
            totalColisiones++;
        }

        NodoHash nuevo = new NodoHash(claveNorm, clave.trim(), nodo);
        nuevo.siguiente = cubetas[indice];
        cubetas[indice] = nuevo;
        cantidadElementos++;
    }

    /**
     * Busca un nodo territorial por su clave (insensible a mayúsculas, espacios extremos y tildes).
     *
     * @param clave UBIGEO o nombre del territorio.
     * @return nodo encontrado o {@code null} si no existe en la tabla.
     */
    public NodoArbolTerritorial buscar(String clave) {
        if (clave == null || clave.trim().isEmpty()) {
            return null;
        }
        String claveNorm = ArbolJerarquicoPiura.normalizarTexto(clave);
        int indice = calcularHash(claveNorm);
        NodoHash actual = cubetas[indice];
        while (actual != null) {
            if (actual.claveNormalizada.equals(claveNorm)) {
                return actual.valor;
            }
            actual = actual.siguiente;
        }
        return null;
    }

    /**
     * Verifica si la tabla contiene una entrada para la clave especificada.
     *
     * @param clave clave a consultar.
     * @return {@code true} si existe una asociación activa.
     */
    public boolean contieneClave(String clave) {
        return buscar(clave) != null;
    }

    /**
     * Elimina una clave de la tabla hash si existe.
     *
     * @param clave clave a retirar.
     * @return {@code true} si se encontró y eliminó la entrada.
     */
    public boolean eliminar(String clave) {
        if (clave == null || clave.trim().isEmpty()) {
            return false;
        }
        String claveNorm = ArbolJerarquicoPiura.normalizarTexto(clave);
        int indice = calcularHash(claveNorm);
        NodoHash actual = cubetas[indice];
        NodoHash previo = null;

        while (actual != null) {
            if (actual.claveNormalizada.equals(claveNorm)) {
                if (previo == null) {
                    cubetas[indice] = actual.siguiente;
                } else {
                    previo.siguiente = actual.siguiente;
                }
                actual.siguiente = null;
                cantidadElementos--;
                return true;
            }
            previo = actual;
            actual = actual.siguiente;
        }
        return false;
    }

    /**
     * Vacía todas las cubetas de la tabla hash.
     */
    public void limpiar() {
        for (int i = 0; i < capacidad; i++) {
            cubetas[i] = null;
        }
        cantidadElementos = 0;
        totalColisiones = 0;
    }

    public int getCantidadElementos() {
        return cantidadElementos;
    }

    public int getCapacidad() {
        return capacidad;
    }

    public int getTotalColisiones() {
        return totalColisiones;
    }

    /**
     * Calcula el factor de carga actual ({@code cantidadElementos / capacidad}).
     *
     * @return factor de carga decimal.
     */
    public double calcularFactorCarga() {
        return (double) cantidadElementos / (double) capacidad;
    }

    /**
     * Devuelve todas las claves originales actualmente indexadas en la tabla.
     *
     * @return arreglo de claves almacenadas.
     */
    public String[] obtenerClavesArreglo() {
        String[] claves = new String[cantidadElementos];
        int idx = 0;
        for (int i = 0; i < capacidad; i++) {
            NodoHash actual = cubetas[i];
            while (actual != null) {
                claves[idx] = actual.claveOriginal;
                idx++;
                actual = actual.siguiente;
            }
        }
        return claves;
    }
}
