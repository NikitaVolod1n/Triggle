package com.example.server

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.websocket.WebSockets
import io.ktor.server.websocket.pingPeriod
import io.ktor.server.websocket.timeout
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory
import kotlin.time.Duration.Companion.seconds

fun main() {
    val logger = LoggerFactory.getLogger("TriggleServer")
    val port = System.getenv("PORT")?.toIntOrNull() ?: 8080
    val json = Json {
        ignoreUnknownKeys = true
        classDiscriminator = "type"
    }
    val roomManager = RoomManager(json)

    embeddedServer(Netty, port = port, host = "0.0.0.0") {
        install(WebSockets) {
            pingPeriod = 15.seconds
            timeout = 30.seconds
            maxFrameSize = Long.MAX_VALUE
            masking = false
        }

        routing {
            get("/health") {
                val clientIp = call.request.headers["X-Forwarded-For"] ?: call.request.local.remoteHost
                logger.info("HTTP GET /health from ip={}", clientIp)
                call.respondText("OK", status = HttpStatusCode.OK)
            }

            webSocket("/ws") {
                val clientIp = call.request.headers["X-Forwarded-For"] ?: call.request.local.remoteHost
                logger.info("WS_CONNECT session={} ip={}", this.hashCode(), clientIp)
                try {
                    for (frame in incoming) {
                        if (frame is Frame.Text) {
                            roomManager.handleMessage(this, frame.readText())
                        }
                    }
                } catch (e: Exception) {
                    logger.warn("WS_ERROR session={} ip={} error={}", this.hashCode(), clientIp, e.message)
                } finally {
                    val reason = closeReason.await()
                    logger.info("WS_DISCONNECT session={} ip={} reason={}", this.hashCode(), clientIp, reason)
                    roomManager.onDisconnect(this)
                }
            }
        }
    }.start(wait = true)
}
