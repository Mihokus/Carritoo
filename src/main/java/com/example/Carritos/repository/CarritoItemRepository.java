package com.example.Carritos.repository;
import com.example.Carritos.entity.Carrito;
import com.example.Carritos.entity.CarritoItem;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CarritoItemRepository extends JpaRepository<CarritoItem, Long> {

    Optional<CarritoItem> findByCarritoAndProductoId(Carrito carrito, Long productoId);
}