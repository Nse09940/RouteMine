package com.routemine.tracking

import com.routemine.tracking.api.TrackingGrpcApi
import com.routemine.tracking.application.DeliveryTimeline
import com.routemine.tracking.infrastructure.KafkaTrackingConsumer
import com.routemine.tracking.infrastructure.PostgresTimeline
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder
import org.flywaydb.core.Flyway
import java.util.concurrent.TimeUnit

fun main() {
    val env = System.getenv()
    val database = HikariDataSource(
        HikariConfig().apply {
            jdbcUrl = env["DB_URL"] ?: "jdbc:postgresql://localhost:5432/tracking"
            username = env["DB_USER"] ?: "tracking"
            password = env.getValue("DB_PASSWORD")
            maximumPoolSize = 5
            connectionTimeout = 1_500
        },
    )
    Flyway.configure().dataSource(database).load().migrate()
    val timeline = DeliveryTimeline(PostgresTimeline(database))
    val consumer = KafkaTrackingConsumer(
        timeline,
        env["KAFKA_BOOTSTRAP_SERVERS"] ?: "localhost:9092",
        env["DELIVERY_EVENTS_TOPIC"] ?: "routemine.delivery-status.v1",
    )
    val server = NettyServerBuilder.forPort(env["GRPC_PORT"]?.toInt() ?: 9091)
        .addService(TrackingGrpcApi(timeline)).build().start()
    Runtime.getRuntime().addShutdownHook(
        Thread {
            server.shutdown()
            consumer.close()
            if (!server.awaitTermination(5, TimeUnit.SECONDS)) server.shutdownNow()
            database.close()
        },
    )
    consumer.start()
    server.awaitTermination()
}
