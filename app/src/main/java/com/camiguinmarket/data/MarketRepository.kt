package com.camiguinmarket.data

/** Source of marketplace content. The demo uses an in-memory implementation. */
interface MarketRepository {
    fun stores(): List<Store>
    fun listings(): List<Listing>
    fun myStore(): Store
    fun profile(): ProfileInfo
    fun meetupSpot(municipality: String): String
}

class InMemoryMarketRepository : MarketRepository {
    override fun stores(): List<Store> = DemoData.stores()
    override fun listings(): List<Listing> = DemoData.listings()
    override fun myStore(): Store = DemoData.myStore()
    override fun profile(): ProfileInfo = DemoData.profile()
    override fun meetupSpot(municipality: String): String = DemoData.meetupSpot(municipality)
}
