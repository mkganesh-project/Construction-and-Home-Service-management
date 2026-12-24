package com.homexa.ui.components;

import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.RouterLink;
import java.time.LocalDate;

/**
 * Corporate footer rendered across public and application pages.
 */
public class FooterComponent extends Div {

    public FooterComponent() {
        setWidthFull();
        getStyle()
                .set("background", ThemePalette.NAVY)
                .set("color", "#CBD5E1")
                .set("padding", "48px 0 24px 0")
                .set("margin-top", "auto");

        Div container = UiFactory.createSectionContainer();

        Div grid = new Div();
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(220px, 1fr))")
                .set("gap", "32px")
                .set("margin-bottom", "32px");

        Div brandCol = new Div();
        brandCol.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "12px");
        brandCol.add(UiFactory.createBrandLogo(true));
        Paragraph desc = new Paragraph(
                "Homexa connects Indian homeowners with verified home service technicians, interior specialists, and residential construction contractors with transparent milestone tracking.");
        desc.getStyle().set("margin", "0").set("font-size", "14px").set("line-height", "1.6").set("color", "#94A3B8");
        brandCol.add(desc);

        Div linksCol = createLinkColumn("Platform",
                createFooterLink("Home", ""),
                createFooterLink("Browse Services", "services"),
                createFooterLink("Construction & Renovation", "construction"),
                createFooterLink("About Homexa", "about"));

        Div supportCol = createLinkColumn("Support & Access",
                createFooterLink("Frequently Asked Questions", "faq"),
                createFooterLink("Contact Us", "contact"),
                createFooterLink("Sign In", "login"),
                createFooterLink("Create Account", "register"));

        Div contactCol = new Div();
        contactCol.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "8px");
        Span contactHead = new Span("Operations Desk");
        contactHead.getStyle().set("color", ThemePalette.WHITE).set("font-weight", "700").set("font-size", "14px");
        contactCol.add(
                contactHead,
                createMutedLine("Indiranagar 100 Feet Road, Bengaluru 560038"),
                createMutedLine("support@homexa.in"),
                createMutedLine("+91 80 4120 9000 (Mon-Sat, 9 AM - 7 PM)"));

        grid.add(brandCol, linksCol, supportCol, contactCol);

        Div bottomBar = new Div();
        bottomBar.getStyle()
                .set("border-top", "1px solid rgba(148, 163, 184, 0.2)")
                .set("padding-top", "20px")
                .set("display", "flex")
                .set("flex-wrap", "wrap")
                .set("justify-content", "space-between")
                .set("gap", "12px")
                .set("font-size", "13px")
                .set("color", "#94A3B8");
        bottomBar.add(
                new Span("© " + LocalDate.now().getYear() + " Homexa Home Services & Construction Management System."),
                new Span("Academic Engineering Project — Fictional Demonstration Data in Demo Profile"));

        container.add(grid, bottomBar);
        add(container);
    }

    private Div createLinkColumn(String title, RouterLink... links) {
        Div col = new Div();
        col.getStyle().set("display", "flex").set("flex-direction", "column").set("gap", "8px");
        Span head = new Span(title);
        head.getStyle().set("color", ThemePalette.WHITE).set("font-weight", "700").set("font-size", "14px").set("margin-bottom", "4px");
        col.add(head);
        for (RouterLink link : links) {
            col.add(link);
        }
        return col;
    }

    private RouterLink createFooterLink(String label, String route) {
        RouterLink link = new RouterLink();
        link.setText(label);
        link.getElement().setAttribute("href", route.isEmpty() ? "/" : "/" + route);
        link.getStyle()
                .set("color", "#CBD5E1")
                .set("text-decoration", "none")
                .set("font-size", "14px");
        return link;
    }

    private Span createMutedLine(String text) {
        Span span = new Span(text);
        span.getStyle().set("font-size", "14px").set("color", "#94A3B8");
        return span;
    }
}
