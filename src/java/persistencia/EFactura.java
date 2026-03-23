package persistencia;

import java.math.BigDecimal;
import java.sql.*;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import logica.Factura;

public class EFactura {
    
    public String insertarFactura(Factura factura) {
        Connection con = null;
        CallableStatement cs = null;
        ResultSet rs = null;
        
        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();
            
            String sql = "{CALL sp_insertar_factura(?, ?, ?, ?)}";
            cs = con.prepareCall(sql);
            
            cs.setInt(1, factura.fkidPago);
            cs.setString(2, factura.estadoFactura);
            cs.setBigDecimal(3, BigDecimal.valueOf(factura.totalFactura));
            cs.setBigDecimal(4, BigDecimal.valueOf(factura.pagoFactura));
            
            boolean hasResults = cs.execute();
            
            if (hasResults) {
                rs = cs.getResultSet();
                if (rs.next()) {
                    factura.pkidFactura = rs.getInt("id_factura_insertada");
                    return "Factura generada correctamente con ID: " + factura.pkidFactura;
                }
            }
            
            return "Factura generada pero no se pudo obtener el ID";
            
        } catch (Exception e) {
            e.printStackTrace();
            return "Error al insertar factura: " + e.getMessage();
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException e) { e.printStackTrace(); }
            if (cs != null) try { cs.close(); } catch (SQLException e) { e.printStackTrace(); }
            if (con != null) try { con.close(); } catch (SQLException e) { e.printStackTrace(); }
        }
    }
    
    public Factura obtenerFacturaPorId(int idPago) {
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        Factura factura = null;
        
        try {
            Context ctx = new InitialContext();
            DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
            con = ds.getConnection();
            
            String sql = "SELECT pkidfactura, fechaemisionfactura, totalfactura, " +
                        "pagofactura, estadofactura, fkidpago " +
                        "FROM factura WHERE fkidpago = ?";
            
            ps = con.prepareStatement(sql);
            ps.setInt(1, idPago);
            rs = ps.executeQuery();
            
            if (rs.next()) {
                factura = new Factura();
                factura.pkidFactura = rs.getInt("pkidfactura");
                factura.fechaEmisionFactura = rs.getTimestamp("fechaemisionfactura");
                factura.totalFactura = rs.getDouble("totalfactura");
                factura.pagoFactura = rs.getDouble("pagofactura");
                factura.estadoFactura = rs.getString("estadofactura");
                factura.fkidPago = rs.getInt("fkidpago");
                
                System.out.println("Factura recuperada de BD:");
                System.out.println("ID: " + factura.pkidFactura);
                System.out.println("Fecha: " + factura.fechaEmisionFactura);
                System.out.println("Total: " + factura.totalFactura);
                System.out.println("Pagado: " + factura.pagoFactura);
                System.out.println("Estado: " + factura.estadoFactura);
                System.out.println("ID Pago: " + factura.fkidPago);
            } else {
                System.err.println("No se encontró factura para el pago ID: " + idPago);
            }
            
        } catch (Exception e) {
            System.err.println("Error al obtener factura por ID:");
            e.printStackTrace();
        } finally {
            if (rs != null) try { rs.close(); } catch (SQLException e) { e.printStackTrace(); }
            if (ps != null) try { ps.close(); } catch (SQLException e) { e.printStackTrace(); }
            if (con != null) try { con.close(); } catch (SQLException e) { e.printStackTrace(); }
        }
        
        return factura;
    }
}