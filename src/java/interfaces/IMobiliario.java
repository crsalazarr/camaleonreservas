package interfaces;

import java.util.List;
import logica.Categoria;
import logica.Mobiliario;
import persistencia.EMobiliario.MobiliarioReservado;

public interface IMobiliario {
    // Operaciones básicas
    String insertarMobiliario(String nombreMobiliario, int cantidadMobiliario, 
                            String descripcionMobiliario, int fkidCategoria, 
                            double precioMobiliario);
    
    String insertarMobiliarioConImagen(String nombreMobiliario, int cantidadMobiliario, 
                                     String descripcionMobiliario, int fkidCategoria, 
                                     double precioMobiliario, String nombreImagen, 
                                     String rutaImagen, String colorMobiliario);
    
    boolean eliminarMobiliario(int idMobiliario);
    
    void editarMobiliario(String nombreMobiliario, int precioMobiliario, 
                         int cantidadMobiliario, String descripcionMobiliario, 
                         String estadoMobiliario);
    
    String actualizarMobiliario(int idMobiliario, String nombre, int precio, 
                              int cantidad, String descripcion, String estado);
    
    // Consultas
    List<Mobiliario> obtenerTodosLosMobiliarios();
    
    List<Mobiliario> buscarMobiliario(String nombreMobiliario, Integer pkidMobiliario, 
                                     Categoria fkidCategoriaMobiliario);
    
    // Método de búsqueda por nombre específico (nuevo)
    List<Mobiliario> buscarMobiliarioPorNombre(String nombre);
    
    // Método para buscar un mobiliario específico por ID (nuevo)
    Mobiliario buscarMobiliarioPorId(int idMobiliario);
    
    boolean validarExistencia(String nombreMobiliario);
    
    boolean estaDisponible(int idMobiliario);
    
    // Operaciones con imágenes
    String obtenerRutaImagen(int idMobiliario);
    
    // Operaciones de reserva
    List<MobiliarioReservado> obtenerMobiliarioReservadoPorUsuario(int cedulaUsuario);
}