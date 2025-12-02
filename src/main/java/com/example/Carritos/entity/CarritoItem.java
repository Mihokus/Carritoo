package com.example.Carritos.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "carrito_items")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CarritoItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "carrito_id")
    private Carrito carrito;

    @Column(name = "producto_id", nullable = false)
    private Long productoId;

    @Column(name = "producto_codigo", length = 20)
    private String productoCodigo;

    @Column(name = "producto_nombre", length = 150)
    private String productoNombre;

    @Column(name = "producto_imagen_url", length = 500)
    private String productoImagenUrl;

    @Column(nullable = false)
    private Integer cantidad;


    @Column(name = "precio_unitario", nullable = false)
    private Integer precioUnitario;
}
