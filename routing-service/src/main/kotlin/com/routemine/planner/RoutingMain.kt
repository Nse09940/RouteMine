package com.routemine.planner

import com.routemine.planner.api.RoutingGrpcApi
import com.routemine.planner.domain.ExactRouteOptimizer
import com.routemine.planner.domain.HaversineDistanceMatrixProvider
import io.grpc.Server
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder
import java.util.concurrent.TimeUnit

fun startRoutingServer(port: Int): Server = NettyServerBuilder.forPort(port)
    .addService(RoutingGrpcApi(ExactRouteOptimizer(HaversineDistanceMatrixProvider())))
    .build()
    .start()

fun main() {
    val server = startRoutingServer(System.getenv("GRPC_PORT")?.toInt() ?: 9090)
    Runtime.getRuntime().addShutdownHook(
        Thread {
            if (!server.shutdown().awaitTermination(5, TimeUnit.SECONDS)) server.shutdownNow()
        },
    )
    server.awaitTermination()
}
