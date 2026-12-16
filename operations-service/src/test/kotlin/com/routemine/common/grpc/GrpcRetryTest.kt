package com.routemine.common.grpc

import com.routemine.common.error.ApplicationException
import com.routemine.common.error.FailureKind
import com.routemine.contracts.v1.GetDeliveryHistoryRequest
import com.routemine.contracts.v1.GetDeliveryHistoryResponse
import com.routemine.contracts.v1.TrackingGrpc
import io.grpc.Status
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder
import io.grpc.stub.StreamObserver
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class GrpcRetryTest {
    @Test
    fun `an unavailable read is retried once then mapped if still failing`() {
        val attempts = AtomicInteger()
        val tracker = object : TrackingGrpc.TrackingImplBase() {
            override fun getDeliveryHistory(request: GetDeliveryHistoryRequest, observer: StreamObserver<GetDeliveryHistoryResponse>) {
                if (attempts.incrementAndGet() == 1 || request.deliveryId.isNotEmpty()) {
                    observer.onError(Status.UNAVAILABLE.asRuntimeException())
                } else {
                    observer.onNext(GetDeliveryHistoryResponse.getDefaultInstance())
                    observer.onCompleted()
                }
            }
        }
        val server = NettyServerBuilder.forPort(0).addService(tracker).build().start()
        try {
            val address = "localhost:${server.port}"
            GrpcClients(address, address, 1500).use { client ->
                client.read("Tracking") { client.tracking().getDeliveryHistory(GetDeliveryHistoryRequest.getDefaultInstance()) }
                assertEquals(2, attempts.get())
                val request = GetDeliveryHistoryRequest.newBuilder().setDeliveryId("unavailable").build()
                val failure = assertFailsWith<ApplicationException> {
                    client.read("Tracking") { client.tracking().getDeliveryHistory(request) }
                }
                assertEquals(FailureKind.DEPENDENCY_UNAVAILABLE, failure.kind)
            }
            assertEquals(4, attempts.get())
        } finally {
            server.shutdownNow().awaitTermination(5, TimeUnit.SECONDS)
        }
    }
}
