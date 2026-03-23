package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.sql.DataSource;

@WebServlet("/eventos")
public class EventoServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        response.setContentType("text/html;charset=UTF-8");
        
        try (PrintWriter out = response.getWriter()) {
            try {
                // 1. Obtener el DataSource
                Context ctx = new InitialContext();
                DataSource ds = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
                Connection con = ds.getConnection();
                
                // 2. Ejecutar consulta
                Statement stmt = con.createStatement();
                ResultSet rs = stmt.executeQuery("SELECT * FROM evento");
                
                // 3. Construir la respuesta HTML
                out.println("<!DOCTYPE html>");
                out.println("<html><head><title>Eventos</title></head><body>");
                out.println("<h1>Lista de Eventos</h1>");
                
                while (rs.next()) {
                    String nombreEvento = rs.getString("nombreevento"); // Ajusta el nombre del campo si es diferente
                    out.println("<p>Evento: " + nombreEvento + "</p>");
                }
                
                out.println("</body></html>");
                
                // 4. Cerrar recursos
                rs.close();
                stmt.close();
                con.close();
                
            } catch (Exception e) {
                out.println("<h2 style='color:red;'>Error: " + e.getMessage() + "</h2>");
                e.printStackTrace(out);
            }
        }
    }
}
