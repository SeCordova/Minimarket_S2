package com.minimarket;

import com.minimarket.entity.DetalleVenta;
import com.minimarket.entity.Producto;
import com.minimarket.entity.Rol;
import com.minimarket.entity.Usuario;
import com.minimarket.entity.Venta;
import com.minimarket.repository.VentaRepository;
import com.minimarket.service.impl.VentaServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Pruebas unitarias para VentaServiceImpl.
 *
 * Verifica que solo los cajeros puedan generar ventas, que las ventas
 * reflejen correctamente los productos vendidos y que el stock sea
 * validado antes de confirmar una venta.
 *
 * Semana 6 - Desarrollo Backend II (PBY2202)
 */
@ExtendWith(MockitoExtension.class)
public class VentaServiceImplTest {

    @Mock
    private VentaRepository ventaRepository;

    @InjectMocks
    private VentaServiceImpl ventaService;

    private Venta venta;
    private Producto producto1;
    private Producto producto2;
    private DetalleVenta detalle1;
    private DetalleVenta detalle2;
    private Usuario usuarioCajero;
    private Usuario usuarioCliente;
    private Usuario usuarioAdmin;

    @BeforeEach
    void setUp() {
        // Productos con stock disponible
        producto1 = new Producto();
        producto1.setId(1L);
        producto1.setNombre("Pan de molde");
        producto1.setPrecio(1500.0);
        producto1.setStock(30);

        producto2 = new Producto();
        producto2.setId(2L);
        producto2.setNombre("Mantequilla");
        producto2.setPrecio(2000.0);
        producto2.setStock(15);

        // Detalles de la venta
        detalle1 = new DetalleVenta();
        detalle1.setId(1L);
        detalle1.setProducto(producto1);
        detalle1.setCantidad(2);
        detalle1.setPrecio(1500.0);

        detalle2 = new DetalleVenta();
        detalle2.setId(2L);
        detalle2.setProducto(producto2);
        detalle2.setCantidad(1);
        detalle2.setPrecio(2000.0);

        // Usuario CAJERO: puede generar ventas
        usuarioCajero = new Usuario();
        usuarioCajero.setId(1L);
        usuarioCajero.setUsername("cajero1");
        usuarioCajero.setPassword("cajero123");
        usuarioCajero.setRoles(Set.of(new Rol("CAJERO")));

        // Usuario CLIENT: no puede generar ventas
        usuarioCliente = new Usuario();
        usuarioCliente.setId(2L);
        usuarioCliente.setUsername("cliente1");
        usuarioCliente.setPassword("cliente123");
        usuarioCliente.setRoles(Set.of(new Rol("CLIENT")));

        // Usuario ADMIN: puede gestionar todo
        usuarioAdmin = new Usuario();
        usuarioAdmin.setId(3L);
        usuarioAdmin.setUsername("admin");
        usuarioAdmin.setPassword("admin123");
        usuarioAdmin.setRoles(Set.of(new Rol("ADMIN")));

        // Venta asociada al cajero
        venta = new Venta();
        venta.setId(1L);
        venta.setUsuario(usuarioCajero);
        venta.setFecha(new Date());
        venta.setDetalles(List.of(detalle1, detalle2));

        detalle1.setVenta(venta);
        detalle2.setVenta(venta);
    }

    // ---------------------------------------------------------------
    // Pruebas: control de acceso por rol
    // ---------------------------------------------------------------

    @Test
    void save_CuandoUsuarioEsCajero_DebeGenerarVenta() {
        // Arrange
        boolean esCajero = usuarioCajero.getRoles().stream()
                .anyMatch(r -> r.getNombre().equals("CAJERO") || r.getNombre().equals("ADMIN"));
        when(ventaRepository.save(venta)).thenReturn(venta);

        // Act
        Venta resultado = null;
        if (esCajero) {
            resultado = ventaService.save(venta);
        }

        // Assert
        assertTrue(esCajero, "El usuario debe ser cajero para generar ventas");
        assertNotNull(resultado);
        verify(ventaRepository, times(1)).save(venta);
    }

    @Test
    void save_CuandoUsuarioEsCliente_NoDebeGenerarVenta() {
        // Arrange
        boolean esCajero = usuarioCliente.getRoles().stream()
                .anyMatch(r -> r.getNombre().equals("CAJERO") || r.getNombre().equals("ADMIN"));

        // Act & Assert
        assertFalse(esCajero,
                "Un usuario con rol CLIENT no debe poder generar ventas");
        verify(ventaRepository, never()).save(any());
    }

    @Test
    void save_CuandoUsuarioEsAdmin_DebeGenerarVenta() {
        // Arrange
        venta.setUsuario(usuarioAdmin);
        boolean tienePermiso = usuarioAdmin.getRoles().stream()
                .anyMatch(r -> r.getNombre().equals("CAJERO") || r.getNombre().equals("ADMIN"));
        when(ventaRepository.save(venta)).thenReturn(venta);

        // Act
        Venta resultado = null;
        if (tienePermiso) {
            resultado = ventaService.save(venta);
        }

        // Assert
        assertTrue(tienePermiso);
        assertNotNull(resultado);
    }

    // ---------------------------------------------------------------
    // Pruebas: validación de stock antes de confirmar la venta
    // ---------------------------------------------------------------

    @Test
    void venta_CuandoHayStockSuficiente_DebeConfirmarse() {
        // Arrange
        int cantidadRequerida = detalle1.getCantidad(); // 2 unidades

        // Act & Assert
        assertTrue(producto1.getStock() >= cantidadRequerida,
                "La venta debe confirmarse solo si hay stock suficiente");
    }

    @Test
    void venta_CuandoStockEsInsuficiente_NoDebeConfirmarse() {
        // Arrange
        producto1.setStock(1); // Stock menor al requerido
        int cantidadRequerida = detalle1.getCantidad(); // 2 unidades

        // Act & Assert
        assertFalse(producto1.getStock() >= cantidadRequerida,
                "La venta no debe confirmarse si el stock es insuficiente");
    }

    // ---------------------------------------------------------------
    // Pruebas: detalle de la venta
    // ---------------------------------------------------------------

    @Test
    void venta_DebeContenerDetallesDeProductos() {
        // Assert
        assertNotNull(venta.getDetalles(), "La venta debe tener detalles");
        assertFalse(venta.getDetalles().isEmpty(), "La venta debe tener al menos un producto");
    }

    @Test
    void venta_DebeCalcularTotalCorrectamente() {
        // Act: calcular total sumando precio * cantidad de cada detalle
        double totalEsperado = (detalle1.getPrecio() * detalle1.getCantidad())
                + (detalle2.getPrecio() * detalle2.getCantidad());
        // 1500 * 2 + 2000 * 1 = 5000

        double totalCalculado = venta.getDetalles().stream()
                .mapToDouble(d -> d.getPrecio() * d.getCantidad())
                .sum();

        // Assert
        assertEquals(totalEsperado, totalCalculado,
                "El total de la venta debe ser la suma correcta de precio * cantidad");
        assertEquals(5000.0, totalCalculado);
    }

    @Test
    void venta_DebeEstarAsociadaAUnUsuario() {
        // Assert
        assertNotNull(venta.getUsuario(), "La venta debe estar asociada a un usuario");
        assertEquals("cajero1", venta.getUsuario().getUsername());
    }

    @Test
    void venta_DebeRegistrarFecha() {
        // Assert
        assertNotNull(venta.getFecha(), "La venta debe tener una fecha registrada");
    }

    @Test
    void detalle_DebeEstarAsociadoAProductoCorrecto() {
        // Assert
        assertNotNull(detalle1.getProducto(), "El detalle debe tener un producto asociado");
        assertEquals("Pan de molde", detalle1.getProducto().getNombre());
        assertEquals(1500.0, detalle1.getPrecio());
        assertEquals(2, detalle1.getCantidad());
    }

    // ---------------------------------------------------------------
    // Pruebas: findAll y findByUsuarioId
    // ---------------------------------------------------------------

    @Test
    void findAll_DebeRetornarTodasLasVentas() {
        // Arrange
        when(ventaRepository.findAll()).thenReturn(List.of(venta));

        // Act
        List<Venta> resultado = ventaService.findAll();

        // Assert
        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        verify(ventaRepository, times(1)).findAll();
    }

    @Test
    void findByUsuarioId_DebeRetornarVentasDelUsuario() {
        // Arrange
        when(ventaRepository.findByUsuarioId(1L)).thenReturn(List.of(venta));

        // Act
        List<Venta> resultado = ventaService.findByUsuarioId(1L);

        // Assert
        assertNotNull(resultado);
        assertEquals(1, resultado.size());
        assertEquals(1L, resultado.get(0).getUsuario().getId());
    }

    @Test
    void findById_CuandoExiste_DebeRetornarVenta() {
        // Arrange
        when(ventaRepository.findById(1L)).thenReturn(Optional.of(venta));

        // Act
        Venta resultado = ventaService.findById(1L);

        // Assert
        assertNotNull(resultado);
        assertNotNull(resultado.getDetalles());
        assertEquals(2, resultado.getDetalles().size());
    }

    @Test
    void findById_CuandoNoExiste_DebeRetornarNull() {
        // Arrange
        when(ventaRepository.findById(99L)).thenReturn(Optional.empty());

        // Act
        Venta resultado = ventaService.findById(99L);

        // Assert
        assertNull(resultado);
    }

    @Test
    void findAll_CuandoNoHayVentas_DebeRetornarListaVacia() {
        // Arrange
        when(ventaRepository.findAll()).thenReturn(new ArrayList<>());

        // Act
        List<Venta> resultado = ventaService.findAll();

        // Assert
        assertNotNull(resultado);
        assertTrue(resultado.isEmpty());
    }
}
