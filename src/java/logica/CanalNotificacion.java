package logica;

import java.util.ArrayList;
import java.util.List;

public class CanalNotificacion {

    // Atributos públicos, sin getter ni setter
    public int pkidcanalnotificacion;
    public String nombrenotificacion;
    public String descripcionnotificacion;

    // Constructor vacío
    public CanalNotificacion() {}

    // Constructor con parámetros
    public CanalNotificacion(String nombre, String descripcion) {
        this.nombrenotificacion = nombre;
        this.descripcionnotificacion = descripcion;
    }

    // Métodos

    public List<CanalNotificacion> listarCanales() {
        // Simulación de retorno (en una app real vendría de la base de datos)
        return new ArrayList<>();
    }

    public CanalNotificacion definirCanal(String nombre, String descripcion) {
        return new CanalNotificacion(nombre, descripcion);
    }

    public boolean eliminarCanal() {
        // Simulación de eliminación
        return true;
    }
}
