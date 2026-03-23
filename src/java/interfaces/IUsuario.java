package interfaces;


import logica.*;

/**
 *
 * @author USUARIO
 */
public interface IUsuario {
      String insertarUsuario(String nombre, String correo, String telefono, String direccion, String contrasena, int cedula); 
          boolean validarUsuario(String correo, String contrasena);
         boolean actualizarUsuario(Usuario usuario); 
          Usuario obtenerUsuarioPorCedula(int cedula);
          String[] iniciarSesion(String correo, String contrasena);
 boolean eliminarUsuario(int cedula);
 

}
