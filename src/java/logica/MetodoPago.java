package logica;

import java.util.ArrayList;
import java.util.List;

public class MetodoPago {

    // Atributos públicos, sin getter ni setter
    public int pkidmetodopago;
    public String nombremetodopago;
    public String estadometodopago;

    // Constructor vacío
    public MetodoPago() {}

    // Constructor con parámetros
    public MetodoPago(String nombremetodopago, String estadometodopago) {
        this.nombremetodopago = nombremetodopago;
        this.estadometodopago = estadometodopago;
    }

    // Métodos

    public List<MetodoPago> listarmetodos() {
        // Simulación: en una implementación real se recuperaría desde la base de datos
        return new ArrayList<>();
    }

    public MetodoPago definirmetodo(String nombremetodopago, String descripcionmetodopago) {
        return new MetodoPago(nombremetodopago, "Activo");
    }

    public boolean actualizarmetodo(String nombremetodopago, String descripcionmetodopago, String estadometodopago) {
        // Simulación de actualización
        this.nombremetodopago = nombremetodopago;
        this.estadometodopago = estadometodopago;
        return true;
    }

    public MetodoPago buscarmetodo(String nombremetodopago) {
        // Simulación de búsqueda
        if (this.nombremetodopago.equalsIgnoreCase(nombremetodopago)) {
            return this;
        }
        return null;
    }
}
