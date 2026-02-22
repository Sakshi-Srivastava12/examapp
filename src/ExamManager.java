import java.util.*;

public class ExamManager {

    HashMap<String, Student> students = new HashMap<>();
    HashMap<String, HashMap<String, ArrayList<Question>>> exams = new HashMap<>();

    public boolean register(String user, String pass) {
        if (students.containsKey(user)) return false;
        students.put(user, new Student(user, pass));
        return true;
    }

    public Student login(String user, String pass) {
        if (students.containsKey(user) &&
                students.get(user).password.equals(pass))
            return students.get(user);
        return null;
    }

    public void addExamType(String examType) {
        exams.put(examType, new HashMap<>());
    }

    public void addSubject(String examType, String subject) {
        exams.get(examType).put(subject, new ArrayList<>());
    }

    public void addQuestion(String examType, String subject, Question q) {
        exams.get(examType).get(subject).add(q);
    }
}
