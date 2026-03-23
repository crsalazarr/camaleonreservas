package Controlador;

import com.mongodb.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import logica.Mobiliario;
import org.bson.Document;

@WebServlet(name = "MetodoPagoServlet", urlPatterns = {"/metodo-pago"})
public class MetodoPagoServlet extends HttpServlet {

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
        if (session == null || session.getAttribute("cedulaUsuario") == null) {
            response.sendRedirect(request.getContextPath() + "/Login.html");
            return;
        }

        try {
            String idReservaParam = request.getParameter("idReserva");
            Integer cedulaUsuario = (Integer) session.getAttribute("cedulaUsuario");
            String nombreUsuario = (String) session.getAttribute("nombreUsuario");
            String rolUsuario = (String) session.getAttribute("rolUsuario");
            boolean esEmpleado = "Empleado".equalsIgnoreCase(rolUsuario);
            
            String imagenPerfilUrl = obtenerImagenPerfilDeMongoDB(cedulaUsuario);
            if (imagenPerfilUrl == null) {
                imagenPerfilUrl = "https://cdn-icons-png.flaticon.com/512/149/149071.png";
            }

            if (idReservaParam != null && !idReservaParam.isEmpty()) {
                int idReserva = Integer.parseInt(idReservaParam);
                ReservaInfo reserva = obtenerInformacionReserva(idReserva, cedulaUsuario);
                if (reserva == null) {
                    session.setAttribute("error", "Reserva no encontrada o no pertenece al usuario");
                    response.sendRedirect(request.getContextPath() + "/mis-reservas");
                    return;
                }
                generarPaginaMetodoPago(response, nombreUsuario, imagenPerfilUrl, reserva, esEmpleado, idReserva);
            } else if (session.getAttribute("reservaPendiente") != null) {
                // Verificar disponibilidad antes de mostrar la página de pago
                if (!verificarDisponibilidadMobiliario(session)) {
                    session.setAttribute("error", "Algunos productos ya no están disponibles en las cantidades solicitadas");
                    response.sendRedirect(request.getContextPath() + "/confirmar-reserva");
                    return;
                }
                
                ReservaInfo reserva = new ReservaInfo();
                reserva.totalReserva = (Double) session.getAttribute("totalReserva");
                reserva.totalPagado = 0.0;
                reserva.nombreEvento = (String) session.getAttribute("nombreEvento");
                reserva.direccion = (String) session.getAttribute("direccionEvento");
                reserva.tipoEvento = "Nueva reserva";
                
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                String fechaInicioStr = (String) session.getAttribute("fechaInicio");
                String fechaFinStr = (String) session.getAttribute("fechaFin");
                reserva.fechaInicio = new Date(sdf.parse(fechaInicioStr).getTime());
                reserva.fechaFin = new Date(sdf.parse(fechaFinStr).getTime());
                
                generarPaginaMetodoPago(response, nombreUsuario, imagenPerfilUrl, reserva, esEmpleado, null);
            } else {
                session.setAttribute("error", "No hay reserva pendiente de pago");
                response.sendRedirect(request.getContextPath() + "/catalogo");
            }

        } catch (NumberFormatException e) {
            session.setAttribute("error", "ID de reserva inválido");
            response.sendRedirect(request.getContextPath() + "/mis-reservas");
        } catch (SQLException e) {
            session.setAttribute("error", "Error al acceder a la base de datos: " + e.getMessage());
            response.sendRedirect(request.getContextPath() + "/mis-reservas");
        } catch (Exception e) {
            session.setAttribute("error", "Error inesperado: " + e.getMessage());
            response.sendRedirect(request.getContextPath() + "/mis-reservas");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("cedulaUsuario") == null) {
            response.sendRedirect(request.getContextPath() + "/Login.html");
            return;
        }

        String action = request.getParameter("action");
        if ("procesarPago".equals(action)) {
            procesarPago(request, response, session);
        } else if ("confirmarPagoNequi".equals(action)) {
            confirmarPagoNequi(request, response, session);
        } else {
            response.sendRedirect(request.getContextPath() + "/metodo-pago");
        }
    }

    private boolean verificarDisponibilidadMobiliario(HttpSession session) throws SQLException {
        List<Mobiliario> carrito = (List<Mobiliario>) session.getAttribute("carrito");
        if (carrito == null || carrito.isEmpty()) {
            return false;
        }

        try (Connection con = dataSource.getConnection()) {
            for (Mobiliario item : carrito) {
                String sql = "SELECT cantidadmobiliario FROM mobiliario WHERE pkidmobiliario = ? AND cantidadmobiliario >= ? FOR UPDATE";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, item.pkidMobiliario);
                    ps.setInt(2, item.cantidadMobiliario);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            return false;
                        }
                    }
                }
            }
        }
        return true;
    }

    private void procesarPago(HttpServletRequest request, HttpServletResponse response, HttpSession session)
            throws ServletException, IOException {
        Connection con = null;
        try {
            double monto = Double.parseDouble(request.getParameter("monto"));
            int metodoPago = Integer.parseInt(request.getParameter("metodo_pago"));
            Integer cedulaUsuario = (Integer) session.getAttribute("cedulaUsuario");
            String rolUsuario = (String) session.getAttribute("rolUsuario");
            boolean esEmpleado = "Empleado".equalsIgnoreCase(rolUsuario);

            String emailCliente = (String) session.getAttribute("correoUsuario");
            if (emailCliente == null || emailCliente.trim().isEmpty()) {
                emailCliente = obtenerEmailDesdeBD(cedulaUsuario);
                if (emailCliente == null) {
                    throw new ServletException("No se encontró el correo electrónico asociado a su cuenta.");
                }
                session.setAttribute("correoUsuario", emailCliente);
            }

            if (metodoPago <= 0) {
                throw new ServletException("Debe seleccionar un método de pago válido");
            }

            if (metodoPago == 3 && !esEmpleado) {
                throw new ServletException("El pago en efectivo solo está disponible para empleados");
            }

            boolean esNuevaReserva = session.getAttribute("reservaPendiente") != null;
            con = dataSource.getConnection();
            con.setAutoCommit(false);

            int idReserva;
            double totalReserva;
            double saldoPendiente;

            if (esNuevaReserva) {
                if (!verificarDisponibilidadMobiliario(session)) {
                    throw new ServletException("Algunos productos ya no están disponibles en las cantidades solicitadas");
                }

                totalReserva = (Double) session.getAttribute("totalReserva");
                saldoPendiente = totalReserva;
                
                if (monto < (totalReserva * 0.5)) {
                    throw new ServletException("El monto mínimo permitido es $" + String.format("%,.2f", (totalReserva * 0.5)));
                }

                if (monto > totalReserva) {
                    throw new ServletException("El monto excede el total de la reserva: $" + String.format("%,.2f", totalReserva));
                }

                int idEvento = registrarEvento(con, 
                    (String) session.getAttribute("nombreEvento"),
                    (String) session.getAttribute("descripcionEvento"),
                    (String) session.getAttribute("direccionEvento"),
                    Integer.parseInt((String) session.getAttribute("tipoEvento")));
                
                idReserva = registrarReserva(con, 
                    (String) session.getAttribute("fechaInicio"),
                    (String) session.getAttribute("fechaFin"),
                    idEvento, 
                    cedulaUsuario);
                
                registrarDetallesReserva(con, idReserva, 
                    (List<Mobiliario>) session.getAttribute("carrito"));
                
            } else {
                String idReservaParam = request.getParameter("idReserva");
                if (idReservaParam == null || idReservaParam.isEmpty()) {
                    throw new ServletException("No se proporcionó ID de reserva");
                }
                
                idReserva = Integer.parseInt(idReservaParam);
                ReservaInfo reserva = obtenerInformacionReserva(idReserva, cedulaUsuario);
                if (reserva == null) {
                    throw new ServletException("Reserva no válida o no pertenece al usuario");
                }
                
                totalReserva = reserva.totalReserva;
                saldoPendiente = reserva.totalReserva - reserva.totalPagado;
                
                if (monto < (totalReserva * 0.5)) {
                    throw new ServletException("El monto mínimo permitido es $" + String.format("%,.2f", (totalReserva * 0.5)));
                }

                if (monto > saldoPendiente) {
                    throw new ServletException("El monto excede el saldo pendiente: $" + String.format("%,.2f", saldoPendiente));
                }
            }

            String referencia = "PAGO-" + System.currentTimeMillis() + (esNuevaReserva ? "-NEW" : "-" + idReserva);

            if (metodoPago == 2) {
                session.setAttribute("pagoPendiente", true);
                session.setAttribute("montoPago", monto);
                session.setAttribute("referenciaPago", referencia);
                session.setAttribute("metodoPago", metodoPago);
                session.setAttribute("idReservaTemporal", idReserva);
                
                response.sendRedirect(request.getContextPath() + "/confirmar-pago-nequi?idReserva=" + 
                    (esNuevaReserva ? "new" : idReserva));
                return;

            } else if (metodoPago == 3 && esEmpleado) {
                int idPago = registrarPagoEnBD(con, idReserva, monto, referencia, metodoPago);
                registrarFacturaEnBD(con, idPago, monto);
                actualizarEstadoReserva(con, idReserva);
                con.commit();
                
                if (esNuevaReserva) {
                    limpiarSesionReserva(session);
                }
                
                session.setAttribute("mensajeExito", "Pago en efectivo registrado exitosamente");
                session.setAttribute("ultimoIdPago", idPago);
                response.sendRedirect(request.getContextPath() + "/mis-reservas");
                return;
            } else {
                throw new ServletException("Método de pago no válido");
            }

        } catch (Exception e) {
            if (con != null) {
                try {
                    con.rollback();
                } catch (SQLException ex) {
                    System.err.println("Error al hacer rollback: " + ex.getMessage());
                }
            }
            
            System.err.println("ERROR en procesarPago: " + e.getMessage());
            e.printStackTrace();
            session.setAttribute("error", e.getMessage());
            response.sendRedirect(request.getContextPath() + "/metodo-pago" + 
                (request.getParameter("idReserva") != null ? "?idReserva=" + request.getParameter("idReserva") : ""));
        } finally {
            if (con != null) {
                try {
                    con.setAutoCommit(true);
                    con.close();
                } catch (SQLException e) {
                    System.err.println("Error al cerrar conexión: " + e.getMessage());
                }
            }
        }
    }

    private void confirmarPagoNequi(HttpServletRequest request, HttpServletResponse response, HttpSession session)
            throws ServletException, IOException {
        Connection con = null;
        try {
            String telefono = request.getParameter("telefono");
            String codigoConfirmacion = request.getParameter("codigo_confirmacion");
            
            if (telefono == null || telefono.trim().isEmpty()) {
                throw new ServletException("Debe proporcionar un número de teléfono Nequi");
            }
            
            if (codigoConfirmacion == null || codigoConfirmacion.trim().isEmpty()) {
                throw new ServletException("Debe proporcionar el código de confirmación");
            }
            
            Double monto = (Double) session.getAttribute("montoPago");
            String referencia = (String) session.getAttribute("referenciaPago");
            Integer cedulaUsuario = (Integer) session.getAttribute("cedulaUsuario");
            String idReservaParam = request.getParameter("idReserva");
            
            if (monto == null || referencia == null) {
                throw new ServletException("Sesión de pago inválida o expirada");
            }
            
            boolean esNuevaReserva = "new".equalsIgnoreCase(idReservaParam);
            con = dataSource.getConnection();
            con.setAutoCommit(false);
            
            int idReserva;
            if (esNuevaReserva) {
                idReserva = (Integer) session.getAttribute("idReservaTemporal");
            } else {
                idReserva = Integer.parseInt(idReservaParam);
            }
            
            NequiPaymentService nequiService = new NequiPaymentService();
            boolean pagoExitoso = nequiService.procesarPagoNequi(telefono, monto, referencia, 
                "Pago reserva " + (esNuevaReserva ? "nueva" : "#" + idReserva));
            
            if (!pagoExitoso) {
                throw new ServletException("No se pudo procesar el pago con Nequi. Verifique los datos e intente nuevamente.");
            }
            
            int idPago = registrarPagoEnBD(con, idReserva, monto, referencia, 2);
            registrarFacturaEnBD(con, idPago, monto);
            actualizarEstadoReserva(con, idReserva);
            con.commit();
            
            if (esNuevaReserva) {
                limpiarSesionReserva(session);
            }
            
            session.removeAttribute("pagoPendiente");
            session.removeAttribute("montoPago");
            session.removeAttribute("referenciaPago");
            session.removeAttribute("metodoPago");
            session.removeAttribute("idReservaTemporal");
            
            session.setAttribute("mensajeExito", "Pago con Nequi registrado exitosamente");
            session.setAttribute("ultimoIdPago", idPago);
            response.sendRedirect(request.getContextPath() + "/mis-reservas");
            
        } catch (Exception e) {
            if (con != null) {
                try {
                    con.rollback();
                } catch (SQLException ex) {
                    System.err.println("Error al hacer rollback: " + ex.getMessage());
                }
            }
            
            session.setAttribute("error", e.getMessage());
            response.sendRedirect(request.getContextPath() + "/confirmar-pago-nequi?idReserva=" + 
                request.getParameter("idReserva"));
        } finally {
            if (con != null) {
                try {
                    con.setAutoCommit(true);
                    con.close();
                } catch (SQLException e) {
                    System.err.println("Error al cerrar conexión: " + e.getMessage());
                }
            }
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
        String estadoInicial = "PAGO PARCIAL";
        
        String sql = "INSERT INTO reserva (fechainicoreserva, fechafinreserva, fkidevento, fkidusuario, fkidestadoreserva) " +
                   "VALUES (?, ?, ?, ?, (SELECT pkidestadoreserva FROM estadoreserva WHERE nombreestadoreserva = ?))";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, fechaInicio + " 08:00:00");
            ps.setString(2, fechaFin + " 18:00:00");
            ps.setInt(3, idEvento);
            ps.setInt(4, cedulaUsuario);
            ps.setString(5, estadoInicial);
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

    private int registrarPagoEnBD(Connection con, int idReserva, double monto, String referencia, int metodoPago) throws SQLException {
        String sqlPago = "INSERT INTO pago (montopago, fechapago, fkidreserva, referencia_pago, estado, porcentaje, fkidmetodopago) " +
                       "VALUES (?, CURRENT_DATE, ?, ?, 'APROBADO', " +
                       "(SELECT (?/(SELECT SUM(m.preciomobiliario * dr.cantidad) " +
                       "FROM detallereserva dr " +
                       "JOIN mobiliario m ON dr.fkidmobiliario = m.pkidmobiliario " +
                       "WHERE dr.fkidreserva = ?)) * 100), ?)";
        
        int idPago;
        try (PreparedStatement ps = con.prepareStatement(sqlPago, Statement.RETURN_GENERATED_KEYS)) {
            ps.setDouble(1, monto);
            ps.setInt(2, idReserva);
            ps.setString(3, referencia);
            ps.setDouble(4, monto);
            ps.setInt(5, idReserva);
            ps.setInt(6, metodoPago);
            ps.executeUpdate();
            
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    idPago = rs.getInt(1);
                } else {
                    throw new SQLException("No se pudo registrar el pago, no se obtuvo ID");
                }
            }
        }
        return idPago;
    }

    private void registrarFacturaEnBD(Connection con, int idPago, double monto) throws SQLException {
        String sqlFactura = "INSERT INTO factura (fechaemisionfactura, fkidpago, estadofactura, totalfactura, pagofactura) " +
                          "VALUES (CURRENT_DATE, ?, 'PAGADA', ?, ?)";
        
        try (PreparedStatement ps = con.prepareStatement(sqlFactura)) {
            ps.setInt(1, idPago);
            ps.setDouble(2, monto);
            ps.setDouble(3, monto);
            ps.executeUpdate();
        }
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
        session.removeAttribute("reservaPendiente");
        session.removeAttribute("direccionEvento");
        session.removeAttribute("tipoEvento");
        session.removeAttribute("nombreEvento");
        session.removeAttribute("descripcionEvento");
        session.removeAttribute("fechaInicio");
        session.removeAttribute("fechaFin");
        session.removeAttribute("carrito");
        session.removeAttribute("totalReserva");
        session.removeAttribute("pagoPendiente");
        session.removeAttribute("montoPago");
        session.removeAttribute("referenciaPago");
        session.removeAttribute("metodoPago");
    }

    private String obtenerEmailDesdeBD(int cedulaUsuario) throws SQLException {
        try (Connection con = dataSource.getConnection()) {
            String sql = "SELECT correousuario FROM usuario WHERE cedulausuario = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, cedulaUsuario);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getString("correousuario");
                    }
                }
            }
        }
        return null;
    }

    private ReservaInfo obtenerInformacionReserva(int idReserva, int cedulaUsuario) throws SQLException {
        try (Connection con = dataSource.getConnection()) {
            ReservaInfo reserva = new ReservaInfo();
            
            String sqlReserva = "SELECT r.pkidreserva, r.fechainicoreserva, r.fechafinreserva, "
                    + "e.nombreevento, e.direccionevento, te.nombretipoevento, es.nombreestadoreserva "
                    + "FROM reserva r "
                    + "JOIN evento e ON r.fkidevento = e.pkidevento "
                    + "JOIN tipoevento te ON e.fkidtipoevento = te.pkidtipoevento "
                    + "JOIN estadoreserva es ON r.fkidestadoreserva = es.pkidestadoreserva "
                    + "WHERE r.pkidreserva = ? AND r.fkidusuario = ?";
            
            try (PreparedStatement ps = con.prepareStatement(sqlReserva)) {
                ps.setInt(1, idReserva);
                ps.setInt(2, cedulaUsuario);
                
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    
                    reserva.idReserva = rs.getInt("pkidreserva");
                    reserva.fechaInicio = rs.getDate("fechainicoreserva");
                    reserva.fechaFin = rs.getDate("fechafinreserva");
                    reserva.nombreEvento = rs.getString("nombreevento");
                    reserva.direccion = rs.getString("direccionevento");
                    reserva.tipoEvento = rs.getString("nombretipoevento");
                    reserva.estadoReserva = rs.getString("nombreestadoreserva");
                }
            }
            
            String sqlTotalReserva = "SELECT SUM(m.preciomobiliario * dr.cantidad) as total "
                    + "FROM detallereserva dr "
                    + "JOIN mobiliario m ON dr.fkidmobiliario = m.pkidmobiliario "
                    + "WHERE dr.fkidreserva = ?";
            
            try (PreparedStatement ps = con.prepareStatement(sqlTotalReserva)) {
                ps.setInt(1, idReserva);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        reserva.totalReserva = rs.getDouble("total");
                    }
                }
            }
            
            String sqlTotalPagado = "SELECT COALESCE(SUM(montopago), 0) as total "
                    + "FROM pago "
                    + "WHERE fkidreserva = ? AND estado = 'APROBADO'";
            
            try (PreparedStatement ps = con.prepareStatement(sqlTotalPagado)) {
                ps.setInt(1, idReserva);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        reserva.totalPagado = rs.getDouble("total");
                    }
                }
            }
            
            return reserva;
        }
    }

    private String obtenerImagenPerfilDeMongoDB(Integer cedulaUsuario) {
        if (cedulaUsuario == null) {
            return null;
        }

        try (MongoClient mongoClient = new MongoClient("localhost", 27017)) {
            MongoDatabase database = mongoClient.getDatabase("imagenes");
            MongoCollection<Document> userImages = database.getCollection("user_profiles");
            
            Document imageDoc = userImages.find(new Document("user_id", cedulaUsuario)).first();
            if (imageDoc != null) {
                String fileName = imageDoc.getString("file_name");
                return "imagen-perfil?cedula=" + cedulaUsuario + "&file=" + fileName;
            }
        } catch (Exception e) {
            System.err.println("Error al obtener imagen de MongoDB: " + e.getMessage());
        }
        return null;
    }

    private void generarPaginaMetodoPago(HttpServletResponse response, String nombreUsuario, 
            String imagenPerfilUrl, ReservaInfo reserva, boolean esEmpleado, Integer idReserva) throws IOException {
        
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
        double saldoPendiente = reserva.totalReserva - reserva.totalPagado;
        double montoMinimo = reserva.totalReserva * 0.5;
        double montoSugerido = reserva.totalReserva * 0.8;
        
        out.println("<!DOCTYPE html>");
        out.println("<html lang='es' data-bs-theme='light'>");
        out.println("<head>");
        out.println("<meta charset='UTF-8'>");
        out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        out.println("<title>Método de Pago | Camaleon Reserva</title>");
        
        out.println("<link href='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css' rel='stylesheet'>");
        out.println("<link rel='stylesheet' href='https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css'>");
        out.println("<link href='https://fonts.googleapis.com/css2?family=Poppins:wght@300;400;500;600&display=swap' rel='stylesheet'>");
        out.println("<link rel='stylesheet' href='https://unpkg.com/aos@next/dist/aos.css'>");
        
        out.println("<style>");
        out.println(":root {");
        out.println("  --primary: #15b5b0;");
        out.println("  --primary-hover: #129a96;");
        out.println("  --primary-light: #e0f7f6;");
        out.println("  --secondary: #6c757d;");
        out.println("  --light: #f8f9fa;");
        out.println("  --dark: #212529;");
        out.println("  --border-radius: 12px;");
        out.println("  --box-shadow: 0 8px 24px rgba(0,0,0,0.08);");
        out.println("  --transition: all 0.3s ease;");
        out.println("}");
        out.println("body {");
        out.println("  font-family: 'Poppins', sans-serif;");
        out.println("  background-color: #f5f7fa;");
        out.println("  color: var(--dark);");
        out.println("}");
        out.println(".navbar {");
        out.println("  padding: 1rem 0;");
        out.println("  box-shadow: 0 2px 10px rgba(0,0,0,0.05);");
        out.println("}");
        out.println(".navbar-brand {");
        out.println("  font-weight: 600;");
        out.println("  font-size: 1.25rem;");
        out.println("}");
        out.println(".payment-container {");
        out.println("  background: white;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("  padding: 2rem;");
        out.println("}");
        out.println(".reservation-info {");
        out.println("  background: var(--primary-light);");
        out.println("  border-radius: var(--border-radius);");
        out.println("  padding: 1.5rem;");
        out.println("}");
        out.println(".payment-method-card {");
        out.println("  border: 2px solid #e9ecef;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  cursor: pointer;");
        out.println("  transition: var(--transition);");
        out.println("}");
        out.println(".payment-method-card:hover {");
        out.println("  border-color: var(--primary);");
        out.println("  transform: translateY(-3px);");
        out.println("}");
        out.println(".payment-method-card.active {");
        out.println("  border-color: var(--primary);");
        out.println("  background-color: var(--primary-light);");
        out.println("}");
        out.println(".payment-method-card.disabled-method {");
        out.println("  opacity: 0.6;");
        out.println("  cursor: not-allowed;");
        out.println("}");
        out.println(".payment-method-icon {");
        out.println("  font-size: 2rem;");
        out.println("  color: var(--primary);");
        out.println("  margin-bottom: 1rem;");
        out.println("}");
        out.println(".price-tag {");
        out.println("  font-weight: 600;");
        out.println("  color: var(--primary);");
        out.println("}");
        out.println(".btn-primary {");
        out.println("  background-color: var(--primary);");
        out.println("  border-color: var(--primary);");
        out.println("  font-weight: 500;");
        out.println("  padding: 0.5rem 1.25rem;");
        out.println("  border-radius: 8px;");
        out.println("  transition: var(--transition);");
        out.println("}");
        out.println(".btn-primary:hover {");
        out.println("  background-color: var(--primary-hover);");
        out.println("  border-color: var(--primary-hover);");
        out.println("  transform: translateY(-2px);");
        out.println("}");
        out.println(".card {");
        out.println("  border: none;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("  transition: var(--transition);");
        out.println("}");
        out.println(".card-header {");
        out.println("  background-color: var(--primary);");
        out.println("  color: white;");
        out.println("  font-weight: 500;");
        out.println("  border-radius: var(--border-radius) var(--border-radius) 0 0 !important;");
        out.println("}");
        out.println(".progress {");
        out.println("  height: 10px;");
        out.println("  border-radius: 5px;");
        out.println("}");
        out.println(".progress-bar {");
        out.println("  background-color: var(--primary);");
        out.println("}");
        out.println("@media (max-width: 768px) {");
        out.println("  .payment-container {");
        out.println("    padding: 1rem;");
        out.println("  }");
        out.println("}");
        out.println(".nequi-logo {");
        out.println("  height: 40px;");
        out.println("}");
        out.println("</style>");
        out.println("</head>");
        
        out.println("<body>");
        
        out.println("<nav class='navbar navbar-expand-lg navbar-light bg-white'>");
        out.println("<div class='container'>");
        out.println("<a class='navbar-brand fw-bold' href='catalogo' style='color: var(--primary)'>");
        out.println("<i class='bi bi-box-seam me-2'></i>Camaleon Reserva");
        out.println("</a>");
        out.println("<div class='d-flex align-items-center'>");
        out.println("<a href='notificaciones' class='mx-2 text-secondary'><i class='bi bi-bell fs-5'></i></a>");
        out.println("<a href='mis-reservas' class='mx-2 text-secondary'><i class='bi bi-calendar-check fs-5'></i></a>");
        out.println("<a href='perfil' class='mx-2'><img src='"+imagenPerfilUrl+"' class='rounded-circle' width='40' height='40' onerror=\"this.src='https://cdn-icons-png.flaticon.com/512/149/149071.png'\"></a>");
        out.println("<span class='ms-2 d-none d-md-inline fw-medium'>"+nombreUsuario+"</span>");
        out.println("</div>");
        out.println("</div>");
        out.println("</nav>");
        
        out.println("<div class='container my-4'>");
        out.println("<div class='payment-container' data-aos='fade-up'>");
        
        out.println("<h2 class='mb-4 fw-bold'><i class='bi bi-credit-card me-2'></i>Método de Pago</h2>");
        
        if (idReserva != null) {
            int porcentajePagado = (int) ((reserva.totalPagado / reserva.totalReserva) * 100);
            out.println("<div class='mb-4'>");
            out.println("<div class='d-flex justify-content-between mb-2'>");
            out.println("<small>Progreso de pago</small>");
            out.println("<small>" + porcentajePagado + "% completado</small>");
            out.println("</div>");
            out.println("<div class='progress'>");
            out.println("<div class='progress-bar' role='progressbar' style='width: " + porcentajePagado + "%' aria-valuenow='" + porcentajePagado + "' aria-valuemin='0' aria-valuemax='100'></div>");
            out.println("</div>");
            out.println("</div>");
        }
        
        out.println("<div class='reservation-info mb-4'>");
        out.println("<h5 class='fw-bold mb-3'><i class='bi bi-calendar-event me-2'></i>" + 
                   (idReserva != null ? "Reserva #" + idReserva : "Nueva Reserva") + 
                   (idReserva != null ? " <span class='badge bg-" + 
                   ("PAGO COMPLETO".equals(reserva.estadoReserva) ? "success" : 
                    "PAGO PARCIAL".equals(reserva.estadoReserva) ? "warning" : "secondary") + 
                   "'>" + reserva.estadoReserva + "</span>" : "") + "</h5>");
        out.println("<div class='row'>");
        out.println("<div class='col-md-6 mb-2'>");
        out.println("<p class='mb-1'><strong>Evento:</strong> " + reserva.nombreEvento + "</p>");
        out.println("<p class='mb-1'><strong>Tipo:</strong> " + reserva.tipoEvento + "</p>");
        out.println("</div>");
        out.println("<div class='col-md-6 mb-2'>");
        out.println("<p class='mb-1'><strong>Fecha:</strong> " + sdf.format(reserva.fechaInicio) + " - " + sdf.format(reserva.fechaFin) + "</p>");
        out.println("<p class='mb-1'><strong>Dirección:</strong> " + reserva.direccion + "</p>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        
        out.println("<div class='card mb-4'>");
        out.println("<div class='card-header'><i class='bi bi-receipt me-2'></i>Resumen de Pago</div>");
        out.println("<div class='card-body'>");
        out.println("<div class='d-flex justify-content-between mb-3'>");
        out.println("<span>Total Reserva:</span>");
        out.println("<span class='fw-bold'>$" + String.format("%,.2f", reserva.totalReserva) + "</span>");
        out.println("</div>");
        
        if (idReserva != null) {
            out.println("<div class='d-flex justify-content-between mb-3'>");
            out.println("<span>Pagado:</span>");
            out.println("<span class='text-success'>$" + String.format("%,.2f", reserva.totalPagado) + "</span>");
            out.println("</div>");
        }
        
        out.println("<div class='d-flex justify-content-between fw-bold'>");
        out.println("<span>Saldo " + (idReserva != null ? "Pendiente" : "a Pagar") + ":</span>");
        out.println("<span class='price-tag'>$" + String.format("%,.2f", saldoPendiente) + "</span>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        
        out.println("<div class='row mb-4'>");
        out.println("<div class='col-lg-8'>");
        out.println("<div class='card'>");
        out.println("<div class='card-header'><i class='bi bi-credit-card-2-front me-2'></i>Selecciona método de pago</div>");
        out.println("<div class='card-body'>");
        
        out.println("<div class='row'>");
        out.println("<div class='col-md-6 mb-3'>");
        out.println("<div class='card payment-method-card h-100' onclick='selectPaymentMethod(2)'>");
        out.println("<div class='card-body text-center'>");
        out.println("<div class='payment-method-icon'><img src='https://images.seeklogo.com/logo-png/40/2/nequi-logo-png_seeklogo-404357.png' alt='Nequi' class='nequi-logo'></div>");
        out.println("<h5>Pago Nequi</h5>");
        out.println("<p class='small text-muted'>Pago seguro con tu cuenta Nequi</p>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        
        out.println("<div class='col-md-6 mb-3'>");
        out.println("<div class='card payment-method-card h-100 " + (esEmpleado ? "" : "disabled-method") + "' " + 
                   (esEmpleado ? "onclick='selectPaymentMethod(3)'" : "") + ">");
        out.println("<div class='card-body text-center'>");
        out.println("<div class='payment-method-icon'><i class='bi bi-cash'></i></div>");
        out.println("<h5>Efectivo</h5>");
        out.println("<p class='small text-muted'>" + (esEmpleado ? "Pago en efectivo" : "Solo para empleados") + "</p>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        
        out.println("<div id='payment-info-2' class='payment-info' style='display:none;'>");
        out.println("<div class='alert alert-info'>");
        out.println("<h5><i class='bi bi-info-circle me-2'></i>Pago con Nequi</h5>");
        out.println("<p>Serás redirigido a confirmar el pago con tu número Nequi y código de confirmación</p>");
        out.println("</div>");
        out.println("</div>");
        
        if (esEmpleado) {
            out.println("<div id='payment-info-3' class='payment-info' style='display:none;'>");
            out.println("<div class='alert alert-info'>");
            out.println("<h5><i class='bi bi-info-circle me-2'></i>Pago en Efectivo</h5>");
            out.println("<p>Registra el pago en efectivo realizado por el cliente</p>");
            out.println("</div>");
            out.println("</div>");
        }
        
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        
        out.println("<div class='col-lg-4'>");
        out.println("<div class='card'>");
        out.println("<div class='card-header'><i class='bi bi-cash-coin me-2'></i>Realizar Pago</div>");
        out.println("<div class='card-body'>");
        
        out.println("<form method='POST' action='metodo-pago'>");
        out.println("<input type='hidden' name='action' value='procesarPago'>");
        if (idReserva != null) {
            out.println("<input type='hidden' name='idReserva' value='" + idReserva + "'>");
        }
        out.println("<input type='hidden' id='selectedMethod' name='metodo_pago' value=''>");
        
        out.println("<div class='mb-3'>");
        out.println("<label for='monto' class='form-label'>Monto a pagar</label>");
        out.println("<input type='number' class='form-control' id='monto' name='monto' " +
                "value='" + String.format(Locale.US, "%.2f", montoSugerido) + "' " +
                "min='" + String.format(Locale.US, "%.2f", montoMinimo) + "' " +
                "max='" + String.format(Locale.US, "%.2f", saldoPendiente) + "' " +
                "step='0.01' required>");
        out.println("<div class='form-text'>Sugerido: $" + String.format("%,.2f", montoSugerido) + " (80% del total) | Mínimo: $" + String.format("%,.2f", montoMinimo) + " (50% del total)</div>");
        out.println("</div>");
        
        out.println("<div class='d-grid gap-2'>");
        out.println("<button type='submit' id='submitBtn' class='btn btn-primary btn-lg' disabled>");
        out.println("<i class='bi bi-lock me-2'></i>Proceder al pago");
        out.println("</button>");
        out.println("<a href='catalogo' class='btn btn-outline-secondary'>");
        out.println("<i class='bi bi-arrow-left me-2'></i>Seguir reservando");
        out.println("</a>");
        out.println("</div>");
        out.println("</form>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        
        out.println("</div>");
        out.println("</div>");
        
        out.println("<script src='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js'></script>");
        out.println("<script src='https://unpkg.com/aos@next/dist/aos.js'></script>");
        out.println("<script>");
        out.println("AOS.init({ duration: 800, once: true });");
        out.println("function selectPaymentMethod(method) {");
        out.println("  document.querySelectorAll('.payment-method-card').forEach(card => {");
        out.println("    card.classList.remove('active');");
        out.println("  });");
        out.println("  document.querySelectorAll('.payment-info').forEach(info => {");
        out.println("    info.style.display = 'none';");
        out.println("  });");
        out.println("  const selectedCard = event.currentTarget;");
        out.println("  if (!selectedCard.classList.contains('disabled-method')) {");
        out.println("    selectedCard.classList.add('active');");
        out.println("    document.getElementById('payment-info-' + method).style.display = 'block';");
        out.println("    document.getElementById('selectedMethod').value = method;");
        out.println("    document.getElementById('submitBtn').disabled = false;");
        out.println("  }");
        out.println("}");
        out.println("</script>");
        
        out.println("</body>");
        out.println("</html>");
    }

    private static class ReservaInfo {
        public int idReserva;
        public Date fechaInicio;
        public Date fechaFin;
        public String direccion;
        public String nombreEvento;
        public String tipoEvento;
        public String estadoReserva;
        public double totalReserva;
        public double totalPagado;
    }
}