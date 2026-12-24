package com.homexa.config;

import com.homexa.entity.Booking;
import com.homexa.entity.ConstructionProject;
import com.homexa.entity.CustomerProfile;
import com.homexa.entity.Notification;
import com.homexa.entity.ProjectExpense;
import com.homexa.entity.ProjectMilestone;
import com.homexa.entity.ProviderProfile;
import com.homexa.entity.Quotation;
import com.homexa.entity.QuotationRequest;
import com.homexa.entity.Review;
import com.homexa.entity.Service;
import com.homexa.entity.ServiceCategory;
import com.homexa.entity.User;
import com.homexa.enums.AvailabilityStatus;
import com.homexa.enums.BookingStatus;
import com.homexa.enums.ConstructionType;
import com.homexa.enums.MilestoneStatus;
import com.homexa.enums.NotificationType;
import com.homexa.enums.ProjectStatus;
import com.homexa.enums.QuotationRequestStatus;
import com.homexa.enums.QuotationStatus;
import com.homexa.enums.Role;
import com.homexa.repository.BookingRepository;
import com.homexa.repository.ConstructionProjectRepository;
import com.homexa.repository.CustomerProfileRepository;
import com.homexa.repository.NotificationRepository;
import com.homexa.repository.ProjectExpenseRepository;
import com.homexa.repository.ProjectMilestoneRepository;
import com.homexa.repository.ProviderProfileRepository;
import com.homexa.repository.QuotationRepository;
import com.homexa.repository.QuotationRequestRepository;
import com.homexa.repository.ReviewRepository;
import com.homexa.repository.ServiceCategoryRepository;
import com.homexa.repository.ServiceRepository;
import com.homexa.repository.UserRepository;
import com.homexa.service.ActivityLogService;
import com.homexa.service.InvoiceService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds fictional demonstration data exclusively when the 'demo' Spring profile is active.
 */
@Component
@Profile("demo")
public class DemoDataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CustomerProfileRepository customerRepository;
    private final ProviderProfileRepository providerRepository;
    private final ServiceCategoryRepository categoryRepository;
    private final ServiceRepository serviceRepository;
    private final BookingRepository bookingRepository;
    private final QuotationRequestRepository quotationRequestRepository;
    private final QuotationRepository quotationRepository;
    private final ConstructionProjectRepository projectRepository;
    private final ProjectMilestoneRepository milestoneRepository;
    private final ProjectExpenseRepository expenseRepository;
    private final ReviewRepository reviewRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;
    private final InvoiceService invoiceService;
    private final ActivityLogService activityLogService;

    public DemoDataInitializer(
            UserRepository userRepository,
            CustomerProfileRepository customerRepository,
            ProviderProfileRepository providerRepository,
            ServiceCategoryRepository categoryRepository,
            ServiceRepository serviceRepository,
            BookingRepository bookingRepository,
            QuotationRequestRepository quotationRequestRepository,
            QuotationRepository quotationRepository,
            ConstructionProjectRepository projectRepository,
            ProjectMilestoneRepository milestoneRepository,
            ProjectExpenseRepository expenseRepository,
            ReviewRepository reviewRepository,
            NotificationRepository notificationRepository,
            PasswordEncoder passwordEncoder,
            InvoiceService invoiceService,
            ActivityLogService activityLogService) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.providerRepository = providerRepository;
        this.categoryRepository = categoryRepository;
        this.serviceRepository = serviceRepository;
        this.bookingRepository = bookingRepository;
        this.quotationRequestRepository = quotationRequestRepository;
        this.quotationRepository = quotationRepository;
        this.projectRepository = projectRepository;
        this.milestoneRepository = milestoneRepository;
        this.expenseRepository = expenseRepository;
        this.reviewRepository = reviewRepository;
        this.notificationRepository = notificationRepository;
        this.passwordEncoder = passwordEncoder;
        this.invoiceService = invoiceService;
        this.activityLogService = activityLogService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        List<ServiceCategory> categories = seedCategories();
        User admin = createUser("Neha Deshmukh (Demo Admin)", "admin@homexa.demo", "Admin@123", "9845000001", "Bengaluru", Role.ADMIN);

        CustomerProfile c1 = createCustomer("Aarav Sharma", "aarav.sharma@homexa.demo", "Customer@123", "9845011101", "Bengaluru", "42, 12th Main, Indiranagar", "560038");
        CustomerProfile c2 = createCustomer("Priya Nair", "priya.nair@homexa.demo", "Customer@123", "9845011102", "Hyderabad", "Plot 18, Jubilee Hills Road No. 10", "500033");
        CustomerProfile c3 = createCustomer("Rohan Kulkarni", "rohan.kulkarni@homexa.demo", "Customer@123", "9845011103", "Pune", "304, Koregaon Park Annexe", "411001");
        CustomerProfile c4 = createCustomer("Meera Iyer", "meera.iyer@homexa.demo", "Customer@123", "9845011104", "Chennai", "19, Boat Club Road, RA Puram", "600028");

        List<ProviderProfile> providers = seedProviders(categories);
        ProviderProfile leadContractor = providers.get(0); // vikram.patel@homexa.demo
        ProviderProfile altContractor = providers.get(7);

        seedBookingsAndReviews(List.of(c1, c2, c3, c4), providers);
        seedConstructionProjects(c1, c2, leadContractor, altContractor);
        seedSampleInvoicesAndActivity(c1, leadContractor);

        notificationRepository.save(new Notification(
                admin,
                "Demo Environment Ready",
                "Fictional sample data loaded: 12 categories, 34 providers (including Karnataka firms), sample bookings, GST e-Invoices, and construction projects.",
                NotificationType.SYSTEM,
                "admin/dashboard"));
    }

    private void seedSampleInvoicesAndActivity(CustomerProfile c1, ProviderProfile leadContractor) {
        bookingRepository.findByCustomerIdWithDetails(c1.getId()).stream()
                .filter(b -> b.getStatus() == BookingStatus.COMPLETED)
                .findFirst()
                .ifPresent(completedBooking -> invoiceService.generateAndSendInvoice(
                        completedBooking.getProvider().getUser().getId(),
                        completedBooking.getId(),
                        completedBooking.getQuotedPrice(),
                        new BigDecimal("450.00"),
                        BigDecimal.ZERO,
                        new BigDecimal("18.00"),
                        null,
                        "Includes pressure testing & 6-month service warranty"));

        activityLogService.record(
                c1.getUser(),
                "BOOKING_CREATED",
                "HX-BK-1002",
                "Scheduled Split AC servicing with CoolCare Appliance Experts");
        activityLogService.record(
                leadContractor.getUser(),
                "MILESTONE_UPDATED",
                "HX-PRJ-5001",
                "Updated 'Structural construction' milestone to Completed on Indiranagar Duplex Renovation");
    }

    private List<ServiceCategory> seedCategories() {
        List<ServiceCategory> list = List.of(
                new ServiceCategory("Plumbing", "plumbing", "Leak detection, pipe fittings, bathroom fixtures, water tank and pump installations.", "WRENCH", false),
                new ServiceCategory("Electrical services", "electrical-services", "MCB panel upgrades, wiring, inverter setup, lighting installation and safety audits.", "BOLT", false),
                new ServiceCategory("Carpentry", "carpentry", "Custom wardrobes, modular doors, kitchen woodwork, furniture repair and polish.", "HAMMER", false),
                new ServiceCategory("House painting", "house-painting", "Interior and exterior emulsions, waterproofing, texture finishes and wood coating.", "PAINT_ROLLER", false),
                new ServiceCategory("Home cleaning", "home-cleaning", "Deep home sanitization, kitchen degreasing, sofa shampooing and post-renovation cleanup.", "BROOM", false),
                new ServiceCategory("Appliance repair", "appliance-repair", "AC servicing, refrigerator, washing machine, geyser and chimney diagnostics.", "COG", false),
                new ServiceCategory("Interior designing", "interior-designing", "Space planning, 3D interior visualization, false ceilings and turnkey home styling.", "PALETTE", true),
                new ServiceCategory("Architecture and planning", "architecture-and-planning", "Floor plans, structural drawings, municipal sanction blueprints and 3D elevations.", "RULER_PENCIL", true),
                new ServiceCategory("Home renovation", "home-renovation", "Full home remodeling, kitchen & bath upgrades, structural alterations and extensions.", "HOME", true),
                new ServiceCategory("Civil construction", "civil-construction", "Turnkey independent house construction, RCC framing, masonry and waterproofing.", "BUILDING", true),
                new ServiceCategory("Flooring and tiling", "flooring-and-tiling", "Italian marble, vitrified tiles, wooden flooring, granite laying and epoxy grouting.", "GRID_SMALL", true),
                new ServiceCategory("Landscaping", "landscaping", "Terrace gardens, lawn turfing, outdoor pergolas, drip irrigation and stone pathways.", "TREE", false)
        );
        return categoryRepository.saveAll(list);
    }

    private List<ProviderProfile> seedProviders(List<ServiceCategory> cats) {
        record ProviderSeed(
                String name, String email, String phone, String city,
                String biz, String spec, int exp, int price, boolean construction, boolean approved,
                int catIdx1, String svcTitle1, int svcPrice1, String unit1,
                int catIdx2, String svcTitle2, int svcPrice2, String unit2,
                double rating, int reviews) {
        }

        List<ProviderSeed> seeds = List.of(
                new ProviderSeed("Vikram Patel", "vikram.patel@homexa.demo", "9880010001", "Bengaluru",
                        "Patel Infra & BuildTech", "Civil Construction & Plumbing Lead", 14, 750, true, true,
                        9, "Turnkey Independent Home Civil Works", 1850, "per sq.ft",
                        0, "Complete Bathroom Plumbing Overhaul", 2400, "per visit", 4.9, 28),
                new ProviderSeed("Rajesh Nair", "rajesh.nair@homexa.demo", "9880010002", "Bengaluru",
                        "HydroFlow Plumbing Works", "Master Plumbing & Leak Diagnostics", 11, 499, false, true,
                        0, "Concealed Pipe Leak & Pressure Testing", 699, "per visit",
                        0, "Overhead Tank & Booster Pump Setup", 1800, "per job", 4.8, 19),
                new ProviderSeed("Suresh Babu", "suresh.babu@homexa.demo", "9880010003", "Chennai",
                        "VoltCraft Electricals", "Residential Wiring & Panel Safety", 9, 450, false, true,
                        1, "3-Phase Distribution Board & MCB Upgrade", 1650, "per visit",
                        1, "Whole-Home Earthing & Inverter Wiring", 2200, "per job", 4.7, 22),
                new ProviderSeed("Imran Khan", "imran.khan@homexa.demo", "9880010004", "Hyderabad",
                        "Deccan Woodcraft Studio", "Custom Carpentry & Modular Kitchens", 12, 650, false, true,
                        2, "Modular Wardrobe & Hinge Alignment", 1400, "per visit",
                        2, "Teak Main Door Frame & Polish", 4500, "per job", 4.8, 17),
                new ProviderSeed("Ananya Verma", "ananya.verma@homexa.demo", "9880010005", "Pune",
                        "ChromaCoat Interiors", "Premium Painting & Waterproofing", 8, 550, false, true,
                        3, "Anti-Fungal Interior Repainting (1BHK)", 8900, "per package",
                        3, "Terrace Damp-Proof Waterproof Coating", 45, "per sq.ft", 4.6, 15),
                new ProviderSeed("Kavita Reddy", "kavita.reddy@homexa.demo", "9880010006", "Hyderabad",
                        "SparkleNest Hygiene", "Deep Sanitization & Move-In Cleaning", 7, 899, false, true,
                        4, "Full 3BHK Deep Home Cleaning", 3499, "per service",
                        4, "Kitchen Chimney & Degreasing Service", 1199, "per visit", 4.9, 31),
                new ProviderSeed("Manoj Tiwari", "manoj.tiwari@homexa.demo", "9880010007", "Delhi NCR",
                        "CoolCare Appliance Experts", "AC, Washer & RO Repair", 10, 399, false, true,
                        5, "Split AC Foam-Jet Servicing & Gas Check", 649, "per unit",
                        5, "Front-Load Washing Machine Diagnostics", 499, "per visit", 4.7, 24),
                new ProviderSeed("Siddharth Rao", "siddharth.rao@homexa.demo", "9880010008", "Bengaluru",
                        "VastuLine Architects & Builders", "Architecture & Turnkey Construction", 16, 1500, true, true,
                        7, "Residential Floor Plan & 3D Elevation", 35, "per sq.ft",
                        8, "Complete Kitchen & Living Renovation", 240000, "per project", 4.9, 26),
                new ProviderSeed("Nandini Menon", "nandini.menon@homexa.demo", "9880010009", "Kochi",
                        "Studio Terracotta Interiors", "Luxury Residential Interior Design", 11, 1200, true, true,
                        6, "Turnkey 2BHK Interior Design Package", 380000, "per project",
                        6, "False Ceiling & Cove Lighting Design", 115, "per sq.ft", 4.8, 21),
                new ProviderSeed("Deepak Joshi", "deepak.joshi@homexa.demo", "9880010010", "Pune",
                        "Sahyadri Civil Contractors", "RCC Framing & Structural Renovation", 15, 1400, true, true,
                        9, "G+1 Residential Civil Construction", 1790, "per sq.ft",
                        8, "Structural Wall Modification & Steel Beam", 48000, "per job", 4.7, 14),
                new ProviderSeed("Arjun Malhotra", "arjun.malhotra@homexa.demo", "9880010011", "Mumbai",
                        "MarbleCraft Tiling Co.", "Italian Marble & Vitrified Flooring", 13, 850, true, true,
                        10, "Italian Marble Mirror Polishing", 65, "per sq.ft",
                        10, "Bathroom Anti-Skid Tile Replacement", 14500, "per room", 4.8, 18),
                new ProviderSeed("Lakshmi Narayanan", "lakshmi.n@homexa.demo", "9880010012", "Chennai",
                        "GreenCourtyard Landscapes", "Terrace Gardens & Lawn Architecture", 9, 950, false, true,
                        11, "Balcony & Terrace Vertical Garden Setup", 18500, "per package",
                        11, "Automated Drip Irrigation & Lawn Turf", 140, "per sq.ft", 4.9, 12),
                new ProviderSeed("Farhan Shaikh", "farhan.shaikh@homexa.demo", "9880010013", "Mumbai",
                        "MetroPipe & Sanitary Tech", "Commercial & Home Plumbing", 8, 550, false, true,
                        0, "Concealed Cistern & Wall-Hung WC Install", 1950, "per unit",
                        0, "Solar Water Heater Plumbing Line", 3200, "per job", 4.5, 11),
                new ProviderSeed("Prakash Hegde", "prakash.hegde@homexa.demo", "9880010014", "Bengaluru",
                        "GridSafe Electrical Solutions", "Smart Home Automation & EV Charging", 10, 600, false, true,
                        1, "Home EV Charger Dedicated Line Setup", 4200, "per installation",
                        1, "Smart Switchboard Retrofit (6 Modules)", 1500, "per point", 4.8, 16),
                new ProviderSeed("Harish Gowda", "harish.gowda@homexa.demo", "9880010015", "Bengaluru",
                        "TimberEdge Joinery", "Bespoke Timber Doors & Pergolas", 14, 700, false, true,
                        2, "Solid Wood Study & Bookshelf Fabrication", 16500, "per unit",
                        2, "Sliding Wardrobe Track Replacement", 1800, "per visit", 4.6, 13),
                new ProviderSeed("Sneha Chatterjee", "sneha.c@homexa.demo", "9880010016", "Delhi NCR",
                        "AuraSpace Design Studio", "Contemporary Urban Interiors", 9, 1100, true, true,
                        6, "Modular Kitchen Ergonomic Redesign", 145000, "per project",
                        7, "Vastu-Compliant Residence Space Plan", 28, "per sq.ft", 4.8, 14),
                new ProviderSeed("Ramesh Choudhary", "ramesh.c@homexa.demo", "9880010017", "Ahmedabad",
                        "Sabarmati BuildCorp", "Turnkey Villa & Civil Execution", 18, 1600, true, true,
                        9, "Duplex Bungalow Civil & Plastering", 1720, "per sq.ft",
                        10, "Granite Staircase & Terrace Kota Laying", 95, "per sq.ft", 4.7, 20),
                new ProviderSeed("Vinod Kumar", "vinod.kumar@homexa.demo", "9880010018", "Delhi NCR",
                        "QuickFix Home Appliances", "Geyser, Microwave & Chimney Repair", 6, 350, false, true,
                        5, "Instant & Storage Geyser Descaling", 599, "per unit",
                        5, "Double-Door Refrigerator PCB Repair", 1250, "per visit", 4.4, 9),
                new ProviderSeed("Divya Menon", "divya.menon@homexa.demo", "9880010019", "Kochi",
                        "Coastal Coat Painters", "Monsoon Waterproofing & Exterior Paint", 10, 580, false, true,
                        3, "Exterior Weather-Shield Elastomeric Paint", 38, "per sq.ft",
                        4, "Post-Construction Acid Wash & Polish", 4200, "per service", 4.7, 11),
                new ProviderSeed("Karthik Subramanian", "karthik.s@homexa.demo", "9880010020", "Chennai",
                        "Coromandel Civil & Floors", "Epoxy Flooring & Structural Repairs", 12, 900, true, true,
                        10, "Seamless Epoxy Garage & Utility Flooring", 125, "per sq.ft",
                        8, "Full Bathroom Waterproofing & Retiling", 36000, "per bathroom", 4.6, 10),
                new ProviderSeed("Sanjay Deshpande", "sanjay.d@homexa.demo", "9880010021", "Pune",
                        "Deccan Flora & Stone", "Courtyard Hardscaping & Gazebos", 8, 800, false, true,
                        11, "Natural Tandur Stone Garden Pathway", 220, "per sq.ft",
                        11, "Bi-Monthly Residential Garden Maintenance", 1900, "per visit", 4.5, 8),
                new ProviderSeed("Raghavendra Kulkarni", "brigade.karnataka@homexa.demo", "9880010023", "Bengaluru",
                        "Brigade Enterprises (Residential Projects)", "Turnkey Villa & RCC Construction", 22, 1950, true, true,
                        9, "Turnkey G+2 Residential Villa Construction", 2150, "per sq.ft",
                        7, "BBMP Sanction Plan & Structural Engineering", 42, "per sq.ft", 4.9, 34),
                new ProviderSeed("Srinivas Murthy", "sobha.karnataka@homexa.demo", "9880010024", "Bengaluru",
                        "Sobha Limited (Contracting & Interiors)", "Precast Civil & Luxury Interiors", 20, 2100, true, true,
                        9, "Premium RCC & Precast Home Construction", 2350, "per sq.ft",
                        6, "Turnkey Luxury 3BHK Interior Execution", 520000, "per project", 4.9, 29),
                new ProviderSeed("Naveen Gowda", "prestige.karnataka@homexa.demo", "9880010025", "Bengaluru",
                        "Prestige Constructions (Home & Villa Works)", "Civil Engineering & Home Remodeling", 19, 1900, true, true,
                        9, "Independent Duplex Construction & Finishing", 2200, "per sq.ft",
                        8, "Full Villa Structural & Facade Renovation", 340000, "per project", 4.8, 25),
                new ProviderSeed("Mahesh Shetty", "karavali.mangaluru@homexa.demo", "9880010026", "Mangaluru",
                        "Karavali Coastal Builders", "Laterite Masonry & Coastal Waterproofing", 15, 1450, true, true,
                        9, "Coastal Laterite & RCC House Construction", 1820, "per sq.ft",
                        0, "Rainwater Harvesting & Borewell Plumbing", 14500, "per job", 4.8, 18),
                new ProviderSeed("Chetan Urs", "kaveri.mysuru@homexa.demo", "9880010027", "Mysuru",
                        "Kaveri Civil & Heritage Builders", "Heritage Restoration & Residential Civil", 16, 1500, true, true,
                        9, "Mysuru Independent House Civil Construction", 1780, "per sq.ft",
                        3, "Exterior Heritage Weather-Proof Painting", 44, "per sq.ft", 4.7, 16),
                new ProviderSeed("Basavaraj Patil", "nrupatunga.hubballi@homexa.demo", "9880010028", "Hubballi",
                        "Nrupatunga Infra & Civil Works", "North Karnataka Civil & MEP Contracting", 13, 1350, true, true,
                        9, "G+1 Residential Building Civil Works", 1690, "per sq.ft",
                        1, "3-Phase Industrial & Home Electrical Panel", 6800, "per job", 4.7, 14),
                new ProviderSeed("Anil Kumar Hegde", "puravankara.blr@homexa.demo", "9880010029", "Bengaluru",
                        "Puravankara Civil & Renovation", "Modern Civil Works & Granite Flooring", 17, 1750, true, true,
                        9, "Turnkey Home Extension & Additional Floor", 1980, "per sq.ft",
                        10, "Sadrahalli Granite & Vitrified Tile Laying", 110, "per sq.ft", 4.8, 21),
                new ProviderSeed("Prashanth Alva", "malnad.chikkamagaluru@homexa.demo", "9880010030", "Chikkamagaluru",
                        "Malnad Estate & Hill Builders", "Slope-Site RCC & Timber Cottages", 14, 1550, true, true,
                        9, "Hillside Villa & Estate Bungalow Construction", 1890, "per sq.ft",
                        2, "Malnad Teak Roofing & Pergola Carpentry", 320, "per sq.ft", 4.9, 17),
                new ProviderSeed("Vivek Deshpande", "belagavi.builders@homexa.demo", "9880010031", "Belagavi",
                        "Kittur Civil & Structural Works", "Independent Homes & Commercial Civil", 15, 1400, true, true,
                        9, "G+1 Residential Civil & Plastering", 1680, "per sq.ft",
                        8, "Full Home Structural & Kitchen Remodel", 210000, "per project", 4.7, 15),
                new ProviderSeed("Sharath Chandra", "sahyadri.shivamogga@homexa.demo", "9880010032", "Shivamogga",
                        "Tungabhadra Constructions", "Turnkey Residential & Borewell Civil", 12, 1380, true, true,
                        9, "Turnkey Independent House Construction", 1720, "per sq.ft",
                        0, "Rainwater Harvesting & Sump Plumbing", 16500, "per job", 4.8, 13),
                new ProviderSeed("Uday Kumar Pai", "udupi.coastal@homexa.demo", "9880010033", "Udupi",
                        "Udupi Coastal Infra & Builders", "Monsoon-Proof RCC & Laterite Homes", 16, 1480, true, true,
                        9, "Coastal Laterite & RCC Villa Construction", 1840, "per sq.ft",
                        3, "Anti-Damp Coastal Exterior Waterproofing", 42, "per sq.ft", 4.8, 19),
                new ProviderSeed("Manjunath Swamy", "kalpataru.tumakuru@homexa.demo", "9880010034", "Tumakuru",
                        "Kalpataru Civil & Engineering", "Residential Layouts & Plot Construction", 11, 1320, true, true,
                        9, "Budget & Mid-Segment Home Construction", 1650, "per sq.ft",
                        7, "Vastu Floor Plan & 3D Elevation", 25, "per sq.ft", 4.6, 12),
                new ProviderSeed("Tarun Bhatia", "tarun.bhatia@homexa.demo", "9880010022", "Ahmedabad",
                        "NewEdge Home Renovators", "Pending Verification Contractor", 5, 700, true, false,
                        8, "Living Room Drywall & Acoustic Partition", 18000, "per job",
                        6, "Budget Studio Apartment Interior", 95000, "per project", 0.0, 0)
        );

        List<ProviderProfile> savedProviders = new ArrayList<>();
        for (ProviderSeed s : seeds) {
            User user = createUser(s.name(), s.email(), "Provider@123", s.phone(), s.city(), Role.PROVIDER);
            ProviderProfile profile = new ProviderProfile();
            profile.setUser(user);
            profile.setBusinessName(s.biz());
            profile.setSpecialization(s.spec());
            profile.setExperienceYears(s.exp());
            profile.setLocation(s.city());
            profile.setBasePrice(BigDecimal.valueOf(s.price()));
            profile.setAvailabilityStatus(AvailabilityStatus.AVAILABLE);
            profile.setApproved(s.approved());
            profile.setOffersConstruction(s.construction());
            profile.setBio("Fictional demo professional profile: " + s.biz() + " serving residential homeowners in " + s.city() + " with transparent pricing and quality assurance.");
            profile.setAverageRating(BigDecimal.valueOf(s.rating()));
            profile.setReviewCount(s.reviews());
            ProviderProfile saved = providerRepository.save(profile);

            Service svc1 = new Service();
            svc1.setProvider(saved);
            svc1.setCategory(cats.get(s.catIdx1()));
            svc1.setTitle(s.svcTitle1());
            svc1.setDescription("Professional " + s.svcTitle1().toLowerCase() + " delivered by " + s.biz() + " in " + s.city() + ".");
            svc1.setPrice(BigDecimal.valueOf(s.svcPrice1()));
            svc1.setPriceUnit(s.unit1());
            svc1.setEstimatedDurationHours(3);
            serviceRepository.save(svc1);

            Service svc2 = new Service();
            svc2.setProvider(saved);
            svc2.setCategory(cats.get(s.catIdx2()));
            svc2.setTitle(s.svcTitle2());
            svc2.setDescription("Certified " + s.svcTitle2().toLowerCase() + " with material checklist and post-service warranty.");
            svc2.setPrice(BigDecimal.valueOf(s.svcPrice2()));
            svc2.setPriceUnit(s.unit2());
            svc2.setEstimatedDurationHours(2);
            serviceRepository.save(svc2);

            savedProviders.add(saved);
        }
        return savedProviders;
    }

    private void seedBookingsAndReviews(List<CustomerProfile> customers, List<ProviderProfile> providers) {
        List<Service> allServices = serviceRepository.findAll();

        Booking b1 = createBooking("HX-BK-1001", customers.get(0), providers.get(0),
                findFirstServiceForProvider(allServices, providers.get(0)),
                LocalDate.now().minusDays(10), "10:00 AM - 12:00 PM",
                "42, 12th Main, Indiranagar, Bengaluru", "Bengaluru",
                "Check concealed bathroom valve and replace mixer tap.", BookingStatus.COMPLETED,
                "Replaced diverter cartridge and tested pressure at 3 bar.");

        Review r1 = new Review();
        r1.setBooking(b1);
        r1.setCustomer(customers.get(0));
        r1.setProvider(providers.get(0));
        r1.setRating(5);
        r1.setComment("Demo review: Punctual team, clean waterproofing and transparent billing.");
        reviewRepository.save(r1);

        Booking b2 = createBooking("HX-BK-1002", customers.get(0), providers.get(1),
                findFirstServiceForProvider(allServices, providers.get(1)),
                LocalDate.now().plusDays(2), "02:00 PM - 04:00 PM",
                "42, 12th Main, Indiranagar, Bengaluru", "Bengaluru",
                "Inspect kitchen sink trap and terrace water pressure.", BookingStatus.CONFIRMED,
                "Technician assigned for afternoon inspection.");

        createBooking("HX-BK-1003", customers.get(0), providers.get(13),
                findFirstServiceForProvider(allServices, providers.get(13)),
                LocalDate.now().plusDays(5), "09:00 AM - 11:00 AM",
                "42, 12th Main, Indiranagar, Bengaluru", "Bengaluru",
                "Install 7.4kW EV charger dedicated MCB circuit in parking bay.", BookingStatus.PENDING,
                null);

        Booking b4 = createBooking("HX-BK-1004", customers.get(1), providers.get(5),
                findFirstServiceForProvider(allServices, providers.get(5)),
                LocalDate.now(), "11:00 AM - 01:00 PM",
                "Plot 18, Jubilee Hills Road No. 10, Hyderabad", "Hyderabad",
                "Pre-festival full home deep sanitization.", BookingStatus.IN_PROGRESS,
                "Crew arrived on site; living area completed.");

        Booking b5 = createBooking("HX-BK-1005", customers.get(2), providers.get(4),
                findFirstServiceForProvider(allServices, providers.get(4)),
                LocalDate.now().minusDays(6), "10:00 AM - 12:00 PM",
                "304, Koregaon Park Annexe, Pune", "Pune",
                "Repaint guest bedroom with low-VOC matte finish.", BookingStatus.COMPLETED,
                "Two coats of emulsion completed and handed over.");

        Review r2 = new Review();
        r2.setBooking(b5);
        r2.setCustomer(customers.get(2));
        r2.setProvider(providers.get(4));
        r2.setRating(5);
        r2.setComment("Demo review: Neat masking, zero paint splatters, finished on time.");
        reviewRepository.save(r2);

        createBooking("HX-BK-1006", customers.get(3), providers.get(2),
                findFirstServiceForProvider(allServices, providers.get(2)),
                LocalDate.now().plusDays(3), "04:00 PM - 06:00 PM",
                "19, Boat Club Road, RA Puram, Chennai", "Chennai",
                "Check frequent ELCB tripping in ground floor panel.", BookingStatus.PENDING,
                null);

        createBooking("HX-BK-1007", customers.get(1), providers.get(3),
                findFirstServiceForProvider(allServices, providers.get(3)),
                LocalDate.now().minusDays(2), "03:00 PM - 05:00 PM",
                "Plot 18, Jubilee Hills Road No. 10, Hyderabad", "Hyderabad",
                "Emergency door lock replacement.", BookingStatus.CANCELLED,
                null);
    }

    private void seedConstructionProjects(
            CustomerProfile c1,
            CustomerProfile c2,
            ProviderProfile leadContractor,
            ProviderProfile altContractor) {

        // Project 1: Active Construction Project for Aarav Sharma (c1) & Vikram Patel (leadContractor)
        QuotationRequest qr1 = new QuotationRequest();
        qr1.setRequestReference("HX-QR-2001");
        qr1.setCustomer(c1);
        qr1.setProjectTitle("Indiranagar Duplex Home Renovation");
        qr1.setConstructionType(ConstructionType.HOME_RENOVATION);
        qr1.setAreaSqFt(new BigDecimal("1850.00"));
        qr1.setProjectLocation("Indiranagar, Bengaluru");
        qr1.setEstimatedBudget(new BigDecimal("1450000.00"));
        qr1.setExpectedCompletionDate(LocalDate.now().plusMonths(4));
        qr1.setDescription("Complete ground and first-floor structural remodeling, modular kitchen plumbing, electrical rewiring, and Italian marble flooring.");
        qr1.setStatus(QuotationRequestStatus.AWARDED);
        quotationRequestRepository.save(qr1);

        Quotation q1 = new Quotation();
        q1.setQuotationRequest(qr1);
        q1.setProvider(leadContractor);
        q1.setQuotedAmount(new BigDecimal("1380000.00"));
        q1.setEstimatedDurationDays(110);
        q1.setProposalNotes("Includes structural steel reinforcement, Concealed Astral plumbing, Finolex wiring, and turnkey finishing.");
        q1.setStatus(QuotationStatus.ACCEPTED);
        quotationRepository.save(q1);

        Quotation q1Rejected = new Quotation();
        q1Rejected.setQuotationRequest(qr1);
        q1Rejected.setProvider(altContractor);
        q1Rejected.setQuotedAmount(new BigDecimal("1520000.00"));
        q1Rejected.setEstimatedDurationDays(125);
        q1Rejected.setProposalNotes("Turnkey architecture and renovation supervision package.");
        q1Rejected.setStatus(QuotationStatus.REJECTED);
        quotationRepository.save(q1Rejected);

        ConstructionProject p1 = new ConstructionProject();
        p1.setProjectCode("HX-PRJ-3001");
        p1.setAcceptedQuotation(q1);
        p1.setCustomer(c1);
        p1.setContractor(leadContractor);
        p1.setTitle(qr1.getProjectTitle());
        p1.setConstructionType(qr1.getConstructionType());
        p1.setAreaSqFt(qr1.getAreaSqFt());
        p1.setLocation(qr1.getProjectLocation());
        p1.setEstimatedCost(q1.getQuotedAmount());
        p1.setExpectedCompletionDate(LocalDate.now().plusDays(110));
        p1.setDescription(qr1.getDescription());
        p1.setStatus(ProjectStatus.IN_PROGRESS);
        p1.setLatestContractorUpdate("Electrical conduit chasing and plumbing pressure testing underway on first floor.");
        ConstructionProject savedP1 = projectRepository.save(p1);

        List<String> milestoneTitles = List.of(
                "Site inspection",
                "Planning and design",
                "Foundation",
                "Structural construction",
                "Electrical and plumbing",
                "Interior and finishing",
                "Final inspection",
                "Project completion");
        for (int i = 0; i < milestoneTitles.size(); i++) {
            ProjectMilestone pm = new ProjectMilestone(
                    savedP1,
                    i + 1,
                    milestoneTitles.get(i),
                    "Stage " + (i + 1) + ": " + milestoneTitles.get(i),
                    LocalDate.now().plusDays((long) (i + 1) * 14));
            if (i < 4) {
                pm.setStatus(MilestoneStatus.COMPLETED);
                pm.setCompletedDate(LocalDate.now().minusDays(20L - i * 4L));
                pm.setContractorNotes("Completed and verified with site engineer sign-off.");
            } else if (i == 4) {
                pm.setStatus(MilestoneStatus.IN_PROGRESS);
                pm.setContractorNotes("65% concealed conduits and CPVC lines laid.");
            }
            milestoneRepository.save(pm);
        }

        expenseRepository.save(new ProjectExpense(savedP1, "Site Survey & Structural Audit", "Engineering", new BigDecimal("45000.00"), LocalDate.now().minusDays(28), "Laser survey & soil verification"));
        expenseRepository.save(new ProjectExpense(savedP1, "TMT Steel & Ultratech Cement Batch 1", "Materials", new BigDecimal("285000.00"), LocalDate.now().minusDays(19), "Structural beam & slab material"));
        expenseRepository.save(new ProjectExpense(savedP1, "Masonry & Shuttering Labour Milestone", "Labour", new BigDecimal("190000.00"), LocalDate.now().minusDays(10), "Stage 3 & 4 contractor billing"));
        expenseRepository.save(new ProjectExpense(savedP1, "CPVC Plumbing & Finolex Wiring Supply", "Materials", new BigDecimal("124000.00"), LocalDate.now().minusDays(4), "First floor MEP rough-in"));

        // Project 2: Open Quotation Request for bidding by Vikram Patel or other contractors
        QuotationRequest qr2 = new QuotationRequest();
        qr2.setRequestReference("HX-QR-2002");
        qr2.setCustomer(c2);
        qr2.setProjectTitle("Jubilee Hills Contemporary Villa Extension");
        qr2.setConstructionType(ConstructionType.NEW_HOME_CONSTRUCTION);
        qr2.setAreaSqFt(new BigDecimal("2400.00"));
        qr2.setProjectLocation("Jubilee Hills, Hyderabad");
        qr2.setEstimatedBudget(new BigDecimal("4200000.00"));
        qr2.setExpectedCompletionDate(LocalDate.now().plusMonths(8));
        qr2.setDescription("New G+1 residential annexe with architectural planning, RCC frame, solar-ready roof, and courtyard landscaping.");
        qr2.setStatus(QuotationRequestStatus.QUOTED);
        quotationRequestRepository.save(qr2);

        Quotation q2 = new Quotation();
        q2.setQuotationRequest(qr2);
        q2.setProvider(altContractor);
        q2.setQuotedAmount(new BigDecimal("4050000.00"));
        q2.setEstimatedDurationDays(210);
        q2.setProposalNotes("Comprehensive design-build proposal including architectural sanction drawings and turnkey civil finish.");
        q2.setStatus(QuotationStatus.SUBMITTED);
        quotationRepository.save(q2);

        // Open request without contractor quote yet so Vikram Patel can bid live in demo!
        QuotationRequest qr3 = new QuotationRequest();
        qr3.setRequestReference("HX-QR-2003");
        qr3.setCustomer(c1);
        qr3.setProjectTitle("Terrace Studio & Pergola Addition");
        qr3.setConstructionType(ConstructionType.ARCHITECTURAL_PLANNING);
        qr3.setAreaSqFt(new BigDecimal("650.00"));
        qr3.setProjectLocation("Indiranagar, Bengaluru");
        qr3.setEstimatedBudget(new BigDecimal("680000.00"));
        qr3.setExpectedCompletionDate(LocalDate.now().plusMonths(3));
        qr3.setDescription("Architectural layout, structural glazing, and terracotta tiling for a rooftop work studio.");
        qr3.setStatus(QuotationRequestStatus.OPEN);
        quotationRequestRepository.save(qr3);
    }

    private User createUser(String name, String email, String rawPassword, String phone, String city, Role role) {
        User user = new User(name, email, passwordEncoder.encode(rawPassword), phone, city, role);
        user.setActive(true);
        return userRepository.save(user);
    }

    private CustomerProfile createCustomer(String name, String email, String pass, String phone, String city, String address, String pincode) {
        User user = createUser(name, email, pass, phone, city, Role.CUSTOMER);
        return customerRepository.save(new CustomerProfile(user, address, city, pincode));
    }

    private Service findFirstServiceForProvider(List<Service> all, ProviderProfile provider) {
        return all.stream()
                .filter(s -> s.getProvider().getId().equals(provider.getId()))
                .findFirst()
                .orElseThrow();
    }

    private Booking createBooking(
            String ref, CustomerProfile customer, ProviderProfile provider, Service service,
            LocalDate date, String slot, String address, String city, String requirements,
            BookingStatus status, String notes) {
        Booking b = new Booking();
        b.setBookingReference(ref);
        b.setCustomer(customer);
        b.setProvider(provider);
        b.setService(service);
        b.setScheduledDate(date);
        b.setScheduledTimeSlot(slot);
        b.setServiceAddress(address);
        b.setCity(city);
        b.setRequirements(requirements);
        b.setQuotedPrice(service.getPrice());
        b.setStatus(status);
        b.setProviderNotes(notes);
        return bookingRepository.save(b);
    }
}
