# Java Syllabus Implementation Code Demos

This file contains actual code snippets extracted directly from the project's source codebase to demonstrate each of the 13 Java university syllabus topics.

---

### Topic 1: Introduction to Java (Variables, Loops, Conditionals)
*File: `backend/src/main/java/com/campus/service/ReportService.java`*
```java
// Topic 1: Variables, Conditionals (switch), Loops (enhanced for), and Arithmetic
int total = bookings.size();
int confirmed = 0, pending = 0, escalated = 0, rejected = 0, cancelled = 0;
Map<String, Integer> resCount = new HashMap<>();

for (Booking b : bookings) {
    switch (b.getStatus()) {
        case CONFIRMED -> confirmed++;
        case PENDING -> pending++;
        case ESCALATED -> escalated++;
        case REJECTED -> rejected++;
        case CANCELLED -> cancelled++;
    }
    String rName = b.getResourceName() != null ? b.getResourceName() : "Resource #" + b.getResourceId();
    resCount.put(rName, resCount.getOrDefault(rName, 0) + 1);
}
```

---

### Topic 2: Project Structure, Packages & Classes
*Directory: `backend/src/main/java/com/campus/`*
```
com.campus
├── model       -> Domain Entities (User, Booking, Resource, ApprovalTask, AuditLog)
├── controller  -> RESTful Endpoints (AuthController, BookingController, ResourceController)
├── service     -> Business Logic (BookingService, AllocationEngine, ReportService)
├── repository  -> Pure JDBC Data Access (BookingRepository, ResourceRepository)
├── database    -> Database Schema and Configuration
├── exception   -> Custom Domain Exceptions & Global Controller Advice
├── utility     -> File I/O & Date-Time Helpers (CsvExporterUtil, DateTimeUtil)
├── config      -> Security & Scheduling Configurations
├── scheduler   -> Background SLA Monitoring Daemon (SlaEscalationScheduler)
└── security    -> JWT Token Processing & User Authentication (JwtUtil)
```

---

### Topic 3: Method and Constructor Overloading
*Constructor Overloading in `backend/src/main/java/com/campus/model/Booking.java`:*
```java
// Overloaded Constructor 1: Default
public Booking() {
    this.bookingCode = UUID.randomUUID().toString();
    this.status = BookingStatus.PENDING;
}

// Overloaded Constructor 2: Minimal slot parameters
public Booking(Long resourceId, Long userId, LocalDateTime startTime, LocalDateTime endTime) {
    this();
    this.resourceId = resourceId;
    this.userId = userId;
    this.startTime = startTime;
    this.endTime = endTime;
}

// Overloaded Constructor 3: Standard user reservation
public Booking(Long resourceId, Long userId, String purpose,
               LocalDateTime startTime, LocalDateTime endTime, int attendeesCount) {
    this(resourceId, userId, startTime, endTime);
    this.purpose = purpose;
    this.attendeesCount = attendeesCount;
}
```

*Method Overloading in `backend/src/main/java/com/campus/service/ResourceService.java`:*
```java
// Method Overload 1: Category only
public List<Resource> searchResources(String type) { ... }

// Method Overload 2: Category + Target Date
public List<Resource> searchResources(String type, LocalDate date) { ... }

// Method Overload 3: Category + Date + Time Window
public List<Resource> searchResources(String type, LocalDate date, LocalTime start, LocalTime end) { ... }

// Method Overload 4: Category + Date + Time Window + Min Capacity
public List<Resource> searchResources(String type, LocalDate date, LocalTime start, LocalTime end, int minCapacity) { ... }
```

---

### Topic 4: Nested Classes, Inheritance, Abstract Classes & Interfaces
*Abstract Class & Interfaces in `backend/src/main/java/com/campus/model/Resource.java`:*
```java
public abstract class Resource implements Bookable, Approvable {
    protected Long id;
    protected String name;
    protected ResourceType type;
    protected int capacity;

    // Abstract methods enforced on all specialized resources
    public abstract String getSpecificFeatureSummary();
    public abstract double calculateSuitabilityScore(int requestedCapacity, boolean highPriority);
}
```

*Subclass Inheritance in `backend/src/main/java/com/campus/model/GPUResource.java`:*
```java
public class GPUResource extends Resource {
    private String gpuModel;
    private int vramGb;

    @Override
    public Role getRequiredApproverRole() { return Role.FACULTY; }

    @Override
    public int getSlaHours() { return 12; }

    @Override
    public String getSpecificFeatureSummary() {
        return String.format("GPU Architecture: %s | VRAM: %d GB", gpuModel, vramGb);
    }

    @Override
    public double calculateSuitabilityScore(int requestedCapacity, boolean highPriority) {
        return highPriority ? 100.0 : 85.0;
    }
}
```

*Static Nested Class in `backend/src/main/java/com/campus/service/AllocationEngine.java`:*
```java
public class AllocationEngine {
    // Nested class encapsulating ranking candidate metrics
    public static class AllocationCandidate implements Comparable<AllocationCandidate> {
        private final Resource resource;
        private final double fitnessScore;
        private final int wastedSeats;

        public AllocationCandidate(Resource resource, int requestedAttendees, boolean isHighPriority) {
            this.resource = resource;
            this.wastedSeats = Math.max(0, resource.getCapacity() - requestedAttendees);
            this.fitnessScore = resource.calculateSuitabilityScore(requestedAttendees, isHighPriority);
        }

        @Override
        public int compareTo(AllocationCandidate other) {
            return Double.compare(other.fitnessScore, this.fitnessScore);
        }
    }
}
```

---

### Topic 5: Java Coding Conventions and Build Tools
*Maven root build configuration in `pom.xml`:*
```xml
<groupId>com.campus.alloc</groupId>
<artifactId>campus-resource-allocation-system</artifactId>
<version>1.0.0</version>
<packaging>pom</packaging>
<modules>
    <module>backend</module>
    <module>frontend</module>
</modules>
```

---

### Topic 6: Exception Handling (Custom Exceptions & Centralized Controller Advice)
*File: `backend/src/main/java/com/campus/exception/GlobalExceptionHandler.java`*
```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BookingConflictException.class)
    public ResponseEntity<ErrorResponse> handleConflict(BookingConflictException ex) {
        log.warn("Booking conflict detected: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse(HttpStatus.CONFLICT.value(), "BOOKING_CONFLICT", ex.getMessage()));
    }

    @ExceptionHandler(UnauthorizedApprovalException.class)
    public ResponseEntity<ErrorResponse> handleUnauthorized(UnauthorizedApprovalException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponse(HttpStatus.FORBIDDEN.value(), "FORBIDDEN", ex.getMessage()));
    }
}
```

---

### Topic 7: Collections Framework & Utility Classes
*File: `backend/src/main/java/com/campus/service/AllocationEngine.java`*
```java
// 1. ArrayList for inventory
List<Resource> allResources = resourceRepository.findAll();

// 2. HashMap for indexing
Map<ResourceType, List<Resource>> indexedByType = new HashMap<>();

// 3. HashSet for unique occupied resource tracking
Set<Long> occupiedResourceIds = new HashSet<>();

// 4. PriorityQueue with custom Comparator for best-fit matching
Comparator<AllocationCandidate> candidateComparator = (c1, c2) -> {
    int scoreComp = Double.compare(c2.getFitnessScore(), c1.getFitnessScore());
    if (scoreComp != 0) return scoreComp;
    return Integer.compare(c1.getWastedSeats(), c2.getWastedSeats());
};
PriorityQueue<AllocationCandidate> candidateQueue = new PriorityQueue<>(candidateComparator);
```

---

### Topic 8: Java I/O – File Handling (BufferedReader, BufferedWriter, FileReader, FileWriter)
*File: `backend/src/main/java/com/campus/utility/CsvExporterUtil.java`*
```java
BufferedWriter writer = null;
try {
    writer = new BufferedWriter(new FileWriter(file));
    writer.write("Booking ID,Booking Code,Resource,User ID,Purpose,Start Time,End Time,Attendees,Status");
    writer.newLine();

    for (Booking b : bookings) {
        writer.write(String.format("%d,\"%s\",\"%s\",%d,\"%s\",\"%s\",\"%s\",%d,%s",
                b.getId(), b.getBookingCode(), b.getResourceName(), b.getUserId(),
                b.getPurpose(), b.getStartTime(), b.getEndTime(), b.getAttendeesCount(), b.getStatus()));
        writer.newLine();
    }
    writer.flush();
} finally {
    if (writer != null) {
        writer.close();
    }
}
```

*File: `backend/src/main/java/com/campus/utility/CsvImporterUtil.java`*
```java
BufferedReader reader = null;
try {
    reader = new BufferedReader(new FileReader(csvFile));
    String line;
    while ((line = reader.readLine()) != null) {
        Resource resource = parseCsvLineToResource(line);
        resources.add(resource);
    }
} finally {
    if (reader != null) reader.close();
}
```

---

### Topic 9: Object Serialization and Deserialization
*File: `backend/src/main/java/com/campus/service/ReportService.java`*
```java
// Saving serialized object using ObjectOutputStream
public File saveSnapshotToFile(BookingReportSnapshot snapshot, String filePath) throws IOException {
    File targetFile = new File(filePath);
    try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(targetFile))) {
        oos.writeObject(snapshot);
        oos.flush();
        return targetFile;
    }
}

// Restoring serialized object using ObjectInputStream
public BookingReportSnapshot loadSnapshotFromFile(String filePath) throws IOException, ClassNotFoundException {
    try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(filePath))) {
        Object obj = ois.readObject();
        if (obj instanceof BookingReportSnapshot snapshot) {
            return snapshot;
        }
        throw new InvalidObjectException("Invalid snapshot file type.");
    }
}
```

---

### Topic 10: Logging (SLF4J + Logback)
*File: `backend/src/main/java/com/campus/scheduler/SlaEscalationScheduler.java`*
```java
private static final Logger log = LoggerFactory.getLogger(SlaEscalationScheduler.class);

// Logging with INFO, WARN, and ERROR levels
log.warn("SLA MONITOR: Found {} pending approval tasks that breached SLA deadline!", overdueTasks.size());
log.info("Booking created successfully: ID={}, Code={}, Status={}", saved.getId(), saved.getBookingCode(), saved.getStatus());
log.error("Failed to execute SLA escalation for Task ID={}: {}", task.getId(), ex.getMessage(), ex);
```

---

### Topic 11: JDBC Explicit Parameterized Queries & Row-Level Locking
*File: `backend/src/main/java/com/campus/repository/BookingRepository.java`*
```java
// Atomic conflict detection checking time overlap via parameterized SQL
public int countConflictingBookings(Long resourceId, LocalDateTime startTime, LocalDateTime endTime) {
    String sql = "SELECT COUNT(*) FROM bookings " +
                 "WHERE resource_id = ? " +
                 "  AND status IN ('CONFIRMED', 'PENDING', 'ESCALATED') " +
                 "  AND (start_time < ? AND end_time > ?)";
    Integer count = jdbcTemplate.queryForObject(sql, Integer.class,
            resourceId,
            Timestamp.valueOf(endTime),
            Timestamp.valueOf(startTime));
    return count != null ? count : 0;
}
```

*File: `backend/src/main/java/com/campus/repository/ResourceRepository.java`*
```java
// Pessimistic database row lock preventing concurrent race conditions
public Optional<Resource> findByIdForUpdate(Long id) {
    String sql = "SELECT * FROM resources WHERE id = ? FOR UPDATE";
    return Optional.ofNullable(jdbcTemplate.queryForObject(sql, resourceRowMapper, id));
}
```

---

### Topic 12: JavaFX GUI Architecture (FXML + CSS)
*FXML Definition excerpt from `frontend/src/main/resources/fxml/ResourceSearch.fxml`:*
```xml
<TableView fx:id="resourceTable" VBox.vgrow="ALWAYS">
    <columns>
        <TableColumn fx:id="colId" text="ID" prefWidth="50.0" />
        <TableColumn fx:id="colName" text="Resource Name" prefWidth="220.0" />
        <TableColumn fx:id="colType" text="Type" prefWidth="140.0" />
        <TableColumn fx:id="colLocation" text="Location" prefWidth="180.0" />
        <TableColumn fx:id="colCapacity" text="Capacity" prefWidth="80.0" />
    </columns>
</TableView>
```

---

### Topic 13: JavaFX Event-Driven Programming
*File: `frontend/src/main/java/com/campus/client/controller/LoginController.java`*
```java
@FXML
public void handleLogin(ActionEvent event) {
    String username = usernameField.getText().trim();
    String password = passwordField.getText().trim();

    loginButton.setDisable(true);
    statusLabel.setText("Authenticating with Spring Boot backend...");

    // Event handler dispatches background worker task to prevent GUI freezing
    Task<Boolean> loginTask = new Task<>() {
        @Override
        protected Boolean call() throws Exception {
            return ApiClient.getInstance().login(username, password);
        }
    };

    loginTask.setOnSucceeded(e -> {
        loginButton.setDisable(false);
        NavigationManager.showDashboardByRole(); // Event-driven scene transition
    });

    loginTask.setOnFailed(e -> {
        loginButton.setDisable(false);
        statusLabel.setText(loginTask.getException().getMessage());
    });

    new Thread(loginTask).start();
}
```
