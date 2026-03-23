package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import logica.Categoria;
import interfaces.ICategoria;

@WebServlet("/cargarcategorias")
public class CargarCategoriasServlet extends HttpServlet {
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        
        try {
            ICategoria eCategoria = new Categoria();
            List<Categoria> categorias = eCategoria.obtenerTodasLasCategorias();
            
            StringBuilder jsonResponse = new StringBuilder();
            jsonResponse.append("[");
            
            for (int i = 0; i < categorias.size(); i++) {
                Categoria cat = categorias.get(i);
                jsonResponse.append("{\"id\":").append(cat.pkidCategoria)
                        .append(",\"nombre\":\"").append(cat.nombreCategoria).append("\"");
                
                if (cat.descripcionCategoria!= null && !cat.descripcionCategoria.isEmpty()) {
                    jsonResponse.append(",\"descripcion\":\"").append(cat.descripcionCategoria).append("\"");
                }
                
                jsonResponse.append("}");
                
                if (i < categorias.size() - 1) {
                    jsonResponse.append(",");
                }
            }
            
            jsonResponse.append("]");
            response.getWriter().write(jsonResponse.toString());
            
        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            response.getWriter().write("{\"error\":\"" + e.getMessage() + "\"}");
        }
    }
}