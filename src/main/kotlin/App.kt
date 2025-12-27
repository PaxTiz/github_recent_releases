import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.toList
import kotlinx.datetime.format
import kotlinx.datetime.format.DateTimeComponents
import kotlinx.datetime.format.char
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.nio.file.Paths
import kotlin.io.path.readText
import kotlin.time.Instant

@Serializable
data class Repo(
    @SerialName("id") val id: Int,
    @SerialName("node_id") val nodeId: String,
    @SerialName("name") val name: String,
    @SerialName("full_name") val fullName: String
)

@Serializable
data class Release(
    @SerialName("html_url") val url: String,
    @SerialName("name") val name: String,
    @SerialName("published_at") val publishedAt: Instant,
)

data class LatestRelease(
    val repo: String,
    val version: String,
    val publishedAt: Instant,
    val url: String,
)

val dateFormat = DateTimeComponents.Format {
    day()
    char('/')
    monthNumber()
    char('/')
    year()
}

fun getAccessToken(): String {
    val directory = System.getProperty("user.home")
    val file = Paths.get(directory, ".rrs_token")

    return file.readText().trim()
}

suspend fun getRepos(client: HttpClient): List<Repo> {
    return client.get("https://api.github.com/user/starred?per_page=100").body()
}

suspend fun getLatestRelease(client: HttpClient, repo: String): Release? {
    val release = client.get("https://api.github.com/repos/$repo/releases/latest")
    if (release.status == HttpStatusCode.NotFound) {
        return null
    }

    return release.body()
}

suspend fun main() {
    val accessToken = getAccessToken()

    val client = HttpClient(CIO) {
        install(DefaultRequest)

        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }

        defaultRequest {
            header("X-GitHub-Api-Version", "2022-11-28")
            header(HttpHeaders.Accept, "application/vnd.github+json")
            header(HttpHeaders.UserAgent, "App-Recent-Releases-Stars")
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
    }

    val repos = getRepos(client)
    val releases = repos.map {
        flow {
            val release = getLatestRelease(client, it.fullName)
            if (release != null) {
                emit(LatestRelease(
                    repo = it.name,
                    version = release.name,
                    publishedAt = release.publishedAt,
                    url = release.url,
                ))
            }
        }
    }.merge().toList().sortedByDescending { it.publishedAt }

    println("${repos.size} starred repositories")
    println("----------------------------------")

    val builder = StringBuilder()
    for (release in releases) {
        val format = String.format(
            "%s\n    - Version : %s\n    - Date : %s\n    - %s\n",
            release.repo,
            release.version,
            release.publishedAt.format(dateFormat),
            release.url,
        )

        builder.append(format)
        builder.append("\n")
    }

    println(builder)

    client.close()
}
