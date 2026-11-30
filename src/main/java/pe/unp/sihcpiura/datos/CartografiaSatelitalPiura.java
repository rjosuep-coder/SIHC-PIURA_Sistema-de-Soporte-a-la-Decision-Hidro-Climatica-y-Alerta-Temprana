package pe.unp.sihcpiura.datos;

import java.awt.Polygon;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;

/**
 * Cargador y proyector cartográfico en Java puro (sin colecciones estándar) para los
 * polígonos oficiales INEI de Piura (1 Región, 8 Provincias y 65 Distritos) y las imágenes
 * satelitales con relieve topográfico sombreado generadas en {@code src/main/resources/mapas/}.
 *
 * @author RJp
 */
public final class CartografiaSatelitalPiura {

    private static final String RUTA_RECURSO_POLIGONOS = "/mapas/poligonos_piura_inei.txt";
    private static final String RUTA_ARCHIVO_MAPAS = "src/main/resources/mapas/";

    /**
     * Caja delimitadora geográfica inmutable en grados decimales WGS84.
     *
     * @author RJp
     */
    public static final class LimitesGeograficos {

        private final double minLat;
        private final double maxLat;
        private final double minLon;
        private final double maxLon;

        /**
         * Construye límites geográficos.
         *
         * @param minLat latitud mínima (sur).
         * @param maxLat latitud máxima (norte).
         * @param minLon longitud mínima (oeste).
         * @param maxLon longitud máxima (este).
         */
        public LimitesGeograficos(double minLat, double maxLat, double minLon, double maxLon) {
            this.minLat = minLat;
            this.maxLat = maxLat;
            this.minLon = minLon;
            this.maxLon = maxLon;
        }

        public double getMinLat() {
            return minLat;
        }

        public double getMaxLat() {
            return maxLat;
        }

        public double getMinLon() {
            return minLon;
        }

        public double getMaxLon() {
            return maxLon;
        }
    }

    /**
     * Polígono territorial (o multipolígono de anillos) de una Región, Provincia o Distrito.
     *
     * @author RJp
     */
    public static final class PoligonoTerritorial {

        private final String ubigeo;
        private final String nivel;
        private final String nombre;
        private final LimitesGeograficos limites;
        private final double[][] anillosLat;
        private final double[][] anillosLon;

        /**
         * Crea un polígono territorial con uno o más anillos de vértices.
         *
         * @param ubigeo código UBIGEO.
         * @param nivel nivel jerárquico textual ({@code REGION}, {@code PROVINCIA}, {@code DISTRITO}).
         * @param nombre nombre del territorio.
         * @param limites límites geográficos del polígono.
         * @param anillosLat arreglo de latitudes por anillo.
         * @param anillosLon arreglo de longitudes por anillo.
         */
        public PoligonoTerritorial(
                String ubigeo,
                String nivel,
                String nombre,
                LimitesGeograficos limites,
                double[][] anillosLat,
                double[][] anillosLon) {
            this.ubigeo = ubigeo;
            this.nivel = nivel;
            this.nombre = nombre;
            this.limites = limites;
            this.anillosLat = anillosLat;
            this.anillosLon = anillosLon;
        }

        public String getUbigeo() {
            return ubigeo;
        }

        public String getNivel() {
            return nivel;
        }

        public String getNombre() {
            return nombre;
        }

        public LimitesGeograficos getLimites() {
            return limites;
        }

        public int getCantidadAnillos() {
            return anillosLat.length;
        }

        public double[][] getAnillosLat() {
            return anillosLat;
        }

        public double[][] getAnillosLon() {
            return anillosLon;
        }

        /**
         * Calcula la latitud media aproximada del anillo principal del polígono.
         *
         * @return latitud del centroide en grados decimales.
         */
        public double obtenerLatCentroide() {
            if (anillosLat.length == 0 || anillosLat[0].length == 0) {
                return 0.5 * (limites.getMinLat() + limites.getMaxLat());
            }
            double suma = 0.0;
            for (int i = 0; i < anillosLat[0].length; i++) {
                suma += anillosLat[0][i];
            }
            return suma / anillosLat[0].length;
        }

        /**
         * Calcula la longitud media aproximada del anillo principal del polígono.
         *
         * @return longitud del centroide en grados decimales.
         */
        public double obtenerLonCentroide() {
            if (anillosLon.length == 0 || anillosLon[0].length == 0) {
                return 0.5 * (limites.getMinLon() + limites.getMaxLon());
            }
            double suma = 0.0;
            for (int i = 0; i < anillosLon[0].length; i++) {
                suma += anillosLon[0][i];
            }
            return suma / anillosLon[0].length;
        }
    }

    // Almacenamiento fijo propio con arreglos primitivos
    private final String[] clavesMapa = new String[16];
    private final LimitesGeograficos[] limitesMapa = new LimitesGeograficos[16];
    private final BufferedImage[] imagenesMapa = new BufferedImage[16];
    private int cantidadMapas = 0;

    private PoligonoTerritorial[] poligonos = new PoligonoTerritorial[96];
    private int cantidadPoligonos = 0;

    /**
     * Carga los límites, imágenes satelitales y polígonos oficiales de Piura desde recursos
     * del classpath o desde {@code src/main/resources/mapas/}.
     */
    public CartografiaSatelitalPiura() {
        cargarCartografia();
    }

    private void cargarCartografia() {
        try (InputStream flujo = abrirRecurso(RUTA_RECURSO_POLIGONOS, "poligonos_piura_inei.txt")) {
            if (flujo == null) {
                return;
            }
            try (BufferedReader lector = new BufferedReader(new InputStreamReader(flujo, StandardCharsets.UTF_8))) {
                String linea;
                while ((linea = lector.readLine()) != null) {
                    String limpia = linea.trim();
                    if (limpia.isEmpty() || limpia.startsWith("#")) {
                        continue;
                    }
                    if (limpia.startsWith("MAPA|")) {
                        procesarLineaMapa(limpia);
                    } else if (limpia.startsWith("POLIGONO|")) {
                        procesarLineaPoligono(limpia);
                    }
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Error al cargar cartografía satelital de Piura: " + ex.getMessage(), ex);
        }
    }

    private void procesarLineaMapa(String linea) throws IOException {
        String[] partes = dividirCaracter(linea, '|');
        if (partes.length < 7) {
            return;
        }
        String clave = partes[1].trim();
        String nombrePng = partes[2].trim();
        double minLat = Double.parseDouble(partes[3].trim());
        double maxLat = Double.parseDouble(partes[4].trim());
        double minLon = Double.parseDouble(partes[5].trim());
        double maxLon = Double.parseDouble(partes[6].trim());

        BufferedImage img = null;
        try (InputStream imgStream = abrirRecurso("/mapas/" + nombrePng, nombrePng)) {
            if (imgStream != null) {
                img = ImageIO.read(imgStream);
            }
        }
        if (cantidadMapas < clavesMapa.length) {
            clavesMapa[cantidadMapas] = clave;
            limitesMapa[cantidadMapas] = new LimitesGeograficos(minLat, maxLat, minLon, maxLon);
            imagenesMapa[cantidadMapas] = img;
            cantidadMapas++;
        }
    }

    private void procesarLineaPoligono(String linea) {
        String[] partes = dividirCaracter(linea, '|');
        if (partes.length < 9) {
            return;
        }
        String ubigeo = partes[1].trim();
        String nivel = partes[2].trim();
        String nombre = partes[3].trim();
        double minLat = Double.parseDouble(partes[4].trim());
        double maxLat = Double.parseDouble(partes[5].trim());
        double minLon = Double.parseDouble(partes[6].trim());
        double maxLon = Double.parseDouble(partes[7].trim());

        int numAnillos = partes.length - 8;
        double[][] anillosLat = new double[numAnillos][];
        double[][] anillosLon = new double[numAnillos][];

        for (int a = 0; a < numAnillos; a++) {
            String[] coords = dividirCaracter(partes[8 + a], ';');
            double[] lats = new double[coords.length];
            double[] lons = new double[coords.length];
            int validos = 0;
            for (int p = 0; p < coords.length; p++) {
                String par = coords[p].trim();
                int coma = par.indexOf(',');
                if (coma > 0) {
                    lats[validos] = Double.parseDouble(par.substring(0, coma));
                    lons[validos] = Double.parseDouble(par.substring(coma + 1));
                    validos++;
                }
            }
            if (validos == coords.length) {
                anillosLat[a] = lats;
                anillosLon[a] = lons;
            } else {
                double[] latsRec = new double[validos];
                double[] lonsRec = new double[validos];
                for (int k = 0; k < validos; k++) {
                    latsRec[k] = lats[k];
                    lonsRec[k] = lons[k];
                }
                anillosLat[a] = latsRec;
                anillosLon[a] = lonsRec;
            }
        }

        if (cantidadPoligonos >= poligonos.length) {
            PoligonoTerritorial[] nuevo = new PoligonoTerritorial[poligonos.length * 2];
            for (int i = 0; i < poligonos.length; i++) {
                nuevo[i] = poligonos[i];
            }
            poligonos = nuevo;
        }
        poligonos[cantidadPoligonos] = new PoligonoTerritorial(
                ubigeo, nivel, nombre,
                new LimitesGeograficos(minLat, maxLat, minLon, maxLon),
                anillosLat, anillosLon);
        cantidadPoligonos++;
    }

    private static InputStream abrirRecurso(String rutaClasspath, String nombreArchivo) throws IOException {
        InputStream stream = CartografiaSatelitalPiura.class.getResourceAsStream(rutaClasspath);
        if (stream != null) {
            return stream;
        }
        File archivoLocal = new File(RUTA_ARCHIVO_MAPAS + nombreArchivo);
        if (archivoLocal.exists() && archivoLocal.isFile()) {
            return new FileInputStream(archivoLocal);
        }
        return null;
    }

    /**
     * Proyecta una coordenada geográfica WGS84 a píxeles de pantalla usando proyección
     * Web Mercator exacta, coincidente con las imágenes satelitales Esri recortadas.
     *
     * @param lat latitud en grados decimales.
     * @param lon longitud en grados decimales.
     * @param minLat latitud inferior del lienzo.
     * @param maxLat latitud superior del lienzo.
     * @param minLon longitud izquierda del lienzo.
     * @param maxLon longitud derecha del lienzo.
     * @param anchoPx ancho disponible en píxeles.
     * @param altoPx alto disponible en píxeles.
     * @return arreglo de 2 enteros {@code [pixelX, pixelY]}.
     */
    public static int[] latLonAPixel(
            double lat,
            double lon,
            double minLat,
            double maxLat,
            double minLon,
            double maxLon,
            int anchoPx,
            int altoPx) {
        double fx = (lon - minLon) / Math.max(1e-9, maxLon - minLon);
        double mercMin = latAMercatorY(minLat);
        double mercMax = latAMercatorY(maxLat);
        double mercVal = latAMercatorY(lat);
        double fy = (mercMax - mercVal) / Math.max(1e-9, mercMax - mercMin);

        int px = (int) Math.round(fx * anchoPx);
        int py = (int) Math.round(fy * altoPx);
        return new int[]{px, py};
    }

    private static double latAMercatorY(double lat) {
        double rad = Math.toRadians(Math.max(-85.0, Math.min(85.0, lat)));
        return Math.log(Math.tan(rad) + 1.0 / Math.cos(rad));
    }

    /**
     * Construye un {@link Polygon} AWT proyectando un anillo de vértices a coordenadas de pantalla.
     *
     * @param lats arreglo de latitudes del anillo.
     * @param lons arreglo de longitudes del anillo.
     * @param minLat latitud mínima del visor.
     * @param maxLat latitud máxima del visor.
     * @param minLon longitud mínima del visor.
     * @param maxLon longitud máxima del visor.
     * @param anchoPx ancho del visor en píxeles.
     * @param altoPx alto del visor en píxeles.
     * @return polígono proyectado en pantalla.
     */
    public static Polygon construirPoligonoPantalla(
            double[] lats,
            double[] lons,
            double minLat,
            double maxLat,
            double minLon,
            double maxLon,
            int anchoPx,
            int altoPx) {
        Polygon poli = new Polygon();
        int n = Math.min(lats.length, lons.length);
        for (int i = 0; i < n; i++) {
            int[] pt = latLonAPixel(lats[i], lons[i], minLat, maxLat, minLon, maxLon, anchoPx, altoPx);
            poli.addPoint(pt[0], pt[1]);
        }
        return poli;
    }

    /**
     * Construye todos los polígonos proyectados en pantalla de un territorio (soporta multipolígonos).
     *
     * @param territorio polígono territorial cargado.
     * @param vista límites geográficos de la vista actual.
     * @param anchoPx ancho de la vista en píxeles.
     * @param altoPx alto de la vista en píxeles.
     * @return arreglo de polígonos AWT proyectados.
     */
    public static Polygon[] construirPoligonosPantalla(
            PoligonoTerritorial territorio,
            LimitesGeograficos vista,
            int anchoPx,
            int altoPx) {
        if (territorio == null || vista == null) {
            return new Polygon[0];
        }
        int anillos = territorio.getCantidadAnillos();
        Polygon[] resultado = new Polygon[anillos];
        for (int i = 0; i < anillos; i++) {
            resultado[i] = construirPoligonoPantalla(
                    territorio.getAnillosLat()[i],
                    territorio.getAnillosLon()[i],
                    vista.getMinLat(),
                    vista.getMaxLat(),
                    vista.getMinLon(),
                    vista.getMaxLon(),
                    anchoPx,
                    altoPx);
        }
        return resultado;
    }

    /**
     * Verifica si un punto en pantalla {@code (mouseX, mouseY)} cae dentro de alguno de los polígonos.
     *
     * @param poligonos arreglo de polígonos AWT.
     * @param mouseX coordenada X del puntero.
     * @param mouseY coordenada Y del puntero.
     * @return {@code true} si el punto está contenido en el territorio.
     */
    public static boolean contienePunto(Polygon[] poligonos, int mouseX, int mouseY) {
        if (poligonos == null) {
            return false;
        }
        for (int i = 0; i < poligonos.length; i++) {
            if (poligonos[i] != null && poligonos[i].contains(mouseX, mouseY)) {
                return true;
            }
        }
        return false;
    }

    public BufferedImage obtenerImagenMapa(String claveUbigeo) {
        for (int i = 0; i < cantidadMapas; i++) {
            if (clavesMapa[i].equalsIgnoreCase(claveUbigeo)) {
                return imagenesMapa[i];
            }
        }
        return null;
    }

    public LimitesGeograficos obtenerLimitesMapa(String claveUbigeo) {
        for (int i = 0; i < cantidadMapas; i++) {
            if (clavesMapa[i].equalsIgnoreCase(claveUbigeo)) {
                return limitesMapa[i];
            }
        }
        return null;
    }

    public PoligonoTerritorial obtenerPoligono(String ubigeo) {
        if (ubigeo == null) {
            return null;
        }
        for (int i = 0; i < cantidadPoligonos; i++) {
            if (poligonos[i].getUbigeo().equalsIgnoreCase(ubigeo.trim())) {
                return poligonos[i];
            }
        }
        return null;
    }

    public int contarPoligonosCargados() {
        return cantidadPoligonos;
    }

    public int contarPoligonosPorNivel(String nivel) {
        int c = 0;
        for (int i = 0; i < cantidadPoligonos; i++) {
            if (poligonos[i].getNivel().equalsIgnoreCase(nivel)) {
                c++;
            }
        }
        return c;
    }

    public int contarImagenesCargadas() {
        int c = 0;
        for (int i = 0; i < cantidadMapas; i++) {
            if (imagenesMapa[i] != null) {
                c++;
            }
        }
        return c;
    }

    private static String[] dividirCaracter(String texto, char separador) {
        int conteo = 1;
        for (int i = 0; i < texto.length(); i++) {
            if (texto.charAt(i) == separador) {
                conteo++;
            }
        }
        String[] resultado = new String[conteo];
        int inicio = 0;
        int idx = 0;
        for (int i = 0; i < texto.length(); i++) {
            if (texto.charAt(i) == separador) {
                resultado[idx++] = texto.substring(inicio, i);
                inicio = i + 1;
            }
        }
        resultado[idx] = texto.substring(inicio);
        return resultado;
    }
}
