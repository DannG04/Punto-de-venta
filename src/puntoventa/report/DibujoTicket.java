package puntoventa.report;

import java.awt.Graphics2D;

/** Algo que se dibuja en el rollo del ticket: un ancho fijo en puntos (1/72") y el alto que necesite. */
public interface DibujoTicket {
    double ancho();
    double alto();
    /** Dibuja desde (0,0) hacia abajo. */
    void dibujar(Graphics2D g);
}
