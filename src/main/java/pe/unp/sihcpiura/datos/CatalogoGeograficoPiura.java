package pe.unp.sihcpiura.datos;

import pe.unp.sihcpiura.estructuras.ArbolJerarquicoPiura;
import pe.unp.sihcpiura.estructuras.NodoArbolTerritorial;
import pe.unp.sihcpiura.estructuras.TablaHashNodos;
import pe.unp.sihcpiura.modelo.EntidadTerritorial;
import pe.unp.sihcpiura.modelo.NivelJerarquia;
import pe.unp.sihcpiura.modelo.ZonaGeografica;

/**
 * Catálogo geográfico oficial del INEI para toda la Región Piura:
 * 1 nodo raíz regional, 8 provincias oficiales y 65 distritos oficiales (74 nodos),
 * con coordenadas, altitud, pendiente, exposición marina, población referencial,
 * cuenca hidrográfica y banderas geotécnicas de riesgo.
 *
 * @author RJp
 */
public final class CatalogoGeograficoPiura {

    /** Total oficial de nodos territoriales (1 Región + 8 Provincias + 65 Distritos). */
    public static final int TOTAL_NODOS_OFICIALES = 74;

    /** Total oficial de provincias de la Región Piura. */
    public static final int TOTAL_PROVINCIAS_OFICIALES = 8;

    /** Total oficial de distritos de la Región Piura. */
    public static final int TOTAL_DISTRITOS_OFICIALES = 65;

    private CatalogoGeograficoPiura() {
    }

    /**
     * Crea una tabla hash con capacidad prima óptima (307 cubetas) para indexar
     * todos los UBIGEO y nombres normalizados de la Región Piura con bajo factor de carga.
     *
     * @return instancia vacía de {@link TablaHashNodos}.
     */
    public static TablaHashNodos crearTablaHashOptima() {
        return new TablaHashNodos(307);
    }

    /**
     * Construye el árbol jerárquico completo de la Región Piura (74 nodos)
     * e indexa cada entidad en la tabla hash proporcionada.
     *
     * @param tablaHash tabla hash donde registrar claves UBIGEO y nombres (puede ser {@code null}).
     * @return árbol jerárquico completamente poblado y agregado en postorden.
     */
    public static ArbolJerarquicoPiura construirArbolCompleto(TablaHashNodos tablaHash) {
        EntidadTerritorial regionPiura = new EntidadTerritorial(
                "200000",
                "Región Piura",
                NivelJerarquia.REGION,
                ZonaGeografica.VALLE_BAJO_CUENCA,
                "Sistema Hidrográfico Piura-Chira-Huancabamba",
                -5.1945, -80.6328, 29.0, 2.5, 0.50, 0, true, true
        );
        ArbolJerarquicoPiura arbol = new ArbolJerarquicoPiura(regionPiura);
        if (tablaHash != null) {
            tablaHash.insertar("200000", arbol.getRaiz());
            tablaHash.insertar("Región Piura", arbol.getRaiz());
            tablaHash.insertar("Piura (Región)", arbol.getRaiz());
        }

        // 1. Provincia de Piura (200100) - 10 distritos
        poblarProvinciaPiura(arbol, tablaHash);

        // 2. Provincia de Ayabaca (200200) - 10 distritos
        poblarProvinciaAyabaca(arbol, tablaHash);

        // 3. Provincia de Huancabamba (200300) - 8 distritos
        poblarProvinciaHuancabamba(arbol, tablaHash);

        // 4. Provincia de Morropón (200400) - 10 distritos
        poblarProvinciaMorropon(arbol, tablaHash);

        // 5. Provincia de Paita (200500) - 7 distritos
        poblarProvinciaPaita(arbol, tablaHash);

        // 6. Provincia de Sullana (200600) - 8 distritos
        poblarProvinciaSullana(arbol, tablaHash);

        // 7. Provincia de Talara (200700) - 6 distritos
        poblarProvinciaTalara(arbol, tablaHash);

        // 8. Provincia de Sechura (200800) - 6 distritos
        poblarProvinciaSechura(arbol, tablaHash);

        // Consolidar población y estados iniciales hacia provincias y región
        arbol.agregarResultadosPostorden();
        return arbol;
    }

    private static void poblarProvinciaPiura(ArbolJerarquicoPiura arbol, TablaHashNodos tablaHash) {
        String prov = "Piura";
        registrarProvincia(arbol, tablaHash, new EntidadTerritorial(
                "200100", prov, NivelJerarquia.PROVINCIA,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Piura",
                -5.1945, -80.6328, 29.0, 1.4, 0.35, 0, true, true
        ));

        registrarDistrito(arbol, tablaHash, "200100", prov, true, new EntidadTerritorial(
                "200101", "Piura", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Piura",
                -5.1945, -80.6328, 29.0, 0.8, 0.30, 174200, false, true));
        registrarDistrito(arbol, tablaHash, "200100", prov, false, new EntidadTerritorial(
                "200104", "Castilla", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Piura",
                -5.1833, -80.6167, 32.0, 0.9, 0.28, 178500, false, true));
        registrarDistrito(arbol, tablaHash, "200100", prov, false, new EntidadTerritorial(
                "200105", "Catacaos", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Piura",
                -5.2667, -80.6833, 23.0, 0.6, 0.36, 81400, false, true));
        registrarDistrito(arbol, tablaHash, "200100", prov, false, new EntidadTerritorial(
                "200107", "Cura Mori", NivelJerarquia.DISTRITO,
                ZonaGeografica.PLANICIE_DESERTICA, "Cuenca Río Piura",
                -5.3247, -80.6681, 18.0, 0.5, 0.38, 20600, false, true));
        registrarDistrito(arbol, tablaHash, "200100", prov, false, new EntidadTerritorial(
                "200108", "El Tallán", NivelJerarquia.DISTRITO,
                ZonaGeografica.PLANICIE_DESERTICA, "Cuenca Río Piura",
                -5.3944, -80.6789, 15.0, 0.5, 0.42, 5800, false, false));
        registrarDistrito(arbol, tablaHash, "200100", prov, false, new EntidadTerritorial(
                "200109", "La Arena", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Piura",
                -5.3442, -80.7069, 21.0, 0.6, 0.40, 42100, false, true));
        registrarDistrito(arbol, tablaHash, "200100", prov, false, new EntidadTerritorial(
                "200110", "La Unión", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Piura",
                -5.4028, -80.7422, 17.0, 0.6, 0.44, 45600, false, true));
        registrarDistrito(arbol, tablaHash, "200100", prov, false, new EntidadTerritorial(
                "200111", "Las Lomas", NivelJerarquia.DISTRITO,
                ZonaGeografica.PIEDEMONTE_VALLE_ALTO, "Cuenca Río Chira",
                -4.6533, -80.2467, 236.0, 5.2, 0.18, 29400, true, false));
        registrarDistrito(arbol, tablaHash, "200100", prov, false, new EntidadTerritorial(
                "200114", "Tambogrande", NivelJerarquia.DISTRITO,
                ZonaGeografica.PIEDEMONTE_VALLE_ALTO, "Cuenca Río Piura",
                -4.9269, -80.3447, 68.0, 2.4, 0.24, 118500, true, true));
        registrarDistrito(arbol, tablaHash, "200100", prov, false, new EntidadTerritorial(
                "200115", "Veintiséis de Octubre", NivelJerarquia.DISTRITO,
                ZonaGeografica.PLANICIE_DESERTICA, "Cuenca Río Piura",
                -5.1780, -80.6625, 28.0, 0.7, 0.34, 184300, false, true));
    }

    private static void poblarProvinciaAyabaca(ArbolJerarquicoPiura arbol, TablaHashNodos tablaHash) {
        String prov = "Ayabaca";
        registrarProvincia(arbol, tablaHash, new EntidadTerritorial(
                "200200", prov, NivelJerarquia.PROVINCIA,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Quiroz",
                -4.6397, -79.7147, 2709.0, 24.0, 0.08, 0, true, false
        ));

        registrarDistrito(arbol, tablaHash, "200200", prov, true, new EntidadTerritorial(
                "200201", "Ayabaca", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Quiroz",
                -4.6397, -79.7147, 2709.0, 26.5, 0.06, 33400, true, false));
        registrarDistrito(arbol, tablaHash, "200200", prov, false, new EntidadTerritorial(
                "200202", "Frías", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Piura",
                -4.9294, -79.9469, 1680.0, 22.0, 0.12, 22300, true, false));
        registrarDistrito(arbol, tablaHash, "200200", prov, false, new EntidadTerritorial(
                "200203", "Jililí", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Quiroz",
                -4.5853, -79.8056, 1320.0, 24.0, 0.10, 2700, true, false));
        registrarDistrito(arbol, tablaHash, "200200", prov, false, new EntidadTerritorial(
                "200204", "Lagunas", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Quiroz",
                -4.7819, -79.8658, 2210.0, 25.5, 0.09, 6400, true, false));
        registrarDistrito(arbol, tablaHash, "200200", prov, false, new EntidadTerritorial(
                "200205", "Montero", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Quiroz",
                -4.6292, -79.8403, 1062.0, 19.5, 0.11, 7100, true, false));
        registrarDistrito(arbol, tablaHash, "200200", prov, false, new EntidadTerritorial(
                "200206", "Pacaipampa", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Quiroz",
                -4.9889, -79.6694, 1967.0, 27.0, 0.07, 23200, true, false));
        registrarDistrito(arbol, tablaHash, "200200", prov, false, new EntidadTerritorial(
                "200207", "Paimas", NivelJerarquia.DISTRITO,
                ZonaGeografica.PIEDEMONTE_VALLE_ALTO, "Cuenca Río Quiroz",
                -4.6267, -79.9469, 550.0, 14.0, 0.15, 9900, true, false));
        registrarDistrito(arbol, tablaHash, "200200", prov, false, new EntidadTerritorial(
                "200208", "Sapillica", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Chira",
                -4.7828, -79.9853, 1466.0, 21.5, 0.13, 11400, true, false));
        registrarDistrito(arbol, tablaHash, "200200", prov, false, new EntidadTerritorial(
                "200209", "Sicchez", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Quiroz",
                -4.5719, -79.7583, 1413.0, 23.0, 0.09, 2100, true, false));
        registrarDistrito(arbol, tablaHash, "200200", prov, false, new EntidadTerritorial(
                "200210", "Suyo", NivelJerarquia.DISTRITO,
                ZonaGeografica.PIEDEMONTE_VALLE_ALTO, "Cuenca Río Chira",
                -4.5136, -80.0014, 399.0, 11.5, 0.16, 12100, true, false));
    }

    private static void poblarProvinciaHuancabamba(ArbolJerarquicoPiura arbol, TablaHashNodos tablaHash) {
        String prov = "Huancabamba";
        registrarProvincia(arbol, tablaHash, new EntidadTerritorial(
                "200300", prov, NivelJerarquia.PROVINCIA,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Huancabamba",
                -5.2386, -79.4506, 1929.0, 26.0, 0.06, 0, true, false
        ));

        registrarDistrito(arbol, tablaHash, "200300", prov, true, new EntidadTerritorial(
                "200301", "Huancabamba", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Huancabamba",
                -5.2386, -79.4506, 1929.0, 25.0, 0.05, 29400, true, false));
        registrarDistrito(arbol, tablaHash, "200300", prov, false, new EntidadTerritorial(
                "200302", "Canchaque", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Piura",
                -5.3758, -79.6056, 1198.0, 31.5, 0.08, 7900, true, false));
        registrarDistrito(arbol, tablaHash, "200300", prov, false, new EntidadTerritorial(
                "200303", "El Carmen de la Frontera", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Huancabamba",
                -5.1322, -79.3547, 2450.0, 28.0, 0.04, 12800, true, false));
        registrarDistrito(arbol, tablaHash, "200300", prov, false, new EntidadTerritorial(
                "200304", "Huarmaca", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Huancabamba",
                -5.5686, -79.5236, 2194.0, 29.0, 0.06, 37600, true, false));
        registrarDistrito(arbol, tablaHash, "200300", prov, false, new EntidadTerritorial(
                "200305", "Lalaquiz", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Piura",
                -5.2039, -79.6625, 1000.0, 24.5, 0.10, 4400, true, false));
        registrarDistrito(arbol, tablaHash, "200300", prov, false, new EntidadTerritorial(
                "200306", "San Miguel de El Faique", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Piura",
                -5.3986, -79.6064, 1050.0, 27.5, 0.09, 8900, true, false));
        registrarDistrito(arbol, tablaHash, "200300", prov, false, new EntidadTerritorial(
                "200307", "Sóndor", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Huancabamba",
                -5.3086, -79.4203, 2050.0, 24.0, 0.05, 8100, true, false));
        registrarDistrito(arbol, tablaHash, "200300", prov, false, new EntidadTerritorial(
                "200308", "Sondorillo", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Huancabamba",
                -5.3358, -79.4317, 1888.0, 24.5, 0.05, 10800, true, false));
    }

    private static void poblarProvinciaMorropon(ArbolJerarquicoPiura arbol, TablaHashNodos tablaHash) {
        String prov = "Morropón";
        registrarProvincia(arbol, tablaHash, new EntidadTerritorial(
                "200400", prov, NivelJerarquia.PROVINCIA,
                ZonaGeografica.PIEDEMONTE_VALLE_ALTO, "Cuenca Río Piura",
                -5.0956, -80.1625, 92.0, 10.5, 0.18, 0, true, true
        ));

        registrarDistrito(arbol, tablaHash, "200400", prov, false, new EntidadTerritorial(
                "200401", "Chulucanas", NivelJerarquia.DISTRITO,
                ZonaGeografica.PIEDEMONTE_VALLE_ALTO, "Cuenca Río Piura",
                -5.0925, -80.1625, 92.0, 4.2, 0.22, 87500, true, true));
        registrarDistrito(arbol, tablaHash, "200400", prov, false, new EntidadTerritorial(
                "200402", "Buenos Aires", NivelJerarquia.DISTRITO,
                ZonaGeografica.PIEDEMONTE_VALLE_ALTO, "Cuenca Río Piura",
                -5.2603, -79.9639, 135.0, 4.8, 0.18, 9700, true, false));
        registrarDistrito(arbol, tablaHash, "200400", prov, false, new EntidadTerritorial(
                "200403", "Chalaco", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Piura",
                -5.0358, -79.7931, 2200.0, 26.0, 0.10, 9100, true, false));
        registrarDistrito(arbol, tablaHash, "200400", prov, false, new EntidadTerritorial(
                "200404", "La Matanza", NivelJerarquia.DISTRITO,
                ZonaGeografica.PLANICIE_DESERTICA, "Cuenca Río Piura",
                -5.2128, -80.0886, 116.0, 2.8, 0.21, 14200, true, false));
        registrarDistrito(arbol, tablaHash, "200400", prov, true, new EntidadTerritorial(
                "200405", "Morropón", NivelJerarquia.DISTRITO,
                ZonaGeografica.PIEDEMONTE_VALLE_ALTO, "Cuenca Río Piura",
                -5.1819, -79.9689, 131.0, 5.5, 0.19, 15900, true, false));
        registrarDistrito(arbol, tablaHash, "200400", prov, false, new EntidadTerritorial(
                "200406", "Salitral", NivelJerarquia.DISTRITO,
                ZonaGeografica.PIEDEMONTE_VALLE_ALTO, "Cuenca Río Piura",
                -5.3411, -79.8322, 162.0, 7.5, 0.16, 9400, true, false));
        registrarDistrito(arbol, tablaHash, "200400", prov, false, new EntidadTerritorial(
                "200407", "San Juan de Bigote", NivelJerarquia.DISTRITO,
                ZonaGeografica.PIEDEMONTE_VALLE_ALTO, "Cuenca Río Piura",
                -5.3239, -79.7844, 174.0, 9.2, 0.15, 7300, true, false));
        registrarDistrito(arbol, tablaHash, "200400", prov, false, new EntidadTerritorial(
                "200408", "Santa Catalina de Mossa", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Piura",
                -5.1061, -79.8825, 850.0, 21.0, 0.13, 4200, true, false));
        registrarDistrito(arbol, tablaHash, "200400", prov, false, new EntidadTerritorial(
                "200409", "Santo Domingo", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Piura",
                -5.0289, -79.8744, 1475.0, 23.5, 0.12, 7200, true, false));
        registrarDistrito(arbol, tablaHash, "200400", prov, false, new EntidadTerritorial(
                "200410", "Yamango", NivelJerarquia.DISTRITO,
                ZonaGeografica.SIERRA_ANDINA, "Cuenca Río Piura",
                -5.2356, -79.7544, 1175.0, 25.0, 0.11, 9600, true, false));
    }

    private static void poblarProvinciaPaita(ArbolJerarquicoPiura arbol, TablaHashNodos tablaHash) {
        String prov = "Paita";
        registrarProvincia(arbol, tablaHash, new EntidadTerritorial(
                "200500", prov, NivelJerarquia.PROVINCIA,
                ZonaGeografica.LITORAL_COSTERO, "Intercuenca Litoral Sechura-Paita-Talara",
                -5.0892, -81.1144, 3.0, 2.2, 0.88, 0, true, true
        ));

        registrarDistrito(arbol, tablaHash, "200500", prov, true, new EntidadTerritorial(
                "200501", "Paita", NivelJerarquia.DISTRITO,
                ZonaGeografica.LITORAL_COSTERO, "Intercuenca Litoral Sechura-Paita-Talara",
                -5.0892, -81.1144, 3.0, 3.5, 0.94, 96200, true, true));
        registrarDistrito(arbol, tablaHash, "200500", prov, false, new EntidadTerritorial(
                "200502", "Amotape", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Chira",
                -4.8839, -81.0169, 12.0, 1.8, 0.72, 2600, false, false));
        registrarDistrito(arbol, tablaHash, "200500", prov, false, new EntidadTerritorial(
                "200503", "Arenal", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Chira",
                -4.8897, -81.0319, 55.0, 2.1, 0.75, 1300, false, false));
        registrarDistrito(arbol, tablaHash, "200500", prov, false, new EntidadTerritorial(
                "200504", "Colán", NivelJerarquia.DISTRITO,
                ZonaGeografica.LITORAL_COSTERO, "Intercuenca Litoral Sechura-Paita-Talara",
                -5.0044, -81.0575, 45.0, 2.8, 0.90, 15900, true, true));
        registrarDistrito(arbol, tablaHash, "200500", prov, false, new EntidadTerritorial(
                "200505", "La Huaca", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Chira",
                -4.9114, -80.9600, 22.0, 1.5, 0.65, 13400, false, true));
        registrarDistrito(arbol, tablaHash, "200500", prov, false, new EntidadTerritorial(
                "200506", "Tamarindo", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Chira",
                -4.8756, -80.9767, 17.0, 1.4, 0.68, 5200, false, false));
        registrarDistrito(arbol, tablaHash, "200500", prov, false, new EntidadTerritorial(
                "200507", "Vichayal", NivelJerarquia.DISTRITO,
                ZonaGeografica.LITORAL_COSTERO, "Cuenca Río Chira",
                -4.8794, -81.0736, 40.0, 2.0, 0.85, 6100, false, false));
    }

    private static void poblarProvinciaSullana(ArbolJerarquicoPiura arbol, TablaHashNodos tablaHash) {
        String prov = "Sullana";
        registrarProvincia(arbol, tablaHash, new EntidadTerritorial(
                "200600", prov, NivelJerarquia.PROVINCIA,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Chira",
                -4.9039, -80.6853, 60.0, 2.0, 0.30, 0, true, true
        ));

        registrarDistrito(arbol, tablaHash, "200600", prov, true, new EntidadTerritorial(
                "200601", "Sullana", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Chira",
                -4.9039, -80.6853, 60.0, 1.8, 0.28, 181200, true, true));
        registrarDistrito(arbol, tablaHash, "200600", prov, false, new EntidadTerritorial(
                "200602", "Bellavista", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Chira",
                -4.8925, -80.6789, 59.0, 1.6, 0.28, 41200, false, true));
        registrarDistrito(arbol, tablaHash, "200600", prov, false, new EntidadTerritorial(
                "200603", "Ignacio Escudero", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Chira",
                -4.8475, -80.8697, 35.0, 1.5, 0.48, 21900, false, true));
        registrarDistrito(arbol, tablaHash, "200600", prov, false, new EntidadTerritorial(
                "200604", "Lancones", NivelJerarquia.DISTRITO,
                ZonaGeografica.PIEDEMONTE_VALLE_ALTO, "Cuenca Río Chira",
                -4.6392, -80.4408, 118.0, 6.2, 0.20, 13400, true, false));
        registrarDistrito(arbol, tablaHash, "200600", prov, false, new EntidadTerritorial(
                "200605", "Marcavelica", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Chira",
                -4.8781, -80.7031, 48.0, 2.2, 0.34, 31900, true, false));
        registrarDistrito(arbol, tablaHash, "200600", prov, false, new EntidadTerritorial(
                "200606", "Miguel Checa", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Chira",
                -4.8922, -80.7794, 41.0, 1.7, 0.40, 10200, false, false));
        registrarDistrito(arbol, tablaHash, "200600", prov, false, new EntidadTerritorial(
                "200607", "Querecotillo", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Chira",
                -4.8389, -80.6461, 65.0, 2.0, 0.27, 28600, true, false));
        registrarDistrito(arbol, tablaHash, "200600", prov, false, new EntidadTerritorial(
                "200608", "Salitral", NivelJerarquia.DISTRITO,
                ZonaGeografica.VALLE_BAJO_CUENCA, "Cuenca Río Chira",
                -4.8572, -80.6808, 62.0, 1.9, 0.29, 7300, false, false));
    }

    private static void poblarProvinciaTalara(ArbolJerarquicoPiura arbol, TablaHashNodos tablaHash) {
        String prov = "Talara";
        registrarProvincia(arbol, tablaHash, new EntidadTerritorial(
                "200700", prov, NivelJerarquia.PROVINCIA,
                ZonaGeografica.LITORAL_COSTERO, "Intercuenca Litoral Sechura-Paita-Talara",
                -4.5772, -81.2719, 15.0, 4.5, 0.92, 0, true, true
        ));

        registrarDistrito(arbol, tablaHash, "200700", prov, false, new EntidadTerritorial(
                "200701", "Pariñas", NivelJerarquia.DISTRITO,
                ZonaGeografica.LITORAL_COSTERO, "Intercuenca Litoral Sechura-Paita-Talara",
                -4.5772, -81.2719, 15.0, 4.0, 0.95, 104500, true, true));
        registrarDistrito(arbol, tablaHash, "200700", prov, false, new EntidadTerritorial(
                "200702", "El Alto", NivelJerarquia.DISTRITO,
                ZonaGeografica.LITORAL_COSTERO, "Intercuenca Litoral Sechura-Paita-Talara",
                -4.2683, -81.2167, 275.0, 6.5, 0.85, 8800, true, false));
        registrarDistrito(arbol, tablaHash, "200700", prov, false, new EntidadTerritorial(
                "200703", "La Brea", NivelJerarquia.DISTRITO,
                ZonaGeografica.LITORAL_COSTERO, "Intercuenca Litoral Sechura-Paita-Talara",
                -4.6850, -81.2428, 30.0, 4.2, 0.90, 13400, true, true));
        registrarDistrito(arbol, tablaHash, "200700", prov, false, new EntidadTerritorial(
                "200704", "Lobitos", NivelJerarquia.DISTRITO,
                ZonaGeografica.LITORAL_COSTERO, "Intercuenca Litoral Sechura-Paita-Talara",
                -4.4556, -81.2817, 18.0, 3.8, 0.96, 1700, true, false));
        registrarDistrito(arbol, tablaHash, "200700", prov, false, new EntidadTerritorial(
                "200705", "Los Órganos", NivelJerarquia.DISTRITO,
                ZonaGeografica.LITORAL_COSTERO, "Intercuenca Litoral Sechura-Paita-Talara",
                -4.1786, -81.1292, 12.0, 5.2, 0.97, 11700, true, false));
        registrarDistrito(arbol, tablaHash, "200700", prov, false, new EntidadTerritorial(
                "200706", "Máncora", NivelJerarquia.DISTRITO,
                ZonaGeografica.LITORAL_COSTERO, "Intercuenca Litoral Sechura-Paita-Talara",
                -4.1039, -81.0453, 8.0, 6.0, 0.98, 14600, true, true));
    }

    private static void poblarProvinciaSechura(ArbolJerarquicoPiura arbol, TablaHashNodos tablaHash) {
        String prov = "Sechura";
        registrarProvincia(arbol, tablaHash, new EntidadTerritorial(
                "200800", prov, NivelJerarquia.PROVINCIA,
                ZonaGeografica.LITORAL_COSTERO, "Intercuenca Litoral Sechura-Paita-Talara",
                -5.5575, -80.8222, 11.0, 1.0, 0.80, 0, false, true
        ));

        registrarDistrito(arbol, tablaHash, "200800", prov, true, new EntidadTerritorial(
                "200801", "Sechura", NivelJerarquia.DISTRITO,
                ZonaGeografica.LITORAL_COSTERO, "Intercuenca Litoral Sechura-Paita-Talara",
                -5.5575, -80.8222, 11.0, 0.8, 0.86, 51200, false, true));
        registrarDistrito(arbol, tablaHash, "200800", prov, false, new EntidadTerritorial(
                "200802", "Bellavista de la Unión", NivelJerarquia.DISTRITO,
                ZonaGeografica.PLANICIE_DESERTICA, "Cuenca Río Piura",
                -5.4369, -80.7497, 13.0, 0.6, 0.62, 5200, false, true));
        registrarDistrito(arbol, tablaHash, "200800", prov, false, new EntidadTerritorial(
                "200803", "Bernal", NivelJerarquia.DISTRITO,
                ZonaGeografica.PLANICIE_DESERTICA, "Cuenca Río Piura",
                -5.4508, -80.7492, 14.0, 0.7, 0.64, 7300, false, true));
        registrarDistrito(arbol, tablaHash, "200800", prov, false, new EntidadTerritorial(
                "200804", "Cristo Nos Valga", NivelJerarquia.DISTRITO,
                ZonaGeografica.PLANICIE_DESERTICA, "Cuenca Río Piura",
                -5.4839, -80.7686, 12.0, 0.6, 0.68, 4900, false, true));
        registrarDistrito(arbol, tablaHash, "200800", prov, false, new EntidadTerritorial(
                "200805", "Rinconada Llicuar", NivelJerarquia.DISTRITO,
                ZonaGeografica.PLANICIE_DESERTICA, "Cuenca Río Piura",
                -5.4247, -80.7647, 13.0, 0.6, 0.66, 3600, false, false));
        registrarDistrito(arbol, tablaHash, "200800", prov, false, new EntidadTerritorial(
                "200806", "Vice", NivelJerarquia.DISTRITO,
                ZonaGeografica.LITORAL_COSTERO, "Intercuenca Litoral Sechura-Paita-Talara",
                -5.4178, -80.7753, 15.0, 0.8, 0.78, 17400, false, true));
    }

    private static void registrarProvincia(
            ArbolJerarquicoPiura arbol,
            TablaHashNodos tablaHash,
            EntidadTerritorial provincia) {
        NodoArbolTerritorial nodo = arbol.insertarProvincia(provincia);
        if (tablaHash != null) {
            tablaHash.insertar(provincia.getCodigoUbigeo(), nodo);
            tablaHash.insertar("Provincia " + provincia.getNombre(), nodo);
            tablaHash.insertar("PROV:" + provincia.getNombre(), nodo);
            if (!tablaHash.contieneClave(provincia.getNombre())) {
                tablaHash.insertar(provincia.getNombre(), nodo);
            }
        }
    }

    private static void registrarDistrito(
            ArbolJerarquicoPiura arbol,
            TablaHashNodos tablaHash,
            String ubigeoProvincia,
            String nombreProvincia,
            boolean esHomonomoCapitalProvincial,
            EntidadTerritorial distrito) {
        NodoArbolTerritorial nodo = arbol.insertarDistrito(ubigeoProvincia, distrito);
        if (tablaHash != null) {
            tablaHash.insertar(distrito.getCodigoUbigeo(), nodo);
            tablaHash.insertar(distrito.getNombre() + " (" + nombreProvincia + ")", nodo);

            // Para capitales homónimas (ej. Piura, Paita, Sullana), el nombre simple apunta al distrito
            // mientras que "Provincia <Nombre>" apunta a la provincia. Para Salitral, el primero
            // (Morropón) conserva el nombre simple y el segundo (Sullana) se desambigua.
            if (esHomonomoCapitalProvincial || !tablaHash.contieneClave(distrito.getNombre())) {
                tablaHash.insertar(distrito.getNombre(), nodo);
            }
        }
    }
}
