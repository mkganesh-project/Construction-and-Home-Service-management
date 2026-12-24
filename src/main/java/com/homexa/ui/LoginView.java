package com.homexa.ui;

import com.homexa.security.SecurityService;
import com.homexa.ui.components.MainLayout;
import com.homexa.ui.components.UiFactory;
import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import org.springframework.beans.factory.annotation.Value;

/**
 * Branded login page powered by Spring Security authentication.
 * Demonstration credentials are displayed only when the 'demo' profile is active.
 */
@Route("login")
@PageTitle("Sign In | Homexa")
@AnonymousAllowed
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private final LoginForm loginForm = new LoginForm();
    private final SecurityService securityService;

    public LoginView(
            SecurityService securityService,
            @Value("${homexa.demo.enabled:false}") boolean demoEnabled) {
        this.securityService = securityService;

        setSizeFull();
        setAlignItems(FlexComponent.Alignment.CENTER);
        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);
        getStyle()
                .set("background", ThemePalette.BG_SECONDARY)
                .set("padding", "24px")
                .set("box-sizing", "border-box");

        Div logo = UiFactory.createBrandLogo(false);
        logo.addClickListener(e -> UI.getCurrent().navigate(""));

        VerticalLayout card = UiFactory.createCard();
        card.setWidth("min(440px, 95vw)");
        card.setAlignItems(FlexComponent.Alignment.CENTER);

        H2 heading = new H2("Sign in to Homexa");
        heading.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);

        Paragraph sub = new Paragraph("Enter your registered email address and password.");
        sub.getStyle().set("margin", "0").set("font-size", "13px").set("color", ThemePalette.TEXT_SECONDARY);

        loginForm.setAction("login");
        loginForm.setForgotPasswordButtonVisible(false);

        HorizontalLayout links = new HorizontalLayout();
        Button backBtn = UiFactory.createOutlineButton("Back to Home");
        backBtn.addClickListener(e -> UI.getCurrent().navigate(""));
        Button regBtn = UiFactory.createPrimaryButton("Create Account");
        regBtn.addClickListener(e -> UI.getCurrent().navigate("register"));
        links.add(backBtn, regBtn);

        card.add(logo, heading, sub, loginForm, links);
        add(card);

        if (demoEnabled) {
            VerticalLayout demoCard = UiFactory.createCard();
            demoCard.setWidth("min(440px, 95vw)");
            demoCard.getStyle().set("background", "#EFF6FF").set("border-color", "#BFDBFE").set("gap", "6px");
            Span title = new Span("Demo Profile Login Credentials (Fictional Data)");
            title.getStyle().set("font-weight", "700").set("color", ThemePalette.DARK_BLUE).set("font-size", "13px");

            demoCard.add(
                    title,
                    createCredLine("Customer: aarav.sharma@homexa.demo / Customer@123"),
                    createCredLine("Provider: vikram.patel@homexa.demo / Provider@123"),
                    createCredLine("Admin: admin@homexa.demo / Admin@123"));
            add(demoCard);
        }
    }

    private Span createCredLine(String text) {
        Span s = new Span(text);
        s.getStyle().set("font-family", "monospace").set("font-size", "12px").set("color", ThemePalette.NAVY);
        return s;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (securityService.isLoggedIn()) {
            securityService.getCurrentUser().ifPresent(user ->
                    event.forwardTo(MainLayout.resolveDashboardRoute(user.getRole())));
            return;
        }
        if (event.getLocation().getQueryParameters().getParameters().containsKey("error")) {
            loginForm.setError(true);
        }
    }
}
