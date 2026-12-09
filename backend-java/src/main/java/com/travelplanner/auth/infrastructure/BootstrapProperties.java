package com.travelplanner.auth.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.bootstrap")
record BootstrapProperties(String login, String passwordFile) {
}
