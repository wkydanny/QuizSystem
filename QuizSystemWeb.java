import com.sun.net.httpserver.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.file.Files;
import java.util.*;
import java.nio.charset.StandardCharsets;

///////////////////////////////////////////////////////////////////////////////////////////////
/// <<< Quiz Competition System - Web API Backend >>>
/// Author: Kwok Yiu Wong
/// Version: 1.0.8
/// 
/// A lightweight built-in HTTP server executing the core Quiz System 
/// using locally divided `questions.dat` and `students.dat` binary files.
///////////////////////////////////////////////////////////////////////////////////////////////
public class QuizSystemWeb {

    private static final String QUESTIONS_FILE = "questions.dat";
    private static final String STUDENTS_FILE = "students.dat";
    private static final String TEACHER_PASS = "Java1234";
    private static final String STUDENT_PASS = "Quiz1234";

    private static String[][] questions = new String[100][6];
    private static int questionCount = 0;
    
    private static Student[] students = new Student[100];
    private static int studentCount = 0;
    
    private static int maxQuestionsPerQuiz = -1;

    public static void main(String[] args) throws IOException {
        loadData();

        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);

        // API Endpoints
        server.createContext("/", new StaticHandler());
        server.createContext("/api/teacher", new TeacherHandler());
        server.createContext("/api/student", new StudentHandler());

        server.setExecutor(null);
        server.start();
        System.out.println("==================================================");
        System.out.println("QuizSystem Web Server successfully started!");
        System.out.println("Open your browser and navigate to -> http://localhost:8080");
        System.out.println("Local Web Database Path: " + new File(".").getAbsolutePath());
        System.out.println("==================================================");
    }

    ///////////////////////////////////////
    /// Static File Handler (HTML/CSS/JS)
    ///////////////////////////////////////
    static class StaticHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) path = "/index.html";

            File file = new File("." + path);
            if (!file.exists() || file.isDirectory()) {
                String response = "404 Not Found";
                exchange.sendResponseHeaders(404, response.length());
                OutputStream os = exchange.getResponseBody();
                os.write(response.getBytes());
                os.close();
                return;
            }

            byte[] bytes = Files.readAllBytes(file.toPath());
            
            if (path.endsWith(".html")) exchange.getResponseHeaders().set("Content-Type", "text/html");
            else if (path.endsWith(".css")) exchange.getResponseHeaders().set("Content-Type", "text/css");
            else if (path.endsWith(".js")) exchange.getResponseHeaders().set("Content-Type", "application/javascript");
            
            exchange.sendResponseHeaders(200, bytes.length);
            OutputStream os = exchange.getResponseBody();
            os.write(bytes);
            os.close();
        }
    }

    ///////////////////////////////////////
    /// Teacher API Endpoints 
    ///////////////////////////////////////
    static class TeacherHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    Map<String, String> params = parseFormData(exchange.getRequestBody());
                    String action = params.get("action");
                    String pass = params.get("pass");

                    if (!TEACHER_PASS.equals(pass)) {
                        sendJsonResponse(exchange, 401, "{\"error\": \"Invalid Password\"}");
                        return;
                    }

                    if ("addQ".equals(action)) {
                        if (questionCount >= questions.length) {
                            sendJsonResponse(exchange, 400, "{\"error\": \"Question bank is full!\"}");
                            return;
                        }
                        questions[questionCount][0] = params.get("q");
                        questions[questionCount][1] = params.get("a");
                        questions[questionCount][2] = params.get("b");
                        questions[questionCount][3] = params.get("c");
                        questions[questionCount][4] = params.get("d");
                        questions[questionCount][5] = params.get("ans");
                        questionCount++;
                        saveData();
                        sendJsonResponse(exchange, 200, "{\"success\": true}");

                    } else if ("delQ".equals(action)) {
                        int id = Integer.parseInt(params.get("id"));
                        if (id >= 0 && id < questionCount) {
                            for (int i = id; i < questionCount - 1; i++) {
                                questions[i] = questions[i + 1];
                            }
                            questions[questionCount - 1] = new String[6];
                            questionCount--;
                            saveData();
                            sendJsonResponse(exchange, 200, "{\"success\": true}");
                        } else {
                            sendJsonResponse(exchange, 400, "{\"error\": \"Invalid ID\"}");
                        }

                    } else if ("delS".equals(action)) {
                        int id = Integer.parseInt(params.get("id"));
                        if (id >= 0 && id < studentCount) {
                            for (int i = id; i < studentCount - 1; i++) {
                                students[i] = students[i + 1];
                            }
                            students[studentCount - 1] = null;
                            studentCount--;
                            saveData();
                            sendJsonResponse(exchange, 200, "{\"success\": true}");
                        } else {
                            sendJsonResponse(exchange, 400, "{\"error\": \"Invalid ID\"}");
                        }

                    } else if ("setLimit".equals(action)) {
                        int limit = Integer.parseInt(params.get("limit"));
                        maxQuestionsPerQuiz = limit == 0 ? -1 : limit;
                        saveData();
                        sendJsonResponse(exchange, 200, "{\"success\": true}");
                    }
                } 
                else if ("GET".equals(exchange.getRequestMethod())) {
                    String query = exchange.getRequestURI().getQuery();
                    Map<String, String> queryParams = parseQueryParams(query);
                    
                    if (!TEACHER_PASS.equals(queryParams.get("pass"))) {
                        sendJsonResponse(exchange, 401, "{\"error\": \"Invalid Password\"}");
                        return;
                    }

                    String target = queryParams.get("target");
                    if ("questions".equals(target)) {
                        StringBuilder json = new StringBuilder("[");
                        for (int i=0; i<questionCount; i++) {
                            if (i>0) json.append(",");
                            json.append("{\"id\":").append(i)
                                .append(",\"q\":\"").append(escapeJson(questions[i][0]))
                                .append("\",\"ans\":\"").append(questions[i][5]).append("\"}");
                        }
                        json.append("]");
                        sendJsonResponse(exchange, 200, json.toString());
                    } 
                    else if ("students".equals(target)) {
                        StringBuilder json = new StringBuilder("[");
                        for (int i=0; i<studentCount; i++) {
                            if (i>0) json.append(",");
                            json.append("{\"id\":").append(i)
                                .append(",\"record\":\"").append(escapeJson(students[i].toString()))
                                .append("\"}");
                        }
                        json.append("]");
                        sendJsonResponse(exchange, 200, json.toString());
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendJsonResponse(exchange, 500, "{\"error\": \"Server error\"}");
            }
        }
    }

    ///////////////////////////////////////
    /// Student API Endpoints 
    ///////////////////////////////////////
    static class StudentHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            try {
                if ("POST".equals(exchange.getRequestMethod())) {
                    Map<String, String> params = parseFormData(exchange.getRequestBody());
                    String action = params.get("action");
                    String pass = params.get("pass");

                    if (!STUDENT_PASS.equals(pass)) {
                        sendJsonResponse(exchange, 401, "{\"error\": \"Access Code Incorrect\"}");
                        return;
                    }

                    if ("login".equals(action)) {
                        String id = params.get("id");
                        if (!id.matches("\\d{7}")) {
                            sendJsonResponse(exchange, 400, "{\"error\": \"Student ID must be exactly 7 digits!\"}");
                            return;
                        }
                        
                        if (questionCount == 0) {
                            sendJsonResponse(exchange, 400, "{\"error\": \"No questions exist in database!\"}");
                            return;
                        }

                        // Generate Shuffled Quiz dynamically like takeQuiz() does
                        final int limit = (maxQuestionsPerQuiz > 0 && maxQuestionsPerQuiz < questionCount) ? maxQuestionsPerQuiz : questionCount;
                        int[] shuffledIndices = new int[questionCount];
                        for (int i=0; i < questionCount; i++) shuffledIndices[i] = i;
                        Random rand = new Random();
                        for (int i=0; i < questionCount; i++) {
                            int r = rand.nextInt(questionCount);
                            int temp = shuffledIndices[r];
                            shuffledIndices[r] = shuffledIndices[i];
                            shuffledIndices[i] = temp;
                        }

                        StringBuilder json = new StringBuilder("[");
                        for(int i=0; i<limit; i++) {
                            if (i>0) json.append(",");
                            int idx = shuffledIndices[i];
                            json.append("{")
                                .append("\"idx\":").append(idx).append(",")
                                .append("\"q\":\"").append(escapeJson(questions[idx][0])).append("\",")
                                .append("\"a\":\"").append(escapeJson(questions[idx][1])).append("\",")
                                .append("\"b\":\"").append(escapeJson(questions[idx][2])).append("\",")
                                .append("\"c\":\"").append(escapeJson(questions[idx][3])).append("\",")
                                .append("\"d\":\"").append(escapeJson(questions[idx][4]))
                                .append("\"}");
                        }
                        json.append("]");
                        sendJsonResponse(exchange, 200, json.toString());

                    } 
                    else if ("submit".equals(action)) {
                        String name = params.get("name");
                        String id = params.get("id");
                        int count = Integer.parseInt(params.get("count"));
                        
                        int score = 0;
                        StringBuilder wrongSummary = new StringBuilder();
                        
                        // Exact same validation grading
                        for(int i=0; i<count; i++) {
                            int qIdx = Integer.parseInt(params.get("qIdx" + i));
                            String providedAns = params.get("ans" + i);
                            String realAns = questions[qIdx][5];
                            
                            if (realAns.equals(providedAns)) {
                                score++;
                            } else {
                                wrongSummary.append(" - Q").append(i+1).append(": ").append(questions[qIdx][0]).append("\\n");
                                wrongSummary.append("     Correct Answer: ").append(realAns).append("\\n");
                            }
                        }
                        
                        double grade = ((double) score / count) * 100;
                        
                        if (studentCount < students.length) {
                            students[studentCount] = new Student(name, id, score, count, grade);
                            studentCount++;
                            saveData();
                        }
                        
                        String resultJson = "{"
                            + "\"score\":" + score + ","
                            + "\"total\":" + count + ","
                            + "\"grade\":\"" + String.format("%.2f", grade) + "\","
                            + "\"wrong\":\"" + escapeJson(wrongSummary.toString()) + "\""
                            + "}";
                            
                        sendJsonResponse(exchange, 200, resultJson);
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendJsonResponse(exchange, 500, "{\"error\": \"Server error\"}");
            }
        }
    }

    ///////////////////////////////////////
    /// Utilities (EXACT matches to console script)
    ///////////////////////////////////////

    private static void saveData() {
        try (ObjectOutputStream oosQ = new ObjectOutputStream(new FileOutputStream(QUESTIONS_FILE));
             ObjectOutputStream oosS = new ObjectOutputStream(new FileOutputStream(STUDENTS_FILE))) {
            oosQ.writeObject(questions);
            oosQ.writeInt(questionCount);
            oosQ.writeInt(maxQuestionsPerQuiz);
            
            Student[] validStudents = Arrays.copyOf(students, studentCount);
            oosS.writeObject(validStudents);
        } catch (IOException e) {
            System.out.println("No permissions to write local .dat files.");
        }
    }

    private static void loadData() {
        File qFile = new File(QUESTIONS_FILE);
        if (qFile.exists()) {
            try (ObjectInputStream oisQ = new ObjectInputStream(new FileInputStream(QUESTIONS_FILE))) {
                questions = (String[][]) oisQ.readObject();
                questionCount = oisQ.readInt();
                try {
                    maxQuestionsPerQuiz = oisQ.readInt();
                } catch (EOFException e) {
                    maxQuestionsPerQuiz = -1;
                }
            } catch (Exception e) {}
        } else {
            questions[0] = new String[] { "What loop executes at least once regardless of condition?", "for loop", "while loop", "do-while loop", "if statement", "C" };
            questions[1] = new String[] { "What is the correct way to initialize an array in Java?", "int arr = new int[];", "int[] arr = new int[5];", "int[] arr = {1, 2, 3};", "Both B and C", "D" };
            questions[2] = new String[] { "Which data type is used to store text?", "String", "char", "boolean", "int", "A" };
            questionCount = 3;
        }

        File sFile = new File(STUDENTS_FILE);
        if (sFile.exists()) {
            try (ObjectInputStream oisS = new ObjectInputStream(new FileInputStream(STUDENTS_FILE))) {
                Student[] loaded = (Student[]) oisS.readObject();
                studentCount = loaded.length;
                for (int i = 0; i < studentCount && i < 100; i++) {
                    students[i] = loaded[i];
                }
            } catch (Exception e) {}
        }
    }

    // --- Minimal Native JSON/Form Tools --- //
    
    private static void sendJsonResponse(HttpExchange exchange, int statusCode, String json) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        byte[] response = json.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, response.length);
        OutputStream os = exchange.getResponseBody();
        os.write(response);
        os.close();
    }

    private static Map<String, String> parseFormData(InputStream is) throws IOException {
        String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
        return parseQueryParams(body);
    }

    private static Map<String, String> parseQueryParams(String query) throws UnsupportedEncodingException {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isEmpty()) return map;
        String[] pairs = query.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf("=");
            if (idx > 0) {
                map.put(
                    URLDecoder.decode(pair.substring(0, idx), "UTF-8"),
                    URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                );
            }
        }
        return map;
    }
    
    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }
}
