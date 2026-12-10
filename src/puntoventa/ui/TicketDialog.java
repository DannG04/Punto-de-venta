package puntoventa.ui;

import puntoventa.db.*;
import puntoventa.report.*;
import puntoventa.util.*;
import puntoventa.web.*;

/**
 * Vista previa del ticket con Imprimir, Guardar imagen y Cerrar. La vista previa, la imagen
 * y lo impreso salen del mismo TicketRenderer, al ancho de la impresora de esta computadora.
 */
public class TicketDialog extends javax.swing.JDialog {

    /** Pixeles de pantalla por punto de la vista previa: 72 mm se ven de unos 360 px. */
    private static final double ESCALA_VISTA = 1.75;

    private final TicketData datos;
    private final ConfigTicket config = ConfigTicket.cargar();

    public TicketDialog(TicketData datos) {
        super((java.awt.Frame) null, true);
        this.datos = datos;
        initComponents();
        TicketRenderer vista = new TicketRenderer(datos, ImpresoraTicket.anchoParaVista(config));
        lblTicket.setIcon(new javax.swing.ImageIcon(vista.imagen(ESCALA_VISTA, 12)));
        int anchoVista = lblTicket.getPreferredSize().width + 30;
        jScrollPane1.setPreferredSize(new java.awt.Dimension(Math.max(anchoVista, 300),
                Math.min(lblTicket.getPreferredSize().height + 6, 560)));
        jScrollPane1.getVerticalScrollBar().setUnitIncrement(16);
        setTitle("Ticket");
        pack();
        setResizable(false);
        setLocationRelativeTo(null);
        if (config.guardarAuto) guardarAutomatico();
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                cerrar();
            }
        });
    }

    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        jScrollPane1 = new javax.swing.JScrollPane();
        lblTicket = new javax.swing.JLabel();
        pnlBotones = new javax.swing.JPanel();
        btnImprimir = new javax.swing.JButton();
        btnGuardar = new javax.swing.JButton();
        btnCerrar = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DO_NOTHING_ON_CLOSE);

        lblTicket.setBackground(new java.awt.Color(255, 255, 255));
        lblTicket.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblTicket.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        lblTicket.setOpaque(true);
        jScrollPane1.setViewportView(lblTicket);

        getContentPane().add(jScrollPane1, java.awt.BorderLayout.CENTER);

        pnlBotones.setLayout(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT));

        btnImprimir.setFont(new java.awt.Font("Noto Serif", 1, 18)); // NOI18N
        btnImprimir.setBackground(new java.awt.Color(153, 204, 255));
        btnImprimir.setIcon(SvgIcon.load("/icons/imprimir.svg", SvgIcon.MEDIUM));
        btnImprimir.setText("Imprimir");
        btnImprimir.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnImprimirActionPerformed(evt);
            }
        });
        pnlBotones.add(btnImprimir);

        btnGuardar.setFont(new java.awt.Font("Noto Serif", 1, 18)); // NOI18N
        btnGuardar.setBackground(new java.awt.Color(125, 255, 177));
        btnGuardar.setIcon(SvgIcon.load("/icons/imagen.svg", SvgIcon.MEDIUM));
        btnGuardar.setText("Guardar imagen");
        btnGuardar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnGuardarActionPerformed(evt);
            }
        });
        pnlBotones.add(btnGuardar);

        btnCerrar.setFont(new java.awt.Font("Noto Serif", 1, 18)); // NOI18N
        btnCerrar.setBackground(new java.awt.Color(252, 149, 149));
        btnCerrar.setIcon(SvgIcon.load("/icons/cancelar.svg", SvgIcon.MEDIUM));
        btnCerrar.setText("Cerrar");
        btnCerrar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCerrarActionPerformed(evt);
            }
        });
        pnlBotones.add(btnCerrar);

        getContentPane().add(pnlBotones, java.awt.BorderLayout.SOUTH);
    }// GEN-END:initComponents

    private void btnImprimirActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnImprimirActionPerformed
        ImpresoraTicket.Resultado r = ImpresoraTicket.imprimir(datos, config);
        switch (r.estado) {
            case IMPRESO:
                dispose();
                break;
            case ERROR:
                // El diálogo sigue abierto para reintentar o guardar la imagen
                Mise.JOption(r.mensaje, "Imprimir", javax.swing.JOptionPane.ERROR_MESSAGE);
                break;
            case CANCELADO:
                break;
        }
    }//GEN-LAST:event_btnImprimirActionPerformed

    private void btnGuardarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGuardarActionPerformed
        java.io.File carpeta = config.carpetaImagenes();
        javax.swing.JFileChooser fc = new javax.swing.JFileChooser(carpeta.isDirectory() ? carpeta : null);
        fc.setDialogTitle("Guardar ticket como imagen");
        fc.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("Imagen PNG (*.png)", "png"));
        fc.setSelectedFile(new java.io.File(carpeta.isDirectory() ? carpeta : fc.getCurrentDirectory(),
                ImpresoraTicket.nombreArchivo(datos)));
        if (fc.showSaveDialog(this) != javax.swing.JFileChooser.APPROVE_OPTION) return;
        java.io.File destino = fc.getSelectedFile();
        if (!destino.getName().toLowerCase().endsWith(".png")) {
            destino = new java.io.File(destino.getParentFile(), destino.getName() + ".png");
        }
        if (destino.exists() && Mise.JOptionYesNo("Ya existe " + destino.getName() + ". ¿Reemplazarlo?",
                "Guardar imagen") != javax.swing.JOptionPane.YES_OPTION) {
            return;
        }
        try {
            ImpresoraTicket.guardarImagen(datos, destino, config);
            Mise.JOption("Ticket guardado en:\n" + destino.getAbsolutePath(), "Guardar imagen",
                    javax.swing.JOptionPane.INFORMATION_MESSAGE);
        } catch (java.io.IOException | RuntimeException e) {
            GestorErrores.registrar(e);
            Mise.JOption("No se pudo guardar la imagen: " + e.getMessage(), "Guardar imagen",
                    javax.swing.JOptionPane.ERROR_MESSAGE);
        }
    }//GEN-LAST:event_btnGuardarActionPerformed

    private void btnCerrarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCerrarActionPerformed
        cerrar();
    }//GEN-LAST:event_btnCerrarActionPerformed

    /**
     * Enter = Imprimir, Esc = Cerrar. Solo lo activa Ventas (Apartados no cambia).
     * Si el Enter que confirmó el cobro sigue abajo, no imprime hasta soltarlo.
     */
    public void activarTeclasRapidas() {
        puntoventa.util.GuardaEnter guarda = new puntoventa.util.GuardaEnter(300);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowOpened(java.awt.event.WindowEvent e) {
                guarda.abrir(System.currentTimeMillis(), puntoventa.util.EstadoEnter.abajo());
            }
        });
        Runnable imprimir = () -> {
            if (guarda.permite(System.currentTimeMillis())) btnImprimir.doClick();
        };
        javax.swing.JRootPane raiz = getRootPane();
        CobroDialog.tecla(raiz, javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW, "ENTER", "imprimir", imprimir);
        // Algunos look-and-feel asignan Enter a los botones con foco: todos llevan a la misma acción protegida
        lblTicket.setFocusable(false);
        for (javax.swing.JButton b : new javax.swing.JButton[]{btnImprimir, btnGuardar, btnCerrar}) {
            CobroDialog.tecla(b, javax.swing.JComponent.WHEN_FOCUSED, "ENTER", "imprimir", imprimir);
        }
        CobroDialog.tecla(raiz, javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW, "released ENTER", "soltarEnter", guarda::soltado);
        CobroDialog.tecla(raiz, javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW, "ESCAPE", "cerrar", this::cerrar);
    }

    private void cerrar() {
        dispose();
    }

    private void guardarAutomatico() {
        try {
            ImpresoraTicket.guardarEnCarpeta(datos, config);
        } catch (java.io.IOException | RuntimeException e) {
            GestorErrores.registrar(e);
            Mise.JOption("No se pudo guardar la imagen del ticket en " + config.carpetaImagenes()
                    + ": " + e.getMessage(), "Ticket", javax.swing.JOptionPane.WARNING_MESSAGE);
        }
    }

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnCerrar;
    private javax.swing.JButton btnGuardar;
    private javax.swing.JButton btnImprimir;
    private javax.swing.JScrollPane jScrollPane1;
    private javax.swing.JLabel lblTicket;
    private javax.swing.JPanel pnlBotones;
    // End of variables declaration//GEN-END:variables
}
