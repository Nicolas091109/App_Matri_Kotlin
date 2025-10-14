package com.miapp.xanostorekotlin.model

import com.miapp.xanostorekotlin.model.ProductImage
import com.google.gson.annotations.SerializedName

data class CreateProductRequest(
    @SerializedName(value = "nombre", alternate = ["name"])
    val name: String,

    @SerializedName(value = "descripcion", alternate = ["description"])
    val description: String?,

    @SerializedName(value = "precio", alternate = ["price"])
    val price: Int?,

    @SerializedName(value = "imagenes", alternate = ["images"])
    val images: List<ProductImage>?,

    // URL única de imagen cuando el backend usa un campo simple (foto/photo/image_url)
    @SerializedName(value = "foto", alternate = ["photo", "image_url"])
    val photo: String?
)
