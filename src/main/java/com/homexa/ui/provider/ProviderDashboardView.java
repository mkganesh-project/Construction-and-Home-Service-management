package com.homexa.ui.provider;

import com.homexa.entity.Booking;
import com.homexa.entity.ConstructionProject;
import com.homexa.entity.GstInvoice;
import com.homexa.entity.Notification;
import com.homexa.entity.ProviderProfile;
import com.homexa.entity.Quotation;
import com.homexa.entity.QuotationRequest;
import com.homexa.entity.Service;
import com.homexa.entity.ServiceCategory;
import com.homexa.entity.User;
import com.homexa.enums.AvailabilityStatus;
import com.homexa.enums.BookingStatus;
import com.homexa.enums.InvoiceStatus;
import com.homexa.enums.Role;
import com.homexa.exception.HomexaException;
import com.homexa.security.SecurityService;
import com.homexa.service.BookingService;
import com.homexa.service.CatalogService;
import com.homexa.service.ConstructionService;
import com.homexa.service.InvoiceService;
import com.homexa.service.NotificationService;
import com.homexa.service.UserService;
import com.homexa.ui.components.FooterComponent;
import com.homexa.ui.components.GenerateInvoiceDialog;
import com.homexa.ui.components.GstInvoiceDialog;
import com.homexa.ui.components.MainLayout;
import com.homexa.ui.components.ProjectDetailsPanel;
import com.homexa.ui.components.UiFactory;
import com.homexa.util.FormatUtils;
import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import java.math.BigDecimal;
import java.util.List;

/**
 * Service provider & contractor dashboard for managing profile, services, booking requests,
 * construction quotation bids, construction project milestones, and completed earnings.
 */
@Route(value = "provider/dashboard", layout = MainLayout.class)
@PageTitle("Provider Dashboard | Homexa")
@RolesAllowed("PROVIDER")
public class ProviderDashboardView extends VerticalLayout {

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

    public ProviderDashboardView(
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
        ProviderProfile provider = userService.getProviderProfileByUserId(user.getId());

        container.add(UiFactory.createSectionHeader(
                "Service Provider & Contractor Portal",
                provider.getBusinessName() + " (" + user.getFullName() + ")",
                "Manage appointments, service catalog, construction bids, milestones, and estimated earnings."));

        HorizontalLayout quickStatusRow = new HorizontalLayout();
        quickStatusRow.setAlignItems(FlexComponent.Alignment.CENTER);
        quickStatusRow.getStyle().set("margin-bottom", "14px").set("gap", "10px").set("flex-wrap", "wrap");
        Span availLbl = new Span("Live Availability:");
        availLbl.getStyle().set("font-size", "13px").set("font-weight", "700").set("color", ThemePalette.NAVY);
        ComboBox<AvailabilityStatus> quickAvail = new ComboBox<>();
        quickAvail.setItems(AvailabilityStatus.values());
        quickAvail.setItemLabelGenerator(AvailabilityStatus::getDisplayName);
        quickAvail.setValue(provider.getAvailabilityStatus());
        quickAvail.setWidth("160px");
        quickAvail.addValueChangeListener(e -> {
            if (e.getValue() != null && e.isFromClient()) {
                userService.updateProviderAvailability(user.getId(), e.getValue());
                UiFactory.notifySuccess("Availability updated to " + e.getValue().getDisplayName() + ".");
            }
        });
        quickStatusRow.add(availLbl, quickAvail, UiFactory.createLiveClockBadge("Live Time: "));
        container.add(quickStatusRow);

        if (!provider.isApproved()) {
            Div banner = new Div(new Span("Pending Administrator Approval: Your profile will appear in public searches once approved by an administrator."));
            banner.getStyle()
                    .set("background", "#FEF3C7")
                    .set("color", "#92400E")
                    .set("padding", "12px 16px")
                    .set("border-radius", "8px")
                    .set("border", "1px solid #F59E0B")
                    .set("font-weight", "600")
                    .set("margin-bottom", "18px");
            container.add(banner);
        }

        kpiGrid.setWidthFull();
        kpiGrid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(200px, 1fr))")
                .set("gap", "16px")
                .set("margin-bottom", "24px");

        Tab bookingsTab = new Tab("Booking Requests & History");
        Tab servicesTab = new Tab("My Services & Pricing");
        Tab quotationsTab = new Tab("Construction Quotations");
        Tab projectsTab = new Tab("Construction Projects");
        Tab invoicesTab = new Tab("Billing & GST Invoices");
        Tab profileTab = new Tab("Profile & Notifications");

        tabs = new Tabs(bookingsTab, servicesTab, quotationsTab, projectsTab, invoicesTab, profileTab);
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
        ProviderProfile provider = userService.getProviderProfileByUserId(userId);
        List<Booking> bookings = bookingService.findProviderBookings(userId);
        List<ConstructionProject> projects = constructionService.findContractorProjects(userId);
        BigDecimal completedEarnings = bookingService.getProviderCompletedEarnings(userId);

        long pendingCount = bookings.stream().filter(b -> b.getStatus() == BookingStatus.PENDING).count();
        long completedCount = bookings.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED).count();

        tabs.getTabAt(0).setLabel(pendingCount > 0
                ? "Booking Requests (" + pendingCount + " pending)"
                : "Booking Requests (" + bookings.size() + ")");
        tabs.getTabAt(3).setLabel("Construction Projects (" + projects.size() + ")");

        kpiGrid.add(
                UiFactory.createKpiCard("Pending Requests", String.valueOf(pendingCount), "Awaiting your response", VaadinIcon.CLOCK, ThemePalette.AMBER),
                UiFactory.createKpiCard("Completed Services", String.valueOf(completedCount), "Finished appointments", VaadinIcon.CHECK_CIRCLE, ThemePalette.SUCCESS),
                UiFactory.createKpiCard("Completed Earnings", FormatUtils.formatInr(completedEarnings), "Estimated booking revenue", VaadinIcon.WALLET, ThemePalette.ROYAL_BLUE),
                UiFactory.createKpiCard("Construction Projects", String.valueOf(projects.size()), "Rating: " + provider.getAverageRating() + " / 5", VaadinIcon.BUILDING, ThemePalette.DARK_BLUE));
    }

    private void renderActiveTab() {
        tabContent.removeAll();
        switch (tabs.getSelectedIndex()) {
            case 0 -> tabContent.add(buildBookingsTab());
            case 1 -> tabContent.add(buildMyServicesTab());
            case 2 -> tabContent.add(buildQuotationsTab());
            case 3 -> tabContent.add(buildProjectsTab());
            case 4 -> tabContent.add(buildInvoicesTab());
            case 5 -> tabContent.add(buildProfileAndNotificationsTab());
            default -> tabContent.add(buildBookingsTab());
        }
    }

    private VerticalLayout buildBookingsTab() {
        VerticalLayout card = UiFactory.createCard();
        card.setWidthFull();
        Long userId = securityService.requireCurrentUser().getId();
        List<Booking> bookings = bookingService.findProviderBookings(userId);

        H3 heading = new H3("Assigned Booking Requests & Completed Jobs (" + bookings.size() + ")");
        heading.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
        card.add(heading);

        if (bookings.isEmpty()) {
            card.add(UiFactory.createEmptyState("No Bookings Yet", "Customer appointment requests will appear here.", null));
            return card;
        }

        Grid<Booking> grid = new Grid<>(Booking.class, false);
        grid.setAllRowsVisible(true);
        grid.addColumn(Booking::getBookingReference).setHeader("Ref").setAutoWidth(true);
        grid.addColumn(b -> b.getCustomer().getUser().getFullName()).setHeader("Customer").setAutoWidth(true);
        grid.addColumn(b -> b.getService().getTitle()).setHeader("Service").setFlexGrow(2);
        grid.addColumn(b -> FormatUtils.formatDate(b.getScheduledDate()) + " (" + b.getScheduledTimeSlot() + ")").setHeader("Schedule").setAutoWidth(true);
        grid.addColumn(b -> FormatUtils.formatDateTime(b.getCreatedAt())).setHeader("Booked On").setAutoWidth(true);
        grid.addColumn(b -> b.getServiceAddress() + ", " + b.getCity()).setHeader("Address").setFlexGrow(1);
        grid.addColumn(b -> FormatUtils.formatInr(b.getQuotedPrice())).setHeader("Amount").setAutoWidth(true);
        grid.addComponentColumn(b -> UiFactory.createBookingStatusBadge(b.getStatus())).setHeader("Status").setAutoWidth(true);
        grid.addComponentColumn(b -> buildProviderBookingActions(b, userId)).setHeader("Actions").setAutoWidth(true);
        grid.setItems(bookings);

        card.add(grid);
        return card;
    }

    private HorizontalLayout buildProviderBookingActions(Booking b, Long userId) {
        HorizontalLayout row = new HorizontalLayout();
        if (b.getStatus() == BookingStatus.PENDING) {
            Button accept = UiFactory.createPrimaryButton("Accept");
            accept.addClickListener(e -> openStatusDialog(b, userId, BookingStatus.CONFIRMED, "Confirm Booking"));
            Button reject = UiFactory.createOutlineButton("Reject");
            reject.getStyle().set("color", ThemePalette.ERROR).set("border-color", "#FCA5A5");
            reject.addClickListener(e -> openStatusDialog(b, userId, BookingStatus.REJECTED, "Reject Booking"));
            row.add(accept, reject);
        } else if (b.getStatus() == BookingStatus.CONFIRMED) {
            Button start = UiFactory.createPrimaryButton("Start Work");
            start.addClickListener(e -> openStatusDialog(b, userId, BookingStatus.IN_PROGRESS, "Mark In Progress"));
            row.add(start);
        } else if (b.getStatus() == BookingStatus.IN_PROGRESS) {
            Button complete = UiFactory.createPrimaryButton("Mark Completed");
            complete.getStyle().set("background", ThemePalette.SUCCESS);
            complete.addClickListener(e -> openStatusDialog(b, userId, BookingStatus.COMPLETED, "Complete Service"));
            row.add(complete);
        } else if (b.getStatus() == BookingStatus.COMPLETED) {
            var existingInv = invoiceService.findByBookingId(b.getId());
            if (existingInv.isPresent()) {
                Button viewBill = UiFactory.createOutlineButton("View GST Bill");
                viewBill.addClickListener(e -> new GstInvoiceDialog(existingInv.get(), false, null, invoiceService, this::renderActiveTab).open());
                row.add(viewBill);
            } else {
                Button sendBill = UiFactory.createPrimaryButton("Send GST Bill");
                sendBill.addClickListener(e -> new GenerateInvoiceDialog(b, userId, invoiceService, this::renderActiveTab).open());
                row.add(sendBill);
            }
        }
        return row;
    }

    private VerticalLayout buildInvoicesTab() {
        VerticalLayout card = UiFactory.createCard();
        card.setWidthFull();

        Long userId = securityService.requireCurrentUser().getId();
        List<GstInvoice> invoices = invoiceService.findProviderInvoices(userId);
        List<Booking> unbilledCompleted = bookingService.findProviderBookings(userId).stream()
                .filter(b -> b.getStatus() == BookingStatus.COMPLETED && invoiceService.findByBookingId(b.getId()).isEmpty())
                .toList();

        HorizontalLayout topBar = new HorizontalLayout();
        topBar.setWidthFull();
        topBar.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        topBar.setAlignItems(FlexComponent.Alignment.CENTER);
        topBar.getStyle().set("flex-wrap", "wrap").set("gap", "12px");

        H3 heading = new H3("Billing & Indian GST Electronic Invoices");
        heading.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);

        Button createInvBtn = UiFactory.createPrimaryButton("Create & Send GST Invoice");
        createInvBtn.setIcon(VaadinIcon.INVOICE.create());
        createInvBtn.addClickListener(e -> {
            if (unbilledCompleted.isEmpty()) {
                UiFactory.notifyError("No unbilled completed bookings found. Mark a booking as Completed first.");
                return;
            }
            Dialog picker = new Dialog();
            picker.setHeaderTitle("Select Completed Booking to Bill");
            picker.setWidth("min(460px, 94vw)");
            ComboBox<Booking> bookingBox = new ComboBox<>("Completed Booking");
            bookingBox.setWidthFull();
            bookingBox.setItems(unbilledCompleted);
            bookingBox.setItemLabelGenerator(b -> b.getBookingReference() + " — "
                    + b.getCustomer().getUser().getFullName() + " (" + b.getService().getTitle() + ")");
            bookingBox.setValue(unbilledCompleted.get(0));
            Button nextBtn = UiFactory.createPrimaryButton("Proceed to GST Invoice");
            nextBtn.addClickListener(ev -> {
                if (bookingBox.getValue() != null) {
                    picker.close();
                    new GenerateInvoiceDialog(bookingBox.getValue(), userId, invoiceService, this::renderActiveTab).open();
                }
            });
            picker.add(new VerticalLayout(bookingBox, nextBtn));
            picker.open();
        });
        topBar.add(heading, createInvBtn);
        card.add(topBar);

        java.math.BigDecimal totalBilled = invoices.stream().map(GstInvoice::getGrandTotal)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        java.math.BigDecimal totalPaid = invoices.stream().filter(i -> i.getStatus() == InvoiceStatus.PAID)
                .map(GstInvoice::getGrandTotal).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        java.math.BigDecimal totalGst = invoices.stream().map(GstInvoice::getTotalGstAmount)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        Div statsRow = new Div();
        statsRow.setWidthFull();
        statsRow.getStyle().set("display", "grid").set("grid-template-columns", "repeat(auto-fit, minmax(180px, 1fr))").set("gap", "12px");
        statsRow.add(
                UiFactory.createKpiCard("Invoices Sent", String.valueOf(invoices.size()), unbilledCompleted.size() + " completed ready to bill", VaadinIcon.FILE_TEXT, ThemePalette.ROYAL_BLUE),
                UiFactory.createKpiCard("Total Billed (incl. GST)", FormatUtils.formatInr(totalBilled), "CGST + SGST: " + FormatUtils.formatInr(totalGst), VaadinIcon.WALLET, ThemePalette.DARK_BLUE),
                UiFactory.createKpiCard("Collected / Settled", FormatUtils.formatInr(totalPaid), "Pending: " + FormatUtils.formatInr(totalBilled.subtract(totalPaid)), VaadinIcon.CHECK_CIRCLE, ThemePalette.SUCCESS));
        card.add(statsRow);

        if (invoices.isEmpty()) {
            card.add(UiFactory.createEmptyState("No GST Invoices Sent Yet",
                    "Click 'Create & Send GST Invoice' above or 'Send GST Bill' on any Completed booking.", null));
            return card;
        }

        Grid<GstInvoice> grid = new Grid<>(GstInvoice.class, false);
        grid.setAllRowsVisible(true);
        grid.addColumn(GstInvoice::getInvoiceNumber).setHeader("Invoice No").setAutoWidth(true);
        grid.addColumn(i -> i.getCustomer().getUser().getFullName()).setHeader("Customer").setAutoWidth(true);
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
            Button viewBtn = UiFactory.createOutlineButton("View e-Invoice");
            viewBtn.addClickListener(e -> new GstInvoiceDialog(i, false, null, invoiceService, this::renderActiveTab).open());
            return viewBtn;
        }).setHeader("Action").setAutoWidth(true);
        grid.setItems(invoices);
        card.add(grid);
        return card;
    }

    private void openStatusDialog(Booking b, Long userId, BookingStatus target, String title) {
        Dialog d = new Dialog();
        d.setHeaderTitle(title + " (" + b.getBookingReference() + ")");
        d.setWidth("min(420px, 92vw)");

        TextArea notes = new TextArea("Provider Update / Notes");
        notes.setWidthFull();
        notes.setPlaceholder("Add arrival details, technician name, or completion summary...");

        Button confirm = UiFactory.createPrimaryButton("Update Status to " + target.getDisplayName());
        confirm.addClickListener(e -> {
            try {
                bookingService.transitionBookingStatus(userId, Role.PROVIDER, b.getId(), target, notes.getValue());
                UiFactory.notifySuccess("Booking updated to " + target.getDisplayName() + ".");
                d.close();
                refreshKpis();
                renderActiveTab();
            } catch (HomexaException ex) {
                UiFactory.notifyError(ex.getMessage());
            }
        });

        VerticalLayout body = new VerticalLayout(notes, confirm);
        body.setPadding(false);
        d.add(body);
        d.open();
    }

    private VerticalLayout buildMyServicesTab() {
        VerticalLayout wrapper = new VerticalLayout();
        wrapper.setPadding(false);
        wrapper.setSpacing(true);
        wrapper.setWidthFull();

        Long userId = securityService.requireCurrentUser().getId();
        ProviderProfile provider = userService.getProviderProfileByUserId(userId);

        VerticalLayout formCard = UiFactory.createCard();
        formCard.setWidthFull();
        H3 formHead = new H3("Add or Update Service Offering");
        formHead.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);

        ComboBox<ServiceCategory> catBox = new ComboBox<>("Category");
        catBox.setItems(catalogService.findActiveCategories());
        catBox.setItemLabelGenerator(ServiceCategory::getName);
        catBox.setWidthFull();

        TextField titleField = new TextField("Service Title");
        titleField.setWidthFull();
        TextArea descField = new TextArea("Description");
        descField.setWidthFull();

        HorizontalLayout priceRow = new HorizontalLayout();
        priceRow.setWidthFull();
        priceRow.getStyle().set("flex-wrap", "wrap");
        BigDecimalField priceField = new BigDecimalField("Price (₹)");
        priceField.setValue(new BigDecimal("699"));
        TextField unitField = new TextField("Price Unit");
        unitField.setValue("per visit");
        IntegerField durationField = new IntegerField("Duration (Hours)");
        durationField.setValue(2);
        durationField.setMin(1);
        priceRow.add(priceField, unitField, durationField);

        Button addSvcBtn = UiFactory.createPrimaryButton("Publish Service");
        addSvcBtn.addClickListener(e -> {
            if (catBox.isEmpty() || titleField.isEmpty() || descField.isEmpty() || priceField.isEmpty()) {
                UiFactory.notifyError("Complete category, title, description, and price.");
                return;
            }
            try {
                catalogService.saveProviderService(
                        userId,
                        null,
                        catBox.getValue().getId(),
                        titleField.getValue(),
                        descField.getValue(),
                        priceField.getValue(),
                        unitField.getValue(),
                        durationField.getValue() != null ? durationField.getValue() : 2);
                UiFactory.notifySuccess("Service published to your catalog.");
                renderActiveTab();
            } catch (HomexaException ex) {
                UiFactory.notifyError(ex.getMessage());
            }
        });

        formCard.add(formHead, catBox, titleField, descField, priceRow, addSvcBtn);

        VerticalLayout listCard = UiFactory.createCard();
        listCard.setWidthFull();
        H3 listHead = new H3("My Published Services");
        listHead.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
        listCard.add(listHead);

        Grid<Service> grid = new Grid<>(Service.class, false);
        grid.setAllRowsVisible(true);
        grid.addColumn(Service::getTitle).setHeader("Title").setFlexGrow(2);
        grid.addColumn(s -> s.getCategory().getName()).setHeader("Category").setAutoWidth(true);
        grid.addColumn(s -> FormatUtils.formatInr(s.getPrice()) + " " + s.getPriceUnit()).setHeader("Rate").setAutoWidth(true);
        grid.addComponentColumn(s -> UiFactory.createBadge(s.isActive() ? "Active" : "Paused",
                s.isActive() ? "#DCFCE7" : "#F1F5F9", s.isActive() ? "#166534" : "#475569")).setHeader("Status").setAutoWidth(true);
        grid.addComponentColumn(s -> {
            Button edit = UiFactory.createOutlineButton("Edit");
            edit.addClickListener(ev -> openEditServiceDialog(userId, s));
            Button toggle = UiFactory.createOutlineButton(s.isActive() ? "Pause" : "Activate");
            toggle.addClickListener(ev -> {
                catalogService.toggleServiceActive(userId, s.getId());
                renderActiveTab();
            });
            return new HorizontalLayout(edit, toggle);
        }).setHeader("Action").setAutoWidth(true);

        grid.setItems(catalogService.findServicesByProviderId(provider.getId()));
        listCard.add(grid);

        wrapper.add(formCard, listCard);
        return wrapper;
    }

    private void openEditServiceDialog(Long userId, Service s) {
        Dialog d = new Dialog();
        d.setHeaderTitle("Edit Service: " + s.getTitle());
        d.setWidth("min(480px, 94vw)");

        ComboBox<ServiceCategory> catBox = new ComboBox<>("Category");
        catBox.setItems(catalogService.findActiveCategories());
        catBox.setItemLabelGenerator(ServiceCategory::getName);
        catBox.setValue(s.getCategory());
        catBox.setWidthFull();

        TextField titleField = new TextField("Service Title");
        titleField.setValue(s.getTitle());
        titleField.setWidthFull();

        TextArea descField = new TextArea("Description");
        descField.setValue(s.getDescription());
        descField.setWidthFull();

        BigDecimalField priceField = new BigDecimalField("Price (₹)");
        priceField.setValue(s.getPrice());
        priceField.setWidthFull();

        TextField unitField = new TextField("Price Unit");
        unitField.setValue(s.getPriceUnit());
        unitField.setWidthFull();

        IntegerField durationField = new IntegerField("Estimated Duration (Hours)");
        durationField.setValue(s.getEstimatedDurationHours());
        durationField.setMin(1);
        durationField.setWidthFull();

        Button saveBtn = UiFactory.createPrimaryButton("Save Changes");
        saveBtn.addClickListener(e -> {
            try {
                catalogService.saveProviderService(
                        userId,
                        s.getId(),
                        catBox.getValue().getId(),
                        titleField.getValue(),
                        descField.getValue(),
                        priceField.getValue(),
                        unitField.getValue(),
                        durationField.getValue() != null ? durationField.getValue() : 2);
                UiFactory.notifySuccess("Service updated.");
                d.close();
                renderActiveTab();
            } catch (HomexaException ex) {
                UiFactory.notifyError(ex.getMessage());
            }
        });

        VerticalLayout body = new VerticalLayout(catBox, titleField, descField, priceField, unitField, durationField, saveBtn);
        body.setPadding(false);
        d.add(body);
        d.open();
    }

    private VerticalLayout buildQuotationsTab() {
        VerticalLayout wrapper = new VerticalLayout();
        wrapper.setPadding(false);
        wrapper.setSpacing(true);
        wrapper.setWidthFull();

        Long userId = securityService.requireCurrentUser().getId();

        VerticalLayout openCard = UiFactory.createCard();
        openCard.setWidthFull();
        H3 openHead = new H3("Open Customer Construction Requests");
        openHead.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
        openCard.add(openHead);

        List<QuotationRequest> openRequests = constructionService.findOpenQuotationRequests();
        if (openRequests.isEmpty()) {
            openCard.add(UiFactory.createEmptyState("No Open Requests", "New homeowner construction quotation requests will appear here.", null));
        } else {
            for (QuotationRequest req : openRequests) {
                VerticalLayout reqBox = UiFactory.createCard();
                reqBox.setWidthFull();
                reqBox.getStyle().set("background", ThemePalette.BG_SECONDARY);

                HorizontalLayout top = new HorizontalLayout();
                top.setWidthFull();
                top.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
                H4 title = new H4(req.getRequestReference() + " — " + req.getProjectTitle());
                title.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
                top.add(title, UiFactory.createBadge(req.getConstructionType().getDisplayName(), "#EFF6FF", ThemePalette.DARK_BLUE));

                Span meta = new Span("Client: " + req.getCustomer().getUser().getFullName()
                        + " • Area: " + req.getAreaSqFt() + " sq.ft • Location: " + req.getProjectLocation()
                        + " • Client Budget: " + FormatUtils.formatInr(req.getEstimatedBudget())
                        + " • Requested: " + FormatUtils.formatDateTime(req.getCreatedAt()));
                meta.getStyle().set("font-size", "13px").set("color", ThemePalette.TEXT_SECONDARY);

                Span desc = new Span(req.getDescription());
                desc.getStyle().set("font-size", "13px").set("color", ThemePalette.TEXT_PRIMARY);

                Button bidBtn = UiFactory.createPrimaryButton("Submit Quotation Bid");
                bidBtn.addClickListener(e -> openBidDialog(req, userId));

                reqBox.add(top, meta, desc, bidBtn);
                openCard.add(reqBox);
            }
        }

        VerticalLayout myBidsCard = UiFactory.createCard();
        myBidsCard.setWidthFull();
        H3 myBidsHead = new H3("My Submitted Quotations");
        myBidsHead.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
        myBidsCard.add(myBidsHead);

        Grid<Quotation> bidGrid = new Grid<>(Quotation.class, false);
        bidGrid.setAllRowsVisible(true);
        bidGrid.addColumn(q -> q.getQuotationRequest().getProjectTitle()).setHeader("Project").setFlexGrow(2);
        bidGrid.addColumn(q -> FormatUtils.formatInr(q.getQuotedAmount())).setHeader("Quoted Cost").setAutoWidth(true);
        bidGrid.addColumn(q -> q.getEstimatedDurationDays() + " days").setHeader("Duration").setAutoWidth(true);
        bidGrid.addColumn(q -> FormatUtils.formatDateTime(q.getCreatedAt())).setHeader("Submitted On").setAutoWidth(true);
        bidGrid.addComponentColumn(q -> UiFactory.createQuotationStatusBadge(q.getStatus())).setHeader("Status").setAutoWidth(true);
        bidGrid.setItems(constructionService.findProviderQuotations(userId));
        myBidsCard.add(bidGrid);

        wrapper.add(openCard, myBidsCard);
        return wrapper;
    }

    private void openBidDialog(QuotationRequest req, Long userId) {
        Dialog d = new Dialog();
        d.setHeaderTitle("Submit Quotation for " + req.getProjectTitle());
        d.setWidth("min(460px, 94vw)");

        BigDecimalField amountField = new BigDecimalField("Quoted Cost (₹)");
        amountField.setWidthFull();
        amountField.setValue(req.getEstimatedBudget());

        IntegerField daysField = new IntegerField("Completion Duration (Days)");
        daysField.setWidthFull();
        daysField.setMin(1);
        daysField.setValue(90);

        TextArea notesField = new TextArea("Proposal Scope & Material Notes");
        notesField.setWidthFull();
        notesField.setMinHeight("100px");

        Button submit = UiFactory.createPrimaryButton("Submit Quotation");
        submit.addClickListener(e -> {
            if (amountField.isEmpty() || daysField.isEmpty() || notesField.isEmpty()) {
                UiFactory.notifyError("Please enter quoted amount, duration, and proposal notes.");
                return;
            }
            try {
                constructionService.submitQuotation(userId, req.getId(), amountField.getValue(), daysField.getValue(), notesField.getValue());
                UiFactory.notifySuccess("Quotation submitted to homeowner.");
                d.close();
                renderActiveTab();
            } catch (HomexaException ex) {
                UiFactory.notifyError(ex.getMessage());
            }
        });

        VerticalLayout body = new VerticalLayout(amountField, daysField, notesField, submit);
        body.setPadding(false);
        d.add(body);
        d.open();
    }

    private VerticalLayout buildProjectsTab() {
        VerticalLayout wrapper = new VerticalLayout();
        wrapper.setPadding(false);
        wrapper.setSpacing(true);
        wrapper.setWidthFull();

        Long userId = securityService.requireCurrentUser().getId();
        List<ConstructionProject> projects = constructionService.findContractorProjects(userId);
        if (projects.isEmpty()) {
            wrapper.add(UiFactory.createEmptyState("No Assigned Construction Projects",
                    "When a homeowner accepts one of your quotations, the tracked project workspace appears here.", null));
            return wrapper;
        }
        for (ConstructionProject project : projects) {
            wrapper.add(new ProjectDetailsPanel(project, userId, Role.PROVIDER, constructionService, this::refreshKpis));
        }
        return wrapper;
    }

    private VerticalLayout buildProfileAndNotificationsTab() {
        VerticalLayout wrapper = new VerticalLayout();
        wrapper.setPadding(false);
        wrapper.setSpacing(true);
        wrapper.setWidthFull();

        User user = securityService.requireCurrentUser();
        ProviderProfile p = userService.getProviderProfileByUserId(user.getId());

        VerticalLayout profileCard = UiFactory.createCard();
        profileCard.setWidthFull();
        H3 pTitle = new H3("Manage Professional Profile");
        pTitle.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);

        TextField nameField = new TextField("Contact Name");
        nameField.setValue(user.getFullName());
        nameField.setWidthFull();
        TextField phoneField = new TextField("Phone");
        phoneField.setValue(user.getPhone());
        phoneField.setWidthFull();
        TextField bizField = new TextField("Business Name");
        bizField.setValue(p.getBusinessName());
        bizField.setWidthFull();
        TextField specField = new TextField("Specialization");
        specField.setValue(p.getSpecialization());
        specField.setWidthFull();
        IntegerField expField = new IntegerField("Experience (Years)");
        expField.setValue(p.getExperienceYears());
        expField.setWidthFull();
        TextField locField = new TextField("Primary City / Location");
        locField.setValue(p.getLocation());
        locField.setWidthFull();
        BigDecimalField priceField = new BigDecimalField("Base Service Price (₹)");
        priceField.setValue(p.getBasePrice());
        priceField.setWidthFull();

        ComboBox<AvailabilityStatus> availBox = new ComboBox<>("Availability Status");
        availBox.setItems(AvailabilityStatus.values());
        availBox.setItemLabelGenerator(AvailabilityStatus::getDisplayName);
        availBox.setValue(p.getAvailabilityStatus());
        availBox.setWidthFull();

        Checkbox constructionBox = new Checkbox("Accepts Construction & Renovation Quotation Requests");
        constructionBox.setValue(p.isOffersConstruction());

        TextArea bioField = new TextArea("Professional Bio");
        bioField.setValue(p.getBio() != null ? p.getBio() : "");
        bioField.setWidthFull();

        Button saveBtn = UiFactory.createPrimaryButton("Save Professional Profile");
        saveBtn.addClickListener(e -> {
            userService.updateProviderProfile(
                    user.getId(),
                    nameField.getValue(),
                    phoneField.getValue(),
                    bizField.getValue(),
                    specField.getValue(),
                    expField.getValue() != null ? expField.getValue() : 0,
                    locField.getValue(),
                    priceField.getValue(),
                    availBox.getValue(),
                    constructionBox.getValue(),
                    bioField.getValue());
            UiFactory.notifySuccess("Professional profile updated.");
            refreshKpis();
        });

        profileCard.add(pTitle, nameField, phoneField, bizField, specField, expField, locField, priceField,
                availBox, constructionBox, bioField, saveBtn);

        VerticalLayout notifCard = UiFactory.createCard();
        notifCard.setWidthFull();
        H3 nTitle = new H3("Recent Notifications");
        nTitle.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
        notifCard.add(nTitle);

        List<Notification> list = notificationService.findByUserId(user.getId());
        if (list.isEmpty()) {
            notifCard.add(UiFactory.createEmptyState("No Notifications", "Booking and quotation alerts appear here.", null));
        } else {
            for (Notification n : list) {
                Span item = new Span(n.getTitle() + ": " + n.getMessage() + " (" + FormatUtils.formatDateTime(n.getCreatedAt()) + ")");
                item.getStyle().set("font-size", "13px").set("color", ThemePalette.TEXT_PRIMARY);
                notifCard.add(item);
            }
        }

        wrapper.add(profileCard, notifCard);
        return wrapper;
    }
}
