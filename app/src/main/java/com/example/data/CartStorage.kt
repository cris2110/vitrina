package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persiste el carrito del comprador localmente en el dispositivo sin exigir cuenta.
 */
class CartStorage(context: Context, private val storeKey: String) {
    private val prefs = context.applicationContext.getSharedPreferences("vitrina_cart_prefs", Context.MODE_PRIVATE)
    private val prefKey = "cart_$storeKey"

    fun loadCart(): List<CartItem> {
        val raw = prefs.getString(prefKey, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        CartItem(
                            productId = obj.optString("productId"),
                            name = obj.optString("name"),
                            variant = obj.optString("variant"),
                            unitPrice = obj.optDouble("unitPrice", 0.0),
                            quantity = obj.optInt("quantity", 1).coerceAtLeast(1),
                            photoRef = obj.optString("photoRef").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveCart(items: List<CartItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("productId", item.productId)
                    put("name", item.name)
                    put("variant", item.variant)
                    put("unitPrice", item.unitPrice)
                    put("quantity", item.quantity)
                    put("photoRef", item.photoRef ?: "")
                }
            )
        }
        prefs.edit().putString(prefKey, array.toString()).apply()
    }

    fun clear() {
        prefs.edit().remove(prefKey).apply()
    }
}
