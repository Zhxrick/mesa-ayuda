package co.edu.cun.mesaayuda.desktop.api;

/** Error devuelto por la API o de comunicación con ella, con un mensaje apto para el usuario. */
public class ApiException extends Exception {

    private final int codigo;

    public ApiException(int codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    public ApiException(String mensaje, Throwable causa) {
        super(mensaje, causa);
        this.codigo = 0;
    }

    public int codigo() {
        return codigo;
    }
}
