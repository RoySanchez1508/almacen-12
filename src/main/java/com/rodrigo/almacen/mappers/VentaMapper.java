package com.rodrigo.almacen.mappers;

import com.rodrigo.almacen.dto.ventas.DetalleVentaRequest;
import com.rodrigo.almacen.dto.ventas.VentaRequest;
import com.rodrigo.almacen.dto.ventas.VentaResponse;
import com.rodrigo.almacen.entities.DetalleVenta;
import com.rodrigo.almacen.entities.Producto;
import com.rodrigo.almacen.entities.Sucursal;
import com.rodrigo.almacen.entities.Venta;
import com.rodrigo.almacen.enums.EstadoVenta;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
public class VentaMapper {

    private final DetalleVentaMapper detalleVentaMapper;

    private final SucursalMapper sucursalMapper;

    public VentaMapper(DetalleVentaMapper detalleVentaMapper, SucursalMapper sucursalMapper){
        this.detalleVentaMapper = detalleVentaMapper;
        this.sucursalMapper = sucursalMapper;
    }

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public VentaResponse ventaResponse(Venta venta){
        return venta == null
                ? null
                : new VentaResponse(
                        venta.getId(),
                        venta.getFecha().format(FORMATO_FECHA),
                        venta.getEstadoVenta().getDescripcion(),
                        sucursalMapper.entidadAResponse(venta.getSucursal()),
                        venta.getDetalleVentas().stream()
                                .map(detalleVentaMapper::entidadResponse)
                                .toList(),
                        calcularTotal(venta));
    }

    private BigDecimal calcularTotal (Venta venta){
        return venta.getDetalleVentas().stream()
                .map(d -> BigDecimal.valueOf(d.getCantidadProducto())
                        .multiply(d.getPrecioProducto()))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
    }


    public Venta requestAEntidad(VentaRequest request, Sucursal sucursal, List<Producto> productos) {

        Venta venta = Venta.builder()
                .estadoVenta(EstadoVenta.REGISTRADA)
                .fecha(LocalDate.now())
                .sucursal(sucursal)
                .build();

        for (int i = 0; i < request.productos().size(); i++) {
            DetalleVentaRequest d = request.productos().get(i);
            Producto producto = productos.get(i);

            DetalleVenta detalle = DetalleVenta.builder()
                    .venta(venta)
                    .productos(producto)
                    .cantidadProducto(d.cantidadProducto())
                    .precioProducto(producto.getPrecio())
                    .build();

            venta.agregarDetalle(detalle);
        }
        return venta;
    }
}
