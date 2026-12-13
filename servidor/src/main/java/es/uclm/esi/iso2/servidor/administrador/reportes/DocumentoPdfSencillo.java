package es.uclm.esi.iso2.servidor.administrador.reportes;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Escribe un PDF 1.4 de texto, sin bibliotecas externas (el proyecto no tiene ninguna para PDF). Usa las fuentes
 * estándar Courier (texto, de ancho fijo para que las columnas queden alineadas) y Helvetica-Bold (títulos)
 * con la codificación WinAnsi, así que las tildes y la ñ se ven bien y
 * cualquier visor lo abre. Reparte las líneas en páginas A4 y corta las que no caben de ancho.
 */
final class DocumentoPdfSencillo {

    /** Una línea del documento: texto, si va en negrita y su tamaño en puntos. */
    record Linea(String texto, boolean negrita, int tamano) {
    }

    static final int ANCHO_PAGINA = 595;
    static final int ALTO_PAGINA = 842;
    private static final int MARGEN = 50;
    private static final double INTERLINEADO = 1.4;
    /** Caracteres por línea a 9 puntos que caben en el ancho útil (cada carácter de Courier mide 5,4 puntos). */
    static final int MAX_CARACTERES = 90;

    private static final Charset WIN_ANSI = Charset.isSupported("windows-1252")
            ? Charset.forName("windows-1252") : StandardCharsets.ISO_8859_1;

    private final List<Linea> lineas = new ArrayList<>();

    void titulo(String texto) {
        lineas.add(new Linea(texto, true, 16));
    }

    void apartado(String texto) {
        lineas.add(new Linea("", false, 10));
        lineas.add(new Linea(texto, true, 12));
    }

    void texto(String texto) {
        String t = texto == null ? "" : texto;
        do {
            int corte = Math.min(t.length(), MAX_CARACTERES);
            lineas.add(new Linea(t.substring(0, corte), false, 9));
            t = t.substring(corte);
        } while (!t.isEmpty());
    }

    /** Las páginas: cada una, la lista de líneas que caben en su alto. */
    List<List<Linea>> paginas() {
        List<List<Linea>> paginas = new ArrayList<>();
        List<Linea> actual = new ArrayList<>();
        double alto = 0;
        double disponible = ALTO_PAGINA - 2.0 * MARGEN;
        for (Linea l : lineas) {
            double altoLinea = l.tamano() * INTERLINEADO;
            if (alto + altoLinea > disponible && !actual.isEmpty()) {
                paginas.add(actual);
                actual = new ArrayList<>();
                alto = 0;
            }
            actual.add(l);
            alto += altoLinea;
        }
        paginas.add(actual);
        return paginas;
    }

    byte[] generar() {
        List<List<Linea>> paginas = paginas();
        int n = paginas.size();
        // Objetos: 1 catálogo, 2 árbol de páginas, 3 y 4 fuentes, y por cada página su objeto y su contenido
        List<byte[]> objetos = new ArrayList<>();
        objetos.add(ascii("<< /Type /Catalog /Pages 2 0 R >>"));
        StringBuilder hijos = new StringBuilder();
        for (int i = 0; i < n; i++) {
            hijos.append(5 + 2 * i).append(" 0 R ");
        }
        objetos.add(ascii("<< /Type /Pages /Kids [" + hijos.toString().strip() + "] /Count " + n + " >>"));
        objetos.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Courier /Encoding /WinAnsiEncoding >>"));
        objetos.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>"));
        for (int i = 0; i < n; i++) {
            byte[] contenido = contenidoPagina(paginas.get(i), i + 1, n);
            objetos.add(ascii("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 " + ANCHO_PAGINA + " " + ALTO_PAGINA
                    + "] /Resources << /Font << /F1 3 0 R /F2 4 0 R >> >> /Contents " + (6 + 2 * i) + " 0 R >>"));
            ByteArrayOutputStream flujo = new ByteArrayOutputStream();
            escribir(flujo, ascii("<< /Length " + contenido.length + " >>\nstream\n"));
            escribir(flujo, contenido);
            escribir(flujo, ascii("\nendstream"));
            objetos.add(flujo.toByteArray());
        }

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        escribir(pdf, ascii("%PDF-1.4\n"));
        escribir(pdf, new byte[] {'%', (byte) 0xE2, (byte) 0xE3, (byte) 0xCF, (byte) 0xD3, '\n'});
        List<Integer> posiciones = new ArrayList<>();
        for (int i = 0; i < objetos.size(); i++) {
            posiciones.add(pdf.size());
            escribir(pdf, ascii((i + 1) + " 0 obj\n"));
            escribir(pdf, objetos.get(i));
            escribir(pdf, ascii("\nendobj\n"));
        }
        int inicioXref = pdf.size();
        StringBuilder xref = new StringBuilder("xref\n0 " + (objetos.size() + 1) + "\n0000000000 65535 f \n");
        for (int posicion : posiciones) {
            xref.append(String.format("%010d 00000 n \n", posicion));
        }
        xref.append("trailer\n<< /Size ").append(objetos.size() + 1).append(" /Root 1 0 R >>\nstartxref\n")
                .append(inicioXref).append("\n%%EOF\n");
        escribir(pdf, ascii(xref.toString()));
        return pdf.toByteArray();
    }

    private static byte[] contenidoPagina(List<Linea> lineas, int pagina, int total) {
        ByteArrayOutputStream flujo = new ByteArrayOutputStream();
        double y = ALTO_PAGINA - MARGEN;
        for (Linea l : lineas) {
            y -= l.tamano() * INTERLINEADO;
            if (!l.texto().isEmpty()) {
                escribir(flujo, ascii("BT /" + (l.negrita() ? "F2" : "F1") + " " + l.tamano() + " Tf " + MARGEN + " "
                        + Math.round(y) + " Td ("));
                escribir(flujo, cadena(l.texto()));
                escribir(flujo, ascii(") Tj ET\n"));
            }
        }
        escribir(flujo, ascii("BT /F1 8 Tf " + (ANCHO_PAGINA - MARGEN - 60) + " " + (MARGEN / 2) + " Td ("));
        escribir(flujo, cadena("Página " + pagina + " de " + total));
        escribir(flujo, ascii(") Tj ET"));
        return flujo.toByteArray();
    }

    /** Texto para una cadena PDF entre paréntesis: en WinAnsi y con \, ( y ) escapados. */
    static byte[] cadena(String texto) {
        CharsetEncoder codificador = WIN_ANSI.newEncoder();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        for (char c : texto.toCharArray()) {
            if (c == '\\' || c == '(' || c == ')') {
                bytes.write('\\');
                bytes.write(c);
            } else if (c < 32) {
                bytes.write(' ');
            } else if (codificador.canEncode(c)) {
                escribir(bytes, String.valueOf(c).getBytes(WIN_ANSI));
            } else {
                bytes.write('?');
            }
        }
        return bytes.toByteArray();
    }

    private static byte[] ascii(String texto) {
        return texto.getBytes(StandardCharsets.US_ASCII);
    }

    private static void escribir(ByteArrayOutputStream salida, byte[] bytes) {
        salida.write(bytes, 0, bytes.length);
    }
}
