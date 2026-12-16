package com.routemine.common.grpc

import com.routemine.common.error.ApplicationException
import com.routemine.common.error.FailureKind
import com.routemine.contracts.v1.RoutingGrpc
import com.routemine.contracts.v1.TrackingGrpc
import io.grpc.ManagedChannel
import io.grpc.Status
import io.grpc.StatusRuntimeException
import io.grpc.netty.shaded.io.grpc.netty.NettyChannelBuilder
import jakarta.annotation.PreDestroy
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.util.concurrent.TimeUnit

@Component
class GrpcClients(
    @Value("\${routemine.grpc.routing-address}") routingAddress: String,
    @Value("\${routemine.grpc.tracking-address}") trackingAddress: String,
    @Value("\${routemine.grpc.timeout-ms}") private val timeoutMs: Long,
) : AutoCloseable {
    private val routingChannel = channel(routingAddress)
    private val trackingChannel = channel(trackingAddress)

    fun routing(): RoutingGrpc.RoutingBlockingStub =
        RoutingGrpc.newBlockingStub(routingChannel).withDeadlineAfter(timeoutMs, TimeUnit.MILLISECONDS)

    fun tracking(): TrackingGrpc.TrackingBlockingStub =
        TrackingGrpc.newBlockingStub(trackingChannel).withDeadlineAfter(timeoutMs, TimeUnit.MILLISECONDS)

    fun <T> read(service: String, request: () -> T): T = try {
        request()
    } catch (exception: StatusRuntimeException) {
        val kind = when (exception.status.code) {
            Status.Code.UNAVAILABLE -> FailureKind.DEPENDENCY_UNAVAILABLE
            Status.Code.DEADLINE_EXCEEDED -> FailureKind.DEPENDENCY_TIMEOUT
            else -> FailureKind.DEPENDENCY_ERROR
        }
        throw ApplicationException(kind, kind.name, "$service did not respond successfully")
    }

    @PreDestroy
    override fun close() {
        val channels = listOf(routingChannel, trackingChannel)
        channels.forEach { it.shutdown() }
        channels.forEach { if (!it.awaitTermination(2, TimeUnit.SECONDS)) it.shutdownNow() }
    }

    private fun channel(address: String): ManagedChannel = NettyChannelBuilder.forTarget(address)
        .usePlaintext()
        .enableRetry()
        .defaultServiceConfig(
            mapOf(
                "methodConfig" to listOf(
                    mapOf(
                        "name" to listOf(emptyMap<String, String>()),
                        "retryPolicy" to mapOf(
                            "maxAttempts" to 2.0,
                            "initialBackoff" to "0.05s",
                            "maxBackoff" to "0.1s",
                            "backoffMultiplier" to 2.0,
                            "retryableStatusCodes" to listOf("UNAVAILABLE"),
                        ),
                    ),
                ),
            ),
        ).build()
}
