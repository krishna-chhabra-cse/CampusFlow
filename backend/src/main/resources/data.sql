-- Seed Data for CampusFlow Resource Allocation & Governance System
-- Default user passwords are all 'password123'

INSERT INTO users (username, password, full_name, email, student_id, department, year_of_study, role) VALUES
('student3', 'password123', 'Riya Verma', 'student3@thapar.edu', '102403003', 'Computer Science & Engineering', '1st Year (BE/BTech)', 'STUDENT'),
('student1', 'password123', 'Aarav Patel', 'student1@thapar.edu', '102103001', 'Computer Science & Engineering', '3rd Year (BE/BTech)', 'STUDENT'),
('student4', 'password123', 'Aarav Patel', 'student4@thapar.edu', '102403004', 'Computer Science & Engineering', '1st Year (BE/BTech)', 'STUDENT'),
('student2', 'password123', 'Priya Singh', 'student2@thapar.edu', '102108045', 'Electronics & Communication', '3rd Year (BE/BTech)', 'STUDENT'),
('coord1', 'password123', 'Prof. Vikram Malhotra', 'coord1@thapar.edu', NULL, 'Academic Affairs', NULL, 'COORDINATOR'),
('faculty1', 'password123', 'Dr. Ramesh Kumar', 'faculty1@thapar.edu', NULL, 'Computer Science & Engineering', NULL, 'FACULTY'),
('faculty2', 'password123', 'Dr. Sunita Rao', 'faculty2@thapar.edu', NULL, 'Electronics & Communication', NULL, 'FACULTY'),
('hod1', 'password123', 'Prof. Rajesh Sharma', 'hod1@thapar.edu', NULL, 'Computer Science & Engineering', NULL, 'HOD'),
('admin1', 'password123', 'System Administrator', 'admin@thapar.edu', NULL, 'Campus Operations', NULL, 'ADMIN');

INSERT INTO resources (name, type, location, capacity, is_active, equipment_details, requires_approval, min_slot_minutes, max_slot_minutes) VALUES
-- Thapar Lecture Palace (LP) Series
('LP-101 Smart Tiered Lecture Palace', 'CLASSROOM', 'Lecture Palace Complex, Ground Floor', 120, true, 'Dual Laser Projectors, Digital Smart Podium, Wireless Collar Mics, Central AC', false, 30, 240),
('LP-102 Interactive Lecture Theatre', 'CLASSROOM', 'Lecture Palace Complex, Ground Floor', 120, true, 'Dual HD Displays, High-Fidelity Audio, Lecture Capture Cam, Tiered Seating', false, 30, 240),
('LP-103 High-Capacity Lecture Hall', 'CLASSROOM', 'Lecture Palace Complex, 1st Floor', 150, true, 'Surround Sound, Dual 4K Projectors, Podium Touchscreen, Document Cam', false, 30, 240),
('LP-104 Multi-Media Lecture Room', 'CLASSROOM', 'Lecture Palace Complex, 1st Floor', 100, true, 'Modular Pod Desks, Dual Ceiling Speakers, Smartboard, High-Speed WiFi', false, 30, 180),
('LP-105 Collaborative Learning Theatre', 'CLASSROOM', 'Lecture Palace Complex, 2nd Floor', 100, true, 'Interactive Projector, Group Discussion Whiteboards, Hybrid AV Setup', false, 30, 180),

-- Thapar Lecture Theatres (LT) Series
('LT-304 Main Academic Lecture Theatre', 'CLASSROOM', 'Academic Block G, 3rd Floor', 180, true, 'Tiered Stepped Seating, 4K Cinema Projector, Ceiling Mics, Central Air Conditioning', false, 45, 240),
('LT-101 Executive Lecture Hall', 'CLASSROOM', 'Academic Block G, Ground Floor', 150, true, 'Smart Podium, Dual Projection Screens, HD PTZ Camera for Live Streaming', false, 45, 240),
('LT-102 Large Presentation Hall', 'CLASSROOM', 'Academic Block G, Ground Floor', 160, true, 'Dolby Sound, Motorized Projector Screens, Multi-Source HDMI/USB-C Switcher', false, 45, 240),
('LT-201 Stepped Lecture Theatre', 'CLASSROOM', 'Academic Block G, 2nd Floor', 140, true, 'Acoustic Wall Panels, Interactive Display, Podium Audio Hub', false, 30, 180),
('LT-202 Seminar & Lecture Theatre', 'CLASSROOM', 'Academic Block G, 2nd Floor', 140, true, 'Dual Displays, Wireless Presentation Clickers, High-Output PA System', false, 30, 180),

-- CSED L-Starting Computer Labs
('CSED Lab L-101 (Programming & Data Structures)', 'LABORATORY', 'CSED Block, 1st Floor, Room L-101', 50, true, '50 Dell Core i7 Workstations (32GB RAM), Ubuntu 22.04 LTS & Windows 11, Gigabit Switch', false, 60, 240),
('CSED Lab L-102 (Database & Web Engineering)', 'LABORATORY', 'CSED Block, 1st Floor, Room L-102', 45, true, '45 HP Workstations, Oracle 21c, PostgreSQL, MySQL Enterprise, Local Testing Server', false, 60, 240),
('CSED Lab L-103 (Operating Systems & Systems Lab)', 'LABORATORY', 'CSED Block, 1st Floor, Room L-103', 45, true, '45 Dual-Boot Systems, Linux Kernel Dev Tools, QEMU/VirtualBox Emulators', false, 60, 240),
('CSED Lab L-201 (Algorithms & Competitive Coding)', 'LABORATORY', 'CSED Block, 2nd Floor, Room L-201', 50, true, '50 High-Refresh 144Hz Monitors, Fast NVMe Drives, Dedicated Contest Server Gateway', false, 60, 240),
('CSED Lab L-202 (Software Engineering & DevOps)', 'LABORATORY', 'CSED Block, 2nd Floor, Room L-202', 40, true, '40 Workstations with Docker, Kubernetes Minikube, Jenkins CI/CD Nodes, GitLab Runner', false, 60, 240),
('CSED Lab L-203 (Cyber Security & Network Forensics)', 'LABORATORY', 'CSED Block, 2nd Floor, Room L-203', 40, true, 'Isolated Security Sandbox Subnet, Hardware Firewalls, Kali Linux, Wireshark Analyzers', true, 60, 240),
('CSED Lab L-301 (Machine Learning & Deep Learning)', 'LABORATORY', 'CSED Block, 3rd Floor, Room L-301', 40, true, '40 Systems with Dedicated RTX 4070 12GB GPUs, PyTorch, TensorFlow, CUDA 12.2', true, 60, 360),
('CSED Lab L-302 (Cloud Computing & Distributed Systems)', 'LABORATORY', 'CSED Block, 3rd Floor, Room L-302', 40, true, 'Direct Gigabit Uplink to Private OpenStack Cloud, Ceph Storage Cluster Node', true, 60, 300),
('CSED Lab L-303 (Big Data Analytics & AI Cluster)', 'LABORATORY', 'CSED Block, 3rd Floor, Room L-303', 35, true, 'Apache Spark, Hadoop 3.3 Multi-Node Cluster Access, Tableau Desktop Licenses', true, 60, 300),
('CSED Lab L-304 (Computer Graphics & Game Development)', 'LABORATORY', 'CSED Block, 3rd Floor, Room L-304', 35, true, '35 RTX 4080 Systems, Unreal Engine 5.4, Unity Pro, Wacom Drawing Cintiq Tablets', true, 60, 300),

-- Specialized Computing & Apple Labs
('Apple iOS & macOS Development Center', 'LABORATORY', 'Tech Park Innovation Wing, 2nd Floor', 30, true, '30 Apple Mac Studio M2 Max Workstations, Xcode 15, iPad Pro Testing Units', true, 60, 240),
('Cisco Networking Academy Lab', 'LABORATORY', 'CSED Block, Ground Floor', 35, true, 'Cisco Catalyst 3850 Switches, 2901 Integrated Routers, Patch Panels, CCNA Racks', false, 60, 240),
('NVIDIA DGX A100 Supercomputing Cluster', 'GPU_RESOURCE', 'Data Center Server Rack 4', 8, true, '8x NVIDIA A100 80GB GPUs, 1TB RAM, 200Gbps InfiniBand, Slurm Workload Manager', true, 60, 720),
('High-Throughput Quantum Computing Simulator', 'GPU_RESOURCE', 'Supercomputing Wing, Rack 9', 16, true, 'IBM Qiskit / Cirq Environment, 16x RTX 6000 Ada GPUs, 512GB ECC RAM', true, 60, 480),

-- Auditoriums & Major Facilities
('Dr. A.P.J. Abdul Kalam Central Auditorium', 'SEMINAR_HALL', 'Main Academic Wing, Ground Floor', 400, true, 'Surround Sound, Dual 4K Laser Projectors, Wireless Handheld & Collar Mics, Central AC', true, 60, 480),
('Vikram Sarabhai Space Tech Auditorium', 'SEMINAR_HALL', 'North Campus Innovation Complex', 450, true, 'Dolby Atmos Audio, 8K Laser Projection, Stage Rigging, Live Stream Broadcast Hub', true, 90, 480),
('Aryabhata Executive Conference Hall', 'SEMINAR_HALL', 'Administrative Building, 2nd Floor', 150, true, 'Polycom Studio Video Conference System, 360 Camera, 85-inch Presentation Display', true, 60, 300),

-- Departmental Engineering Labs
('ECED VLSI & Semiconductor Design Lab', 'LABORATORY', 'Nano-Electronics Wing, 1st Floor', 30, true, 'Cadence EDA Suite, Synopsys Design Compiler, Xilinx Vivado FPGA Kits', true, 60, 240),
('IoT & Embedded Systems Prototyping Lab', 'LABORATORY', 'ECE Department, Lab 12', 30, true, 'Digital Storage Oscilloscopes, Soldering Stations, ESP32 & STM32 Benches', false, 60, 240),
('MED CAD/CAM & Additive Manufacturing Studio', 'LABORATORY', 'Mechanical Engineering Block, Room 108', 35, true, 'SolidWorks, ANSYS Mechanical, Stratasys Industrial 3D Printers, CNC Simulator', false, 60, 240),
('Biotechnology & Genomics Sequencing Suite', 'LABORATORY', 'Life Sciences Center, Ground Floor', 25, true, 'Illumina NGS Sequencer, PCR Thermocyclers, Centrifuges, Biosafety Level 2', true, 60, 360),
('Civil Structural Engineering Testing Studio', 'LABORATORY', 'Civil Engineering Block, Room 204', 40, true, 'STAAD.Pro, ETABS, Concrete Compression Testers, Soil Mechanics Benches', false, 45, 240);

INSERT INTO notifications (user_id, title, message, is_read) VALUES
(1, 'Welcome to CampusFlow', 'Discover and book labs, seminar halls, and compute resources easily.', false),
(4, 'Coordinator Desk Active', 'Review student resource schedules and cross-department allocations.', false),
(5, 'Faculty Approver Access Granted', 'You are designated to review department lab and resource reservations.', false),
(7, 'HOD Escalation Desk Ready', 'Pending approvals exceeding SLA will automatically escalate to your queue.', false);
