import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class BloodDonorServer {

    static List<Donor> donors = new ArrayList<>();

    public static void main(String[] args) throws IOException {

        loadDonors();

        HttpServer server = HttpServer.create(
                new InetSocketAddress(8080), 0
        );

        server.createContext("/", BloodDonorServer::homePage);
        server.createContext("/match", BloodDonorServer::matchDonors);
        server.createContext("/style.css", BloodDonorServer::style);

        server.start();

        System.out.println("====================================");
        System.out.println(" SMART BLOOD DONOR MATCHING SYSTEM");
        System.out.println("====================================");
        System.out.println("Server started!");
        System.out.println("Open http://localhost:8080");
    }

    static void loadDonors() {

        donors.add(new Donor(
                "Arjun",
                "O+",
                "Chennai",
                true,
                "2026-01-10",
                3
        ));

        donors.add(new Donor(
                "Rahul",
                "A+",
                "Chennai",
                true,
                "2025-12-15",
                5
        ));

        donors.add(new Donor(
                "Karthik",
                "B+",
                "Chengalpattu",
                true,
                "2026-02-05",
                28
        ));

        donors.add(new Donor(
                "Vikram",
                "O-",
                "Chennai",
                false,
                "2025-11-20",
                7
        ));

        donors.add(new Donor(
                "Aditya",
                "A-",
                "Tambaram",
                true,
                "2026-01-25",
                12
        ));

        donors.add(new Donor(
                "Rohan",
                "AB+",
                "Chennai",
                true,
                "2025-10-10",
                6
        ));

        donors.add(new Donor(
                "Sanjay",
                "O+",
                "Tambaram",
                true,
                "2025-12-01",
                14
        ));

        donors.add(new Donor(
                "Nikhil",
                "B-",
                "Chengalpattu",
                true,
                "2026-01-05",
                30
        ));

        donors.add(new Donor(
                "Vishal",
                "AB-",
                "Chennai",
                true,
                "2025-09-15",
                8
        ));

        donors.add(new Donor(
                "Ravi",
                "A+",
                "Tambaram",
                false,
                "2025-12-20",
                15
        ));
    }

    static void homePage(HttpExchange exchange)
            throws IOException {

        File file = new File("index.html");

        if (!file.exists()) {

            sendResponse(
                    exchange,
                    "index.html not found!",
                    "text/plain",
                    404
            );

            return;
        }

        FileInputStream input =
                new FileInputStream(file);

        byte[] data =
                input.readAllBytes();

        input.close();

        sendBytes(
                exchange,
                data,
                "text/html; charset=UTF-8"
        );
    }

    static void matchDonors(HttpExchange exchange)
            throws IOException {

        String query =
                exchange.getRequestURI()
                        .getRawQuery();

        Map<String, String> parameters =
                parseQuery(query);

        String bloodGroup =
                parameters.get("blood");

        String location =
                parameters.get("location");

        if (bloodGroup == null ||
                location == null) {

            sendResponse(
                    exchange,
                    "Missing blood group or location.",
                    "text/plain",
                    400
            );

            return;
        }

        List<Donor> matches =
                new ArrayList<>();

        for (Donor donor : donors) {

            if (isCompatible(
                    bloodGroup,
                    donor.bloodGroup
            )) {

                matches.add(donor);
            }
        }

        matches.sort(
                Comparator
                        .comparing(
                                (Donor d) ->
                                        !d.available
                        )
                        .thenComparing(
                                d ->
                                        !d.location
                                                .equalsIgnoreCase(
                                                        location
                                                )
                        )
                        .thenComparingInt(
                                d -> d.distance
                        )
                        .thenComparing(
                                d ->
                                        d.lastDonation
                        )
        );

        StringBuilder html =
                new StringBuilder();

        if (matches.isEmpty()) {

            html.append("""
                    <div class="no-match">
                        <div class="no-match-icon">!</div>
                        <h2>No Compatible Donors Found</h2>
                        <p>
                            No matching blood donors are
                            currently available in the system.
                        </p>
                    </div>
                    """);

        } else {

            for (Donor donor : matches) {

                long days =
                        ChronoUnit.DAYS.between(
                                LocalDate.parse(
                                        donor.lastDonation
                                ),
                                LocalDate.now()
                        );

                String availability =
                        donor.available
                                ? "AVAILABLE"
                                : "UNAVAILABLE";

                String statusClass =
                        donor.available
                                ? "available"
                                : "unavailable";

                html.append(
                        "<div class='donor-card'>"
                );

                html.append(
                        "<div class='blood-symbol'>"
                );

                html.append(
                        donor.bloodGroup
                );

                html.append("</div>");

                html.append(
                        "<div class='donor-main'>"
                );

                html.append(
                        "<h3>"
                );

                html.append(
                        donor.name
                );

                html.append("</h3>");

                html.append(
                        "<span class='status "
                );

                html.append(
                        statusClass
                );

                html.append("'>");

                html.append(
                        availability
                );

                html.append("</span>");

                html.append("</div>");

                html.append(
                        "<div class='donor-info'>"
                );

                html.append(
                        "<span>LOCATION</span>"
                );

                html.append(
                        donor.location
                );

                html.append("</div>");

                html.append(
                        "<div class='donor-info'>"
                );

                html.append(
                        "<span>DISTANCE</span>"
                );

                html.append(
                        donor.distance
                );

                html.append(" km</div>");

                html.append(
                        "<div class='donor-info'>"
                );

                html.append(
                        "<span>LAST DONATION</span>"
                );

                html.append(
                        days
                );

                html.append(" days ago</div>");

                html.append("</div>");
            }
        }

        sendBytes(
                exchange,
                html.toString()
                        .getBytes(
                                StandardCharsets.UTF_8
                        ),
                "text/html; charset=UTF-8"
        );
    }

    static boolean isCompatible(
            String patient,
            String donor
    ) {

        if (patient.equals("O-")) {
            return donor.equals("O-");
        }

        if (patient.equals("O+")) {
            return donor.equals("O-")
                    || donor.equals("O+");
        }

        if (patient.equals("A-")) {
            return donor.equals("O-")
                    || donor.equals("A-");
        }

        if (patient.equals("A+")) {
            return donor.equals("O-")
                    || donor.equals("O+")
                    || donor.equals("A-")
                    || donor.equals("A+");
        }

        if (patient.equals("B-")) {
            return donor.equals("O-")
                    || donor.equals("B-");
        }

        if (patient.equals("B+")) {
            return donor.equals("O-")
                    || donor.equals("O+")
                    || donor.equals("B-")
                    || donor.equals("B+");
        }

        if (patient.equals("AB-")) {
            return donor.equals("O-")
                    || donor.equals("A-")
                    || donor.equals("B-")
                    || donor.equals("AB-");
        }

        if (patient.equals("AB+")) {
            return true;
        }

        return false;
    }

    static Map<String, String> parseQuery(
            String query
    ) {

        Map<String, String> result =
                new HashMap<>();

        if (query == null) {
            return result;
        }

        String[] pairs =
                query.split("&");

        for (String pair : pairs) {

            String[] parts =
                    pair.split("=", 2);

            if (parts.length == 2) {

                String key =
                        URLDecoder.decode(
                                parts[0],
                                StandardCharsets.UTF_8
                        );

                String value =
                        URLDecoder.decode(
                                parts[1],
                                StandardCharsets.UTF_8
                        );

                result.put(key, value);
            }
        }

        return result;
    }

    static void style(HttpExchange exchange)
            throws IOException {

        File file =
                new File("style.css");

        if (!file.exists()) {

            sendResponse(
                    exchange,
                    "style.css not found!",
                    "text/plain",
                    404
            );

            return;
        }

        FileInputStream input =
                new FileInputStream(file);

        byte[] data =
                input.readAllBytes();

        input.close();

        sendBytes(
                exchange,
                data,
                "text/css; charset=UTF-8"
        );
    }

    static void sendBytes(
            HttpExchange exchange,
            byte[] data,
            String contentType
    ) throws IOException {

        exchange.getResponseHeaders().set(
                "Content-Type",
                contentType
        );

        exchange.sendResponseHeaders(
                200,
                data.length
        );

        try (
                OutputStream output =
                        exchange.getResponseBody()
        ) {

            output.write(data);
        }
    }

    static void sendResponse(
            HttpExchange exchange,
            String response,
            String contentType,
            int status
    ) throws IOException {

        byte[] data =
                response.getBytes(
                        StandardCharsets.UTF_8
                );

        exchange.getResponseHeaders().set(
                "Content-Type",
                contentType
        );

        exchange.sendResponseHeaders(
                status,
                data.length
        );

        try (
                OutputStream output =
                        exchange.getResponseBody()
        ) {

            output.write(data);
        }
    }

    static class Donor {

        String name;
        String bloodGroup;
        String location;
        boolean available;
        String lastDonation;
        int distance;

        Donor(
                String name,
                String bloodGroup,
                String location,
                boolean available,
                String lastDonation,
                int distance
        ) {

            this.name = name;
            this.bloodGroup = bloodGroup;
            this.location = location;
            this.available = available;
            this.lastDonation = lastDonation;
            this.distance = distance;
        }
    }
}