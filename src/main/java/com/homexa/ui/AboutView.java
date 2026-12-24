package com.homexa.ui;

import com.homexa.ui.components.FooterComponent;
import com.homexa.ui.components.MainLayout;
import com.homexa.ui.components.UiFactory;
import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * Public About Us page detailing Homexa's mission and engineering approach.
 */
@Route(value = "about", layout = MainLayout.class)
@PageTitle("About Us | Homexa")
@AnonymousAllowed
public class AboutView extends VerticalLayout {

    public AboutView() {
        setPadding(false);
        setSpacing(false);
        setWidthFull();
        getStyle().set("background", ThemePalette.WHITE).set("min-height", "100vh");

        Div container = UiFactory.createSectionContainer();
        container.getStyle().set("padding-top", "40px").set("padding-bottom", "56px");

        container.add(UiFactory.createSectionHeader(
                "About Homexa",
                "Bringing Engineering Discipline to Home Services & Residential Construction",
                "Homexa was architected as a unified digital platform bridging everyday home maintenance and structured civil construction management."));

        Div grid = new Div();
        grid.setWidthFull();
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(300px, 1fr))")
                .set("gap", "32px")
                .set("align-items", "center");

        Image teamImg = new Image("/images/about-team.jpg", "Homexa architects and residential engineers");
        teamImg.setWidthFull();
        teamImg.getStyle()
                .set("border-radius", "14px")
                .set("object-fit", "cover")
                .set("max-height", "360px")
                .set("box-shadow", "0 12px 28px rgba(15, 23, 42, 0.12)");

        VerticalLayout copy = new VerticalLayout();
        copy.setPadding(false);
        copy.setSpacing(true);

        VerticalLayout card1 = UiFactory.createCard();
        H3 h1 = new H3("Verified Service Ecosystem");
        h1.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
        Paragraph p1 = new Paragraph("Every service professional on Homexa undergoes administrator verification before appearing in marketplace searches, ensuring accountable workmanship across 12 residential categories.");
        p1.getStyle().set("margin", "0").set("color", ThemePalette.TEXT_SECONDARY).set("line-height", "1.6");
        card1.add(h1, p1);

        VerticalLayout card2 = UiFactory.createCard();
        H3 h2 = new H3("Milestone-Driven Construction Transparency");
        h2.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
        Paragraph p2 = new Paragraph("Unlike fragmented contractor workflows, Homexa structures every project into 8 standardized milestones and tracks recorded expenditures against the accepted quotation in real time.");
        p2.getStyle().set("margin", "0").set("color", ThemePalette.TEXT_SECONDARY).set("line-height", "1.6");
        card2.add(h2, p2);

        copy.add(card1, card2);
        grid.add(teamImg, copy);
        container.add(grid);
        add(container, new FooterComponent());
    }
}
