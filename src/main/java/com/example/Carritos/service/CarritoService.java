package com.example.Carritos.service;

import java.util.List;
import com.example.Carritos.dto.CarritoItemRequest;
import com.example.Carritos.dto.CarritoItemResponse;
import com.example.Carritos.dto.CarritoResponse;
import com.example.Carritos.entity.Carrito;
import com.example.Carritos.entity.CarritoItem;
import com.example.Carritos.entity.EstadoCarrito;
import com.example.Carritos.repository.CarritoRepository;
import com.example.Carritos.repository.CarritoItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import java.util.stream.Collectors;
import com.example.Carritos.dto.ProductoResponse;

@Service
@RequiredArgsConstructor
public class CarritoService {


    private final CarritoRepository carritoRepository;
    private final CarritoItemRepository carritoItemRepository;
    private final RestTemplate restTemplate;


    private String obtenerUsuarioEmail(String email) {
        return email;
    }


    @Transactional
    protected Carrito obtenerOCrearCarritoActivo(String email) {
        return carritoRepository.findByUsuarioEmailAndEstado(email, EstadoCarrito.ACTIVO)
                .orElseGet(() -> {
                    Carrito c = new Carrito();
                    c.setUsuarioEmail(email);
                    c.setEstado(EstadoCarrito.ACTIVO);
                    return carritoRepository.save(c);
                });
    }


    @Transactional(readOnly = true)
    public CarritoResponse verCarrito(String email) {

        Carrito carrito = carritoRepository.findByUsuarioEmailAndEstado(email, EstadoCarrito.ACTIVO)
                .orElse(null);

        if (carrito == null) {
            carrito = new Carrito();
            carrito.setUsuarioEmail(email);
            carrito.setEstado(EstadoCarrito.ACTIVO);
        }

        return toResponse(carrito);
    }


    @Transactional
    public CarritoResponse agregarItem(String email, CarritoItemRequest request) {
        String usuarioEmail = obtenerUsuarioEmail(email);
        Carrito carrito = obtenerOCrearCarritoActivo(usuarioEmail);


        String url = "http://localhost:8082/productos/" + request.getProductoId();

        ProductoResponse productoData;
        try {
            productoData = restTemplate.getForObject(url, ProductoResponse.class);
        } catch (Exception e) {
            throw new RuntimeException("Error al obtener producto del Catálogo (8082)");
        }

        if (productoData == null || productoData.getStock() < request.getCantidad()) {
            throw new RuntimeException("Producto no encontrado o stock insuficiente");
        }

        CarritoItem item = carritoItemRepository.findByCarritoAndProductoId(carrito, request.getProductoId())
                .orElseGet(() -> {
                    CarritoItem nuevo = new CarritoItem();
                    nuevo.setCarrito(carrito);
                    nuevo.setProductoId(productoData.getId());
                    nuevo.setProductoCodigo(productoData.getCodigo());
                    nuevo.setProductoNombre(productoData.getNombre());
                    nuevo.setProductoImagenUrl(productoData.getImagenUrl());
                    nuevo.setCantidad(0);
                    nuevo.setPrecioUnitario(productoData.getPrecio());
                    carrito.getItems().add(nuevo);
                    return nuevo;
                });

        item.setCantidad(item.getCantidad() + request.getCantidad());
        carritoItemRepository.save(item);

        return toResponse(carrito);
    }


    @Transactional
    public CarritoResponse actualizarItem(String email, CarritoItemRequest request) {
        String usuarioEmail = obtenerUsuarioEmail(email);
        Carrito carrito = obtenerOCrearCarritoActivo(usuarioEmail);
        CarritoItem item = carritoItemRepository.findByCarritoAndProductoId(carrito, request.getProductoId())
                .orElseThrow(() -> new RuntimeException("El producto no está en el carrito"));

        if (request.getCantidad() <= 0) {
            carrito.getItems().remove(item);
            carritoItemRepository.delete(item);
        } else {
            item.setCantidad(request.getCantidad());
            item.setPrecioUnitario(item.getPrecioUnitario());
            carritoItemRepository.save(item);
        }

        return toResponse(carrito);
    }


    @Transactional
    public CarritoResponse eliminarItem(String email, Long productoId) {
        String usuarioEmail = obtenerUsuarioEmail(email);
        Carrito carrito = obtenerOCrearCarritoActivo(usuarioEmail);
        CarritoItem item = carritoItemRepository.findByCarritoAndProductoId(carrito, productoId)
                .orElseThrow(() -> new RuntimeException("El producto no está en el carrito"));

        carrito.getItems().remove(item);
        carritoItemRepository.delete(item);

        return toResponse(carrito);
    }


    @Transactional
    public CarritoResponse vaciarCarrito(String email) {
        String usuarioEmail = obtenerUsuarioEmail(email);
        Carrito carrito = obtenerOCrearCarritoActivo(usuarioEmail);

        carritoItemRepository.deleteAll(carrito.getItems());
        carrito.getItems().clear();

        return toResponse(carrito);
    }


    @Transactional(readOnly = true)
    public List<CarritoResponse> historial(String email) {
        String usuarioEmail = obtenerUsuarioEmail(email);

        return carritoRepository.findAllByUsuarioEmailAndEstado(usuarioEmail, EstadoCarrito.COMPLETADO)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CarritoResponse checkout(String email) {
        String usuarioEmail = obtenerUsuarioEmail(email);

        Carrito carrito = carritoRepository.findByUsuarioEmailAndEstado(usuarioEmail, EstadoCarrito.ACTIVO)
                .orElseThrow(() -> new RuntimeException("No hay carrito activo"));

        if (carrito.getItems().isEmpty()) {
            throw new RuntimeException("No puedes finalizar una compra vacía");
        }


        carrito.setEstado(EstadoCarrito.COMPLETADO);
        carritoRepository.save(carrito);


        Carrito nuevo = new Carrito();
        nuevo.setUsuarioEmail(usuarioEmail);
        nuevo.setEstado(EstadoCarrito.ACTIVO);
        carritoRepository.save(nuevo);

        return toResponse(carrito);
    }

    private CarritoResponse toResponse(Carrito carrito) {
        CarritoResponse res = new CarritoResponse();
        res.setId(carrito.getId());
        res.setEstado(carrito.getEstado().name());

        var items = carrito.getItems().stream()
                .map(ci -> {
                    CarritoItemResponse ir = new CarritoItemResponse();
                    ir.setProductoId(ci.getProductoId());
                    ir.setCodigo(ci.getProductoCodigo());
                    ir.setNombre(ci.getProductoNombre());
                    ir.setImagenUrl(ci.getProductoImagenUrl());
                    ir.setPrecioUnitario(ci.getPrecioUnitario());
                    ir.setCantidad(ci.getCantidad());
                    ir.setSubtotal(ci.getPrecioUnitario() * ci.getCantidad());
                    return ir;
                })
                .collect(Collectors.toList());

        res.setItems(items);
        int total = items.stream()
                .mapToInt(CarritoItemResponse::getSubtotal)
                .sum();
        res.setTotal(total);

        return res;
    }
}