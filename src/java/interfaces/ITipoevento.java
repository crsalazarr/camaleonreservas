package interfaces;

import java.util.List;
import logica.Tipoevento;

public interface ITipoevento {
 List<Tipoevento> obtenerTiposEventoActivos();
 Tipoevento buscartipoEvento(String busqueda);
 String registrartipoEvento(String nombreEvento, String descripcionEvento);
 String actualizartipoEvento(String idEvento, String nombreEvento, String descripcionEvento, String estadoEvento);
 String eliminartipoEvento(String idEvento);
}