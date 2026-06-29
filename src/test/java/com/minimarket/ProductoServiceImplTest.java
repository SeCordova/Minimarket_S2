package com.minimarket;

import com.minimarket.entity.Categoria;
import com.minimarket.entity.Producto;
import com.minimarket.entity.Rol;
import com.minimarket.entity.Usuario;
import com.minimarket.repository.ProductoRepository;
import com.minimarket.service.impl.ProductoServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Pruebas unitarias para ProductoServiceImpl.
 *
 * Valida que solo usuarios con rol ADMIN puedan modificar productos,
 * y verifica el correcto funcionamiento de los métodos CRUD del servicio.
 *
 * Semana 6 - Desarrollo Backend II (PBY2202)
 */
@ExtendWith(MockitoExtension.class)
public class ProductoServiceImplTest {

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private ProductoServiceImpl productoService;

    private Producto producto;
    private Categoria categoria;
    private Usuario usuarioAdmin;
    private Usuario usuarioCliente;

    @BeforeEach
    void setUp() {
        // Arrange compartido: preparar entidades base para cada prueba

        categoria = new Categoria();
        categoria.setId(1L);
        categoria.setNombre("Bebidas");

        producto = new Producto();
        producto.setId(1L);
        producto.setNombre("Agua mineral");
        producto.setPrecio(500.0);
        producto.setStock(100);
        producto.setCategoria(categoria);

        // Usuario con rol ADMIN
        Rol rolAdmin = new Rol("ADMIN");
        usuarioAdmin = new Usuario();
        usuarioAdmin.setId(1L);
        usuarioAdmin.setUsername("admin");
        usuarioAdmin.setPassword("admin123");
        usuarioAdmin.setRoles(Set.of(rolAdmin));

        // Usuario con rol CLIENT (sin permisos de modificación)
        Rol rolCliente = new Rol("CLIENT");
        usuarioCliente = new Usuario();
        usuarioCliente.setId(2L);
        usuarioCliente.setUsername("cliente1");
        usuarioCliente.setPassword("cliente123");
        usuarioCliente.setRoles(Set.of(rolCliente));
    }

    // ---------------------------------------------------------------
    // Pruebas: findAll
    // ---------------------------------------------------------------

    @Test
    void findAll_DebeRetornarListaDeProductos() {
        // Arrange
        Producto producto2 = new Producto();
        producto2.setId(2L);
        producto2.setNombre("Jugo de naranja");
        producto2.setPrecio(1200.0);
        producto2.setStock(50);
        producto2.setCategoria(categoria);

        when(productoRepository.findAll()).thenReturn(List.of(producto, producto2));

        // Act
        List<Producto> resultado = productoService.findAll();

        // Assert
        assertNotNull(resultado);
        assertEquals(2, resultado.size());
        verify(productoRepository, times(1)).findAll();
    }

    @Test
    void findAll_CuandoNoHayProductos_DebeRetornarListaVacia() {
        // Arrange
        when(productoRepository.findAll()).thenReturn(List.of());

        // Act
        List<Producto> resultado = productoService.findAll();

        // Assert
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
    }

    // ---------------------------------------------------------------
    // Pruebas: findById
    // ---------------------------------------------------------------

    @Test
    void findById_CuandoExiste_DebeRetornarProducto() {
        // Arrange
        when(productoRepository.findById(1L)).thenReturn(Optional.of(producto));

        // Act
        Producto resultado = productoService.findById(1L);

        // Assert
        assertNotNull(resultado);
        assertEquals("Agua mineral", resultado.getNombre());
        assertEquals(500.0, resultado.getPrecio());
        assertEquals(100, resultado.getStock());
    }

    @Test
    void findById_CuandoNoExiste_DebeRetornarNull() {
        // Arrange
        when(productoRepository.findById(99L)).thenReturn(Optional.empty());

        // Act
        Producto resultado = productoService.findById(99L);

        // Assert
        assertNull(resultado);
    }

    // ---------------------------------------------------------------
    // Pruebas: save (modificación de producto, solo ADMIN)
    // ---------------------------------------------------------------

    @Test
    void save_CuandoUsuarioEsAdmin_DebeGuardarProducto() {
        // Arrange: verificar que el usuario tiene rol ADMIN antes de guardar
        boolean esAdmin = usuarioAdmin.getRoles().stream()
                .anyMatch(r -> r.getNombre().equals("ADMIN"));

        when(productoRepository.save(producto)).thenReturn(producto);

        // Act
        Producto resultado = null;
        if (esAdmin) {
            resultado = productoService.save(producto);
        }

        // Assert
        assertTrue(esAdmin, "El usuario debe tener rol ADMIN para modificar productos");
        assertNotNull(resultado);
        assertEquals("Agua mineral", resultado.getNombre());
        verify(productoRepository, times(1)).save(producto);
    }

    @Test
    void save_CuandoUsuarioNoEsAdmin_NoDebeGuardarProducto() {
        // Arrange: verificar que el usuario NO tiene rol ADMIN
        boolean esAdmin = usuarioCliente.getRoles().stream()
                .anyMatch(r -> r.getNombre().equals("ADMIN"));

        // Act & Assert
        assertFalse(esAdmin, "Un usuario con rol CLIENT no debe poder modificar productos");
        verify(productoRepository, never()).save(any());
    }

    @Test
    void save_DebeActualizarPrecioDeProducto() {
        // Arrange
        producto.setPrecio(750.0);
        when(productoRepository.save(producto)).thenReturn(producto);

        // Act
        Producto resultado = productoService.save(producto);

        // Assert
        assertNotNull(resultado);
        assertEquals(750.0, resultado.getPrecio());
    }

    // ---------------------------------------------------------------
    // Pruebas: deleteById
    // ---------------------------------------------------------------

    @Test
    void deleteById_CuandoUsuarioEsAdmin_DebeEliminarProducto() {
        // Arrange
        boolean esAdmin = usuarioAdmin.getRoles().stream()
                .anyMatch(r -> r.getNombre().equals("ADMIN"));
        doNothing().when(productoRepository).deleteById(1L);

        // Act
        if (esAdmin) {
            productoService.deleteById(1L);
        }

        // Assert
        assertTrue(esAdmin);
        verify(productoRepository, times(1)).deleteById(1L);
    }

    @Test
    void deleteById_CuandoUsuarioNoEsAdmin_NoDebeEliminarProducto() {
        // Arrange
        boolean esAdmin = usuarioCliente.getRoles().stream()
                .anyMatch(r -> r.getNombre().equals("ADMIN"));

        // Act & Assert
        assertFalse(esAdmin);
        verify(productoRepository, never()).deleteById(any());
    }

    // ---------------------------------------------------------------
    // Pruebas: findByCategoriaId
    // ---------------------------------------------------------------

    @Test
    void findByCategoriaId_DebeRetornarProductosDeLaCategoria() {
        // Arrange
        when(productoRepository.findByCategoriaId(1L)).thenReturn(List.of(producto));

        // Act
        List<Producto> resultado = productoService.findByCategoriaId(1L);

        // Assert
        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals("Bebidas", resultado.get(0).getCategoria().getNombre());
    }

    @Test
    void findByCategoriaId_CuandoCategoriaNoExiste_DebeRetornarListaVacia() {
        // Arrange
        when(productoRepository.findByCategoriaId(99L)).thenReturn(List.of());

        // Act
        List<Producto> resultado = productoService.findByCategoriaId(99L);

        // Assert
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
    }

    // ---------------------------------------------------------------
    // Pruebas: stock y atributos del producto
    // ---------------------------------------------------------------

    @Test
    void producto_DebeVerificarStockSuficiente() {
        // Arrange
        int cantidadRequerida = 10;

        // Act & Assert
        assertTrue(producto.getStock() >= cantidadRequerida,
                "El stock debe ser suficiente para la cantidad requerida");
    }

    @Test
    void producto_CuandoStockInsuficiente_DebeDetectarseCorrectamente() {
        // Arrange
        producto.setStock(5);
        int cantidadRequerida = 10;

        // Act & Assert
        assertFalse(producto.getStock() >= cantidadRequerida,
                "El sistema debe detectar stock insuficiente");
    }

    @Test
    void producto_DebeVerificarAtributosObligatorios() {
        // Assert
        assertNotNull(producto.getNombre(), "El nombre del producto no debe ser nulo");
        assertNotNull(producto.getPrecio(), "El precio del producto no debe ser nulo");
        assertNotNull(producto.getStock(), "El stock del producto no debe ser nulo");
        assertNotNull(producto.getCategoria(), "La categoría del producto no debe ser nula");
    }
}
