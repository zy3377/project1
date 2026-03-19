package com.zy.zyaiagent.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.r2dbc.repository.config.EnableR2dbcRepositories;

@Configuration
@EnableR2dbcRepositories(
    basePackages = "com.zy.zyaiagent.document.repo",
    considerNestedRepositories = true
)
public class R2dbcConfig {
}