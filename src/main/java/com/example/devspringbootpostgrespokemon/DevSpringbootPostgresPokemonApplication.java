package com.example.devspringbootpostgrespokemon;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;

import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@ConfigurationPropertiesScan
@SpringBootApplication
@EnableJpaRepositories(basePackages = "com.example.devspringbootpostgrespokemon.repository")
public class DevSpringbootPostgresPokemonApplication {
    public static void main(String[] args) {
        SpringApplication.run(DevSpringbootPostgresPokemonApplication.class, args);
    }

}
