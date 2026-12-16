package com.routemine.tracking.infrastructure

import com.routemine.contracts.v1.DeliveryStatusEvent
import com.routemine.tracking.application.DeliveryTimeline
import com.routemine.tracking.application.StatusEvent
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
import org.apache.kafka.clients.consumer.CloseOptions
import org.apache.kafka.clients.consumer.KafkaConsumer
import org.apache.kafka.common.serialization.ByteArrayDeserializer
import org.apache.kafka.common.serialization.StringDeserializer
import java.time.Duration
import java.time.Instant
import java.util.UUID

class KafkaTrackingConsumer(private val timeline: DeliveryTimeline, private val brokers: String, private val topic: String) :
    AutoCloseable {
    private val logger = System.getLogger(javaClass.name)
    private val scope = CoroutineScope(Job() + Dispatchers.IO)

    @Volatile
    private var activeConsumer: KafkaConsumer<String, ByteArray>? = null

    fun start() {
        scope.launch {
            while (isActive) {
                try {
                    val consumer = KafkaConsumer(config(), StringDeserializer(), ByteArrayDeserializer())
                    activeConsumer = consumer
                    try {
                        consumer.subscribe(listOf(topic))
                        while (isActive) {
                            val records = consumer.poll(Duration.ofMillis(500))
                            for (record in records) {
                                ensureActive()
                                val event = decode(record.value())
                                if (event != null) {
                                    timeline.record(event)
                                } else {
                                    logger.log(System.Logger.Level.WARNING, "Ignoring invalid tracking event at offset ${record.offset()}")
                                }
                            }
                            if (!records.isEmpty) consumer.commitSync(Duration.ofSeconds(2))
                        }
                    } finally {
                        activeConsumer = null
                        consumer.close(CloseOptions.timeout(Duration.ofSeconds(2)))
                    }
                } catch (exception: Exception) {
                    ensureActive()
                    // Rejoin from the last committed offsets. Events already in PostgreSQL are idempotent.
                    logger.log(System.Logger.Level.WARNING, "Tracking will retry after ${exception.javaClass.simpleName}")
                    delay(1_000)
                }
            }
        }
    }

    private fun decode(bytes: ByteArray): StatusEvent? = try {
        val event = DeliveryStatusEvent.parseFrom(bytes)
        require(event.hasOccurredAt())
        StatusEvent(
            event.eventId,
            UUID.fromString(event.deliveryId),
            if (event.hasFromStatus()) event.fromStatus else null,
            event.toStatus,
            Instant.ofEpochSecond(event.occurredAt.seconds, event.occurredAt.nanos.toLong()),
        )
    } catch (_: Exception) {
        null
    }

    private fun config(): Map<String, Any> = mapOf(
        "bootstrap.servers" to brokers,
        "group.id" to "routemine-tracking-v1",
        "auto.offset.reset" to "earliest",
        "enable.auto.commit" to false,
        "max.poll.records" to 50,
    )

    override fun close() {
        scope.cancel()
        activeConsumer?.wakeup()
        runBlocking { withTimeoutOrNull(8_000) { scope.coroutineContext[Job]?.join() } }
    }
}
