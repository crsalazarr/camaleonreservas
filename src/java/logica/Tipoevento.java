package logica;

import interfaces.ITipoevento;
import java.util.List;
import persistencia.ETipoevento;

public class Tipoevento implements ITipoevento {

    // Atributos públicos, sin getter ni setter
    public int pkidtipoevento;
    public String nombretipoevento;
    public String estadotipoevento;
    public String descripciontipoevento;

    // Constructor vacío
    public Tipoevento() {}

    // Constructor para registrar tipo de evento
    public Tipoevento(String nombretipoevento, String descripciontipoevento) {
        this.nombretipoevento = nombretipoevento;
        this.descripciontipoevento = descripciontipoevento;
        this.estadotipoevento = "ACTIVO"; // Establecer estado por defecto
    }

    @Override
    public List<Tipoevento> obtenerTiposEventoActivos() {
        ETipoevento et = new ETipoevento();
        return et.selectTiposEventoActivos();
    }

    @Override
    public Tipoevento buscartipoEvento(String busqueda) {
        ETipoevento et = new ETipoevento();
        return et.selecttipoEvento(busqueda);
    }

    @Override
    public String registrartipoEvento(String nombreEvento, String descripcionEvento) {
        ETipoevento et = new ETipoevento();
        return et.inserrtipoEvento(nombreEvento, descripcionEvento);
    }

    @Override
    public String actualizartipoEvento(String idEvento, String nombreEvento, String descripcionEvento, String estadoEvento) {
        ETipoevento et = new ETipoevento();
        return et.updatetipoEvento(idEvento, nombreEvento, descripcionEvento, estadoEvento);
    }

    @Override
    public String eliminartipoEvento(String idEvento) {
        ETipoevento et = new ETipoevento();
        return et.deletetipoEvento(idEvento);
    }
}