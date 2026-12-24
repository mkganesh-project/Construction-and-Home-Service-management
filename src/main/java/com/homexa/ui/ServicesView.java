package com.homexa.ui;

import com.homexa.entity.Service;
import com.homexa.entity.ServiceCategory;
import com.homexa.security.SecurityService;
import com.homexa.service.BookingService;
import com.homexa.service.CatalogService;
import com.homexa.service.UserService;
import com.homexa.ui.components.BookingDialog;
import com.homexa.ui.components.FooterComponent;
import com.homexa.ui.components.MainLayout;
import com.homexa.ui.components.UiFactory;
import com.homexa.util.FormatUtils;
import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Marketplace catalog supporting keyword search, category, location, price, and rating filtering.
 */
@Route(value = "services", layout = MainLayout.class)
@PageTitle("Services Marketplace | Homexa")
@AnonymousAllowed
public class ServicesView extends VerticalLayout implements BeforeEnterObserver {

    private final CatalogService catalogService;
    private final SecurityService securityService;
    private final UserService userService;
    private final BookingService bookingService;

    private final TextField searchField = new TextField("Search Services");
    private final ComboBox<ServiceCategory> categoryFilter = new ComboBox<>("Category");
    private final ComboBox<String> locationFilter = new ComboBox<>("City / Location");
    private final BigDecimalField maxPriceField = new BigDecimalField("Max Price (₹)");
    private final ComboBox<Double> ratingFilter = new ComboBox<>("Minimum Rating");
    private final Div resultsGrid = new Div();
    private final Span countLabel = new Span();

    public ServicesView(
            CatalogService catalogService,
            SecurityService securityService,
            UserService userService,
            BookingService bookingService) {
        this.catalogService = catalogService;
        this.securityService = securityService;
        this.userService = userService;
        this.bookingService = bookingService;

        setPadding(false);
        setSpacing(false);
        setWidthFull();
        getStyle().set("background", ThemePalette.BG_SECONDARY).set("min-height", "100vh");

        Div container = UiFactory.createSectionContainer();
        container.getStyle().set("padding-top", "36px").set("padding-bottom", "48px");

        container.add(UiFactory.createSectionHeader(
                "Service Marketplace",
                "Discover Vetted Home & Construction Services",
                "Compare service packages, inspect provider credentials, and book verified appointments online."));

        VerticalLayout filterCard = buildFilterBar();
        countLabel.getStyle()
                .set("display", "block")
                .set("margin", "18px 0 14px 0")
                .set("font-size", "14px")
                .set("font-weight", "600")
                .set("color", ThemePalette.TEXT_SECONDARY);

        resultsGrid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(300px, 1fr))")
                .set("gap", "20px");

        container.add(filterCard, countLabel, resultsGrid);
        add(container, new FooterComponent());
    }

    private VerticalLayout buildFilterBar() {
        VerticalLayout card = UiFactory.createCard();
        card.setWidthFull();

        HorizontalLayout row = new HorizontalLayout();
        row.setWidthFull();
        row.setAlignItems(FlexComponent.Alignment.END);
        row.getStyle().set("flex-wrap", "wrap").set("gap", "12px");

        searchField.setPlaceholder("Keyword, specialist, or service...");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.setValueChangeMode(ValueChangeMode.LAZY);
        searchField.addValueChangeListener(e -> refreshResults());
        searchField.getStyle().set("flex", "2 1 220px");

        List<ServiceCategory> categories = catalogService.findActiveCategories();
        categoryFilter.setItems(categories);
        categoryFilter.setItemLabelGenerator(ServiceCategory::getName);
        categoryFilter.setClearButtonVisible(true);
        categoryFilter.setPlaceholder("All Categories");
        categoryFilter.addValueChangeListener(e -> refreshResults());
        categoryFilter.getStyle().set("flex", "1 1 180px");

        locationFilter.setItems(catalogService.getDistinctApprovedLocations());
        locationFilter.setClearButtonVisible(true);
        locationFilter.setPlaceholder("All Cities");
        locationFilter.addValueChangeListener(e -> refreshResults());
        locationFilter.getStyle().set("flex", "1 1 150px");

        maxPriceField.setPlaceholder("e.g., 5000");
        maxPriceField.setClearButtonVisible(true);
        maxPriceField.setValueChangeMode(ValueChangeMode.LAZY);
        maxPriceField.addValueChangeListener(e -> refreshResults());
        maxPriceField.getStyle().set("flex", "1 1 140px");

        ratingFilter.setItems(4.0, 4.5, 4.8);
        ratingFilter.setItemLabelGenerator(r -> r + "+ Stars");
        ratingFilter.setClearButtonVisible(true);
        ratingFilter.setPlaceholder("Any Rating");
        ratingFilter.addValueChangeListener(e -> refreshResults());
        ratingFilter.getStyle().set("flex", "1 1 140px");

        Button applyBtn = UiFactory.createPrimaryButton("Filter");
        applyBtn.addClickListener(e -> refreshResults());

        Button resetBtn = UiFactory.createOutlineButton("Reset");
        resetBtn.addClickListener(e -> {
            searchField.clear();
            categoryFilter.clear();
            locationFilter.clear();
            maxPriceField.clear();
            ratingFilter.clear();
            refreshResults();
        });

        row.add(searchField, categoryFilter, locationFilter, maxPriceField, ratingFilter, applyBtn, resetBtn);

        HorizontalLayout quickChips = new HorizontalLayout();
        quickChips.setWidthFull();
        quickChips.getStyle().set("flex-wrap", "wrap").set("gap", "8px").set("padding-top", "6px");

        Button allChip = UiFactory.createOutlineButton("All Disciplines");
        allChip.getStyle().set("font-size", "12px").set("padding", "4px 10px");
        allChip.addClickListener(e -> {
            categoryFilter.clear();
            refreshResults();
        });
        quickChips.add(allChip);

        for (ServiceCategory cat : categories) {
            Button chip = UiFactory.createOutlineButton(cat.getName());
            chip.getStyle().set("font-size", "12px").set("padding", "4px 10px");
            chip.addClickListener(e -> {
                categoryFilter.setValue(cat);
                refreshResults();
            });
            quickChips.add(chip);
        }

        card.add(row, quickChips);
        return card;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        Map<String, List<String>> params = event.getLocation().getQueryParameters().getParameters();
        if (params.containsKey("q") && !params.get("q").isEmpty()) {
            searchField.setValue(params.get("q").get(0));
        }
        if (params.containsKey("category") && !params.get("category").isEmpty()) {
            try {
                Long catId = Long.parseLong(params.get("category").get(0));
                catalogService.findActiveCategories().stream()
                        .filter(c -> c.getId().equals(catId))
                        .findFirst()
                        .ifPresent(categoryFilter::setValue);
            } catch (NumberFormatException ignored) {
            }
        }
        refreshResults();
    }

    private void refreshResults() {
        resultsGrid.removeAll();
        Long catId = categoryFilter.getValue() != null ? categoryFilter.getValue().getId() : null;
        String loc = locationFilter.getValue();
        BigDecimal maxPrice = maxPriceField.getValue();
        Double minRating = ratingFilter.getValue();

        List<Service> matches = catalogService.searchServices(searchField.getValue(), catId, loc, maxPrice, minRating);
        countLabel.setText("Showing " + matches.size() + " verified service offering(s)");

        if (matches.isEmpty()) {
            resultsGrid.add(UiFactory.createEmptyState(
                    "No Matching Services Found",
                    "Try clearing one of the filters or broadening your location and budget range.",
                    null));
            return;
        }

        for (Service svc : matches) {
            VerticalLayout card = UiFactory.createCard();
            card.getStyle().set("justify-content", "space-between");

            HorizontalLayout topBadges = new HorizontalLayout();
            topBadges.setWidthFull();
            topBadges.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
            topBadges.add(
                    UiFactory.createBadge(svc.getCategory().getName(), "#EFF6FF", ThemePalette.DARK_BLUE),
                    UiFactory.createBadge("Rating " + svc.getProvider().getAverageRating() + " (" + svc.getProvider().getReviewCount() + ")", "#FEF3C7", "#92400E"));

            H3 title = new H3(svc.getTitle());
            title.getStyle().set("margin", "6px 0 0 0").set("font-size", "17px").set("color", ThemePalette.NAVY);

            Span providerInfo = new Span(svc.getProvider().getBusinessName() + " • " + svc.getProvider().getLocation()
                    + " • " + svc.getProvider().getExperienceYears() + " yrs exp");
            providerInfo.getStyle().set("font-size", "13px").set("font-weight", "600").set("color", ThemePalette.ROYAL_BLUE);

            Paragraph desc = new Paragraph(svc.getDescription());
            desc.getStyle().set("margin", "0").set("font-size", "13px").set("color", ThemePalette.TEXT_SECONDARY).set("line-height", "1.5");

            HorizontalLayout priceRow = new HorizontalLayout();
            priceRow.setWidthFull();
            priceRow.setAlignItems(FlexComponent.Alignment.CENTER);
            priceRow.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);

            Span price = new Span(FormatUtils.formatInr(svc.getPrice()) + " / " + svc.getPriceUnit());
            price.getStyle().set("font-weight", "800").set("font-size", "16px").set("color", ThemePalette.NAVY);

            HorizontalLayout actions = new HorizontalLayout();
            Button profileBtn = UiFactory.createOutlineButton("View Profile");
            profileBtn.addClickListener(e -> UI.getCurrent().navigate("provider/" + svc.getProvider().getId()));

            Button bookBtn = UiFactory.createPrimaryButton("Book Service");
            bookBtn.addClickListener(e -> new BookingDialog(svc, securityService, userService, bookingService, null).open());

            actions.add(profileBtn, bookBtn);
            priceRow.add(price, actions);

            card.add(topBadges, title, providerInfo, desc, priceRow);
            resultsGrid.add(card);
        }
    }
}
