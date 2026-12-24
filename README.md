# Student Skill Exchange Platform

A beginner-friendly Java 17 web application using the built-in Java HTTP server, JDBC, SQLite, HTML, CSS and JavaScript.

## Requirements
- JDK 17 or newer
- Apache Maven 3.8+
- Internet connection on the first Maven run (to download dependencies)

## Run
1. Extract the ZIP.
2. Open a terminal in the `StudentSkillExchange` folder (the folder containing `pom.xml`).
3. Run `mvn clean compile exec:java`.
4. Open http://localhost:8080 in your browser.
5. Register two student accounts in separate browser sessions (or use a normal and private window). Post a skill from one account, request it from the other, accept it as the owner, then open the chat.

The SQLite file `data/skillshare.db` is created automatically on first startup. Do not delete it if you want to retain users, skills, requests and messages.

## Project structure
- `src/main/java/edu/college/skillshare/Main.java` starts the server.
- `Database.java` creates the SQLite database and tables.
- `model/` contains Java data classes.
- `service/` contains business logic and the service interface.
- `security/` contains password hashing and sessions.
- `web/` contains HTTP routing and API handling.
- `src/main/resources/public/` contains the browser interface.

## Database relationships
- `students.id` is the primary key for each student.
- `skills.owner_id` references `students.id` (one student can post many skills).
- `course_requests.skill_id` references `skills.id`; `requester_id` references `students.id`.
- `messages.request_id` references `course_requests.id`. Each message belongs to one accepted course request and has a sender in `students`.

## Main workflow
1. A student registers and logs in.
2. A logged-in student posts a skill or browses skills.
3. A student requests another student's skill. The server rejects requests for one's own skill and duplicate requests.
4. Only the skill owner can accept/reject the request.
5. Chat is permitted only when the request status is `ACCEPTED`, and only the requester and skill owner can use it.
6. Messages are saved in SQLite. The browser polls every two seconds, so chat history survives logout and server restarts.

## Security notes
- Passwords are salted and hashed with PBKDF2-HMAC-SHA256; plaintext passwords are never stored.
- SQL statements use JDBC `PreparedStatement`.
- Session IDs are random and held in an in-memory session map. Logging out invalidates the session. A server restart requires logging in again, but database data remains.
- All private request and chat operations check the logged-in user's identity on the server, not merely in JavaScript.
- This is a college demonstration project. For public deployment, add HTTPS, persistent/rotating sessions, CSRF protection, rate limiting, email verification, stronger operational logging and production-grade deployment configuration.

## OOP concepts for viva
- **Class and object:** `Student`, `Skill`, `CourseRequest`, `Message` are classes; database rows are represented by their objects.
- **Encapsulation:** model fields are private and accessed through getters/setters.
- **Inheritance:** `ApiHandler` extends `HttpHandlerBase`, reusing common HTTP response and authentication helpers.
- **Abstraction:** `SkillService` defines skill operations without exposing their database implementation.
- **Interface:** `SkillService` is an interface implemented by `DefaultSkillService`.
- **Polymorphism:** `Main` uses the `SkillService` interface variable to refer to a `DefaultSkillService` object.
- **Method overriding:** `ApiHandler` overrides `handle()` from `HttpHandlerBase`; `DefaultSkillService` implements interface methods.
- **Method overloading:** `HttpHandlerBase.sendJson(exchange, status, object)` and `sendJson(exchange, status, message, object)` are overloaded methods.

## Viva explanation
"The frontend sends HTTP requests to the Java server. The server checks the session, validates the data and calls service methods. The service uses JDBC PreparedStatements to read or update SQLite. The browser receives JSON and updates the page. Course requests connect the learner, skill and owner. Chat messages are linked to an accepted request, so the server can verify that only the two involved students can read or send messages."


## Learning assistant features
- **SkillBridge Assistant:** a rule-based helper with prepared beginner guidance for Java, Python, web development, SQL/DBMS and study planning.
- **Learning Roadmap:** creates an ordered skill plan with suggested time and practice tasks for supported skills, plus a general template for other skills.
- Both endpoints require a logged-in student session: `POST /api/ai/chat` with `{ "question": "..." }` and `POST /api/ai/roadmap` with `{ "skill": "Java", "level": "beginner", "pace": "steady" }`.
- These features are rule-based, not generative AI. They do not call an external AI provider and need no API key.
