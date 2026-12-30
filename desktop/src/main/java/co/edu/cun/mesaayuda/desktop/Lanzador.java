package co.edu.cun.mesaayuda.desktop;

/** Punto de entrada del .jar (una clase que no extiende Application, requisito de JavaFX en un jar único). */
public final class Lanzador {

    private Lanzador() {
    }

    public static void main(String[] args) {
        AplicacionEscritorio.main(args);
    }
}
