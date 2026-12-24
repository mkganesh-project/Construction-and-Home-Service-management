package com.homexa.ui;

import com.homexa.ui.components.FooterComponent;
import com.homexa.ui.components.MainLayout;
import com.homexa.ui.components.UiFactory;
import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.accordion.Accordion;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * Public Frequently Asked Questions page.
 */
@Route(value = "faq", layout = MainLayout.class)
@PageTitle("FAQ | Homexa")
@AnonymousAllowed
public class FaqView extends VerticalLayout {

    public FaqView() {
        setPadding(false);
        setSpacing(false);
        setWidthFull();
        getStyle().set("background", ThemePalette.BG_SECONDARY).set("min-height", "100vh");

        Div container = UiFactory.createSectionContainer();
        container.getStyle().set("padding-top", "40px").set("padding-bottom", "56px");

        container.add(UiFactory.createSectionHeader(
                "Help Center",
                "Frequently Asked Questions",
                "Clear answers about booking appointments, contractor quotations, milestone tracking, and account verification."));

        VerticalLayout card = UiFactory.createCard();
        card.setWidthFull();

        Accordion accordion = new Accordion();
        accordion.setWidthFull();
        accordion.add("How does booking a home service work?",
                createAnswer("Browse the Services Marketplace, filter by category, city, price, or rating, and select Book Service. Choose an available date and time slot—Homexa automatically checks for scheduling conflicts."));
        accordion.add("How are service providers verified on Homexa?",
                createAnswer("Newly registered service providers start with pending status. An Administrator reviews their business details and approves the profile before it becomes visible to homeowners."));
        accordion.add("How does the Construction Management module work?",
                createAnswer("Homeowners submit a quotation request with plot area, location, budget in ₹, and expected completion date. Approved contractors submit cost and duration quotations. Accepting a quotation automatically creates a project with 8 standard milestones."));
        accordion.add("Are real online payments processed on Homexa?",
                createAnswer("No. Homexa records service price estimates, accepted quotation budgets, and logged construction expenses in Indian Rupees (₹) without integrating external payment gateways."));
        accordion.add("Can I leave a rating and review after my service?",
                createAnswer("Yes. Once the service provider marks your booking as Completed, a Submit Review action appears in your Customer Dashboard and updates the provider's average rating."));

        card.add(accordion);
        container.add(card);
        add(container, new FooterComponent());
    }

    private Paragraph createAnswer(String text) {
        Paragraph p = new Paragraph(text);
        p.getStyle().set("margin", "0").set("color", ThemePalette.TEXT_SECONDARY).set("line-height", "1.6");
        return p;
    }
}
