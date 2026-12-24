package com.homexa.ui;

import com.homexa.entity.ProviderProfile;
import com.homexa.entity.Review;
import com.homexa.entity.Service;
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
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import java.util.List;

/**
 * Public service provider profile displaying credentials, published services, reviews, and booking.
 */
@Route(value = "provider", layout = MainLayout.class)
@PageTitle("Provider Profile | Homexa")
@AnonymousAllowed
public class ProviderProfileView extends VerticalLayout implements HasUrlParameter<Long> {

    private final CatalogService catalogService;
    private final SecurityService securityService;
    private final UserService userService;
    private final BookingService bookingService;
    private final Div contentContainer = UiFactory.createSectionContainer();

    public ProviderProfileView(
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
        contentContainer.getStyle().set("padding-top", "36px").set("padding-bottom", "48px");
        add(contentContainer, new FooterComponent());
    }

    @Override
    public void setParameter(BeforeEvent event, Long providerId) {
        contentContainer.removeAll();
        try {
            ProviderProfile provider = catalogService.findProviderById(providerId);
            List<Service> services = catalogService.findServicesByProviderId(providerId).stream()
                    .filter(Service::isActive)
                    .toList();
            List<Review> reviews = catalogService.findReviewsForProvider(providerId);

            // Profile Header Card
            VerticalLayout headerCard = UiFactory.createCard();
            headerCard.setWidthFull();

            HorizontalLayout topRow = new HorizontalLayout();
            topRow.setWidthFull();
            topRow.setAlignItems(FlexComponent.Alignment.CENTER);
            topRow.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
            topRow.getStyle().set("flex-wrap", "wrap").set("gap", "20px");

            HorizontalLayout identity = new HorizontalLayout();
            identity.setAlignItems(FlexComponent.Alignment.CENTER);
            identity.setSpacing(true);
            identity.add(UiFactory.createAvatarCircle(provider.getUser().getFullName(), 76));

            VerticalLayout info = new VerticalLayout();
            info.setPadding(false);
            info.setSpacing(false);
            info.getStyle().set("gap", "6px");

            H2 bizName = new H2(provider.getBusinessName());
            bizName.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);

            Span personSpec = new Span(provider.getUser().getFullName() + " • " + provider.getSpecialization());
            personSpec.getStyle().set("font-weight", "600").set("color", ThemePalette.ROYAL_BLUE).set("font-size", "15px");

            HorizontalLayout badges = new HorizontalLayout();
            badges.getStyle().set("flex-wrap", "wrap").set("gap", "8px");
            badges.add(
                    UiFactory.createAvailabilityBadge(provider.getAvailabilityStatus()),
                    UiFactory.createBadge(provider.getLocation(), "#F1F5F9", ThemePalette.NAVY),
                    UiFactory.createBadge(provider.getExperienceYears() + " Years Experience", "#EFF6FF", ThemePalette.DARK_BLUE),
                    UiFactory.createBadge("Rating " + provider.getAverageRating() + " / 5 (" + provider.getReviewCount() + " reviews)", "#FEF3C7", "#92400E"));
            if (provider.isOffersConstruction()) {
                badges.add(UiFactory.createBadge("Construction Contractor", "#DCFCE7", "#166534"));
            }

            info.add(bizName, personSpec, badges);
            identity.add(info);

            VerticalLayout priceBookCol = new VerticalLayout();
            priceBookCol.setPadding(false);
            priceBookCol.setAlignItems(FlexComponent.Alignment.END);
            Span basePrice = new Span("Starting at " + FormatUtils.formatInr(provider.getBasePrice()));
            basePrice.getStyle().set("font-size", "20px").set("font-weight", "800").set("color", ThemePalette.NAVY);

            Button bookNowBtn = UiFactory.createPrimaryButton("Book Now");
            bookNowBtn.setIcon(VaadinIcon.CALENDAR.create());
            bookNowBtn.setEnabled(!services.isEmpty());
            bookNowBtn.addClickListener(e -> new BookingDialog(
                    services.get(0), securityService, userService, bookingService, null).open());
            priceBookCol.add(basePrice, bookNowBtn);

            topRow.add(identity, priceBookCol);

            Paragraph bio = new Paragraph(provider.getBio() != null ? provider.getBio() : "");
            bio.getStyle().set("margin", "12px 0 0 0").set("color", ThemePalette.TEXT_SECONDARY).set("line-height", "1.6");

            headerCard.add(topRow, bio);

            // Services Section
            H3 svcHeading = new H3("Offered Services");
            svcHeading.getStyle().set("margin", "28px 0 12px 0").set("color", ThemePalette.NAVY);

            Div svcGrid = new Div();
            svcGrid.setWidthFull();
            svcGrid.getStyle()
                    .set("display", "grid")
                    .set("grid-template-columns", "repeat(auto-fit, minmax(280px, 1fr))")
                    .set("gap", "16px");

            if (services.isEmpty()) {
                svcGrid.add(UiFactory.createEmptyState("No Active Services", "This provider has not published individual services yet.", null));
            } else {
                for (Service svc : services) {
                    VerticalLayout svcCard = UiFactory.createCard();
                    svcCard.add(UiFactory.createBadge(svc.getCategory().getName(), "#EFF6FF", ThemePalette.DARK_BLUE));
                    H3 st = new H3(svc.getTitle());
                    st.getStyle().set("margin", "4px 0").set("font-size", "16px").set("color", ThemePalette.NAVY);
                    Paragraph sd = new Paragraph(svc.getDescription());
                    sd.getStyle().set("margin", "0").set("font-size", "13px").set("color", ThemePalette.TEXT_SECONDARY);

                    HorizontalLayout foot = new HorizontalLayout();
                    foot.setWidthFull();
                    foot.setAlignItems(FlexComponent.Alignment.CENTER);
                    foot.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
                    Span sp = new Span(FormatUtils.formatInr(svc.getPrice()) + " " + svc.getPriceUnit());
                    sp.getStyle().set("font-weight", "700").set("color", ThemePalette.NAVY);
                    Button b = UiFactory.createPrimaryButton("Book Now");
                    b.addClickListener(e -> new BookingDialog(svc, securityService, userService, bookingService, null).open());
                    foot.add(sp, b);

                    svcCard.add(st, sd, foot);
                    svcGrid.add(svcCard);
                }
            }

            // Reviews Section
            H3 revHeading = new H3("Customer Ratings & Reviews (" + reviews.size() + ")");
            revHeading.getStyle().set("margin", "28px 0 12px 0").set("color", ThemePalette.NAVY);

            VerticalLayout revList = new VerticalLayout();
            revList.setPadding(false);
            revList.setSpacing(true);
            if (reviews.isEmpty()) {
                revList.add(UiFactory.createEmptyState("No Reviews Yet", "Reviews appear here once customers complete bookings with this professional.", null));
            } else {
                for (Review r : reviews) {
                    VerticalLayout rCard = UiFactory.createCard();
                    rCard.setWidthFull();
                    HorizontalLayout rh = new HorizontalLayout();
                    rh.setWidthFull();
                    rh.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
                    Span cName = new Span(r.getCustomer().getUser().getFullName() + " • " + r.getBooking().getService().getTitle());
                    cName.getStyle().set("font-weight", "700").set("color", ThemePalette.NAVY);
                    Span ratingBadge = UiFactory.createBadge(r.getRating() + " / 5 Stars", "#FEF3C7", "#92400E");
                    rh.add(cName, ratingBadge);

                    Paragraph comment = new Paragraph(r.getComment());
                    comment.getStyle().set("margin", "0").set("color", ThemePalette.TEXT_PRIMARY).set("font-size", "14px");
                    Span date = new Span("Reviewed on " + FormatUtils.formatDateTime(r.getCreatedAt()));
                    date.getStyle().set("font-size", "12px").set("color", ThemePalette.TEXT_SECONDARY);
                    rCard.add(rh, comment, date);
                    revList.add(rCard);
                }
            }

            contentContainer.add(headerCard, svcHeading, svcGrid, revHeading, revList);
        } catch (Exception ex) {
            contentContainer.add(UiFactory.createEmptyState("Provider Not Found", ex.getMessage(), null));
        }
    }
}
