package com.homexa;

import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.page.AppShellConfigurator;
import com.vaadin.flow.theme.lumo.Lumo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main entry point for Homexa - Home Services and Construction Management System.
 */
@SpringBootApplication
@StyleSheet(Lumo.STYLESHEET)
public class HomexaApplication implements AppShellConfigurator {

    public static void main(String[] args) {
        SpringApplication.run(HomexaApplication.class, args);
    }
}
