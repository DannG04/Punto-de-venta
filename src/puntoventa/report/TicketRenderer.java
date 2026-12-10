package puntoventa.report;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.LineMetrics;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;

/**
 * Dibuja el ticket con Java2D a un ancho dado en puntos (1/72 de pulgada). El mismo dibujo
 * se usa para la vista previa, la imagen PNG y la impresora, así lo impreso es lo que se vio.
 * Con papel angosto (58 mm) cada producto ocupa dos renglones (nombre y "cant x precio");
 * con papel ancho (80 mm) van en columnas.
 */
public final class TicketRenderer implements DibujoTicket {

    public static final double PT_POR_MM = 72 / 25.4;
    /** Con menos ancho imprimible que esto los productos no caben en columnas. */
    static final double ANCHO_MIN_COLUMNAS = 60 * PT_POR_MM;

    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);
    private static final double SEPARACION = 6;
    private static final Pattern FECHA_ISO =
            Pattern.compile("(\\d{4})-(\\d{2})-(\\d{2})(?:[ T](\\d{2}):(\\d{2})(?::\\d{2}(?:\\.\\d+)?)?)?");

    private final double ancho;
    private final boolean angosto;
    private final Font normal, negrita, titulo, total, cursiva, chica;
    private final List<Renglon> renglones = new ArrayList<>();

    public TicketRenderer(TicketData d, double anchoPt) {
        this(anchoPt);
        armar(d);
    }

    private TicketRenderer(double anchoPt) {
        ancho = anchoPt;
        angosto = anchoPt < ANCHO_MIN_COLUMNAS;
        float base = angosto ? 8f : 9f;
        Font f = new Font(Font.SANS_SERIF, Font.PLAIN, 10);
        normal  = f.deriveFont(base);
        negrita = f.deriveFont(Font.BOLD, base);
        titulo  = f.deriveFont(Font.BOLD, base * 1.35f);
        total   = f.deriveFont(Font.BOLD, base * 1.2f);
        cursiva = f.deriveFont(Font.ITALIC, base);
        chica   = f.deriveFont(base * 0.7f);
    }

    /**
     * Hoja para la impresión de prueba: regla en milímetros dentro de un recuadro que debe
     * salir completo, acentos y un ticket de ejemplo.
     */
    public static TicketRenderer paginaPrueba(double anchoPt, String descripcionAncho) {
        TicketRenderer t = new TicketRenderer(anchoPt);
        t.renglones.add(t.new Regla());
        t.espacio(5);
        t.centrado("PRUEBA DE IMPRESIÓN", t.titulo);
        t.centrado(descripcionAncho, t.normal);
        t.centrado("áéíóú ÁÉÍÓÚ ñÑ ü ¿? ¡! $ #", t.normal);
        t.espacio(4);
        t.parrafo("El recuadro de arriba debe salir completo. Si se corta del lado derecho, "
                + "baje el ancho; si sobra papel a la derecha, súbalo.", t.normal);
        t.separador();
        t.armar(ejemplo());
        return t;
    }

    static TicketData ejemplo() {
        TicketData d = new TicketData();
        d.tipo = TipoTicket.VENTA;
        d.empresaNombre = "Mi Negocio";
        d.empresaTel = "555 123 4567";
        d.empresaDireccion = "Av. Principal 123, Centro";
        d.empresaMensaje = "Muchas gracias por su compra.";
        d.idTransaccion = "V0000000001";
        d.fecha = new java.text.SimpleDateFormat("dd/MM/yyyy HH:mm").format(new java.util.Date());
        d.clienteNombre = "Cliente General";
        d.vendedor = "Cajero";
        d.productos.add(new String[]{"1", "Producto de ejemplo con un nombre largo para revisar el ajuste", "2", "$15.50", "$31.00"});
        d.productos.add(new String[]{"2", "Refresco 600 ml", "10", "$18.00", "$180.00"});
        d.subtotal = 211;
        d.total = 211;
        d.formaPago = "Efectivo";
        d.recibido = 250;
        d.cambio = 39;
        return d;
    }

    @Override
    public double ancho() {
        return ancho;
    }

    @Override
    public double alto() {
        double a = 0;
        for (Renglon r : renglones) a += r.alto();
        return a;
    }

    public boolean esAngosto() {
        return angosto;
    }

    @Override
    public void dibujar(Graphics2D g) {
        Graphics2D g2 = (Graphics2D) g.create();
        // Mismas métricas con las que se midió (FRC fraccional), para que los anchos cuadren
        g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setColor(Color.BLACK);
        double y = 0;
        for (Renglon r : renglones) {
            r.dibujar(g2, y);
            y += r.alto();
        }
        g2.dispose();
    }

    /** El ticket en fondo blanco: escala = pixeles por punto (203/72 para una térmica de 203 dpi). */
    public BufferedImage imagen(double escala, int margenPx) {
        int w = (int) Math.ceil(ancho * escala) + 2 * margenPx;
        int h = (int) Math.ceil(alto() * escala) + 2 * margenPx;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, w, h);
        g.translate(margenPx, margenPx);
        g.scale(escala, escala);
        dibujar(g);
        g.dispose();
        return img;
    }

    /** Texto del ticket renglón por renglón (para pruebas y bitácora). */
    public String texto() {
        StringBuilder sb = new StringBuilder();
        for (Renglon r : renglones) {
            String t = r.texto();
            if (t != null) sb.append(t).append('\n');
        }
        return sb.toString();
    }

    // ── Contenido ─────────────────────────────────────────────────────

    private void armar(TicketData d) {
        encabezado(d);
        datosTransaccion(d);
        productos(d);
        totales(d);
        pie(d);
    }

    private void encabezado(TicketData d) {
        BufferedImage logo = leerLogo(d.logoRuta);
        if (logo != null) {
            renglones.add(new Imagen(logo, ancho * 0.45, 22 * PT_POR_MM));
            espacio(3);
        }
        if (!d.empresaNombre.isEmpty()) centrado(d.empresaNombre, titulo);
        if (!d.empresaTel.isEmpty()) centrado("Tel: " + d.empresaTel, normal);
        if (!d.empresaDireccion.isEmpty()) centrado(d.empresaDireccion, normal);
        separador();
    }

    private void datosTransaccion(TicketData d) {
        centrado(tituloDe(d.tipo), negrita);
        espacio(2);
        campo("Folio", d.idTransaccion);
        if (!d.fecha.isEmpty()) campo("Fecha", fecha(d.fecha));
        if (!d.clienteNombre.isEmpty()) campo("Cliente", d.clienteNombre);
        if (!d.vendedor.isEmpty()) campo("Vendedor", d.vendedor);
        if (esApartado(d) && !d.fechaLimite.isEmpty()) campo("Fecha límite", fecha(d.fechaLimite));
        if (d.tipo == TipoTicket.COTIZACION && !d.vigencia.isEmpty()) campo("Válida hasta", d.vigencia);
        separador();
    }

    private void productos(TicketData d) {
        if (d.productos.isEmpty()) return;
        if (angosto || !productosEnColumnas(d.productos)) productosEnDosRenglones(d.productos);
        separador();
    }

    /** Producto | Cant | P.Unit | Total. Devuelve false si el nombre se quedaría sin espacio. */
    private boolean productosEnColumnas(List<String[]> productos) {
        double wCant = w("Cant", negrita), wPU = w("P.Unit", negrita), wTot = w("Total", negrita);
        for (String[] p : productos) {
            wCant = Math.max(wCant, w(p[2], normal));
            wPU = Math.max(wPU, w(p[3], normal));
            wTot = Math.max(wTot, w(p[4], normal));
        }
        double xTot = ancho;
        double xPU = xTot - wTot - SEPARACION;
        double xCant = xPU - wPU - SEPARACION;
        double wNombre = xCant - wCant - SEPARACION;
        if (wNombre < ancho * 0.35) return false;

        Linea h = new Linea();
        h.izq("Producto", negrita, 0);
        h.der("Cant", negrita, xCant);
        h.der("P.Unit", negrita, xPU);
        h.der("Total", negrita, xTot);
        renglones.add(h);
        for (String[] p : productos) {
            List<String> nombre = partir(p[1], normal, wNombre);
            for (int i = 0; i < nombre.size(); i++) {
                Linea l = new Linea();
                l.izq(nombre.get(i), normal, 0);
                if (i == 0) {
                    l.der(p[2], normal, xCant);
                    l.der(p[3], normal, xPU);
                    l.der(p[4], normal, xTot);
                }
                renglones.add(l);
            }
        }
        return true;
    }

    /** Papel angosto: el nombre a todo lo ancho y abajo "cant x precio ....... importe". */
    private void productosEnDosRenglones(List<String[]> productos) {
        izqDer("Producto", "Importe", negrita, 0);
        for (String[] p : productos) {
            for (String s : partir(p[1], normal, ancho)) {
                Linea l = new Linea();
                l.izq(s, normal, 0);
                renglones.add(l);
            }
            izqDer(p[2] + " x " + p[3], p[4], normal, 8);
        }
    }

    private void totales(TicketData d) {
        if (d.descuento > 0) {
            izqDer("Subtotal", "$" + fmt(d.subtotal), normal, 0);
            izqDer("Descuento", "-$" + fmt(d.descuento), normal, 0);
        }
        izqDer("TOTAL", "$" + fmt(d.total), total, 0);
        switch (d.tipo) {
            case VENTA:
                if (!d.formaPago.isEmpty()) izqDer("Forma de pago", d.formaPago, normal, 0);
                if (d.recibido > 0) {
                    izqDer("Recibido", "$" + fmt(d.recibido), normal, 0);
                    izqDer("Cambio", "$" + fmt(d.cambio), normal, 0);
                }
                break;
            case APARTADO_NUEVO:
            case APARTADO_SALDO:
                izqDer("Pagado", "$" + fmt(d.cantidadDada), normal, 0);
                izqDer("Restante", "$" + fmt(d.cantidadFaltante), normal, 0);
                break;
            case COTIZACION:
                if (!d.notas.isEmpty()) {
                    espacio(3);
                    campo("Notas", d.notas);
                }
                break;
        }
    }

    private void pie(TicketData d) {
        if (d.empresaMensaje.isEmpty()) return;
        separador();
        centrado(d.empresaMensaje, cursiva);
    }

    private static String tituloDe(TipoTicket tipo) {
        if (tipo == null) return "COMPROBANTE";
        switch (tipo) {
            case VENTA: return "COMPROBANTE DE VENTA";
            case APARTADO_NUEVO: return "COMPROBANTE DE APARTADO";
            case APARTADO_SALDO: return "COMPROBANTE DE PAGO";
            case COTIZACION: return "COTIZACIÓN";
            default: return "COMPROBANTE";
        }
    }

    private static boolean esApartado(TicketData d) {
        return d.tipo == TipoTicket.APARTADO_NUEVO || d.tipo == TipoTicket.APARTADO_SALDO;
    }

    // ── Armado de renglones ───────────────────────────────────────────

    private void centrado(String s, Font f) {
        for (String l : partir(s, f, ancho)) {
            Linea r = new Linea();
            r.izq(l, f, (ancho - w(l, f)) / 2);
            renglones.add(r);
        }
    }

    private void parrafo(String s, Font f) {
        for (String l : partir(s, f, ancho)) {
            Linea r = new Linea();
            r.izq(l, f, 0);
            renglones.add(r);
        }
    }

    /** "Etiqueta: valor"; si el valor no cabe, sigue debajo alineado con el inicio del valor. */
    private void campo(String etiqueta, String valor) {
        String e = etiqueta + ": ";
        double we = w(e, negrita);
        if (we > ancho * 0.5) {
            parrafo(e, negrita);
            parrafo(valor, normal);
            return;
        }
        List<String> lineas = partir(valor, normal, ancho - we);
        for (int i = 0; i < lineas.size(); i++) {
            Linea r = new Linea();
            if (i == 0) r.izq(e, negrita, 0);
            r.izq(lineas.get(i), normal, we);
            renglones.add(r);
        }
    }

    /** Texto a la izquierda y cantidad alineada a la derecha, en el primer renglón. */
    private void izqDer(String izq, String der, Font f, double sangria) {
        double wd = w(der, f);
        List<String> lineas = partir(izq, f, ancho - sangria - wd - SEPARACION);
        for (int i = 0; i < lineas.size(); i++) {
            Linea r = new Linea();
            r.izq(lineas.get(i), f, sangria);
            if (i == 0) r.der(der, f, ancho);
            renglones.add(r);
        }
    }

    private void separador() {
        renglones.add(new Separador());
    }

    private void espacio(double alto) {
        renglones.add(new Espacio(alto));
    }

    /** Parte el texto en renglones que quepan en max; una palabra más larga que el renglón se corta. */
    static List<String> partir(String s, Font f, double max) {
        max = Math.max(max, 20);
        List<String> out = new ArrayList<>();
        String linea = "";
        for (String palabra : (s == null ? "" : s.trim()).split("\\s+")) {
            String candidata = linea.isEmpty() ? palabra : linea + " " + palabra;
            if (w(candidata, f) <= max) {
                linea = candidata;
                continue;
            }
            if (!linea.isEmpty()) out.add(linea);
            while (palabra.length() > 1 && w(palabra, f) > max) {
                int n = cabe(palabra, f, max);
                out.add(palabra.substring(0, n));
                palabra = palabra.substring(n);
            }
            linea = palabra;
        }
        if (!linea.isEmpty() || out.isEmpty()) out.add(linea);
        return out;
    }

    private static int cabe(String palabra, Font f, double max) {
        int n = 1;
        while (n < palabra.length() && w(palabra.substring(0, n + 1), f) <= max) n++;
        return n;
    }

    private static double w(String s, Font f) {
        return f.getStringBounds(s, FRC).getWidth();
    }

    private static String fmt(double v) {
        return String.format("%.2f", v);
    }

    /** 2026-12-10 15:30:12.345 → 10/12/2026 15:30. Otros formatos se dejan igual. */
    static String fecha(String s) {
        if (s == null) return "";
        Matcher m = FECHA_ISO.matcher(s.trim());
        if (!m.matches()) return s;
        String f = m.group(3) + "/" + m.group(2) + "/" + m.group(1);
        return m.group(4) == null ? f : f + " " + m.group(4) + ":" + m.group(5);
    }

    private static BufferedImage leerLogo(String ruta) {
        if (ruta == null || ruta.isEmpty()) return null;
        try {
            File f = new File(ruta);
            return f.isFile() ? ImageIO.read(f) : null;  // null también si el formato no es legible (p. ej. .ico)
        } catch (Exception e) {
            return null;
        }
    }

    // ── Renglones ─────────────────────────────────────────────────────

    private interface Renglon {
        double alto();
        void dibujar(Graphics2D g, double y);
        /** null si no lleva texto. */
        String texto();
    }

    private static final class Pieza {
        final String s; final Font f; final double x;
        Pieza(String s, Font f, double x) { this.s = s; this.f = f; this.x = x; }
    }

    private static final class Linea implements Renglon {
        private final List<Pieza> piezas = new ArrayList<>();
        private double ascenso, alto;

        void izq(String s, Font f, double x) {
            piezas.add(new Pieza(s, f, x));
            LineMetrics m = f.getLineMetrics("Ág", FRC);
            ascenso = Math.max(ascenso, m.getAscent());
            alto = Math.max(alto, m.getAscent() + m.getDescent() + m.getLeading());
        }

        void der(String s, Font f, double xDerecha) {
            izq(s, f, xDerecha - w(s, f));
        }

        @Override public double alto() { return alto + 1; }

        @Override public void dibujar(Graphics2D g, double y) {
            for (Pieza p : piezas) {
                g.setFont(p.f);
                g.drawString(p.s, (float) p.x, (float) (y + ascenso));
            }
        }

        @Override public String texto() {
            StringBuilder sb = new StringBuilder();
            for (Pieza p : piezas) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(p.s.trim());
            }
            return sb.toString();
        }
    }

    private final class Separador implements Renglon {
        @Override public double alto() { return 7; }
        @Override public void dibujar(Graphics2D g, double y) {
            g.setStroke(new BasicStroke(0.6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{2f, 1.5f}, 0));
            g.draw(new Line2D.Double(0, y + 3.5, ancho, y + 3.5));
        }
        @Override public String texto() { return "----"; }
    }

    private static final class Espacio implements Renglon {
        private final double alto;
        Espacio(double alto) { this.alto = alto; }
        @Override public double alto() { return alto; }
        @Override public void dibujar(Graphics2D g, double y) {}
        @Override public String texto() { return null; }
    }

    private final class Imagen implements Renglon {
        private final BufferedImage img;
        private final double w, h;
        Imagen(BufferedImage img, double maxW, double maxH) {
            this.img = img;
            double esc = Math.min(maxW / img.getWidth(), maxH / img.getHeight());
            w = img.getWidth() * esc;
            h = img.getHeight() * esc;
        }
        @Override public double alto() { return h; }
        @Override public void dibujar(Graphics2D g, double y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.translate((ancho - w) / 2, y);
            g2.scale(w / img.getWidth(), h / img.getHeight());
            g2.drawImage(img, 0, 0, null);
            g2.dispose();
        }
        @Override public String texto() { return "[logo]"; }
    }

    /** Recuadro del ancho completo con marcas cada milímetro y números cada 10 mm. */
    private final class Regla implements Renglon {
        @Override public double alto() { return 24; }
        @Override public void dibujar(Graphics2D g, double y) {
            g.setStroke(new BasicStroke(0.8f));
            g.draw(new Rectangle2D.Double(0.4, y + 0.4, ancho - 0.8, alto() - 0.8));
            g.setStroke(new BasicStroke(0.4f));
            g.setFont(chica);
            int mmTotales = (int) Math.floor(ancho / PT_POR_MM);
            for (int mm = 1; mm < mmTotales; mm++) {
                double x = mm * PT_POR_MM;
                double largo = mm % 10 == 0 ? 9 : mm % 5 == 0 ? 6 : 3;
                g.draw(new Line2D.Double(x, y, x, y + largo));
                String n = String.valueOf(mm);
                if (mm % 10 == 0 && x + 1 + w(n, chica) < ancho) g.drawString(n, (float) (x + 1), (float) (y + 16));
            }
        }
        @Override public String texto() { return "[regla]"; }
    }
}
