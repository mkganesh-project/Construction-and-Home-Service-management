package com.homexa.ui.customer;

import com.homexa.dto.ProjectFinancialSummary;
import com.homexa.dto.QuotationRequestDto;
import com.homexa.entity.Booking;
import com.homexa.entity.ConstructionProject;
import com.homexa.entity.CustomerProfile;
import com.homexa.entity.GstInvoice;
import com.homexa.entity.Notification;
import com.homexa.entity.Quotation;
import com.homexa.entity.QuotationRequest;
import com.homexa.entity.Review;
import com.homexa.entity.Service;
import com.homexa.entity.User;
import com.homexa.enums.BookingStatus;
import com.homexa.enums.ConstructionType;
import com.homexa.enums.InvoiceStatus;
import com.homexa.enums.QuotationStatus;
import com.homexa.enums.Role;
import com.homexa.exception.HomexaException;
import com.homexa.security.SecurityService;
import com.homexa.service.BookingService;
import com.homexa.service.CatalogService;
import com.homexa.service.ConstructionService;
import com.homexa.service.InvoiceService;
import com.homexa.service.NotificationService;
import com.homexa.service.UserService;
import com.homexa.ui.components.BookingDialog;
import com.homexa.ui.components.FooterComponent;
import com.homexa.ui.components.GstInvoiceDialog;
import com.homexa.ui.components.MainLayout;
import com.homexa.ui.components.PaymentGatewayDialog;
import com.homexa.ui.components.ProjectDetailsPanel;
import com.homexa.ui.components.UiFactory;
import com.homexa.util.FormatUtils;
import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Homeowner dashboard for booking services, tracking statuses, requesting construction quotes,
 * monitoring project milestones & expenditures, submitting reviews, and managing profile.
 */
@Route(value = "customer/dashboard", layout = MainLayout.class)
@PageTitle("Customer Dashboard | Homexa")
@RolesAllowed("CUSTOMER")
public class CustomerDashboardView extends VerticalLayout {

    private final SecurityService securityService;
    private final UserService userService;
    private final CatalogService catalogService;
    private final BookingService bookingService;
    private final ConstructionService constructionService;
    private final NotificationService notificationService;
    private final InvoiceService invoiceService;

    private final Div container = UiFactory.createSectionContainer();
    private final Div kpiGrid = new Div();
    private final Div tabContent = new Div();
    private Tabs tabs;

    public CustomerDashboardView(
            SecurityService securityService,
            UserService userService,
            CatalogService catalogService,
            BookingService bookingService,
            ConstructionService constructionService,
            NotificationService notificationService,
            InvoiceService invoiceService) {
        this.securityService = securityService;
        this.userService = userService;
        this.catalogService = catalogService;
        this.bookingService = bookingService;
        this.constructionService = constructionService;
        this.notificationService = notificationService;
        this.invoiceService = invoiceService;

        setPadding(false);
        setSpacing(false);
        setWidthFull();
        getStyle().set("background", ThemePalette.BG_SECONDARY).set("min-height", "100vh");

        container.getStyle().set("padding-top", "28px").set("padding-bottom", "48px");
        User user = securityService.requireCurrentUser();

        HorizontalLayout dashTop = new HorizontalLayout();
        dashTop.setWidthFull();
        dashTop.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        dashTop.setAlignItems(FlexComponent.Alignment.CENTER);
        dashTop.getStyle().set("flex-wrap", "wrap").set("gap", "12px");
        dashTop.add(
                UiFactory.createSectionHeader(
                        "Homeowner Portal",
                        "Welcome back, " + user.getFullName(),
                        "Manage service appointments, construction quotations, project timelines, and reviews."),
                UiFactory.createLiveClockBadge("Live Time: "));
        container.add(dashTop);

        kpiGrid.setWidthFull();
        kpiGrid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(210px, 1fr))")
                .set("gap", "16px")
                .set("margin-bottom", "24px");

        Tab bookingsTab = new Tab("My Bookings");
        Tab servicesTab = new Tab("Available Services");
        Tab quotesTab = new Tab("Construction Quotations");
        Tab projectsTab = new Tab("Construction Projects");
        Tab invoicesTab = new Tab("Billing & GST Invoices");
        Tab notificationsTab = new Tab("Notifications");
        Tab profileReviewsTab = new Tab("Profile & Reviews");

        tabs = new Tabs(bookingsTab, servicesTab, quotesTab, projectsTab, invoicesTab, notificationsTab, profileReviewsTab);
        tabs.setWidthFull();
        tabs.getStyle().set("background", ThemePalette.WHITE).set("border-radius", "10px").set("border", "1px solid " + ThemePalette.BORDER);

        tabContent.setWidthFull();
        tabContent.getStyle().set("margin-top", "20px");

        tabs.addSelectedChangeListener(e -> renderActiveTab());

        container.add(kpiGrid, tabs, tabContent);
        add(container, new FooterComponent());

        refreshKpis();
        renderActiveTab();
    }

    private void refreshKpis() {
        kpiGrid.removeAll();
        Long userId = securityService.requireCurrentUser().getId();
        List<Booking> bookings = bookingService.findCustomerBookings(userId);
        List<QuotationRequest> requests = constructionService.findCustomerQuotationRequests(userId);
        List<ConstructionProject> projects = constructionService.findCustomerProjects(userId);
        long unread = notificationService.countUnread(userId);

        tabs.getTabAt(0).setLabel("My Bookings (" + bookings.size() + ")");
        tabs.getTabAt(3).setLabel("Construction Projects (" + projects.size() + ")");
        tabs.getTabAt(4).setLabel(unread > 0 ? "Notifications (" + unread + " unread)" : "Notifications");

        long activeBookings = bookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.PENDING
                        || b.getStatus() == BookingStatus.CONFIRMED
                        || b.getStatus() == BookingStatus.IN_PROGRESS)
                .count();
        long completedBookings = bookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.COMPLETED)
                .count();

        kpiGrid.add(
                UiFactory.createKpiCard("Active / Upcoming Bookings", String.valueOf(activeBookings), "Pending, Confirmed & In Progress", VaadinIcon.CALENDAR, ThemePalette.ROYAL_BLUE),
                UiFactory.createKpiCard("Completed Services", String.valueOf(completedBookings), "Eligible for rating & review", VaadinIcon.CHECK_CIRCLE, ThemePalette.SUCCESS),
                UiFactory.createKpiCard("Quotation Requests", String.valueOf(requests.size()), "Construction & renovation", VaadinIcon.FILE_TEXT, ThemePalette.AMBER),
                UiFactory.createKpiCard("Construction Projects", String.valueOf(projects.size()), unread + " unread notification(s)", VaadinIcon.BUILDING, ThemePalette.DARK_BLUE));
    }

    private void renderActiveTab() {
        tabContent.removeAll();
        int index = tabs.getSelectedIndex();
        switch (index) {
            case 0 -> tabContent.add(buildBookingsSection());
            case 1 -> tabContent.add(buildAvailableServicesSection());
            case 2 -> tabContent.add(buildQuotationsSection());
            case 3 -> tabContent.add(buildProjectsSection());
            case 4 -> tabContent.add(buildInvoicesSection());
            case 5 -> tabContent.add(buildNotificationsSection());
            case 6 -> tabContent.add(buildProfileAndReviewsSection());
            default -> tabContent.add(buildBookingsSection());
        }
    }

    private VerticalLayout buildBookingsSection() {
        VerticalLayout wrapper = UiFactory.createCard();
        wrapper.setWidthFull();

        User user = securityService.requireCurrentUser();
        List<Booking> allBookings = bookingService.findCustomerBookings(user.getId());

        H3 heading = new H3("Upcoming Bookings & Service History (" + allBookings.size() + ")");
        heading.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
        wrapper.add(heading);

        if (allBookings.isEmpty()) {
            Button explore = UiFactory.createPrimaryButton("Browse Services");
            explore.addClickListener(e -> tabs.setSelectedIndex(1));
            wrapper.add(UiFactory.createEmptyState("No Bookings Yet", "Book your first verified home service from the Available Services tab.", explore));
            return wrapper;
        }

        Grid<Booking> grid = new Grid<>(Booking.class, false);
        grid.setAllRowsVisible(true);
        grid.addColumn(Booking::getBookingReference).setHeader("Reference").setAutoWidth(true);
        grid.addColumn(b -> b.getService().getTitle()).setHeader("Service").setFlexGrow(2);
        grid.addColumn(b -> b.getProvider().getBusinessName()).setHeader("Provider").setFlexGrow(1);
        grid.addColumn(b -> FormatUtils.formatDate(b.getScheduledDate()) + " (" + b.getScheduledTimeSlot() + ")").setHeader("Schedule").setAutoWidth(true);
        grid.addColumn(b -> FormatUtils.formatDateTime(b.getCreatedAt())).setHeader("Booked On").setAutoWidth(true);
        grid.addColumn(b -> FormatUtils.formatDateTime(b.getUpdatedAt())).setHeader("Last Updated").setAutoWidth(true);
        grid.addColumn(b -> FormatUtils.formatInr(b.getQuotedPrice())).setHeader("Estimate").setAutoWidth(true);
        grid.addComponentColumn(b -> UiFactory.createBookingStatusBadge(b.getStatus())).setHeader("Status").setAutoWidth(true);
        grid.addColumn(b -> b.getProviderNotes() != null ? b.getProviderNotes() : "-").setHeader("Provider Notes").setFlexGrow(1);
        grid.addComponentColumn(b -> buildCustomerBookingActions(b, user.getId())).setHeader("Actions").setAutoWidth(true);

        ComboBox<BookingStatus> statusFilter = new ComboBox<>("Filter by Status");
        statusFilter.setItems(BookingStatus.values());
        statusFilter.setItemLabelGenerator(BookingStatus::getDisplayName);
        statusFilter.setClearButtonVisible(true);
        statusFilter.setPlaceholder("All Statuses");
        statusFilter.addValueChangeListener(e -> {
            BookingStatus selected = e.getValue();
            if (selected == null) {
                grid.setItems(allBookings);
            } else {
                grid.setItems(allBookings.stream().filter(b -> b.getStatus() == selected).toList());
            }
        });

        grid.setItems(allBookings);
        wrapper.add(statusFilter, grid);
        return wrapper;
    }

    private HorizontalLayout buildCustomerBookingActions(Booking booking, Long userId) {
        HorizontalLayout actions = new HorizontalLayout();
        if (booking.getStatus() == BookingStatus.PENDING || booking.getStatus() == BookingStatus.CONFIRMED) {
            Button cancelBtn = UiFactory.createOutlineButton("Cancel");
            cancelBtn.getStyle().set("color", ThemePalette.ERROR).set("border-color", "#FCA5A5");
            cancelBtn.addClickListener(e -> {
                ConfirmDialog confirm = new ConfirmDialog();
                confirm.setHeader("Cancel Booking " + booking.getBookingReference() + "?");
                confirm.setText("Are you sure you want to cancel '" + booking.getService().getTitle() + "'?");
                confirm.setCancelable(true);
                confirm.setConfirmText("Yes, Cancel Booking");
                confirm.setConfirmButtonTheme("error primary");
                confirm.addConfirmListener(ev -> {
                    try {
                        bookingService.transitionBookingStatus(userId, Role.CUSTOMER, booking.getId(), BookingStatus.CANCELLED, null);
                        UiFactory.notifySuccess("Booking cancelled.");
                        refreshKpis();
                        renderActiveTab();
                    } catch (HomexaException ex) {
                        UiFactory.notifyError(ex.getMessage());
                    }
                });
                confirm.open();
            });
            actions.add(cancelBtn);
        } else if (booking.getStatus() == BookingStatus.COMPLETED && booking.getReview() == null) {
            Button reviewBtn = UiFactory.createPrimaryButton("Rate & Review");
            reviewBtn.addClickListener(e -> openReviewDialog(booking, userId));
            actions.add(reviewBtn);
        } else if (booking.getReview() != null) {
            actions.add(UiFactory.createBadge("Reviewed (" + booking.getReview().getRating() + "/5)", "#DCFCE7", "#166534"));
        }
        if (booking.getStatus() == BookingStatus.COMPLETED) {
            invoiceService.findByBookingId(booking.getId()).ifPresent(inv -> {
                if (inv.getStatus() == InvoiceStatus.PAID) {
                    Button billBtn = UiFactory.createOutlineButton("View Paid Bill");
                    billBtn.addClickListener(e -> new GstInvoiceDialog(inv, false, null, invoiceService, () -> {
                        refreshKpis();
                        renderActiveTab();
                    }).open());
                    actions.add(billBtn);
                } else {
                    Button payBtn = UiFactory.createPrimaryButton("Pay " + FormatUtils.formatInr(inv.getGrandTotal()));
                    payBtn.getStyle().set("background", ThemePalette.SUCCESS);
                    payBtn.addClickListener(e -> new PaymentGatewayDialog(inv, userId, invoiceService, () -> {
                        refreshKpis();
                        renderActiveTab();
                    }).open());
                    actions.add(payBtn);
                }
            });
        }
        return actions;
    }

    private VerticalLayout buildInvoicesSection() {
        VerticalLayout wrapper = UiFactory.createCard();
        wrapper.setWidthFull();
        H3 heading = new H3("Billing & Indian GST Electronic Invoices");
        heading.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
        wrapper.add(heading);

        Long userId = securityService.requireCurrentUser().getId();
        List<GstInvoice> invoices = invoiceService.findCustomerInvoices(userId);

        java.math.BigDecimal totalBilled = invoices.stream().map(GstInvoice::getGrandTotal)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        java.math.BigDecimal totalPaid = invoices.stream().filter(i -> i.getStatus() == InvoiceStatus.PAID)
                .map(GstInvoice::getGrandTotal).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        Div summaryRow = new Div();
        summaryRow.setWidthFull();
        summaryRow.getStyle().set("display", "grid").set("grid-template-columns", "repeat(auto-fit, minmax(180px, 1fr))").set("gap", "12px");
        summaryRow.add(
                UiFactory.createKpiCard("Total Bills Received", String.valueOf(invoices.size()), "Indian GST Tax Invoices", VaadinIcon.INVOICE, ThemePalette.ROYAL_BLUE),
                UiFactory.createKpiCard("Total Paid", FormatUtils.formatInr(totalPaid), "Settled e-Invoices", VaadinIcon.CHECK_CIRCLE, ThemePalette.SUCCESS),
                UiFactory.createKpiCard("Pending Payment", FormatUtils.formatInr(totalBilled.subtract(totalPaid)), "Due to service providers", VaadinIcon.WALLET, ThemePalette.AMBER));
        wrapper.add(summaryRow);

        if (invoices.isEmpty()) {
            wrapper.add(UiFactory.createEmptyState("No GST Invoices Yet",
                    "Once a service provider completes your work and sends the GST e-Invoice, it will appear here.", null));
            return wrapper;
        }

        Grid<GstInvoice> grid = new Grid<>(GstInvoice.class, false);
        grid.setAllRowsVisible(true);
        grid.addColumn(GstInvoice::getInvoiceNumber).setHeader("Invoice No").setAutoWidth(true);
        grid.addColumn(i -> i.getProvider().getBusinessName()).setHeader("Provider").setAutoWidth(true);
        grid.addColumn(GstInvoice::getServiceTitle).setHeader("Service").setFlexGrow(2);
        grid.addColumn(i -> FormatUtils.formatInr(i.getTaxableValue())).setHeader("Taxable").setAutoWidth(true);
        grid.addColumn(i -> FormatUtils.formatInr(i.getTotalGstAmount())).setHeader("CGST+SGST").setAutoWidth(true);
        grid.addColumn(i -> FormatUtils.formatInr(i.getGrandTotal())).setHeader("Grand Total").setAutoWidth(true);
        grid.addColumn(i -> FormatUtils.formatDateTime(i.getInvoiceDate())).setHeader("Issued On").setAutoWidth(true);
        grid.addComponentColumn(i -> UiFactory.createBadge(
                i.getStatus().getDisplayName(),
                i.getStatus() == InvoiceStatus.PAID ? "#DCFCE7" : "#FEF3C7",
                i.getStatus() == InvoiceStatus.PAID ? "#166534" : "#92400E")).setHeader("Status").setAutoWidth(true);
        grid.addComponentColumn(i -> {
            HorizontalLayout rowActions = new HorizontalLayout();
            Button viewBtn = UiFactory.createOutlineButton("View Bill");
            viewBtn.addClickListener(e -> new GstInvoiceDialog(i, true, userId, invoiceService, () -> {
                refreshKpis();
                renderActiveTab();
            }).open());
            rowActions.add(viewBtn);
            if (i.getStatus() != InvoiceStatus.PAID) {
                Button payBtn = UiFactory.createPrimaryButton("Pay Now");
                payBtn.getStyle().set("background", ThemePalette.SUCCESS);
                payBtn.addClickListener(e -> new PaymentGatewayDialog(i, userId, invoiceService, () -> {
                    refreshKpis();
                    renderActiveTab();
                }).open());
                rowActions.add(payBtn);
            }
            return rowActions;
        }).setHeader("Action").setAutoWidth(true);
        grid.setItems(invoices);
        wrapper.add(grid);
        return wrapper;
    }

    private void openReviewDialog(Booking booking, Long userId) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Rate & Review: " + booking.getService().getTitle());
        dialog.setWidth("min(460px, 94vw)");

        ComboBox<Integer> ratingBox = new ComboBox<>("Rating (1 to 5 Stars)");
        ratingBox.setWidthFull();
        ratingBox.setItems(5, 4, 3, 2, 1);
        ratingBox.setValue(5);

        TextArea commentArea = new TextArea("Your Review");
        commentArea.setWidthFull();
        commentArea.setMinHeight("100px");
        commentArea.setPlaceholder("Share workmanship quality, punctuality, and pricing clarity...");

        Button submit = UiFactory.createPrimaryButton("Submit Review");
        submit.addClickListener(e -> {
            if (ratingBox.isEmpty() || commentArea.isEmpty()) {
                UiFactory.notifyError("Please enter both a rating and a review comment.");
                return;
            }
            try {
                bookingService.submitReview(userId, booking.getId(), ratingBox.getValue(), commentArea.getValue());
                UiFactory.notifySuccess("Thank you! Your review has been published.");
                dialog.close();
                renderActiveTab();
            } catch (HomexaException ex) {
                UiFactory.notifyError(ex.getMessage());
            }
        });

        VerticalLayout body = new VerticalLayout(ratingBox, commentArea, submit);
        body.setPadding(false);
        dialog.add(body);
        dialog.open();
    }

    private VerticalLayout buildAvailableServicesSection() {
        VerticalLayout wrapper = UiFactory.createCard();
        wrapper.setWidthFull();
        H3 heading = new H3("Available Verified Services");
        heading.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);

        TextField filterField = new TextField();
        filterField.setPlaceholder("Filter by service, category, or city...");
        filterField.setPrefixComponent(VaadinIcon.SEARCH.create());
        filterField.setWidthFull();

        Div grid = new Div();
        grid.setWidthFull();
        grid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(280px, 1fr))")
                .set("gap", "16px");

        Runnable loadCards = () -> {
            grid.removeAll();
            List<Service> services = catalogService.searchServices(filterField.getValue(), null, null, null, null);
            for (Service svc : services) {
                VerticalLayout card = UiFactory.createCard();
                card.add(UiFactory.createBadge(svc.getCategory().getName(), "#EFF6FF", ThemePalette.DARK_BLUE));
                Span title = new Span(svc.getTitle());
                title.getStyle().set("font-weight", "700").set("color", ThemePalette.NAVY);
                Span pro = new Span(svc.getProvider().getBusinessName() + " • " + svc.getProvider().getLocation());
                pro.getStyle().set("font-size", "13px").set("color", ThemePalette.TEXT_SECONDARY);
                Span price = new Span(FormatUtils.formatInr(svc.getPrice()) + " " + svc.getPriceUnit());
                price.getStyle().set("font-weight", "800").set("color", ThemePalette.ROYAL_BLUE);
                Button bookBtn = UiFactory.createPrimaryButton("Book Service");
                bookBtn.addClickListener(e -> new BookingDialog(svc, securityService, userService, bookingService, () -> {
                    refreshKpis();
                    tabs.setSelectedIndex(0);
                }).open());
                card.add(title, pro, price, bookBtn);
                grid.add(card);
            }
        };

        filterField.setValueChangeMode(ValueChangeMode.LAZY);
        filterField.addValueChangeListener(e -> loadCards.run());
        loadCards.run();

        wrapper.add(heading, filterField, grid);
        return wrapper;
    }

    private VerticalLayout buildQuotationsSection() {
        VerticalLayout wrapper = new VerticalLayout();
        wrapper.setPadding(false);
        wrapper.setSpacing(true);
        wrapper.setWidthFull();

        Long userId = securityService.requireCurrentUser().getId();

        // Inline New Quotation Request Card
        VerticalLayout formCard = UiFactory.createCard();
        formCard.setWidthFull();
        H3 formTitle = new H3("Request a New Construction / Renovation Quotation");
        formTitle.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);

        HorizontalLayout row1 = new HorizontalLayout();
        row1.setWidthFull();
        row1.getStyle().set("flex-wrap", "wrap");
        TextField projTitle = new TextField("Project Title");
        projTitle.getStyle().set("flex", "2 1 240px");
        ComboBox<ConstructionType> typeBox = new ComboBox<>("Construction Type");
        typeBox.setItems(ConstructionType.values());
        typeBox.setItemLabelGenerator(ConstructionType::getDisplayName);
        typeBox.setValue(ConstructionType.HOME_RENOVATION);
        typeBox.getStyle().set("flex", "1 1 200px");
        row1.add(projTitle, typeBox);

        HorizontalLayout row2 = new HorizontalLayout();
        row2.setWidthFull();
        row2.getStyle().set("flex-wrap", "wrap");
        BigDecimalField areaField = new BigDecimalField("Area (sq.ft)");
        areaField.setValue(new BigDecimal("1000"));
        TextField locField = new TextField("Project Location");
        BigDecimalField budgetField = new BigDecimalField("Estimated Budget (₹)");
        budgetField.setValue(new BigDecimal("950000"));
        DatePicker datePicker = new DatePicker("Expected Completion");
        datePicker.setMin(LocalDate.now().plusDays(7));
        datePicker.setValue(LocalDate.now().plusMonths(3));
        row2.add(areaField, locField, budgetField, datePicker);

        TextArea descArea = new TextArea("Project Description");
        descArea.setWidthFull();

        Button submitReqBtn = UiFactory.createPrimaryButton("Submit Quotation Request");
        submitReqBtn.addClickListener(e -> {
            if (projTitle.isEmpty() || locField.isEmpty() || areaField.isEmpty() || budgetField.isEmpty() || descArea.isEmpty()) {
                UiFactory.notifyError("Please fill all quotation request fields.");
                return;
            }
            try {
                QuotationRequestDto dto = new QuotationRequestDto();
                dto.setProjectTitle(projTitle.getValue());
                dto.setConstructionType(typeBox.getValue());
                dto.setAreaSqFt(areaField.getValue());
                dto.setProjectLocation(locField.getValue());
                dto.setEstimatedBudget(budgetField.getValue());
                dto.setExpectedCompletionDate(datePicker.getValue());
                dto.setDescription(descArea.getValue());
                constructionService.createQuotationRequest(userId, dto);
                UiFactory.notifySuccess("Quotation request created and sent to approved contractors.");
                refreshKpis();
                renderActiveTab();
            } catch (HomexaException ex) {
                UiFactory.notifyError(ex.getMessage());
            }
        });

        formCard.add(formTitle, row1, row2, descArea, submitReqBtn);
        wrapper.add(formCard);

        // Existing Requests & Received Quotations
        List<QuotationRequest> requests = constructionService.findCustomerQuotationRequests(userId);
        if (requests.isEmpty()) {
            wrapper.add(UiFactory.createEmptyState("No Quotation Requests", "Submit a request above to receive contractor bids.", null));
            return wrapper;
        }

        for (QuotationRequest req : requests) {
            VerticalLayout reqCard = UiFactory.createCard();
            reqCard.setWidthFull();

            HorizontalLayout rh = new HorizontalLayout();
            rh.setWidthFull();
            rh.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
            rh.setAlignItems(FlexComponent.Alignment.CENTER);
            H4 title = new H4(req.getRequestReference() + " — " + req.getProjectTitle());
            title.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
            rh.add(title, UiFactory.createBadge(req.getStatus().getDisplayName(), "#EFF6FF", ThemePalette.DARK_BLUE));

            Span meta = new Span(req.getConstructionType().getDisplayName() + " • " + req.getAreaSqFt()
                    + " sq.ft • " + req.getProjectLocation() + " • Target Budget: " + FormatUtils.formatInr(req.getEstimatedBudget())
                    + " • Submitted: " + FormatUtils.formatDateTime(req.getCreatedAt())
                    + " • Target Completion: " + FormatUtils.formatDate(req.getExpectedCompletionDate()));
            meta.getStyle().set("font-size", "13px").set("color", ThemePalette.TEXT_SECONDARY);

            reqCard.add(rh, meta);

            if (req.getQuotations().isEmpty()) {
                Span wait = new Span("Awaiting contractor quotations...");
                wait.getStyle().set("font-size", "13px").set("color", ThemePalette.AMBER).set("font-weight", "600");
                reqCard.add(wait);
            } else {
                for (Quotation q : req.getQuotations()) {
                    Div qRow = new Div();
                    qRow.setWidthFull();
                    qRow.getStyle()
                            .set("display", "flex")
                            .set("flex-wrap", "wrap")
                            .set("justify-content", "space-between")
                            .set("align-items", "center")
                            .set("gap", "12px")
                            .set("padding", "12px")
                            .set("background", ThemePalette.BG_SECONDARY)
                            .set("border-radius", "8px")
                            .set("border", "1px solid " + ThemePalette.BORDER);

                    VerticalLayout qInfo = new VerticalLayout();
                    qInfo.setPadding(false);
                    qInfo.setSpacing(false);
                    Span qTitle = new Span(q.getProvider().getBusinessName() + " — "
                            + FormatUtils.formatInr(q.getQuotedAmount()) + " (" + q.getEstimatedDurationDays() + " days) • Quoted "
                            + FormatUtils.formatDateTime(q.getCreatedAt()));
                    qTitle.getStyle().set("font-weight", "700").set("color", ThemePalette.NAVY);
                    Span qNotes = new Span(q.getProposalNotes());
                    qNotes.getStyle().set("font-size", "13px").set("color", ThemePalette.TEXT_SECONDARY);
                    qInfo.add(qTitle, qNotes);

                    HorizontalLayout qActions = new HorizontalLayout(UiFactory.createQuotationStatusBadge(q.getStatus()));
                    if (q.getStatus() == QuotationStatus.SUBMITTED && req.getStatus() != com.homexa.enums.QuotationRequestStatus.AWARDED) {
                        Button acceptBtn = UiFactory.createPrimaryButton("Accept Quotation & Start Project");
                        acceptBtn.addClickListener(e -> {
                            ConfirmDialog confirm = new ConfirmDialog();
                            confirm.setHeader("Accept Quotation?");
                            confirm.setText("Accept " + q.getProvider().getBusinessName() + "'s quotation of "
                                    + FormatUtils.formatInr(q.getQuotedAmount()) + " and initialize the construction project?");
                            confirm.setCancelable(true);
                            confirm.setConfirmText("Accept & Create Project");
                            confirm.addConfirmListener(ev -> {
                                try {
                                    var project = constructionService.acceptQuotation(userId, q.getId());
                                    UiFactory.notifySuccess("Project " + project.getProjectCode() + " created with 8 construction milestones!");
                                    refreshKpis();
                                    tabs.setSelectedIndex(3);
                                } catch (HomexaException ex) {
                                    UiFactory.notifyError(ex.getMessage());
                                }
                            });
                            confirm.open();
                        });
                        qActions.add(acceptBtn);
                    }
                    qRow.add(qInfo, qActions);
                    reqCard.add(qRow);
                }
            }
            wrapper.add(reqCard);
        }

        return wrapper;
    }

    private VerticalLayout buildProjectsSection() {
        VerticalLayout wrapper = new VerticalLayout();
        wrapper.setPadding(false);
        wrapper.setSpacing(true);
        wrapper.setWidthFull();

        Long userId = securityService.requireCurrentUser().getId();
        List<ConstructionProject> projects = constructionService.findCustomerProjects(userId);

        if (projects.isEmpty()) {
            Button goQuotes = UiFactory.createPrimaryButton("View Quotation Requests");
            goQuotes.addClickListener(e -> tabs.setSelectedIndex(2));
            wrapper.add(UiFactory.createEmptyState("No Active Construction Projects",
                    "Accept a contractor quotation to automatically launch a tracked construction project.", goQuotes));
            return wrapper;
        }

        // Summary Expenditure Table across all customer projects
        VerticalLayout summaryCard = UiFactory.createCard();
        summaryCard.setWidthFull();
        H3 sumTitle = new H3("Project Expenditure Summary");
        sumTitle.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
        summaryCard.add(sumTitle);

        for (ConstructionProject project : projects) {
            ProjectFinancialSummary s = constructionService.calculateProjectSummary(project.getId());
            Span line = new Span(project.getProjectCode() + " — " + project.getTitle()
                    + " | Estimated: " + FormatUtils.formatInr(s.estimatedCost())
                    + " | Spent: " + FormatUtils.formatInr(s.totalExpenditure())
                    + " | Remaining: " + FormatUtils.formatInr(s.remainingBudget())
                    + " | Progress: " + s.completionPercentage() + "%");
            line.getStyle().set("font-size", "14px").set("font-weight", "600").set("color", ThemePalette.TEXT_PRIMARY);
            summaryCard.add(line);
        }
        wrapper.add(summaryCard);

        for (ConstructionProject project : projects) {
            wrapper.add(new ProjectDetailsPanel(project, userId, Role.CUSTOMER, constructionService, this::refreshKpis));
        }
        return wrapper;
    }

    private VerticalLayout buildNotificationsSection() {
        VerticalLayout card = UiFactory.createCard();
        card.setWidthFull();
        Long userId = securityService.requireCurrentUser().getId();

        HorizontalLayout header = new HorizontalLayout();
        header.setWidthFull();
        header.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        H3 title = new H3("Notifications");
        title.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
        Button markAll = UiFactory.createOutlineButton("Mark All as Read");
        markAll.addClickListener(e -> {
            notificationService.markAllAsRead(userId);
            refreshKpis();
            renderActiveTab();
        });
        header.add(title, markAll);
        card.add(header);

        List<Notification> list = notificationService.findByUserId(userId);
        if (list.isEmpty()) {
            card.add(UiFactory.createEmptyState("All Caught Up", "No notifications yet.", null));
            return card;
        }
        for (Notification n : list) {
            HorizontalLayout row = new HorizontalLayout();
            row.setWidthFull();
            row.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
            row.setAlignItems(FlexComponent.Alignment.CENTER);
            row.getStyle()
                    .set("padding", "12px")
                    .set("border-radius", "8px")
                    .set("border", "1px solid " + ThemePalette.BORDER)
                    .set("background", n.isReadFlag() ? ThemePalette.WHITE : "#EFF6FF");

            VerticalLayout text = new VerticalLayout();
            text.setPadding(false);
            text.setSpacing(false);
            Span t = new Span(n.getTitle());
            t.getStyle().set("font-weight", "700").set("color", ThemePalette.NAVY);
            Span m = new Span(n.getMessage() + " • " + FormatUtils.formatDateTime(n.getCreatedAt()));
            m.getStyle().set("font-size", "13px").set("color", ThemePalette.TEXT_SECONDARY);
            text.add(t, m);

            row.add(text);
            if (!n.isReadFlag()) {
                Button readBtn = UiFactory.createOutlineButton("Mark Read");
                readBtn.addClickListener(e -> {
                    notificationService.markAsRead(n.getId(), userId);
                    refreshKpis();
                    renderActiveTab();
                });
                row.add(readBtn);
            }
            card.add(row);
        }
        return card;
    }

    private VerticalLayout buildProfileAndReviewsSection() {
        VerticalLayout wrapper = new VerticalLayout();
        wrapper.setPadding(false);
        wrapper.setSpacing(true);
        wrapper.setWidthFull();

        User user = securityService.requireCurrentUser();
        CustomerProfile profile = userService.getCustomerProfileByUserId(user.getId());

        VerticalLayout profileCard = UiFactory.createCard();
        profileCard.setWidthFull();
        H3 pTitle = new H3("Personal Profile");
        pTitle.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);

        TextField nameField = new TextField("Full Name");
        nameField.setValue(user.getFullName());
        nameField.setWidthFull();
        TextField phoneField = new TextField("Phone");
        phoneField.setValue(user.getPhone());
        phoneField.setWidthFull();
        TextField cityField = new TextField("City");
        cityField.setValue(user.getCity());
        cityField.setWidthFull();
        TextField addrField = new TextField("Address");
        addrField.setValue(profile.getAddress() != null ? profile.getAddress() : "");
        addrField.setWidthFull();
        TextField pinField = new TextField("Pincode");
        pinField.setValue(profile.getPincode() != null ? profile.getPincode() : "");
        pinField.setWidthFull();
        TextField contactField = new TextField("Preferred Contact Window");
        contactField.setValue(profile.getPreferredContactTime() != null ? profile.getPreferredContactTime() : "");
        contactField.setWidthFull();

        Button saveProfileBtn = UiFactory.createPrimaryButton("Save Profile Changes");
        saveProfileBtn.addClickListener(e -> {
            userService.updateCustomerProfile(
                    user.getId(),
                    nameField.getValue(),
                    phoneField.getValue(),
                    cityField.getValue(),
                    addrField.getValue(),
                    pinField.getValue(),
                    contactField.getValue());
            UiFactory.notifySuccess("Customer profile updated.");
        });

        profileCard.add(pTitle, nameField, phoneField, cityField, addrField, pinField, contactField, saveProfileBtn);

        VerticalLayout reviewCard = UiFactory.createCard();
        reviewCard.setWidthFull();
        H3 rTitle = new H3("My Submitted Ratings & Reviews");
        rTitle.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
        reviewCard.add(rTitle);

        List<Review> reviews = bookingService.findCustomerReviews(user.getId());
        if (reviews.isEmpty()) {
            reviewCard.add(UiFactory.createEmptyState("No Reviews Submitted", "Reviews you write after completed services appear here.", null));
        } else {
            for (Review r : reviews) {
                Paragraph rp = new Paragraph(r.getProvider().getBusinessName() + " (" + r.getRating() + "/5) — \"" + r.getComment() + "\"");
                rp.getStyle().set("margin", "0").set("font-size", "14px");
                reviewCard.add(rp);
            }
        }

        wrapper.add(profileCard, reviewCard);
        return wrapper;
    }
}
