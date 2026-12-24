package com.homexa.service;

import com.homexa.entity.Booking;
import com.homexa.entity.GstInvoice;
import com.homexa.entity.ProviderProfile;
import com.homexa.enums.BookingStatus;
import com.homexa.enums.InvoiceStatus;
import com.homexa.enums.NotificationType;
import com.homexa.exception.DuplicateResourceException;
import com.homexa.exception.InvalidStateTransitionException;
import com.homexa.exception.ResourceNotFoundException;
import com.homexa.exception.UnauthorizedActionException;
import com.homexa.repository.BookingRepository;
import com.homexa.repository.GstInvoiceRepository;
import com.homexa.util.FormatUtils;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Generates, stores, and settles Indian GST Electronic Invoices (e-Invoices) for completed work.
 */
@Service
public class InvoiceService {

    private final GstInvoiceRepository invoiceRepository;
    private final BookingRepository bookingRepository;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;

    public InvoiceService(
            GstInvoiceRepository invoiceRepository,
            BookingRepository bookingRepository,
            NotificationService notificationService,
            ActivityLogService activityLogService) {
        this.invoiceRepository = invoiceRepository;
        this.bookingRepository = bookingRepository;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
    }

    @Transactional
    public GstInvoice generateAndSendInvoice(
            Long providerUserId,
            Long bookingId,
            BigDecimal baseAmount,
            BigDecimal materialCharges,
            BigDecimal discountAmount,
            BigDecimal totalGstRatePercent,
            String sacCode,
            String notes) {
        Booking booking = bookingRepository.findByIdWithDetails(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));

        ProviderProfile provider = booking.getProvider();
        if (!provider.getUser().getId().equals(providerUserId)) {
            throw new UnauthorizedActionException("Only the assigned service provider can issue a GST invoice.");
        }
        if (booking.getStatus() != BookingStatus.COMPLETED) {
            throw new InvalidStateTransitionException("GST invoice can only be issued after the booking is marked Completed.");
        }
        if (invoiceRepository.existsByBookingId(bookingId)) {
            throw new DuplicateResourceException("A GST invoice has already been issued for booking " + booking.getBookingReference());
        }

        BigDecimal safeBase = nonNegative(baseAmount, "Service charge");
        BigDecimal safeMaterial = nonNegative(materialCharges == null ? BigDecimal.ZERO : materialCharges, "Material charges");
        BigDecimal safeDiscount = nonNegative(discountAmount == null ? BigDecimal.ZERO : discountAmount, "Discount");
        BigDecimal taxableValue = safeBase.add(safeMaterial).subtract(safeDiscount).setScale(2, RoundingMode.HALF_UP);
        if (taxableValue.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidStateTransitionException("Taxable value must be greater than ₹0.");
        }

        BigDecimal gstRate = totalGstRatePercent != null ? totalGstRatePercent : new BigDecimal("18.00");
        BigDecimal halfRate = gstRate.divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP);
        BigDecimal cgstAmount = taxableValue.multiply(halfRate).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal sgstAmount = taxableValue.multiply(halfRate).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal totalGst = cgstAmount.add(sgstAmount).setScale(2, RoundingMode.HALF_UP);
        BigDecimal grandTotal = taxableValue.add(totalGst).setScale(2, RoundingMode.HALF_UP);

        LocalDateTime now = LocalDateTime.now();
        String invoiceNo = FormatUtils.generateReference("HX-INV-" + now.getYear());
        String gstin = buildProviderGstin(provider);
        String irn = sha256Hex(invoiceNo + "|" + gstin + "|" + now);
        String ackNo = String.format("11%013d", Math.abs((invoiceNo + now).hashCode()) % 1_000_000_000_000L);

        GstInvoice invoice = new GstInvoice();
        invoice.setInvoiceNumber(invoiceNo);
        invoice.setIrn(irn);
        invoice.setAckNumber(ackNo);
        invoice.setAckDate(now);
        invoice.setBooking(booking);
        invoice.setCustomer(booking.getCustomer());
        invoice.setProvider(provider);
        invoice.setServiceTitle(booking.getService().getTitle());
        invoice.setSacCode(sacCode == null || sacCode.isBlank() ? suggestSacCode(booking.getService().getCategory().getName()) : sacCode.trim());
        invoice.setProviderGstin(gstin);
        invoice.setPlaceOfSupply(resolvePlaceOfSupply(booking.getCity()));
        invoice.setBaseAmount(safeBase.setScale(2, RoundingMode.HALF_UP));
        invoice.setMaterialCharges(safeMaterial.setScale(2, RoundingMode.HALF_UP));
        invoice.setDiscountAmount(safeDiscount.setScale(2, RoundingMode.HALF_UP));
        invoice.setTaxableValue(taxableValue);
        invoice.setCgstRate(halfRate);
        invoice.setCgstAmount(cgstAmount);
        invoice.setSgstRate(halfRate);
        invoice.setSgstAmount(sgstAmount);
        invoice.setTotalGstAmount(totalGst);
        invoice.setGrandTotal(grandTotal);
        invoice.setAmountInWords(FormatUtils.toIndianRupeesWords(grandTotal));
        invoice.setInvoiceDate(now);
        invoice.setDueDate(LocalDate.now().plusDays(7));
        invoice.setStatus(InvoiceStatus.SENT);
        invoice.setNotes(notes != null ? notes.trim() : "");

        GstInvoice saved = invoiceRepository.save(invoice);

        notificationService.notifyUser(
                booking.getCustomer().getUser(),
                "GST e-Invoice Received (" + saved.getInvoiceNumber() + ")",
                provider.getBusinessName() + " sent Indian GST Tax Invoice " + saved.getInvoiceNumber()
                        + " for " + FormatUtils.formatInr(saved.getGrandTotal())
                        + " (incl. CGST + SGST " + FormatUtils.formatInr(saved.getTotalGstAmount()) + ").",
                NotificationType.BOOKING,
                "customer/dashboard");

        activityLogService.record(
                provider.getUser(),
                "INVOICE_SENT",
                saved.getInvoiceNumber(),
                "Issued GST e-Invoice " + saved.getInvoiceNumber() + " to "
                        + booking.getCustomer().getUser().getFullName() + " for booking "
                        + booking.getBookingReference() + " — Total " + FormatUtils.formatInr(saved.getGrandTotal()));

        return saved;
    }

    @Transactional
    public GstInvoice markInvoicePaid(Long customerUserId, Long invoiceId, String paymentMode) {
        GstInvoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new ResourceNotFoundException("GST Invoice not found."));

        if (!invoice.getCustomer().getUser().getId().equals(customerUserId)) {
            throw new UnauthorizedActionException("You can only pay your own GST invoices.");
        }
        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new InvalidStateTransitionException("This invoice is already marked as Paid.");
        }

        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setPaidAt(LocalDateTime.now());
        invoice.setPaymentMode(paymentMode == null || paymentMode.isBlank() ? "UPI Instant" : paymentMode.trim());
        GstInvoice saved = invoiceRepository.save(invoice);

        notificationService.notifyUser(
                saved.getProvider().getUser(),
                "GST Invoice Paid (" + saved.getInvoiceNumber() + ")",
                saved.getCustomer().getUser().getFullName() + " settled invoice "
                        + saved.getInvoiceNumber() + " (" + FormatUtils.formatInr(saved.getGrandTotal())
                        + ") via " + saved.getPaymentMode() + ".",
                NotificationType.BOOKING,
                "provider/dashboard");

        activityLogService.record(
                saved.getCustomer().getUser(),
                "INVOICE_PAID",
                saved.getInvoiceNumber(),
                "Paid GST e-Invoice " + saved.getInvoiceNumber() + " ("
                        + FormatUtils.formatInr(saved.getGrandTotal()) + ") to "
                        + saved.getProvider().getBusinessName() + " via " + saved.getPaymentMode());

        return saved;
    }

    @Transactional(readOnly = true)
    public Optional<GstInvoice> findByBookingId(Long bookingId) {
        return invoiceRepository.findByBookingId(bookingId);
    }

    @Transactional(readOnly = true)
    public List<GstInvoice> findCustomerInvoices(Long customerUserId) {
        return invoiceRepository.findByCustomerUserIdOrderByInvoiceDateDesc(customerUserId);
    }

    @Transactional(readOnly = true)
    public List<GstInvoice> findProviderInvoices(Long providerUserId) {
        return invoiceRepository.findByProviderUserIdOrderByInvoiceDateDesc(providerUserId);
    }

    @Transactional(readOnly = true)
    public List<GstInvoice> findAllInvoices() {
        return invoiceRepository.findAllWithDetailsOrderByInvoiceDateDesc();
    }

    public static String suggestSacCode(String categoryName) {
        if (categoryName == null) {
            return "9954";
        }
        String lower = categoryName.toLowerCase();
        if (lower.contains("architecture") || lower.contains("interior")) {
            return "9983";
        }
        if (lower.contains("repair") || lower.contains("clean") || lower.contains("plumb") || lower.contains("electric")) {
            return "9987";
        }
        return "9954";
    }

    private BigDecimal nonNegative(BigDecimal val, String label) {
        if (val == null || val.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidStateTransitionException(label + " cannot be negative.");
        }
        return val;
    }

    private String buildProviderGstin(ProviderProfile provider) {
        String stateCode = resolveStateCode(provider.getLocation());
        long idNum = provider.getId() != null ? provider.getId() : 1L;
        return stateCode + "AABCH" + String.format("%04d", idNum % 10000) + "F1Z5";
    }

    private String resolveStateCode(String city) {
        if (city == null) {
            return "29";
        }
        String c = city.toLowerCase();
        if (c.contains("chennai")) return "33";
        if (c.contains("hyderabad")) return "36";
        if (c.contains("mumbai") || c.contains("pune")) return "27";
        if (c.contains("delhi")) return "07";
        if (c.contains("kochi")) return "32";
        if (c.contains("ahmedabad")) return "24";
        return "29";
    }

    private String resolvePlaceOfSupply(String city) {
        String code = resolveStateCode(city);
        return switch (code) {
            case "33" -> "Tamil Nadu (33)";
            case "36" -> "Telangana (36)";
            case "27" -> "Maharashtra (27)";
            case "07" -> "Delhi (07)";
            case "32" -> "Kerala (32)";
            case "24" -> "Gujarat (24)";
            default -> "Karnataka (29)";
        };
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            return Integer.toHexString(input.hashCode()).repeat(8).substring(0, 64);
        }
    }
}
