package Controlador;

import interfaces.INotificacion;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.*;
import java.util.List;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import logica.Mobiliario;
import logica.Notificacion;

@WebServlet("/pago-exitoso")
public class PagoExitosoServlet extends HttpServlet {

    private DataSource dataSource;

    @Override
    public void init() throws ServletException {
        try {
            Context ctx = new InitialContext();
            dataSource = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
        } catch (NamingException e) {
            throw new ServletException("Error al inicializar el DataSource", e);
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("pagoPendiente") == null) {
            response.sendRedirect(request.getContextPath() + "/Login.html");
            return;
        }

        try {
            // Obtener datos de la sesión
            Double monto = (Double) session.getAttribute("montoPago");
            String referencia = (String) session.getAttribute("referenciaPago");
            Integer metodoPago = (Integer) session.getAttribute("metodoPago");
            
            // Verificar que hay una reserva pendiente
            if (session.getAttribute("reservaPendiente") == null) {
                throw new ServletException("No hay datos de reserva pendiente");
            }

            // Verificar datos
            if (monto == null || referencia == null || metodoPago == null) {
                throw new ServletException("Datos de pago incompletos en la sesión");
            }

            // Obtener datos de la reserva de la sesión
            String direccion = (String) session.getAttribute("direccionEvento");
            String tipoEvento = (String) session.getAttribute("tipoEvento");
            String nombreEvento = (String) session.getAttribute("nombreEvento");
            String descripcionEvento = (String) session.getAttribute("descripcionEvento");
            String fechaHoraInicio = (String) session.getAttribute("fechaHoraInicio");
            String fechaHoraFin = (String) session.getAttribute("fechaHoraFin");
            List<Mobiliario> carrito = (List<Mobiliario>) session.getAttribute("carrito");
            Integer cedulaUsuario = (Integer) session.getAttribute("cedulaUsuario");
            Double totalReserva = (Double) session.getAttribute("totalReserva");

            try (Connection con = dataSource.getConnection()) {
                con.setAutoCommit(false); // Iniciar transacción
                
                try {
                    // 1. Registrar el evento
                    int idEvento = registrarEvento(con, nombreEvento, descripcionEvento, direccion, Integer.parseInt(tipoEvento));
                    
                    // 2. Registrar la reserva con estado PAGO PARCIAL
                    int idReserva = registrarReserva(con, fechaHoraInicio, fechaHoraFin, idEvento, cedulaUsuario);
                    
                    // 3. Registrar los detalles de la reserva (productos)
                    // El trigger after_insert_detallereserva se encargará de actualizar el stock
                    registrarDetallesReserva(con, idReserva, carrito);
                    
                    // 4. Registrar el pago en BD
                    int idPago = registrarPagoEnBD(con, idReserva, monto, referencia, metodoPago, totalReserva);
                    
                    // 5. Actualizar estado de la reserva según el pago
                    actualizarEstadoReserva(con, idReserva);
                    
                    // 6. Registrar notificación
                    INotificacion eNotificacion = new Notificacion();
                    String mensaje = "Reserva #" + idReserva + " confirmada para: " + nombreEvento;
                    eNotificacion.registrarNotificacion(con, cedulaUsuario, mensaje, "ENVIADA");
                    
                    // Confirmar transacción
                    con.commit();
                    
                    // Limpiar la sesión
                    limpiarSesionReserva(session);
                    
                    // Guardar información para mostrar en la página de éxito
                    session.setAttribute("mensajeExito", "Pago registrado exitosamente");
                    session.setAttribute("ultimoIdPago", idPago);
                    session.setAttribute("ultimoIdReserva", idReserva);
                    
                    // Redirigir a página de éxito
                    response.sendRedirect(request.getContextPath() + "/mis-reservas");
                    
                } catch (SQLException e) {
                    con.rollback();
                    throw new ServletException("Error al registrar la reserva: " + e.getMessage(), e);
                } finally {
                    con.setAutoCommit(true);
                }
            }
            
        } catch (Exception e) {
            // Manejar error y redirigir
            session.setAttribute("error", "Error al registrar el pago: " + e.getMessage());
            response.sendRedirect(request.getContextPath() + "/metodo-pago");
        }
    }

    private int registrarEvento(Connection con, String nombre, String descripcion, String direccion, int tipoEvento) throws SQLException {
        String sql = "INSERT INTO evento (nombreevento, descripcionevento, direccionevento, fkidtipoevento) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, nombre);
            ps.setString(2, descripcion);
            ps.setString(3, direccion);
            ps.setInt(4, tipoEvento);
            ps.executeUpdate();
            
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("No se pudo registrar el evento");
    }

    private int registrarReserva(Connection con, String fechaInicio, String fechaFin, int idEvento, int cedulaUsuario) throws SQLException {
        String sql = "INSERT INTO reserva (fechainicoreserva, fechafinreserva, fkidevento, fkidusuario, fkidestadoreserva) " +
                   "VALUES (?, ?, ?, ?, (SELECT pkidestadoreserva FROM estadoreserva WHERE nombreestadoreserva = 'PAGO PARCIAL'))";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, fechaInicio);
            ps.setString(2, fechaFin);
            ps.setInt(3, idEvento);
            ps.setInt(4, cedulaUsuario);
            ps.executeUpdate();
            
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("No se pudo registrar la reserva");
    }

    private void registrarDetallesReserva(Connection con, int idReserva, List<Mobiliario> carrito) throws SQLException {
        if (carrito == null || carrito.isEmpty()) {
            throw new SQLException("No hay productos en el carrito");
        }
        
        String sql = "INSERT INTO detallereserva (fkidreserva, fkidmobiliario, cantidad) VALUES (?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (Mobiliario item : carrito) {
                ps.setInt(1, idReserva);
                ps.setInt(2, item.pkidMobiliario);
                ps.setInt(3, item.cantidadMobiliario);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private int registrarPagoEnBD(Connection con, int idReserva, double monto, String referencia, int metodoPago, double totalReserva) throws SQLException {
        String sql = "INSERT INTO pago (montopago, fechapago, fkidreserva, referencia_pago, estado, porcentaje, fkidmetodopago) " +
                   "VALUES (?, CURRENT_DATE, ?, ?, 'APROBADO', ?, ?)";
        
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setDouble(1, monto);
            ps.setInt(2, idReserva);
            ps.setString(3, referencia);
            ps.setDouble(4, (monto / totalReserva) * 100);
            ps.setInt(5, metodoPago);
            ps.executeUpdate();
            
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("No se pudo registrar el pago");
    }

    private void actualizarEstadoReserva(Connection con, int idReserva) throws SQLException {
        String sqlVerificar = "SELECT " +
                            "SUM(p.montopago) AS total_pagado, " +
                            "SUM(m.preciomobiliario * dr.cantidad) AS total_reserva " +
                            "FROM pago p " +
                            "JOIN reserva r ON p.fkidreserva = r.pkidreserva " +
                            "JOIN detallereserva dr ON r.pkidreserva = dr.fkidreserva " +
                            "JOIN mobiliario m ON dr.fkidmobiliario = m.pkidmobiliario " +
                            "WHERE p.fkidreserva = ? AND p.estado = 'APROBADO' " +
                            "GROUP BY p.fkidreserva";
        
        double totalPagado = 0;
        double totalReserva = 0;
        
        try (PreparedStatement ps = con.prepareStatement(sqlVerificar)) {
            ps.setInt(1, idReserva);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalPagado = rs.getDouble("total_pagado");
                    totalReserva = rs.getDouble("total_reserva");
                } else {
                    throw new SQLException("No se encontró información de la reserva");
                }
            }
        }
        
        String nuevoEstado;
        if (totalPagado >= totalReserva) {
            nuevoEstado = "PAGO COMPLETO";
        } else {
            nuevoEstado = "PAGO PARCIAL";
        }
        
        String sqlActualizar = "UPDATE reserva SET " +
                             "fkidestadoreserva = (SELECT pkidestadoreserva FROM estadoreserva WHERE nombreestadoreserva = ?) " +
                             "WHERE pkidreserva = ?";
        
        try (PreparedStatement ps = con.prepareStatement(sqlActualizar)) {
            ps.setString(1, nuevoEstado);
            ps.setInt(2, idReserva);
            int affectedRows = ps.executeUpdate();
            
            if (affectedRows == 0) {
                throw new SQLException("No se pudo actualizar el estado de la reserva");
            }
        }
    }

    private void limpiarSesionReserva(HttpSession session) {
        session.removeAttribute("pagoPendiente");
        session.removeAttribute("reservaPendiente");
        session.removeAttribute("montoPago");
        session.removeAttribute("referenciaPago");
        session.removeAttribute("metodoPago");
        session.removeAttribute("carrito");
        session.removeAttribute("direccionEvento");
        session.removeAttribute("tipoEvento");
        session.removeAttribute("nombreEvento");
        session.removeAttribute("descripcionEvento");
        session.removeAttribute("fechaHoraInicio");
        session.removeAttribute("fechaHoraFin");
        session.removeAttribute("totalReserva");
    }
}