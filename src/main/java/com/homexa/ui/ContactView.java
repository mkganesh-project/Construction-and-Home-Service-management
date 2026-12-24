package com.homexa.ui;

import com.homexa.ui.components.FooterComponent;
import com.homexa.ui.components.MainLayout;
import com.homexa.ui.components.UiFactory;
import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

/**
 * Public Contact Us page with office coordinates and customer support form.
 */
@Route(value = "contact", layout = MainLayout.class)
@PageTitle("Contact Us | Homexa")
@AnonymousAllowed
public class ContactView extends VerticalLayout {

    public ContactView() {
        setPadding(false);
        setSpacing(false);
        setWidthFull();
        getStyle().set("background", ThemePalette.BG_SECONDARY).set("min-height", "100vh");

        Div container = UiFactory.createSectionContainer();
        container.getStyle().set("padding-top", "40px").set("padding-bottom", "56px");

        container.add(UiFactory.createSectionHeader(
                "Contact Homexa",
                "Get in Touch with Our Support & Engineering Desk",
                "Questions regarding service bookings, contractor onboarding, or project estimates? Reach out below."));

        Div grid = new Div();
        grid.setWidthFull();
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(300px, 1fr))")
                .set("gap", "24px");

        VerticalLayout infoCol = new VerticalLayout();
        infoCol.setPadding(false);
        infoCol.setSpacing(true);
        infoCol.add(
                UiFactory.createKpiCard("Headquarters", "Bengaluru", "100 Feet Road, Indiranagar, Bengaluru 560038", VaadinIcon.MAP_MARKER, ThemePalette.ROYAL_BLUE),
                UiFactory.createKpiCard("Support Email", "support@homexa.in", "Response within 1 business day", VaadinIcon.ENVELOPE, ThemePalette.DARK_BLUE),
                UiFactory.createKpiCard("Helpline", "+91 80 4120 9000", "Monday to Saturday, 9:00 AM - 7:00 PM IST", VaadinIcon.PHONE, ThemePalette.SUCCESS));

        VerticalLayout formCard = UiFactory.createCard();
        H3 formHead = new H3("Send a Message");
        formHead.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
        Paragraph note = new Paragraph("Our support coordinators will follow up on your inquiry.");
        note.getStyle().set("margin", "0").set("font-size", "13px").set("color", ThemePalette.TEXT_SECONDARY);

        TextField name = new TextField("Your Name");
        name.setWidthFull();
        name.setRequired(true);
        EmailField email = new EmailField("Email Address");
        email.setWidthFull();
        email.setRequired(true);
        TextField subject = new TextField("Subject");
        subject.setWidthFull();
        subject.setRequired(true);
        TextArea msg = new TextArea("Message");
        msg.setWidthFull();
        msg.setMinHeight("120px");
        msg.setRequired(true);

        Button sendBtn = UiFactory.createPrimaryButton("Send Inquiry");
        sendBtn.addClickListener(e -> {
            if (name.isEmpty() || email.isEmpty() || email.isInvalid() || subject.isEmpty() || msg.isEmpty()) {
                UiFactory.notifyError("Please fill all required contact fields.");
                return;
            }
            UiFactory.notifySuccess("Thank you, " + name.getValue() + ". Your inquiry has been logged for our team.");
            name.clear();
            email.clear();
            subject.clear();
            msg.clear();
        });

        formCard.add(formHead, note, name, email, subject, msg, sendBtn);
        grid.add(infoCol, formCard);
        container.add(grid);
        add(container, new FooterComponent());
    }
}
