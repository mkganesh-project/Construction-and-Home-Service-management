package com.homexa.ui.components;

import com.homexa.entity.GstInvoice;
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
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.shared.Registration;
import java.util.List;
import java.util.Locale;

/**
 * Interactive Indian payment checkout modal (UPI, Cards, NetBanking, Wallets) modeled after Razorpay
 * for settling Homexa GST invoices inside the application.
 */
public class PaymentGatewayDialog extends Dialog {

    private final GstInvoice invoice;
    private final Long customerUserId;
    private final InvoiceService invoiceService;
    private final Runnable onPaymentComplete;

    private final VerticalLayout bodyContainer = new VerticalLayout();
    private final Div methodContent = new Div();
    private Tabs methodTabs;

    // Method state
    private String selectedUpiApp = "Google Pay";
    private TextField upiIdField;
    private boolean upiVerified = false;
    private TextField cardNumberField;
    private TextField cardHolderField;
    private TextField cardExpiryField;
    private PasswordField cardCvvField;
    private ComboBox<String> bankBox;
    private ComboBox<String> walletBox;

    public PaymentGatewayDialog(
            GstInvoice invoice,
            Long customerUserId,
            InvoiceService invoiceService,
            Runnable onPaymentComplete) {
        this.invoice = invoice;
        this.customerUserId = customerUserId;
        this.invoiceService = invoiceService;
        this.onPaymentComplete = onPaymentComplete;

        setWidth("min(540px, 96vw)");
        setCloseOnOutsideClick(false);

        bodyContainer.setPadding(false);
        bodyContainer.setSpacing(false);
        bodyContainer.getStyle().set("gap", "14px");

        renderCheckoutView();
        add(bodyContainer);
    }

    private void renderCheckoutView() {
        bodyContainer.removeAll();
        getFooter().removeAll();

        // Merchant Header Banner
        HorizontalLayout header = new HorizontalLayout();
        header.setWidthFull();
        header.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        header.setAlignItems(FlexComponent.Alignment.CENTER);
        header.getStyle()
                .set("background", ThemePalette.NAVY)
                .set("color", ThemePalette.WHITE)
                .set("padding", "16px 18px")
                .set("border-radius", "10px")
                .set("flex-wrap", "wrap")
                .set("gap", "10px");

        VerticalLayout merchantInfo = new VerticalLayout();
        merchantInfo.setPadding(false);
        merchantInfo.setSpacing(false);
        Span badge = new Span("HOMEXA SECURE CHECKOUT • TRUSTED PAY");
        badge.getStyle().set("font-size", "10px").set("font-weight", "700").set("color", "#93C5FD").set("letter-spacing", "0.06em");
        H3 merchantName = new H3(invoice.getProvider().getBusinessName());
        merchantName.getStyle().set("margin", "2px 0").set("color", ThemePalette.WHITE).set("font-size", "17px");
        Span invRef = new Span("Invoice: " + invoice.getInvoiceNumber() + " • " + invoice.getServiceTitle());
        invRef.getStyle().set("font-size", "12px").set("color", "#CBD5E1");
        merchantInfo.add(badge, merchantName, invRef);

        VerticalLayout amountCol = new VerticalLayout();
        amountCol.setPadding(false);
        amountCol.setSpacing(false);
        amountCol.setAlignItems(FlexComponent.Alignment.END);
        Span payLbl = new Span("Total Payable");
        payLbl.getStyle().set("font-size", "11px").set("color", "#CBD5E1");
        Span amountSpan = new Span(FormatUtils.formatInr(invoice.getGrandTotal()));
        amountSpan.getStyle().set("font-size", "22px").set("font-weight", "800").set("color", ThemePalette.AMBER);
        amountCol.add(payLbl, amountSpan);

        header.add(merchantInfo, amountCol);

        // Payment Method Tabs
        methodTabs = new Tabs(
                new Tab("UPI / QR"),
                new Tab("Card"),
                new Tab("NetBanking"),
                new Tab("Wallets"));
        methodTabs.setWidthFull();
        methodTabs.getStyle()
                .set("background", ThemePalette.BG_SECONDARY)
                .set("border-radius", "8px")
                .set("border", "1px solid " + ThemePalette.BORDER);

        methodContent.setWidthFull();
        methodContent.getStyle()
                .set("border", "1px solid " + ThemePalette.BORDER)
                .set("border-radius", "10px")
                .set("padding", "14px")
                .set("background", ThemePalette.WHITE)
                .set("box-sizing", "border-box");

        methodTabs.addSelectedChangeListener(e -> renderSelectedMethod());
        renderSelectedMethod();

        Span securityNote = new Span("256-bit Encrypted Checkout • Instant e-Invoice Settlement & Receipt");
        securityNote.getStyle().set("font-size", "12px").set("color", ThemePalette.TEXT_SECONDARY).set("text-align", "center");

        bodyContainer.add(header, methodTabs, methodContent, securityNote);

        Button cancelBtn = UiFactory.createOutlineButton("Cancel");
        cancelBtn.addClickListener(e -> close());

        Button payBtn = UiFactory.createPrimaryButton("Pay " + FormatUtils.formatInr(invoice.getGrandTotal()) + " Securely");
        payBtn.setIcon(VaadinIcon.LOCK.create());
        payBtn.getStyle().set("background", ThemePalette.SUCCESS);
        payBtn.addClickListener(e -> processPayment());

        getFooter().add(new HorizontalLayout(cancelBtn, payBtn));
    }

    private void renderSelectedMethod() {
        methodContent.removeAll();
        switch (methodTabs.getSelectedIndex()) {
            case 0 -> methodContent.add(buildUpiPanel());
            case 1 -> methodContent.add(buildCardPanel());
            case 2 -> methodContent.add(buildNetBankingPanel());
            case 3 -> methodContent.add(buildWalletPanel());
            default -> methodContent.add(buildUpiPanel());
        }
    }

    private VerticalLayout buildUpiPanel() {
        VerticalLayout panel = new VerticalLayout();
        panel.setPadding(false);
        panel.setSpacing(true);

        Span qrTitle = new Span("Scan QR with any Indian UPI App");
        qrTitle.getStyle().set("font-weight", "700").set("color", ThemePalette.NAVY).set("font-size", "13px");

        HorizontalLayout qrRow = new HorizontalLayout();
        qrRow.setWidthFull();
        qrRow.setAlignItems(FlexComponent.Alignment.CENTER);
        qrRow.getStyle().set("gap", "14px").set("flex-wrap", "wrap");

        String upiUri = "upi://pay?pa=homexa@icici&pn=" + invoice.getProvider().getBusinessName()
                + "&am=" + invoice.getGrandTotal() + "&tr=" + invoice.getInvoiceNumber();
        Html qrSvg = new Html(SvgChartUtils.buildQrCodeSvg(upiUri));

        VerticalLayout appsCol = new VerticalLayout();
        appsCol.setPadding(false);
        appsCol.setSpacing(false);
        appsCol.getStyle().set("gap", "8px");

        Span chooseApp = new Span("Quick Select UPI App:");
        chooseApp.getStyle().set("font-size", "12px").set("font-weight", "600").set("color", ThemePalette.TEXT_SECONDARY);

        HorizontalLayout appBtns = new HorizontalLayout();
        appBtns.getStyle().set("flex-wrap", "wrap").set("gap", "6px");
        for (String app : List.of("Google Pay", "PhonePe", "Paytm", "BHIM")) {
            Button b = app.equals(selectedUpiApp)
                    ? UiFactory.createPrimaryButton(app)
                    : UiFactory.createOutlineButton(app);
            b.getStyle().set("font-size", "12px").set("padding", "4px 10px");
            b.addClickListener(e -> {
                selectedUpiApp = app;
                renderSelectedMethod();
            });
            appBtns.add(b);
        }
        Span activeAppNote = new Span("Selected: " + selectedUpiApp + " • Instant Zero-Fee UPI");
        activeAppNote.getStyle().set("font-size", "12px").set("color", ThemePalette.SUCCESS).set("font-weight", "600");
        appsCol.add(chooseApp, appBtns, activeAppNote);

        qrRow.add(qrSvg, appsCol);

        upiIdField = new TextField("Or Enter Your UPI ID (Optional if scanning QR)");
        upiIdField.setWidthFull();
        upiIdField.setPlaceholder("e.g., aarav@okicici or 9845011101@ybl");

        Span verifyStatus = new Span();
        verifyStatus.getStyle().set("font-size", "12px").set("font-weight", "600");

        Button verifyBtn = UiFactory.createOutlineButton("Verify UPI ID");
        verifyBtn.addClickListener(e -> {
            String val = upiIdField.getValue() != null ? upiIdField.getValue().trim() : "";
            if (val.contains("@") && val.length() >= 5) {
                upiVerified = true;
                verifyStatus.setText("Verified: " + val + " (" + invoice.getCustomer().getUser().getFullName() + ")");
                verifyStatus.getStyle().set("color", ThemePalette.SUCCESS);
            } else {
                upiVerified = false;
                verifyStatus.setText("Enter a valid UPI ID containing '@' (e.g., name@okicici)");
                verifyStatus.getStyle().set("color", ThemePalette.ERROR);
            }
        });

        HorizontalLayout upiVerifyRow = new HorizontalLayout(verifyBtn, verifyStatus);
        upiVerifyRow.setAlignItems(FlexComponent.Alignment.CENTER);
        upiVerifyRow.getStyle().set("flex-wrap", "wrap").set("gap", "10px");

        panel.add(qrTitle, qrRow, upiIdField, upiVerifyRow);
        return panel;
    }

    private VerticalLayout buildCardPanel() {
        VerticalLayout panel = new VerticalLayout();
        panel.setPadding(false);
        panel.setSpacing(true);

        Span networkBadge = UiFactory.createBadge("VISA / Mastercard / RuPay Supported", "#EFF6FF", ThemePalette.DARK_BLUE);

        cardNumberField = new TextField("Card Number");
        cardNumberField.setWidthFull();
        cardNumberField.setPlaceholder("4532 8910 2234 5678");
        cardNumberField.setMaxLength(19);
        cardNumberField.addValueChangeListener(e -> {
            String digits = e.getValue() == null ? "" : e.getValue().replaceAll("\\s+", "");
            if (digits.startsWith("4")) {
                networkBadge.setText("Detected Network: VISA");
            } else if (digits.startsWith("5")) {
                networkBadge.setText("Detected Network: Mastercard");
            } else if (digits.startsWith("6")) {
                networkBadge.setText("Detected Network: RuPay");
            } else {
                networkBadge.setText("VISA / Mastercard / RuPay Supported");
            }
        });

        cardHolderField = new TextField("Name on Card");
        cardHolderField.setWidthFull();
        cardHolderField.setValue(invoice.getCustomer().getUser().getFullName());

        HorizontalLayout row = new HorizontalLayout();
        row.setWidthFull();
        cardExpiryField = new TextField("Expiry (MM/YY)");
        cardExpiryField.setPlaceholder("08/29");
        cardExpiryField.setMaxLength(5);
        cardExpiryField.setWidthFull();

        cardCvvField = new PasswordField("CVV");
        cardCvvField.setPlaceholder("123");
        cardCvvField.setMaxLength(4);
        cardCvvField.setWidthFull();
        row.add(cardExpiryField, cardCvvField);

        panel.add(networkBadge, cardNumberField, cardHolderField, row);
        return panel;
    }

    private VerticalLayout buildNetBankingPanel() {
        VerticalLayout panel = new VerticalLayout();
        panel.setPadding(false);
        panel.setSpacing(true);

        bankBox = new ComboBox<>("Select Your Bank");
        bankBox.setWidthFull();
        bankBox.setItems(List.of(
                "HDFC Bank",
                "ICICI Bank",
                "State Bank of India (SBI)",
                "Axis Bank",
                "Kotak Mahindra Bank",
                "Canara Bank"));
        bankBox.setValue("HDFC Bank");

        Span note = new Span("Instant NEFT/IMPS authorization with immediate Homexa confirmation.");
        note.getStyle().set("font-size", "12px").set("color", ThemePalette.TEXT_SECONDARY);
        panel.add(bankBox, note);
        return panel;
    }

    private VerticalLayout buildWalletPanel() {
        VerticalLayout panel = new VerticalLayout();
        panel.setPadding(false);
        panel.setSpacing(true);

        walletBox = new ComboBox<>("Select Digital Wallet");
        walletBox.setWidthFull();
        walletBox.setItems(List.of("Amazon Pay Balance", "PhonePe Wallet", "Paytm Wallet", "MobiKwik"));
        walletBox.setValue("Amazon Pay Balance");

        Span note = new Span("Instant wallet debit linked to your mobile number.");
        note.getStyle().set("font-size", "12px").set("color", ThemePalette.TEXT_SECONDARY);
        panel.add(walletBox, note);
        return panel;
    }

    private void processPayment() {
        String paymentModeLabel;
        switch (methodTabs.getSelectedIndex()) {
            case 0 -> {
                String upi = upiIdField != null && upiIdField.getValue() != null ? upiIdField.getValue().trim() : "";
                if (!upi.isEmpty() && !upi.contains("@")) {
                    UiFactory.notifyError("Please enter a valid UPI ID (e.g., name@okicici) or leave blank for QR.");
                    return;
                }
                paymentModeLabel = upi.isEmpty()
                        ? "UPI QR (" + selectedUpiApp + ")"
                        : "UPI (" + selectedUpiApp + " • " + upi + ")";
            }
            case 1 -> {
                String digits = cardNumberField != null && cardNumberField.getValue() != null
                        ? cardNumberField.getValue().replaceAll("[\\s-]+", "")
                        : "";
                String exp = cardExpiryField != null && cardExpiryField.getValue() != null ? cardExpiryField.getValue().trim() : "";
                String cvv = cardCvvField != null && cardCvvField.getValue() != null ? cardCvvField.getValue().trim() : "";
                if (digits.length() < 12 || !digits.chars().allMatch(Character::isDigit)) {
                    UiFactory.notifyError("Please enter a valid 16-digit card number.");
                    return;
                }
                if (exp.length() < 4 || cvv.length() < 3) {
                    UiFactory.notifyError("Please enter card expiry (MM/YY) and CVV.");
                    return;
                }
                String last4 = digits.substring(digits.length() - 4);
                paymentModeLabel = "Card (•••• " + last4 + ")";
            }
            case 2 -> {
                String bank = bankBox != null && bankBox.getValue() != null ? bankBox.getValue() : "HDFC Bank";
                paymentModeLabel = "NetBanking (" + bank + ")";
            }
            default -> {
                String wallet = walletBox != null && walletBox.getValue() != null ? walletBox.getValue() : "Wallet";
                paymentModeLabel = "Wallet (" + wallet + ")";
            }
        }

        final String finalMode = paymentModeLabel;
        renderProcessingView(finalMode);

        UI ui = UI.getCurrent();
        if (ui == null) {
            completePaymentInDb(finalMode);
            return;
        }

        long startedAt = System.currentTimeMillis();
        ui.setPollInterval(300);
        final Registration[] regHolder = new Registration[1];
        regHolder[0] = ui.addPollListener(ev -> {
            if (System.currentTimeMillis() - startedAt >= 1500) {
                if (regHolder[0] != null) {
                    regHolder[0].remove();
                }
                ui.setPollInterval(1000);
                completePaymentInDb(finalMode);
            }
        });
    }

    private void renderProcessingView(String paymentModeLabel) {
        bodyContainer.removeAll();
        getFooter().removeAll();

        VerticalLayout processing = new VerticalLayout();
        processing.setAlignItems(FlexComponent.Alignment.CENTER);
        processing.setPadding(true);
        processing.setSpacing(true);
        processing.getStyle()
                .set("background", "#F8FAFC")
                .set("border", "1px solid " + ThemePalette.BORDER)
                .set("border-radius", "12px")
                .set("padding", "28px 18px")
                .set("text-align", "center");

        Html coinSvg = new Html(SvgChartUtils.buildPaymentProcessingCoinSvg());

        H3 title = new H3("Processing Payment...");
        title.getStyle().set("margin", "4px 0 0 0").set("color", ThemePalette.NAVY);

        Span sub = new Span("Authorizing " + FormatUtils.formatInr(invoice.getGrandTotal())
                + " via " + paymentModeLabel + "...");
        sub.getStyle().set("font-size", "13px").set("color", ThemePalette.TEXT_SECONDARY);

        Span waitNote = new Span("Please do not close this window.");
        waitNote.getStyle().set("font-size", "12px").set("font-weight", "600").set("color", ThemePalette.ROYAL_BLUE);

        processing.add(coinSvg, title, sub, waitNote);
        bodyContainer.add(processing);
    }

    private void completePaymentInDb(String paymentModeLabel) {
        try {
            GstInvoice paidInvoice = invoiceService.markInvoicePaid(customerUserId, invoice.getId(), paymentModeLabel);
            UiFactory.notifySuccess("Payment successful! " + FormatUtils.formatInr(paidInvoice.getGrandTotal()) + " confirmed.");
            renderReceiptView(paidInvoice);
            if (onPaymentComplete != null) {
                onPaymentComplete.run();
            }
        } catch (HomexaException ex) {
            UiFactory.notifyError(ex.getMessage());
            renderCheckoutView();
        }
    }

    private void renderReceiptView(GstInvoice paidInvoice) {
        bodyContainer.removeAll();
        getFooter().removeAll();

        VerticalLayout receipt = new VerticalLayout();
        receipt.setAlignItems(FlexComponent.Alignment.CENTER);
        receipt.setPadding(true);
        receipt.setSpacing(true);
        receipt.getStyle()
                .set("background", "#F0FDF4")
                .set("border", "1px solid #86EFAC")
                .set("border-radius", "12px")
                .set("text-align", "center");

        Html successCheck = new Html(SvgChartUtils.buildPaymentSuccessSvg());

        H3 title = new H3("Payment Confirmed!");
        title.getStyle().set("margin", "0").set("color", "#166534");

        Span amt = new Span(FormatUtils.formatInr(paidInvoice.getGrandTotal()));
        amt.getStyle().set("font-size", "26px").set("font-weight", "800").set("color", ThemePalette.NAVY);

        String txnId = "pay_HX" + Integer.toHexString(
                (paidInvoice.getInvoiceNumber() + paidInvoice.getPaidAt()).hashCode()).toUpperCase(Locale.ROOT);

        VerticalLayout details = new VerticalLayout();
        details.setPadding(true);
        details.setSpacing(false);
        details.setWidthFull();
        details.getStyle()
                .set("background", ThemePalette.WHITE)
                .set("border", "1px solid " + ThemePalette.BORDER)
                .set("border-radius", "8px")
                .set("gap", "6px")
                .set("text-align", "left");
        details.add(
                receiptRow("Transaction ID", txnId),
                receiptRow("Invoice Number", paidInvoice.getInvoiceNumber()),
                receiptRow("Paid To", paidInvoice.getProvider().getBusinessName()),
                receiptRow("Payment Method", paidInvoice.getPaymentMode()),
                receiptRow("Paid On", FormatUtils.formatDateTimeWithSeconds(paidInvoice.getPaidAt())));

        receipt.add(successCheck, title, amt, details);
        bodyContainer.add(receipt);

        Button viewBillBtn = UiFactory.createOutlineButton("View Paid GST Invoice");
        viewBillBtn.addClickListener(e -> {
            close();
            new GstInvoiceDialog(paidInvoice, false, null, invoiceService, onPaymentComplete).open();
        });

        Button doneBtn = UiFactory.createPrimaryButton("Done");
        doneBtn.addClickListener(e -> close());
        getFooter().add(new HorizontalLayout(viewBillBtn, doneBtn));
    }

    private HorizontalLayout receiptRow(String label, String value) {
        HorizontalLayout row = new HorizontalLayout();
        row.setWidthFull();
        row.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        Span l = new Span(label);
        l.getStyle().set("font-size", "12px").set("color", ThemePalette.TEXT_SECONDARY);
        Span v = new Span(value);
        v.getStyle().set("font-size", "12px").set("font-weight", "700").set("color", ThemePalette.NAVY);
        row.add(l, v);
        return row;
    }
}
