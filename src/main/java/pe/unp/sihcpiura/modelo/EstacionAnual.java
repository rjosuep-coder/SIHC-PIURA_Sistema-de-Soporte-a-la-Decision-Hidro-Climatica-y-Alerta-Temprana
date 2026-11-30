package pe.unp.sihcpiura.modelo;

/**
 * Estaciones del año correspondientes al Hemisferio Sur y al régimen hidro-climático
 * de la Región Piura, incluyendo utilidades para mapeo mensual (1 a 12).
 *
 * @author RJp
 */
public enum EstacionAnual {

    VERANO("Verano", 1, 2, 3),
    OTONO("Otoño", 4, 5, 6),
    INVIERNO("Invierno", 7, 8, 9),
    PRIMAVERA("Primavera", 10, 11, 12);

    private static final String[] NOMBRES_MESES = {
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    };

    private static final int[] DIAS_MES = {
        31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31
    };

    private final String etiqueta;
    private final int mesInicio;
    private final int mesCentral;
    private final int mesFin;

    EstacionAnual(String etiqueta, int mesInicio, int mesCentral, int mesFin) {
        this.etiqueta = etiqueta;
        this.mesInicio = mesInicio;
        this.mesCentral = mesCentral;
        this.mesFin = mesFin;
    }

    /**
     * Obtiene el nombre en español de la estación anual.
     *
     * @return nombre legible de la estación.
     */
    public String getEtiqueta() {
        return etiqueta;
    }

    /**
     * Obtiene el primer mes comprendido por la estación.
     *
     * @return número de mes inicial (1 a 12).
     */
    public int getMesInicio() {
        return mesInicio;
    }

    /**
     * Obtiene el mes central de la estación.
     *
     * @return número de mes central (1 a 12).
     */
    public int getMesCentral() {
        return mesCentral;
    }

    /**
     * Obtiene el último mes comprendido por la estación.
     *
     * @return número de mes final (1 a 12).
     */
    public int getMesFin() {
        return mesFin;
    }

    /**
     * Indica si el número de mes especificado pertenece a esta estación.
     *
     * @param mes número de mes entre 1 y 12.
     * @return {@code true} si el mes forma parte de esta estación.
     */
    public boolean contieneMes(int mes) {
        validarMes(mes);
        return mes == mesInicio || mes == mesCentral || mes == mesFin;
    }

    /**
     * Determina la estación anual en el Hemisferio Sur / Región Piura a partir del número de mes.
     *
     * @param mes número de mes entre 1 (Enero) y 12 (Diciembre).
     * @return estación correspondiente al mes ingresado.
     */
    public static EstacionAnual desdeMes(int mes) {
        validarMes(mes);
        if (mes <= 3) {
            return VERANO;
        }
        if (mes <= 6) {
            return OTONO;
        }
        if (mes <= 9) {
            return INVIERNO;
        }
        return PRIMAVERA;
    }

    /**
     * Devuelve el nombre completo en español del mes indicado.
     *
     * @param mes número de mes entre 1 y 12.
     * @return nombre del mes en español.
     */
    public static String obtenerNombreMes(int mes) {
        validarMes(mes);
        return NOMBRES_MESES[mes - 1];
    }

    /**
     * Devuelve la cantidad estándar de días del mes indicado (sin año bisiesto).
     *
     * @param mes número de mes entre 1 y 12.
     * @return días del mes (28, 30 o 31).
     */
    public static int diasEnMes(int mes) {
        validarMes(mes);
        return DIAS_MES[mes - 1];
    }

    /**
     * Determina la estación astronómica real del Hemisferio Sur / Región Piura
     * según el día y mes calendario exacto.
     * <ul>
     *   <li>Verano: 21 de Diciembre al 20 de Marzo.</li>
     *   <li>Otoño: 21 de Marzo al 20 de Junio.</li>
     *   <li>Invierno: 21 de Junio al 22 de Septiembre.</li>
     *   <li>Primavera: 23 de Septiembre al 20 de Diciembre.</li>
     * </ul>
     *
     * @param dia día del mes (se ajusta al rango válido del mes).
     * @param mes número de mes entre 1 y 12.
     * @return estación correspondiente a la fecha dada.
     */
    public static EstacionAnual desdeFecha(int dia, int mes) {
        validarMes(mes);
        int maxDias = diasEnMes(mes);
        int d = Math.max(1, Math.min(maxDias, dia));
        if ((mes == 12 && d >= 21) || mes == 1 || mes == 2 || (mes == 3 && d <= 20)) {
            return VERANO;
        }
        if ((mes == 3 && d >= 21) || mes == 4 || mes == 5 || (mes == 6 && d <= 20)) {
            return OTONO;
        }
        if ((mes == 6 && d >= 21) || mes == 7 || mes == 8 || (mes == 9 && d <= 22)) {
            return INVIERNO;
        }
        return PRIMAVERA;
    }

    /**
     * Avanza una fecha calendario {@code (diaInicio, mesInicio)} exactamente {@code diasTranscurridos} días.
     * Para {@code diasTranscurridos == 0} (Día 1), devuelve la fecha de inicio normalizada.
     *
     * @param diaInicio día inicial (1..31).
     * @param mesInicio mes inicial (1..12).
     * @param diasTranscurridos días a avanzar (&gt;= 0).
     * @return arreglo de 2 enteros {@code [diaActual, mesActual]}.
     */
    public static int[] avanzarFecha(int diaInicio, int mesInicio, int diasTranscurridos) {
        validarMes(mesInicio);
        int m = mesInicio;
        int d = Math.max(1, Math.min(diasEnMes(m), diaInicio));
        int restantes = Math.max(0, diasTranscurridos);
        while (restantes > 0) {
            int maxMes = diasEnMes(m);
            int faltanEnMes = maxMes - d;
            if (restantes <= faltanEnMes) {
                d += restantes;
                restantes = 0;
            } else {
                restantes -= (faltanEnMes + 1);
                m++;
                if (m > 12) {
                    m = 1;
                }
                d = 1;
            }
        }
        return new int[]{d, m};
    }

    /**
     * Formatea una fecha corta en español (p. ej. {@code "18 de Marzo"}).
     *
     * @param dia día del mes.
     * @param mes mes (1..12).
     * @return cadena de fecha legible.
     */
    public static String formatearFechaCorta(int dia, int mes) {
        validarMes(mes);
        int d = Math.max(1, Math.min(diasEnMes(mes), dia));
        return d + " de " + obtenerNombreMes(mes);
    }

    /**
     * Construye el resumen legible de fecha de inicio, mes y estación astronómica real.
     *
     * @param dia día de inicio.
     * @param mes mes de inicio (1..12).
     * @return texto con formato {@code "Inicio: 18 de Marzo | Mes: Marzo | Estación: Verano"}.
     */
    public static String formatearResumenFechaEstacion(int dia, int mes) {
        validarMes(mes);
        int d = Math.max(1, Math.min(diasEnMes(mes), dia));
        EstacionAnual est = desdeFecha(d, mes);
        return "Inicio: " + d + " de " + obtenerNombreMes(mes)
                + " | Mes: " + obtenerNombreMes(mes)
                + " | Estación: " + est.getEtiqueta();
    }

    /**
     * Retorna la fecha astronómica oficial de inicio de la estación en el Perú.
     *
     * @param est estación anual.
     * @return arreglo {@code {dia, mes}} de inicio de estación.
     */
    public static int[] fechaInicioPorEstacion(EstacionAnual est) {
        if (est == null) {
            return new int[]{21, 12};
        }
        switch (est) {
            case VERANO:
                return new int[]{21, 12};
            case OTONO:
                return new int[]{21, 3};
            case INVIERNO:
                return new int[]{21, 6};
            case PRIMAVERA:
                return new int[]{23, 9};
            default:
                return new int[]{21, 12};
        }
    }

    private static void validarMes(int mes) {
        if (mes < 1 || mes > 12) {
            throw new IllegalArgumentException("El mes debe estar comprendido entre 1 y 12. Valor recibido: " + mes);
        }
    }

    @Override
    public String toString() {
        return etiqueta;
    }
}
