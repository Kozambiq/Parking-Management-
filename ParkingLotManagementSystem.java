import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

// class object
class ParkingRecord {
    String plateNumber;
    String vehicleType;
    String parkingSlot;
    LocalDateTime timeIn;
    LocalDateTime timeOut;
    long hoursParked;
    double fee;

    private static final DateTimeFormatter CSV_FMT = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a");

    // object calling and declaring
    public ParkingRecord(String plateNumber, String vehicleType, String parkingSlot, LocalDateTime timeIn) {
        this.plateNumber = plateNumber;
        this.vehicleType = vehicleType;
        this.parkingSlot = parkingSlot;
        this.timeIn = timeIn;
        this.timeOut = null;
        this.hoursParked = 0;
        this.fee = 0.0;
    }

    public void removeVehicleManual(LocalDateTime userTimeOut) {
        this.timeOut = userTimeOut;
        Duration duration = Duration.between(timeIn, timeOut); //measures the time in and time out
        this.hoursParked = (long) Math.ceil(duration.toMinutes() / 60.0); //rounds up the next whole number

        //fee computation
        if (vehicleType.equalsIgnoreCase("Car") || vehicleType.equalsIgnoreCase("Van")) {
            this.fee = hoursParked * 20.0;
        } else if (vehicleType.equalsIgnoreCase("Motorcycle")) {
            this.fee = hoursParked * 10.0;
        }
    }

    // getting time format in parking_report.txt file
    public String getFormattedTime(LocalDateTime t) {
        if (t == null) return "-";
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a");
        return t.format(fmt);
    }

    // csv inline file formatting
    public String toCSVLine() {
        String in = timeIn.format(CSV_FMT);
        String out = (timeOut == null) ? "" : timeOut.format(CSV_FMT);

        // handles the format of parking_data.csv file
        return String.join(",", plateNumber, vehicleType, parkingSlot, in, out,
                String.valueOf(hoursParked), String.valueOf(fee));
    }

    //unpacking the data from csv file
    public static ParkingRecord fromCSV(String line) {
        try {
            String[] parts = line.split(",", -1);
            if (parts.length < 7) return null;
            String plate = parts[0];
            String type = parts[1];
            String slot = parts[2];
            LocalDateTime timeIn = LocalDateTime.parse(parts[3], CSV_FMT);
            ParkingRecord pr = new ParkingRecord(plate, type, slot, timeIn); // build new ParkingRecord object with using the values in ()

            // check if timeout has a value. if timeOut is missing it skips this condition
            if (parts[4] != null && !parts[4].trim().isEmpty()) {
                pr.timeOut = LocalDateTime.parse(parts[4], CSV_FMT);
                pr.hoursParked = Long.parseLong(parts[5]);
                pr.fee = Double.parseDouble(parts[6]);
            }
            return pr; // return the completed ParkingRecord
        } catch (Exception e) {
            return null;
        }
    }
}

public class ParkingLotManagementSystem {
    private static final String CSV_FILE = "parking_data.csv";
    private static final String REPORT_FILE = "parking_report.txt";

        static ArrayList<ParkingRecord> records = new ArrayList<>(); //static variable to hold ParkingRecord data
    static Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        loadData();
        preloadVehicles();
        saveData();

        String choice;
        do {
            // prompts for user choice
            printMenu();
            choice = scanner.nextLine().trim().toUpperCase();

            // validates user choice
            switch (choice) {
                case "A" -> viewAllVehicles();
                case "B" -> parkVehicle();
                case "C" -> removeVehicle();
                case "D" -> generateReport();
                case "E" -> {
                    saveData();
                    System.out.println("Thank you!");
                }
                default -> System.out.println("Invalid choice. Try again.");
            }
        } while (!choice.equals("E")); //continues to loop unless user chooses E
    }

    // menu
    static void printMenu() {
        System.out.println("\n=== PARKING LOT MANAGEMENT SYSTEM ===");
        System.out.println("A. View All Parked Vehicles");
        System.out.println("B. Park a Vehicle");
        System.out.println("C. Remove a Vehicle");
        System.out.println("D. Generate Parking Report");
        System.out.println("E. Exit Application");
        System.out.print("Enter choice: ");
    }

    // viewing all vehicles
    static void viewAllVehicles() {

        // view all vehicles table formatting
        System.out.println("\n--- PARKED VEHICLES ---");
        boolean any = false;
        System.out.printf("%-3s %-12s %-10s %-12s %-12s %-6s\n",
                "#", "Date", "Time-in", "Plate No.", "Vehicle", "Slot");
        int count = 1;
        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("MM/dd/yyyy");
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("hh:mm a");

        // loops inside the array list and looks for vehicles without a listed timeOut
        for (ParkingRecord pr : records) {

            //condition to show only parked vehicles
            if (pr.timeOut == null) {
                any = true;
                String date = pr.timeIn.format(dateFmt);
                String time = pr.timeIn.format(timeFmt);
                System.out.printf("%-3d %-12s %-10s %-12s %-12s %-6s\n",
                        count++, date, time, pr.plateNumber, pr.vehicleType, pr.parkingSlot);
            }

        }

        if (!any) System.out.println("No vehicles parked.");// shows if no vehicles are parked
    }

    // method for parking vehicle
static void parkVehicle() {

        // asks the user for plate number
    System.out.print("Enter Plate Number: ");
    String plate = scanner.nextLine().trim();

    // condition to check if plate number scanner is empty
    if (plate.isEmpty()) {
        System.out.println("Plate number cannot be empty!");
        return; // return to menu
    }

    // check for duplicate
    for (ParkingRecord pr : records) {

        // check if there is already a vehicle with the same plate number in the lot
        if (pr.plateNumber.equalsIgnoreCase(plate) && pr.timeOut == null) {
            System.out.println("A vehicle with plate number " + plate + " is already parked!");
            return; // return to menu
        }
    }

    // asks user what type of vehicle there is
    System.out.print("Enter Vehicle Type (Car/Motorcycle/Van): ");
    String type = scanner.nextLine().trim();

    // condition to check if vehicle type input is empty
    if (type.isEmpty()) {
        System.out.println("Vehicle type cannot be empty!");
        return; //return to menu
    }

    // condition to only allow car, motorcycle, and van as the only vehicle type allowed
    if (!type.equalsIgnoreCase("Car") &&
        !type.equalsIgnoreCase("Motorcycle") &&
        !type.equalsIgnoreCase("Van")) {
        System.out.println("Invalid vehicle type! Please enter Car, Motorcycle, or Van!");
        return; //return to menu
    }

    // ask user for parking slot
    System.out.print("Enter Parking Slot (P#): ");
    String slot = scanner.nextLine().trim();

    // condition to check if slot input is empty
    if (slot.isEmpty()) {
        System.out.println("Parking slot cannot be empty!");
        return;
    }

    // check if slot is already occupied
    for (ParkingRecord pr : records) {
        if (pr.parkingSlot.equalsIgnoreCase(slot) && pr.timeOut == null) {
            System.out.println("Slot " + slot + " is already occupied by " + pr.plateNumber + ".");
            return;
        }
    }

    // asks user for time-in
    System.out.print("Enter Time-In (hh:mm AM/PM): ");
    String timeInput = scanner.nextLine().trim();
    LocalDateTime timeIn; // variable to store time

    // checking if time format is correct
    try {
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("hh:mm a"); //follows this time pattern
        LocalTime parsedTime = LocalTime.parse(timeInput.toUpperCase(), timeFmt); // use timeFmt to understand user input
        timeIn = LocalDateTime.of(LocalDate.now(), parsedTime); //combine today date and parsed time to merge into a timestamp
    } catch (Exception e) {
        System.out.println("Invalid time format! Please use hh:mm AM/PM (e.g., 08:30 AM)."); // output if format is incorrect
        return; // return to menu
    }

    ParkingRecord pr = new ParkingRecord(plate, type, slot, timeIn);
    records.add(pr); // add to records the new vehicle
    saveData(); // saves both parking_data.csv and parking_report.txt file
    System.out.println("Vehicle parked successfully at " + pr.getFormattedTime(pr.timeIn));
    System.out.println("Slot " + slot + " is now occupied by " + type + " (" + plate + ").");
}


    //remove vehicle
    static void removeVehicle() {

        // asks user what vehicle to remove
        System.out.print("Enter Plate Number to remove: ");
        String plate = scanner.nextLine().trim();

        // check if remove vehicle input is empty
        if (plate.isEmpty()) {
            System.out.println("Plate number cannot be empty!");
            return; //return to menu
        }

        // loop to records file
        for (ParkingRecord pr : records) {

            // if plate number exists and time out is empty then it proceeds to the condition
            if (pr.plateNumber.equalsIgnoreCase(plate) && pr.timeOut == null) {

                // asks user for time-out
                System.out.print("Enter Time-Out (hh:mm AM/PM): ");
                String timeOutInput = scanner.nextLine().trim();
                LocalDateTime userTimeOut; // variable to store time-out

                // error handling for incorrect time format
                try {
                    DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("hh:mm a"); //follow this time-out pattern
                    LocalTime parsedTime = LocalTime.parse(timeOutInput.toUpperCase(), timeFmt); //use timeFmt to understand user input
                    userTimeOut = LocalDateTime.of(LocalDate.now(), parsedTime); // combine today date and parsed time to merge into a timestamp
                } catch (Exception e) {
                    System.out.println("Invalid time format! Please use hour:minute/s AM/PM (example: 03:45 PM)."); // output if time-out format is incorrect
                    return; // return to menu
                }

                pr.removeVehicleManual(userTimeOut); //marks the removed vehicle in the object and updates the time-out
                saveData(); // save to both parking_data.csv and parking_report.txt file

                // print out receipt
                System.out.println("\n--- VEHICLE REMOVED ---");
                System.out.println("Plate Number: " + pr.plateNumber);
                System.out.println("Time In: " + pr.getFormattedTime(pr.timeIn));
                System.out.println("Time Out: " + pr.getFormattedTime(pr.timeOut));
                System.out.println("Total Hours: " + pr.hoursParked);
                System.out.println("Type: " + pr.vehicleType);
                System.out.printf("Fee: PHP %.2f%n", pr.fee);
                System.out.println("Slot " + pr.parkingSlot + " is now available.");
                return; // return to menu
            }
        }
        System.out.println("Vehicle not found or already removed!"); // output if vehicle doesn't exist or is already removed from the database
    }

    // generate parking report
    static void generateReport() {
        List<ParkingRecord> completed = new ArrayList<>(); // create list named completed that store removed vehicles from parking slot

        // loop inside the database
        for (ParkingRecord pr : records) {
            if (pr.timeOut != null) completed.add(pr); // condition to check if vehicle has a time-out, if have then add to completed list
        }

        //condition to check if completed variable is empty
        if (completed.isEmpty()) {
            System.out.println("\nNo completed parking records to report."); // output if completed is empty
            return; // return to menu
        }

        // print parking report receipt
        System.out.println("\n--- PARKING REPORT ---");
        System.out.printf("%-3s %-12s %-10s %-12s %-12s %-7s %-10s%n",
                "#", "Date", "Time-in", "Plate No.", "Type", "Hours", "Fee");
        int count = 1; // numbering of removed vehicles
        int totalVehicles = 0; // declaring variable value
        double totalFees = 0; // declaring variable value
        DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("MM/dd/yyyy"); // date format
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("hh:mm a"); // time format

        // loop inside the completed list, loop runs one for each vehicle removed
        for (ParkingRecord pr : completed) {
            String date = pr.timeIn.format(dateFmt); // converts date format so humans can better understand
            String timeIn = pr.timeIn.format(timeFmt); // converts time format so humans can better understand

            // print report table
            System.out.printf("%-3d %-12s %-10s %-12s %-12s %-7d %-10.2f%n",
                    count++, date, timeIn, pr.plateNumber, pr.vehicleType, pr.hoursParked, pr.fee);
            totalVehicles++; // increase vehicle counter by one
            totalFees += pr.fee; // pr.fee is added to the total fees
        }

        System.out.println();
        System.out.println("Total Number of Vehicles: " + totalVehicles);
        System.out.printf("Total Fees Collected: PHP %.2f%n", totalFees);
        saveReport(); // updates parking_report.txt file
    }

    // method to call when saving to both parking_data.csv and parking_report.txt file
    static void saveData() {
        saveCSV();
        saveReport();
    }

    // method in saving and updating parking_data.csv file
    static void saveCSV() {

        // create or open csv_file named parking_data.csv
        try (PrintWriter pw = new PrintWriter(new FileWriter(CSV_FILE))) {
            for (ParkingRecord pr : records) {
                pw.println(pr.toCSVLine());
            }
        } catch (IOException e) {
            System.out.println("Error CSV " + e.getMessage()); // debugging for error file failure
        }

    }

    // method to in saving or updating parking_report.txt
    static void saveReport() {

        // create or open report_file named parking_report.txt
        try (PrintWriter pw = new PrintWriter(new FileWriter(REPORT_FILE))) {

            // txt file format for human readability
            pw.println("--- PARKING RECORDS ---");
            pw.printf("%-3s %-12s %-10s %-12s %-12s %-6s %-12s %-7s %-10s%n",
                    "#", "Date", "Time-in", "Plate No.", "Vehicle", "Slot", "Time-out", "Hours", "Fee");

            int count = 1; // for numbering
            DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("MM/dd/yyyy"); // date format inside txt file
            DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("hh:mm a"); // time format inside txt file

            // loop every parking record stored in records list
            for (ParkingRecord pr : records) {
                String date = pr.timeIn.format(dateFmt); // format to define date
                String timeIn = pr.timeIn.format(timeFmt); // format to define time
                String timeOut = (pr.timeOut == null) ? "-" : pr.timeOut.format(timeFmt); // if timeout is missing then print dash, if not then display time-out
                String hours = (pr.timeOut == null) ? "-" : String.valueOf(pr.hoursParked); // if timeout is missing then print dash, if not then display hoursParked
                String fee = (pr.timeOut == null) ? "-" : String.format("%.2f", pr.fee); // if timeout is missing then print dash, if not then display fee

                // prints out txt file table
                pw.printf("%-3d %-12s %-10s %-12s %-12s %-6s %-12s %-7s %-10s%n",
                        count++, date, timeIn, pr.plateNumber, pr.vehicleType, pr.parkingSlot, timeOut, hours, fee);
            }

            long totalVehicles = records.stream().filter(r -> r.timeOut != null).count(); // scan all parking records and filters to only show vehicles that have time-out
            double totalFees = records.stream().filter(r -> r.timeOut != null).mapToDouble(r -> r.fee).sum(); // finds the fee from finished parking record and adds them all up to store inside totalFees

            pw.println();
            pw.println("Total Number of Vehicles: " + totalVehicles);
            pw.printf("Total Fees Collected: PHP %.2f%n", totalFees);

        } catch (IOException e) {
            System.out.println("Error TXT: " + e.getMessage()); // debugging if txt file corruption appears
        }
    }

    // method for saving and updating parking_data.csv file
    static void loadData() {
        File f = new File(CSV_FILE); // locate parking_data.csv
        if (!f.exists()) return; // if file does not exist then method stops running

        // open parking_data.csv file and reads the content
        try (Scanner fileScanner = new Scanner(f)) {

            // continues to loop until all lines are read in the CSV file
            while (fileScanner.hasNextLine()) {
                String line = fileScanner.nextLine(); // read one line for csv file
                ParkingRecord pr = ParkingRecord.fromCSV(line); // call fromCVs method and splits array with comma and converts to class ParkingRecord (turn raw csv file to usable java object)
                if (pr != null) records.add(pr); // if line is valid then continue to add it in the list of all vehicles
            }
        } catch (IOException e) {
            System.out.println("Error CSV: " + e.getMessage()); // debugging if csv file corruption appears
        }
    }

    // add the existing vehicles from the pdf file
    static void preloadVehicles() {
        Set<String> existing = new HashSet<>(); // hashset to track plate numbers that exist in records

        // loop to records array
        // record every plate number to avoid duplication
        for (ParkingRecord pr : records) {
            existing.add(pr.plateNumber.toUpperCase()); // converts all vehicles to upper case and add to "existing"
        }

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MM/dd/yyyy hh:mm a"); // formatting date and time

        // check if plate ABC1234, if not then updates and add it
        if (!existing.contains("ABC1234")) {
            records.add(new ParkingRecord("ABC1234", "Car", "P1",
                    LocalDateTime.parse("09/10/2024 08:00 AM", fmt)));
        }

        // check if plate XYZ5678 exist, if not then updates and add it
        if (!existing.contains("XYZ5678")) {
            records.add(new ParkingRecord("XYZ5678", "Motorcycle", "P2",
                    LocalDateTime.parse("09/12/2024 09:15 AM", fmt)));
        }

        // check if plate GHI7890 exist, if not then updates and add it
        if (!existing.contains("GHI7890")) {
            records.add(new ParkingRecord("GHI7890", "Van", "P3",
                    LocalDateTime.parse("09/14/2024 10:30 AM", fmt)));
        }
    }
}
