package logica;
import interfaces.IEstadoReserva;
import persistencia.EEstadoReserva;
import java.util.List;

public class EstadoReserva implements IEstadoReserva{
    // Atributos públicos, sin getter ni setter
    public int pkidestadoreserva;
    public String descripcionestadoreserva;
    public String nombreestadoreserva;
    
    private EEstadoReserva eEstadoReserva;
    
    public EstadoReserva(int pkidestadoreserva, String descripcionestadoreserva, String nombreestadoreserva) {
        this.pkidestadoreserva = pkidestadoreserva;
        this.descripcionestadoreserva = descripcionestadoreserva;
        this.nombreestadoreserva = nombreestadoreserva;
        this.eEstadoReserva = new EEstadoReserva();
    }
    
    // Constructor vacío
    public EstadoReserva() {
        this.eEstadoReserva = new EEstadoReserva();
    }
    
    @Override
    public EstadoReserva crearEstado(String nombreestadoreserva, String descripcionestadoreserva) {
        return eEstadoReserva.insertEstado(nombreestadoreserva, descripcionestadoreserva);
    }
    
    @Override
    public boolean actualizarEstado(String nuevoEstado, String descripcionestadoreserva) {
        return eEstadoReserva.updateEstado(this.pkidestadoreserva, nuevoEstado, descripcionestadoreserva);
    }
    
    @Override
    public EstadoReserva obtenerEstado(String nombreestadoreserva) {
        return eEstadoReserva.selectEstado(nombreestadoreserva);
    }
    
    @Override
    public EstadoReserva buscarEstadoPorId(int idEstado) {
        return eEstadoReserva.selectEstadoPorId(idEstado);
    }
    
    @Override
    public boolean eliminarEstado(int idEstado) {
        return eEstadoReserva.deleteEstado(idEstado);
    }
    
    @Override
    public List<EstadoReserva> buscarAllEstados() {
        return eEstadoReserva.selectAllEstados();
    }
    
    @Override
    public boolean buscarexisteEstado(String nombreEstado) {
        return eEstadoReserva.selectexisteEstado(nombreEstado);
    }
    
    @Override
    public boolean eliminarpuedeEliminarEstado(int idEstado) {
        return eEstadoReserva.deletepuedeEliminarEstado(idEstado);
    }
    
    @Override
    public boolean eliminarEstado() {
        return eEstadoReserva.deleteEstado(this.pkidestadoreserva);
    }

    @Override
    public EstadoReserva buscarEstado(String busqueda) {
return eEstadoReserva.selectEstado(busqueda);   
    }
}