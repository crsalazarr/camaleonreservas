package logica;

import interfaces.IReserva;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Time;
import java.util.Date;
import java.util.List;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import persistencia.EReserva;

public class Reserva implements IReserva {

    // Atributos públicos
    public int pkidReserva;
    public Date fechainicioReserva;
    public Date fechafinReserva;
    public int fkidUsuario;
    public List<Mobiliario> fkMobiliario;
    public int fkestadoReserva;
    public int cantidadReserva;
    public Time horainicioReserva;
    public Time horafinReserva;
    public int fkidevento;
    
    private DataSource dataSource;

    // Constructor vacío
    public Reserva() {
        try {
            Context ctx = new InitialContext();
            dataSource = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
        } catch (NamingException e) {
            throw new RuntimeException("Error al inicializar el DataSource", e);
        }
    }

    // Constructor con parámetros relevantes
    public Reserva(Date fechainicioReserva, Date fechafinReserva, 
                  Time horainicioReserva, Time horafinReserva,
                  List<Mobiliario> fkMobiliario, int fkestadoReserva, 
                  int fkidevento, int fkidUsuario) {
        this();
        this.fechainicioReserva = fechainicioReserva;
        this.fechafinReserva = fechafinReserva;
        this.fkMobiliario = fkMobiliario;
        this.fkestadoReserva = fkestadoReserva;
        this.fkidevento = fkidevento;
        this.fkidUsuario = fkidUsuario;
    }

    @Override
public String insertarReserva(java.sql.Date fechainicioreserva, java.sql.Date fechafinreserva, 
                            int fkidusuario, int fkidestado, int fkidevento) {
    EReserva er = new EReserva();
    return er.insertReserva(fechainicioreserva, fechafinreserva, fkidusuario, fkidestado, fkidevento);
}
    @Override
    public String insertarDetallesReserva(int idReserva, List<Mobiliario> carrito) throws NamingException {
        if (carrito == null || carrito.isEmpty()) {
            return "Error: El carrito está vacío";
        }
        
        EReserva er = new EReserva();
        try {
            return er.insertDetallesReserva(idReserva, carrito);
        } catch (Exception e) {
            e.printStackTrace();
            return "Error al insertar detalles: " + e.getMessage();
        }
    }

    @Override
    public void actualizarEstadoReserva(Connection con, int idReserva, int nuevoEstado) throws SQLException {
        if (con == null || con.isClosed()) {
            throw new SQLException("La conexión no es válida");
        }
        
        EReserva er = new EReserva();
        er.updateEstadoReserva(con, idReserva, nuevoEstado);
    }

    @Override
    public double obtenerMontoTotalReserva(int idReserva) {
        EReserva er = new EReserva();
        return er.selectMontoTotalReserva(idReserva);
    }
}