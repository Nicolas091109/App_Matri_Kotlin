package com.miapp.xanostorekotlin.ui.adapter // Paquete del adaptador de RecyclerView

import android.content.Intent
import android.view.LayoutInflater // Import para inflar layouts
import android.view.ViewGroup // Import del contenedor padre en RecyclerView
import androidx.recyclerview.widget.RecyclerView // Import de la clase base RecyclerView
import com.miapp.xanostorekotlin.model.Product // Import del modelo Product (que ahora tiene la lista de imágenes)
import com.miapp.xanostorekotlin.databinding.ItemProductBinding // Import del ViewBinding del item_product.xml
import com.miapp.xanostorekotlin.ui.ProductDetailActivity
import com.miapp.xanostorekotlin.R
import com.miapp.xanostorekotlin.api.ApiConfig
import com.google.android.material.tabs.TabLayoutMediator
import java.net.URL
import java.text.NumberFormat
import java.util.Locale

/**
 * ProductAdapter
 * Adaptador para mostrar productos en un RecyclerView.
 * ACTUALIZADO para usar la nueva estructura del modelo de datos de Product.
 */
class ProductAdapter(private var items: List<Product> = emptyList()) : // Adaptador que recibe lista de productos
    RecyclerView.Adapter<ProductAdapter.VH>() { // Especificamos el ViewHolder interno

    // ViewHolder interno que contiene una referencia al ViewBinding de un item.
    class VH(val binding: ItemProductBinding) : RecyclerView.ViewHolder(binding.root)

    // Este métodoo se llama cuando el RecyclerView necesita crear un nuevo ViewHolder.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        // Obtenemos el 'inflater' del contexto del ViewGroup padre.
        val inflater = LayoutInflater.from(parent.context)
        // Inflamos el layout de nuestro item (item_product.xml) usando ViewBinding.
        val binding = ItemProductBinding.inflate(inflater, parent, false)
        // Creamos y devolvemos una nueva instancia de nuestro ViewHolder.
        return VH(binding)
    }

    // Este métodoo es llamado por el RecyclerView para mostrar los datos en la posición especificada.
    override fun onBindViewHolder(holder: VH, position: Int) {
        // 1. OBTENER EL DATO
        val product = items[position]

        // 2. MANEJO DE LAS IMÁGENES PARA CARRUSEL (urls normalizadas y fallback a placeholder)
        val imageItems = mutableListOf<Any>()
        product.images?.forEach { first ->
            val raw = first.url ?: first.path
            raw?.let {
                val url = if (it.startsWith("http")) it else {
                    val base = URL(ApiConfig.storeBaseUrl)
                    val portPart = if (base.port != -1) ":${base.port}" else ""
                    val normalized = if (it.startsWith("/")) it else "/$it"
                    "${base.protocol}://${base.host}$portPart$normalized"
                }
                imageItems.add(url)
            }
        }
        if (imageItems.isEmpty()) {
            val raw = product.photo
            raw?.let {
                val url = if (it.startsWith("http")) it else {
                    val base = URL(ApiConfig.storeBaseUrl)
                    val portPart = if (base.port != -1) ":${base.port}" else ""
                    val normalized = if (it.startsWith("/")) it else "/$it"
                    "${base.protocol}://${base.host}$portPart$normalized"
                }
                imageItems.add(url)
            }
        }
        if (imageItems.isEmpty()) {
            imageItems.add(R.drawable.ic_image_placeholder)
        }
        android.util.Log.d("ProductAdapter", "Cargando ${imageItems.size} imagen(es) en carrusel para ${product.name}")
        holder.binding.imagePager.adapter = com.miapp.xanostorekotlin.ui.adapter.ImageSliderAdapter(imageItems)
        // Forzar que el carrusel empiece en la primera imagen
        try { holder.binding.imagePager.setCurrentItem(0, false) } catch (_: Throwable) {}
        holder.binding.imagePager.isUserInputEnabled = imageItems.size > 1
        // Vincular indicadores de página si hay más de una imagen
        holder.binding.tabIndicator.apply {
            visibility = if (imageItems.size > 1) android.view.View.VISIBLE else android.view.View.GONE
        }
        if (imageItems.size > 1) {
            // Desacoplar mediadores previos a evitar duplicados al reciclar
            try { holder.binding.tabIndicator.removeAllTabs() } catch (_: Throwable) {}
            TabLayoutMediator(holder.binding.tabIndicator, holder.binding.imagePager) { _, _ ->
                // No necesitamos configurar texto de pestañas, solo los puntos
            }.attach()
        }

        // MANEJO DEL CLIC
        holder.itemView.setOnClickListener {
            val context = holder.itemView.context
            val intent = android.content.Intent(context, com.miapp.xanostorekotlin.ui.ProductDetailActivity::class.java)
            intent.putExtra("PRODUCT_EXTRA", product)
            context.startActivity(intent)
        }

        // Botón Agregar al carrito (si existe en el layout)
        try {
            val btn = holder.binding.btnAddToCart
            btn?.setOnClickListener {
                com.miapp.xanostorekotlin.ui.CartManager.add(product)
                android.widget.Toast.makeText(holder.itemView.context, "Añadido al carrito", android.widget.Toast.LENGTH_SHORT).show()
            }
        } catch (_: Throwable) {}

        // 3. ASIGNACIÓN DE TEXTOS
        holder.binding.tvTitle.text = product.name
        holder.binding.tvDescription.text = product.description ?: ""
        val priceText = product.price?.let {
            try {
                NumberFormat.getCurrencyInstance(Locale("es", "MX")).format(it)
            } catch (_: Exception) {
                it.toString()
            }
        } ?: ""
        holder.binding.tvPrice.text = priceText
    }

    // Devuelve el número total de items en la lista de datos.
    override fun getItemCount(): Int = items.size

    // Métodoo público para actualizar la lista de productos del adaptador desde fuera (ej. desde la Activity/Fragment).
    fun updateData(newItems: List<Product>) {
        items = newItems
        notifyDataSetChanged()
    }
}
