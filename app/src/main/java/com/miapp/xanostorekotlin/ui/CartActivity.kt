package com.miapp.xanostorekotlin.ui

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import coil.load
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.text.NumberFormat
import java.util.Locale
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.miapp.xanostorekotlin.databinding.ActivityCartBinding
import com.miapp.xanostorekotlin.databinding.ItemCartBinding
import com.miapp.xanostorekotlin.model.Product

// Actividad de carrito con persistencia y cantidades
class CartActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCartBinding
    private lateinit var adapter: CartAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCartBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Asegurar que CartManager esté inicializado
        CartManager.init(applicationContext)

        adapter = CartAdapter(CartManager.items.toMutableList())
        binding.recyclerCart.layoutManager = LinearLayoutManager(this)
        binding.recyclerCart.adapter = adapter

        updateTotal()
        refreshEmptyState()
        binding.btnClearCart.setOnClickListener {
            MaterialAlertDialogBuilder(this)
                .setTitle("Vaciar carrito")
                .setMessage("¿Seguro que deseas vaciar el carrito?")
                .setPositiveButton("Vaciar") { _, _ ->
                    CartManager.clear()
                    adapter.updateData(emptyList())
                    updateTotal()
                    refreshEmptyState()
                }
                .setNegativeButton("Cancelar", null)
                .show()
        }
        binding.btnCheckout.setOnClickListener {
            android.widget.Toast.makeText(this, "Checkout no implementado", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateTotal() {
        val total = CartManager.total()
        val formatted = try { NumberFormat.getCurrencyInstance(Locale("es","MX")).format(total) } catch (_: Exception) { total.toString() }
        binding.tvTotal.text = "Total: $formatted"
        binding.btnCheckout.isEnabled = total > 0
    }

    private fun refreshEmptyState() {
        val isEmpty = CartManager.items.isEmpty()
        binding.tvEmpty.visibility = if (isEmpty) android.view.View.VISIBLE else android.view.View.GONE
        binding.recyclerCart.visibility = if (isEmpty) android.view.View.GONE else android.view.View.VISIBLE
    }

    // Adaptador para mostrar items del carrito con cantidad
    class CartAdapter(private var items: MutableList<CartItem>) : androidx.recyclerview.widget.RecyclerView.Adapter<CartAdapter.VH>() {
        inner class VH(val binding: ItemCartBinding) : androidx.recyclerview.widget.RecyclerView.ViewHolder(binding.root)
        override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): VH {
            val binding = ItemCartBinding.inflate(android.view.LayoutInflater.from(parent.context), parent, false)
            return VH(binding)
        }
        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            val p = item.product
            holder.binding.tvTitle.text = p.name
            val unitPrice = p.price ?: 0
            val nf = try { NumberFormat.getCurrencyInstance(Locale("es","MX")) } catch (_: Exception) { null }
            holder.binding.tvPrice.text = nf?.format(unitPrice) ?: unitPrice.toString()
            val subtotal = unitPrice * item.quantity
            holder.binding.tvSubtotal.text = "Subtotal: ${nf?.format(subtotal) ?: subtotal.toString()}"
            holder.binding.tvQuantity.text = item.quantity.toString()

            // Miniatura
            val firstUrl = p.images?.firstOrNull()?.let { img ->
                val raw = img.url ?: img.path
                if (raw.startsWith("http")) raw else {
                    val base = java.net.URL(com.miapp.xanostorekotlin.api.ApiConfig.storeBaseUrl)
                    val normalized = if (raw.startsWith("/")) raw else "/$raw"
                    "${base.protocol}://${base.host}$normalized"
                }
            } ?: run {
                val raw = p.photo
                if (raw != null && !raw.startsWith("http")) {
                    val base = java.net.URL(com.miapp.xanostorekotlin.api.ApiConfig.storeBaseUrl)
                    val normalized = if (raw.startsWith("/")) raw else "/$raw"
                    "${base.protocol}://${base.host}$normalized"
                } else raw
            }
            if (firstUrl != null) {
                holder.binding.imgThumb.load(firstUrl) {
                    placeholder(com.miapp.xanostorekotlin.R.drawable.ic_image_placeholder)
                    error(com.miapp.xanostorekotlin.R.drawable.ic_image_placeholder)
                }
            } else {
                holder.binding.imgThumb.setImageResource(com.miapp.xanostorekotlin.R.drawable.ic_image_placeholder)
            }

            holder.binding.btnRemove.setOnClickListener {
                CartManager.remove(p)
                items.removeAt(position)
                notifyDataSetChanged()
                (holder.itemView.context as? CartActivity)?.apply {
                    updateTotal()
                    refreshEmptyState()
                }
            }
            holder.binding.btnPlus.setOnClickListener {
                CartManager.increment(p)
                items[position] = items[position].copy(quantity = items[position].quantity + 1)
                notifyItemChanged(position)
                (holder.itemView.context as? CartActivity)?.updateTotal()
            }
            holder.binding.btnMinus.setOnClickListener {
                CartManager.decrement(p)
                // Actualizar lista local según nuevo estado
                val newQty = items[position].quantity - 1
                if (newQty <= 0) {
                    items.removeAt(position)
                    notifyDataSetChanged()
                } else {
                    items[position] = items[position].copy(quantity = newQty)
                    notifyItemChanged(position)
                }
                (holder.itemView.context as? CartActivity)?.apply {
                    updateTotal()
                    refreshEmptyState()
                }
            }
        }
        override fun getItemCount(): Int = items.size
        fun updateData(newItems: List<CartItem>) { items = newItems.toMutableList(); notifyDataSetChanged() }
    }
}

// Data class para el carrito con cantidades
data class CartItem(val product: Product, val quantity: Int)

// Gestor de carrito con persistencia en SharedPreferences
object CartManager {
    private const val PREFS_NAME = "cart_prefs"
    private const val KEY_ITEMS = "items"

    private lateinit var prefs: SharedPreferences
    private val gson = Gson()

    private val _items: MutableList<CartItem> = mutableListOf()
    val items: List<CartItem> get() = _items

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        load()
    }

    private fun load() {
        val json = prefs.getString(KEY_ITEMS, null) ?: return
        try {
            val type = object : TypeToken<List<CartItem>>() {}.type
            val loaded: List<CartItem>? = gson.fromJson(json, type)
            _items.clear()
            if (loaded != null) _items.addAll(loaded)
        } catch (_: Exception) {
            _items.clear()
        }
    }

    private fun persist() {
        val json = gson.toJson(_items)
        prefs.edit().putString(KEY_ITEMS, json).apply()
    }

    fun add(product: Product) {
        val idx = _items.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            val item = _items[idx]
            _items[idx] = item.copy(quantity = item.quantity + 1)
        } else {
            _items.add(CartItem(product, 1))
        }
        persist()
    }

    fun increment(product: Product) { add(product) }

    fun decrement(product: Product) {
        val idx = _items.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            val item = _items[idx]
            val newQty = item.quantity - 1
            if (newQty <= 0) {
                _items.removeAt(idx)
            } else {
                _items[idx] = item.copy(quantity = newQty)
            }
            persist()
        }
    }

    fun remove(product: Product) {
        val idx = _items.indexOfFirst { it.product.id == product.id }
        if (idx >= 0) {
            _items.removeAt(idx)
            persist()
        }
    }

    fun clear() {
        _items.clear()
        persist()
    }

    fun total(): Int = _items.sumOf { (it.product.price ?: 0) * it.quantity }
}