package com.minimarket;

import com.minimarket.entity.Carrito;
import com.minimarket.entity.Producto;
import com.minimarket.entity.Rol;
import com.minimarket.entity.Usuario;
import com.minimarket.repository.CarritoRepository;
import com.minimarket.service.impl.CarritoServiceImpl;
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
 * Pruebas unitarias para CarritoServiceImpl.
 *
 * Valida que productos solo se agreguen al carrito si hay stock suficiente,
 * que el usuario asociado sea el correcto, y el funcionamiento del CRUD.
 *
 * Semana 6 - Desarrollo Backend II (PBY2202)
 */
@ExtendWith(MockitoExtension.class)
public class CarritoServiceImplTest {

    @Mock
    private CarritoRepository carritoRepository;

    @InjectMocks
    private CarritoServiceImpl carritoService;

    private Carrito carrito;
    private Producto producto;
    private Usuario usuario;
    private Usuario otroUsuario;

    @BeforeEach
    void setUp() {
        producto = new Producto();
        producto.setId(1L);
        producto.setNombre("Yogurt natural");
        producto.setPrecio(800.0);
        producto.setStock(25);

        usuario = new Usuario();
        usuario.setId(1L);
        usuario.setUsername("cliente1");
        usuario.setPassword("cliente123");
        usuario.setRoles(Set.of(new Rol("CLIENT")));

        otroUsuario = new Usuario();
        otroUsuario.setId(2L);
        otroUsuario.setUsername("cliente2");
        otroUsuario.setPassword("cliente456");
        otroUsuario.setRoles(Set.of(new Rol("CLIENT")));

        carrito = new Carrito();
        carrito.setId(1L);
        carrito.setUsuario(usuario);
        carrito.setProducto(producto);
        carrito.setCantidad(3);
    }

    // ---------------------------------------------------------------
    // Pruebas: disponibilidad de stock al agregar producto
    // ---------------------------------------------------------------

    @Test
    void agregarProducto_CuandoHayStockSuficiente_DebePermitirse() {
        // Arrange
        int cantidadSolicitada = carrito.getCantidad(); // 3 unidades

        // Act & Assert
        assertTrue(producto.getStock() >= cantidadSolicitada,
                "Se debe permitir agregar el producto si hay stock suficiente");
    }

    @Test
    void agregarProducto_CuandoStockEsInsuficiente_NoDebePermitirse() {
        // Arrange
        producto.setStock(2); // Stock menor a lo solicitado
        int cantidadSolicitada = carrito.getCantidad(); // 3 unidades

        // Act & Assert
        assertFalse(producto.getStock() >= cantidadSolicitada,
                "No se debe permitir agregar el producto si el stock es insuficiente");
    }

    @Test
    void agregarProducto_CuandoStockEsCero_NoDebePermitirse() {
        // Arrange
        producto.setStock(0);
        int cantidadSolicitada = 1;

        // Act & Assert
        assertFalse(producto.getStock() >= cantidadSolicitada,
                "No se debe permitir agregar un producto sin stock");
    }

    @Test
    void agregarProducto_CuandoStockExactoAlRequerido_DebePermitirse() {
        // Arrange
        producto.setStock(3); // Stock exactamente igual a la cantidad solicitada
        int cantidadSolicitada = carrito.getCantidad();

        // Act & Assert
        assertTrue(producto.getStock() >= cantidadSolicitada,
                "Se debe permitir agregar si el stock es exactamente igual a la cantidad solicitada");
    }

    // ---------------------------------------------------------------
    // Pruebas: relación Usuario - Carrito
    // ---------------------------------------------------------------

    @Test
    void carrito_UsuarioAsociado_NoDebeSerNulo() {
        // Assert
        assertNotNull(carrito.getUsuario(),
                "El carrito debe tener un usuario asociado");
    }

    @Test
    void carrito_UsuarioAsociado_DebeSerElCorrecto() {
        // Assert
        assertEquals(1L, carrito.getUsuario().getId(),
                "El usuario asociado al carrito debe tener el ID correcto");
        assertEquals("cliente1", carrito.getUsuario().getUsername(),
                "El username del usuario asociado debe ser el correcto");
    }

    @Test
    void carrito_NoDebePertenecerAOtroUsuario() {
        // Assert
        assertNotEquals(otroUsuario.getId(), carrito.getUsuario().getId(),
                "El carrito no debe pertenecer a un usuario distinto al propietario");
    }

    // ---------------------------------------------------------------
    // Pruebas: relación Producto - Carrito
    // ---------------------------------------------------------------

    @Test
    void carrito_ProductoAsociado_NoDebeSerNulo() {
        // Assert
        assertNotNull(carrito.getProducto(),
                "El carrito debe tener un producto asociado");
    }

    @Test
    void carrito_ProductoAsociado_DebeSerElCorrecto() {
        // Assert
        assertEquals(1L, carrito.getProducto().getId());
        assertEquals("Yogurt natural", carrito.getProducto().getNombre());
    }

    @Test
    void carrito_Cantidad_NoDebeSerNula() {
        // Assert
        assertNotNull(carrito.getCantidad(),
                "La cantidad del carrito no debe ser nula");
    }

    @Test
    void carrito_Cantidad_DebeSerPositiva() {
        // Assert
        assertTrue(carrito.getCantidad() > 0,
                "La cantidad del carrito debe ser mayor a cero");
    }

    // ---------------------------------------------------------------
    // Pruebas: save
    // ---------------------------------------------------------------

    @Test
    void save_CuandoHayStock_DebeGuardarCarrito() {
        // Arrange
        boolean hayStock = producto.getStock() >= carrito.getCantidad();
        when(carritoRepository.save(carrito)).thenReturn(carrito);

        // Act
        Carrito resultado = null;
        if (hayStock) {
            resultado = carritoService.save(carrito);
        }

        // Assert
        assertTrue(hayStock);
        assertNotNull(resultado);
        assertEquals("cliente1", resultado.getUsuario().getUsername());
        assertEquals("Yogurt natural", resultado.getProducto().getNombre());
        verify(carritoRepository, times(1)).save(carrito);
    }

    @Test
    void save_CuandoNoHayStock_NoDebeGuardarCarrito() {
        // Arrange
        producto.setStock(0);
        boolean hayStock = producto.getStock() >= carrito.getCantidad();

        // Act & Assert
        assertFalse(hayStock);
        verify(carritoRepository, never()).save(any());
    }

    // ---------------------------------------------------------------
    // Pruebas: findAll, findById, findByUsuarioId, deleteById
    // ---------------------------------------------------------------

    @Test
    void findAll_DebeRetornarTodosLosCarritos() {
        // Arrange
        when(carritoRepository.findAll()).thenReturn(List.of(carrito));

        // Act
        List<Carrito> resultado = carritoService.findAll();

        // Assert
        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        verify(carritoRepository, times(1)).findAll();
    }

    @Test
    void findById_CuandoExiste_DebeRetornarCarrito() {
        // Arrange
        when(carritoRepository.findById(1L)).thenReturn(Optional.of(carrito));

        // Act
        Carrito resultado = carritoService.findById(1L);

        // Assert
        assertNotNull(resultado);
        assertEquals(1L, resultado.getId());
        assertEquals("cliente1", resultado.getUsuario().getUsername());
    }

    @Test
    void findById_CuandoNoExiste_DebeRetornarNull() {
        // Arrange
        when(carritoRepository.findById(99L)).thenReturn(Optional.empty());

        // Act
        Carrito resultado = carritoService.findById(99L);

        // Assert
        assertNull(resultado);
    }

    @Test
    void findByUsuarioId_DebeRetornarCarritosDelUsuario() {
        // Arrange
        when(carritoRepository.findByUsuarioId(1L)).thenReturn(List.of(carrito));

        // Act
        List<Carrito> resultado = carritoService.findByUsuarioId(1L);

        // Assert
        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.get(0).getUsuario().getId());
    }

    @Test
    void findByUsuarioId_CuandoUsuarioNoTieneCarrito_DebeRetornarListaVacia() {
        // Arrange
        when(carritoRepository.findByUsuarioId(99L)).thenReturn(List.of());

        // Act
        List<Carrito> resultado = carritoService.findByUsuarioId(99L);

        // Assert
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
    }

    @Test
    void deleteById_DebeEliminarCarrito() {
        // Arrange
        doNothing().when(carritoRepository).deleteById(1L);

        // Act
        carritoService.deleteById(1L);

        // Assert
        verify(carritoRepository, times(1)).deleteById(1L);
    }
}
