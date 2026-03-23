package persistencia;

import com.mongodb.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.result.DeleteResult;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.sql.DataSource;
import logica.Mobiliario;
import org.bson.Document;
import static com.mongodb.client.model.Filters.eq;

public class EMobiliario {
    // Configuración MongoDB
    private static final String MONGO_HOST = "localhost";
    private static final int MONGO_PORT = 27017;
    private static final String MONGO_DB = "imagenes";
    private static final String MONGO_COLLECTION = "pictures";
    
    // Obtener DataSource
    private DataSource getDataSource() throws Exception {
        Context ctx = new InitialContext();
        return (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
    }
    
    // Insertar con imagen (transaccional)
  public String insertMobiliarioConImagen(String nombreMobiliario, int cantidadMobiliario, 
                                      String descripcionMobiliario, int fkidCategoria, 
                                      double precioMobiliario, String nombreImagen, 
                                      String rutaImagen, String colorMobiliario) {
    Connection con = null;
    
    try {
        con = getDataSource().getConnection();
        con.setAutoCommit(false);
        
        // Insertar mobiliario (actualiza el procedimiento almacenado para incluir el color)
        String sql = "{CALL InsertarMobiliario(?, ?, ?, ?, ?, ?)}";
        try (CallableStatement cs = con.prepareCall(sql)) {
            cs.setString(1, nombreMobiliario);
            cs.setInt(2, cantidadMobiliario);
            cs.setString(3, descripcionMobiliario);
            cs.setInt(4, fkidCategoria);
            cs.setDouble(5, precioMobiliario);
            cs.setString(6, colorMobiliario);
            
            if (cs.executeUpdate() <= 0) {
                con.rollback();
                return "No se pudo insertar el mobiliario";
            }
        }
        
        // Resto del método permanece igual...
        // Obtener ID
        int ultimoId = -1;
        try (Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT LAST_INSERT_ID()")) {
            if (rs.next()) {
                ultimoId = rs.getInt(1);
            } else {
                con.rollback();
                return "No se pudo obtener el ID";
            }
        }
        
        // Guardar imagen en MongoDB
        if (!insertImagenEnMongoDB(ultimoId, nombreImagen, rutaImagen)) {
            con.rollback();
            return "No se pudo guardar la imagen";
        }
        
        con.commit();
        return "OK:" + ultimoId;
        
    } catch (Exception e) {
        try { if (con != null) con.rollback(); } catch (SQLException ex) {}
        e.printStackTrace();
        return "Error: " + e.getMessage();
    } finally {
        try { if (con != null) { con.setAutoCommit(true); con.close(); } } catch (SQLException e) {}
    }
}
    
    // Insertar sin imagen
    public String insertmobiliario(String nombreMobiliario, int cantidadMobiliario, 
                                 String descripcionMobiliario, int fkidCategoria, 
                                 double precioMobiliario) {
        String sql = "{CALL InsertarMobiliario(?, ?, ?, ?, ?)}";
        
        try (Connection con = getDataSource().getConnection();
             CallableStatement cs = con.prepareCall(sql)) {
            
            cs.setString(1, nombreMobiliario);
            cs.setInt(2, cantidadMobiliario);
            cs.setString(3, descripcionMobiliario);
            cs.setInt(4, fkidCategoria);
            cs.setDouble(5, precioMobiliario);
            
            return cs.executeUpdate() > 0 ? "OK" : "No se pudo insertar";
            
        } catch (Exception e) {
            e.printStackTrace();
            return "Error: " + e.getMessage();
        }
    }
    
    // Eliminar mobiliario e imagen
    public String deleteMobiliarioConImagen(int idMobiliario) {
        Connection con = null;
        
        try {
            con = getDataSource().getConnection();
            con.setAutoCommit(false);
            
            // Eliminar de MySQL
            String sql = "DELETE FROM mobiliario WHERE pkidmobiliario = ?";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setInt(1, idMobiliario);
                if (ps.executeUpdate() <= 0) {
                    con.rollback();
                    return "No se encontró el mobiliario";
                }
            }
            
            // Eliminar imagen de MongoDB (si falla solo se registra)
            if (!deleteImagenDeMongoDB(idMobiliario)) {
                System.out.println("Advertencia: No se pudo eliminar la imagen asociada");
            }
            
            con.commit();
            return "OK";
            
        } catch (SQLException e) {
            try { if (con != null) con.rollback(); } catch (SQLException ex) {}
            return e.getErrorCode() == 1451 ? 
                "No se puede eliminar porque está en uso" : 
                "Error: " + e.getMessage();
        } catch (Exception e) {
            try { if (con != null) con.rollback(); } catch (SQLException ex) {}
            return "Error: " + e.getMessage();
        } finally {
            try { if (con != null) { con.setAutoCommit(true); con.close(); } } catch (SQLException e) {}
        }
    }
    
    // Obtener todos los mobiliarios
public List<Mobiliario> selectTodos() {
    List<Mobiliario> lista = new ArrayList<>();
    String sql = "SELECT * FROM mobiliario WHERE estadomobiliario = 'disponible' AND cantidadmobiliario > 0";
    
    try (Connection con = getDataSource().getConnection();
         PreparedStatement ps = con.prepareStatement(sql);
         ResultSet rs = ps.executeQuery()) {
        
        while (rs.next()) {
            Mobiliario m = new Mobiliario();
            m.pkidMobiliario = rs.getInt("pkidmobiliario");
            m.nombreMobiliario = rs.getString("nombremobiliario");
            m.precioMobiliario = rs.getInt("preciomobiliario");
            m.cantidadMobiliario = rs.getInt("cantidadmobiliario");
            m.estadoMobiliario = rs.getString("estadomobiliario");
            m.descripcionMobiliario = rs.getString("descripcionmobiliario");
            m.fkidCategoria = rs.getInt("fkidcategoria");
            m.colorMobiliario = rs.getString("colormobiliario");
            lista.add(m);
        }
        
    } catch (Exception e) {
        e.printStackTrace();
    }
    return lista;
}
    
    // Actualizar mobiliario
    public String updateMobiliario(int idMobiliario, String nombre, int precio, 
                                     int cantidad, String descripcion, String estado) {
        String sql = "UPDATE mobiliario SET nombremobiliario=?, preciomobiliario=?, "
                   + "cantidadmobiliario=?, descripcionmobiliario=?, estadomobiliario=? "
                   + "WHERE pkidmobiliario=?";
        
        try (Connection con = getDataSource().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setString(1, nombre);
            ps.setInt(2, precio);
            ps.setInt(3, cantidad);
            ps.setString(4, descripcion);
            ps.setString(5, estado);
            ps.setInt(6, idMobiliario);
            
            return ps.executeUpdate() > 0 ? "OK" : "No se encontró el mobiliario";
            
        } catch (Exception e) {
            e.printStackTrace();
            return "Error: " + e.getMessage();
        }
    }
    
    // Verificar disponibilidad
    public boolean selectDisponible(int idMobiliario) {
    String sql = "SELECT cantidadmobiliario > 0 AND estadomobiliario = 'disponible' FROM mobiliario WHERE pkidmobiliario = ?";
    
    try (Connection con = getDataSource().getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {
        
        ps.setInt(1, idMobiliario);
        try (ResultSet rs = ps.executeQuery()) {
            return rs.next() && rs.getBoolean(1);
        }
        
    } catch (Exception e) {
        e.printStackTrace();
        return false;
    }
}
    
    // Obtener último ID insertado
    public int selectLastInsertedId() {
        String sql = "SELECT LAST_INSERT_ID()";
        
        try (Connection con = getDataSource().getConnection();
             Statement stmt = con.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            return rs.next() ? rs.getInt(1) : -1;
            
        } catch (Exception e) {
            e.printStackTrace();
            return -1;
        }
    }
    
    // Obtener ruta de imagen
    public String selectRutaImagen(int idMobiliario) {
        try (MongoClient mongo = new MongoClient(MONGO_HOST, MONGO_PORT)) {
            Document doc = mongo.getDatabase(MONGO_DB)
                              .getCollection(MONGO_COLLECTION)
                              .find(eq("mobiliarioId", idMobiliario))
                              .first();
            return doc != null ? doc.getString("filePath") : null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
    
    // Métodos MongoDB
    private boolean insertImagenEnMongoDB(int mobiliarioId, String fileName, String filePath) {
        try (MongoClient mongo = new MongoClient(MONGO_HOST, MONGO_PORT)) {
            Document doc = new Document("mobiliarioId", mobiliarioId)
                         .append("fileName", fileName)
                         .append("filePath", filePath)
                         .append("timestamp", System.currentTimeMillis());
            
            mongo.getDatabase(MONGO_DB)
                .getCollection(MONGO_COLLECTION)
                .insertOne(doc);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
    
    private boolean deleteImagenDeMongoDB(int mobiliarioId) {
        try (MongoClient mongo = new MongoClient(MONGO_HOST, MONGO_PORT)) {
            DeleteResult result = mongo.getDatabase(MONGO_DB)
                                     .getCollection(MONGO_COLLECTION)
                                     .deleteMany(eq("mobiliarioId", mobiliarioId));
            return result.getDeletedCount() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
    
    // Clase para mobiliario reservado
    public static class MobiliarioReservado {
        public int pkidMobiliario;
        public String nombreMobiliario;
        public int cantidadReservada;
    }
    
    // Obtener mobiliario reservado por usuario
    public List<MobiliarioReservado> selectMobiliarioReservadoPorUsuario(int cedulaUsuario) {
        List<MobiliarioReservado> lista = new ArrayList<>();
        String sql = """
            SELECT m.pkidmobiliario, m.nombremobiliario, SUM(dr.cantidad) AS cantidadReservada
            FROM reserva r
            JOIN detallereserva dr ON r.pkidreserva = dr.fkidreserva
            JOIN mobiliario m ON dr.fkidmobiliario = m.pkidmobiliario
            WHERE r.fkidusuario = ?
            GROUP BY m.pkidmobiliario, m.nombremobiliario
            HAVING cantidadReservada > 0
        """;
        
        try (Connection con = getDataSource().getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            
            ps.setInt(1, cedulaUsuario);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MobiliarioReservado mr = new MobiliarioReservado();
                    mr.pkidMobiliario = rs.getInt("pkidmobiliario");
                    mr.nombreMobiliario = rs.getString("nombremobiliario");
                    mr.cantidadReservada = rs.getInt("cantidadReservada");
                    lista.add(mr);
                }
            }
            
        } catch (Exception e) {
            e.printStackTrace();
        }
        return lista;
    }
    
    private void insertMobiliarioEvento(Connection con, int idEvento, List<Mobiliario> carrito) throws SQLException {
        String sql = "INSERT INTO mobiliarioevento (fkidmobiliario, fkidevento, observacion) VALUES (?, ?, ?)";
        
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (Mobiliario item : carrito) {
                ps.setInt(1, item.pkidMobiliario);
                ps.setInt(2, idEvento);
                ps.setString(3, "Reservado para evento");
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }
    public List<Mobiliario> selectMobiliarioPorNombre(String nombre) {
    List<Mobiliario> lista = new ArrayList<>();
    String sql = "SELECT * FROM mobiliario WHERE nombremobiliario LIKE ?";
    
    try (Connection con = getDataSource().getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {
        
        ps.setString(1, "%" + nombre + "%");
        
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Mobiliario m = new Mobiliario();
                m.pkidMobiliario = rs.getInt("pkidmobiliario");
                m.nombreMobiliario = rs.getString("nombremobiliario");
                m.precioMobiliario = rs.getInt("preciomobiliario");
                m.cantidadMobiliario = rs.getInt("cantidadmobiliario");
                m.estadoMobiliario = rs.getString("estadomobiliario");
                m.descripcionMobiliario = rs.getString("descripcionmobiliario");
                m.fkidCategoria = rs.getInt("fkidcategoria");
                lista.add(m);
            }
        }
        
    } catch (Exception e) {
        e.printStackTrace();
    }
    return lista;
}
    public Mobiliario obtenerMobiliarioPorId(int idMobiliario) {
    String sql = "SELECT * FROM mobiliario WHERE pkidmobiliario = ?";
    Mobiliario m = null;
    
    try (Connection con = getDataSource().getConnection();
         PreparedStatement ps = con.prepareStatement(sql)) {
        
        ps.setInt(1, idMobiliario);
        
        try (ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                m = new Mobiliario();
                m.pkidMobiliario = rs.getInt("pkidmobiliario");
                m.nombreMobiliario = rs.getString("nombremobiliario");
                m.precioMobiliario = rs.getInt("preciomobiliario");
                m.cantidadMobiliario = rs.getInt("cantidadmobiliario");
                m.estadoMobiliario = rs.getString("estadomobiliario");
                m.descripcionMobiliario = rs.getString("descripcionmobiliario");
                m.fkidCategoria = rs.getInt("fkidcategoria");
                m.colorMobiliario = rs.getString("colormobiliario");
            }
        }
        
    } catch (Exception e) {
        e.printStackTrace();
    }
    return m;
}
    
}