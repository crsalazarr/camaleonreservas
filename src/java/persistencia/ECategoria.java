package persistencia;

import logica.Categoria;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.sql.DataSource;

public class ECategoria {
    private Connection getConnection() throws Exception {
        Context ctx = new InitialContext();
        DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
        return ds.getConnection();
    }

    public List<Categoria> selectAllCategorias() {
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Categoria> categorias = new ArrayList<>();
        
        try {
            con = getConnection();
            String sql = "SELECT * FROM categoria WHERE estadocategoria = 'activo' ORDER BY nombrecategoria";
            ps = con.prepareStatement(sql);
            rs = ps.executeQuery();
            
            while (rs.next()) {
                categorias.add(new Categoria(
                    rs.getInt("pkidcategoria"),
                    rs.getString("nombrecategoria"),
                    rs.getString("descripcioncategoria"),
                    rs.getString("estadocategoria")
                ));
            }
            return categorias;
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        } finally {
            closeResources(con, ps, rs);
        }
    }

    public Categoria insertCategoria(Categoria categoria) {
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        
        try {
            con = getConnection();
            String sql = "INSERT INTO categoria (nombrecategoria, descripcioncategoria, estadocategoria) "
                       + "VALUES (?, ?, ?) RETURNING pkidcategoria";
            
            ps = con.prepareStatement(sql);
            ps.setString(1, categoria.nombreCategoria);
            ps.setString(2, categoria.descripcionCategoria);
            ps.setString(3, "activo"); // Estado por defecto
            
            rs = ps.executeQuery();
            
            if (rs.next()) {
                categoria.pkidCategoria = rs.getInt(1);
                return categoria;
            }
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        } finally {
            closeResources(con, ps, rs);
        }
    }

    public Categoria selectCategoriaPorNombre(String nombre) {
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        
        try {
            con = getConnection();
            String sql = "SELECT * FROM categoria WHERE nombrecategoria = ?";
            ps = con.prepareStatement(sql);
            ps.setString(1, nombre);
            rs = ps.executeQuery();
            
            if (rs.next()) {
                return new Categoria(
                    rs.getInt("pkidcategoria"),
                    rs.getString("nombrecategoria"),
                    rs.getString("descripcioncategoria"),
                    rs.getString("estadocategoria")
                );
            }
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        } finally {
            closeResources(con, ps, rs);
        }
    }

    public Categoria selectCategoriaPorId(int id) {
        Connection con = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        
        try {
            con = getConnection();
            String sql = "SELECT * FROM categoria WHERE pkidcategoria = ?";
            ps = con.prepareStatement(sql);
            ps.setInt(1, id);
            rs = ps.executeQuery();
            
            if (rs.next()) {
                return new Categoria(
                    rs.getInt("pkidcategoria"),
                    rs.getString("nombrecategoria"),
                    rs.getString("descripcioncategoria"),
                    rs.getString("estadocategoria")
                );
            }
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        } finally {
            closeResources(con, ps, rs);
        }
    }

    public boolean updateCategoria(Categoria categoria) {
        Connection con = null;
        PreparedStatement ps = null;
        
        try {
            con = getConnection();
            String sql = "UPDATE categoria SET nombrecategoria = ?, descripcioncategoria = ?, "
                       + "estadocategoria = ? WHERE pkidcategoria = ?";
            
            ps = con.prepareStatement(sql);
            ps.setString(1, categoria.nombreCategoria);
            ps.setString(2, categoria.descripcionCategoria);
            ps.setString(3, categoria.estadoCategoria);
            ps.setInt(4, categoria.pkidCategoria);
            
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            closeResources(con, ps, null);
        }
    }

    public boolean updateEstadoCategoria(int id, String estado) {
        Connection con = null;
        PreparedStatement ps = null;
        
        try {
            con = getConnection();
            String sql = "UPDATE categoria SET estadocategoria = ? WHERE pkidcategoria = ?";
            
            ps = con.prepareStatement(sql);
            ps.setString(1, estado);
            ps.setInt(2, id);
            
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        } finally {
            closeResources(con, ps, null);
        }
    }

    private void closeResources(Connection con, PreparedStatement ps, ResultSet rs) {
        try {
            if (rs != null) rs.close();
            if (ps != null) ps.close();
            if (con != null) con.close();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }
}