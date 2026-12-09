package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PacooRepository(private val dao: PacooDao) {
    val shopsFlow: Flow<List<ShopEntity>> = dao.observeShops()
    val productsFlow: Flow<List<ProductEntity>> = dao.observeProducts()
    val loggedShopIdFlow: Flow<String?> = dao.observeSession().map { it?.loggedShopId }

    suspend fun ensureSeeded() {
        if (dao.getShopsOnce().isEmpty()) {
            dao.insertShops(SeedData.createInitialShops())
            dao.insertProducts(SeedData.createInitialBaitProducts())
        }
    }

    suspend fun resetDemoData() {
        dao.clearProducts()
        dao.clearShops()
        dao.saveSession(SessionEntity(loggedShopId = null))
        dao.insertShops(SeedData.createInitialShops())
        dao.insertProducts(SeedData.createInitialBaitProducts())
    }

    suspend fun setLoggedShopId(shopId: String?) {
        dao.saveSession(SessionEntity(loggedShopId = shopId))
    }

    suspend fun updateShop(shop: ShopEntity) {
        dao.upsertShop(shop)
    }

    suspend fun upsertProduct(product: ProductEntity) {
        dao.upsertProduct(product)
    }

    suspend fun insertProducts(products: List<ProductEntity>) {
        dao.insertProducts(products)
    }

    suspend fun deleteProduct(productId: String) {
        dao.deleteProductById(productId)
    }

    suspend fun countProductsForShop(shopId: String): Int = dao.countProductsForShop(shopId)

    suspend fun expireElapsedOffers(nowMs: Long = System.currentTimeMillis()): List<String> {
        val expired = dao.getExpiredActiveOffers(nowMs)
        if (expired.isEmpty()) return emptyList()
        val updated = expired.map { p ->
            p.copy(
                isOfferActive = false,
                offerPrice = null,
                offerExpiresAt = null,
                offerStatus = "expired"
            )
        }
        dao.insertProducts(updated)
        return expired.map { it.name }
    }
}
