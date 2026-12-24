
package edu.college.skillshare;

import com.sun.net.httpserver.HttpServer;
import edu.college.skillshare.security.SessionManager;
import edu.college.skillshare.service.DefaultSkillService;
import edu.college.skillshare.service.SkillService;
import edu.college.skillshare.web.ApiHandler;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) throws Exception {

        Database.initialize();

        SessionManager sessions = new SessionManager();
        SkillService skills = new DefaultSkillService();

        // Read the port provided by the hosting platform.
        // Use 8080 when running locally.
        int port = Integer.parseInt(
            System.getenv().getOrDefault("PORT", "8080")
        );

        // Allow connections from outside the computer.
        HttpServer server = HttpServer.create(
            new InetSocketAddress("0.0.0.0", port), 0
        );

        server.createContext(
            "/api/", new ApiHandler(sessions, skills)
        );

        server.createContext(
            "/", new edu.college.skillshare.web.StaticHandler(
                Path.of("src/main/resources/public")
            )
        );

        server.setExecutor(Executors.newCachedThreadPool());
        server.start();

        System.out.println(
            "Student Skill Exchange running on port " + port
        );
    }
}
