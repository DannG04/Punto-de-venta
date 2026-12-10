package puntoventa.report;

import java.awt.GraphicsEnvironment;
import java.awt.print.PageFormat;
import java.awt.print.Paper;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.DoubleFunction;
import javax.imageio.ImageIO;
import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import javax.print.attribute.standard.Media;
import javax.print.attribute.standard.MediaSize;
import javax.print.attribute.standard.MediaSizeName;
import puntoventa.util.ConfigTicket;
import puntoventa.util.GestorErrores;

/**
 * Imprime el ticket por el driver de la impresora (PrinterJob) y lo guarda como PNG.
 * No depende de la marca: el ticket se dibuja al ancho imprimible que diga la configuración
 * o, en automático, el que reporte el driver de la impresora.
 */
public final class ImpresoraTicket {

    private static final double MM = TicketRenderer.PT_POR_MM;
    /** Resolución de casi todas las térmicas: 576 puntos en 72 mm, 384 en 48 mm. */
    public static final double DPI_TERMICA = 203;
    /** Ancho imprimible cuando no se sabe cuál es: el de un rollo de 80 mm. */
    public static final double ANCHO_DEFECTO_MM = 72;
    /** Un papel más ancho que esto no es un rollo de tickets (carta, A4...). */
    private static final double PAPEL_ROLLO_MAX_MM = 112;
    private static final double MARGEN_SUP = 2 * MM, MARGEN_INF = 6 * MM;

    private static final Map<String, Deteccion> DETECTADAS = new ConcurrentHashMap<>();
    private static final Deteccion SIN_ROLLO = new Deteccion(0, 0);

    private ImpresoraTicket() {}

    public enum Estado { IMPRESO, CANCELADO, ERROR }

    public static final class Resultado {
        public final Estado estado;
        public final String mensaje;
        Resultado(Estado estado, String mensaje) { this.estado = estado; this.mensaje = mensaje; }
    }

    /** Papel y área imprimible que reporta el driver, en mm. */
    public static final class Deteccion {
        public final double papelMm, imprimibleMm;
        Deteccion(double papelMm, double imprimibleMm) { this.papelMm = papelMm; this.imprimibleMm = imprimibleMm; }
    }

    // ── Impresoras ────────────────────────────────────────────────────

    public static String[] impresorasInstaladas() {
        PrintService[] servicios = PrintServiceLookup.lookupPrintServices(null, null);
        String[] nombres = new String[servicios.length];
        for (int i = 0; i < servicios.length; i++) nombres[i] = servicios[i].getName();
        return nombres;
    }

    public static PrintService buscar(String nombre) {
        if (nombre == null || nombre.isEmpty()) return null;
        for (PrintService ps : PrintServiceLookup.lookupPrintServices(null, null)) {
            if (ps.getName().equalsIgnoreCase(nombre)) return ps;
        }
        return null;
    }

    /**
     * Ancho del rollo según el driver: primero su papel predeterminado y, si es carta/A4
     * (drivers genéricos), el tamaño de rollo más ancho que diga soportar. null si no hay rollo.
     */
    public static Deteccion detectar(PrintService ps) {
        return detectar(ps, false);
    }

    /** refrescar = volver a preguntar al driver aunque ya se haya hecho (botón Detectar). */
    public static Deteccion detectar(PrintService ps, boolean refrescar) {
        if (ps == null) return null;
        if (refrescar) DETECTADAS.remove(ps.getName());
        Deteccion d = DETECTADAS.computeIfAbsent(ps.getName(), n -> {
            Deteccion x = detectarSinCache(ps);
            return x != null ? x : SIN_ROLLO;
        });
        return d == SIN_ROLLO ? null : d;
    }

    private static Deteccion detectarSinCache(PrintService ps) {
        try {
            PrinterJob job = PrinterJob.getPrinterJob();
            job.setPrintService(ps);
            PageFormat pf = job.defaultPage();
            double papel = pf.getWidth() / MM;
            if (papel <= PAPEL_ROLLO_MAX_MM) return new Deteccion(papel, pf.getImageableWidth() / MM);

            Object valores = ps.getSupportedAttributeValues(Media.class, null, null);
            double mejor = 0;
            if (valores instanceof Media[]) {
                for (Media m : (Media[]) valores) {
                    if (!(m instanceof MediaSizeName)) continue;
                    MediaSize tam = MediaSize.getMediaSizeForName((MediaSizeName) m);
                    if (tam == null) continue;
                    double x = tam.getX(MediaSize.MM);
                    if (x <= PAPEL_ROLLO_MAX_MM && x > mejor) mejor = x;
                }
            }
            // El driver no dice el área imprimible de ese tamaño: se supone la usual (58→48, 80→72)
            return mejor > 0 ? new Deteccion(mejor, mejor <= 60 ? mejor - 10 : mejor - 8) : null;
        } catch (PrinterException | RuntimeException e) {
            GestorErrores.registrar(e);
            return null;
        }
    }

    /** Ancho imprimible (pt) con el que se dibuja la vista previa y la imagen. */
    public static double anchoParaVista(ConfigTicket c) {
        if (!c.anchoAutomatico()) return c.anchoImprimibleMm() * MM;
        Deteccion d = c.impresora.isEmpty() ? null : detectar(buscar(c.impresora));
        return (d != null ? d.imprimibleMm : ANCHO_DEFECTO_MM) * MM;
    }

    // ── Imprimir ──────────────────────────────────────────────────────

    public static Resultado imprimir(TicketData d, ConfigTicket c) {
        return imprimir(ancho -> new TicketRenderer(d, ancho), "Ticket " + d.idTransaccion, c);
    }

    public static Resultado imprimirPrueba(ConfigTicket c) {
        return imprimir(ancho -> TicketRenderer.paginaPrueba(ancho,
                String.format("Ancho de impresión: %.0f mm", ancho / MM)), "Prueba de ticket", c);
    }

    /**
     * Con impresora configurada imprime directo; si no, abre el diálogo del sistema para elegirla.
     * armar recibe el ancho imprimible en pt y regresa lo que se va a dibujar.
     */
    public static Resultado imprimir(DoubleFunction<DibujoTicket> armar, String trabajo, ConfigTicket c) {
        try {
            PrinterJob job = PrinterJob.getPrinterJob();
            job.setJobName(trabajo);
            if (!c.impresora.isEmpty()) {
                PrintService ps = buscar(c.impresora);
                if (ps == null) {
                    return new Resultado(Estado.ERROR, "No se encontró la impresora \"" + c.impresora + "\".\n"
                            + "Revise que esté encendida y conectada, o elija otra en Empresa > Impresora de tickets.");
                }
                job.setPrintService(ps);
            } else if (GraphicsEnvironment.isHeadless() || !job.printDialog()) {
                return new Resultado(Estado.CANCELADO, null);
            }
            if (job.getPrintService() == null) {
                return new Resultado(Estado.ERROR, "No hay ninguna impresora instalada en esta computadora.");
            }
            imprimirEn(job, armar, c);
            return new Resultado(Estado.IMPRESO, null);
        } catch (PrinterException | RuntimeException e) {
            GestorErrores.registrar(e);
            return new Resultado(Estado.ERROR, "No se pudo imprimir el ticket: " + e.getMessage());
        }
    }

    /** Manda el dibujo al servicio ya elegido en job, al ancho configurado o detectado. */
    static void imprimirEn(PrinterJob job, DoubleFunction<DibujoTicket> armar, ConfigTicket c) throws PrinterException {
        double papel, imprimible;
        if (c.anchoAutomatico()) {
            Deteccion det = detectar(job.getPrintService());
            imprimible = (det != null ? det.imprimibleMm : ANCHO_DEFECTO_MM) * MM;
            papel = det != null ? det.papelMm * MM : imprimible + 8 * MM;
        } else {
            imprimible = c.anchoImprimibleMm() * MM;
            papel = c.anchoPapelMm() * MM;
        }

        DibujoTicket dibujo = armar.apply(imprimible);
        PageFormat pf = formato(job, papel, imprimible, dibujo.alto());
        // El driver puede no aceptar esos márgenes: se vuelve a acomodar al ancho que sí permite
        double real = pf.getImageableWidth();
        if (Math.abs(real - imprimible) > 1 && real > 30 * MM) {
            dibujo = armar.apply(real);
            pf = formato(job, papel, real, dibujo.alto());
        }
        job.setPrintable(new Paginas(dibujo), pf);
        job.print();
    }

    /** Papel del ancho del rollo y tan largo como el ticket, para que no avance papel de más. */
    static PageFormat formato(PrinterJob job, double papel, double imprimible, double altoTicket) {
        double ancho = Math.max(papel, imprimible);
        double necesario = altoTicket + MARGEN_INF;
        PageFormat pf = job.validatePage(hoja(job, ancho, imprimible, MARGEN_SUP, necesario));
        // Si el driver impone márgenes arriba/abajo (en Windows sin impresora, una pulgada) el área
        // útil queda más corta que el ticket y se partiría en hojas: se alarga la hoja lo que quitó
        double faltante = necesario - pf.getImageableHeight();
        if (faltante > 0.5) {
            double arriba = Math.max(MARGEN_SUP, pf.getImageableY());
            double abajo = Math.max(0, pf.getHeight() - pf.getImageableY() - pf.getImageableHeight());
            PageFormat mas = job.validatePage(hoja(job, ancho, imprimible, arriba, necesario + abajo));
            if (mas.getImageableHeight() > pf.getImageableHeight()) pf = mas;
        }
        return pf;
    }

    private static PageFormat hoja(PrinterJob job, double ancho, double imprimible, double arriba, double altoUtil) {
        Paper p = new Paper();
        p.setSize(ancho, arriba + altoUtil);
        p.setImageableArea((ancho - imprimible) / 2, arriba, imprimible, altoUtil);
        PageFormat pf = job.defaultPage();
        pf.setOrientation(PageFormat.PORTRAIT);
        pf.setPaper(p);
        return pf;
    }

    /**
     * Si el driver impone hojas más cortas que el ticket (p. ej. 80 x 297 mm) se reparte en
     * varias; si el área es más angosta de lo pedido se reduce para que nada se corte.
     */
    static final class Paginas implements Printable {
        private final DibujoTicket dibujo;
        Paginas(DibujoTicket dibujo) { this.dibujo = dibujo; }

        @Override
        public int print(java.awt.Graphics g, PageFormat pf, int pagina) {
            double escala = Math.min(1, pf.getImageableWidth() / dibujo.ancho());
            double altoPagina = pf.getImageableHeight() / escala;
            int paginas = Math.max(1, (int) Math.ceil(dibujo.alto() / altoPagina - 0.001));
            if (pagina >= paginas) return NO_SUCH_PAGE;
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.translate(pf.getImageableX(), pf.getImageableY());
            g2.scale(escala, escala);
            g2.clip(new java.awt.geom.Rectangle2D.Double(0, 0, dibujo.ancho(), altoPagina));
            g2.translate(0, -pagina * altoPagina);
            dibujo.dibujar(g2);
            g2.dispose();
            return PAGE_EXISTS;
        }
    }

    // ── Imagen ────────────────────────────────────────────────────────

    /** Guarda el ticket como PNG a la resolución de una térmica (576 px de ancho para 72 mm). */
    public static void guardarImagen(TicketData d, File destino, ConfigTicket c) throws IOException {
        File carpeta = destino.getAbsoluteFile().getParentFile();
        if (carpeta != null && !carpeta.isDirectory() && !carpeta.mkdirs()) {
            throw new IOException("No se pudo crear la carpeta " + carpeta);
        }
        TicketRenderer t = new TicketRenderer(d, anchoParaVista(c));
        if (!ImageIO.write(t.imagen(DPI_TERMICA / 72, 16), "png", destino)) {
            throw new IOException("No se pudo escribir la imagen " + destino);
        }
    }

    /** Guarda el ticket en la carpeta configurada con un nombre que no pisa tickets anteriores. */
    public static File guardarEnCarpeta(TicketData d, ConfigTicket c) throws IOException {
        File destino = new File(c.carpetaImagenes(), nombreArchivo(d));
        guardarImagen(d, destino, c);
        return destino;
    }

    /** venta_V20261210153000_20261210_153012.png */
    public static String nombreArchivo(TicketData d) {
        String tipo = d.tipo == null ? "ticket" : d.tipo.name().toLowerCase();
        String folio = d.idTransaccion == null ? "" : d.idTransaccion.replaceAll("[^A-Za-z0-9_-]", "");
        String hora = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        return tipo + (folio.isEmpty() ? "" : "_" + folio) + "_" + hora + ".png";
    }
}
