package com.homexa.ui.components;

import com.homexa.entity.User;
import com.homexa.enums.Role;
import com.homexa.security.SecurityService;
import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.flow.shared.Registration;
import java.util.Optional;

/**
 * Primary application shell providing responsive corporate navigation bar and mobile drawer.
 */
@AnonymousAllowed
public class MainLayout extends AppLayout {

    private final SecurityService securityService;
    private DrawerToggle toggle;
    private HorizontalLayout navLinks;
    private Span userNameSpan;
    private Button registerBtn;
    private UiFactory.LiveClockBadge clockBadge;
    private Registration resizeRegistration;

    public MainLayout(SecurityService securityService) {
        this.securityService = securityService;
        setPrimarySection(Section.NAVBAR);
        setDrawerOpened(false);

        buildNavbar();
        buildDrawer();
    }

    private void buildNavbar() {
        toggle = new DrawerToggle();
        toggle.getStyle().set("color", ThemePalette.NAVY);
        toggle.setVisible(false);

        Div logo = UiFactory.createBrandLogo(false);
        logo.addClickListener(e -> UI.getCurrent().navigate(""));

        navLinks = new HorizontalLayout(
                createTopNavLink("Home", ""),
                createTopNavLink("Services", "services"),
                createTopNavLink("Construction", "construction"),
                createTopNavLink("About Us", "about"),
                createTopNavLink("FAQ", "faq"),
                createTopNavLink("Contact", "contact"));
        navLinks.setAlignItems(FlexComponent.Alignment.CENTER);
        navLinks.getStyle()
                .set("gap", "18px")
                .set("margin-left", "24px")
                .set("flex-wrap", "nowrap");

        HorizontalLayout rightActions = new HorizontalLayout();
        rightActions.setAlignItems(FlexComponent.Alignment.CENTER);
        rightActions.getStyle().set("margin-left", "auto").set("gap", "8px").set("flex-wrap", "nowrap");

        clockBadge = UiFactory.createLiveClockBadge("");
        rightActions.add(clockBadge);

        Optional<User> currentUser = securityService.getCurrentUser();
        if (currentUser.isPresent()) {
            User user = currentUser.get();
            String dashboardRoute = resolveDashboardRoute(user.getRole());

            Button dashBtn = UiFactory.createPrimaryButton("Dashboard");
            dashBtn.setIcon(VaadinIcon.DASHBOARD.create());
            dashBtn.addClickListener(e -> UI.getCurrent().navigate(dashboardRoute));

            userNameSpan = new Span(user.getFullName());
            userNameSpan.getStyle()
                    .set("font-size", "13px")
                    .set("font-weight", "600")
                    .set("color", ThemePalette.TEXT_SECONDARY)
                    .set("white-space", "nowrap")
                    .set("padding", "0 6px");

            Button logoutBtn = UiFactory.createOutlineButton("Logout");
            logoutBtn.setIcon(VaadinIcon.SIGN_OUT.create());
            logoutBtn.addClickListener(e -> securityService.logout());

            rightActions.add(userNameSpan, dashBtn, logoutBtn);
        } else {
            Button loginBtn = UiFactory.createOutlineButton("Sign In");
            loginBtn.addClickListener(e -> UI.getCurrent().navigate("login"));

            registerBtn = UiFactory.createPrimaryButton("Get Started");
            registerBtn.addClickListener(e -> UI.getCurrent().navigate("register"));

            rightActions.add(loginBtn, registerBtn);
        }

        HorizontalLayout navbarContent = new HorizontalLayout(toggle, logo, navLinks, rightActions);
        navbarContent.setWidthFull();
        navbarContent.setAlignItems(FlexComponent.Alignment.CENTER);
        navbarContent.getStyle()
                .set("padding", "8px 18px")
                .set("background", ThemePalette.WHITE)
                .set("border-bottom", "1px solid " + ThemePalette.BORDER)
                .set("box-sizing", "border-box")
                .set("flex-wrap", "nowrap");

        addToNavbar(navbarContent);
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        UI ui = attachEvent.getUI();
        ui.getPage().retrieveExtendedClientDetails(details -> applyResponsiveNavbar(details.getWindowInnerWidth()));
        resizeRegistration = ui.getPage().addBrowserWindowResizeListener(event -> applyResponsiveNavbar(event.getWidth()));
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        if (resizeRegistration != null) {
            resizeRegistration.remove();
            resizeRegistration = null;
        }
        super.onDetach(detachEvent);
    }

    private void applyResponsiveNavbar(int width) {
        boolean mobile = width > 0 && width < 980;
        toggle.setVisible(mobile);
        navLinks.setVisible(!mobile);
        if (userNameSpan != null) {
            userNameSpan.setVisible(!mobile);
        }
        if (clockBadge != null) {
            clockBadge.setVisible(width == 0 || width >= 760);
        }
        if (registerBtn != null) {
            registerBtn.setVisible(width == 0 || width >= 480);
        }
    }

    private void buildDrawer() {
        SideNav nav = new SideNav();
        nav.addItem(new SideNavItem("Home", "", VaadinIcon.HOME.create()));
        nav.addItem(new SideNavItem("Services Marketplace", "services", VaadinIcon.TOOLS.create()));
        nav.addItem(new SideNavItem("Construction & Quotes", "construction", VaadinIcon.BUILDING.create()));
        nav.addItem(new SideNavItem("About Us", "about", VaadinIcon.INFO_CIRCLE.create()));
        nav.addItem(new SideNavItem("FAQ", "faq", VaadinIcon.QUESTION_CIRCLE.create()));
        nav.addItem(new SideNavItem("Contact Us", "contact", VaadinIcon.PHONE.create()));

        securityService.getCurrentUser().ifPresentOrElse(user -> {
            String dashRoute = resolveDashboardRoute(user.getRole());
            nav.addItem(new SideNavItem(user.getRole().getDisplayName() + " Dashboard", dashRoute, VaadinIcon.DASHBOARD.create()));
        }, () -> {
            nav.addItem(new SideNavItem("Sign In", "login", VaadinIcon.SIGN_IN.create()));
            nav.addItem(new SideNavItem("Create Account", "register", VaadinIcon.USER_CHECK.create()));
        });

        Scroller scroller = new Scroller(nav);
        scroller.getStyle().set("padding", "12px");
        addToDrawer(scroller);
    }

    private RouterLink createTopNavLink(String label, String route) {
        RouterLink link = new RouterLink();
        link.setText(label);
        link.getElement().setAttribute("href", route.isEmpty() ? "/" : "/" + route);
        link.getStyle()
                .set("color", ThemePalette.NAVY)
                .set("font-weight", "600")
                .set("font-size", "14px")
                .set("text-decoration", "none")
                .set("white-space", "nowrap")
                .set("padding", "4px 2px");
        return link;
    }

    public static String resolveDashboardRoute(Role role) {
        return switch (role) {
            case CUSTOMER -> "customer/dashboard";
            case PROVIDER -> "provider/dashboard";
            case ADMIN -> "admin/dashboard";
        };
    }
}
