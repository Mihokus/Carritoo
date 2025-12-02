package com.example.Carritos.repository;
import com.example.Carritos.entity.Carrito;
import com.example.Carritos.entity.EstadoCarrito;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CarritoRepository extends JpaRepository<Carrito, Long> {

    Optional<Carrito> findByUsuarioEmailAndEstado(String usuarioEmail, EstadoCarrito estado);

    List<Carrito> findAllByUsuarioEmailAndEstado(String usuarioEmail, EstadoCarrito estado);
}