import java.io.Serializable;

///////////////////////////////////////////////////////////////////////////////////////////////
// The Student class implements Serializable so its objects can be saved to a binary data file.
// It stores key metrics about a student after they finish a quiz.
///////////////////////////////////////////////////////////////////////////////////////////////
public class Student implements Serializable {
    // serialVersionUID ensures compatibility when reading/writing to binary files
    private static final long serialVersionUID = 1L;
    
    // Instance variables corresponding to the rubric's requirements for a Class with multiple fields
    private String name;
    private String id;
    private int score;
    private int totalQuestions;
    private double percentage;

    ///////////////////////////////////////////////////
    // Constructor to initialize a new Student record.
    ///////////////////////////////////////////////////
    public Student(String name, String id, int score, int totalQuestions, double percentage) {
        this.name = name;
        this.id = id;
        this.score = score;
        this.totalQuestions = totalQuestions;
        this.percentage = percentage;
    }

    ////////////////////////
    // --- Get Methods ---
    ////////////////////////
    public String getName() { return name; }

    public String getId() { return id; }

    public int getScore() { return score; }
    
    public int getTotalQuestions() { return totalQuestions; }

    public double getPercentage() { return percentage; }

    ////////////////////////////////////////////////////////////////////////////////////////////////
    // Overrides the default toString method to print the student data in a neatly formatted string.
    // This is used only when the Teacher displays student records.
    ////////////////////////////////////////////////////////////////////////////////////////////////
    @Override
    public String toString() {
        return String.format("Student Name: %s | ID: %s | Score: %d/%d | Grade: %.2f%%", 
                name, id, score, totalQuestions, percentage);
    }
}
