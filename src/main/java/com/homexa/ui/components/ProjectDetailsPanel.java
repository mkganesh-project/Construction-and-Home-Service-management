package com.homexa.ui.components;

import com.homexa.dto.ProjectFinancialSummary;
import com.homexa.entity.ConstructionProject;
import com.homexa.entity.ProjectExpense;
import com.homexa.entity.ProjectMilestone;
import com.homexa.enums.MilestoneStatus;
import com.homexa.enums.Role;
import com.homexa.exception.HomexaException;
import com.homexa.service.ConstructionService;
import com.homexa.util.FormatUtils;
import com.homexa.util.SvgChartUtils;
import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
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
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextField;
import java.time.LocalDate;
import java.util.List;

/**
 * Interactive construction project workspace displaying timeline milestones, financial summary,
 * progress gauges, contractor milestone updates, and recorded project expenditure.
 */
public class ProjectDetailsPanel extends VerticalLayout {

    private final ConstructionProject project;
    private final Long actorUserId;
    private final Role actorRole;
    private final ConstructionService constructionService;
    private final Runnable onChangeCallback;

    public ProjectDetailsPanel(
            ConstructionProject project,
            Long actorUserId,
            Role actorRole,
            ConstructionService constructionService,
            Runnable onChangeCallback) {
        this.project = project;
        this.actorUserId = actorUserId;
        this.actorRole = actorRole;
        this.constructionService = constructionService;
        this.onChangeCallback = onChangeCallback;

        setPadding(false);
        setSpacing(true);
        setWidthFull();
        render();
    }

    private void render() {
        removeAll();

        ProjectFinancialSummary summary = constructionService.calculateProjectSummary(project.getId());
        List<ProjectMilestone> milestones = constructionService.findProjectMilestones(project.getId());
        List<ProjectExpense> expenses = constructionService.findProjectExpenses(project.getId());

        // Top Overview Card
        VerticalLayout headerCard = UiFactory.createCard();
        headerCard.setWidthFull();

        HorizontalLayout topRow = new HorizontalLayout();
        topRow.setWidthFull();
        topRow.setAlignItems(FlexComponent.Alignment.CENTER);
        topRow.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        topRow.getStyle().set("flex-wrap", "wrap").set("gap", "16px");

        VerticalLayout titleBlock = new VerticalLayout();
        titleBlock.setPadding(false);
        titleBlock.setSpacing(false);
        titleBlock.getStyle().set("gap", "6px");

        HorizontalLayout badges = new HorizontalLayout(
                UiFactory.createBadge(project.getProjectCode(), "#EFF6FF", ThemePalette.DARK_BLUE),
                UiFactory.createProjectStatusBadge(project.getStatus()));
        badges.setSpacing(true);

        H3 title = new H3(project.getTitle());
        title.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);

        Span meta = new Span(project.getConstructionType().getDisplayName() + " • "
                + project.getAreaSqFt() + " sq.ft • " + project.getLocation()
                + " • Expected Completion: " + FormatUtils.formatDate(project.getExpectedCompletionDate()));
        meta.getStyle().set("font-size", "13px").set("color", ThemePalette.TEXT_SECONDARY);

        Span parties = new Span("Homeowner: " + project.getCustomer().getUser().getFullName()
                + "  |  Contractor: " + project.getContractor().getBusinessName());
        parties.getStyle().set("font-size", "13px").set("font-weight", "600").set("color", ThemePalette.TEXT_PRIMARY);

        titleBlock.add(badges, title, meta, parties);

        Div progressRing = UiFactory.createSvgContainer(SvgChartUtils.buildProgressRingSvg(summary.completionPercentage()));
        topRow.add(titleBlock, progressRing);

        ProgressBar progressBar = new ProgressBar(0, 100, summary.completionPercentage());
        progressBar.setWidthFull();
        progressBar.setHeight("10px");

        Span progressLabel = new Span("Overall Milestone Progress: " + summary.completionPercentage()
                + "% (" + summary.completedMilestones() + " of " + summary.totalMilestones() + " stages completed)");
        progressLabel.getStyle().set("font-size", "13px").set("font-weight", "600").set("color", ThemePalette.NAVY);

        Paragraph updateNote = new Paragraph("Latest Contractor Update: "
                + (project.getLatestContractorUpdate() != null ? project.getLatestContractorUpdate() : "Project initialized."));
        updateNote.getStyle()
                .set("margin", "6px 0 0 0")
                .set("padding", "10px 14px")
                .set("background", ThemePalette.BG_SECONDARY)
                .set("border-left", "4px solid " + ThemePalette.ROYAL_BLUE)
                .set("border-radius", "6px")
                .set("font-size", "13px")
                .set("color", ThemePalette.TEXT_PRIMARY);

        headerCard.add(topRow, progressLabel, progressBar, updateNote);

        // Financial KPI Grid
        Div financeGrid = new Div();
        financeGrid.setWidthFull();
        financeGrid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(210px, 1fr))")
                .set("gap", "16px");

        String remainingColor = summary.remainingBudget().signum() >= 0 ? ThemePalette.SUCCESS : ThemePalette.ERROR;
        financeGrid.add(
                UiFactory.createKpiCard("Estimated Project Cost", FormatUtils.formatInr(summary.estimatedCost()),
                        "Accepted quotation value", VaadinIcon.COIN_PILES, ThemePalette.ROYAL_BLUE),
                UiFactory.createKpiCard("Recorded Expenditure", FormatUtils.formatInr(summary.totalExpenditure()),
                        expenses.size() + " expense entries", VaadinIcon.INVOICE, ThemePalette.AMBER),
                UiFactory.createKpiCard("Remaining Budget", FormatUtils.formatInr(summary.remainingBudget()),
                        summary.remainingBudget().signum() >= 0 ? "Within budget" : "Over budget alert",
                        VaadinIcon.WALLET, remainingColor));

        // 8-Stage Visual Timeline
        VerticalLayout timelineCard = UiFactory.createCard();
        timelineCard.setWidthFull();
        H4 timelineTitle = new H4("Construction Milestones (8-Stage Visual Timeline)");
        timelineTitle.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
        timelineCard.add(timelineTitle);

        boolean canUpdateMilestones = actorRole == Role.PROVIDER
                && project.getContractor().getUser().getId().equals(actorUserId);

        for (ProjectMilestone milestone : milestones) {
            Div stepRow = new Div();
            stepRow.setWidthFull();
            stepRow.getStyle()
                    .set("display", "flex")
                    .set("flex-wrap", "wrap")
                    .set("align-items", "center")
                    .set("justify-content", "space-between")
                    .set("gap", "12px")
                    .set("padding", "12px 14px")
                    .set("border", "1px solid " + ThemePalette.BORDER)
                    .set("border-radius", "10px")
                    .set("background", milestone.getStatus() == MilestoneStatus.COMPLETED ? "#F0FDF4" : ThemePalette.WHITE);

            HorizontalLayout left = new HorizontalLayout();
            left.setAlignItems(FlexComponent.Alignment.CENTER);
            left.setSpacing(true);

            Span numCircle = new Span(String.valueOf(milestone.getSequenceOrder()));
            numCircle.getStyle()
                    .set("width", "28px")
                    .set("height", "28px")
                    .set("border-radius", "50%")
                    .set("display", "inline-flex")
                    .set("align-items", "center")
                    .set("justify-content", "center")
                    .set("font-weight", "700")
                    .set("font-size", "13px")
                    .set("background", milestone.getStatus() == MilestoneStatus.COMPLETED ? ThemePalette.SUCCESS : ThemePalette.NAVY)
                    .set("color", ThemePalette.WHITE);

            VerticalLayout info = new VerticalLayout();
            info.setPadding(false);
            info.setSpacing(false);
            Span mTitle = new Span(milestone.getTitle());
            mTitle.getStyle().set("font-weight", "700").set("color", ThemePalette.NAVY).set("font-size", "14px");

            String dateInfo = "Target: " + FormatUtils.formatDate(milestone.getTargetDate())
                    + (milestone.getCompletedDate() != null ? " • Completed: " + FormatUtils.formatDate(milestone.getCompletedDate()) : "");
            Span mSub = new Span(dateInfo + (milestone.getContractorNotes() != null && !milestone.getContractorNotes().isBlank()
                    ? " • " + milestone.getContractorNotes() : ""));
            mSub.getStyle().set("font-size", "12px").set("color", ThemePalette.TEXT_SECONDARY);
            info.add(mTitle, mSub);
            left.add(numCircle, info);

            HorizontalLayout right = new HorizontalLayout();
            right.setAlignItems(FlexComponent.Alignment.CENTER);
            right.setSpacing(true);
            right.add(UiFactory.createMilestoneStatusBadge(milestone.getStatus()));

            if (canUpdateMilestones) {
                ComboBox<MilestoneStatus> statusBox = new ComboBox<>();
                statusBox.setItems(MilestoneStatus.values());
                statusBox.setItemLabelGenerator(MilestoneStatus::getDisplayName);
                statusBox.setValue(milestone.getStatus());
                statusBox.setWidth("145px");

                TextField noteField = new TextField();
                noteField.setPlaceholder("Site update note...");
                noteField.setValue(milestone.getContractorNotes() != null ? milestone.getContractorNotes() : "");
                noteField.setWidth("180px");

                Button saveBtn = UiFactory.createPrimaryButton("Save");
                saveBtn.addClickListener(e -> {
                    try {
                        constructionService.updateMilestone(
                                actorUserId,
                                actorRole,
                                milestone.getId(),
                                statusBox.getValue(),
                                noteField.getValue(),
                                "Updated '" + milestone.getTitle() + "' to " + statusBox.getValue().getDisplayName() + ".");
                        UiFactory.notifySuccess("Milestone '" + milestone.getTitle() + "' updated.");
                        render();
                        if (onChangeCallback != null) {
                            onChangeCallback.run();
                        }
                    } catch (HomexaException ex) {
                        UiFactory.notifyError(ex.getMessage());
                    }
                });
                right.add(statusBox, noteField, saveBtn);
            }

            stepRow.add(left, right);
            timelineCard.add(stepRow);
        }

        // Recorded Expenses Card
        VerticalLayout expenseCard = UiFactory.createCard();
        expenseCard.setWidthFull();
        H4 expTitle = new H4("Project Expenditure Ledger");
        expTitle.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);
        expenseCard.add(expTitle);

        Grid<ProjectExpense> expenseGrid = new Grid<>(ProjectExpense.class, false);
        expenseGrid.setAllRowsVisible(true);
        expenseGrid.addColumn(e -> FormatUtils.formatDate(e.getExpenseDate())).setHeader("Date").setAutoWidth(true);
        expenseGrid.addColumn(ProjectExpense::getTitle).setHeader("Description").setFlexGrow(2);
        expenseGrid.addColumn(ProjectExpense::getCategory).setHeader("Category").setAutoWidth(true);
        expenseGrid.addColumn(e -> FormatUtils.formatInr(e.getAmount())).setHeader("Amount").setAutoWidth(true);
        expenseGrid.addColumn(e -> e.getNotes() != null ? e.getNotes() : "-").setHeader("Notes").setFlexGrow(1);
        expenseGrid.setItems(expenses);
        expenseCard.add(expenseGrid);

        // Allow customer or contractor to record an expense
        if (actorRole == Role.CUSTOMER || actorRole == Role.PROVIDER || actorRole == Role.ADMIN) {
            HorizontalLayout addExpRow = new HorizontalLayout();
            addExpRow.setWidthFull();
            addExpRow.getStyle().set("flex-wrap", "wrap").set("align-items", "flex-end");

            TextField expDesc = new TextField("Expense Title");
            expDesc.setPlaceholder("e.g., Cement & Tiles");
            ComboBox<String> expCat = new ComboBox<>("Category");
            expCat.setItems("Materials", "Labour", "Engineering", "Permits", "Equipment", "Fixtures");
            expCat.setValue("Materials");
            BigDecimalField expAmount = new BigDecimalField("Amount (₹)");
            DatePicker expDate = new DatePicker("Date");
            expDate.setValue(LocalDate.now());
            TextField expNotes = new TextField("Notes");

            Button addExpBtn = UiFactory.createPrimaryButton("Record Expense");
            addExpBtn.addClickListener(e -> {
                if (expDesc.isEmpty() || expCat.isEmpty() || expAmount.isEmpty() || expAmount.getValue().signum() <= 0) {
                    UiFactory.notifyError("Enter a valid expense title, category, and positive amount.");
                    return;
                }
                try {
                    constructionService.addProjectExpense(
                            actorUserId,
                            actorRole,
                            project.getId(),
                            expDesc.getValue(),
                            expCat.getValue(),
                            expAmount.getValue(),
                            expDate.getValue(),
                            expNotes.getValue());
                    UiFactory.notifySuccess("Expense recorded and project budget recalculated.");
                    render();
                    if (onChangeCallback != null) {
                        onChangeCallback.run();
                    }
                } catch (HomexaException ex) {
                    UiFactory.notifyError(ex.getMessage());
                }
            });

            addExpRow.add(expDesc, expCat, expAmount, expDate, expNotes, addExpBtn);
            expenseCard.add(addExpRow);
        }

        add(headerCard, financeGrid, timelineCard, expenseCard);
    }
}
