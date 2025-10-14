package com.miapp.xanostorekotlin.ui // Define el paquete al que pertenece esta clase.

import android.os.Build // Importa la clase Build para verificar la versión de Android del dispositivo.
import android.os.Bundle // Importa la clase Bundle, usada para pasar datos entre actividades.
import android.view.MenuItem // Importa la clase MenuItem para identificar los botones de la barra de acción.
import androidx.appcompat.app.AppCompatActivity // Importa la clase base para actividades que usan la barra de acción de compatibilidad.
import com.miapp.xanostorekotlin.databinding.ActivityProductDetailBinding // Importa la clase de ViewBinding generada para nuestro layout.
import com.miapp.xanostorekotlin.model.Product // Importa nuestro modelo de datos 'Product'.
import com.miapp.xanostorekotlin.ui.adapter.ImageSliderAdapter // Importa el adaptador que creamos para el carrusel de imágenes.
import com.miapp.xanostorekotlin.api.ApiConfig
import com.miapp.xanostorekotlin.ui.CartManager
import com.google.android.material.snackbar.Snackbar
import java.net.URL

/**
 * ProductDetailActivity
 * Esta actividad muestra los detalles completos de un solo producto,
 * incluyendo un carrusel de imágenes y un botón para volver atrás.
 */
class ProductDetailActivity : AppCompatActivity() { // La clase hereda de AppCompatActivity.

    // Declara una variable para el ViewBinding que se inicializará más tarde (lateinit).
    private lateinit var binding: ActivityProductDetailBinding

    // Este métodoo se llama cuando la actividad se crea por primera vez.
    override fun onCreate(savedInstanceState: Bundle?) {
        // Llama al métodoo onCreate de la clase padre.
        super.onCreate(savedInstanceState)
        // Infla el layout usando ViewBinding y asigna la referencia a nuestra variable 'binding'.
        binding = ActivityProductDetailBinding.inflate(layoutInflater)
        // Establece la vista de contenido de la actividad a la vista raíz de nuestro layout inflado.
        setContentView(binding.root)

        // --- HABILITAR EL BOTÓN DE "VOLVER ATRÁS" ---
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // --- RECUPERAR EL PRODUCTO DEL INTENT ---
        val product = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra("PRODUCT_EXTRA", Product::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("PRODUCT_EXTRA") as? Product
        }

        // Si recuperamos correctamente el producto, configuramos la UI y el botón de carrito.
        product?.let {
            setupUI(it)
            binding.btnAddToCart.setOnClickListener { _ ->
                CartManager.add(it)
                Snackbar.make(binding.root, "Añadido al carrito", Snackbar.LENGTH_SHORT).show()
            }
        }
    }

    // Maneja el evento del botón de "volver atrás" en la barra de acción.
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> { // ID del botón "home" (flecha atrás)
                finish() // Cierra la actividad y vuelve a la anterior.
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    // Este métodoo configura todos los elementos de la interfaz de usuario con los datos del producto.
    private fun setupUI(product: Product) {
        // --- TÍTULO DE LA ACTIVIDAD ---
        title = product.name

        // --- CONFIGURAR LOS TEXTOS ---
        binding.tvProductName.text = "Nombre: ${product.name}"
        binding.tvProductPrice.text = product.price?.let { "Precio: $it" } ?: "Precio no disponible"
        binding.tvProductDescription.text = "Descripción: ${product.description ?: "Sin descripción."}"
        binding.tvProductStock.text = "Stock: ${product.stock ?: "No especificado"}"

        // --- CONFIGURAR EL CARRUSEL DE IMÁGENES ---
        val imageUrls = mutableListOf<String>()
        // 1) Si hay lista images, rellenar usando url o fallback por path
        product.images?.let { imageList ->
            val base = URL(ApiConfig.storeBaseUrl)
            imageList.forEach { img ->
                val url = img.url ?: "${base.protocol}://${base.host}${img.path}"
                imageUrls.add(url)
            }
        }
        // 2) Si no hay lista, usar el campo único photo/foto
        if (imageUrls.isEmpty()) {
            product.photo?.let { imageUrls.add(it) }
        }
        if (imageUrls.isNotEmpty()) {
            val adapter = ImageSliderAdapter(imageUrls)
            binding.imageViewPager.adapter = adapter
        }
    }
}
