package com.routemine.deliveries.infrastructure

import com.google.protobuf.Timestamp
import com.routemine.contracts.v1.DeliveryStatusEvent
import jakarta.annotation.PreDestroy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.apache.kafka.clients.producer.KafkaProducer
import org.apache.kafka.clients.producer.ProducerRecord
import org.apache.kafka.common.serialization.ByteArraySerializer
import org.apache.kafka.common.serialization.StringSerializer
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component
import java.time.Duration
import java.util.concurrent.TimeUnit

@Component
@ConditionalOnProperty(prefix = "routemine.events", name = ["enabled"], matchIfMissing = true)
class DeliveryOutbox(
    private val jdbc: JdbcTemplate,
    @Value("\${routemine.events.bootstrap-servers}") private val brokers: String,
    @Value("\${routemine.events.topic}") private val topic: String,
) : ApplicationRunner,
    AutoCloseable {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val scope = CoroutineScope(Job() + Dispatchers.IO)

    override fun run(args: ApplicationArguments) {
        scope.launch {
            while (isActive) {
                try {
                    val producer = KafkaProducer(producerConfig(), StringSerializer(), ByteArraySerializer())
                    try {
                        while (isActive) {
                            val events = pendingEvents()
                            for (event in events) {
                                ensureActive()
                                producer.send(ProducerRecord(topic, event.deliveryId, event.toByteArray())).get(4, TimeUnit.SECONDS)
                                jdbc.update("UPDATE delivery_events SET published_at = now() WHERE id = ?", event.eventId)
                            }
                            if (events.isEmpty()) delay(250)
                        }
                    } finally {
                        producer.close(Duration.ofSeconds(2))
                    }
                } catch (exception: Exception) {
                    ensureActive()
                    logger.warn("Delivery events remain in outbox, will retry: {}", exception.javaClass.simpleName)
                    delay(1_000)
                }
            }
        }
    }

    private fun pendingEvents(): List<DeliveryStatusEvent> = jdbc.query(
        """
        SELECT id, delivery_id, from_status, to_status, occurred_at
        FROM delivery_events WHERE published_at IS NULL ORDER BY id LIMIT 50
        """.trimIndent(),
    ) { row, _ ->
        val at = row.getTimestamp("occurred_at").toInstant()
        DeliveryStatusEvent.newBuilder()
            .setEventId(row.getLong("id"))
            .setDeliveryId(row.getString("delivery_id"))
            .setToStatus(row.getString("to_status"))
            .setOccurredAt(Timestamp.newBuilder().setSeconds(at.epochSecond).setNanos(at.nano))
            .apply { row.getString("from_status")?.let { fromStatus = it } }
            .build()
    }

    private fun producerConfig(): Map<String, Any> = mapOf(
        "bootstrap.servers" to brokers,
        "acks" to "all",
        "enable.idempotence" to true,
        "max.block.ms" to 2_000,
        "request.timeout.ms" to 2_000,
        "delivery.timeout.ms" to 5_000,
    )

    @PreDestroy
    override fun close() {
        scope.cancel()
        runBlocking { withTimeoutOrNull(8_000) { scope.coroutineContext[Job]?.join() } }
    }
}
