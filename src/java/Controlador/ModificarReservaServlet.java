package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;

@WebServlet(name = "ModificarReservaServlet", urlPatterns = {"/modificar-reserva"})
public class ModificarReservaServlet extends HttpServlet {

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

        String idReservaParam = request.getParameter("idReserva");
        String accion = request.getParameter("accion");
        
        if ("eliminar".equals(accion)) {
            if (idReservaParam == null || idReservaParam.isEmpty()) {
                response.sendRedirect(request.getContextPath() + "/mis-reservas?error=ID de reserva no especificado");
                return;
            }
            
            try {
                int idReserva = Integer.parseInt(idReservaParam);
                eliminarReservaCompleta(idReserva);
                response.sendRedirect(request.getContextPath() + "/mis-reservas?mensaje=Reserva eliminada correctamente");
                return;
            } catch (NumberFormatException e) {
                response.sendRedirect(request.getContextPath() + "/mis-reservas?error=ID de reserva inválido");
                return;
            } catch (SQLException e) {
                response.sendRedirect(request.getContextPath() + "/mis-reservas?error=Error al eliminar la reserva: " + e.getMessage());
                return;
            }
        }

        if (idReservaParam == null || idReservaParam.isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/mis-reservas?error=ID de reserva no especificado");
            return;
        }

        try {
            int idReserva = Integer.parseInt(idReservaParam);
            
            ReservaCompleta reserva = obtenerReservaCompleta(idReserva);
            if (reserva == null) {
                response.sendRedirect(request.getContextPath() + "/mis-reservas?error=Reserva no encontrada");
                return;
            }
            
            List<TipoEvento> tiposEvento = obtenerTiposEvento();
            List<Mobiliario> mobiliarioDisponible = obtenerMobiliarioDisponible(reserva.fechaInicio, reserva.fechaFin);
            
            response.setContentType("text/html;charset=UTF-8");
            PrintWriter out = response.getWriter();
            mostrarFormularioEdicion(out, reserva, tiposEvento, mobiliarioDisponible, request);

        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/mis-reservas?error=ID de reserva inválido");
        } catch (SQLException e) {
            response.sendRedirect(request.getContextPath() + "/mis-reservas?error=Error al cargar datos de la reserva: " + e.getMessage());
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

        String idReservaParam = request.getParameter("idReserva");
        if (idReservaParam == null || idReservaParam.isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/mis-reservas?error=ID de reserva no especificado");
            return;
        }

        try {
            int idReserva = Integer.parseInt(idReservaParam);
            procesarModificacionReserva(request, idReserva);
            response.sendRedirect(request.getContextPath() + "/mis-reservas?mensaje=Reserva modificada correctamente");

        } catch (NumberFormatException e) {
            response.sendRedirect(request.getContextPath() + "/mis-reservas?error=ID de reserva inválido");
        } catch (SQLException | ParseException e) {
            response.sendRedirect(request.getContextPath() + "/mis-reservas?error=Error al modificar la reserva: " + e.getMessage());
        }
    }

    private void eliminarReservaCompleta(int idReserva) throws SQLException, UnsupportedEncodingException {
        Connection con = null;
        try {
            con = dataSource.getConnection();
            con.setAutoCommit(false);
            
            int idEvento = obtenerIdEventoDeReserva(con, idReserva);
            Map<Integer, Integer> detalles = obtenerDetallesReservaActuales(con, idReserva);
            
            String deleteMobiliarioEventoSql = "DELETE FROM mobiliarioevento WHERE fkidevento = ?";
            try (PreparedStatement ps = con.prepareStatement(deleteMobiliarioEventoSql)) {
                ps.setInt(1, idEvento);
                ps.executeUpdate();
            }
            
            String deleteFacturasSql = "DELETE f FROM factura f " +
                                     "JOIN pago p ON f.fkidpago = p.pkidpago " +
                                     "WHERE p.fkidreserva = ?";
            try (PreparedStatement ps = con.prepareStatement(deleteFacturasSql)) {
                ps.setInt(1, idReserva);
                ps.executeUpdate();
            }
            
            String deletePagosSql = "DELETE FROM pago WHERE fkidreserva = ?";
            try (PreparedStatement ps = con.prepareStatement(deletePagosSql)) {
                ps.setInt(1, idReserva);
                ps.executeUpdate();
            }
            
            String updateInventarioSql = "UPDATE mobiliario SET cantidadmobiliario = cantidadmobiliario + ? WHERE pkidmobiliario = ?";
            try (PreparedStatement ps = con.prepareStatement(updateInventarioSql)) {
                for (Map.Entry<Integer, Integer> detalle : detalles.entrySet()) {
                    ps.setInt(1, detalle.getValue());
                    ps.setInt(2, detalle.getKey());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            
            String deleteDetallesSql = "DELETE FROM detallereserva WHERE fkidreserva = ?";
            try (PreparedStatement ps = con.prepareStatement(deleteDetallesSql)) {
                ps.setInt(1, idReserva);
                ps.executeUpdate();
            }
            
            String deleteReservaSql = "DELETE FROM reserva WHERE pkidreserva = ?";
            try (PreparedStatement ps = con.prepareStatement(deleteReservaSql)) {
                ps.setInt(1, idReserva);
                ps.executeUpdate();
            }
            
            String deleteEventoSql = "DELETE FROM evento WHERE pkidevento = ?";
            try (PreparedStatement ps = con.prepareStatement(deleteEventoSql)) {
                ps.setInt(1, idEvento);
                ps.executeUpdate();
            }
            
            con.commit();
        } catch (SQLException e) {
            if (con != null) {
                con.rollback();
            }
            String errorMsg = URLEncoder.encode("Error al eliminar la reserva: " + e.getMessage(), "UTF-8");
            throw new SQLException(errorMsg);
        } finally {
            if (con != null) {
                con.setAutoCommit(true);
                con.close();
            }
        }
    }

    private static class ReservaCompleta {
        public int idReserva;
        public Date fechaInicio;
        public Date fechaFin;
        public int idEvento;
        public String nombreEvento;
        public String descripcionEvento;
        public String direccionEvento;
        public int idTipoEvento;
        public String tipoEvento;
        public List<DetalleReserva> detalles;
        
        public ReservaCompleta() {
            this.detalles = new ArrayList<>();
        }
    }

    private static class DetalleReserva {
        public int idMobiliario;
        public String nombreMobiliario;
        public int cantidad;
        public double precio;
        public String categoria;
    }

    private static class TipoEvento {
        public int id;
        public String nombre;
    }

    private static class Mobiliario {
        public int id;
        public String nombre;
        public String categoria;
        public double precio;
        public int cantidadDisponible;
    }

    private ReservaCompleta obtenerReservaCompleta(int idReserva) throws SQLException {
        ReservaCompleta reserva = null;
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            con = dataSource.getConnection();
            
            String sql = "SELECT r.*, e.*, te.nombretipoevento " +
                         "FROM reserva r " +
                         "JOIN evento e ON r.fkidevento = e.pkidevento " +
                         "JOIN tipoevento te ON e.fkidtipoevento = te.pkidtipoevento " +
                         "WHERE r.pkidreserva = ?";
            
            ps = con.prepareStatement(sql);
            ps.setInt(1, idReserva);
            rs = ps.executeQuery();

            if (rs.next()) {
                reserva = new ReservaCompleta();
                reserva.idReserva = rs.getInt("pkidreserva");
                reserva.fechaInicio = rs.getDate("fechainicoreserva");
                reserva.fechaFin = rs.getDate("fechafinreserva");
                reserva.idEvento = rs.getInt("pkidevento");
                reserva.nombreEvento = rs.getString("nombreevento");
                reserva.descripcionEvento = rs.getString("descripcionevento");
                reserva.direccionEvento = rs.getString("direccionevento");
                reserva.idTipoEvento = rs.getInt("fkidtipoevento");
                reserva.tipoEvento = rs.getString("nombretipoevento");
                
                reserva.detalles = obtenerDetallesReserva(con, idReserva);
            }
        } finally {
            if (rs != null) rs.close();
            if (ps != null) ps.close();
            if (con != null) con.close();
        }

        return reserva;
    }

    private List<DetalleReserva> obtenerDetallesReserva(Connection con, int idReserva) throws SQLException {
        List<DetalleReserva> detalles = new ArrayList<>();
        PreparedStatement ps = null;
        ResultSet rs = null;
        
        try {
            String sql = "SELECT dr.fkidmobiliario, m.nombremobiliario, dr.cantidad, m.preciomobiliario, c.nombrecategoria " +
                         "FROM detallereserva dr " +
                         "JOIN mobiliario m ON dr.fkidmobiliario = m.pkidmobiliario " +
                         "JOIN categoria c ON m.fkidcategoria = c.pkidcategoria " +
                         "WHERE dr.fkidreserva = ?";
            
            ps = con.prepareStatement(sql);
            ps.setInt(1, idReserva);
            rs = ps.executeQuery();
            
            while (rs.next()) {
                DetalleReserva detalle = new DetalleReserva();
                detalle.idMobiliario = rs.getInt("fkidmobiliario");
                detalle.nombreMobiliario = rs.getString("nombremobiliario");
                detalle.cantidad = rs.getInt("cantidad");
                detalle.precio = rs.getDouble("preciomobiliario");
                detalle.categoria = rs.getString("nombrecategoria");
                
                detalles.add(detalle);
            }
        } finally {
            if (rs != null) rs.close();
            if (ps != null) ps.close();
        }
        
        return detalles;
    }

    private List<TipoEvento> obtenerTiposEvento() throws SQLException {
        List<TipoEvento> tipos = new ArrayList<>();
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            con = dataSource.getConnection();
            String sql = "SELECT pkidtipoevento, nombretipoevento FROM tipoevento";
            
            ps = con.prepareStatement(sql);
            rs = ps.executeQuery();
            
            while (rs.next()) {
                TipoEvento tipo = new TipoEvento();
                tipo.id = rs.getInt("pkidtipoevento");
                tipo.nombre = rs.getString("nombretipoevento");
                
                tipos.add(tipo);
            }
        } finally {
            if (rs != null) rs.close();
            if (ps != null) ps.close();
            if (con != null) con.close();
        }

        return tipos;
    }

    private List<Mobiliario> obtenerMobiliarioDisponible(Date fechaInicio, Date fechaFin) throws SQLException {
        List<Mobiliario> mobiliario = new ArrayList<>();
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;

        try {
            con = dataSource.getConnection();
            
            String sql = "SELECT m.pkidmobiliario, m.nombremobiliario, c.nombrecategoria, m.preciomobiliario, m.cantidadmobiliario, "
                       + "COALESCE(SUM(CASE WHEN dr.fkidmobiliario IS NOT NULL THEN dr.cantidad ELSE 0 END), 0) as cantidad_reservada "
                       + "FROM mobiliario m "
                       + "JOIN categoria c ON m.fkidcategoria = c.pkidcategoria "
                       + "LEFT JOIN detallereserva dr ON m.pkidmobiliario = dr.fkidmobiliario "
                       + "LEFT JOIN reserva r ON dr.fkidreserva = r.pkidreserva "
                       + "AND ((r.fechainicoreserva <= ? AND r.fechafinreserva >= ?) "
                       + "OR (r.fechainicoreserva BETWEEN ? AND ?) "
                       + "OR (r.fechafinreserva BETWEEN ? AND ?)) "
                       + "WHERE m.estadomobiliario = 'disponible' "
                       + "GROUP BY m.pkidmobiliario, m.nombremobiliario, c.nombrecategoria, m.preciomobiliario, m.cantidadmobiliario "
                       + "HAVING m.cantidadmobiliario - COALESCE(SUM(CASE WHEN dr.fkidmobiliario IS NOT NULL THEN dr.cantidad ELSE 0 END), 0) > 0";
            
            ps = con.prepareStatement(sql);
            ps.setDate(1, new java.sql.Date(fechaFin.getTime()));
            ps.setDate(2, new java.sql.Date(fechaInicio.getTime()));
            ps.setDate(3, new java.sql.Date(fechaInicio.getTime()));
            ps.setDate(4, new java.sql.Date(fechaFin.getTime()));
            ps.setDate(5, new java.sql.Date(fechaInicio.getTime()));
            ps.setDate(6, new java.sql.Date(fechaFin.getTime()));
            
            rs = ps.executeQuery();
            
            while (rs.next()) {
                Mobiliario item = new Mobiliario();
                item.id = rs.getInt("pkidmobiliario");
                item.nombre = rs.getString("nombremobiliario");
                item.categoria = rs.getString("nombrecategoria");
                item.precio = rs.getDouble("preciomobiliario");
                int cantidadTotal = rs.getInt("cantidadmobiliario");
                int cantidadReservada = rs.getInt("cantidad_reservada");
                item.cantidadDisponible = cantidadTotal - cantidadReservada;
                
                mobiliario.add(item);
            }
        } finally {
            if (rs != null) rs.close();
            if (ps != null) ps.close();
            if (con != null) con.close();
        }

        return mobiliario;
    }

    private void procesarModificacionReserva(HttpServletRequest request, int idReserva) 
            throws SQLException, ParseException {
        Connection con = null;
        try {
            con = dataSource.getConnection();
            con.setAutoCommit(false);
            
            actualizarEvento(con, request, idReserva);
            actualizarReserva(con, request, idReserva);
            actualizarMobiliario(con, request, idReserva);
            
            con.commit();
        } catch (SQLException e) {
            if (con != null) {
                con.rollback();
            }
            throw e;
        } finally {
            if (con != null) {
                con.setAutoCommit(true);
                con.close();
            }
        }
    }

    private void actualizarEvento(Connection con, HttpServletRequest request, int idReserva) 
            throws SQLException, ParseException {
        int idEvento = obtenerIdEventoDeReserva(con, idReserva);
        
        String sql = "UPDATE evento SET " +
                     "nombreevento = ?, " +
                     "descripcionevento = ?, " +
                     "direccionevento = ?, " +
                     "fkidtipoevento = ? " +
                     "WHERE pkidevento = ?";
        
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, request.getParameter("nombreEvento"));
            ps.setString(2, request.getParameter("descripcionEvento"));
            ps.setString(3, request.getParameter("direccionEvento"));
            ps.setInt(4, Integer.parseInt(request.getParameter("tipoEvento")));
            ps.setInt(5, idEvento);
            
            ps.executeUpdate();
        }
    }

    private int obtenerIdEventoDeReserva(Connection con, int idReserva) throws SQLException {
        String sql = "SELECT fkidevento FROM reserva WHERE pkidreserva = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idReserva);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("fkidevento");
                }
            }
        }
        throw new SQLException("No se encontró el evento asociado a la reserva");
    }

    private void actualizarReserva(Connection con, HttpServletRequest request, int idReserva) 
            throws SQLException, ParseException {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
        
        String sql = "UPDATE reserva SET " +
                     "fechainicoreserva = ?, " +
                     "fechafinreserva = ? " +
                     "WHERE pkidreserva = ?";
        
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, new java.sql.Date(dateFormat.parse(request.getParameter("fechaInicio")).getTime()));
            ps.setDate(2, new java.sql.Date(dateFormat.parse(request.getParameter("fechaFin")).getTime()));
            ps.setInt(3, idReserva);
            
            ps.executeUpdate();
        }
    }

    private void actualizarMobiliario(Connection con, HttpServletRequest request, int idReserva) 
            throws SQLException {
        Map<Integer, Integer> detallesActuales = obtenerDetallesReservaActuales(con, idReserva);
        Map<Integer, Integer> nuevosDetalles = new HashMap<>();
        String[] mobiliarioIds = request.getParameterValues("mobiliarioId");
        String[] cantidades = request.getParameterValues("cantidad");
        
        if (mobiliarioIds != null && cantidades != null && mobiliarioIds.length == cantidades.length) {
            for (int i = 0; i < mobiliarioIds.length; i++) {
                int mobiliarioId = Integer.parseInt(mobiliarioIds[i]);
                int cantidad = Integer.parseInt(cantidades[i]);
                if (cantidad > 0) {
                    nuevosDetalles.put(mobiliarioId, cantidad);
                }
            }
        }
        
        for (Map.Entry<Integer, Integer> entry : nuevosDetalles.entrySet()) {
            int mobiliarioId = entry.getKey();
            int cantidadSolicitada = entry.getValue();
            
            int cantidadActualReservada = detallesActuales.getOrDefault(mobiliarioId, 0);
            
            String checkSql = "SELECT " +
                              "    m.cantidadmobiliario as cantidad_disponible, " +
                              "    COALESCE(SUM(CASE WHEN dr.fkidreserva != ? THEN dr.cantidad ELSE 0 END), 0) as cantidad_reservada_otros " +
                              "FROM mobiliario m " +
                              "LEFT JOIN detallereserva dr ON m.pkidmobiliario = dr.fkidmobiliario " +
                              "WHERE m.pkidmobiliario = ? " +
                              "GROUP BY m.pkidmobiliario, m.cantidadmobiliario";
            
            try (PreparedStatement psCheck = con.prepareStatement(checkSql)) {
                psCheck.setInt(1, idReserva);
                psCheck.setInt(2, mobiliarioId);
                ResultSet rs = psCheck.executeQuery();
                if (rs.next()) {
                    int cantidadDisponible = rs.getInt("cantidad_disponible");
                    int cantidadReservadaOtros = rs.getInt("cantidad_reservada_otros");
                    int disponibleReal = cantidadDisponible + cantidadActualReservada - cantidadReservadaOtros;
                    
                    if (cantidadSolicitada > disponibleReal) {
                        con.rollback();
                        throw new SQLException("No hay suficiente cantidad disponible del mobiliario ID: " + mobiliarioId + 
                                              ". Cantidad disponible: " + cantidadDisponible + 
                                              ", reservada por otros: " + cantidadReservadaOtros +
                                              ", tenías reservado: " + cantidadActualReservada +
                                              ", disponible real: " + disponibleReal + 
                                              ", solicitada: " + cantidadSolicitada);
                    }
                } else {
                    throw new SQLException("Mobiliario no encontrado: " + mobiliarioId);
                }
            }
        }
        
        if (!detallesActuales.isEmpty()) {
            String devolverSql = "UPDATE mobiliario SET cantidadmobiliario = cantidadmobiliario + ? WHERE pkidmobiliario = ?";
            try (PreparedStatement psDevolver = con.prepareStatement(devolverSql)) {
                for (Map.Entry<Integer, Integer> entry : detallesActuales.entrySet()) {
                    psDevolver.setInt(1, entry.getValue());
                    psDevolver.setInt(2, entry.getKey());
                    psDevolver.addBatch();
                }
                psDevolver.executeBatch();
            }
        }

        if (!nuevosDetalles.isEmpty()) {
            String reservarSql = "UPDATE mobiliario SET cantidadmobiliario = cantidadmobiliario - ? WHERE pkidmobiliario = ?";
            try (PreparedStatement psReservar = con.prepareStatement(reservarSql)) {
                for (Map.Entry<Integer, Integer> entry : nuevosDetalles.entrySet()) {
                    psReservar.setInt(1, entry.getValue());
                    psReservar.setInt(2, entry.getKey());
                    psReservar.addBatch();
                }
                psReservar.executeBatch();
            }
        }
        
        String deleteSql = "DELETE FROM detallereserva WHERE fkidreserva = ?";
        try (PreparedStatement psDelete = con.prepareStatement(deleteSql)) {
            psDelete.setInt(1, idReserva);
            psDelete.executeUpdate();
        }
        
        if (!nuevosDetalles.isEmpty()) {
            String insertSql = "INSERT INTO detallereserva (fkidreserva, fkidmobiliario, cantidad) VALUES (?, ?, ?)";
            try (PreparedStatement psInsert = con.prepareStatement(insertSql)) {
                for (Map.Entry<Integer, Integer> entry : nuevosDetalles.entrySet()) {
                    psInsert.setInt(1, idReserva);
                    psInsert.setInt(2, entry.getKey());
                    psInsert.setInt(3, entry.getValue());
                    psInsert.addBatch();
                }
                psInsert.executeBatch();
            }
        }
    }
    
    private Map<Integer, Integer> obtenerDetallesReservaActuales(Connection con, int idReserva) throws SQLException {
        Map<Integer, Integer> detalles = new HashMap<>();
        String sql = "SELECT fkidmobiliario, cantidad FROM detallereserva WHERE fkidreserva = ?";
        
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idReserva);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    detalles.put(rs.getInt("fkidmobiliario"), rs.getInt("cantidad"));
                }
            }
        }
        return detalles;
    }

    private Date obtenerFechaReserva(Connection con, int idReserva, String campoFecha) throws SQLException {
        String sql = "SELECT " + campoFecha + " FROM reserva WHERE pkidreserva = ?";
        
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idReserva);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDate(campoFecha);
                }
            }
        }
        throw new SQLException("No se pudo obtener la fecha de la reserva");
    }

    private void mostrarFormularioEdicion(PrintWriter out, ReservaCompleta reserva, 
                                        List<TipoEvento> tiposEvento, 
                                        List<Mobiliario> mobiliarioDisponible,
                                        HttpServletRequest request) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
        
        out.println("<!DOCTYPE html>");
        out.println("<html lang='es' data-bs-theme='light'>");
        out.println("<head>");
        out.println("<meta charset='UTF-8'>");
        out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        out.println("<title>Modificar Reserva | Camaleon Reserva</title>");
        
        // CDNs
        out.println("<link href='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css' rel='stylesheet'>");
        out.println("<link rel='stylesheet' href='https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css'>");
        out.println("<link rel='stylesheet' href='https://unpkg.com/aos@next/dist/aos.css'>");
        out.println("<link href='https://fonts.googleapis.com/css2?family=Poppins:wght@300;400;500;600&display=swap' rel='stylesheet'>");
        
        // Estilos personalizados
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
        out.println(".hero-section {");
        out.println("  background: linear-gradient(135deg, rgba(21,181,176,0.9) 0%, rgba(16,158,153,0.9) 100%), url('https://images.unsplash.com/photo-1556740738-b6a63e27c4df') no-repeat center;");
        out.println("  background-size: cover;");
        out.println("  color: white;");
        out.println("  padding: 3rem 0;");
        out.println("  margin-bottom: 2rem;");
        out.println("  border-radius: 0 0 var(--border-radius) var(--border-radius);");
        out.println("}");
        out.println(".hero-title {");
        out.println("  font-weight: 700;");
        out.println("  font-size: 2rem;");
        out.println("  margin-bottom: 1rem;");
        out.println("}");
        out.println(".form-container {");
        out.println("  background: white;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("  padding: 2rem;");
        out.println("  margin-bottom: 2rem;");
        out.println("}");
        out.println(".card {");
        out.println("  border: none;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("  margin-bottom: 1.5rem;");
        out.println("}");
        out.println(".card-header {");
        out.println("  background-color: var(--primary);");
        out.println("  color: white;");
        out.println("  border-radius: var(--border-radius) var(--border-radius) 0 0 !important;");
        out.println("  padding: 1rem 1.5rem;");
        out.println("}");
        out.println(".btn-primary {");
        out.println("  background-color: var(--primary);");
        out.println("  border-color: var(--primary);");
        out.println("  font-weight: 500;");
        out.println("  padding: 0.5rem 1.5rem;");
        out.println("  border-radius: 8px;");
        out.println("  transition: var(--transition);");
        out.println("}");
        out.println(".btn-primary:hover {");
        out.println("  background-color: var(--primary-hover);");
        out.println("  border-color: var(--primary-hover);");
        out.println("}");
        out.println(".mobiliario-item {");
        out.println("  border: 1px solid #e9ecef;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  padding: 1rem;");
        out.println("  margin-bottom: 1rem;");
        out.println("  transition: var(--transition);");
        out.println("}");
        out.println(".mobiliario-item:hover {");
        out.println("  box-shadow: 0 5px 15px rgba(0,0,0,0.1);");
        out.println("}");
        out.println(".mobiliario-seleccionado {");
        out.println("  background-color: var(--primary-light);");
        out.println("  border-color: var(--primary);");
        out.println("}");
        out.println(".badge-category {");
        out.println("  background: var(--primary-light);");
        out.println("  color: var(--primary);");
        out.println("  font-weight: 500;");
        out.println("  font-size: 0.75rem;");
        out.println("  padding: 0.35rem 0.65rem;");
        out.println("}");
        out.println(".price-tag {");
        out.println("  font-weight: 600;");
        out.println("  color: var(--primary);");
        out.println("}");
        out.println(".form-control, .form-select {");
        out.println("  border-radius: 8px;");
        out.println("  padding: 0.5rem 0.75rem;");
        out.println("}");
        out.println(".total-reserva {");
        out.println("  font-size: 1.25rem;");
        out.println("  font-weight: 600;");
        out.println("}");
        out.println("@media (max-width: 768px) {");
        out.println("  .hero-title { font-size: 1.75rem; }");
        out.println("  .form-container { padding: 1.5rem; }");
        out.println("}");
        out.println("</style>");
        out.println("</head>");
        
        out.println("<body>");
        
        // Barra de navegación
        out.println("<nav class='navbar navbar-expand-lg navbar-light bg-white'>");
        out.println("<div class='container'>");
        out.println("<a class='navbar-brand fw-bold' href='catalogo' style='color: var(--primary)'>");
        out.println("<i class='bi bi-box-seam me-2'></i>Camaleon Reserva");
        out.println("</a>");
        out.println("<div class='d-flex align-items-center'>");
        out.println("<a href='notificaciones' class='mx-2 text-secondary'><i class='bi bi-bell fs-5'></i></a>");
        out.println("<a href='mis-reservas' class='mx-2 text-secondary'><i class='bi bi-calendar-check fs-5'></i></a>");
        out.println("<span class='ms-2 d-none d-md-inline fw-medium'>" + request.getSession().getAttribute("nombreUsuario") + "</span>");
        out.println("</div>");
        out.println("</div>");
        out.println("</nav>");
        
        // Sección hero
        out.println("<section class='hero-section'>");
        out.println("<div class='container'>");
        out.println("<div class='row align-items-center'>");
        out.println("<div class='col-md-8 mx-auto text-center'>");
        out.println("<h1 class='hero-title'>Modificar Reserva</h1>");
        out.println("<p class='lead'>Actualiza los detalles de tu evento y mobiliario</p>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        out.println("</section>");
        
        // Contenido principal
        out.println("<div class='container'>");
        out.println("<div class='form-container mx-auto'>");
        
        out.println("<form method='post' action='" + request.getContextPath() + "/modificar-reserva'>");
        out.println("<input type='hidden' name='idReserva' value='" + reserva.idReserva + "'>");
        
        // Sección de datos del evento
        out.println("<div class='card mb-4'>");
        out.println("<div class='card-header'>");
        out.println("<h5 class='mb-0'><i class='bi bi-calendar-event me-2'></i>Datos del Evento</h5>");
        out.println("</div>");
        out.println("<div class='card-body'>");
        
        out.println("<div class='row g-3 mb-3'>");
        out.println("<div class='col-md-6'>");
        out.println("<label for='nombreEvento' class='form-label'>Nombre del Evento</label>");
        out.println("<input type='text' class='form-control' id='nombreEvento' name='nombreEvento' value='" + reserva.nombreEvento + "' required>");
        out.println("</div>");
        
        out.println("<div class='col-md-6'>");
        out.println("<label for='tipoEvento' class='form-label'>Tipo de Evento</label>");
        out.println("<select class='form-select' id='tipoEvento' name='tipoEvento' required>");
        for (TipoEvento tipo : tiposEvento) {
            out.println("<option value='" + tipo.id + "' " + (tipo.id == reserva.idTipoEvento ? "selected" : "") + ">" + tipo.nombre + "</option>");
        }
        out.println("</select>");
        out.println("</div>");
        out.println("</div>");
        
        out.println("<div class='mb-3'>");
        out.println("<label for='descripcionEvento' class='form-label'>Descripción</label>");
        out.println("<textarea class='form-control' id='descripcionEvento' name='descripcionEvento' rows='3'>" + (reserva.descripcionEvento != null ? reserva.descripcionEvento : "") + "</textarea>");
        out.println("</div>");
        
        out.println("<div class='mb-3'>");
        out.println("<label for='direccionEvento' class='form-label'>Dirección</label>");
        out.println("<input type='text' class='form-control' id='direccionEvento' name='direccionEvento' value='" + reserva.direccionEvento + "' required>");
        out.println("</div>");
        
        out.println("</div>");
        out.println("</div>");
        
        // Sección de fechas
        out.println("<div class='card mb-4'>");
        out.println("<div class='card-header'>");
        out.println("<h5 class='mb-0'><i class='bi bi-calendar-range me-2'></i>Fechas de Reserva</h5>");
        out.println("</div>");
        out.println("<div class='card-body'>");
        
        out.println("<div class='row g-3'>");
        out.println("<div class='col-md-6'>");
        out.println("<label for='fechaInicio' class='form-label'>Fecha de Inicio</label>");
        out.println("<input type='date' class='form-control' id='fechaInicio' name='fechaInicio' value='" + dateFormat.format(reserva.fechaInicio) + "' required>");
        out.println("</div>");
        
        out.println("<div class='col-md-6'>");
        out.println("<label for='fechaFin' class='form-label'>Fecha de Fin</label>");
        out.println("<input type='date' class='form-control' id='fechaFin' name='fechaFin' value='" + dateFormat.format(reserva.fechaFin) + "' required>");
        out.println("</div>");
        out.println("</div>");
        
        out.println("</div>");
        out.println("</div>");
        
        // Sección de mobiliario
        out.println("<div class='card mb-4'>");
        out.println("<div class='card-header'>");
        out.println("<h5 class='mb-0'><i class='bi bi-box-seam me-2'></i>Mobiliario</h5>");
        out.println("</div>");
        out.println("<div class='card-body'>");
        
        // Mobiliario disponible
        out.println("<div class='mb-4'>");
        out.println("<h6 class='mb-3'><i class='bi bi-plus-circle me-1'></i>Agregar Mobiliario Disponible</h6>");
        
        if (mobiliarioDisponible.isEmpty()) {
            out.println("<div class='alert alert-info'>No hay mobiliario disponible para las fechas seleccionadas</div>");
        } else {
            out.println("<div class='row g-3'>");
            for (Mobiliario item : mobiliarioDisponible) {
                out.println("<div class='col-md-6'>");
                out.println("<div class='mobiliario-item'>");
                out.println("<div class='d-flex justify-content-between mb-2'>");
                out.println("<span class='badge badge-category'>" + item.categoria + "</span>");
                out.println("<span class='price-tag'>$" + item.precio + "/día</span>");
                out.println("</div>");
                out.println("<h6 class='fw-medium'>" + item.nombre + "</h6>");
                
                out.println("<div class='form-check mt-3'>");
                out.println("<input class='form-check-input mobiliario-check' type='checkbox' value='" + item.id + "' id='mob-" + item.id + "' name='mobiliarioId' data-precio='" + item.precio + "'>");
                out.println("<label class='form-check-label' for='mob-" + item.id + "'>");
                out.println("Seleccionar este artículo");
                out.println("</label>");
                out.println("</div>");
                
                out.println("<div class='mt-2'>");
                out.println("<label class='form-label'>Cantidad:</label>");
                out.println("<div class='input-group'>");
                out.println("<input type='number' class='form-control cantidad-input' name='cantidad' min='1' max='" + item.cantidadDisponible + "' disabled>");
                out.println("<span class='input-group-text'>Disponible: " + item.cantidadDisponible + "</span>");
                out.println("</div>");
                out.println("</div>");
                out.println("</div>");
                out.println("</div>");
            }
            out.println("</div>");
        }
        out.println("</div>");
        
        // Mobiliario ya seleccionado
        out.println("<div class='mb-4'>");
        out.println("<h6 class='mb-3'><i class='bi bi-check-circle me-1'></i>Mobiliario Seleccionado</h6>");
        
        if (reserva.detalles.isEmpty()) {
            out.println("<div class='alert alert-warning'>No hay mobiliario seleccionado en esta reserva</div>");
        } else {
            for (DetalleReserva detalle : reserva.detalles) {
                out.println("<div class='mobiliario-item mobiliario-seleccionado mb-3' data-id='" + detalle.idMobiliario + "'>");
                out.println("<input type='hidden' name='mobiliarioId' value='" + detalle.idMobiliario + "'>");
                out.println("<div class='d-flex justify-content-between mb-2'>");
                out.println("<span class='badge badge-category'>" + detalle.categoria + "</span>");
                out.println("<span class='price-tag'>$" + detalle.precio + "/día</span>");
                out.println("</div>");
                out.println("<h6 class='fw-medium'>" + detalle.nombreMobiliario + "</h6>");
                
                out.println("<div class='row mt-3'>");
                out.println("<div class='col-md-4'>");
                out.println("<label class='form-label'>Cantidad:</label>");
                out.println("<input type='number' class='form-control' name='cantidad' value='" + detalle.cantidad + "' min='1' required>");
                out.println("</div>");
                out.println("<div class='col-md-8 d-flex align-items-end'>");
                out.println("<button type='button' class='btn btn-sm btn-danger eliminar-mobiliario'>");
                out.println("<i class='bi bi-trash me-1'></i>Eliminar");
                out.println("</button>");
                out.println("</div>");
                out.println("</div>");
                out.println("</div>");
            }
        }
        out.println("</div>");
        
        out.println("</div>");
        out.println("</div>");
        
        // Resumen y botones
        out.println("<div class='d-flex justify-content-between align-items-center'>");
        out.println("<div>");
        out.println("<a href='" + request.getContextPath() + "/mis-reservas' class='btn btn-secondary'>");
        out.println("<i class='bi bi-arrow-left me-1'></i>Cancelar");
        out.println("</a>");
        out.println("<a href='" + request.getContextPath() + "/modificar-reserva?idReserva=" + reserva.idReserva + "&accion=eliminar' class='btn btn-danger ms-2' onclick=\"return confirm('¿Está seguro que desea eliminar completamente esta reserva?');\">");
        out.println("<i class='bi bi-trash me-1'></i>Eliminar Reserva");
        out.println("</a>");
        out.println("</div>");
        out.println("<button type='submit' class='btn btn-primary'>");
        out.println("<i class='bi bi-save me-1'></i>Guardar Cambios");
        out.println("</button>");
        out.println("</div>");
        
        out.println("</form>");
        out.println("</div>");
        out.println("</div>");
        
        // Scripts
        out.println("<script src='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js'></script>");
        out.println("<script src='https://unpkg.com/aos@next/dist/aos.js'></script>");
        out.println("<script>");
        out.println("AOS.init({ duration: 800, once: true });");
        
        out.println("// Habilitar cantidad cuando se selecciona un mobiliario");
        out.println("document.querySelectorAll('.mobiliario-check').forEach(checkbox => {");
        out.println("  checkbox.addEventListener('change', function() {");
        out.println("    const cantidadInput = this.closest('.mobiliario-item').querySelector('.cantidad-input');");
        out.println("    cantidadInput.disabled = !this.checked;");
        out.println("    if (!this.checked) cantidadInput.value = '';");
        out.println("  });");
        out.println("});");
        
        out.println("// Eliminar mobiliario seleccionado");
        out.println("document.querySelectorAll('.eliminar-mobiliario').forEach(button => {");
        out.println("  button.addEventListener('click', function() {");
        out.println("    this.closest('.mobiliario-item').remove();");
        out.println("  });");
        out.println("});");
        
        out.println("// Validar fechas");
        out.println("document.getElementById('fechaInicio').addEventListener('change', function() {");
        out.println("  const fechaFin = document.getElementById('fechaFin');");
        out.println("  fechaFin.min = this.value;");
        out.println("  if (fechaFin.value && fechaFin.value < this.value) {");
        out.println("    fechaFin.value = this.value;");
        out.println("  }");
        out.println("});");
        
        out.println("</script>");
        out.println("</body>");
        out.println("</html>");
    }
}