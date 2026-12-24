package com.homexa.ui.components;

import com.homexa.dto.BookingRequestDto;
import com.homexa.entity.CustomerProfile;
import com.homexa.entity.Service;
import com.homexa.entity.User;
import com.homexa.enums.Role;
import com.homexa.exception.HomexaException;
import com.homexa.security.SecurityService;
import com.homexa.service.BookingService;
import com.homexa.service.UserService;
import com.homexa.util.FormatUtils;
import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Modal booking dialog used across service discovery and provider profile pages.
 */
public class BookingDialog extends Dialog {

    private static final List<String> TIME_SLOTS = List.of(
            "09:00 AM - 11:00 AM",
            "11:00 AM - 01:00 PM",
            "02:00 PM - 04:00 PM",
            "04:00 PM - 06:00 PM",
            "06:00 PM - 08:00 PM");

    public BookingDialog(
            Service service,
            SecurityService securityService,
            UserService userService,
            BookingService bookingService,
            Runnable onSuccessCallback) {

        setWidth("min(520px, 94vw)");
        setHeaderTitle("Book Service Appointment");

        if (!securityService.isLoggedIn()) {
            VerticalLayout prompt = new VerticalLayout();
            prompt.setPadding(false);
            prompt.add(new Span("Please sign in with a Customer account to schedule '" + service.getTitle() + "'."));
            Button loginBtn = UiFactory.createPrimaryButton("Go to Sign In");
            loginBtn.addClickListener(e -> {
                close();
                UI.getCurrent().navigate("login");
            });
            Button registerBtn = UiFactory.createOutlineButton("Register Customer Account");
            registerBtn.addClickListener(e -> {
                close();
                UI.getCurrent().navigate("register");
            });
            HorizontalLayout actions = new HorizontalLayout(loginBtn, registerBtn);
            prompt.add(actions);
            add(prompt);
            return;
        }

        User currentUser = securityService.requireCurrentUser();
        if (currentUser.getRole() != Role.CUSTOMER) {
            add(new Span("Only Customer accounts can book services. Please sign in as a customer."));
            Button closeBtn = UiFactory.createOutlineButton("Close");
            closeBtn.addClickListener(e -> close());
            getFooter().add(closeBtn);
            return;
        }

        CustomerProfile customerProfile = userService.getCustomerProfileByUserId(currentUser.getId());

        VerticalLayout layout = new VerticalLayout();
        layout.setPadding(false);
        layout.setSpacing(true);

        H3 title = new H3(service.getTitle());
        title.getStyle().set("margin", "0").set("color", ThemePalette.NAVY);

        Span meta = new Span(service.getProvider().getBusinessName() + " • "
                + FormatUtils.formatInr(service.getPrice()) + " " + service.getPriceUnit());
        meta.getStyle().set("color", ThemePalette.ROYAL_BLUE).set("font-weight", "600").set("font-size", "14px");

        UiFactory.LiveClockBadge liveClock = UiFactory.createLiveClockBadge("Current Date & Time: ");

        DatePicker datePicker = new DatePicker("Preferred Date");
        datePicker.setWidthFull();
        datePicker.setMin(LocalDate.now());
        datePicker.setValue(LocalDate.now());
        datePicker.setRequired(true);

        ComboBox<String> slotSelect = new ComboBox<>("Time Slot");
        slotSelect.setWidthFull();
        slotSelect.setAllowCustomValue(true);
        slotSelect.addCustomValueSetListener(ev -> {
            if (ev.getDetail() != null && !ev.getDetail().isBlank()) {
                slotSelect.setValue(ev.getDetail().trim());
            }
        });
        Runnable refreshSlots = () -> {
            List<String> options = new ArrayList<>();
            if (LocalDate.now().equals(datePicker.getValue())) {
                options.add("Immediate / Current Time (" + FormatUtils.formatTime(LocalTime.now()) + ")");
            }
            options.addAll(TIME_SLOTS);
            slotSelect.setItems(options);
            slotSelect.setValue(options.get(0));
        };
        refreshSlots.run();
        datePicker.addValueChangeListener(ev -> refreshSlots.run());
        slotSelect.setRequired(true);

        TextField addressField = new TextField("Service Address");
        addressField.setWidthFull();
        addressField.setValue(customerProfile.getAddress() != null ? customerProfile.getAddress() : "");
        addressField.setRequired(true);

        TextField cityField = new TextField("City");
        cityField.setWidthFull();
        cityField.setValue(customerProfile.getCity() != null ? customerProfile.getCity() : currentUser.getCity());
        cityField.setRequired(true);

        TextArea requirementsArea = new TextArea("Work Requirements / Notes");
        requirementsArea.setWidthFull();
        requirementsArea.setPlaceholder("Describe the issue, floor/apartment access, or materials needed...");

        layout.add(title, meta, liveClock, datePicker, slotSelect, addressField, cityField, requirementsArea);
        add(layout);

        Button cancelBtn = UiFactory.createOutlineButton("Cancel");
        cancelBtn.addClickListener(e -> close());

        Button confirmBtn = UiFactory.createPrimaryButton("Confirm Booking Request");
        confirmBtn.addClickListener(e -> {
            if (datePicker.isEmpty() || slotSelect.isEmpty() || addressField.isEmpty() || cityField.isEmpty()) {
                UiFactory.notifyError("Please fill all required booking details.");
                return;
            }
            try {
                BookingRequestDto dto = new BookingRequestDto();
                dto.setServiceId(service.getId());
                dto.setScheduledDate(datePicker.getValue());
                dto.setScheduledTimeSlot(slotSelect.getValue());
                dto.setServiceAddress(addressField.getValue());
                dto.setCity(cityField.getValue());
                dto.setRequirements(requirementsArea.getValue());

                var created = bookingService.createBooking(currentUser.getId(), dto);
                UiFactory.notifySuccess("Booking " + created.getBookingReference()
                        + " confirmed on " + FormatUtils.formatDateTimeWithSeconds(created.getCreatedAt())
                        + " for " + FormatUtils.formatDate(created.getScheduledDate())
                        + " (" + created.getScheduledTimeSlot() + ").");
                close();
                if (onSuccessCallback != null) {
                    onSuccessCallback.run();
                }
            } catch (HomexaException ex) {
                UiFactory.notifyError(ex.getMessage());
            }
        });

        HorizontalLayout footer = new HorizontalLayout(cancelBtn, confirmBtn);
        footer.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        getFooter().add(footer);
    }
}
