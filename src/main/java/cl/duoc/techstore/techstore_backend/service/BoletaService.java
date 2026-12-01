package cl.duoc.techstore.techstore_backend.service;

import cl.duoc.techstore.techstore_backend.dto.BoletaRequest;
import cl.duoc.techstore.techstore_backend.dto.BoletaResponse;
import cl.duoc.techstore.techstore_backend.exception.ConflictoException;
import cl.duoc.techstore.techstore_backend.exception.RecursoNoEncontradoException;
import cl.duoc.techstore.techstore_backend.model.Boleta;
import cl.duoc.techstore.techstore_backend.model.Producto;
import cl.duoc.techstore.techstore_backend.model.Usuario;
import cl.duoc.techstore.techstore_backend.repository.BoletaRepository;
import cl.duoc.techstore.techstore_backend.repository.ProductoRepository;
import cl.duoc.techstore.techstore_backend.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BoletaService {

    private final BoletaRepository boletaRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public List<BoletaResponse> listar() {

        return boletaRepository
                .findAllByOrderByFechaDescIdDesc()
                .stream()
                .map(BoletaResponse::desde)
                .toList();
    }

    public BoletaResponse buscarPorId(Long id) {

        Boleta boleta = boletaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Boleta no encontrada: " + id
                ));

        return BoletaResponse.desde(boleta);
    }

    @Transactional
    public BoletaResponse crear(
            BoletaRequest request,
            String emailAutenticado) {

        Usuario usuario = usuarioRepository
                .findByEmail(emailAutenticado)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Usuario autenticado no encontrado"
                ));

        Map<Long, Long> cantidades =
                consolidarCantidades(request);

        List<LineaCompra> lineas = new ArrayList<>();

        for (Map.Entry<Long, Long> entrada : cantidades.entrySet()) {

            Long productoId = entrada.getKey();

            Producto producto = productoRepository
                    .findByIdParaCompra(productoId)
                    .orElseThrow(() ->
                            new RecursoNoEncontradoException(
                                    "Producto no encontrado: " + productoId
                            )
                    );

            long cantidad = entrada.getValue();

            if (producto.getStock() == null ||
                    cantidad > producto.getStock()) {

                throw new ConflictoException(
                        "Stock insuficiente para: "
                                + producto.getNombre()
                );
            }

            int precioUnitario = obtenerPrecioVigente(producto);

            lineas.add(new LineaCompra(
                    producto,
                    Math.toIntExact(cantidad),
                    precioUnitario
            ));
        }

        Boleta boleta = new Boleta(usuario);

        try {

            for (LineaCompra linea : lineas) {

                boleta.agregarDetalle(
                        linea.producto(),
                        linea.cantidad(),
                        linea.precioUnitario()
                );
            }

        } catch (ArithmeticException excepcion) {

            throw new ConflictoException(
                    "El total supera el limite admitido"
            );
        }

        for (LineaCompra linea : lineas) {

            Producto producto = linea.producto();

            producto.setStock(
                    producto.getStock() - linea.cantidad()
            );
        }

        Boleta guardada = boletaRepository.saveAndFlush(boleta);

        return BoletaResponse.desde(guardada);
    }

    private Map<Long, Long> consolidarCantidades(
            BoletaRequest request) {

        if (request == null ||
                request.detalles() == null ||
                request.detalles().isEmpty() ||
                request.detalles().size() > 100) {

            throw new ConflictoException(
                    "La compra debe contener entre 1 y 100 lineas"
            );
        }

        Map<Long, Long> cantidades = new TreeMap<>();

        for (BoletaRequest.DetalleRequest detalle :
                request.detalles()) {

            if (detalle == null ||
                    detalle.productoId() == null ||
                    detalle.productoId() <= 0 ||
                    detalle.cantidad() == null ||
                    detalle.cantidad() <= 0) {

                throw new ConflictoException(
                        "Detalle de compra invalido"
                );
            }

            cantidades.merge(
                    detalle.productoId(),
                    detalle.cantidad().longValue(),
                    Long::sum
            );
        }

        return cantidades;
    }

    private int obtenerPrecioVigente(Producto producto) {

        Integer precio = producto.isOferta()
                ? producto.getPrecioOferta()
                : producto.getPrecio();

        if (precio == null ||
                precio <= 0 ||
                !producto.isPrecioOfertaValido()) {

            throw new ConflictoException(
                    "Precio invalido para: "
                            + producto.getNombre()
            );
        }

        return precio;
    }

    private record LineaCompra(
            Producto producto,
            int cantidad,
            int precioUnitario
    ) {
    }
}
