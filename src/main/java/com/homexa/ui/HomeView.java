package com.homexa.ui;

import com.homexa.entity.ProviderProfile;
import com.homexa.entity.ServiceCategory;
import com.homexa.service.CatalogService;
import com.homexa.ui.components.FooterComponent;
import com.homexa.ui.components.MainLayout;
import com.homexa.ui.components.UiFactory;
import com.homexa.util.FormatUtils;
import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import java.util.List;
import java.util.Map;

/**
 * Public landing page for Homexa featuring hero search, categories, featured pros,
 * construction showcase, workflow steps, benefits, and demonstration testimonials.
 */
@Route(value = "", layout = MainLayout.class)
@PageTitle("Homexa | Home Services & Construction Management")
@AnonymousAllowed
public class HomeView extends VerticalLayout {

    private final CatalogService catalogService;

    public HomeView(CatalogService catalogService) {
        this.catalogService = catalogService;
        setPadding(false);
        setSpacing(false);
        setWidthFull();
        getStyle().set("background", ThemePalette.WHITE).set("min-height", "100vh");

        add(
                buildHeroSection(),
                buildCategoriesSection(),
                buildFeaturedProfessionalsSection(),
                buildConstructionShowcaseSection(),
                buildHowItWorksSection(),
                buildBenefitsSection(),
                buildDemoTestimonialsSection(),
                buildCtaSection(),
                new FooterComponent());
    }

    private Div buildHeroSection() {
        Div hero = new Div();
        hero.setWidthFull();
        hero.getStyle()
                .set("background", ThemePalette.NAVY)
                .set("color", ThemePalette.WHITE)
                .set("padding", "56px 0");

        Div container = UiFactory.createSectionContainer();
        Div grid = new Div();
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(300px, 1fr))")
                .set("gap", "36px")
                .set("align-items", "center");

        VerticalLayout left = new VerticalLayout();
        left.setPadding(false);
        left.setSpacing(false);
        left.getStyle().set("gap", "18px");

        Span eyebrow = UiFactory.createBadge("HOME SERVICES & CONSTRUCTION PLATFORM", "rgba(37, 99, 235, 0.25)", "#93C5FD");

        H1 heading = new H1("Build Better. Live Better.");
        heading.getStyle()
                .set("margin", "0")
                .set("font-size", "clamp(34px, 5vw, 52px)")
                .set("font-weight", "800")
                .set("line-height", "1.1")
                .set("color", ThemePalette.WHITE);

        Paragraph sub = new Paragraph(
                "Discover vetted home service specialists, compare transparent ₹ pricing, book scheduled visits, and manage residential construction projects with milestone-by-milestone budget clarity.");
        sub.getStyle()
                .set("margin", "0")
                .set("font-size", "16px")
                .set("line-height", "1.6")
                .set("color", "#CBD5E1");

        // Service Search Bar
        HorizontalLayout searchBar = new HorizontalLayout();
        searchBar.setWidthFull();
        searchBar.getStyle()
                .set("background", ThemePalette.WHITE)
                .set("padding", "6px")
                .set("border-radius", "10px")
                .set("gap", "8px")
                .set("flex-wrap", "wrap");

        TextField searchInput = new TextField();
        searchInput.setPlaceholder("Search plumbing, electrical, interior design, civil construction...");
        searchInput.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchInput.getStyle().set("flex", "1 1 220px");

        Button searchBtn = UiFactory.createPrimaryButton("Find Services");
        searchBtn.addClickListener(e -> {
            String term = searchInput.getValue() != null ? searchInput.getValue().trim() : "";
            if (term.isEmpty()) {
                UI.getCurrent().navigate("services");
            } else {
                UI.getCurrent().navigate("services", QueryParameters.simple(Map.of("q", term)));
            }
        });
        searchBar.add(searchInput, searchBtn);

        HorizontalLayout quickButtons = new HorizontalLayout();
        quickButtons.getStyle().set("gap", "12px").set("flex-wrap", "wrap");
        Button browseBtn = UiFactory.createAccentButton("Explore All Services");
        browseBtn.addClickListener(e -> UI.getCurrent().navigate("services"));
        Button quoteBtn = UiFactory.createOutlineButton("Request Construction Quote");
        quoteBtn.getStyle().set("background", "transparent").set("color", ThemePalette.WHITE).set("border-color", "#475569");
        quoteBtn.addClickListener(e -> UI.getCurrent().navigate("construction"));
        quickButtons.add(browseBtn, quoteBtn);

        left.add(eyebrow, heading, sub, searchBar, quickButtons);

        Image heroImg = new Image("/images/hero-architecture.jpg", "Modern Indian residential architecture");
        heroImg.setWidthFull();
        heroImg.getStyle()
                .set("border-radius", "16px")
                .set("object-fit", "cover")
                .set("max-height", "420px")
                .set("border", "1px solid rgba(255, 255, 255, 0.14)")
                .set("box-shadow", "0 20px 40px rgba(0, 0, 0, 0.35)");

        grid.add(left, heroImg);
        container.add(grid);
        hero.add(container);
        return hero;
    }

    private Div buildCategoriesSection() {
        Div section = new Div();
        section.setWidthFull();
        section.getStyle().set("padding", "60px 0").set("background", ThemePalette.BG_SECONDARY);

        Div container = UiFactory.createSectionContainer();
        container.add(UiFactory.createSectionHeader(
                "Service Categories",
                "Complete Home Care & Engineering Disciplines",
                "Select a category to explore approved technicians, specialists, and civil contractors across India."));

        Div grid = new Div();
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(250px, 1fr))")
                .set("gap", "18px");

        List<ServiceCategory> categories = catalogService.findActiveCategories();
        for (ServiceCategory cat : categories) {
            VerticalLayout card = UiFactory.createCard();
            card.getStyle().set("cursor", "pointer").set("gap", "10px");

            HorizontalLayout top = new HorizontalLayout();
            top.setWidthFull();
            top.setAlignItems(FlexComponent.Alignment.CENTER);
            top.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);

            Div iconWrap = new Div();
            iconWrap.getStyle()
                    .set("width", "42px")
                    .set("height", "42px")
                    .set("border-radius", "10px")
                    .set("background", "#EFF6FF")
                    .set("display", "flex")
                    .set("align-items", "center")
                    .set("justify-content", "center");
            Icon icon = UiFactory.resolveCategoryIcon(cat.getIconName());
            icon.setSize("20px");
            icon.getStyle().set("color", ThemePalette.ROYAL_BLUE);
            iconWrap.add(icon);

            top.add(iconWrap);
            if (cat.isConstructionCategory()) {
                top.add(UiFactory.createBadge("Construction", "#FEF3C7", "#92400E"));
            }

            H3 name = new H3(cat.getName());
            name.getStyle().set("margin", "0").set("font-size", "17px").set("color", ThemePalette.NAVY);

            Paragraph desc = new Paragraph(cat.getDescription());
            desc.getStyle().set("margin", "0").set("font-size", "13px").set("color", ThemePalette.TEXT_SECONDARY).set("line-height", "1.5");

            card.add(top, name, desc);
            card.addClickListener(e -> UI.getCurrent().navigate(
                    "services", QueryParameters.simple(Map.of("category", String.valueOf(cat.getId())))));
            grid.add(card);
        }

        container.add(grid);
        section.add(container);
        return section;
    }

    private Div buildFeaturedProfessionalsSection() {
        Div section = new Div();
        section.setWidthFull();
        section.getStyle().set("padding", "60px 0").set("background", ThemePalette.WHITE);

        Div container = UiFactory.createSectionContainer();
        container.add(UiFactory.createSectionHeader(
                "Verified Professionals",
                "Featured Specialists & Construction Partners",
                "Administrator-approved professionals with verified experience, transparent base pricing, and real customer reviews."));

        Div grid = new Div();
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(280px, 1fr))")
                .set("gap", "20px");

        List<ProviderProfile> featured = catalogService.findApprovedProviders().stream().limit(6).toList();
        for (ProviderProfile pro : featured) {
            VerticalLayout card = UiFactory.createCard();
            card.getStyle().set("justify-content", "space-between");

            HorizontalLayout head = new HorizontalLayout();
            head.setAlignItems(FlexComponent.Alignment.CENTER);
            head.setSpacing(true);
            head.add(UiFactory.createAvatarCircle(pro.getUser().getFullName(), 48));

            VerticalLayout titles = new VerticalLayout();
            titles.setPadding(false);
            titles.setSpacing(false);
            Span biz = new Span(pro.getBusinessName());
            biz.getStyle().set("font-weight", "700").set("color", ThemePalette.NAVY).set("font-size", "15px");
            Span spec = new Span(pro.getSpecialization());
            spec.getStyle().set("color", ThemePalette.TEXT_SECONDARY).set("font-size", "13px");
            titles.add(biz, spec);
            head.add(titles);

            HorizontalLayout metaRow = new HorizontalLayout();
            metaRow.setWidthFull();
            metaRow.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
            metaRow.getStyle().set("flex-wrap", "wrap").set("gap", "8px");
            metaRow.add(
                    UiFactory.createBadge(pro.getLocation(), "#F1F5F9", ThemePalette.NAVY),
                    UiFactory.createBadge(pro.getExperienceYears() + " yrs exp", "#EFF6FF", ThemePalette.DARK_BLUE),
                    UiFactory.createBadge("Rating " + pro.getAverageRating() + " (" + pro.getReviewCount() + ")", "#FEF3C7", "#92400E"));

            HorizontalLayout bottomRow = new HorizontalLayout();
            bottomRow.setWidthFull();
            bottomRow.setAlignItems(FlexComponent.Alignment.CENTER);
            bottomRow.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
            Span price = new Span("From " + FormatUtils.formatInr(pro.getBasePrice()));
            price.getStyle().set("font-weight", "700").set("color", ThemePalette.NAVY);

            Button viewBtn = UiFactory.createPrimaryButton("View Profile");
            viewBtn.addClickListener(e -> UI.getCurrent().navigate("provider/" + pro.getId()));
            bottomRow.add(price, viewBtn);

            card.add(head, metaRow, bottomRow);
            grid.add(card);
        }

        container.add(grid);
        section.add(container);
        return section;
    }

    private Div buildConstructionShowcaseSection() {
        Div section = new Div();
        section.setWidthFull();
        section.getStyle().set("padding", "60px 0").set("background", ThemePalette.BG_SECONDARY);

        Div container = UiFactory.createSectionContainer();
        Div grid = new Div();
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(300px, 1fr))")
                .set("gap", "36px")
                .set("align-items", "center");

        Image img = new Image("/images/construction-renovation.jpg", "Architect and engineer reviewing residential plans");
        img.setWidthFull();
        img.getStyle()
                .set("border-radius", "14px")
                .set("object-fit", "cover")
                .set("max-height", "380px")
                .set("box-shadow", "0 12px 28px rgba(15, 23, 42, 0.12)");

        VerticalLayout copy = new VerticalLayout();
        copy.setPadding(false);
        copy.setSpacing(false);
        copy.getStyle().set("gap", "14px");

        copy.add(UiFactory.createSectionHeader(
                "Construction Management",
                "Structured Civil Works, Renovation & Milestone Control",
                "Submit your plot area, budget, and timeline to receive competitive contractor quotations. Once accepted, Homexa tracks all 8 construction stages and real-time expenditure."));

        VerticalLayout bullets = new VerticalLayout();
        bullets.setPadding(false);
        bullets.setSpacing(false);
        bullets.getStyle().set("gap", "8px");
        bullets.add(
                createCheckRow("New Home Construction & Architectural Planning"),
                createCheckRow("Turnkey Home Renovation & Interior Designing"),
                createCheckRow("8-Stage Milestone Progress & Budget Ledger"));

        Button cta = UiFactory.createPrimaryButton("Request Construction Quotation");
        cta.addClickListener(e -> UI.getCurrent().navigate("construction"));

        copy.add(bullets, cta);
        grid.add(img, copy);
        container.add(grid);
        section.add(container);
        return section;
    }

    private HorizontalLayout createCheckRow(String text) {
        Icon check = VaadinIcon.CHECK_CIRCLE.create();
        check.setSize("16px");
        check.getStyle().set("color", ThemePalette.SUCCESS);
        Span label = new Span(text);
        label.getStyle().set("font-size", "14px").set("font-weight", "600").set("color", ThemePalette.NAVY);
        HorizontalLayout row = new HorizontalLayout(check, label);
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        return row;
    }

    private Div buildHowItWorksSection() {
        Div section = new Div();
        section.setWidthFull();
        section.getStyle().set("padding", "60px 0").set("background", ThemePalette.WHITE);
        Div container = UiFactory.createSectionContainer();
        container.add(UiFactory.createSectionHeader(
                "Workflow",
                "How Homexa Works",
                "A single disciplined workflow from service discovery to final inspection."));

        Div grid = new Div();
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(220px, 1fr))")
                .set("gap", "18px");

        grid.add(
                createStepCard("01", "Discover & Compare", "Filter approved providers by category, city, ₹ pricing, and verified customer rating."),
                createStepCard("02", "Book or Request Quote", "Schedule home visits with conflict detection or invite bids for construction works."),
                createStepCard("03", "Track Live Execution", "Monitor booking states and 8-stage construction milestones with expenditure tracking."),
                createStepCard("04", "Inspect & Review", "Approve completed services and publish transparent ratings for future homeowners."));

        container.add(grid);
        section.add(container);
        return section;
    }

    private VerticalLayout createStepCard(String step, String title, String desc) {
        VerticalLayout card = UiFactory.createCard();
        Span num = new Span(step);
        num.getStyle()
                .set("font-size", "22px")
                .set("font-weight", "800")
                .set("color", ThemePalette.ROYAL_BLUE);
        H3 h3 = new H3(title);
        h3.getStyle().set("margin", "0").set("font-size", "17px").set("color", ThemePalette.NAVY);
        Paragraph p = new Paragraph(desc);
        p.getStyle().set("margin", "0").set("font-size", "14px").set("color", ThemePalette.TEXT_SECONDARY).set("line-height", "1.5");
        card.add(num, h3, p);
        return card;
    }

    private Div buildBenefitsSection() {
        Div section = new Div();
        section.setWidthFull();
        section.getStyle().set("padding", "60px 0").set("background", ThemePalette.BG_SECONDARY);
        Div container = UiFactory.createSectionContainer();
        container.add(UiFactory.createSectionHeader(
                "Why Homexa",
                "Built for Accountability and Clarity",
                null));

        Div grid = new Div();
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(240px, 1fr))")
                .set("gap", "18px");

        grid.add(
                UiFactory.createKpiCard("Admin-Vetted Providers", "100% Approved", "Every contractor is reviewed before listing", VaadinIcon.SHIELD, ThemePalette.SUCCESS),
                UiFactory.createKpiCard("Indian Currency Native", "₹ Transparent", "Clear visit estimates and project budgets", VaadinIcon.WALLET, ThemePalette.ROYAL_BLUE),
                UiFactory.createKpiCard("Conflict-Free Slots", "Validated", "Backend prevents overlapping appointments", VaadinIcon.CALENDAR_CLOCK, ThemePalette.AMBER),
                UiFactory.createKpiCard("8-Stage Tracking", "Live Progress", "Milestone completion & remaining budget math", VaadinIcon.TASKS, ThemePalette.DARK_BLUE));

        container.add(grid);
        section.add(container);
        return section;
    }

    private Div buildDemoTestimonialsSection() {
        Div section = new Div();
        section.setWidthFull();
        section.getStyle().set("padding", "60px 0").set("background", ThemePalette.WHITE);
        Div container = UiFactory.createSectionContainer();
        container.add(UiFactory.createSectionHeader(
                "Demonstration Testimonials (Fictional Academic Sample Data)",
                "Sample Homeowner & Contractor Experiences",
                "Note: The testimonials below are fictional demonstration entries prepared for academic project presentation."));

        Div grid = new Div();
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(280px, 1fr))")
                .set("gap", "20px");

        grid.add(
                createTestimonialCard("Aarav Sharma (Demo Homeowner)", "Indiranagar, Bengaluru",
                        "Tracking our duplex renovation across all 8 milestones and comparing actual ₹ expenses against the accepted quotation kept the entire build predictable."),
                createTestimonialCard("Priya Nair (Demo Homeowner)", "Jubilee Hills, Hyderabad",
                        "Booking deep cleaning and receiving instant status updates from Pending to Completed saved hours of phone follow-ups."),
                createTestimonialCard("Vikram Patel (Demo Contractor)", "Patel Infra & BuildTech",
                        "Managing quotation bids, service schedules, and site milestone notes from one dashboard keeps clients informed at every stage."));

        container.add(grid);
        section.add(container);
        return section;
    }

    private VerticalLayout createTestimonialCard(String author, String location, String quote) {
        VerticalLayout card = UiFactory.createCard();
        Span badge = UiFactory.createBadge("Fictional Demo Sample", "#F1F5F9", ThemePalette.TEXT_SECONDARY);
        Paragraph p = new Paragraph("\"" + quote + "\"");
        p.getStyle().set("margin", "0").set("font-size", "14px").set("line-height", "1.6").set("color", ThemePalette.TEXT_PRIMARY);
        Span name = new Span(author);
        name.getStyle().set("font-weight", "700").set("color", ThemePalette.NAVY).set("font-size", "14px");
        Span loc = new Span(location);
        loc.getStyle().set("font-size", "12px").set("color", ThemePalette.TEXT_SECONDARY);
        card.add(badge, p, name, loc);
        return card;
    }

    private Div buildCtaSection() {
        Div section = new Div();
        section.setWidthFull();
        section.getStyle()
                .set("padding", "56px 0")
                .set("background", ThemePalette.DARK_BLUE)
                .set("color", ThemePalette.WHITE);

        Div container = UiFactory.createSectionContainer();
        HorizontalLayout row = new HorizontalLayout();
        row.setWidthFull();
        row.setAlignItems(FlexComponent.Alignment.CENTER);
        row.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        row.getStyle().set("flex-wrap", "wrap").set("gap", "20px");

        VerticalLayout text = new VerticalLayout();
        text.setPadding(false);
        text.setSpacing(false);
        H3 h3 = new H3("Ready to schedule a service or launch your home project?");
        h3.getStyle().set("margin", "0").set("color", ThemePalette.WHITE).set("font-size", "24px");
        Paragraph p = new Paragraph("Create a homeowner or service provider account in under a minute.");
        p.getStyle().set("margin", "6px 0 0 0").set("color", "#DBEAFE");
        text.add(h3, p);

        HorizontalLayout btns = new HorizontalLayout();
        Button register = UiFactory.createAccentButton("Create Free Account");
        register.addClickListener(e -> UI.getCurrent().navigate("register"));
        Button services = UiFactory.createOutlineButton("Browse Services");
        services.addClickListener(e -> UI.getCurrent().navigate("services"));
        btns.add(register, services);

        row.add(text, btns);
        container.add(row);
        section.add(container);
        return section;
    }
}
