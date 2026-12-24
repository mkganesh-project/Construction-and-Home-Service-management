package com.homexa.ui.components;

import com.homexa.entity.Booking;
import com.homexa.entity.GstInvoice;
import com.homexa.exception.HomexaException;
import com.homexa.service.InvoiceService;
import com.homexa.util.FormatUtils;
import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextField;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Interactive modal for service providers to generate and send a real Indian GST e-Invoice to the customer.
 */
public class GenerateInvoiceDialog extends Dialog {

    public GenerateInvoiceDialog(
            Booking booking,
            Long providerUserId,
            InvoiceService invoiceService,
            Runnable onSentCallback) {

        setWidth("min(520px, 95vw)");
        setHeaderTitle("Generate Indian GST e-Invoice (" + booking.getBookingReference() + ")");

        VerticalLayout form = new VerticalLayout();
        form.setPadding(false);
        form.setSpacing(true);

        Span info = new Span("Customer: " + booking.getCustomer().getUser().getFullName()
                + " • Service: " + booking.getService().getTitle());
        info.getStyle().set("font-size", "13px").set("color", ThemePalette.TEXT_SECONDARY);

        BigDecimalField baseField = new BigDecimalField("Service Base Charge (₹)");
        baseField.setWidthFull();
        baseField.setValue(booking.getQuotedPrice());

        BigDecimalField materialField = new BigDecimalField("Material / Parts Charges (₹)");
        materialField.setWidthFull();
        materialField.setValue(BigDecimal.ZERO);

        BigDecimalField discountField = new BigDecimalField("Discount (₹)");
        discountField.setWidthFull();
        discountField.setValue(BigDecimal.ZERO);

        ComboBox<String> sacBox = new ComboBox<>("SAC Code");
        sacBox.setWidthFull();
        sacBox.setItems(List.of("9954", "9987", "9983"));
        sacBox.setItemLabelGenerator(code -> switch (code) {
            case "9954" -> "9954 — Construction & Civil Services";
            case "9987" -> "9987 — Maintenance, Repair & Installation";
            case "9983" -> "9983 — Architecture & Interior Design";
            default -> code;
        });
        sacBox.setValue(InvoiceService.suggestSacCode(booking.getService().getCategory().getName()));

        ComboBox<BigDecimal> gstBox = new ComboBox<>("GST Slab (Split equally as CGST + SGST)");
        gstBox.setWidthFull();
        gstBox.setItems(List.of(new BigDecimal("18.00"), new BigDecimal("12.00"), new BigDecimal("5.00")));
        gstBox.setItemLabelGenerator(r -> r.stripTrailingZeros().toPlainString() + "% ("
                + r.divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
                + "% CGST + "
                + r.divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
                + "% SGST)");
        gstBox.setValue(new BigDecimal("18.00"));

        TextField notesField = new TextField("Invoice Remarks / Warranty Notes");
        notesField.setWidthFull();
        notesField.setPlaceholder("e.g., 6-month workmanship warranty included");

        Span livePreview = new Span();
        livePreview.getStyle()
                .set("background", "#EFF6FF")
                .set("border", "1px solid #BFDBFE")
                .set("border-radius", "8px")
                .set("padding", "10px 12px")
                .set("font-size", "13px")
                .set("font-weight", "700")
                .set("color", ThemePalette.DARK_BLUE)
                .set("width", "100%")
                .set("box-sizing", "border-box");

        Runnable updatePreview = () -> {
            BigDecimal base = baseField.getValue() != null ? baseField.getValue() : BigDecimal.ZERO;
            BigDecimal mat = materialField.getValue() != null ? materialField.getValue() : BigDecimal.ZERO;
            BigDecimal disc = discountField.getValue() != null ? discountField.getValue() : BigDecimal.ZERO;
            BigDecimal taxable = base.add(mat).subtract(disc).max(BigDecimal.ZERO);
            BigDecimal rate = gstBox.getValue() != null ? gstBox.getValue() : new BigDecimal("18.00");
            BigDecimal gst = taxable.multiply(rate).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
            BigDecimal total = taxable.add(gst);
            livePreview.setText("Taxable: " + FormatUtils.formatInr(taxable)
                    + "  |  GST (" + rate.stripTrailingZeros().toPlainString() + "%): " + FormatUtils.formatInr(gst)
                    + "  |  Grand Total: " + FormatUtils.formatInr(total));
        };
        updatePreview.run();
        baseField.addValueChangeListener(e -> updatePreview.run());
        materialField.addValueChangeListener(e -> updatePreview.run());
        discountField.addValueChangeListener(e -> updatePreview.run());
        gstBox.addValueChangeListener(e -> updatePreview.run());

        form.add(info, baseField, materialField, discountField, sacBox, gstBox, notesField, livePreview);
        add(form);

        Button cancelBtn = UiFactory.createOutlineButton("Cancel");
        cancelBtn.addClickListener(e -> close());

        Button sendBtn = UiFactory.createPrimaryButton("Issue & Send GST e-Invoice");
        sendBtn.addClickListener(e -> {
            try {
                GstInvoice sent = invoiceService.generateAndSendInvoice(
                        providerUserId,
                        booking.getId(),
                        baseField.getValue(),
                        materialField.getValue(),
                        discountField.getValue(),
                        gstBox.getValue(),
                        sacBox.getValue(),
                        notesField.getValue());
                UiFactory.notifySuccess("GST e-Invoice " + sent.getInvoiceNumber() + " sent to customer!");
                close();
                if (onSentCallback != null) {
                    onSentCallback.run();
                }
                new GstInvoiceDialog(sent, false, null, invoiceService, onSentCallback).open();
            } catch (HomexaException ex) {
                UiFactory.notifyError(ex.getMessage());
            }
        });

        getFooter().add(new HorizontalLayout(cancelBtn, sendBtn));
    }
}
