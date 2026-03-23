package logica;

import interfaces.IMobiliario;
import persistencia.EMobiliario;
import persistencia.EMobiliario.MobiliarioReservado;
import java.util.ArrayList;
import java.util.List;

public class Mobiliario implements IMobiliario {
    // Atributos
    public int pkidMobiliario;
    public String nombreMobiliario;
    public int precioMobiliario;
    public int cantidadMobiliario;
    public String estadoMobiliario;
    public String descripcionMobiliario;
    public int fkidCategoria;
    public int fkidEvento;
    public int fkidRecepcion;
    
    private final EMobiliario persistencia;
    public String colorMobiliario;

    public Mobiliario() {
        this.persistencia = new EMobiliario();
    }

    public int getPkidMobiliario() {
        return pkidMobiliario;
    }

    public void setPkidMobiliario(int pkidMobiliario) {
        this.pkidMobiliario = pkidMobiliario;
    }

    public String getNombreMobiliario() {
        return nombreMobiliario;
    }

    public void setNombreMobiliario(String nombreMobiliario) {
        this.nombreMobiliario = nombreMobiliario;
    }

    public int getPrecioMobiliario() {
        return precioMobiliario;
    }

    public void setPrecioMobiliario(int precioMobiliario) {
        this.precioMobiliario = precioMobiliario;
    }

    public int getCantidadMobiliario() {
        return cantidadMobiliario;
    }

    public void setCantidadMobiliario(int cantidadMobiliario) {
        this.cantidadMobiliario = cantidadMobiliario;
    }

    public String getEstadoMobiliario() {
        return estadoMobiliario;
    }

    public void setEstadoMobiliario(String estadoMobiliario) {
        this.estadoMobiliario = estadoMobiliario;
    }

    public String getDescripcionMobiliario() {
        return descripcionMobiliario;
    }

    public void setDescripcionMobiliario(String descripcionMobiliario) {
        this.descripcionMobiliario = descripcionMobiliario;
    }

    public int getFkidCategoria() {
        return fkidCategoria;
    }

    public void setFkidCategoria(int fkidCategoria) {
        this.fkidCategoria = fkidCategoria;
    }

    public int getFkidEvento() {
        return fkidEvento;
    }

    public void setFkidEvento(int fkidEvento) {
        this.fkidEvento = fkidEvento;
    }

    public int getFkidRecepcion() {
        return fkidRecepcion;
    }

    public void setFkidRecepcion(int fkidRecepcion) {
        this.fkidRecepcion = fkidRecepcion;
    }

    public String getColorMobiliario() {
        return colorMobiliario;
    }

    public void setColorMobiliario(String colorMobiliario) {
        this.colorMobiliario = colorMobiliario;
    }

    public Mobiliario(String nombreMobiliario, int precioMobiliario, 
                     int cantidadMobiliario, String descripcionMobiliario, 
                     int fkidCategoria,String colorMobiliario) {
        this();
        this.nombreMobiliario = nombreMobiliario;
        this.precioMobiliario = precioMobiliario;
        this.cantidadMobiliario = cantidadMobiliario;
        this.descripcionMobiliario = descripcionMobiliario;
        this.fkidCategoria = fkidCategoria;
        this.estadoMobiliario = "Disponible";
        this.colorMobiliario="sin color";
    }

    @Override
    public String insertarMobiliario(String nombreMobiliario, int cantidadMobiliario, 
                                   String descripcionMobiliario, int fkidCategoria, 
                                   double precioMobiliario) {
        return persistencia.insertmobiliario(nombreMobiliario, cantidadMobiliario, 
                                           descripcionMobiliario, fkidCategoria, 
                                           precioMobiliario);
    }

    @Override
   public String insertarMobiliarioConImagen(String nombreMobiliario, int cantidadMobiliario, 
                                        String descripcionMobiliario, int fkidCategoria, 
                                        double precioMobiliario, String nombreImagen, 
                                        String rutaImagen, String colorMobiliario) {
    // Validaciones adicionales para la imagen
    if (nombreImagen == null || nombreImagen.trim().isEmpty()) {
        throw new IllegalArgumentException("El nombre de la imagen no puede estar vacío");
    }
    
    if (rutaImagen == null || rutaImagen.trim().isEmpty()) {
        throw new IllegalArgumentException("La ruta de la imagen no puede estar vacía");
    }
    
    return persistencia.insertMobiliarioConImagen(
        nombreMobiliario, 
        cantidadMobiliario, 
        descripcionMobiliario, 
        fkidCategoria, 
        precioMobiliario, 
        nombreImagen, 
        rutaImagen,
        colorMobiliario
    );
}


    @Override
    public boolean eliminarMobiliario(int idMobiliario) {
        // Verificar si está siendo usado en reservas
        if (!persistencia.selectDisponible(idMobiliario)) {
            throw new IllegalStateException("No se puede eliminar el mobiliario porque está reservado");
        }
        
        String resultado = persistencia.deleteMobiliarioConImagen(idMobiliario);
        return resultado.equals("OK");
    }

    @Override
    public void editarMobiliario(String nombreMobiliario, int precioMobiliario, 
                               int cantidadMobiliario, String descripcionMobiliario, 
                               String estadoMobiliario) {
        // Validaciones
        if (nombreMobiliario == null || nombreMobiliario.trim().isEmpty()) {
            throw new IllegalArgumentException("El nombre del mobiliario no puede estar vacío");
        }
        
        if (precioMobiliario <= 0) {
            throw new IllegalArgumentException("El precio debe ser mayor que cero");
        }
        
        if (cantidadMobiliario < 0) {
            throw new IllegalArgumentException("La cantidad no puede ser negativa");
        }
        
        // Verificar si el nuevo nombre ya existe en otro mobiliario
        Mobiliario existente = buscarMobiliarioPorNombreInterno(nombreMobiliario);
        if (existente != null && existente.pkidMobiliario != this.pkidMobiliario) {
            throw new IllegalStateException("Ya existe otro mobiliario con ese nombre");
        }
        
        // Actualizar atributos
        this.nombreMobiliario = nombreMobiliario;
        this.precioMobiliario = precioMobiliario;
        this.cantidadMobiliario = cantidadMobiliario;
        this.descripcionMobiliario = descripcionMobiliario;
        this.estadoMobiliario = estadoMobiliario;
        
        // Persistir cambios
        String resultado = persistencia.updateMobiliario(
            this.pkidMobiliario, 
            nombreMobiliario, 
            precioMobiliario, 
            cantidadMobiliario, 
            descripcionMobiliario, 
            estadoMobiliario
        );
        
        if (!resultado.equals("OK")) {
            throw new RuntimeException("No se pudo actualizar el mobiliario: " + resultado);
        }
    }

    @Override
    public String actualizarMobiliario(int idMobiliario, String nombre, int precio, 
                                     int cantidad, String descripcion, String estado) {
        Mobiliario mobiliario = buscarMobiliarioPorId(idMobiliario);
        if (mobiliario == null) {
            return "No se encontró el mobiliario";
        }
        
        try {
            mobiliario.editarMobiliario(nombre, precio, cantidad, descripcion, estado);
            return "OK";
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    @Override
    public List<Mobiliario> obtenerTodosLosMobiliarios() {
        return persistencia.selectTodos();
    }

    @Override
    public List<Mobiliario> buscarMobiliario(String nombreMobiliario, Integer pkidMobiliario, 
                                           Categoria fkidCategoriaMobiliario) {
        List<Mobiliario> todos = obtenerTodosLosMobiliarios();
        List<Mobiliario> resultados = new ArrayList<>();
        
        for (Mobiliario m : todos) {
            boolean coincide = true;
            
            if (nombreMobiliario != null && !nombreMobiliario.isEmpty()) {
                if (!m.nombreMobiliario.toLowerCase().contains(nombreMobiliario.toLowerCase())) {
                    coincide = false;
                }
            }
            
            if (pkidMobiliario != null) {
                if (m.pkidMobiliario != pkidMobiliario) {
                    coincide = false;
                }
            }
            
            if (fkidCategoriaMobiliario != null) {
                if (m.fkidCategoria != fkidCategoriaMobiliario.pkidCategoria) {
                    coincide = false;
                }
            }
            
            if (coincide) {
                resultados.add(m);
            }
        }
        
        return resultados;
    }
    
    @Override
    public List<Mobiliario> buscarMobiliarioPorNombre(String nombre) {
        // Utilizamos el método de la capa de persistencia que ya está implementado
        return persistencia.selectMobiliarioPorNombre(nombre);
    }
    
    @Override
    public Mobiliario buscarMobiliarioPorId(int idMobiliario) {
        for (Mobiliario m : obtenerTodosLosMobiliarios()) {
            if (m.pkidMobiliario == idMobiliario) {
                return m;
            }
        }
        return null;
    }
    
    // Método privado para búsqueda interna (evita conflictos con la interfaz)
    private Mobiliario buscarMobiliarioPorNombreInterno(String nombre) {
        for (Mobiliario m : obtenerTodosLosMobiliarios()) {
            if (m.nombreMobiliario.equalsIgnoreCase(nombre)) {
                return m;
            }
        }
        return null;
    }

    @Override
    public boolean validarExistencia(String nombreMobiliario) {
        return buscarMobiliarioPorNombreInterno(nombreMobiliario) != null;
    }

    @Override
    public boolean estaDisponible(int idMobiliario) {
        return persistencia.selectDisponible(idMobiliario);
    }

    @Override
    public List<MobiliarioReservado> obtenerMobiliarioReservadoPorUsuario(int cedulaUsuario) {
        return persistencia.selectMobiliarioReservadoPorUsuario(cedulaUsuario);
    }

    @Override
    public String obtenerRutaImagen(int idMobiliario) {
        return persistencia.selectRutaImagen(idMobiliario);
    }
    
    // Métodos adicionales
    public int getPkidCategoria() {
        return fkidCategoria;
    }
}