package com.routemine.identity.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("routemine.bootstrap")
data class BootstrapProperties(val dispatcherUsername: String, val dispatcherPassword: String)
