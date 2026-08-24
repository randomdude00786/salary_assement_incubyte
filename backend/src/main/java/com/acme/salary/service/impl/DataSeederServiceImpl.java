package com.acme.salary.service.impl;

import com.acme.salary.entity.ExchangeRate;
import com.acme.salary.repository.EmployeeRepository;
import com.acme.salary.repository.ExchangeRateRepository;
import com.acme.salary.service.DataSeederService;
import com.acme.salary.service.ExchangeRateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Service
public class DataSeederServiceImpl implements DataSeederService {

    private static final Logger log = LoggerFactory.getLogger(DataSeederServiceImpl.class);
    private static final long DETERMINISTIC_SEED = 10042L;

    private final JdbcTemplate jdbcTemplate;
    private final EmployeeRepository employeeRepository;
    private final ExchangeRateRepository exchangeRateRepository;
    private final ExchangeRateService exchangeRateService;

    @Value("${app.seeder.enabled:true}")
    private boolean seederEnabled;

    @Value("${app.seeder.target-records:10000}")
    private int defaultTargetRecords;

    @Value("${app.seeder.batch-size:500}")
    private int defaultBatchSize;

    // Realistic Pool of First Names
    private static final String[] FIRST_NAMES = {
        "Liam", "Emma", "Noah", "Olivia", "Lucas", "Sophia", "Mason", "Isabella", "Ethan", "Mia",
        "Alexander", "Harper", "Benjamin", "Evelyn", "William", "Abigail", "James", "Emily", "Oliver", "Elizabeth",
        "Elijah", "Sofia", "Daniel", "Avery", "Henry", "Ella", "Matthew", "Scarlett", "Jackson", "Grace",
        "Aarav", "Priya", "Rohan", "Ananya", "Vikram", "Neha", "Arjun", "Diya", "Rajesh", "Pooja",
        "Aditya", "Sneha", "Karan", "Kavya", "Siddharth", "Ishita", "Rahul", "Meera", "Varun", "Rhea",
        "Yuki", "Haruto", "Yui", "Sakura", "Kenji", "Aoi", "Daiki", "Mei", "Ren", "Hina",
        "Hans", "Lukas", "Mia", "Sophie", "Leon", "Clara", "Felix", "Anna", "Max", "Laura",
        "Mateo", "Santiago", "Valentina", "Isabella", "Carlos", "Camila", "Diego", "Lucía", "Alejandro", "Sofia",
        "Gabriel", "Juliana", "Arthur", "Alice", "Bernardo", "Helena", "Heitor", "Laura", "Davi", "Manuela",
        "Jean", "Chloe", "Louis", "Camille", "Hugo", "Manon", "Antoine", "Ines", "Paul", "Sarah"
    };

    // Realistic Pool of Last Names
    private static final String[] LAST_NAMES = {
        "Smith", "Johnson", "Williams", "Brown", "Jones", "Garcia", "Miller", "Davis", "Rodriguez", "Martinez",
        "Hernandez", "Lopez", "Gonzalez", "Wilson", "Anderson", "Thomas", "Taylor", "Moore", "Jackson", "Martin",
        "Lee", "Perez", "Thompson", "White", "Harris", "Sanchez", "Clark", "Ramirez", "Lewis", "Robinson",
        "Walker", "Young", "Allen", "King", "Wright", "Scott", "Torres", "Nguyen", "Hill", "Flores",
        "Patel", "Sharma", "Verma", "Gupta", "Singh", "Reddy", "Mehta", "Kumar", "Iyer", "Nair",
        "Tanaka", "Sato", "Suzuki", "Takahashi", "Watanabe", "Ito", "Yamamoto", "Nakamura", "Kobayashi", "Kato",
        "Müller", "Schmidt", "Schneider", "Fischer", "Weber", "Meyer", "Wagner", "Becker", "Schulz", "Hoffmann",
        "Silva", "Santos", "Ferreira", "Pereira", "Oliveira", "Costa", "Rodrigues", "Almeida", "Nascimento", "Lima",
        "Dubois", "Moreau", "Laurent", "Simon", "Michel", "Lefebvre", "Leroy", "Roux", "David", "Bertrand",
        "Rossi", "Russo", "Ferrari", "Esposito", "Bianchi", "Romano", "Colombo", "Ricci", "Marino", "Greco"
    };

    // Country Configuration (Country ISO, Currency ISO, Frequency Weight)
    private record CountryConfig(String countryCode, String currencyCode, double weight) {}

    private static final CountryConfig[] COUNTRIES = {
        new CountryConfig("USA", "USD", 0.40),
        new CountryConfig("GBR", "GBP", 0.15),
        new CountryConfig("DEU", "EUR", 0.12),
        new CountryConfig("FRA", "EUR", 0.08),
        new CountryConfig("IND", "INR", 0.10),
        new CountryConfig("JPN", "JPY", 0.05),
        new CountryConfig("CAN", "CAD", 0.04),
        new CountryConfig("AUS", "AUD", 0.03),
        new CountryConfig("CHE", "CHF", 0.03)
    };

    // Department & Role Benchmark Definitions
    private record DepartmentDef(String name, double weight, RoleBenchmark[] roles) {}
    private record RoleBenchmark(String title, double minSalaryUSD, double maxSalaryUSD, double medianSalaryUSD) {}

    private static final DepartmentDef[] DEPARTMENTS = {
        new DepartmentDef("Engineering", 0.35, new RoleBenchmark[]{
            new RoleBenchmark("Junior Software Engineer", 75000, 95000, 85000),
            new RoleBenchmark("Software Engineer", 95000, 130000, 112000),
            new RoleBenchmark("Senior Software Engineer", 130000, 175000, 152000),
            new RoleBenchmark("Staff Software Engineer", 175000, 225000, 198000),
            new RoleBenchmark("Principal Software Engineer", 225000, 310000, 265000),
            new RoleBenchmark("DevOps Engineer", 105000, 155000, 130000),
            new RoleBenchmark("QA Automation Engineer", 80000, 120000, 100000),
            new RoleBenchmark("Data Engineer", 110000, 165000, 138000),
            new RoleBenchmark("Engineering Manager", 160000, 240000, 200000)
        }),
        new DepartmentDef("Product", 0.10, new RoleBenchmark[]{
            new RoleBenchmark("Associate Product Manager", 80000, 105000, 92000),
            new RoleBenchmark("Product Manager", 110000, 150000, 130000),
            new RoleBenchmark("Senior Product Manager", 150000, 195000, 172000),
            new RoleBenchmark("Director of Product", 195000, 280000, 235000),
            new RoleBenchmark("Technical Program Manager", 115000, 165000, 140000)
        }),
        new DepartmentDef("Design", 0.08, new RoleBenchmark[]{
            new RoleBenchmark("UI/UX Designer", 70000, 95000, 82000),
            new RoleBenchmark("Product Designer", 95000, 135000, 115000),
            new RoleBenchmark("Senior Product Designer", 135000, 175000, 155000),
            new RoleBenchmark("Design Lead", 165000, 220000, 190000)
        }),
        new DepartmentDef("Sales", 0.18, new RoleBenchmark[]{
            new RoleBenchmark("Sales Development Rep", 50000, 70000, 60000),
            new RoleBenchmark("Account Executive", 80000, 120000, 100000),
            new RoleBenchmark("Senior Account Executive", 120000, 170000, 145000),
            new RoleBenchmark("Enterprise Sales Director", 180000, 275000, 225000),
            new RoleBenchmark("Sales Operations Analyst", 65000, 95000, 80000)
        }),
        new DepartmentDef("Marketing", 0.10, new RoleBenchmark[]{
            new RoleBenchmark("Marketing Specialist", 55000, 75000, 65000),
            new RoleBenchmark("Growth Marketing Manager", 95000, 135000, 115000),
            new RoleBenchmark("Content Strategist", 70000, 100000, 85000),
            new RoleBenchmark("Director of Marketing", 150000, 220000, 185000)
        }),
        new DepartmentDef("Finance", 0.07, new RoleBenchmark[]{
            new RoleBenchmark("Financial Analyst", 65000, 90000, 78000),
            new RoleBenchmark("Senior Accountant", 85000, 115000, 100000),
            new RoleBenchmark("Finance Manager", 120000, 160000, 140000),
            new RoleBenchmark("Director of Finance", 175000, 250000, 210000)
        }),
        new DepartmentDef("Human Resources", 0.06, new RoleBenchmark[]{
            new RoleBenchmark("HR Coordinator", 50000, 68000, 58000),
            new RoleBenchmark("Talent Acquisition Partner", 75000, 105000, 90000),
            new RoleBenchmark("Senior People Partner", 100000, 140000, 120000),
            new RoleBenchmark("Head of People", 160000, 230000, 195000)
        }),
        new DepartmentDef("Legal", 0.03, new RoleBenchmark[]{
            new RoleBenchmark("Legal Counsel", 120000, 165000, 142000),
            new RoleBenchmark("Senior Corporate Counsel", 165000, 235000, 198000),
            new RoleBenchmark("Head of Legal", 220000, 320000, 270000)
        }),
        new DepartmentDef("Customer Support", 0.03, new RoleBenchmark[]{
            new RoleBenchmark("Support Specialist", 42000, 58000, 50000),
            new RoleBenchmark("Senior Support Specialist", 58000, 78000, 68000),
            new RoleBenchmark("Support Team Lead", 75000, 105000, 90000)
        })
    };

    public DataSeederServiceImpl(JdbcTemplate jdbcTemplate,
                                 EmployeeRepository employeeRepository,
                                 ExchangeRateRepository exchangeRateRepository,
                                 ExchangeRateService exchangeRateService) {
        this.jdbcTemplate = jdbcTemplate;
        this.employeeRepository = employeeRepository;
        this.exchangeRateRepository = exchangeRateRepository;
        this.exchangeRateService = exchangeRateService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        if (!seederEnabled) {
            log.info("Data seeder is disabled in application configuration.");
            return;
        }

        seedExchangeRates();

        if (!isSeeded()) {
            log.info("Bootstrapping database with {} deterministic employee records...", defaultTargetRecords);
            long startTime = System.currentTimeMillis();
            long count = seedEmployees(defaultTargetRecords, defaultBatchSize, false);
            long duration = System.currentTimeMillis() - startTime;
            log.info("Successfully seeded {} employee records in {} ms ({} sec).",
                    count, duration, String.format("%.2f", duration / 1000.0));
        } else {
            log.info("Database already contains {} employee records. Skipping initial seeding.",
                    employeeRepository.count());
        }
    }

    @Override
    @Transactional
    public void seedExchangeRates() {
        if (exchangeRateRepository.count() == 0) {
            log.info("Seeding initial reference exchange rates...");
            LocalDate now = LocalDate.now();

            List<ExchangeRate> rates = List.of(
                new ExchangeRate("USD", "USD", new BigDecimal("1.00000000"), now),
                new ExchangeRate("EUR", "USD", new BigDecimal("1.08500000"), now),
                new ExchangeRate("GBP", "USD", new BigDecimal("1.27200000"), now),
                new ExchangeRate("CHF", "USD", new BigDecimal("1.13500000"), now),
                new ExchangeRate("CAD", "USD", new BigDecimal("0.74200000"), now),
                new ExchangeRate("AUD", "USD", new BigDecimal("0.65500000"), now),
                new ExchangeRate("INR", "USD", new BigDecimal("0.01200000"), now),
                new ExchangeRate("JPY", "USD", new BigDecimal("0.00670000"), now)
            );

            exchangeRateRepository.saveAll(rates);
            exchangeRateService.refreshRates();
            log.info("Saved {} exchange rate records.", rates.size());
        }
    }

    private record SeedRecord(String firstName, String lastName, String email, String department,
                              String country, String role, BigDecimal salary, String currency, boolean active,
                              Timestamp createdAt, Timestamp updatedAt, int version) {}

    @Override
    @Transactional
    public long seedEmployees(int targetCount, int batchSize, boolean force) {
        if (force) {
            jdbcTemplate.execute("DELETE FROM employees");
        }

        Random rng = new Random(DETERMINISTIC_SEED);
        Timestamp now = Timestamp.valueOf(LocalDateTime.now());
        String insertSql = "INSERT INTO employees (first_name, last_name, email, department, country, role, salary, currency, active, created_at, updated_at, version) " +
                           "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        List<SeedRecord> batch = new ArrayList<>(batchSize);
        long seededCount = 0;

        for (int i = 1; i <= targetCount; i++) {
            SeedRecord record = generateDeterministicRecord(i, rng, now);
            batch.add(record);

            if (batch.size() >= batchSize || i == targetCount) {
                final List<SeedRecord> currentBatch = batch;
                jdbcTemplate.batchUpdate(insertSql, currentBatch, currentBatch.size(), (PreparedStatement ps, SeedRecord rec) -> {
                    ps.setString(1, rec.firstName());
                    ps.setString(2, rec.lastName());
                    ps.setString(3, rec.email());
                    ps.setString(4, rec.department());
                    ps.setString(5, rec.country());
                    ps.setString(6, rec.role());
                    ps.setBigDecimal(7, rec.salary());
                    ps.setString(8, rec.currency());
                    ps.setBoolean(9, rec.active());
                    ps.setTimestamp(10, rec.createdAt());
                    ps.setTimestamp(11, rec.updatedAt());
                    ps.setInt(12, rec.version());
                });
                seededCount += batch.size();
                batch = new ArrayList<>(batchSize);
            }
        }

        return seededCount;
    }

    @Override
    public boolean isSeeded() {
        return employeeRepository.count() > 0;
    }

    private SeedRecord generateDeterministicRecord(int sequenceId, Random rng, Timestamp timestamp) {
        String firstName = FIRST_NAMES[rng.nextInt(FIRST_NAMES.length)];
        String lastName = LAST_NAMES[rng.nextInt(LAST_NAMES.length)];
        
        String email = String.format("%s.%s%d@acme.corp",
                firstName.toLowerCase().replaceAll("[^a-z]", ""),
                lastName.toLowerCase().replaceAll("[^a-z]", ""),
                sequenceId);

        CountryConfig countryConfig = selectWeightedCountry(rng);
        String country = countryConfig.countryCode();
        String currency = countryConfig.currencyCode();

        DepartmentDef departmentDef = selectWeightedDepartment(rng);
        String department = departmentDef.name();
        RoleBenchmark roleBenchmark = departmentDef.roles()[rng.nextInt(departmentDef.roles().length)];
        String role = roleBenchmark.title();

        double usdSalary = generateGaussianSalary(roleBenchmark, sequenceId, rng);

        BigDecimal rateToUSD = exchangeRateService.getRateToUSD(currency);
        BigDecimal localSalary;
        if (rateToUSD.compareTo(BigDecimal.ZERO) > 0) {
            localSalary = BigDecimal.valueOf(usdSalary)
                    .divide(rateToUSD, 2, RoundingMode.HALF_EVEN);
        } else {
            localSalary = BigDecimal.valueOf(usdSalary).setScale(2, RoundingMode.HALF_EVEN);
        }

        boolean active = rng.nextDouble() < 0.95;

        return new SeedRecord(firstName, lastName, email, department, country, role, localSalary, currency, active, timestamp, timestamp, 0);
    }

    private double generateGaussianSalary(RoleBenchmark role, int sequenceId, Random rng) {
        if (sequenceId % 666 == 0) {
            return role.maxSalaryUSD() * 2.8;
        } else if (sequenceId % 777 == 0) {
            return role.minSalaryUSD() * 0.4;
        }

        double mean = role.medianSalaryUSD();
        double stdDev = (role.maxSalaryUSD() - role.minSalaryUSD()) / 4.0;
        double sample = mean + (rng.nextGaussian() * stdDev);

        return Math.max(30000.0, Math.min(600000.0, sample));
    }

    private CountryConfig selectWeightedCountry(Random rng) {
        double r = rng.nextDouble();
        double cumulative = 0.0;
        for (CountryConfig c : COUNTRIES) {
            cumulative += c.weight();
            if (r <= cumulative) {
                return c;
            }
        }
        return COUNTRIES[0];
    }

    private DepartmentDef selectWeightedDepartment(Random rng) {
        double r = rng.nextDouble();
        double cumulative = 0.0;
        for (DepartmentDef d : DEPARTMENTS) {
            cumulative += d.weight();
            if (r <= cumulative) {
                return d;
            }
        }
        return DEPARTMENTS[0];
    }
}
