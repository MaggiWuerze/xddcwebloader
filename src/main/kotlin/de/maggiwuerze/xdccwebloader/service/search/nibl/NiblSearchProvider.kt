package de.maggiwuerze.xdccwebloader.service.search.nibl

import de.maggiwuerze.xdccwebloader.model.search.SearchResult
import de.maggiwuerze.xdccwebloader.model.search.SearchResultItem
import de.maggiwuerze.xdccwebloader.service.search.base.SearchClient
import de.maggiwuerze.xdccwebloader.service.search.base.SearchEngineTO
import de.maggiwuerze.xdccwebloader.service.search.base.SearchProvider
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Component
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

@Component
class NiblSearchProvider(override val searchClient: SearchClient) : SearchProvider {
    override val name = "NIBL"

    override fun search(searchTerm: String, pageable: Pageable): SearchResult {
        val query = searchTerm.trim()
        if (query.length < 3) return SearchResult()

        val size = pageable.pageSize
        val base = "https://nibl.co.uk/api/search/page?query=%s&fuzzy=0&sort=name&direction=asc&size=$size"
        var response = searchClient.search(base, query)
        for (page in 0 until pageable.pageNumber) {
            val cursor = response.path("meta").path("next").asText("")
            if (cursor.isEmpty()) return SearchResult(response.path("meta").path("total").asInt())
            val encoded = URLEncoder.encode(cursor, StandardCharsets.UTF_8)
            response = searchClient.search("$base&cursor=${encoded.replace("%", "%%")}", query)
        }

        val rows = response.path("data").map { pack ->
            SearchResultItem(
                fileRefId = "#${pack.get("number").asInt()}",
                fileName = pack.get("name").asText(),
                fileSize = pack.get("size").asText(),
                server = "Rizon",
                serverUrl = "irc.rizon.net",
                channel = "#nibl",
                bot = pack.get("bot_name").asText()
            )
        }
        return SearchResult(response.path("meta").path("total").asInt(), rows)
    }

    override fun toTO() = SearchEngineTO(name)
}
