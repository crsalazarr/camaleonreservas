package interfaces;

import com.sun.jdi.connect.spi.Connection;
import java.util.Date;
import java.util.List;
import java.sql.Time;
import javax.naming.NamingException;
import logica.Mobiliario;
import logica.Reserva;
import java.sql.SQLException;

public interface IReserva {
String insertarReserva(java.sql.Date fechainicioreserva, 
                      java.sql.Date fechafinreserva, 
                      int fkidusuario, 
                      int fkidestadoreserva, 
                      int fkidevento);
 
   String insertarDetallesReserva(int idReserva, List<Mobiliario> carrito) throws NamingException;
   void actualizarEstadoReserva(java.sql.Connection con, int idReserva, int nuevoEstado) throws SQLException;
   double obtenerMontoTotalReserva(int idReserva);
 
 
}