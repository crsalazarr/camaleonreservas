package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.sql.*;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import org.json.JSONObject;

@WebServlet("/wompi-webhook")
public class WompiWebhookServlet extends HttpServlet {
    private DataSource dataSource;
    
    @Override
    public void init() throws ServletException {
        try {
            dataSource = (DataSource) new InitialContext().lookup("java:comp/env/jdbc/miConexion");
        } catch (NamingException e) {
            throw new ServletException("Error al inicializar el DataSource", e);
        }
    }
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        // 1. Obtener payload y firma
        String payload = getRequestBody(request);
        String signature = request.getHeader("X-Signature");
        
        System.out.println("Webhook recibido - Payload: " + payload);
        System.out.println("Firma recibida: " + signature);
        
        WompiPaymentService wompiService = new WompiPaymentService();
        
        try {
            // 2. Validar firma del webhook
            if (!wompiService.validateWebhookSignature(payload, signature)) {
                System.err.println("Firma de webhook no válida. Posible intento de fraude.");
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Firma no válida");
                return;
            }
            
            // 3. Parsear el JSON
            JSONObject jsonPayload = new JSONObject(payload);
            String eventType = jsonPayload.getString("event");
            JSONObject data = jsonPayload.getJSONObject("data");
            
            System.out.println("Procesando evento: " + eventType);
            
            // 4. Procesar solo eventos de transacción
            if ("transaction.updated".equals(eventType)) {
                procesarTransaccion(data, response);
            } else {
                System.out.println("Evento no manejado: " + eventType);
                response.setStatus(HttpServletResponse.SC_OK);
            }
            
        } catch (Exception e) {
            System.err.println("Error procesando webhook: " + e.getMessage());
            e.printStackTrace();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Error procesando webhook");
        }
    }
    
    private void procesarTransaccion(JSONObject transactionData, HttpServletResponse response) 
            throws SQLException, IOException {
        String transactionId = transactionData.getString("id");
        String status = transactionData.getString("status");
        String reference = transactionData.optString("reference", "");
        double amount = transactionData.getDouble("amount_in_cents") / 100;
        
        System.out.println("Procesando transacción:");
        System.out.println("- ID: " + transactionId);
        System.out.println("- Estado: " + status);
        System.out.println("- Referencia: " + reference);
        System.out.println("- Monto: " + amount);
        
        try (Connection con = dataSource.getConnection()) {
            con.setAutoCommit(false);
            
            // 1. Actualizar estado del pago
            actualizarEstadoPago(con, reference, status);
            
            // 2. Si está aprobado, procesar el pago completo
            if ("APPROVED".equals(status)) {
                procesarPagoAprobado(con, reference, amount);
            }
            
            con.commit();
            response.setStatus(HttpServletResponse.SC_OK);
            System.out.println("Transacción procesada exitosamente");
        }
    }
    
    private void actualizarEstadoPago(Connection con, String reference, String status) throws SQLException {
        String sql = "UPDATE pago SET estado = ?, fecha_actualizacion = CURRENT_TIMESTAMP " +
                   "WHERE referencia_pago = ?";
        
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            String estado = convertirEstadoWompi(status);
            
            ps.setString(1, estado);
            ps.setString(2, reference);
            int updated = ps.executeUpdate();
            
            System.out.println("Actualizados " + updated + " pagos con referencia: " + reference);
            
            if (updated == 0) {
                System.err.println("No se encontró pago con referencia: " + reference);
            }
        }
    }
    
    private String convertirEstadoWompi(String statusWompi) {
        switch (statusWompi) {
            case "APPROVED": return "APROBADO";
            case "DECLINED": return "RECHAZADO";
            case "VOIDED": return "ANULADO";
            case "ERROR": return "ERROR";
            default: return "PENDIENTE";
        }
    }
    
    private void procesarPagoAprobado(Connection con, String reference, double amount) throws SQLException {
        String sql = "SELECT pkidpago, fkidreserva, porcentaje FROM pago WHERE referencia_pago = ?";
        
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, reference);
            
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int idPago = rs.getInt("pkidpago");
                    int idReserva = rs.getInt("fkidreserva");
                    double porcentaje = rs.getDouble("porcentaje");
                    
                    // 1. Actualizar estado de la reserva
                    actualizarEstadoReserva(con, idReserva, porcentaje);
                    
                    // 2. Crear factura si no existe
                    if (!facturaExiste(con, idPago)) {
                        crearFactura(con, idPago, idReserva, amount, porcentaje);
                    }
                    
                    // 3. Enviar notificación por correo (opcional)
                    enviarNotificacionPago(con, idPago);
                } else {
                    System.err.println("No se encontró pago con referencia: " + reference);
                }
            }
        }
    }
    
    private void actualizarEstadoReserva(Connection con, int idReserva, double porcentaje) throws SQLException {
        int estadoReserva = (porcentaje >= 100.0) ? 1 : 2; // 1 = Pagada, 2 = Parcial
        String sql = "UPDATE reserva SET fkidestadoreserva = ? WHERE pkidreserva = ?";
        
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, estadoReserva);
            ps.setInt(2, idReserva);
            ps.executeUpdate();
            
            System.out.println("Reserva " + idReserva + " actualizada a estado: " + estadoReserva);
        }
    }
    
    private boolean facturaExiste(Connection con, int idPago) throws SQLException {
        String sql = "SELECT COUNT(*) FROM factura WHERE fkidpago = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idPago);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
    
    private void crearFactura(Connection con, int idPago, int idReserva, double monto, double porcentaje) 
            throws SQLException {
        double totalReserva = calcularTotalReserva(con, idReserva);
        
        String sql = "INSERT INTO factura (fechaemisionfactura, fkidpago, totalfactura, " +
                   "pagofactura, estadofactura) VALUES (CURRENT_TIMESTAMP, ?, ?, ?, ?)";
        
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idPago);
            ps.setDouble(2, totalReserva);
            ps.setDouble(3, monto);
            ps.setString(4, porcentaje >= 100.0 ? "PAGADA" : "PARCIAL");
            
            ps.executeUpdate();
            System.out.println("Factura creada para pago ID: " + idPago);
        }
    }
    
    private double calcularTotalReserva(Connection con, int idReserva) throws SQLException {
        String sql = "SELECT SUM(m.preciomobiliario * dr.cantidad) as total " +
                   "FROM detallereserva dr " +
                   "JOIN mobiliario m ON dr.fkidmobiliario = m.pkidmobiliario " +
                   "WHERE dr.fkidreserva = ?";
        
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idReserva);
            
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDouble("total") : 0.0;
            }
        }
    }
    
    private void enviarNotificacionPago(Connection con, int idPago) {
        // Implementación opcional para enviar correo de confirmación
        System.out.println("Enviando notificación para pago ID: " + idPago);
    }
    
    private String getRequestBody(HttpServletRequest request) throws IOException {
        StringBuilder buffer = new StringBuilder();
        try (BufferedReader reader = request.getReader()) {
            String line;
            while ((line = reader.readLine()) != null) {
                buffer.append(line);
            }
        }
        return buffer.toString();
    }
}