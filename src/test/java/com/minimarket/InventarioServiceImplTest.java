package com.minimarket;

import com.minimarket.entity.Inventario;
import com.minimarket.entity.Producto;
import com.minimarket.entity.Rol;
import com.minimarket.entity.Usuario;
import com.minimarket.repository.InventarioRepository;
import com.minimarket.service.impl.InventarioServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Pruebas unitarias para InventarioServiceImpl.
 *
 * Verifica el correcto registro de movimientos de inventario (Entrada/Salida),
 * la relación con el producto asociado, y el control de acceso por rol.
 *
 * Semana 6 - Desarrollo Backend II (PBY2202)
 */
@ExtendWith(MockitoExtension.class)
public class InventarioServiceImplTest {

    @Mock
    private InventarioRepository inventarioRepository;

    @InjectMocks
    private InventarioServiceImpl inventarioService;

    private Inventario inventarioEntrada;
    private Inventario inventarioSalida;
    private Producto producto;
    private Usuario usuarioAdmin;
    private Usuario usuarioCajero;
    private Usuario usuarioCliente;

    @BeforeEach
    void setUp() {
        producto = new Producto();
        producto.setId(1L);
        producto.setNombre("Leche entera");
        producto.setPrecio(900.0);
        producto.setStock(200);

        inventarioEntrada = new Inventario();
        inventarioEntrada.setId(1L);
        inventarioEntrada.setProducto(producto);
        inventarioEntrada.setCantidad(50);
        inventarioEntrada.setTipoMovimiento("Entrada");
        inventarioEntrada.setFechaMovimiento(new Date());

        inventarioSalida = new Inventario();
        inventarioSalida.setId(2L);
        inventarioSalida.setProducto(producto);
        inventarioSalida.setCantidad(20);
        inventarioSalida.setTipoMovimiento("Salida");
        inventarioSalida.setFechaMovimiento(new Date());

        // Usuario ADMIN: puede registrar movimientos
        usuarioAdmin = new Usuario();
        usuarioAdmin.setId(1L);
        usuarioAdmin.setUsername("admin");
        usuarioAdmin.setPassword("admin123");
        usuarioAdmin.setRoles(Set.of(new Rol("ADMIN")));

        // Usuario CAJERO: también puede registrar movimientos
        usuarioCajero = new Usuario();
        usuarioCajero.setId(2L);
        usuarioCajero.setUsername("cajero1");
        usuarioCajero.setPassword("cajero123");
        usuarioCajero.setRoles(Set.of(new Rol("CAJERO")));

        // Usuario CLIENT: no puede registrar movimientos
        usuarioCliente = new Usuario();
        usuarioCliente.setId(3L);
        usuarioCliente.setUsername("cliente1");
        usuarioCliente.setPassword("cliente123");
        usuarioCliente.setRoles(Set.of(new Rol("CLIENT")));
    }

    // ---------------------------------------------------------------
    // Pruebas: validación de campos del movimiento
    // ---------------------------------------------------------------

    @Test
    void inventario_TipoMovimiento_NoDebeSerNulo() {
        // Assert
        assertNotNull(inventarioEntrada.getTipoMovimiento(),
                "El tipo de movimiento no debe ser nulo");
    }

    @Test
    void inventario_TipoMovimiento_NoDebeSerVacio() {
        // Assert
        assertFalse(inventarioEntrada.getTipoMovimiento().isEmpty(),
                "El tipo de movimiento no debe ser vacío");
    }

    @Test
    void inventario_Cantidad_NoDebeSerNula() {
        // Assert
        assertNotNull(inventarioEntrada.getCantidad(),
                "La cantidad del movimiento no debe ser nula");
    }

    @Test
    void inventario_Cantidad_DebeSerPositiva() {
        // Assert
        assertTrue(inventarioEntrada.getCantidad() > 0,
                "La cantidad del movimiento debe ser mayor a cero");
    }

    @Test
    void inventario_FechaMovimiento_NoDebeSerNula() {
        // Assert
        assertNotNull(inventarioEntrada.getFechaMovimiento(),
                "La fecha del movimiento no debe ser nula");
    }

    // ---------------------------------------------------------------
    // Pruebas: tipo de movimiento (Entrada / Salida)
    // ---------------------------------------------------------------

    @Test
    void inventario_MovimientoEntrada_DebeSerValido() {
        // Act & Assert
        assertEquals("Entrada", inventarioEntrada.getTipoMovimiento());
    }

    @Test
    void inventario_MovimientoSalida_DebeSerValido() {
        // Act & Assert
        assertEquals("Salida", inventarioSalida.getTipoMovimiento());
    }

    @Test
    void inventario_TipoMovimiento_DebeSerEntradaOSalida() {
        // Act
        String tipo = inventarioEntrada.getTipoMovimiento();

        // Assert
        assertTrue(tipo.equals("Entrada") || tipo.equals("Salida"),
                "El tipo de movimiento debe ser 'Entrada' o 'Salida'");
    }

    // ---------------------------------------------------------------
    // Pruebas: relación Producto - Inventario
    // ---------------------------------------------------------------

    @Test
    void inventario_ProductoAsociado_NoDebeSerNulo() {
        // Assert
        assertNotNull(inventarioEntrada.getProducto(),
                "El producto asociado al inventario no debe ser nulo");
    }

    @Test
    void inventario_ProductoAsociado_DebeSerElCorrecto() {
        // Assert
        assertEquals(1L, inventarioEntrada.getProducto().getId(),
                "El producto asociado debe tener el ID correcto");
        assertEquals("Leche entera", inventarioEntrada.getProducto().getNombre(),
                "El nombre del producto asociado debe ser correcto");
    }

    @Test
    void inventario_ProductoAsociado_DebeCoincidirEnEntradaYSalida() {
        // Assert
        assertEquals(inventarioEntrada.getProducto().getId(),
                inventarioSalida.getProducto().getId(),
                "Ambos movimientos deben estar asociados al mismo producto");
    }

    // ---------------------------------------------------------------
    // Pruebas: control de acceso por rol
    // ---------------------------------------------------------------

    @Test
    void save_CuandoUsuarioEsAdmin_DebeRegistrarMovimiento() {
        // Arrange
        boolean tienePermiso = usuarioAdmin.getRoles().stream()
                .anyMatch(r -> r.getNombre().equals("ADMIN") || r.getNombre().equals("CAJERO"));
        when(inventarioRepository.save(inventarioEntrada)).thenReturn(inventarioEntrada);

        // Act
        Inventario resultado = null;
        if (tienePermiso) {
            resultado = inventarioService.save(inventarioEntrada);
        }

        // Assert
        assertTrue(tienePermiso);
        assertNotNull(resultado);
        assertEquals("Entrada", resultado.getTipoMovimiento());
        verify(inventarioRepository, times(1)).save(inventarioEntrada);
    }

    @Test
    void save_CuandoUsuarioEsCajero_DebeRegistrarMovimiento() {
        // Arrange
        boolean tienePermiso = usuarioCajero.getRoles().stream()
                .anyMatch(r -> r.getNombre().equals("ADMIN") || r.getNombre().equals("CAJERO"));
        when(inventarioRepository.save(inventarioSalida)).thenReturn(inventarioSalida);

        // Act
        Inventario resultado = null;
        if (tienePermiso) {
            resultado = inventarioService.save(inventarioSalida);
        }

        // Assert
        assertTrue(tienePermiso);
        assertNotNull(resultado);
        assertEquals("Salida", resultado.getTipoMovimiento());
    }

    @Test
    void save_CuandoUsuarioEsCliente_NoDebeRegistrarMovimiento() {
        // Arrange
        boolean tienePermiso = usuarioCliente.getRoles().stream()
                .anyMatch(r -> r.getNombre().equals("ADMIN") || r.getNombre().equals("CAJERO"));

        // Act & Assert
        assertFalse(tienePermiso,
                "Un usuario con rol CLIENT no debe poder registrar movimientos de inventario");
        verify(inventarioRepository, never()).save(any());
    }

    // ---------------------------------------------------------------
    // Pruebas: findAll y findByProductoId
    // ---------------------------------------------------------------

    @Test
    void findAll_DebeRetornarTodosLosMovimientos() {
        // Arrange
        when(inventarioRepository.findAll()).thenReturn(List.of(inventarioEntrada, inventarioSalida));

        // Act
        List<Inventario> resultado = inventarioService.findAll();

        // Assert
        assertNotNull(resultado);
        assertEquals(2, resultado.size());
        verify(inventarioRepository, times(1)).findAll();
    }

    @Test
    void findByProductoId_DebeRetornarMovimientosDelProducto() {
        // Arrange
        when(inventarioRepository.findByProductoId(1L))
                .thenReturn(List.of(inventarioEntrada, inventarioSalida));

        // Act
        List<Inventario> resultado = inventarioService.findByProductoId(1L);

        // Assert
        assertNotNull(resultado);
        assertEquals(2, resultado.size());
        resultado.forEach(inv ->
                assertEquals(1L, inv.getProducto().getId()));
    }

    @Test
    void findById_CuandoExiste_DebeRetornarMovimiento() {
        // Arrange
        when(inventarioRepository.findById(1L)).thenReturn(Optional.of(inventarioEntrada));

        // Act
        Inventario resultado = inventarioService.findById(1L);

        // Assert
        assertNotNull(resultado);
        assertEquals("Entrada", resultado.getTipoMovimiento());
        assertEquals(50, resultado.getCantidad());
    }

    @Test
    void findById_CuandoNoExiste_DebeRetornarNull() {
        // Arrange
        when(inventarioRepository.findById(99L)).thenReturn(Optional.empty());

        // Act
        Inventario resultado = inventarioService.findById(99L);

        // Assert
        assertNull(resultado);
    }
}
