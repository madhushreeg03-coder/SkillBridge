package edu.college.skillshare.service;

import java.util.*;

/** Rule-based study helper. It uses prepared learning content, not a generative AI model. */
public final class LearningAssistant {
    private LearningAssistant() {}

    public static Map<String,Object> answer(String question) {
        String q = question == null ? "" : question.toLowerCase(Locale.ROOT).trim();
        if (q.isBlank()) throw new IllegalArgumentException("Please enter a question.");
        String answer;
        if (containsAny(q, "java", "class", "object", "constructor", "inheritance", "programming")) {
            answer = "For Java, start with variables, data types, operators and conditions. Then learn loops, methods, classes and objects. After that, practise constructors, inheritance, interfaces, exceptions and collections. Try writing a small program after each topic. If you share the exact Java topic, I can give you a focused explanation.";
        } else if (containsAny(q, "python", "pandas", "numpy")) {
            answer = "A good Python path is: syntax and variables, conditions and loops, functions, lists and dictionaries, files and exceptions, then small projects. For data work, learn NumPy arrays first and then pandas DataFrames. Practise by analysing a small CSV file.";
        } else if (containsAny(q, "web", "html", "css", "javascript", "website", "frontend")) {
            answer = "For web development, learn HTML structure and forms, CSS selectors and layouts, then JavaScript variables, functions, events and DOM updates. Build a personal profile page, then a to-do list, and finally a small website that uses an API.";
        } else if (containsAny(q, "database", "sql", "dbms", "mysql", "sqlite")) {
            answer = "For databases, learn tables, rows, columns and keys first. Then practise SELECT, INSERT, UPDATE and DELETE, followed by joins, grouping, constraints and normalization. Build a small student-record database to connect the concepts.";
        } else if (containsAny(q, "roadmap", "where should i start", "beginner", "start learning")) {
            answer = "Choose one skill and begin with its prerequisites. Study one small concept at a time, practise it immediately, and build a mini-project each week. Use the Learning Roadmap tab to create an ordered plan for a particular skill.";
        } else if (containsAny(q, "study", "learn", "practice", "improve")) {
            answer = "Try this study cycle: (1) choose one clear topic, (2) learn the basic idea, (3) write or solve something without copying, (4) check mistakes, and (5) revise the next day. A small amount of regular practice is more useful than trying to cover everything at once.";
        } else {
            answer = "I can currently help with beginner guidance for Java, Python, web development, SQL/DBMS and study planning. Try asking: 'How do I start Java?', 'Explain HTML and CSS', or 'Give me a SQL learning path'. This assistant uses prepared learning guidance, so it may not know every topic yet.";
        }
        return Map.of("answer", answer, "type", "rule-based");
    }

    public static Map<String,Object> roadmap(String skill, String level, String pace) {
        String name = skill == null ? "" : skill.trim();
        if (name.length() < 2 || name.length() > 60) throw new IllegalArgumentException("Enter a skill name between 2 and 60 characters.");
        String normalized = name.toLowerCase(Locale.ROOT);
        List<String> topics;
        if (normalized.contains("java")) topics = List.of("Java setup, variables and data types", "Conditions, loops and methods", "Classes, objects and constructors", "Inheritance, interfaces and polymorphism", "Exception handling and collections", "Build a console-based management project");
        else if (normalized.contains("python")) topics = List.of("Python setup, variables and data types", "Conditions, loops and functions", "Lists, tuples, sets and dictionaries", "Files, modules and exception handling", "Basic object-oriented programming", "Build a task tracker or simple data project");
        else if (normalized.contains("web") || normalized.contains("html") || normalized.contains("frontend")) topics = List.of("HTML elements, links, images and forms", "CSS selectors, box model and typography", "Flexbox, Grid and responsive layouts", "JavaScript variables, functions and conditions", "DOM events and form validation", "Build a responsive multi-page website");
        else if (normalized.contains("sql") || normalized.contains("database") || normalized.contains("dbms")) topics = List.of("Database concepts, tables and data types", "Create tables and define primary/foreign keys", "SELECT queries with WHERE and ORDER BY", "INSERT, UPDATE and DELETE safely", "Joins, aggregate functions and GROUP BY", "Build a small relational database project");
        else if (normalized.contains("c programming") || normalized.equals("c")) topics = List.of("C program structure, variables and data types", "Operators, conditions and loops", "Functions and arrays", "Strings and pointers", "Structures and dynamic memory basics", "Build a menu-driven C project");
        else topics = List.of("Understand the purpose and basic terms of " + name, "Learn the essential beginner concepts", "Follow a guided tutorial and take short notes", "Practise with small exercises", "Complete one beginner-level mini-project", "Review your work and build a slightly harder project");

        int days = pace.equalsIgnoreCase("fast") ? 14 : pace.equalsIgnoreCase("relaxed") ? 42 : 28;
        if (level.equalsIgnoreCase("intermediate")) topics = List.of("Review the core concepts of " + name, "Identify gaps through a small practical exercise", "Study intermediate techniques and common patterns", "Practise problem-solving with realistic examples", "Build a project that combines multiple concepts", "Test, improve and document your project");
        List<Map<String,Object>> steps = new ArrayList<>();
        int perStep = Math.max(1, days / topics.size());
        for (int i=0;i<topics.size();i++) steps.add(Map.of("step", i+1, "topic", topics.get(i), "suggestedDays", perStep, "practice", i==topics.size()-1 ? "Finish and explain your project." : "Write a small example and explain it in your own words."));
        return Map.of("skill", name, "level", level, "pace", pace, "durationDays", days, "steps", steps,
                "note", "This is a suggested study plan. Adjust the pace to your timetable and ask a course teacher for feedback on practical work.");
    }

    private static boolean containsAny(String value, String... terms) {
        for (String term : terms) if (value.contains(term)) return true;
        return false;
    }
}
