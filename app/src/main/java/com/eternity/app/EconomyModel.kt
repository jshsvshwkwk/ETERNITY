package com.eternity.app

/** Local, deliberately non-authoritative UI model. Replace with server responses later. */
internal data class EconomyState(val balance: Int = 0, val earned: Int = 0,
    val demoClaimed: Boolean = false, val owned: Set<String> = emptySet())
internal data class ShopItem(val id: String, val name: String, val description: String, val price: Int)
internal object EconomyModel {
    val milestones = listOf(50, 100, 200, 300, 400, 500, 600, 700, 800, 900, 1000)
    val items = listOf(
        ShopItem("badge", "Ледяной знак", "Значок профиля", 50),
        ShopItem("frame", "Северное сияние", "Рамка профиля", 150),
        ShopItem("title", "Хранитель зимы", "Особый титул", 300)
    )
    // One demo grant per local install. No clock dependency; never a real daily reward.
    fun claimDemo(s: EconomyState): EconomyState = if (s.demoClaimed) s else
        s.copy(balance = s.balance + 50, earned = s.earned + 50, demoClaimed = true)
    fun purchase(s: EconomyState, id: String): EconomyState {
        val item = items.firstOrNull { it.id == id } ?: return s
        if (id in s.owned || s.balance < item.price) return s
        return s.copy(balance = s.balance - item.price, owned = s.owned + id)
    }
}
