package com.homexa.ui.components;

import com.homexa.enums.AvailabilityStatus;
import com.homexa.enums.BookingStatus;
import com.homexa.enums.MilestoneStatus;
import com.homexa.enums.ProjectStatus;
import com.homexa.enums.QuotationStatus;
import com.homexa.util.FormatUtils;
import com.homexa.util.ThemePalette;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.shared.Registration;
import java.util.Locale;

/**
 * Reusable UI component builders ensuring consistent corporate styling via Vaadin Java APIs.
 */
public final class UiFactory {

    private UiFactory() {
    }

    public static Div createSectionContainer() {
        Div wrapper = new Div();
        wrapper.setWidthFull();
        wrapper.getStyle()
                .set("max-width", "1240px")
                .set("margin", "0 auto")
                .set("padding", "0 24px")
                .set("box-sizing", "border-box");
        return wrapper;
    }

    public static VerticalLayout createCard() {
        VerticalLayout card = new VerticalLayout();
        card.setPadding(true);
        card.setSpacing(true);
        card.getStyle()
                .set("background", ThemePalette.WHITE)
                .set("border", "1px solid " + ThemePalette.BORDER)
                .set("border-radius", "12px")
                .set("box-shadow", "0 1px 3px rgba(15, 23, 42, 0.06)")
                .set("box-sizing", "border-box");
        return card;
    }

    public static VerticalLayout createSectionHeader(String eyebrow, String title, String subtitle) {
        VerticalLayout header = new VerticalLayout();
        header.setPadding(false);
        header.setSpacing(false);
        header.getStyle().set("gap", "6px").set("margin-bottom", "20px");

        if (eyebrow != null && !eyebrow.isBlank()) {
            Span tag = new Span(eyebrow.toUpperCase(Locale.ROOT));
            tag.getStyle()
                    .set("font-size", "12px")
                    .set("font-weight", "700")
                    .set("letter-spacing", "0.08em")
                    .set("color", ThemePalette.ROYAL_BLUE);
            header.add(tag);
        }

        H2 h2 = new H2(title);
        h2.getStyle()
                .set("margin", "0")
                .set("color", ThemePalette.NAVY)
                .set("font-size", "clamp(22px, 3vw, 30px)")
                .set("font-weight", "700")
                .set("line-height", "1.2");
        header.add(h2);

        if (subtitle != null && !subtitle.isBlank()) {
            Paragraph p = new Paragraph(subtitle);
            p.getStyle()
                    .set("margin", "0")
                    .set("color", ThemePalette.TEXT_SECONDARY)
                    .set("font-size", "15px")
                    .set("max-width", "680px");
            header.add(p);
        }
        return header;
    }

    public static Div createKpiCard(String label, String value, String hint, VaadinIcon iconType, String accentColor) {
        Div card = new Div();
        card.getStyle()
                .set("background", ThemePalette.WHITE)
                .set("border", "1px solid " + ThemePalette.BORDER)
                .set("border-radius", "12px")
                .set("padding", "18px 20px")
                .set("box-shadow", "0 1px 3px rgba(15, 23, 42, 0.05)")
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("gap", "8px")
                .set("box-sizing", "border-box");

        HorizontalLayout top = new HorizontalLayout();
        top.setWidthFull();
        top.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        top.setAlignItems(FlexComponent.Alignment.CENTER);

        Span lbl = new Span(label);
        lbl.getStyle()
                .set("font-size", "13px")
                .set("font-weight", "600")
                .set("color", ThemePalette.TEXT_SECONDARY);

        Div iconBox = new Div();
        iconBox.getStyle()
                .set("width", "36px")
                .set("height", "36px")
                .set("border-radius", "8px")
                .set("background", ThemePalette.BG_SECONDARY)
                .set("display", "flex")
                .set("align-items", "center")
                .set("justify-content", "center");
        Icon icon = iconType.create();
        icon.setSize("18px");
        icon.getStyle().set("color", accentColor);
        iconBox.add(icon);

        top.add(lbl, iconBox);

        Span val = new Span(value);
        val.getStyle()
                .set("font-size", "24px")
                .set("font-weight", "700")
                .set("color", ThemePalette.NAVY);

        card.add(top, val);

        if (hint != null && !hint.isBlank()) {
            Span h = new Span(hint);
            h.getStyle().set("font-size", "12px").set("color", ThemePalette.TEXT_SECONDARY);
            card.add(h);
        }
        return card;
    }

    public static Span createBadge(String text, String bgHex, String fgHex) {
        Span badge = new Span(text);
        badge.getStyle()
                .set("display", "inline-flex")
                .set("align-items", "center")
                .set("padding", "3px 10px")
                .set("border-radius", "999px")
                .set("font-size", "12px")
                .set("font-weight", "600")
                .set("background", bgHex)
                .set("color", fgHex)
                .set("white-space", "nowrap");
        return badge;
    }

    public static Span createBookingStatusBadge(BookingStatus status) {
        return switch (status) {
            case PENDING -> createBadge(status.getDisplayName(), "#FEF3C7", "#92400E");
            case CONFIRMED -> createBadge(status.getDisplayName(), "#DBEAFE", "#1E40AF");
            case IN_PROGRESS -> createBadge(status.getDisplayName(), "#E0E7FF", "#3730A3");
            case COMPLETED -> createBadge(status.getDisplayName(), "#DCFCE7", "#166534");
            case REJECTED, CANCELLED -> createBadge(status.getDisplayName(), "#FEE2E2", "#991B1B");
        };
    }

    public static Span createMilestoneStatusBadge(MilestoneStatus status) {
        return switch (status) {
            case PENDING -> createBadge(status.getDisplayName(), "#F1F5F9", "#475569");
            case IN_PROGRESS -> createBadge(status.getDisplayName(), "#DBEAFE", "#1E40AF");
            case COMPLETED -> createBadge(status.getDisplayName(), "#DCFCE7", "#166534");
        };
    }

    public static Span createProjectStatusBadge(ProjectStatus status) {
        return switch (status) {
            case PLANNING -> createBadge(status.getDisplayName(), "#FEF3C7", "#92400E");
            case IN_PROGRESS -> createBadge(status.getDisplayName(), "#DBEAFE", "#1E40AF");
            case ON_HOLD -> createBadge(status.getDisplayName(), "#FEE2E2", "#991B1B");
            case COMPLETED -> createBadge(status.getDisplayName(), "#DCFCE7", "#166534");
        };
    }

    public static Span createQuotationStatusBadge(QuotationStatus status) {
        return switch (status) {
            case SUBMITTED -> createBadge(status.getDisplayName(), "#DBEAFE", "#1E40AF");
            case ACCEPTED -> createBadge(status.getDisplayName(), "#DCFCE7", "#166534");
            case REJECTED -> createBadge(status.getDisplayName(), "#FEE2E2", "#991B1B");
        };
    }

    public static Span createAvailabilityBadge(AvailabilityStatus status) {
        return switch (status) {
            case AVAILABLE -> createBadge(status.getDisplayName(), "#DCFCE7", "#166534");
            case BUSY -> createBadge(status.getDisplayName(), "#FEF3C7", "#92400E");
            case ON_LEAVE -> createBadge(status.getDisplayName(), "#F1F5F9", "#475569");
        };
    }

    public static Button createPrimaryButton(String text) {
        Button btn = new Button(text);
        btn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btn.getStyle()
                .set("background", ThemePalette.ROYAL_BLUE)
                .set("color", ThemePalette.WHITE)
                .set("border-radius", "8px")
                .set("font-weight", "600")
                .set("cursor", "pointer");
        return btn;
    }

    public static Button createAccentButton(String text) {
        Button btn = new Button(text);
        btn.getStyle()
                .set("background", ThemePalette.AMBER)
                .set("color", ThemePalette.NAVY)
                .set("border-radius", "8px")
                .set("font-weight", "700")
                .set("cursor", "pointer");
        return btn;
    }

    public static Button createOutlineButton(String text) {
        Button btn = new Button(text);
        btn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        btn.getStyle()
                .set("border", "1px solid " + ThemePalette.BORDER)
                .set("background", ThemePalette.WHITE)
                .set("color", ThemePalette.NAVY)
                .set("border-radius", "8px")
                .set("font-weight", "600")
                .set("cursor", "pointer");
        return btn;
    }

    public static Div createBrandLogo(boolean lightOnDark) {
        Div logoWrap = new Div();
        logoWrap.getStyle()
                .set("display", "inline-flex")
                .set("align-items", "center")
                .set("gap", "10px")
                .set("cursor", "pointer");

        String markSvg = """
                <svg xmlns='http://www.w3.org/2000/svg' width='34' height='34' viewBox='0 0 36 36'>
                  <rect width='36' height='36' rx='8' fill='%s'/>
                  <path d='M8 26V15L18 8L28 15V26H21V19H15V26H8Z' fill='#FFFFFF'/>
                  <rect x='16' y='21' width='4' height='5' fill='%s'/>
                </svg>
                """.formatted(ThemePalette.ROYAL_BLUE, ThemePalette.AMBER);

        Div svgBox = createSvgContainer(markSvg);
        svgBox.getStyle().set("display", "flex").set("align-items", "center");

        Span wordmark = new Span("Homexa");
        wordmark.getStyle()
                .set("font-size", "20px")
                .set("font-weight", "800")
                .set("letter-spacing", "-0.02em")
                .set("color", lightOnDark ? ThemePalette.WHITE : ThemePalette.NAVY);

        logoWrap.add(svgBox, wordmark);
        return logoWrap;
    }

    public static Div createAvatarCircle(String fullName, int sizePx) {
        Div circle = new Div(new Span(FormatUtils.initials(fullName)));
        circle.getStyle()
                .set("width", sizePx + "px")
                .set("height", sizePx + "px")
                .set("min-width", sizePx + "px")
                .set("border-radius", "50%")
                .set("background", ThemePalette.DARK_BLUE)
                .set("color", ThemePalette.WHITE)
                .set("display", "flex")
                .set("align-items", "center")
                .set("justify-content", "center")
                .set("font-weight", "700")
                .set("font-size", Math.max(13, sizePx / 3) + "px");
        return circle;
    }

    public static Div createSvgContainer(String svgMarkup) {
        Div div = new Div();
        div.getElement().setProperty("innerHTML", svgMarkup);
        return div;
    }

    public static Icon resolveCategoryIcon(String iconName) {
        if (iconName == null) {
            return VaadinIcon.TOOLS.create();
        }
        return switch (iconName.toUpperCase(Locale.ROOT)) {
            case "WRENCH" -> VaadinIcon.WRENCH.create();
            case "BOLT" -> VaadinIcon.BOLT.create();
            case "HAMMER" -> VaadinIcon.TOOLS.create();
            case "PAINT_ROLLER" -> VaadinIcon.PAINT_ROLL.create();
            case "BROOM" -> VaadinIcon.MAGIC.create();
            case "COG" -> VaadinIcon.COG.create();
            case "PALETTE" -> VaadinIcon.PALETTE.create();
            case "RULER_PENCIL" -> VaadinIcon.PENCIL.create();
            case "HOME" -> VaadinIcon.HOME.create();
            case "BUILDING" -> VaadinIcon.BUILDING.create();
            case "GRID_SMALL" -> VaadinIcon.GRID_SMALL.create();
            case "TREE" -> VaadinIcon.TREE_TABLE.create();
            default -> VaadinIcon.TOOLS.create();
        };
    }

    public static Div createEmptyState(String title, String message, Component action) {
        Div box = new Div();
        box.getStyle()
                .set("background", ThemePalette.BG_SECONDARY)
                .set("border", "1px dashed " + ThemePalette.BORDER)
                .set("border-radius", "12px")
                .set("padding", "32px 24px")
                .set("text-align", "center")
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("align-items", "center")
                .set("gap", "10px");

        Icon icon = VaadinIcon.INFO_CIRCLE_O.create();
        icon.setSize("28px");
        icon.getStyle().set("color", ThemePalette.TEXT_SECONDARY);

        Span t = new Span(title);
        t.getStyle().set("font-weight", "700").set("color", ThemePalette.NAVY).set("font-size", "16px");

        Span m = new Span(message);
        m.getStyle().set("color", ThemePalette.TEXT_SECONDARY).set("font-size", "14px").set("max-width", "460px");

        box.add(icon, t, m);
        if (action != null) {
            box.add(action);
        }
        return box;
    }

    public static void notifySuccess(String message) {
        Notification notification = Notification.show(message, 4000, Notification.Position.TOP_END);
        notification.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    public static void notifyError(String message) {
        Notification notification = Notification.show(message, 5000, Notification.Position.TOP_END);
        notification.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }

    public static LiveClockBadge createLiveClockBadge(String prefix) {
        return new LiveClockBadge(prefix);
    }

    /**
     * Self-updating real-time date and clock badge synchronized with the server's local clock.
     */
    public static final class LiveClockBadge extends HorizontalLayout {
        private final String prefix;
        private final Span timeLabel = new Span();
        private Registration pollRegistration;

        public LiveClockBadge(String prefix) {
            this.prefix = prefix == null ? "" : prefix;
            setAlignItems(FlexComponent.Alignment.CENTER);
            setSpacing(false);
            getStyle()
                    .set("gap", "6px")
                    .set("padding", "5px 11px")
                    .set("border-radius", "999px")
                    .set("background", ThemePalette.BG_SECONDARY)
                    .set("border", "1px solid " + ThemePalette.BORDER)
                    .set("white-space", "nowrap");

            Icon clockIcon = VaadinIcon.CLOCK.create();
            clockIcon.setSize("13px");
            clockIcon.getStyle().set("color", ThemePalette.ROYAL_BLUE);

            timeLabel.getStyle()
                    .set("font-size", "12px")
                    .set("font-weight", "600")
                    .set("font-variant-numeric", "tabular-nums")
                    .set("color", ThemePalette.NAVY);
            refresh();
            add(clockIcon, timeLabel);
        }

        private void refresh() {
            String next = prefix + FormatUtils.formatLiveClock();
            if (!next.equals(timeLabel.getText())) {
                timeLabel.setText(next);
            }
        }

        @Override
        protected void onAttach(AttachEvent attachEvent) {
            super.onAttach(attachEvent);
            UI ui = attachEvent.getUI();
            if (ui.getPollInterval() <= 0 || ui.getPollInterval() > 1000) {
                ui.setPollInterval(1000);
            }
            refresh();
            pollRegistration = ui.addPollListener(e -> refresh());
        }

        @Override
        protected void onDetach(DetachEvent detachEvent) {
            if (pollRegistration != null) {
                pollRegistration.remove();
                pollRegistration = null;
            }
            super.onDetach(detachEvent);
        }
    }
}
