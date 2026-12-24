package com.homexa.ui.admin;

import com.homexa.dto.AdminDashboardStats;
import com.homexa.entity.ActivityLog;
import com.homexa.entity.Booking;
import com.homexa.entity.ConstructionProject;
import com.homexa.entity.GstInvoice;
import com.homexa.entity.ProviderProfile;
import com.homexa.entity.ServiceCategory;
import com.homexa.entity.User;
import com.homexa.enums.InvoiceStatus;
import com.homexa.enums.Role;
import com.homexa.exception.HomexaException;
import com.homexa.security.SecurityService;
import com.homexa.service.ActivityLogService;
import com.homexa.service.AdminService;
import com.homexa.service.CatalogService;
import com.homexa.service.ConstructionService;
import com.homexa.service.InvoiceService;
import com.homexa.ui.components.FooterComponent;
import com.homexa.ui.components.GstInvoiceDialog;
import com.homexa.ui.components.MainLayout;
import com.homexa.ui.components.ProjectDetailsPanel;
import com.homexa.ui.components.UiFactory;
import com.homexa.util.FormatUtils;
import com.homexa.util.SvgChartUtils;
import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import java.util.List;
import java.util.Locale;

/**
 * Administrator operations center displaying live database statistics, SVG charts,
 * user management, provider approval workflow, categories, bookings, and construction projects.
 */
@Route(value = "admin/dashboard", layout = MainLayout.class)
@PageTitle("Administrator Dashboard | Homexa")
@RolesAllowed("ADMIN")
public class AdminDashboardView extends VerticalLayout {

    private final AdminService adminService;
    private final CatalogService catalogService;
    private final ConstructionService constructionService;
    private final SecurityService securityService;
    private final ActivityLogService activityLogService;
    private final InvoiceService invoiceService;

    private final Div container = UiFactory.createSectionContainer();
    private final Div kpiGrid = new Div();
    private final Div chartsGrid = new Div();
    private final Div tabContent = new Div();
    private Tabs tabs;

    public AdminDashboardView(
            AdminService adminService,
            CatalogService catalogService,
            ConstructionService constructionService,
            SecurityService securityService,
            ActivityLogService activityLogService,
            InvoiceService invoiceService) {
        this.adminService = adminService;
        this.catalogService = catalogService;
        this.constructionService = constructionService;
        this.securityService = securityService;
        this.activityLogService = activityLogService;
        this.invoiceService = invoiceService;

        setPadding(false);
        setSpacing(false);
        setWidthFull();
        getStyle().set("background", ThemePalette.BG_SECONDARY).set("min-height", "100vh");

        container.getStyle().set("padding-top", "28px").set("padding-bottom", "48px");
        HorizontalLayout headerBar = new HorizontalLayout();
        headerBar.setWidthFull();
        headerBar.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        headerBar.setAlignItems(FlexComponent.Alignment.CENTER);
        headerBar.getStyle().set("flex-wrap", "wrap").set("gap", "12px");

        Button refreshBtn = UiFactory.createOutlineButton("Refresh Live Metrics");
        refreshBtn.setIcon(VaadinIcon.REFRESH.create());
        refreshBtn.addClickListener(e -> {
            refreshStats();
            renderActiveTab();
            UiFactory.notifySuccess("Metrics refreshed from database.");
        });

        HorizontalLayout rightControls = new HorizontalLayout(UiFactory.createLiveClockBadge("Live Time: "), refreshBtn);
        rightControls.setAlignItems(FlexComponent.Alignment.CENTER);
        rightControls.getStyle().set("flex-wrap", "wrap").set("gap", "10px");

        headerBar.add(UiFactory.createSectionHeader(
                "Platform Governance",
                "Homexa Administrator Control Center",
                "Live operational metrics queried from the database with provider approval, user, category, booking, and project management."),
                rightControls);
        container.add(headerBar);

        kpiGrid.setWidthFull();
        kpiGrid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(210px, 1fr))")
                .set("gap", "16px")
                .set("margin-bottom", "20px");

        chartsGrid.setWidthFull();
        chartsGrid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(320px, 1fr))")
                .set("gap", "18px")
                .set("margin-bottom", "24px");

        tabs = new Tabs(
                new Tab("Provider Approvals"),
                new Tab("User Management"),
                new Tab("Service Categories"),
                new Tab("All Bookings"),
                new Tab("Construction Projects"),
                new Tab("Billing & GST Invoices"),
                new Tab("Live Activity Audit"));
        tabs.setWidthFull();
        tabs.getStyle().set("background", ThemePalette.WHITE).set("border-radius", "10px").set("border", "1px solid " + ThemePalette.BORDER);

        tabContent.setWidthFull();
        tabContent.getStyle().set("margin-top", "20px");
        tabs.addSelectedChangeListener(e -> renderActiveTab());

        container.add(kpiGrid, chartsGrid, tabs, tabContent);
        add(container, new FooterComponent());

        refreshStats();
        renderActiveTab();
    }

    private void refreshStats() {
        kpiGrid.removeAll();
        chartsGrid.removeAll();

        AdminDashboardStats stats = adminService.getDashboardStats();
        List<GstInvoice> allInvoices = invoiceService.findAllInvoices();
        java.math.BigDecimal totalInvoiced = allInvoices.stream().map(GstInvoice::getGrandTotal)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        java.math.BigDecimal totalPaid = allInvoices.stream().filter(i -> i.getStatus() == InvoiceStatus.PAID)
                .map(GstInvoice::getGrandTotal).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        java.math.BigDecimal totalGst = allInvoices.stream().map(GstInvoice::getTotalGstAmount)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        tabs.getTabAt(0).setLabel("Provider Approvals (" + stats.pendingApprovals() + " pending)");
        tabs.getTabAt(1).setLabel("User Management (" + (stats.totalCustomers() + stats.totalProviders() + 1) + ")");
        tabs.getTabAt(3).setLabel("All Bookings (" + stats.totalBookings() + ")");
        tabs.getTabAt(5).setLabel("Billing & GST Invoices (" + allInvoices.size() + ")");
        tabs.getTabAt(6).setLabel("Live Activity Audit (" + activityLogService.findRecentActivity().size() + ")");

        kpiGrid.add(
                UiFactory.createKpiCard("Registered Customers", String.valueOf(stats.totalCustomers()), "Active homeowner accounts", VaadinIcon.USERS, ThemePalette.ROYAL_BLUE),
                UiFactory.createKpiCard("Service Providers", String.valueOf(stats.totalProviders()), stats.approvedProviders() + " approved • " + stats.pendingApprovals() + " pending", VaadinIcon.BRIEFCASE, ThemePalette.DARK_BLUE),
                UiFactory.createKpiCard("Total Bookings", String.valueOf(stats.totalBookings()), stats.completedBookings() + " completed • " + stats.pendingBookings() + " pending", VaadinIcon.CALENDAR, ThemePalette.AMBER),
                UiFactory.createKpiCard("Active Construction Projects", String.valueOf(stats.activeConstructionProjects()), "Tracked 8-stage builds", VaadinIcon.BUILDING, ThemePalette.SUCCESS),
                UiFactory.createKpiCard("Platform Booking Value", FormatUtils.formatInr(stats.platformBookingValue()), "Completed: " + FormatUtils.formatInr(stats.completedBookingValue()), VaadinIcon.WALLET, ThemePalette.NAVY),
                UiFactory.createKpiCard("GST Billing & Tax", FormatUtils.formatInr(totalInvoiced), "Paid: " + FormatUtils.formatInr(totalPaid) + " • GST: " + FormatUtils.formatInr(totalGst), VaadinIcon.INVOICE, ThemePalette.ROYAL_BLUE));

        VerticalLayout chart1 = UiFactory.createCard();
        chart1.add(UiFactory.createSvgContainer(
                SvgChartUtils.buildHorizontalBarChartSvg("Bookings by Service Category", stats.bookingsByCategory(), ThemePalette.ROYAL_BLUE)));

        VerticalLayout chart2 = UiFactory.createCard();
        chart2.add(UiFactory.createSvgContainer(
                SvgChartUtils.buildHorizontalBarChartSvg("Bookings by Workflow Status", stats.bookingsByStatus(), ThemePalette.DARK_BLUE)));

        chartsGrid.add(chart1, chart2);
    }

    private void renderActiveTab() {
        tabContent.removeAll();
        switch (tabs.getSelectedIndex()) {
            case 0 -> tabContent.add(buildProviderApprovalsTab());
            case 1 -> tabContent.add(buildUsersTab());
            case 2 -> tabContent.add(buildCategoriesTab());
            case 3 -> tabContent.add(buildBookingsTab());
            case 4 -> tabContent.add(buildProjectsTab());
            case 5 -> tabContent.add(buildGstInvoicesTab());
            case 6 -> tabContent.add(buildLiveActivityTab());
            default -> tabContent.add(buildProviderApprovalsTab());
        }
    }

    private VerticalLayout buildProviderApprovalsTab() {
        VerticalLayout card = UiFactory.createCard();
        card.setWidthFull();
        H3 title = new H3("Service Provider Approval Management");
        title.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
        card.add(title);

        Grid<ProviderProfile> grid = new Grid<>(ProviderProfile.class, false);
        grid.setAllRowsVisible(true);
        grid.addColumn(ProviderProfile::getBusinessName).setHeader("Business Name").setFlexGrow(2);
        grid.addColumn(p -> p.getUser().getFullName()).setHeader("Owner").setAutoWidth(true);
        grid.addColumn(ProviderProfile::getSpecialization).setHeader("Specialization").setFlexGrow(1);
        grid.addColumn(ProviderProfile::getLocation).setHeader("City").setAutoWidth(true);
        grid.addColumn(p -> p.getExperienceYears() + " yrs").setHeader("Exp").setAutoWidth(true);
        grid.addComponentColumn(p -> UiFactory.createBadge(
                p.isApproved() ? "Approved" : "Pending Approval",
                p.isApproved() ? "#DCFCE7" : "#FEF3C7",
                p.isApproved() ? "#166534" : "#92400E")).setHeader("Approval").setAutoWidth(true);
        grid.addComponentColumn(p -> {
            Button btn = p.isApproved()
                    ? UiFactory.createOutlineButton("Pause Listing")
                    : UiFactory.createPrimaryButton("Approve Provider");
            btn.addClickListener(e -> {
                adminService.setProviderApproval(p.getId(), !p.isApproved());
                UiFactory.notifySuccess("Provider " + p.getBusinessName() + (p.isApproved() ? " paused." : " approved."));
                refreshStats();
                renderActiveTab();
            });
            return btn;
        }).setHeader("Action").setAutoWidth(true);

        grid.setItems(adminService.findAllProviders());
        card.add(grid);
        return card;
    }

    private VerticalLayout buildUsersTab() {
        VerticalLayout card = UiFactory.createCard();
        card.setWidthFull();
        H3 title = new H3("Registered Users Management");
        title.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
        card.add(title);

        Long currentAdminId = securityService.requireCurrentUser().getId();

        Grid<User> grid = new Grid<>(User.class, false);
        grid.setAllRowsVisible(true);
        grid.addColumn(User::getFullName).setHeader("Full Name").setFlexGrow(1);
        grid.addColumn(User::getEmail).setHeader("Email").setFlexGrow(2);
        grid.addColumn(u -> u.getRole().getDisplayName()).setHeader("Role").setAutoWidth(true);
        grid.addColumn(User::getCity).setHeader("City").setAutoWidth(true);
        grid.addColumn(u -> FormatUtils.formatDateTime(u.getCreatedAt())).setHeader("Registered On").setAutoWidth(true);
        grid.addComponentColumn(u -> UiFactory.createBadge(
                u.isActive() ? "Active" : "Suspended",
                u.isActive() ? "#DCFCE7" : "#FEE2E2",
                u.isActive() ? "#166534" : "#991B1B")).setHeader("Account Status").setAutoWidth(true);
        grid.addComponentColumn(u -> {
            if (u.getId().equals(currentAdminId)) {
                return new Span("Current Admin");
            }
            Button toggle = UiFactory.createOutlineButton(u.isActive() ? "Suspend" : "Activate");
            toggle.addClickListener(e -> {
                adminService.setUserActive(u.getId(), !u.isActive());
                UiFactory.notifySuccess("Updated account status for " + u.getEmail());
                refreshStats();
                renderActiveTab();
            });
            return toggle;
        }).setHeader("Action").setAutoWidth(true);

        List<User> allUsers = adminService.findAllUsers();
        TextField userFilter = new TextField();
        userFilter.setPlaceholder("Search by name, email, role, or city...");
        userFilter.setPrefixComponent(VaadinIcon.SEARCH.create());
        userFilter.setWidthFull();
        userFilter.setValueChangeMode(ValueChangeMode.LAZY);

        grid.setItems(allUsers);
        userFilter.addValueChangeListener(e -> {
            String q = e.getValue() == null ? "" : e.getValue().trim().toLowerCase(Locale.ROOT);
            if (q.isEmpty()) {
                grid.setItems(allUsers);
            } else {
                grid.setItems(allUsers.stream()
                        .filter(u -> u.getFullName().toLowerCase(Locale.ROOT).contains(q)
                                || u.getEmail().toLowerCase(Locale.ROOT).contains(q)
                                || u.getRole().getDisplayName().toLowerCase(Locale.ROOT).contains(q)
                                || u.getCity().toLowerCase(Locale.ROOT).contains(q))
                        .toList());
            }
        });
        card.add(userFilter, grid);
        return card;
    }

    private VerticalLayout buildCategoriesTab() {
        VerticalLayout card = UiFactory.createCard();
        card.setWidthFull();
        H3 title = new H3("Service Category Management");
        title.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);

        HorizontalLayout addRow = new HorizontalLayout();
        addRow.setWidthFull();
        addRow.getStyle().set("flex-wrap", "wrap").set("align-items", "flex-end");
        TextField nameField = new TextField("Category Name");
        TextField descField = new TextField("Description");
        descField.getStyle().set("flex", "2 1 260px");
        Checkbox constrCheck = new Checkbox("Construction Category");
        Button addBtn = UiFactory.createPrimaryButton("Add Category");
        addBtn.addClickListener(e -> {
            if (nameField.isEmpty() || descField.isEmpty()) {
                UiFactory.notifyError("Provide both category name and description.");
                return;
            }
            try {
                catalogService.createCategory(nameField.getValue(), descField.getValue(), "TOOLS", constrCheck.getValue());
                UiFactory.notifySuccess("Category added.");
                renderActiveTab();
            } catch (HomexaException ex) {
                UiFactory.notifyError(ex.getMessage());
            }
        });
        addRow.add(nameField, descField, constrCheck, addBtn);

        Grid<ServiceCategory> grid = new Grid<>(ServiceCategory.class, false);
        grid.setAllRowsVisible(true);
        grid.addColumn(ServiceCategory::getName).setHeader("Name").setAutoWidth(true);
        grid.addColumn(ServiceCategory::getDescription).setHeader("Description").setFlexGrow(2);
        grid.addColumn(c -> c.isConstructionCategory() ? "Construction" : "Home Service").setHeader("Type").setAutoWidth(true);
        grid.addComponentColumn(c -> UiFactory.createBadge(
                c.isActive() ? "Active" : "Disabled",
                c.isActive() ? "#DCFCE7" : "#F1F5F9",
                c.isActive() ? "#166534" : "#475569")).setHeader("Status").setAutoWidth(true);
        grid.addComponentColumn(c -> {
            Button toggle = UiFactory.createOutlineButton(c.isActive() ? "Disable" : "Enable");
            toggle.addClickListener(e -> {
                catalogService.toggleCategoryActive(c.getId());
                renderActiveTab();
            });
            return toggle;
        }).setHeader("Action").setAutoWidth(true);

        grid.setItems(catalogService.findAllCategories());
        card.add(title, addRow, grid);
        return card;
    }

    private VerticalLayout buildBookingsTab() {
        VerticalLayout card = UiFactory.createCard();
        card.setWidthFull();
        H3 title = new H3("Platform Bookings Ledger");
        title.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);

        Grid<Booking> grid = new Grid<>(Booking.class, false);
        grid.setAllRowsVisible(true);
        grid.addColumn(Booking::getBookingReference).setHeader("Ref").setAutoWidth(true);
        grid.addColumn(b -> b.getCustomer().getUser().getFullName()).setHeader("Customer").setAutoWidth(true);
        grid.addColumn(b -> b.getProvider().getBusinessName()).setHeader("Provider").setAutoWidth(true);
        grid.addColumn(b -> b.getService().getTitle()).setHeader("Service").setFlexGrow(2);
        grid.addColumn(b -> FormatUtils.formatDate(b.getScheduledDate()) + " (" + b.getScheduledTimeSlot() + ")").setHeader("Scheduled").setAutoWidth(true);
        grid.addColumn(b -> FormatUtils.formatDateTime(b.getCreatedAt())).setHeader("Booked On").setAutoWidth(true);
        grid.addColumn(b -> FormatUtils.formatInr(b.getQuotedPrice())).setHeader("Value").setAutoWidth(true);
        grid.addComponentColumn(b -> UiFactory.createBookingStatusBadge(b.getStatus())).setHeader("Status").setAutoWidth(true);

        List<Booking> allBookings = adminService.findAllBookings();
        TextField bookingFilter = new TextField();
        bookingFilter.setPlaceholder("Filter by reference, customer, provider, service, or status...");
        bookingFilter.setPrefixComponent(VaadinIcon.SEARCH.create());
        bookingFilter.setWidthFull();
        bookingFilter.setValueChangeMode(ValueChangeMode.LAZY);

        grid.setItems(allBookings);
        bookingFilter.addValueChangeListener(e -> {
            String q = e.getValue() == null ? "" : e.getValue().trim().toLowerCase(Locale.ROOT);
            if (q.isEmpty()) {
                grid.setItems(allBookings);
            } else {
                grid.setItems(allBookings.stream()
                        .filter(b -> b.getBookingReference().toLowerCase(Locale.ROOT).contains(q)
                                || b.getCustomer().getUser().getFullName().toLowerCase(Locale.ROOT).contains(q)
                                || b.getProvider().getBusinessName().toLowerCase(Locale.ROOT).contains(q)
                                || b.getService().getTitle().toLowerCase(Locale.ROOT).contains(q)
                                || b.getStatus().getDisplayName().toLowerCase(Locale.ROOT).contains(q))
                        .toList());
            }
        });
        card.add(title, bookingFilter, grid);
        return card;
    }

    private VerticalLayout buildProjectsTab() {
        VerticalLayout card = UiFactory.createCard();
        card.setWidthFull();
        H3 title = new H3("Construction Projects Overview");
        title.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);

        List<ConstructionProject> projects = adminService.findAllProjects();
        Grid<ConstructionProject> grid = new Grid<>(ConstructionProject.class, false);
        grid.setAllRowsVisible(true);
        grid.addColumn(ConstructionProject::getProjectCode).setHeader("Code").setAutoWidth(true);
        grid.addColumn(ConstructionProject::getTitle).setHeader("Project Title").setFlexGrow(2);
        grid.addColumn(p -> p.getCustomer().getUser().getFullName()).setHeader("Homeowner").setAutoWidth(true);
        grid.addColumn(p -> p.getContractor().getBusinessName()).setHeader("Contractor").setAutoWidth(true);
        grid.addColumn(p -> FormatUtils.formatInr(p.getEstimatedCost())).setHeader("Est. Cost").setAutoWidth(true);
        grid.addColumn(p -> FormatUtils.formatDate(p.getExpectedCompletionDate())).setHeader("Target Date").setAutoWidth(true);
        grid.addColumn(p -> constructionService.calculateProjectSummary(p.getId()).completionPercentage() + "%").setHeader("Progress").setAutoWidth(true);
        grid.addComponentColumn(p -> UiFactory.createProjectStatusBadge(p.getStatus())).setHeader("Status").setAutoWidth(true);
        grid.addComponentColumn(p -> {
            Button inspectBtn = UiFactory.createOutlineButton("Inspect Project");
            inspectBtn.addClickListener(e -> {
                Dialog d = new Dialog();
                d.setHeaderTitle(p.getProjectCode() + " — " + p.getTitle());
                d.setWidth("min(920px, 96vw)");
                Long adminId = securityService.requireCurrentUser().getId();
                d.add(new ProjectDetailsPanel(p, adminId, Role.ADMIN, constructionService, () -> {
                    refreshStats();
                    renderActiveTab();
                }));
                Button close = UiFactory.createPrimaryButton("Close");
                close.addClickListener(ev -> d.close());
                d.getFooter().add(close);
                d.open();
            });
            return inspectBtn;
        }).setHeader("Action").setAutoWidth(true);

        grid.setItems(projects);
        card.add(title, grid);
        return card;
    }

    private VerticalLayout buildGstInvoicesTab() {
        VerticalLayout card = UiFactory.createCard();
        card.setWidthFull();
        H3 title = new H3("Platform Billing & Indian GST Electronic Invoices");
        title.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);

        List<GstInvoice> allInvoices = invoiceService.findAllInvoices();
        card.add(title);

        java.math.BigDecimal totalBilled = allInvoices.stream().map(GstInvoice::getGrandTotal)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        java.math.BigDecimal totalGst = allInvoices.stream().map(GstInvoice::getTotalGstAmount)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);
        java.math.BigDecimal totalPaid = allInvoices.stream().filter(i -> i.getStatus() == InvoiceStatus.PAID)
                .map(GstInvoice::getGrandTotal).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        Div summaryRow = new Div();
        summaryRow.setWidthFull();
        summaryRow.getStyle().set("display", "grid").set("grid-template-columns", "repeat(auto-fit, minmax(180px, 1fr))").set("gap", "12px");
        summaryRow.add(
                UiFactory.createKpiCard("Total Invoices", String.valueOf(allInvoices.size()), "Issued across platform", VaadinIcon.INVOICE, ThemePalette.ROYAL_BLUE),
                UiFactory.createKpiCard("Total Billed (incl. GST)", FormatUtils.formatInr(totalBilled), "Total CGST + SGST: " + FormatUtils.formatInr(totalGst), VaadinIcon.WALLET, ThemePalette.DARK_BLUE),
                UiFactory.createKpiCard("Total Settled", FormatUtils.formatInr(totalPaid), "Unpaid: " + FormatUtils.formatInr(totalBilled.subtract(totalPaid)), VaadinIcon.CHECK_CIRCLE, ThemePalette.SUCCESS));
        card.add(summaryRow);

        if (allInvoices.isEmpty()) {
            card.add(UiFactory.createEmptyState("No GST Invoices Issued",
                    "GST e-Invoices issued by service providers to customers will appear here.", null));
            return card;
        }

        Grid<GstInvoice> grid = new Grid<>(GstInvoice.class, false);
        grid.setAllRowsVisible(true);
        grid.addColumn(GstInvoice::getInvoiceNumber).setHeader("Invoice No").setAutoWidth(true);
        grid.addColumn(i -> i.getProvider().getBusinessName()).setHeader("Provider").setAutoWidth(true);
        grid.addColumn(i -> i.getCustomer().getUser().getFullName()).setHeader("Customer").setAutoWidth(true);
        grid.addColumn(GstInvoice::getServiceTitle).setHeader("Service").setFlexGrow(2);
        grid.addColumn(i -> FormatUtils.formatInr(i.getTaxableValue())).setHeader("Taxable").setAutoWidth(true);
        grid.addColumn(i -> FormatUtils.formatInr(i.getTotalGstAmount())).setHeader("GST").setAutoWidth(true);
        grid.addColumn(i -> FormatUtils.formatInr(i.getGrandTotal())).setHeader("Grand Total").setAutoWidth(true);
        grid.addColumn(i -> FormatUtils.formatDateTime(i.getInvoiceDate())).setHeader("Issued On").setAutoWidth(true);
        grid.addComponentColumn(i -> UiFactory.createBadge(
                i.getStatus().getDisplayName(),
                i.getStatus() == InvoiceStatus.PAID ? "#DCFCE7" : "#FEF3C7",
                i.getStatus() == InvoiceStatus.PAID ? "#166534" : "#92400E")).setHeader("Status").setAutoWidth(true);
        grid.addComponentColumn(i -> {
            Button viewBtn = UiFactory.createOutlineButton("View Bill");
            viewBtn.addClickListener(e -> new GstInvoiceDialog(i, false, null, invoiceService, this::renderActiveTab).open());
            return viewBtn;
        }).setHeader("Action").setAutoWidth(true);

        grid.setItems(allInvoices);
        card.add(grid);
        return card;
    }

    private VerticalLayout buildLiveActivityTab() {
        VerticalLayout card = UiFactory.createCard();
        card.setWidthFull();
        H3 title = new H3("Live Platform Activity Audit Trail (Customer & Provider Actions)");
        title.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);

        List<ActivityLog> logs = activityLogService.findRecentActivity();

        ComboBox<Role> roleFilter = new ComboBox<>("Filter by Role");
        roleFilter.setItems(Role.values());
        roleFilter.setItemLabelGenerator(Role::getDisplayName);
        roleFilter.setClearButtonVisible(true);
        roleFilter.setPlaceholder("All Roles");

        TextField searchFilter = new TextField("Search Activity");
        searchFilter.setPlaceholder("Search actor, action, reference, or summary...");
        searchFilter.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchFilter.setWidth("320px");
        searchFilter.setValueChangeMode(ValueChangeMode.LAZY);

        Button refreshAuditBtn = UiFactory.createOutlineButton("Refresh Audit Log");
        refreshAuditBtn.setIcon(VaadinIcon.REFRESH.create());
        refreshAuditBtn.addClickListener(e -> {
            refreshStats();
            renderActiveTab();
        });

        HorizontalLayout filterBar = new HorizontalLayout(roleFilter, searchFilter, refreshAuditBtn);
        filterBar.setAlignItems(FlexComponent.Alignment.END);
        filterBar.getStyle().set("flex-wrap", "wrap").set("gap", "12px");

        Grid<ActivityLog> grid = new Grid<>(ActivityLog.class, false);
        grid.setAllRowsVisible(true);
        grid.addColumn(l -> FormatUtils.formatDateTimeWithSeconds(l.getCreatedAt())).setHeader("Timestamp").setAutoWidth(true);
        grid.addColumn(ActivityLog::getActorName).setHeader("Actor").setAutoWidth(true);
        grid.addComponentColumn(l -> UiFactory.createBadge(
                l.getActorRole().getDisplayName(),
                l.getActorRole() == Role.CUSTOMER ? "#EFF6FF"
                        : (l.getActorRole() == Role.PROVIDER ? "#FEF3C7" : "#DCFCE7"),
                l.getActorRole() == Role.CUSTOMER ? ThemePalette.DARK_BLUE
                        : (l.getActorRole() == Role.PROVIDER ? "#92400E" : "#166534")))
                .setHeader("Role").setAutoWidth(true);
        grid.addColumn(ActivityLog::getActionType).setHeader("Action").setAutoWidth(true);
        grid.addColumn(l -> l.getTargetReference() != null ? l.getTargetReference() : "-").setHeader("Reference").setAutoWidth(true);
        grid.addColumn(ActivityLog::getSummary).setHeader("Details").setFlexGrow(3);

        Runnable applyFilter = () -> {
            Role selectedRole = roleFilter.getValue();
            String q = searchFilter.getValue() == null ? "" : searchFilter.getValue().trim().toLowerCase(Locale.ROOT);
            grid.setItems(logs.stream()
                    .filter(l -> selectedRole == null || l.getActorRole() == selectedRole)
                    .filter(l -> q.isEmpty()
                            || l.getActorName().toLowerCase(Locale.ROOT).contains(q)
                            || l.getActionType().toLowerCase(Locale.ROOT).contains(q)
                            || (l.getTargetReference() != null && l.getTargetReference().toLowerCase(Locale.ROOT).contains(q))
                            || l.getSummary().toLowerCase(Locale.ROOT).contains(q))
                    .toList());
        };
        roleFilter.addValueChangeListener(e -> applyFilter.run());
        searchFilter.addValueChangeListener(e -> applyFilter.run());
        applyFilter.run();

        card.add(title, filterBar, grid);
        return card;
    }
}
