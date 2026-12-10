package puntoventa.ui;

import puntoventa.report.ImpresoraTicket;
import puntoventa.util.ConfigTicket;
import puntoventa.util.GestorErrores;
import puntoventa.util.Mise;
import puntoventa.util.SvgIcon;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import javax.swing.*;

/**
 * Impresora de tickets de esta computadora: cuál usar, ancho del papel (automático, 58, 80
 * o personalizado), carpeta de imágenes e impresión de prueba para ajustar el ancho.
 */
public class ConfigImpresoraDialog extends JDialog {

    private static final String PREGUNTAR = "(Preguntar al imprimir)";
    private static final String[] ANCHOS = {
        "Automático (según la impresora)", "58 mm", "80 mm", "Personalizado"
    };
    private static final String[] VALORES_ANCHO = {
        ConfigTicket.ANCHO_AUTO, "58", "80", ConfigTicket.ANCHO_PERSONALIZADO
    };

    private final JComboBox<String> cbImpresora = new JComboBox<>();
    private final JComboBox<String> cbAncho = new JComboBox<>(ANCHOS);
    private final JSpinner spAnchoMm = new JSpinner(
            new SpinnerNumberModel(72.0, ConfigTicket.MIN_MM, ConfigTicket.MAX_MM, 1.0));
    private final JLabel lblDeteccion = new JLabel(" ");
    private final JTextField txtCarpeta = new JTextField(28);
    private final JCheckBox chkGuardarAuto = new JCheckBox("Guardar una imagen de cada ticket automáticamente");

    public ConfigImpresoraDialog(Window padre) {
        super(padre, "Impresora de tickets", ModalityType.APPLICATION_MODAL);
        construir();
        cargar(ConfigTicket.cargar());
        pack();
        setLocationRelativeTo(padre);
    }

    private void construir() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 20, 8, 20));
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(5, 5, 5, 5);
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.anchor = GridBagConstraints.WEST;

        cbImpresora.addItem(PREGUNTAR);
        for (String n : ImpresoraTicket.impresorasInstaladas()) cbImpresora.addItem(n);

        JButton btnDetectar = boton("Detectar", "/icons/lupa.svg", new Color(255, 251, 128));
        JButton btnExaminar = boton("Examinar", "/icons/examinar.svg", new Color(255, 251, 128));
        JPanel filaImpresora = new JPanel(new BorderLayout(5, 0));
        filaImpresora.add(cbImpresora, BorderLayout.CENTER);
        filaImpresora.add(btnDetectar, BorderLayout.EAST);

        JPanel filaAncho = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        filaAncho.add(cbAncho);
        filaAncho.add(Box.createHorizontalStrut(10));
        filaAncho.add(new JLabel("Área de impresión: "));
        spAnchoMm.setEditor(new JSpinner.NumberEditor(spAnchoMm, "0"));
        filaAncho.add(spAnchoMm);
        filaAncho.add(new JLabel(" mm"));

        JPanel filaCarpeta = new JPanel(new BorderLayout(5, 0));
        filaCarpeta.add(txtCarpeta, BorderLayout.CENTER);
        filaCarpeta.add(btnExaminar, BorderLayout.EAST);

        JLabel ayuda = new JLabel("<html><body style='width:420px'>Rollo de 58 mm: imprime unos 48 mm. "
                + "Rollo de 80 mm: imprime unos 72 mm. Si no sabe cuál tiene, deje Automático y haga una "
                + "impresión de prueba: el recuadro de arriba debe salir completo.</body></html>");
        ayuda.setForeground(new Color(90, 90, 90));
        lblDeteccion.setForeground(new Color(40, 110, 110));
        Font campo = new Font("Noto Serif", Font.PLAIN, 15);
        for (JComponent c : new JComponent[]{cbImpresora, cbAncho, txtCarpeta, chkGuardarAuto,
                lblDeteccion, ayuda}) {
            c.setFont(campo);
        }
        for (Component c : filaAncho.getComponents()) if (c instanceof JLabel) c.setFont(campo);
        // Al spinner solo su campo: con la fuente en el spinner completo se deforman las flechas
        JFormattedTextField mm = ((JSpinner.DefaultEditor) spAnchoMm.getEditor()).getTextField();
        mm.setFont(campo);
        mm.setColumns(3);
        spAnchoMm.setPreferredSize(new Dimension(90, Math.max(cbAncho.getPreferredSize().height, 34)));

        int y = 0;
        y = fila(form, gc, y, "Impresora", filaImpresora);
        y = fila(form, gc, y, "", lblDeteccion);
        y = fila(form, gc, y, "Ancho del papel", filaAncho);
        y = fila(form, gc, y, "", ayuda);
        y = fila(form, gc, y, "Carpeta de imágenes", filaCarpeta);
        fila(form, gc, y, "", chkGuardarAuto);

        JButton btnPrueba = boton("Imprimir prueba", "/icons/imprimir.svg", new Color(153, 204, 255));
        JButton btnGuardar = boton("Guardar", "/icons/guardar.svg", new Color(125, 255, 177));
        JButton btnCancelar = boton("Cancelar", "/icons/cancelar.svg", new Color(252, 149, 149));
        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        botones.add(btnPrueba);
        botones.add(btnCancelar);
        botones.add(btnGuardar);

        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(form, BorderLayout.CENTER);
        getContentPane().add(botones, BorderLayout.SOUTH);

        cbAncho.addActionListener(e -> spAnchoMm.setEnabled(cbAncho.getSelectedIndex() == 3));
        cbImpresora.addActionListener(e -> detectar(false));
        btnDetectar.addActionListener(e -> detectar(true));
        btnExaminar.addActionListener(e -> examinarCarpeta());
        btnPrueba.addActionListener(e -> imprimirPrueba());
        btnGuardar.addActionListener(e -> guardar());
        btnCancelar.addActionListener(e -> dispose());
    }

    private static int fila(JPanel form, GridBagConstraints gc, int y, String etiqueta, JComponent campo) {
        JLabel l = new JLabel(etiqueta);
        l.setFont(new Font("Noto Serif", Font.BOLD, 16));
        gc.gridx = 0; gc.gridy = y; gc.weightx = 0;
        form.add(l, gc);
        gc.gridx = 1; gc.weightx = 1;
        form.add(campo, gc);
        return y + 1;
    }

    private static JButton boton(String texto, String icono, Color fondo) {
        JButton b = new JButton(texto);
        b.setFont(new Font("Noto Serif", Font.BOLD, 15));
        b.setBackground(fondo);
        b.setIcon(SvgIcon.load(icono, SvgIcon.MEDIUM));
        return b;
    }

    private void cargar(ConfigTicket c) {
        if (!c.impresora.isEmpty()) {
            boolean instalada = false;
            for (int i = 0; i < cbImpresora.getItemCount(); i++) {
                if (cbImpresora.getItemAt(i).equalsIgnoreCase(c.impresora)) instalada = true;
            }
            // Se conserva aunque hoy no esté conectada, para no perder la configuración
            if (!instalada) cbImpresora.addItem(c.impresora);
            cbImpresora.setSelectedItem(c.impresora);
        }
        int idx = 0;
        for (int i = 0; i < VALORES_ANCHO.length; i++) if (VALORES_ANCHO[i].equals(c.ancho)) idx = i;
        cbAncho.setSelectedIndex(idx);
        spAnchoMm.setValue(Math.max(ConfigTicket.MIN_MM, Math.min(ConfigTicket.MAX_MM, c.anchoMm)));
        spAnchoMm.setEnabled(idx == 3);
        txtCarpeta.setText(c.carpeta.isEmpty() ? c.carpetaImagenes().getAbsolutePath() : c.carpeta);
        chkGuardarAuto.setSelected(c.guardarAuto);
        detectar(false);
    }

    private ConfigTicket leer() {
        ConfigTicket c = new ConfigTicket();
        Object imp = cbImpresora.getSelectedItem();
        c.impresora = imp == null || PREGUNTAR.equals(imp) ? "" : imp.toString();
        c.ancho = VALORES_ANCHO[Math.max(0, cbAncho.getSelectedIndex())];
        c.anchoMm = ((Number) spAnchoMm.getValue()).doubleValue();
        c.carpeta = txtCarpeta.getText().trim();
        c.guardarAuto = chkGuardarAuto.isSelected();
        return c;
    }

    private void detectar(boolean refrescar) {
        String nombre = leer().impresora;
        if (nombre.isEmpty()) {
            lblDeteccion.setText("Sin impresora fija: al imprimir se abrirá el diálogo del sistema.");
            return;
        }
        javax.print.PrintService ps = ImpresoraTicket.buscar(nombre);
        if (ps == null) {
            lblDeteccion.setText("La impresora no está conectada en este momento.");
            return;
        }
        ImpresoraTicket.Deteccion d = ImpresoraTicket.detectar(ps, refrescar);
        lblDeteccion.setText(d == null
                ? "La impresora no reporta un rollo de tickets: elija 58 u 80 mm y haga una prueba."
                : String.format("La impresora reporta papel de %.0f mm (imprime %.0f mm).", d.papelMm, d.imprimibleMm));
    }

    private void examinarCarpeta() {
        JFileChooser fc = new JFileChooser(txtCarpeta.getText());
        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        fc.setDialogTitle("Carpeta para las imágenes de los tickets");
        if (fc.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            txtCarpeta.setText(fc.getSelectedFile().getAbsolutePath());
        }
    }

    private void imprimirPrueba() {
        ImpresoraTicket.Resultado r = ImpresoraTicket.imprimirPrueba(leer());
        if (r.estado == ImpresoraTicket.Estado.ERROR) {
            Mise.JOption(r.mensaje, "Impresión de prueba", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void guardar() {
        ConfigTicket c = leer();
        // Si quedó la carpeta por defecto no se fija, para que siga a Documentos aunque cambie el usuario
        if (c.carpeta.equals(new ConfigTicket().carpetaImagenes().getAbsolutePath())) c.carpeta = "";
        try {
            c.guardar();
            Mise.JOption("Configuración de la impresora guardada.", "Impresora de tickets",
                    JOptionPane.INFORMATION_MESSAGE);
            dispose();
        } catch (IOException e) {
            GestorErrores.registrar(e);
            Mise.JOption("No se pudo guardar " + new File(ConfigTicket.ARCHIVO).getAbsolutePath()
                    + ": " + e.getMessage(), "Impresora de tickets", JOptionPane.ERROR_MESSAGE);
        }
    }
}
