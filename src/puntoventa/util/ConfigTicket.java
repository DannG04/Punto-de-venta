package puntoventa.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Properties;

/**
 * Impresora y ancho de papel del ticket. Se guarda en ticket.properties, en el directorio
 * de trabajo (junto a db.properties) y no en la base: cada caja puede tener una impresora
 * distinta aunque compartan la base de datos.
 */
public class ConfigTicket {

    public static final String ARCHIVO = "ticket.properties";
    public static final String ANCHO_AUTO = "auto";
    public static final String ANCHO_PERSONALIZADO = "personalizado";

    /** Nombre de la impresora tal como la reporta el sistema; vacío = preguntar con el diálogo del sistema. */
    public String impresora = "";
    /** auto, 58 u 80 (rollo en mm) o personalizado (se usa anchoMm). */
    public String ancho = ANCHO_AUTO;
    /** Ancho imprimible en mm cuando ancho = personalizado. */
    public double anchoMm = 72;
    /** Carpeta para las imágenes de los tickets; vacío = Documentos/Tickets. */
    public String carpeta = "";
    /** Guardar una imagen de cada ticket al mostrarlo. */
    public boolean guardarAuto = false;

    public static ConfigTicket cargar() {
        return cargar(new File(ARCHIVO));
    }

    public static ConfigTicket cargar(File archivo) {
        ConfigTicket c = new ConfigTicket();
        if (!archivo.exists()) return c;
        Properties p = new Properties();
        try (InputStream in = new FileInputStream(archivo)) {
            p.load(in);
        } catch (IOException e) {
            GestorErrores.registrar(e);
            return c;
        }
        c.impresora = p.getProperty("ticket.impresora", "").trim();
        c.ancho = p.getProperty("ticket.ancho", ANCHO_AUTO).trim().toLowerCase();
        double mm = numero(p.getProperty("ticket.ancho_mm", "72").trim());
        if (mm > 0) c.anchoMm = mm;
        c.carpeta = p.getProperty("ticket.carpeta", "").trim();
        c.guardarAuto = Boolean.parseBoolean(p.getProperty("ticket.guardar_auto", "false").trim());
        return c;
    }

    public void guardar() throws IOException {
        guardar(new File(ARCHIVO));
    }

    public void guardar(File archivo) throws IOException {
        Properties p = new Properties();
        p.setProperty("ticket.impresora", impresora);
        p.setProperty("ticket.ancho", ancho);
        p.setProperty("ticket.ancho_mm", String.valueOf(anchoMm));
        p.setProperty("ticket.carpeta", carpeta);
        p.setProperty("ticket.guardar_auto", String.valueOf(guardarAuto));
        try (OutputStream out = new FileOutputStream(archivo)) {
            p.store(out, "Impresora de tickets de esta computadora (Empresa > Impresora de tickets)");
        }
    }

    public static final double MIN_MM = 30, MAX_MM = 120;

    public boolean anchoAutomatico() {
        return anchoImprimibleMm() <= 0;
    }

    /** Ancho en mm del área donde la impresora puede imprimir; 0 si es automático. */
    public double anchoImprimibleMm() {
        switch (ancho) {
            case "58": return 48;
            case "80": return 72;
            case ANCHO_PERSONALIZADO: return anchoMm >= MIN_MM && anchoMm <= MAX_MM ? anchoMm : 0;
            default: return 0;
        }
    }

    /** Ancho del rollo en mm; 0 si es automático. Para un ancho personalizado se suponen 4 mm de margen por lado. */
    public double anchoPapelMm() {
        switch (ancho) {
            case "58": return 58;
            case "80": return 80;
            default:
                double imprimible = anchoImprimibleMm();
                return imprimible > 0 ? imprimible + 8 : 0;
        }
    }

    public File carpetaImagenes() {
        if (!carpeta.isEmpty()) return new File(carpeta);
        File documentos;
        try {
            // En Windows es "Documentos" (con el nombre del idioma del sistema); en Linux, la carpeta personal
            documentos = javax.swing.filechooser.FileSystemView.getFileSystemView().getDefaultDirectory();
        } catch (RuntimeException e) {
            documentos = new File(System.getProperty("user.home"));
        }
        return new File(documentos, "Tickets");
    }

    private static double numero(String s) {
        try {
            return Double.parseDouble(s.replace(',', '.'));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
