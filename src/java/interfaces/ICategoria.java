package interfaces;

import java.util.List;
import logica.Categoria;

public interface ICategoria {
    // Método para crear una nueva categoría
    Categoria crearCategoria(String nombreCategoria, String descripcionCategoria);
    
    // Método para buscar una categoría por su nombre
    Categoria buscarCategoria(String nombreCategoria);
    
    // Método para eliminar una categoría (cambia estado a inactivo)
    boolean eliminarCategoria(int idCategoria);
    
    // Método para actualizar una categoría
    boolean actualizarCategoria(int idCategoria, String nombreCategoria, 
                              String descripcionCategoria, String estadoCategoria);
    
    // Método para obtener todas las categorías
    List<Categoria> obtenerTodasLasCategorias();
    
    // Método para buscar categoría por ID
    Categoria buscarCategoriaPorId(int idCategoria);
}