package com.homexa.ui;

import com.homexa.dto.QuotationRequestDto;
import com.homexa.entity.User;
import com.homexa.enums.ConstructionType;
import com.homexa.enums.Role;
import com.homexa.exception.HomexaException;
import com.homexa.security.SecurityService;
import com.homexa.service.ConstructionService;
import com.homexa.ui.components.FooterComponent;
import com.homexa.ui.components.MainLayout;
import com.homexa.ui.components.UiFactory;
import com.homexa.util.FormatUtils;
import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Public construction services page and project quotation request intake form.
 */
@Route(value = "construction", layout = MainLayout.class)
@PageTitle("Construction & Renovation Services | Homexa")
@AnonymousAllowed
public class ConstructionServicesView extends VerticalLayout {

    public ConstructionServicesView(SecurityService securityService, ConstructionService constructionService) {
        setPadding(false);
        setSpacing(false);
        setWidthFull();
        getStyle().set("background", ThemePalette.BG_SECONDARY).set("min-height", "100vh");

        Div container = UiFactory.createSectionContainer();
        container.getStyle().set("padding-top", "36px").set("padding-bottom", "48px");

        container.add(UiFactory.createSectionHeader(
                "Construction & Civil Engineering",
                "Turnkey Home Construction, Renovation & Milestone Control",
                "Request competitive project quotations from approved Homexa contractors and monitor all 8 construction phases with budget transparency."));

        Div split = new Div();
        split.setWidthFull();
        split.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(320px, 1fr))")
                .set("gap", "28px")
                .set("align-items", "start");

        // Left: Construction Services Overview
        VerticalLayout leftCol = new VerticalLayout();
        leftCol.setPadding(false);
        leftCol.setSpacing(true);

        Image banner = new Image("/images/construction-renovation.jpg", "Construction and architectural review");
        banner.setWidthFull();
        banner.getStyle()
                .set("border-radius", "12px")
                .set("object-fit", "cover")
                .set("max-height", "260px");
        leftCol.add(banner);

        for (ConstructionType type : ConstructionType.values()) {
            VerticalLayout card = UiFactory.createCard();
            card.setWidthFull();
            HorizontalLayout row = new HorizontalLayout(VaadinIcon.BUILDING.create(), new H3(type.getDisplayName()));
            row.getStyle().set("align-items", "center").set("color", ThemePalette.NAVY);
            Paragraph p = new Paragraph(describeType(type));
            p.getStyle().set("margin", "0").set("font-size", "13px").set("color", ThemePalette.TEXT_SECONDARY);
            card.add(row, p);
            leftCol.add(card);
        }

        // Right: Quotation Request Form
        VerticalLayout formCard = UiFactory.createCard();
        formCard.setWidthFull();

        H3 formTitle = new H3("Submit Project Quotation Request");
        formTitle.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);

        Paragraph formSub = new Paragraph("Describe your project scope and target budget in ₹. Approved contractors will submit cost and duration quotations.");
        formSub.getStyle().set("margin", "0 0 8px 0").set("font-size", "13px").set("color", ThemePalette.TEXT_SECONDARY);

        TextField projectTitle = new TextField("Project Title");
        projectTitle.setWidthFull();
        projectTitle.setPlaceholder("e.g., 2400 sq.ft Independent House Construction");
        projectTitle.setRequired(true);

        ComboBox<ConstructionType> typeBox = new ComboBox<>("Construction Type");
        typeBox.setWidthFull();
        typeBox.setItems(ConstructionType.values());
        typeBox.setItemLabelGenerator(ConstructionType::getDisplayName);
        typeBox.setValue(ConstructionType.HOME_RENOVATION);
        typeBox.setRequired(true);

        BigDecimalField areaField = new BigDecimalField("Plot / Building Area (sq.ft)");
        areaField.setWidthFull();
        areaField.setValue(new BigDecimal("1200"));
        areaField.setValueChangeMode(ValueChangeMode.LAZY);
        areaField.setRequired(true);

        TextField locationField = new TextField("Project Location");
        locationField.setWidthFull();
        locationField.setPlaceholder("e.g., Whitefield, Bengaluru");
        locationField.setRequired(true);

        BigDecimalField budgetField = new BigDecimalField("Estimated Budget (₹)");
        budgetField.setWidthFull();
        budgetField.setValue(new BigDecimal("1200000"));
        budgetField.setRequired(true);

        // Live Interactive Cost & Timeline Estimator
        VerticalLayout estimatorBox = new VerticalLayout();
        estimatorBox.setWidthFull();
        estimatorBox.setPadding(true);
        estimatorBox.setSpacing(false);
        estimatorBox.getStyle()
                .set("background", "#EFF6FF")
                .set("border", "1px solid #BFDBFE")
                .set("border-radius", "10px")
                .set("gap", "6px");

        Span estHeader = new Span("Live Homexa Cost & Duration Estimator");
        estHeader.getStyle().set("font-size", "12px").set("font-weight", "700").set("color", ThemePalette.DARK_BLUE);
        Span estValue = new Span();
        estValue.getStyle().set("font-size", "14px").set("font-weight", "700").set("color", ThemePalette.NAVY);
        Button applyEstBtn = UiFactory.createOutlineButton("Apply Suggested Budget & Date");
        applyEstBtn.getStyle().set("font-size", "12px");

        DatePicker completionDate = new DatePicker("Expected Completion Date");
        completionDate.setWidthFull();
        completionDate.setMin(LocalDate.now().plusDays(7));
        completionDate.setValue(LocalDate.now().plusMonths(4));
        completionDate.setRequired(true);

        Runnable updateEstimator = () -> {
            ConstructionType t = typeBox.getValue() != null ? typeBox.getValue() : ConstructionType.HOME_RENOVATION;
            BigDecimal area = areaField.getValue() != null && areaField.getValue().signum() > 0
                    ? areaField.getValue()
                    : new BigDecimal("1000");
            BigDecimal ratePerSqFt = switch (t) {
                case NEW_HOME_CONSTRUCTION -> new BigDecimal("1850");
                case HOME_RENOVATION -> new BigDecimal("850");
                case INTERIOR_DESIGNING -> new BigDecimal("1100");
                case ARCHITECTURAL_PLANNING -> new BigDecimal("45");
                case FLOORING_AND_CIVIL_WORKS -> new BigDecimal("320");
            };
            int estDays = switch (t) {
                case NEW_HOME_CONSTRUCTION -> 180;
                case HOME_RENOVATION -> 95;
                case INTERIOR_DESIGNING -> 75;
                case ARCHITECTURAL_PLANNING -> 30;
                case FLOORING_AND_CIVIL_WORKS -> 45;
            };
            BigDecimal suggested = area.multiply(ratePerSqFt);
            estValue.setText("Benchmark: " + FormatUtils.formatInr(ratePerSqFt) + "/sq.ft  •  Suggested Total: "
                    + FormatUtils.formatInr(suggested) + "  •  Est. Duration: ~" + estDays + " days");
        };

        applyEstBtn.addClickListener(e -> {
            ConstructionType t = typeBox.getValue() != null ? typeBox.getValue() : ConstructionType.HOME_RENOVATION;
            BigDecimal area = areaField.getValue() != null && areaField.getValue().signum() > 0
                    ? areaField.getValue()
                    : new BigDecimal("1000");
            BigDecimal ratePerSqFt = switch (t) {
                case NEW_HOME_CONSTRUCTION -> new BigDecimal("1850");
                case HOME_RENOVATION -> new BigDecimal("850");
                case INTERIOR_DESIGNING -> new BigDecimal("1100");
                case ARCHITECTURAL_PLANNING -> new BigDecimal("45");
                case FLOORING_AND_CIVIL_WORKS -> new BigDecimal("320");
            };
            int estDays = switch (t) {
                case NEW_HOME_CONSTRUCTION -> 180;
                case HOME_RENOVATION -> 95;
                case INTERIOR_DESIGNING -> 75;
                case ARCHITECTURAL_PLANNING -> 30;
                case FLOORING_AND_CIVIL_WORKS -> 45;
            };
            budgetField.setValue(area.multiply(ratePerSqFt));
            completionDate.setValue(LocalDate.now().plusDays(estDays));
            UiFactory.notifySuccess("Applied benchmark budget and timeline to your quotation request.");
        });

        typeBox.addValueChangeListener(e -> updateEstimator.run());
        areaField.addValueChangeListener(e -> updateEstimator.run());
        updateEstimator.run();
        estimatorBox.add(estHeader, estValue, applyEstBtn);

        TextArea descriptionArea = new TextArea("Project Scope & Requirements");
        descriptionArea.setWidthFull();
        descriptionArea.setMinHeight("110px");
        descriptionArea.setPlaceholder("Specify rooms, structural requirements, materials, or architectural preferences...");
        descriptionArea.setRequired(true);

        formCard.add(formTitle, formSub, projectTitle, typeBox, areaField, estimatorBox, locationField, budgetField, completionDate, descriptionArea);

        Optional<User> currentUser = securityService.getCurrentUser();
        if (currentUser.isEmpty()) {
            Span notice = new Span("Sign in as a Customer to submit this quotation request to contractors.");
            notice.getStyle().set("font-size", "13px").set("color", ThemePalette.AMBER).set("font-weight", "600");
            Button loginBtn = UiFactory.createPrimaryButton("Sign In to Submit Request");
            loginBtn.setWidthFull();
            loginBtn.addClickListener(e -> UI.getCurrent().navigate("login"));
            formCard.add(notice, loginBtn);
        } else if (currentUser.get().getRole() != Role.CUSTOMER) {
            Span notice = new Span("Logged in as " + currentUser.get().getRole().getDisplayName()
                    + ". Only Customer accounts can submit project quotation requests.");
            notice.getStyle().set("font-size", "13px").set("color", ThemePalette.ERROR).set("font-weight", "600");
            formCard.add(notice);
        } else {
            Button submitBtn = UiFactory.createPrimaryButton("Request Contractor Quotations");
            submitBtn.setWidthFull();
            submitBtn.addClickListener(e -> {
                if (projectTitle.isEmpty() || typeBox.isEmpty() || areaField.isEmpty()
                        || locationField.isEmpty() || budgetField.isEmpty()
                        || completionDate.isEmpty() || descriptionArea.isEmpty()) {
                    UiFactory.notifyError("Please complete all required project fields.");
                    return;
                }
                try {
                    QuotationRequestDto dto = new QuotationRequestDto();
                    dto.setProjectTitle(projectTitle.getValue());
                    dto.setConstructionType(typeBox.getValue());
                    dto.setAreaSqFt(areaField.getValue());
                    dto.setProjectLocation(locationField.getValue());
                    dto.setEstimatedBudget(budgetField.getValue());
                    dto.setExpectedCompletionDate(completionDate.getValue());
                    dto.setDescription(descriptionArea.getValue());

                    var saved = constructionService.createQuotationRequest(currentUser.get().getId(), dto);
                    UiFactory.notifySuccess("Quotation request " + saved.getRequestReference()
                            + " submitted! View incoming contractor quotes in your dashboard.");
                    UI.getCurrent().navigate("customer/dashboard");
                } catch (HomexaException ex) {
                    UiFactory.notifyError(ex.getMessage());
                }
            });
            formCard.add(submitBtn);
        }

        split.add(leftCol, formCard);
        container.add(split);
        add(container, new FooterComponent());
    }

    private String describeType(ConstructionType type) {
        return switch (type) {
            case NEW_HOME_CONSTRUCTION -> "Complete G+1 or duplex residential civil execution from foundation to handover.";
            case HOME_RENOVATION -> "Kitchen, bathroom, structural alteration, and whole-home modernization.";
            case INTERIOR_DESIGNING -> "Modular cabinetry, lighting layouts, false ceilings, and space ergonomics.";
            case ARCHITECTURAL_PLANNING -> "Sanction blueprints, structural engineering drawings, and Vastu-aligned layouts.";
            case FLOORING_AND_CIVIL_WORKS -> "Italian marble, vitrified tiling, waterproofing, and concrete finishing.";
        };
    }
}
