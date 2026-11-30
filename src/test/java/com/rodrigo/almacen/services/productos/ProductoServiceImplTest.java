package com.rodrigo.almacen.services.productos;

import com.rodrigo.almacen.dto.productos.ProductoResponse;
import com.rodrigo.almacen.entities.Producto;
import com.rodrigo.almacen.enums.Categoria;
import com.rodrigo.almacen.exceptions.DatoInvalidoException;
import com.rodrigo.almacen.exceptions.RecursoNoEncontradoException;
import com.rodrigo.almacen.mappers.ProductoMapper;
import com.rodrigo.almacen.repositories.ProductoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ProductoServiceImplTest {

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private ProductoMapper productoMapper;

    @InjectMocks
    private ProductoServiceImpl productoService;

    //constantes
    private Producto producto;
    private ProductoResponse productoResponse;

    //Cargar valores antes de cada test
    @BeforeEach
    void setUp() {
        // Datos base que reutilizamos en varias pruebas.
        producto = Producto.builder()
                .id(1L)
                .nombre("Laptop Gamer")
                .categoria(Categoria.ELECTRONICA)
                .precio(new BigDecimal("15999.99"))
                .cantidad(10)
                .build();

        productoResponse = new ProductoResponse(
                1L, "Laptop Gamer", "Electrónica",
                new BigDecimal("15999.99"), 10);
    }

    // ---------- listar() ----------

    @Test
    @SuppressWarnings("unchecked")
    void listar_debeRetornarListaDeProductos_cuandoExistenRegistros() {
        // Arrange: el service SIEMPRE llama a findAll(Specification): los 4 filtros
        // viajan dentro del objeto spec, no como argumentos del repositorio.
        when(productoRepository.findAll(any(Specification.class)))
                .thenReturn(List.of(producto));

        when(productoMapper.entidadResponse(producto))
                .thenReturn(productoResponse);

        // Act
        List<ProductoResponse> resultado =
                productoService.listar(
                        null, null, null, null);

        // Assert
        assertThat(resultado).hasSize(1);

        assertThat(resultado.get(0).nombre())
                .isEqualTo("Laptop Gamer");

        verify(productoRepository).findAll(any(Specification.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void listar_debeAplicarFiltros_cuandoLleganParametros() {
        // Arrange: con filtros validos, la spec compuesta pasa igual a findAll
        when(productoRepository.findAll(any(Specification.class)))
                .thenReturn(List.of(producto));

        when(productoMapper.entidadResponse(producto))
                .thenReturn(productoResponse);

        // Act
        List<ProductoResponse> resultado = productoService.listar(
                "laptop", "Electronica",
                BigDecimal.ONE, new BigDecimal("20000"));

        // Assert
        assertThat(resultado).hasSize(1);
        verify(productoRepository).findAll(any(Specification.class));
    }

    @Test
    void listar_debeLanzarExcepcion_cuandoRangoDePreciosEsIncoherente() {
        // Act + Assert: min > max es dato invalido, no resultado vacio
        assertThatThrownBy(() -> productoService.listar(
                null, null, new BigDecimal("5000"), new BigDecimal("100")))
                .isInstanceOf(DatoInvalidoException.class)
                .hasMessage("El precio minimo no puede ser mayor al precio maximo");

        // Y la base de datos jamas debe ser consultada
        verify(productoRepository, never()).findAll(any(Specification.class));
    }

    @Test
    void listar_debeLanzarExcepcion_cuandoPrecioEsNegativo() {
        assertThatThrownBy(() -> productoService.listar(
                null, null, new BigDecimal("-1"), null))
                .isInstanceOf(DatoInvalidoException.class)
                .hasMessage("El precio minimo no puede ser negativo");

        verify(productoRepository, never()).findAll(any(Specification.class));
    }

    @Test
    void listar_debeLanzarExcepcion_cuandoCategoriaNoExiste() {
        assertThatThrownBy(() -> productoService.listar(
                null, "Mueble", null, null))
                .isInstanceOf(DatoInvalidoException.class)
                .hasMessageContaining("No exíste una categoria con la descripción: Mueble");

        verify(productoRepository, never()).findAll(any(Specification.class));
    }

    // ---------- obtenerPorId() ----------

    @Test
    void obtenerPorId_debeRetornarProducto_cuandoExiste() {
        // Arrange
        when(productoRepository.findById(1L)).thenReturn(Optional.of(producto));
        when(productoMapper.entidadResponse(producto)).thenReturn(productoResponse);

        // Act
        ProductoResponse resultado = productoService.obtenerPorId(1L);

        // Assert
        assertThat(resultado).isEqualTo(productoResponse);
    }

    @Test
    void obtenerPorId_debeLanzarExcepcion_cuandoNoExiste() {
        when(productoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productoService.obtenerPorId(99L))
                .isInstanceOf(com.rodrigo.almacen.exceptions.RecursoNoEncontradoException.class)
                .hasMessageContaining("Producto no encontrado con id: 99");
    }

    @Test
    void eliminar_debeEliminarProducto_cuandoExiste() {
        when(productoRepository.findById(1L)).thenReturn(Optional.of(producto));

        productoService.eliminar(1L);

        verify(productoRepository).delete(producto);
        // eliminar() también llama a flush() explícitamente (para forzar el DELETE
        // de inmediato en vez de esperar al final de la transacción). Como es
        // parte del comportamiento real del método, lo verificamos también.
        verify(productoRepository).flush();
    }

    @Test
    void eliminar_debeLanzarExcepcion_cuandoNoExiste() {
        when(productoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productoService.eliminar(99L))
                .isInstanceOf(RecursoNoEncontradoException.class);

        verify(productoRepository, never()).delete(any(Producto.class));
    }
}
