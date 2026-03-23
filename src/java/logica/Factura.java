package logica;

import interfaces.IFactura;
import java.util.Date;
import persistencia.EFactura;

public class Factura implements IFactura {

    // Atributos públicos, sin getter ni setter
    public int pkidFactura;
    public Date fechaEmisionFactura;
    public double totalFactura;
    public double pagoFactura;
    public String estadoFactura;
    public int fkidPago;
    
    // Constructor vacío
    public Factura() {
    }

    public int getPkidFactura() {
        return pkidFactura;
    }

    public void setPkidFactura(int pkidFactura) {
        this.pkidFactura = pkidFactura;
    }

    public Date getFechaEmisionFactura() {
        return fechaEmisionFactura;
    }

    public void setFechaEmisionFactura(Date fechaEmisionFactura) {
        this.fechaEmisionFactura = fechaEmisionFactura;
    }

    public double getTotalFactura() {
        return totalFactura;
    }

    public void setTotalFactura(double totalFactura) {
        this.totalFactura = totalFactura;
    }

    public double getPagoFactura() {
        return pagoFactura;
    }

    public void setPagoFactura(double pagoFactura) {
        this.pagoFactura = pagoFactura;
    }

    public String getEstadoFactura() {
        return estadoFactura;
    }

    public void setEstadoFactura(String estadoFactura) {
        this.estadoFactura = estadoFactura;
    }

    public int getFkidPago() {
        return fkidPago;
    }

    public void setFkidPago(int fkidPago) {
        this.fkidPago = fkidPago;
    }

    @Override
    public String insertarFactura(Factura factura) {
        EFactura ef = new EFactura();
        return ef.insertarFactura(factura);
    }
    
    public Factura obtenerFacturaPorId(int idPago) {
        EFactura ef = new EFactura();
        return ef.obtenerFacturaPorId(idPago);
    }
}

