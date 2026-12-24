package com.homexa.ui;

import com.homexa.security.SecurityService;
import com.homexa.ui.components.MainLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

/**
 * Routes authenticated users directly to their role-specific dashboard after sign-in.
 */
@Route("dashboard")
@PermitAll
public class DashboardRedirectView extends VerticalLayout implements BeforeEnterObserver {

    private final SecurityService securityService;

    public DashboardRedirectView(SecurityService securityService) {
        this.securityService = securityService;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        securityService.getCurrentUser().ifPresentOrElse(
                user -> event.forwardTo(MainLayout.resolveDashboardRoute(user.getRole())),
                () -> event.forwardTo("login"));
    }
}
