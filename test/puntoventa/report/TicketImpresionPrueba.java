package puntoventa.report;

import static pruebas.Prueba.*;

import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import javax.imageio.ImageIO;
import puntoventa.util.ConfigTicket;

/** Casos CU-TKT: ticket dibujado a distintos anchos de papel, imagen PNG y configuración de impresora (sin base ni impresora). */
public class TicketImpresionPrueba {

    private static final double MM = TicketRenderer.PT_POR_MM;

    public static void main(String[] a) throws Exception {
        TicketData d = venta();

        // CU-TKT-01 rollo de 80 mm en columnas, rollo de 58 mm en dos renglones por producto
        TicketRenderer ancho = new TicketRenderer(d, 72 * MM);
        TicketRenderer angosto = new TicketRenderer(d, 48 * MM);
        check(!ancho.esAngosto() && ancho.texto().contains("Producto Cant P.Unit Total"), "CU-TKT-01 80 mm: columnas");
        check(angosto.esAngosto() && angosto.texto().contains("Producto Importe"), "CU-TKT-01 58 mm: encabezado de dos renglones");
        check(angosto.texto().contains("3 x $1.50 $4.50"), "CU-TKT-01 58 mm: cantidad x precio e importe");

        // CU-TKT-02 ningún renglón se sale del ancho, ni con palabras más largas que el renglón
        Font f = new Font(Font.SANS_SERIF, Font.PLAIN, 8);
        FontRenderContext frc = new FontRenderContext(null, true, true);
        boolean caben = true;
        for (String l : TicketRenderer.partir("Desarmador PHILLIPS-SUPERLARGO-DE-ACERO-INOXIDABLE-CON-MANGO 6 pulgadas", f, 60)) {
            caben &= f.getStringBounds(l, frc).getWidth() <= 60;
        }
        check(caben, "CU-TKT-02 partir respeta el ancho");
        check(TicketRenderer.partir("", f, 60).size() == 1, "CU-TKT-02 texto vacío = un renglón");

        // CU-TKT-03 la imagen sale a la resolución de una térmica: 576 px para 72 mm, 384 px para 48 mm
        check(ancho.imagen(ImpresoraTicket.DPI_TERMICA / 72, 0).getWidth() == 576, "CU-TKT-03 576 px en 80 mm");
        check(angosto.imagen(ImpresoraTicket.DPI_TERMICA / 72, 0).getWidth() == 384, "CU-TKT-03 384 px en 58 mm");

        // CU-TKT-04 el largo crece con los productos (papel de largo variable)
        double antes = ancho.alto();
        d.productos.add(new String[]{"3", "Otro producto", "1", "$9.00", "$9.00"});
        check(new TicketRenderer(d, 72 * MM).alto() > antes, "CU-TKT-04 más productos, ticket más largo");

        // CU-TKT-05 fechas de la base en formato dd/MM/yyyy
        check(TicketRenderer.fecha("2026-12-10 15:30:12.345").equals("10/12/2026 15:30"), "CU-TKT-05 timestamp");
        check(TicketRenderer.fecha("2026-12-23").equals("23/12/2026"), "CU-TKT-05 fecha");
        check(TicketRenderer.fecha("10/12/2026 15:30").equals("10/12/2026 15:30"), "CU-TKT-05 ya formateada");

        // CU-TKT-06 cotización y apartado
        TicketData c = venta();
        c.tipo = TipoTicket.COTIZACION;
        c.vigencia = "31/12/2026";
        c.notas = "Precio por volumen";
        String tc = new TicketRenderer(c, 72 * MM).texto();
        check(tc.contains("COTIZACIÓN") && tc.contains("Válida hasta: 31/12/2026") && tc.contains("Notas: Precio por volumen"),
                "CU-TKT-06 cotización con vigencia y notas");
        check(!tc.contains("Cambio"), "CU-TKT-06 la cotización no lleva cambio");
        c.tipo = TipoTicket.APARTADO_SALDO;
        c.cantidadDada = 10; c.cantidadFaltante = 0;
        String ta = new TicketRenderer(c, 48 * MM).texto();
        // Los importes usan el formato del sistema, igual que el resto de la app
        check(ta.contains("COMPROBANTE DE PAGO") && ta.contains("Restante $" + String.format("%.2f", 0.0)),
                "CU-TKT-06 apartado saldado");

        // CU-TKT-07 hoja de prueba
        String prueba = TicketRenderer.paginaPrueba(48 * MM, "Ancho de impresión: 48 mm").texto();
        check(prueba.contains("[regla]") && prueba.contains("PRUEBA DE IMPRESIÓN") && prueba.contains("48 mm"),
                "CU-TKT-07 regla y ancho en la hoja de prueba");

        // CU-TKT-08 configuración: anchos y lectura/escritura
        ConfigTicket cfg = new ConfigTicket();
        check(cfg.anchoAutomatico(), "CU-TKT-08 por defecto automático");
        cfg.ancho = "58";
        check(cfg.anchoImprimibleMm() == 48 && cfg.anchoPapelMm() == 58, "CU-TKT-08 58 mm");
        cfg.ancho = "80";
        check(cfg.anchoImprimibleMm() == 72 && cfg.anchoPapelMm() == 80, "CU-TKT-08 80 mm");
        cfg.ancho = ConfigTicket.ANCHO_PERSONALIZADO;
        cfg.anchoMm = 64;
        check(cfg.anchoImprimibleMm() == 64 && cfg.anchoPapelMm() == 72, "CU-TKT-08 personalizado 64 mm");
        cfg.anchoMm = 10;
        check(cfg.anchoAutomatico(), "CU-TKT-08 personalizado fuera de rango = automático");
        cfg.ancho = "basura";
        check(cfg.anchoAutomatico(), "CU-TKT-08 valor desconocido = automático");

        File dir = Files.createTempDirectory("tickets").toFile();
        File archivo = new File(dir, ConfigTicket.ARCHIVO);
        check(ConfigTicket.cargar(archivo).anchoAutomatico(), "CU-TKT-08 sin archivo = valores por defecto");
        cfg = new ConfigTicket();
        cfg.impresora = "POS-80 Térmica";
        cfg.ancho = ConfigTicket.ANCHO_PERSONALIZADO;
        cfg.anchoMm = 58;
        cfg.carpeta = new File(dir, "imagenes/sub").getAbsolutePath();
        cfg.guardarAuto = true;
        cfg.guardar(archivo);
        ConfigTicket leida = ConfigTicket.cargar(archivo);
        check(leida.impresora.equals("POS-80 Térmica") && leida.anchoImprimibleMm() == 58
                && leida.carpeta.equals(cfg.carpeta) && leida.guardarAuto, "CU-TKT-08 se guarda y se lee igual");

        // CU-TKT-09 imagen PNG: crea la carpeta y no pisa tickets anteriores
        File png = ImpresoraTicket.guardarEnCarpeta(d, leida);
        BufferedImage img = ImageIO.read(png);
        check(png.getParentFile().equals(new File(cfg.carpeta)), "CU-TKT-09 en la carpeta configurada (creada)");
        check(png.getName().matches("venta_V20261210153000_\\d{8}_\\d{6}\\.png"), "CU-TKT-09 nombre " + png.getName());
        check(img != null && img.getWidth() > 400 && img.getHeight() > img.getWidth(), "CU-TKT-09 PNG legible y vertical");
        check(ImpresoraTicket.nombreArchivo(new TicketData()).matches("ticket_\\d{8}_\\d{6}\\.png"), "CU-TKT-09 sin tipo ni folio");

        // CU-TKT-10 si el driver impone hojas cortas el ticket se reparte; si el área es angosta se reduce
        TicketRenderer t = new TicketRenderer(d, 72 * MM);
        ImpresoraTicket.Paginas paginas = new ImpresoraTicket.Paginas(t);
        java.awt.Graphics2D g = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB).createGraphics();
        check(contarPaginas(paginas, g, hoja(80 * MM, 72 * MM, t.alto() + 20)) == 1, "CU-TKT-10 hoja larga: 1 página");
        check(contarPaginas(paginas, g, hoja(80 * MM, 72 * MM, t.alto() / 2.5)) == 3, "CU-TKT-10 hoja corta: 3 páginas");
        check(contarPaginas(paginas, g, hoja(40 * MM, 36 * MM, t.alto() / 2.5)) == 2,
                "CU-TKT-10 área a la mitad: se dibuja a la mitad y caben más renglones por hoja");

        // CU-TKT-11 impresión completa por un servicio que escribe PostScript (sin impresora física)
        javax.print.StreamPrintServiceFactory[] fabricas = javax.print.StreamPrintServiceFactory
                .lookupStreamPrintServiceFactories(javax.print.DocFlavor.SERVICE_FORMATTED.PRINTABLE, "application/postscript");
        if (fabricas.length == 0) {
            System.out.println("CU-TKT-11 omitida: el JDK no trae servicio PostScript");
        } else {
            java.io.ByteArrayOutputStream ps = new java.io.ByteArrayOutputStream();
            javax.print.StreamPrintService servicio = fabricas[0].getPrintService(ps);
            java.awt.print.PrinterJob job = java.awt.print.PrinterJob.getPrinterJob();
            job.setPrintService(servicio);
            ConfigTicket c80 = new ConfigTicket();
            c80.ancho = "80";
            ImpresoraTicket.imprimirEn(job, w -> new TicketRenderer(d, w), c80);
            servicio.dispose();
            String salida = ps.toString(java.nio.charset.StandardCharsets.ISO_8859_1);
            int hojas = salida.split("%%Page:", -1).length - 1;
            check(salida.startsWith("%!PS") && hojas >= 1, "CU-TKT-11 PostScript con páginas (" + hojas + ")");
        }

        // CU-TKT-12 driver con márgenes forzados (Windows sin impresora: 1 pulgada): la hoja se alarga
        // lo que quitan los márgenes y el ticket sale en una sola hoja, sin partirse
        ConfigTicket c80 = new ConfigTicket();
        c80.ancho = "80";
        JobConMargenes arribaAbajo = new JobConMargenes(72, 0);
        ImpresoraTicket.imprimirEn(arribaAbajo, w -> new TicketRenderer(d, w), c80);
        check(arribaAbajo.hojas == 1, "CU-TKT-12 márgenes arriba/abajo: 1 hoja (" + arribaAbajo.hojas + ")");
        check(arribaAbajo.formato.getImageableHeight() >= new TicketRenderer(d, 72 * MM).alto(),
                "CU-TKT-12 el área útil alcanza para todo el ticket");
        JobConMargenes todos = new JobConMargenes(72, 72);
        ImpresoraTicket.imprimirEn(todos, w -> new TicketRenderer(d, w), c80);
        check(todos.hojas == 1, "CU-TKT-12 márgenes en los 4 lados: 1 hoja, reducido (" + todos.hojas + ")");
        JobConMargenes sinMargenes = new JobConMargenes(0, 0);
        ImpresoraTicket.imprimirEn(sinMargenes, w -> new TicketRenderer(d, w), c80);
        check(sinMargenes.hojas == 1 && Math.abs(sinMargenes.formato.getWidth() - 80 * MM) < 0.5,
                "CU-TKT-12 sin márgenes: rollo de 80 mm en 1 hoja");

        terminar("TicketImpresionPrueba");
    }

    /** PrinterJob de prueba: validatePage recorta el área como un driver con márgenes fijos e "imprime" contando hojas. */
    private static final class JobConMargenes extends java.awt.print.PrinterJob {
        private final double vertical, horizontal;
        private java.awt.print.Printable printable;
        java.awt.print.PageFormat formato;
        int hojas;

        JobConMargenes(double vertical, double horizontal) { this.vertical = vertical; this.horizontal = horizontal; }

        @Override public java.awt.print.PageFormat validatePage(java.awt.print.PageFormat pf) {
            java.awt.print.PageFormat v = (java.awt.print.PageFormat) pf.clone();
            java.awt.print.Paper p = v.getPaper();
            double x = Math.max(p.getImageableX(), horizontal), y = Math.max(p.getImageableY(), vertical);
            double x2 = Math.min(p.getImageableX() + p.getImageableWidth(), p.getWidth() - horizontal);
            double y2 = Math.min(p.getImageableY() + p.getImageableHeight(), p.getHeight() - vertical);
            p.setImageableArea(x, y, Math.max(1, x2 - x), Math.max(1, y2 - y));
            v.setPaper(p);
            return v;
        }
        @Override public void setPrintable(java.awt.print.Printable pr, java.awt.print.PageFormat pf) { printable = pr; formato = pf; }
        @Override public void setPrintable(java.awt.print.Printable pr) { setPrintable(pr, defaultPage()); }
        @Override public void print() throws java.awt.print.PrinterException {
            java.awt.Graphics2D g = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB).createGraphics();
            hojas = 0;
            while (hojas < 50 && printable.print(g, formato, hojas) == java.awt.print.Printable.PAGE_EXISTS) hojas++;
        }
        @Override public java.awt.print.PageFormat defaultPage(java.awt.print.PageFormat pf) { return (java.awt.print.PageFormat) pf.clone(); }
        @Override public java.awt.print.PageFormat pageDialog(java.awt.print.PageFormat pf) { return pf; }
        @Override public boolean printDialog() { return true; }
        @Override public void setPageable(java.awt.print.Pageable p) { throw new UnsupportedOperationException(); }
        @Override public void setCopies(int c) {}
        @Override public int getCopies() { return 1; }
        @Override public String getUserName() { return "prueba"; }
        @Override public void setJobName(String n) {}
        @Override public String getJobName() { return "prueba"; }
        @Override public void cancel() {}
        @Override public boolean isCancelled() { return false; }
    }

    private static java.awt.print.PageFormat hoja(double ancho, double anchoImprimible, double altoImprimible) {
        java.awt.print.Paper p = new java.awt.print.Paper();
        p.setSize(ancho, altoImprimible + 20);
        p.setImageableArea((ancho - anchoImprimible) / 2, 10, anchoImprimible, altoImprimible);
        java.awt.print.PageFormat pf = new java.awt.print.PageFormat();
        pf.setPaper(p);
        return pf;
    }

    private static int contarPaginas(java.awt.print.Printable p, java.awt.Graphics2D g, java.awt.print.PageFormat pf)
            throws java.awt.print.PrinterException {
        int n = 0;
        while (n < 50 && p.print(g, pf, n) == java.awt.print.Printable.PAGE_EXISTS) n++;
        return n;
    }

    private static TicketData venta() {
        TicketData d = new TicketData();
        d.tipo = TipoTicket.VENTA;
        d.empresaNombre = "Ferretería La Esquina";
        d.empresaTel = "555 000 1111";
        d.empresaDireccion = "Calle 5 de Mayo 12, Centro";
        d.empresaMensaje = "Gracias por su compra";
        d.idTransaccion = "V20261210153000";
        d.fecha = "2026-12-10 15:30:00.123";
        d.vendedor = "Ana";
        d.clienteNombre = "Cliente General";
        d.productos.add(new String[]{"1", "Tornillo de cabeza hexagonal galvanizado 1/4 x 2 pulgadas", "3", "$1.50", "$4.50"});
        d.productos.add(new String[]{"2", "Martillo", "1", "$120.00", "$120.00"});
        d.subtotal = 124.5;
        d.total = 124.5;
        d.formaPago = "Efectivo";
        d.recibido = 200;
        d.cambio = 75.5;
        return d;
    }
}
