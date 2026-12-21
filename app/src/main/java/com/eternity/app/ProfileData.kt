package com.eternity.app

data class ProfileUiData(
    val username: String = "XXX",
    val hwid: String = "XXX",
    val keyIssued: String = "XXX",
    val snowflakes: String = "XXX",
    val level: String = "XXX",
    val leaderboardPosition: String = "XXX",
    val subscriptionStatus: String = "XXX",
    val subscriptionDaysLeft: String = "XXX",
    val activeTraders: String = "X",
    val history: List<SubscriptionRecord> = List(2) { SubscriptionRecord() }
)

data class SubscriptionRecord(val period: String = "XXX", val price: String = "XXX", val status: String = "XXX")

/** Replace DemoProfileRepository with a server-backed one later. */
interface ProfileRepository {
    fun profile(): ProfileUiData
}

class DemoProfileRepository : ProfileRepository {
    override fun profile() = ProfileUiData()
}
