package me.rerere.rikkahub.data.remote

import me.rerere.rikkahub.data.model.Sponsor
import okhttp3.OkHttpClient

interface SponsorAPI {
    suspend fun getSponsors(): List<Sponsor>

    companion object {
        fun create(httpClient: OkHttpClient): SponsorAPI = object : SponsorAPI {
            override suspend fun getSponsors(): List<Sponsor> = emptyList()
        }
    }
}
