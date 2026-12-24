package com.homexa.ui;

import com.homexa.dto.RegistrationRequest;
import com.homexa.enums.Role;
import com.homexa.exception.HomexaException;
import com.homexa.service.UserService;
import com.homexa.ui.components.FooterComponent;
import com.homexa.ui.components.MainLayout;
import com.homexa.ui.components.UiFactory;
import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import java.math.BigDecimal;

/**
 * Public registration page for Homeowners (Customer) and Professionals (Service Provider).
 * Administrator creation is strictly prohibited from public registration.
 */
@Route(value = "register", layout = MainLayout.class)
@PageTitle("Create Account | Homexa")
@AnonymousAllowed
public class RegisterView extends VerticalLayout {

    public RegisterView(UserService userService) {
        setPadding(false);
        setSpacing(false);
        setWidthFull();
        getStyle().set("background", ThemePalette.BG_SECONDARY).set("min-height", "100vh");

        Div container = UiFactory.createSectionContainer();
        container.getStyle()
                .set("padding-top", "36px")
                .set("padding-bottom", "48px")
                .set("display", "flex")
                .set("justify-content", "center");

        VerticalLayout card = UiFactory.createCard();
        card.setWidth("min(580px, 95vw)");

        H2 title = new H2("Create Your Homexa Account");
        title.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);

        Paragraph sub = new Paragraph("Register as a Homeowner to book services or as a Service Provider / Contractor to receive requests.");
        sub.getStyle().set("margin", "0 0 8px 0").set("font-size", "14px").set("color", ThemePalette.TEXT_SECONDARY);

        ComboBox<Role> roleBox = new ComboBox<>("Account Type");
        roleBox.setWidthFull();
        roleBox.setItems(Role.CUSTOMER, Role.PROVIDER);
        roleBox.setItemLabelGenerator(Role::getDisplayName);
        roleBox.setValue(Role.CUSTOMER);
        roleBox.setRequired(true);

        TextField fullNameField = new TextField("Full Name");
        fullNameField.setWidthFull();
        fullNameField.setRequired(true);

        EmailField emailField = new EmailField("Email Address");
        emailField.setWidthFull();
        emailField.setRequired(true);

        PasswordField passwordField = new PasswordField("Password (min 6 characters)");
        passwordField.setWidthFull();
        passwordField.setRequired(true);

        TextField phoneField = new TextField("Phone Number");
        phoneField.setWidthFull();
        phoneField.setRequired(true);

        TextField cityField = new TextField("City");
        cityField.setWidthFull();
        cityField.setPlaceholder("e.g., Bengaluru, Pune, Hyderabad");
        cityField.setRequired(true);

        // Customer fields
        VerticalLayout customerFields = new VerticalLayout();
        customerFields.setPadding(false);
        customerFields.setWidthFull();
        TextField addressField = new TextField("Residential Address");
        addressField.setWidthFull();
        TextField pincodeField = new TextField("Pincode");
        pincodeField.setWidthFull();
        customerFields.add(addressField, pincodeField);

        // Provider fields
        VerticalLayout providerFields = new VerticalLayout();
        providerFields.setPadding(false);
        providerFields.setWidthFull();
        providerFields.setVisible(false);

        TextField bizField = new TextField("Business / Firm Name");
        bizField.setWidthFull();
        TextField specField = new TextField("Primary Specialization");
        specField.setWidthFull();
        specField.setPlaceholder("e.g., Electrical Services, Civil Construction");
        IntegerField expField = new IntegerField("Years of Experience");
        expField.setWidthFull();
        expField.setMin(0);
        expField.setMax(60);
        expField.setValue(3);
        BigDecimalField priceField = new BigDecimalField("Base Service Price (₹)");
        priceField.setWidthFull();
        priceField.setValue(new BigDecimal("599"));
        Checkbox constructionBox = new Checkbox("I also accept residential construction / renovation quotation requests");
        TextArea bioField = new TextArea("Professional Bio");
        bioField.setWidthFull();
        providerFields.add(bizField, specField, expField, priceField, constructionBox, bioField);

        roleBox.addValueChangeListener(e -> {
            boolean isProvider = e.getValue() == Role.PROVIDER;
            customerFields.setVisible(!isProvider);
            providerFields.setVisible(isProvider);
        });

        Button submitBtn = UiFactory.createPrimaryButton("Create Account");
        submitBtn.setWidthFull();
        submitBtn.addClickListener(e -> {
            if (fullNameField.isEmpty() || emailField.isEmpty() || emailField.isInvalid()
                    || passwordField.isEmpty() || passwordField.getValue().length() < 6
                    || phoneField.isEmpty() || phoneField.getValue().trim().length() < 10
                    || cityField.isEmpty()) {
                UiFactory.notifyError("Please fill all required fields with valid values (10+ digit phone, 6+ char password).");
                return;
            }
            try {
                RegistrationRequest req = new RegistrationRequest();
                req.setRole(roleBox.getValue());
                req.setFullName(fullNameField.getValue());
                req.setEmail(emailField.getValue());
                req.setPassword(passwordField.getValue());
                req.setPhone(phoneField.getValue());
                req.setCity(cityField.getValue());
                req.setAddress(addressField.getValue());
                req.setPincode(pincodeField.getValue());
                req.setBusinessName(bizField.getValue());
                req.setSpecialization(specField.getValue());
                req.setExperienceYears(expField.getValue() != null ? expField.getValue() : 1);
                req.setBasePrice(priceField.getValue() != null ? priceField.getValue() : new BigDecimal("500"));
                req.setOffersConstruction(constructionBox.getValue());
                req.setBio(bioField.getValue());

                userService.register(req);
                UiFactory.notifySuccess("Account registered successfully! You can now sign in.");
                UI.getCurrent().navigate("login");
            } catch (HomexaException ex) {
                UiFactory.notifyError(ex.getMessage());
            }
        });

        Button loginLink = UiFactory.createOutlineButton("Already registered? Sign In");
        loginLink.setWidthFull();
        loginLink.addClickListener(e -> UI.getCurrent().navigate("login"));

        card.add(title, sub, roleBox, fullNameField, emailField, passwordField, phoneField, cityField,
                customerFields, providerFields, submitBtn, loginLink);
        card.setAlignItems(FlexComponent.Alignment.STRETCH);

        container.add(card);
        add(container, new FooterComponent());
    }
}
