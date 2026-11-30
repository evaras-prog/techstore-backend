package cl.duoc.techstore.techstore_backend.service;

import cl.duoc.techstore.techstore_backend.exception.ConflictoException;
import cl.duoc.techstore.techstore_backend.exception.RecursoNoEncontradoException;
import cl.duoc.techstore.techstore_backend.model.Categoria;
import cl.duoc.techstore.techstore_backend.model.Producto;
import cl.duoc.techstore.techstore_backend.repository.ProductoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Reglas de negocio de productos, con el repositorio simulado.
@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private CategoriaService categoriaService;

    @InjectMocks
    private ProductoService productoService;

    private final Categoria accesorios = new Categoria(3L, "Accesorios");

    private Producto producto(Long id, String codigo) {
        Producto producto = new Producto();
        producto.setId(id);
        producto.setCodigo(codigo);
        producto.setNombre("Mouse");
        producto.setPrecio(29990);
        producto.setStock(10);
        producto.setStockCritico(2);
        producto.setCategoria(new Categoria(3L, null));
        return producto;
    }

    @Test
    void listarDevuelveTodosLosProductos() {
        when(productoRepository.findAll()).thenReturn(List.of(producto(1L, "TEC001")));

        assertThat(productoService.listar()).hasSize(1);
    }

    @Test
    void buscarPorIdInformaCuandoNoExiste() {
        when(productoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productoService.buscarPorId(99L))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessageContaining("99");
    }

    @Test
    void crearIgnoraElIdRecibidoYCompletaLaCategoria() {
        Producto nuevo = producto(50L, "TEC007");
        when(productoRepository.findByCodigo("TEC007")).thenReturn(Optional.empty());
        when(categoriaService.buscarPorId(3L)).thenReturn(accesorios);
        when(productoRepository.save(nuevo)).thenReturn(nuevo);

        Producto creado = productoService.crear(nuevo);

        assertThat(creado.getId()).isNull();
        assertThat(creado.getCategoria().getNombre()).isEqualTo("Accesorios");
    }

    @Test
    void crearRechazaUnCodigoRepetido() {
        when(productoRepository.findByCodigo("TEC001"))
                .thenReturn(Optional.of(producto(1L, "TEC001")));

        assertThatThrownBy(() -> productoService.crear(producto(null, "TEC001")))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("Ya existe un producto con el código TEC001");

        verify(productoRepository, never()).save(any());
    }

    @Test
    void actualizarCopiaLosDatosYPermiteConservarElCodigo() {
        Producto existente = producto(1L, "TEC001");
        Producto datos = producto(null, "TEC001");
        datos.setNombre("Mouse Pro");
        datos.setPrecio(39990);
        datos.setOferta(true);
        datos.setPrecioOferta(34990);
        datos.setDescripcion("Inalámbrico");
        datos.setImagen("/img/mouse.jpg");
        when(productoRepository.findById(1L)).thenReturn(Optional.of(existente));
        when(productoRepository.findByCodigo("TEC001")).thenReturn(Optional.of(existente));
        when(categoriaService.buscarPorId(3L)).thenReturn(accesorios);
        when(productoRepository.save(existente)).thenReturn(existente);

        Producto actualizado = productoService.actualizar(1L, datos);

        assertThat(actualizado.getId()).isEqualTo(1L);
        assertThat(actualizado.getNombre()).isEqualTo("Mouse Pro");
        assertThat(actualizado.getPrecio()).isEqualTo(39990);
        assertThat(actualizado.isOferta()).isTrue();
        assertThat(actualizado.getPrecioOferta()).isEqualTo(34990);
        assertThat(actualizado.getDescripcion()).isEqualTo("Inalámbrico");
        assertThat(actualizado.getImagen()).isEqualTo("/img/mouse.jpg");
    }

    @Test
    void actualizarRechazaElCodigoDeOtroProducto() {
        when(productoRepository.findById(1L)).thenReturn(Optional.of(producto(1L, "TEC001")));
        when(productoRepository.findByCodigo("TEC002"))
                .thenReturn(Optional.of(producto(2L, "TEC002")));

        assertThatThrownBy(() -> productoService.actualizar(1L, producto(null, "TEC002")))
                .isInstanceOf(ConflictoException.class);

        verify(productoRepository, never()).save(any());
    }

    @Test
    void eliminarBorraUnProductoExistente() {
        when(productoRepository.findById(1L)).thenReturn(Optional.of(producto(1L, "TEC001")));

        productoService.eliminar(1L);

        verify(productoRepository).deleteById(1L);
    }

    @Test
    void eliminarNoBorraSiElProductoNoExiste() {
        when(productoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productoService.eliminar(99L))
                .isInstanceOf(RecursoNoEncontradoException.class);

        verify(productoRepository, never()).deleteById(any());
    }
}
