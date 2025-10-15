package com.miapp.xanostorekotlin.ui.fragments // Paquete para los fragments de la app

import android.os.Bundle // Import para estado y ciclo de vida de fragment
import android.view.LayoutInflater // Import para inflar layouts
import android.view.View // Import básico de View
import android.view.ViewGroup // Import del contenedor padre
import androidx.appcompat.widget.SearchView // Import de la barra de búsqueda
import androidx.fragment.app.Fragment // Clase base Fragment
import androidx.lifecycle.lifecycleScope // Alcance de corrutinas atado al ciclo de vida
import androidx.recyclerview.widget.LinearLayoutManager // Layout manager lineal para RecyclerView
import androidx.recyclerview.widget.GridLayoutManager // Layout manager en cuadrícula para RecyclerView
import com.miapp.xanostorekotlin.api.RetrofitClient // Cliente centralizado de Retrofit
import com.miapp.xanostorekotlin.databinding.FragmentProductsBinding // ViewBinding del layout fragment_products.xml
import com.miapp.xanostorekotlin.model.Product // Modelo de producto
import com.miapp.xanostorekotlin.ui.adapter.ProductAdapter // Adaptador para el RecyclerView
import com.miapp.xanostorekotlin.ui.utils.GridSpacingItemDecoration
import kotlinx.coroutines.Dispatchers // Dispatcher para IO
import kotlinx.coroutines.launch // Lanzador de corrutinas
import kotlinx.coroutines.withContext // Cambio de contexto en corrutinas

class ProductsFragment : Fragment() {

    private var _binding: FragmentProductsBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: ProductAdapter
    private var allProducts: List<Product> = emptyList()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentProductsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupRecycler()
        setupSearch()
        setupFilters()
        loadProducts()
    }

    private fun setupRecycler() {
        adapter = ProductAdapter()
        binding.recyclerProducts.layoutManager = GridLayoutManager(requireContext(), 2)
        val spacingPx = (16 * resources.displayMetrics.density).toInt()
        binding.recyclerProducts.addItemDecoration(GridSpacingItemDecoration(2, spacingPx, true))
        binding.recyclerProducts.adapter = adapter
    }

    private fun setupSearch() {
        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                filter(query)
                return true
            }

            override fun onQueryTextChange(newText: String?): Boolean {
                filter(newText)
                return true
            }
        })
    }

    private fun setupFilters() {
        binding.btnApplyFilters.setOnClickListener {
            if (!validatePriceInputs()) return@setOnClickListener
            filter(binding.searchView.query?.toString())
        }
        binding.btnClearFilters.setOnClickListener {
            binding.etMinPrice.text?.clear()
            binding.etMaxPrice.text?.clear()
            binding.tilMinPrice.error = null
            binding.tilMaxPrice.error = null
            binding.searchView.setQuery("", false)
            filter("")
        }
        binding.btnOpenCart.setOnClickListener {
            val ctx = requireContext()
            val intent = android.content.Intent(ctx, com.miapp.xanostorekotlin.ui.CartActivity::class.java)
            startActivity(intent)
        }
    }

    private fun validatePriceInputs(): Boolean {
        val minStr = binding.etMinPrice.text?.toString()?.trim()
        val maxStr = binding.etMaxPrice.text?.toString()?.trim()
        val min = minStr?.toIntOrNull()
        val max = maxStr?.toIntOrNull()
        binding.tilMinPrice.error = null
        binding.tilMaxPrice.error = null
        if (!minStr.isNullOrEmpty() && min == null) {
            binding.tilMinPrice.error = "Número inválido"
            return false
        }
        if (!maxStr.isNullOrEmpty() && max == null) {
            binding.tilMaxPrice.error = "Número inválido"
            return false
        }
        if (min != null && max != null && min > max) {
            binding.tilMaxPrice.error = "Máx debe ser ≥ mín"
            return false
        }
        return true
    }

    private fun filter(query: String?) {
        val q = query?.trim()?.lowercase().orEmpty()
        val minPrice = binding.etMinPrice.text?.toString()?.trim()?.toIntOrNull()
        val maxPrice = binding.etMaxPrice.text?.toString()?.trim()?.toIntOrNull()
        var filtered = allProducts
        if (q.isNotBlank()) {
            filtered = filtered.filter { it.name.lowercase().contains(q) }
        }
        filtered = filtered.filter { p ->
            val price = p.price ?: 0
            val minOk = minPrice?.let { price >= it } ?: true
            val maxOk = maxPrice?.let { price <= it } ?: true
            minOk && maxOk
        }
        adapter.updateData(filtered)
    }

    private fun loadProducts() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val service = RetrofitClient.createProductService(requireContext())
                val products = withContext(Dispatchers.IO) { service.getProducts() }
                try {
                    products.take(10).forEach { p ->
                        android.util.Log.d("ProductsFragment", "Producto ${p.id} -> images=${p.images?.size ?: 0}, photo=${p.photo}")
                    }
                } catch (_: Exception) {}
                allProducts = products
                adapter.updateData(products)
            } catch (_: Exception) {
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}