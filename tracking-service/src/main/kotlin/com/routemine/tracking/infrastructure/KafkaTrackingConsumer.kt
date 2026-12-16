package com.routemine.tracking.infrastructure

import com.google.protobuf.InvalidProtocolBufferException
import com.google.protobuf.util.Timestamps
import com.routemine.contracts.v1.DeliveryStatusEvent
import com.routemine.tracking.application.DeliveryTimeline
import com.routemine.tracking.application.StatusEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.job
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
    private val scope = CoroutineScope(Dispatchers.IO)

    fun start() {
        scope.launch {
            while (isActive) {
                try {
                    consume()
                } catch (exception: Exception) {
                    ensureActive()
                    // Rejoin from the last committed offsets. Events already in PostgreSQL are idempotent.
                    logger.log(System.Logger.Level.WARNING, "Tracking will retry after ${exception.javaClass.simpleName}")
                    delay(1_000)
                }
            }
        }
    }

    private fun CoroutineScope.consume() {
        val consumer = KafkaConsumer(config(), StringDeserializer(), ByteArrayDeserializer())
        try {
            consumer.subscribe(listOf(topic))
            while (isActive) {
                val records = consumer.poll(Duration.ofMillis(500))
                for (record in records) {
                    ensureActive()
                    val event = record.value()?.let(::decode)
                    if (event == null) {
                        logger.log(System.Logger.Level.WARNING, "Ignoring invalid tracking event at offset ${record.offset()}")
                    } else {
                        timeline.record(event)
                    }
                }
                if (!records.isEmpty) consumer.commitSync(Duration.ofSeconds(2))
            }
        } finally {
            consumer.close(CloseOptions.timeout(Duration.ofSeconds(2)))
        }
    }

    private fun decode(bytes: ByteArray): StatusEvent? = try {
        val event = DeliveryStatusEvent.parseFrom(bytes)
        require(event.hasOccurredAt())
        val occurredAt = Timestamps.checkValid(event.occurredAt)
        StatusEvent(
            event.eventId,
            UUID.fromString(event.deliveryId),
            if (event.hasFromStatus()) event.fromStatus else null,
            event.toStatus,
            Instant.ofEpochSecond(occurredAt.seconds, occurredAt.nanos.toLong()),
        )
    } catch (_: InvalidProtocolBufferException) {
        null
    } catch (_: IllegalArgumentException) {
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
        val stopped = runBlocking { withTimeoutOrNull(8_000) { scope.coroutineContext.job.join() } != null }
        if (!stopped) logger.log(System.Logger.Level.WARNING, "Timed out stopping the tracking consumer")
    }
}
