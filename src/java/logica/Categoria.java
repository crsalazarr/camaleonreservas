package logica;

import interfaces.ICategoria;
import java.util.List;
import persistencia.ECategoria;

public class Categoria implements ICategoria {
    // Atributos
    public int pkidCategoria;
    public String nombreCategoria;
    public String descripcionCategoria;
    public String estadoCategoria;
    
    private final ECategoria persistencia;

    // Constructor vacío
    public Categoria() {
        this.persistencia = new ECategoria();
    }

    // Constructor con parámetros
    public Categoria(int pkidCategoria, String nombreCategoria, 
                    String descripcionCategoria, String estadoCategoria) {
        this();
        this.pkidCategoria = pkidCategoria;
        this.nombreCategoria = nombreCategoria;
        this.descripcionCategoria = descripcionCategoria;
        this.estadoCategoria = estadoCategoria;
    }

    @Override
    public Categoria crearCategoria(String nombreCategoria, String descripcionCategoria) {
        // Validación básica
        if (nombreCategoria == null || nombreCategoria.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la categoría no puede estar vacío");
        }
        
        // Verificar si ya existe una categoría con ese nombre
        Categoria existente = buscarCategoria(nombreCategoria);
        if (existente != null) {
            throw new IllegalStateException("Ya existe una categoría con ese nombre");
        }
        
        // Crear nueva categoría (el ID se generará en la base de datos)
        Categoria nueva = new Categoria(0, nombreCategoria, descripcionCategoria, "activo");
        
        // Guardar en la base de datos (implementación en ECategoria)
        return persistencia.insertCategoria(nueva);
    }

    @Override
    public Categoria buscarCategoria(String nombreCategoria) {
        if (nombreCategoria == null || nombreCategoria.trim().isEmpty()) {
            return null;
        }
        return persistencia.selectCategoriaPorNombre(nombreCategoria);
    }

    @Override
    public boolean eliminarCategoria(int idCategoria) {
        // Cambiar el estado a "inactivo" en lugar de eliminar físicamente
        return persistencia.updateEstadoCategoria(idCategoria, "inactivo");
    }

    @Override
    public boolean actualizarCategoria(int idCategoria, String nombreCategoria, 
                                     String descripcionCategoria, String estadoCategoria) {
        // Validaciones
        if (nombreCategoria == null || nombreCategoria.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre de la categoría no puede estar vacío");
        }
        
        // Verificar si el nombre ya existe en otra categoría
        Categoria existente = buscarCategoria(nombreCategoria);
        if (existente != null && existente.pkidCategoria != idCategoria) {
            throw new IllegalStateException("Ya existe otra categoría con ese nombre");
        }
        
        // Crear objeto con los datos actualizados
        Categoria actualizada = new Categoria(
            idCategoria, 
            nombreCategoria, 
            descripcionCategoria, 
            estadoCategoria
        );
        
        return persistencia.updateCategoria(actualizada);
    }

    @Override
    public List<Categoria> obtenerTodasLasCategorias() {
        return persistencia.selectAllCategorias();
    }

    @Override
    public Categoria buscarCategoriaPorId(int idCategoria) {
        return persistencia.selectCategoriaPorId(idCategoria);
    }
}