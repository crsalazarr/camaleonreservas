package persistencia;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConexionDirecta {

    public static Connection getConexion() {
        Connection con = null;
        try {
            Class.forName("com.mysql.cj.jdbc.Driver"); // Asegúrate que usas este driver
            con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/reserva_camaleon?useSSL=false&serverTimezone=UTC", 
                    "root", // tu usuario de mysql
                    "1234"  // tu contraseña
            );
        } catch (ClassNotFoundException | SQLException e) {
            e.printStackTrace();
        }
        return con;
    }
}
