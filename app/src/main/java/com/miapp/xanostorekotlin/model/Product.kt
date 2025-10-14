package com.miapp.xanostorekotlin.model

import com.google.gson.annotations.SerializedName

/**
 * Product
 * Modelo de datos que representa un producto.
 * Ajustado para soportar claves en español de Xano y campos opcionales.
 */
data class Product(
    // Identificador único del producto
    @SerializedName("id")
    val id: Int,

    // Nombre del producto: soporta "name" o "nombre"
    @SerializedName(value = "name", alternate = ["nombre"])
    val name: String,

    // Descripción: soporta "description" o "descripcion"
    @SerializedName(value = "description", alternate = ["descripcion"])
    val description: String?,

    // Precio: soporta "price" o "precio"
    @SerializedName(value = "price", alternate = ["precio"])
    val price: Int?,

    // Stock puede faltar: soporta "stock"
    @SerializedName(value = "stock", alternate = ["existencias"])
    val stock: Int?,

    // Marca puede faltar: soporta "brand" o "marca"
    @SerializedName(value = "brand", alternate = ["marca"])
    val brand: String?,

    // Categoría puede faltar: soporta "category" o "categoria"
    @SerializedName(value = "category", alternate = ["categoria"])
    val category: String?,

    // URL única de imagen (cuando el backend usa campo simple "foto"/"photo"/"image_url")
    @SerializedName(value = "photo", alternate = ["foto", "image_url"]) 
    val photo: String?,

    // Lista de imágenes: soporta "images" o "imagenes"
    @SerializedName(value = "images", alternate = ["imagenes"])
    val images: List<ProductImage>?
) : java.io.Serializable

/**
 * ProductImage
 * Modelo de datos para el objeto anidado dentro de la lista "images".
 * Representa una única imagen asociada a un producto.
 */
