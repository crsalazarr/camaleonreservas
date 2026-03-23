package logica;
import interfaces.IUsuario;
import persistencia.EUsuario;

public class Usuario implements IUsuario {
    // Atributos públicos, sin getter ni setter
    public String nombreusuario;
    public String correousuario;
    public String telefonousuario;
    public String direccionusuario;
    public int cedulausuario;
    public String contraseñausuario;
    public String estadousuario;
    public int fkidrol;
    
    // Constructor vacío
    public Usuario() {}
    
    // Métodos de validación
    public boolean validarEmail(String correo) {
        return correo != null && correo.contains("@");
    }
    
    public boolean validarCedula(int cedula) {
        return cedula > 0;
    }
    
    @Override
    public String insertarUsuario(String nombre, String correo, String telefono, String direccion, String contrasena, int cedula) {
        EUsuario eu = new EUsuario();
        return eu.insertUsuario(nombre, correo, telefono, direccion, contrasena, cedula);
    }
    
    @Override
    public boolean validarUsuario(String correo, String contrasena) {
        EUsuario eu = new EUsuario();
        return eu.selectUsuario(correo, contrasena);
    }
    
    @Override
    public boolean actualizarUsuario(Usuario usuario) {
        EUsuario eu = new EUsuario();
        return eu.updateUsuario(usuario);
    }
    
    @Override
    public Usuario obtenerUsuarioPorCedula(int cedula) {
        EUsuario eu = new EUsuario();
        return eu.selectUsuarioPorCedula(cedula);
    }
    
    @Override
    public boolean eliminarUsuario(int cedula) {
        EUsuario eu = new EUsuario();
        return eu.deleteUsuario(cedula);
    }



    @Override
    public String[] iniciarSesion(String correo, String contrasena) {
EUsuario eu = new EUsuario();
return eu.selectsesion(correo, contrasena);
    }
}