package com.homexa.ui.components;

import com.homexa.entity.GstInvoice;
import com.homexa.enums.InvoiceStatus;
import com.homexa.exception.HomexaException;
import com.homexa.service.InvoiceService;
import com.homexa.util.FormatUtils;
import com.homexa.util.SvgChartUtils;
import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.Html;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import java.util.List;

/**
 * Classic Indian GST Electronic Tax Invoice (e-Invoice) viewer with QR code,
 * CGST/SGST breakdown, print action, and customer settlement support.
 */
public class GstInvoiceDialog extends Dialog {

    public GstInvoiceDialog(
            GstInvoice invoice,
            boolean allowCustomerPayment,
            Long customerUserId,
            InvoiceService invoiceService,
            Runnable onUpdatedCallback) {

        setWidth("min(760px, 96vw)");
        setHeaderTitle("Indian GST Electronic Tax Invoice — " + invoice.getInvoiceNumber());

        VerticalLayout sheet = new VerticalLayout();
        sheet.setPadding(true);
        sheet.setSpacing(false);
        sheet.getStyle()
                .set("background", ThemePalette.WHITE)
                .set("border", "1px solid " + ThemePalette.BORDER)
                .set("border-radius", "10px")
                .set("gap", "14px");

        // Top classic invoice header
        HorizontalLayout topBand = new HorizontalLayout();
        topBand.setWidthFull();
        topBand.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        topBand.setAlignItems(FlexComponent.Alignment.CENTER);
        topBand.getStyle()
                .set("background", ThemePalette.NAVY)
                .set("color", ThemePalette.WHITE)
                .set("padding", "16px 18px")
                .set("border-radius", "8px")
                .set("flex-wrap", "wrap")
                .set("gap", "10px");

        VerticalLayout brandSide = new VerticalLayout();
        brandSide.setPadding(false);
        brandSide.setSpacing(false);
        H3 taxTitle = new H3("TAX INVOICE (e-Invoice)");
        taxTitle.getStyle().set("margin", "0").set("color", ThemePalette.WHITE).set("letter-spacing", "0.04em");
        Span subRule = new Span("Issued under Rule 46 of CGST Rules, 2017 • Homexa Verified Billing");
        subRule.getStyle().set("font-size", "12px").set("color", "#CBD5E1");
        brandSide.add(taxTitle, subRule);

        Span statusBadge = UiFactory.createBadge(
                invoice.getStatus().getDisplayName(),
                invoice.getStatus() == InvoiceStatus.PAID ? "#DCFCE7" : "#FEF3C7",
                invoice.getStatus() == InvoiceStatus.PAID ? "#166534" : "#92400E");
        topBand.add(brandSide, statusBadge);

        // IRN & QR Code Strip
        HorizontalLayout irnRow = new HorizontalLayout();
        irnRow.setWidthFull();
        irnRow.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        irnRow.setAlignItems(FlexComponent.Alignment.CENTER);
        irnRow.getStyle()
                .set("background", ThemePalette.BG_SECONDARY)
                .set("border", "1px solid " + ThemePalette.BORDER)
                .set("border-radius", "8px")
                .set("padding", "12px 14px")
                .set("flex-wrap", "wrap")
                .set("gap", "12px");

        VerticalLayout irnDetails = new VerticalLayout();
        irnDetails.setPadding(false);
        irnDetails.setSpacing(false);
        irnDetails.getStyle().set("gap", "4px").set("max-width", "540px");
        irnDetails.add(
                metaLine("Invoice No:", invoice.getInvoiceNumber() + "   |   Date: " + FormatUtils.formatDateTime(invoice.getInvoiceDate())),
                metaLine("Ack No:", invoice.getAckNumber() + "   |   Ack Date: " + FormatUtils.formatDateTime(invoice.getAckDate())),
                metaLine("Place of Supply:", invoice.getPlaceOfSupply() + "   |   Due Date: " + FormatUtils.formatDate(invoice.getDueDate())),
                metaLine("IRN:", invoice.getIrn()));

        Html qrGraphic = new Html(SvgChartUtils.buildQrCodeSvg(invoice.getIrn() + "|" + invoice.getInvoiceNumber()));
        irnRow.add(irnDetails, qrGraphic);

        // Supplier & Recipient Cards
        Div partiesGrid = new Div();
        partiesGrid.setWidthFull();
        partiesGrid.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(260px, 1fr))")
                .set("gap", "12px");

        VerticalLayout supplierBox = partyBox(
                "Supplier (Service Provider)",
                invoice.getProvider().getBusinessName(),
                "Authorized Signatory: " + invoice.getProvider().getUser().getFullName(),
                "Location: " + invoice.getProvider().getLocation(),
                "GSTIN: " + invoice.getProviderGstin());

        String bookingRef = invoice.getBooking() != null ? invoice.getBooking().getBookingReference() : "-";
        String addr = invoice.getBooking() != null
                ? invoice.getBooking().getServiceAddress() + ", " + invoice.getBooking().getCity()
                : invoice.getCustomer().getCity();
        VerticalLayout customerBox = partyBox(
                "Recipient (Billed To)",
                invoice.getCustomer().getUser().getFullName(),
                "Service Address: " + addr,
                "Booking Ref: " + bookingRef,
                "Place of Supply: " + invoice.getPlaceOfSupply());
        partiesGrid.add(supplierBox, customerBox);

        // Line-item & GST Calculation Table
        VerticalLayout calcCard = new VerticalLayout();
        calcCard.setPadding(true);
        calcCard.setSpacing(false);
        calcCard.getStyle()
                .set("border", "1px solid " + ThemePalette.BORDER)
                .set("border-radius", "8px")
                .set("gap", "8px");

        Span itemHeader = new Span("Service Particulars (SAC: " + invoice.getSacCode() + ")");
        itemHeader.getStyle().set("font-weight", "700").set("color", ThemePalette.NAVY).set("font-size", "14px");

        Span serviceLine = new Span(invoice.getServiceTitle());
        serviceLine.getStyle().set("font-size", "14px").set("color", ThemePalette.TEXT_PRIMARY).set("font-weight", "600");

        calcCard.add(
                itemHeader,
                serviceLine,
                amountRow("Service Base Charge", FormatUtils.formatInr(invoice.getBaseAmount()), false),
                amountRow("Material & Parts Charges", FormatUtils.formatInr(invoice.getMaterialCharges()), false),
                amountRow("Less: Discount", "-" + FormatUtils.formatInr(invoice.getDiscountAmount()), false),
                amountRow("Taxable Value", FormatUtils.formatInr(invoice.getTaxableValue()), true),
                amountRow("CGST @ " + invoice.getCgstRate() + "%", FormatUtils.formatInr(invoice.getCgstAmount()), false),
                amountRow("SGST @ " + invoice.getSgstRate() + "%", FormatUtils.formatInr(invoice.getSgstAmount()), false),
                amountRow("Total GST (CGST + SGST)", FormatUtils.formatInr(invoice.getTotalGstAmount()), true),
                amountRow("Grand Total (Inclusive of GST)", FormatUtils.formatInr(invoice.getGrandTotal()), true));

        Span wordsSpan = new Span("Amount Chargeable (in Words): " + invoice.getAmountInWords());
        wordsSpan.getStyle()
                .set("font-size", "13px")
                .set("font-weight", "600")
                .set("color", ThemePalette.DARK_BLUE)
                .set("background", "#EFF6FF")
                .set("padding", "8px 12px")
                .set("border-radius", "6px");

        sheet.add(topBand, irnRow, partiesGrid, calcCard, wordsSpan);

        if (invoice.getNotes() != null && !invoice.getNotes().isBlank()) {
            Span notesSpan = new Span("Remarks: " + invoice.getNotes());
            notesSpan.getStyle().set("font-size", "12px").set("color", ThemePalette.TEXT_SECONDARY);
            sheet.add(notesSpan);
        }

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            Span paidNote = new Span("Settled via " + invoice.getPaymentMode()
                    + " on " + FormatUtils.formatDateTimeWithSeconds(invoice.getPaidAt()));
            paidNote.getStyle()
                    .set("font-size", "13px")
                    .set("font-weight", "700")
                    .set("color", "#166534")
                    .set("background", "#DCFCE7")
                    .set("padding", "8px 12px")
                    .set("border-radius", "6px");
            sheet.add(paidNote);
        } else if (allowCustomerPayment && customerUserId != null) {
            HorizontalLayout payBar = new HorizontalLayout();
            payBar.setWidthFull();
            payBar.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
            payBar.setAlignItems(FlexComponent.Alignment.CENTER);
            payBar.getStyle()
                    .set("background", "#EFF6FF")
                    .set("border", "1px solid #BFDBFE")
                    .set("padding", "12px 14px")
                    .set("border-radius", "8px")
                    .set("flex-wrap", "wrap")
                    .set("gap", "10px");

            Span payHint = new Span("Pay securely via UPI (GPay / PhonePe), Card, NetBanking, or Wallet");
            payHint.getStyle().set("font-size", "13px").set("font-weight", "600").set("color", ThemePalette.DARK_BLUE);

            Button payBtn = UiFactory.createPrimaryButton("Proceed to Pay " + FormatUtils.formatInr(invoice.getGrandTotal()));
            payBtn.getStyle().set("background", ThemePalette.SUCCESS);
            payBtn.setIcon(VaadinIcon.LOCK.create());
            payBtn.addClickListener(e -> {
                close();
                new PaymentGatewayDialog(invoice, customerUserId, invoiceService, onUpdatedCallback).open();
            });
            payBar.add(payHint, payBtn);
            sheet.add(payBar);
        }

        add(sheet);

        Button printBtn = UiFactory.createOutlineButton("Print / Save PDF");
        printBtn.setIcon(VaadinIcon.PRINT.create());
        printBtn.addClickListener(e -> UI.getCurrent().getPage().executeJs("window.print()"));

        Button closeBtn = UiFactory.createPrimaryButton("Close");
        closeBtn.addClickListener(e -> close());
        getFooter().add(printBtn, closeBtn);
    }

    private HorizontalLayout metaLine(String key, String value) {
        HorizontalLayout row = new HorizontalLayout();
        row.setSpacing(false);
        row.getStyle().set("gap", "6px").set("flex-wrap", "wrap");
        Span k = new Span(key);
        k.getStyle().set("font-size", "12px").set("font-weight", "700").set("color", ThemePalette.NAVY);
        Span v = new Span(value);
        v.getStyle().set("font-size", "12px").set("color", ThemePalette.TEXT_SECONDARY).set("word-break", "break-all");
        row.add(k, v);
        return row;
    }

    private VerticalLayout partyBox(String heading, String name, String line1, String line2, String line3) {
        VerticalLayout box = new VerticalLayout();
        box.setPadding(true);
        box.setSpacing(false);
        box.getStyle()
                .set("border", "1px solid " + ThemePalette.BORDER)
                .set("border-radius", "8px")
                .set("background", ThemePalette.WHITE)
                .set("gap", "4px");
        Span h = new Span(heading.toUpperCase());
        h.getStyle().set("font-size", "11px").set("font-weight", "700").set("color", ThemePalette.ROYAL_BLUE);
        Span n = new Span(name);
        n.getStyle().set("font-size", "15px").set("font-weight", "700").set("color", ThemePalette.NAVY);
        Span l1 = new Span(line1);
        l1.getStyle().set("font-size", "12px").set("color", ThemePalette.TEXT_SECONDARY);
        Span l2 = new Span(line2);
        l2.getStyle().set("font-size", "12px").set("color", ThemePalette.TEXT_SECONDARY);
        Span l3 = new Span(line3);
        l3.getStyle().set("font-size", "12px").set("font-weight", "700").set("color", ThemePalette.NAVY);
        box.add(h, n, l1, l2, l3);
        return box;
    }

    private HorizontalLayout amountRow(String label, String amount, boolean highlight) {
        HorizontalLayout row = new HorizontalLayout();
        row.setWidthFull();
        row.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        if (highlight) {
            row.getStyle()
                    .set("border-top", "1px solid " + ThemePalette.BORDER)
                    .set("padding-top", "6px")
                    .set("margin-top", "2px");
        }
        Span l = new Span(label);
        l.getStyle()
                .set("font-size", highlight ? "14px" : "13px")
                .set("font-weight", highlight ? "700" : "500")
                .set("color", highlight ? ThemePalette.NAVY : ThemePalette.TEXT_SECONDARY);
        Span a = new Span(amount);
        a.getStyle()
                .set("font-size", highlight ? "14px" : "13px")
                .set("font-weight", highlight ? "800" : "600")
                .set("color", highlight ? ThemePalette.NAVY : ThemePalette.TEXT_PRIMARY);
        row.add(l, a);
        return row;
    }
}
